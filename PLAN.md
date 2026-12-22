# PageWords — Plan

## What the app does

PageWords is an Android app for people who read physical books. The reader photographs a page. The app:

1. Reads the text on the photo with ML Kit text recognition (bundled model, works offline).
2. Finds highlighted or underlined words on the page.
3. Shows the meaning of each word from an offline dictionary (`assets/dictionary.db`).
4. Saves the word, meaning, part of speech, the sentence around it and an optional page
   number to the word list of that book.

## Main parts

- **Single activity** (`MainActivity`) with Jetpack Compose and Navigation Compose.
- **Books screen**: list of books, add a book, tap and hold a book to rename or delete it.
- **Book screen** (later): word list of one book.
- **Capture flow**: CameraX preview, take a photo or import from the gallery, run ML Kit
  text recognition, blur check, review screen with a box around every detected word.
- **Highlight/underline detection**: use text word boxes to find underlined words
  (dark horizontal line below the box) and page color to find highlighted words
  (chroma compared with the estimated paper color).
- **Dictionary lookup**: read-only Room database copied from `assets/dictionary.db`
  (built by `build_dictionary.py` from WordNet or kaikki.org Wiktionary). Exact match,
  then lemma table, then suffix fallback. Shows part of speech, top 3 definitions and
  an example in a bottom sheet.
- **ViewModel + repository**: UI talks to ViewModels, ViewModels talk to
  `BookRepository`, the repository uses Room.

## Data

User database `pagewords.db` (Room, version 1):

- `books`: `id`, `name`, `createdAt`
- `saved_words`: `id`, `bookId`, `word`, `meaning`, `partOfSpeech`,
  `contextSentence`, `pageNumber` (nullable), `createdAt`
  - Unique index on (`bookId`, `word`): one word is saved once per book.
  - Foreign key `bookId -> books.id` with `ON DELETE CASCADE`: deleting a book
    deletes its words.

Room schemas are exported to `app/schemas/` and committed to git.

## Offline

- No INTERNET permission. The manifest removes it with `tools:node="remove"`
  in case a library adds it.
- No analytics, no ads, no cloud backup (`allowBackup=false`).
- ML Kit text recognition uses the bundled model, so no model download is needed.
- The dictionary is a local asset. `app/src/main/assets/dictionary.db` is not in git.

## Stages

Each stage stops and gives the owner a list of things to test.

1. **Stage 1 — Project + Books** (done): project setup, Gradle dependencies,
   Room database, repository, ViewModel, Books screen (list, create, long-press
   rename/delete with confirmation), edge-to-edge insets.
2. **Stage 2 — Camera capture + review v0** (done): Scan screen with CameraX preview,
   capture button, active-book selector (remembers the last book), camera permission
   handling, gallery import with the photo picker. ML Kit text recognition (bundled)
   runs on the photo; EXIF rotation is applied and large photos are downsampled. Review
   screen shows the photo with a box around every detected word. Blur check (variance
   of Laplacian) and "No text found" each show a Retake prompt. Unit tests cover the
   blur score and coordinate mapping. No highlight/underline detection yet.
3. **Stage 3 — Offline dictionary** (done): `build_dictionary.py` (WordNet via nltk,
   or `--wiktionary` for kaikki.org JSONL), read-only Room database opened with
   createFromAsset, DictionaryRepository with lowercase/punctuation strip, exact
   match, lemma table and suffix fallback (-s, -es, -ies, -ed, -ing, -ly). Review
   screen: tap to toggle a word, drag to select a range, pinch-zoom and pan, bottom
   sheet with top 3 meanings in a part of speech and example. Unit tests for the
   lemma and stemming logic. Missing dictionary.db shows a clear message.
4. **Stage 4-5 — Save, word list, export, About** (done, branch `step-4-5-final`):
   save selected words to the active book with meaning, part of speech, context
   sentence and optional page number; words not in the dictionary can still be
   saved; existing words offer a context update. Word list per book (search, delete
   with undo, sort by date or A-Z). CSV and text export to the cache dir, shared
   through a FileProvider. Review state kept across process death. About & licenses
   screen with open-source licenses and WordNet attribution. GitHub repo
   `PageWords` created (now public).
5. **Stage 6 — Highlight and underline detection** (done, branch `step-6-highlights`):
   pure Kotlin `MarkDetector` and `PaperStats` find highlighted and underlined words
   on the Review screen from the page pixels. Detected words start selected, marked
   with a purple outline (highlight) or blue line (underline), and can still be
   changed by tap or drag. Unit tests cover the detector. Polish is done: the
   manifest removes ACCESS_NETWORK_STATE as well as INTERNET, and the docs match
   the public repo. Debug and release builds, all 47 unit tests and lint pass.

## Not yet built

- Threshold tuning for highlight/underline detection after tests on real photos.
- Release signing: the release APK is unsigned until a keystore is added.
- No home-screen widget, no cloud sync (by rule: fully offline).
- `dictionary.db` is not in git; see README to build it.
