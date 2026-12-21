# Build the APK

## GitHub Actions
Push to `main` or run **Build Android APK** from the **Actions** tab. After a successful run, download the `PaperworkAI-debug-apk` artifact, extract it, and install `app-debug.apk` on an Android device. Android may ask you to allow installation from that source.

## Local build
Open the repository root in Android Studio (JDK 17, Android SDK 35), sync Gradle, then select **Build > Build Bundle(s) / APK(s) > Build APK(s)**. From a terminal, run `gradle assembleDebug`.

A successful source upload does not itself mean an APK was built. Confirm the workflow completed successfully and the artifact exists before installing.
