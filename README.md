# PageWords

PageWords helps you learn words from physical books. Photograph a page. The app finds
the words you highlighted or underlined. It shows the meaning from an offline
dictionary. It saves the word to that book's word list.

The app works fully offline.

## Status

- Stage 1 (branch `step-1-books`): project setup, Room database, Books screen.
- Later stages: camera capture, text recognition, highlighted word detection,
  dictionary lookup and the book word list. See [PLAN.md](PLAN.md).

## Rules

See [RULES.md](RULES.md).

## Tech

- Kotlin, Jetpack Compose, Material 3
- Single activity, ViewModel + repository, Room, Navigation Compose
- minSdk 26, targetSdk 35
- CameraX and ML Kit text recognition (bundled model): added in Gradle, used in later stages
- Room schemas are exported to `app/schemas/`

## Build

Needs JDK 17 and Android SDK platform 35 with build-tools 35.0.0.

```bash
./gradlew assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

Set `ANDROID_HOME` to your Android SDK folder, or create a local
`local.properties` file with `sdk.dir=/path/to/Android/Sdk` (not committed).

The offline dictionary file `app/src/main/assets/dictionary.db` is not in git
(see `.gitignore`).

## Project layout

- `app/src/main/java/com/pagewords/app/data/local/`: Room entities, DAOs, database
- `app/src/main/java/com/pagewords/app/data/`: repository
- `app/src/main/java/com/pagewords/app/ui/books/`: Books screen and ViewModel
- `app/src/main/java/com/pagewords/app/ui/theme/`: colors and theme
- `app/src/main/java/com/pagewords/app/ui/`: app entry and navigation
- `app/schemas/`: exported Room schemas
