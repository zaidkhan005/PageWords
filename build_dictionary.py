#!/usr/bin/env python3
"""Build app/src/main/assets/dictionary.db for PageWords.

Sources
-------
WordNet (default)
    Uses NLTK WordNet 3.0. Needs the ``nltk`` package and the ``wordnet`` corpus:

        pip install nltk
        python -m nltk.downloader wordnet

Wiktionary (--wiktionary JSONL)
    Uses a kaikki.org English dictionary dump in JSONL format, one word per line.
    Download it from kaikki.org (English, "raw" JSONL), for example:

        https://kaikki.org/dictionary/English/kaikki.org-dictionary-English.jsonl

    Then run:

        python build_dictionary.py --wiktionary /path/to/kaikki.org-dictionary-English.jsonl

Schema (must match the Room entities in data/dictionary, version 1, exactly)
----------------------------------------------------------------------------
    entries(id INTEGER PRIMARY KEY NOT NULL, word TEXT NOT NULL, pos TEXT NOT NULL,
            definition TEXT NOT NULL, example TEXT)
    CREATE INDEX index_entries_word ON entries(word);
    lemmas(form TEXT NOT NULL, lemma TEXT NOT NULL, PRIMARY KEY (form, lemma))
    CREATE INDEX index_lemmas_form ON lemmas(form);
    PRAGMA user_version = 1;

Senses are written with increasing ``id`` in order of frequency (most common sense
first), so the app reads the top 3 senses with ``ORDER BY id ASC LIMIT 3``.
WordNet has no usage counts, so senses keep the WordNet sense order (the usual
order: most common sense first), grouped as noun, verb, adjective, adverb.
The ``lemmas`` table maps an inflected form to its base word. For WordNet it comes
from the WordNet exception files (noun.exc, verb.exc, adj.exc, adv.exc). For
Wiktionary it comes from the ``forms`` list of each word.
"""

import argparse
import json
import os
import sqlite3
import sys
import tempfile

SCHEMA_VERSION = 1

DEFAULT_OUTPUT = os.path.join(
    os.path.dirname(os.path.abspath(__file__)),
    "app",
    "src",
    "main",
    "assets",
    "dictionary.db",
)

# Keep this DDL identical to the SQL that Room generates for DictionaryDatabase v1.
CREATE_SCHEMA = """
CREATE TABLE entries (
    id INTEGER PRIMARY KEY NOT NULL,
    word TEXT NOT NULL,
    pos TEXT NOT NULL,
    definition TEXT NOT NULL,
    example TEXT
);
CREATE INDEX index_entries_word ON entries(word);
CREATE TABLE lemmas (
    form TEXT NOT NULL,
    lemma TEXT NOT NULL,
    PRIMARY KEY (form, lemma)
);
CREATE INDEX index_lemmas_form ON lemmas(form);
"""

# WordNet part of speech -> part of speech stored in the database.
POS_NAMES = {
    "n": "noun",
    "v": "verb",
    "a": "adjective",
    "s": "adjective",
    "r": "adverb",
}
# Sense order across parts of speech: noun, verb, adjective, adverb.
POS_ORDER = ["n", "v", "a", "s", "r"]

WIKTIONARY_POS = {
    "noun": "noun",
    "verb": "verb",
    "adj": "adjective",
    "adjective": "adjective",
    "adv": "adverb",
    "adverb": "adverb",
}

WIKTIONARY_SKIP_FORM_TAGS = {
    "obsolete",
    "archaic",
    "nonstandard",
    "rare",
    "alternative",
    "misspelling",
    "dated",
}


def clean_word(raw):
    """Lowercase a word and drop multi-word or non-word entries. Returns "" to skip."""
    if not raw:
        return ""
    word = raw.strip().lower()
    if not word or "_" in word or " " in word:
        return ""
    for ch in word:
        if not (ch.isalpha() or ch in "'-"):
            return ""
    word = word.strip("'-")
    return word if len(word) >= 2 else ""


def load_wordnet():
    try:
        import nltk  # noqa: F401
        from nltk.corpus import wordnet as wn
    except ImportError:
        print(
            "NLTK is not installed. Run:\n"
            "    pip install nltk\n"
            "    python -m nltk.downloader wordnet",
            file=sys.stderr,
        )
        sys.exit(1)
    try:
        wn.ensure_loaded()
    except LookupError:
        print(
            "WordNet data is not installed. Run:\n"
            "    python -m nltk.downloader wordnet",
            file=sys.stderr,
        )
        sys.exit(1)
    return wn


def build_wordnet():
    wn = load_wordnet()

    # All single words that WordNet knows as a lemma.
    vocabulary = set()
    for synset in wn.all_synsets():
        for name in synset.lemma_names():
            word = clean_word(name)
            if word:
                vocabulary.add(word)

    entries = []
    for word in sorted(vocabulary):
        seen_synsets = set()
        for pos in POS_ORDER:
            # NLTK: pos "a" returns both adjective and satellite adjective synsets.
            for synset in wn.synsets(word, pos=pos):
                name = synset.name()
                if name in seen_synsets:
                    continue
                seen_synsets.add(name)
                definition = synset.definition().strip()
                if not definition:
                    continue
                examples = synset.examples()
                example = examples[0].strip() if examples else None
                entries.append((word, POS_NAMES[pos], definition, example or None))

    # Inflected forms -> base words from the WordNet exception lists.
    lemma_pairs = set()
    for filename in ("noun.exc", "verb.exc", "adj.exc", "adv.exc"):
        try:
            text = wn.open(filename).read()
        except Exception as error:  # pragma: no cover - depends on the corpus layout
            print(f"Warning: cannot read {filename}: {error}", file=sys.stderr)
            continue
        for line in text.splitlines():
            parts = line.split()
            if len(parts) < 2:
                continue
            form = clean_word(parts[0])
            if not form:
                continue
            for raw_lemma in parts[1:]:
                lemma = clean_word(raw_lemma)
                if lemma and lemma != form:
                    lemma_pairs.add((form, lemma))

    return entries, lemma_pairs


def normalize_wiktionary_pos(pos):
    return WIKTIONARY_POS.get(str(pos).strip().lower(), "")


def build_wiktionary(jsonl_path):
    if not os.path.isfile(jsonl_path):
        print(f"File not found: {jsonl_path}", file=sys.stderr)
        sys.exit(1)

    entries = []
    lemma_pairs = set()
    with open(jsonl_path, "r", encoding="utf-8") as handle:
        for line in handle:
            line = line.strip()
            if not line:
                continue
            try:
                record = json.loads(line)
            except json.JSONDecodeError:
                continue
            if record.get("lang_code") != "en":
                continue
            word = clean_word(record.get("word", ""))
            pos = normalize_wiktionary_pos(record.get("pos", ""))
            if not word or not pos:
                continue

            # Senses in kaikki.org files are ordered from most common to least common.
            for sense in record.get("senses", []):
                glosses = [g.strip() for g in (sense.get("glosses") or []) if g and g.strip()]
                if not glosses:
                    continue
                definition = glosses[0]
                example = None
                for item in sense.get("examples") or []:
                    text = (item.get("text") or "").strip()
                    if text:
                        example = text
                        break
                entries.append((word, pos, definition, example))

            for form in record.get("forms") or []:
                form_word = clean_word(form.get("form", ""))
                if not form_word or form_word == word:
                    continue
                tags = {str(tag).lower() for tag in (form.get("tags") or [])}
                if tags & WIKTIONARY_SKIP_FORM_TAGS:
                    continue
                lemma_pairs.add((form_word, word))

    return entries, lemma_pairs


def write_database(output_path, entries, lemma_pairs, source_label):
    output_dir = os.path.dirname(os.path.abspath(output_path))
    os.makedirs(output_dir, exist_ok=True)
    handle, temp_path = tempfile.mkstemp(suffix=".db", dir=output_dir)
    os.close(handle)
    try:
        connection = sqlite3.connect(temp_path)
        try:
            connection.executescript(CREATE_SCHEMA)
            connection.executemany(
                "INSERT INTO entries (id, word, pos, definition, example) VALUES (?, ?, ?, ?, ?)",
                [
                    (index + 1, word, pos, definition, example)
                    for index, (word, pos, definition, example) in enumerate(entries)
                ],
            )
            connection.executemany(
                "INSERT OR IGNORE INTO lemmas (form, lemma) VALUES (?, ?)",
                sorted(lemma_pairs),
            )
            connection.execute(f"PRAGMA user_version = {SCHEMA_VERSION}")
            connection.commit()
            connection.execute("VACUUM")
        finally:
            connection.close()
        os.replace(temp_path, output_path)
    finally:
        if os.path.exists(temp_path):
            os.remove(temp_path)
    print(
        f"Wrote {output_path}: {len(entries)} entries, {len(lemma_pairs)} lemma links "
        f"(source: {source_label})."
    )


def main():
    parser = argparse.ArgumentParser(
        description="Build dictionary.db for PageWords from WordNet or a kaikki.org Wiktionary dump.",
    )
    parser.add_argument(
        "--output",
        default=DEFAULT_OUTPUT,
        help="Where to write dictionary.db (default: app/src/main/assets/dictionary.db).",
    )
    parser.add_argument(
        "--wiktionary",
        metavar="JSONL_PATH",
        help="Build from a kaikki.org English dictionary JSONL file instead of WordNet.",
    )
    args = parser.parse_args()

    if args.wiktionary:
        entries, lemma_pairs = build_wiktionary(args.wiktionary)
        source = "Wiktionary (kaikki.org)"
    else:
        entries, lemma_pairs = build_wordnet()
        source = "WordNet 3.0"

    if not entries:
        print("No dictionary entries were produced. Nothing written.", file=sys.stderr)
        sys.exit(1)

    write_database(args.output, entries, lemma_pairs, source)


if __name__ == "__main__":
    main()
