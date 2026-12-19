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
- **Capture flow** (later): CameraX preview, take a photo, run ML Kit text recognition.
- **Highlight/underline detection** (later): use text line positions to find underlined
  words, and page color/brightness to find highlighted words.
- **Dictionary lookup** (later): read-only SQLite database in `assets/dictionary.db`.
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

1. **Stage 1 — Project + Books** (current): project setup, Gradle dependencies,
   Room database, repository, ViewModel, Books screen (list, create, long-press
   rename/delete with confirmation), edge-to-edge insets.
2. **Stage 2 — Camera capture**: CameraX preview, take a page photo, confirm or retake.
3. **Stage 3 — Text recognition + highlight/underline detection**: run ML Kit on the
   photo, find marked words and their sentences.
4. **Stage 4 — Offline dictionary**: add `dictionary.db`, look up words, show meaning
   and part of speech.
5. **Stage 5 — Book word list**: save a found word to the current book, view saved
   words per book, optional page number.
6. **Stage 6 — Review**: error states, polish, release build check.

## Not in this stage

- No book detail screen yet: tapping a book does nothing for now.
- No camera, ML Kit or dictionary code yet. Those dependencies are added and ready.
