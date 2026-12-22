# PageWords

PageWords helps you learn words from physical books. Photograph a page. The app finds
the words you highlighted or underlined. It shows the meaning from an offline
dictionary. It saves the word to that book's word list.

The app works fully offline.

## Status

- Stage 1 (branch `step-1-books`): project setup, Room database, Books screen.
- Stage 2 (branch `step-2-camera`): Scan screen (CameraX preview, capture, gallery
  import, active book selector, camera permission), ML Kit text recognition, blur
  check, Review screen with a box around every detected word, unit tests.
- Stage 3 (branch `step-3-dictionary`): `build_dictionary.py`, read-only Room
  dictionary database, offline lookup with lemma table and suffix fallback, Review
  screen tap/drag selection, pinch-zoom and pan, meanings in a bottom sheet, unit
  tests for the lookup logic.
- Stage 4-5 (branch `step-4-5-final`): save selected words to the active book
  (meaning, part of speech, context sentence from the OCR line, optional page
  number, conflict handling), per-book word list (search, delete with undo, sort by
  date or A-Z), CSV and plain text export shared with the share sheet, Review state
  kept across process death, About & licenses screen with WordNet attribution.
- Stage 6 (branch `step-6-highlights`, done): highlighted and underlined word detection on
  the Review screen. Pure Kotlin detector with unit tests; detected words start
  selected and get a purple box (highlight) or blue line (underline) on the photo.
  Debug and release builds pass, all 47 unit tests pass, and lint has 0 errors.
  Threshold tuning on real photos is still open.

GitHub repository (public): https://github.com/zaidkhan005/PageWords

## Rules

See [RULES.md](RULES.md).

## Tech

- Kotlin, Jetpack Compose, Material 3
- Single activity, ViewModel + repository, Room, Navigation Compose
- minSdk 26, targetSdk 35
- CameraX and ML Kit text recognition (bundled model), works offline
- Room schemas are exported to `app/schemas/`

## Build

Needs JDK 17 and Android SDK platform 35 with build-tools 35.0.0.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

For the release build check, run `./gradlew assembleRelease`. It writes an
unsigned APK at `app/build/outputs/apk/release/app-release-unsigned.apk`. The
merged manifest must not contain INTERNET or ACCESS_NETWORK_STATE.

Set `ANDROID_HOME` to your Android SDK folder, or create a local
`local.properties` file with `sdk.dir=/path/to/Android/Sdk` (not committed).

The offline dictionary file `app/src/main/assets/dictionary.db` is not in git
(see `.gitignore`). Build it with the steps below.

## Build the dictionary (`dictionary.db`)

The app opens `app/src/main/assets/dictionary.db` as a separate, read-only Room
database. You build that file yourself; it is not committed. Python 3 is needed
only for the build script, not for the app.

### Option A: WordNet (default)

1. Install NLTK (in a virtual environment is fine):

   ```bash
   python3 -m venv .venv
   source .venv/bin/activate
   pip install nltk
   ```

2. Download the WordNet corpus (about 10 MB, one time):

   ```bash
   python -m nltk.downloader wordnet
   ```

   If the downloader has no network, download `wordnet.zip` from the NLTK
   data page and unzip it into the NLTK data folder (`~/nltk_data/corpora/`).

3. Build the database:

   ```bash
   python build_dictionary.py
   ```

   This writes `app/src/main/assets/dictionary.db` (about 200,000 senses) and
   prints the number of entries and lemma links.

### Option B: Wiktionary (`--wiktionary`)

1. Download the English kaikki.org dump in JSONL format (one word per line):
   `https://kaikki.org/dictionary/English/kaikki.org-dictionary-English.jsonl`
   (large file, several GB).
2. Build the database from it:

   ```bash
   python build_dictionary.py --wiktionary /path/to/kaikki.org-dictionary-English.jsonl
   ```

   Only `lang_code == "en"` records are used. Noun, verb, adjective and adverb
   senses are kept in file order (most common first). Inflected forms from each
   record's `forms` list go into the lemma table.

### Database schema

```sql
CREATE TABLE entries (
    id INTEGER PRIMARY KEY NOT NULL,
    word TEXT NOT NULL,
    pos TEXT NOT NULL,            -- noun, verb, adjective, adverb
    definition TEXT NOT NULL,
    example TEXT                  -- nullable
);
CREATE INDEX index_entries_word ON entries(word);
CREATE TABLE lemmas (
    form TEXT NOT NULL,           -- inflected form, e.g. "ran"
    lemma TEXT NOT NULL,          -- base word, e.g. "run"
    PRIMARY KEY (form, lemma)
);
CREATE INDEX index_lemmas_form ON lemmas(form);
PRAGMA user_version = 1;
```

Senses are stored with increasing `id` in frequency order (most common first),
so the app reads the top 3 with `ORDER BY id ASC LIMIT 3`. WordNet has no usage
counts, so WordNet senses keep the WordNet sense order, grouped as noun, verb,
adjective, adverb. `lemmas` comes from the WordNet exception files
(`noun.exc`, `verb.exc`, `adj.exc`, `adv.exc`).

The schema must match the Room entities in
`app/src/main/java/com/pagewords/app/data/dictionary/` exactly (Room checks it
when it opens the asset). If it does not match, the app shows "Dictionary not
available" instead of crashing.

After building, run `./gradlew assembleDebug` again so the new asset goes into
the APK. If `dictionary.db` is missing, the app still works; tapping a word shows
"Dictionary not available".

## Saving, word list and export

- On the Review screen, tap or drag to select words, then tap **Save**. The words go
  to the book picked on the Scan screen (the first book is used when none was picked).
  Each word stores its meaning, part of speech, a context sentence built from the OCR
  line around the word, and an optional page number.
- Words that are not in the dictionary are saved with no meaning (shown as
  "No definition found"). If a word is already in the book, the app lists it and
  offers to update its context sentence and page number instead.
- Highlighted and underlined words on the page are found after text recognition.
  Highlights use page color (chroma compared with the paper color); underlines use
  a dark horizontal line just below the word box. Detected words start selected on
  the Review screen. A purple outline marks a highlight and a blue line marks an
  underline. Tap or drag to change the selection before saving.
- Tap a book on the Books screen to open its word list. Search by word, meaning or
  context; sort by date or A-Z; delete a word and undo.
- **Export** in the word list top bar writes `cacheDir/exports/<book>_words.csv` or
  `.txt` and opens the Android share sheet through a FileProvider. No storage
  permission is needed.
- The Review screen keeps the selection, zoom, page number and open meaning sheet
  across process death (saved instance state + SavedStateHandle).
- **About & licenses** (info icon on the Books screen) lists the open-source
  libraries and shows the WordNet 3.0 license and dictionary attribution.

## Never commit

`dictionary.db`, keystores (`*.jks`, `*.keystore`), `local.properties` and test
photos are ignored in `.gitignore`.

## Project layout

- `app/src/main/java/com/pagewords/app/data/local/`: Room entities, DAOs, database
- `app/src/main/java/com/pagewords/app/data/`: repository
- `app/src/main/java/com/pagewords/app/scan/`: pure Kotlin blur check, coordinate mapping, paper color and highlight/underline detector
- `app/src/main/java/com/pagewords/app/data/scan/`: image loading (EXIF, downsample), ML Kit wrapper, scan files, active-book store
- `app/src/main/java/com/pagewords/app/ui/books/`: Books screen and ViewModel
- `app/src/main/java/com/pagewords/app/ui/scan/`: Scan screen and ViewModel
- `app/src/main/java/com/pagewords/app/data/dictionary/`: read-only Room dictionary database, repository, lookup and stemming logic
- `app/src/main/java/com/pagewords/app/data/export/`: CSV and text export, share sheet helper
- `app/src/main/java/com/pagewords/app/ui/review/`: Review screen (zoom, pan, tap/drag selection, meaning sheet, save to book) and ViewModel
- `app/src/main/java/com/pagewords/app/ui/words/`: per-book word list (search, sort, delete with undo, export)
- `app/src/main/java/com/pagewords/app/ui/about/`: About & licenses screen, license texts
- `app/src/test/java/com/pagewords/app/scan/`: unit tests for blur score, coordinate mapping and mark detection
- `app/src/test/java/com/pagewords/app/dictionary/`: unit tests for word cleaning, suffix rules and lookup order
- `build_dictionary.py`: builds `dictionary.db` from WordNet or kaikki.org Wiktionary
- `app/src/main/java/com/pagewords/app/ui/theme/`: colors and theme
- `app/src/main/java/com/pagewords/app/ui/`: app entry and navigation
- `app/schemas/`: exported Room schemas
