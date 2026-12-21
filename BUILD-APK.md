# Build the APK

## GitHub Actions
1. Create a GitHub repository and upload the contents of this folder.
2. Open **Actions** and run the workflow named **Build Android APK** (or push to `main`).
3. When the run completes successfully, download the `PaperworkAI-debug-apk` artifact.
4. Extract it and install `app-debug.apk` on an Android device. Android may ask you to allow installation from that source.

## Local build
Open the project in Android Studio (JDK 17, Android SDK 35), sync Gradle, then select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

A successful source upload does not itself mean an APK was built. Confirm the workflow completed successfully and the artifact exists before installing.
