# Repository structure check

The repository root must contain all of these paths:

- `settings.gradle.kts` (includes `:app`)
- `build.gradle.kts`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/paperworkai/app/MainActivity.kt`
- `.github/workflows/android-apk.yml`

If uploading through GitHub's web interface, upload the **contents** of this folder, including the complete `app/` directory, not just the root Gradle files and documentation.

The GitHub Actions workflow runs `gradle assembleDebug` and uploads `app/build/outputs/apk/debug/app-debug.apk` as the `PaperworkAI-debug-apk` artifact.
