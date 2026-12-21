# Repository structure check

The repository root must contain all of these paths:

- `settings.gradle.kts` (includes `:app`)
- `build.gradle.kts`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/paperworkai/app/MainActivity.kt`
- `.github/workflows/android-apk.yml`

When uploading individual files through GitHub's web interface, create the directories above and place each file at its listed path. In particular, do not place `MainActivity.kt`, `AndroidManifest.xml`, `styles.xml`, or the app module's `build.gradle.kts` in the repository root.

The GitHub Actions workflow runs `gradle assembleDebug` and uploads `app/build/outputs/apk/debug/app-debug.apk` as the `PaperworkAI-debug-apk` artifact.
