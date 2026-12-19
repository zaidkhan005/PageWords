# PageWords Rules

These rules apply to the whole project.

1. **100% offline.** The app must work with no network connection.
2. **No INTERNET permission.** The manifest must not request it. Keep
   `<uses-permission android:name="android.permission.INTERNET" tools:node="remove" />`
   in `app/src/main/AndroidManifest.xml` so that no library can add it back.
3. **No analytics and no ads.** Do not add tracking, crash reporting or advertising libraries.
4. **Free libraries only.** Use only open-source or free libraries.
5. **No cloud backup.** Keep `android:allowBackup="false"` in the manifest.
6. **No new dependencies without asking.** Ask the owner before adding a library
   that is not already in `gradle/libs.versions.toml`.
7. **Work in stages.** Stop after each stage and list what the owner must test on a device.
