# Paperwork AI — Android MVP

Paperwork AI helps users turn confusing letters and documents into a plain-language overview and a checklist of things to verify.

## Included
- Native Android app using Kotlin and Jetpack Compose
- Pick a photo from the gallery and extract text using on-device Google ML Kit OCR
- Paste/edit extracted text manually
- Local, rule-based document classification and suggested next steps
- Date-pattern detection (a candidate date, not guaranteed to be a deadline)
- Local document history stored in SharedPreferences
- Rename/delete documents, deadline list, language preference, privacy notes
- GitHub Actions workflow to build a debug APK

## Important limitations
This is an MVP, not a production-ready legal assistant. It does **not** call a generative AI model; summaries and checklists are deterministic rules and must be checked against the original document. No AI API key or backend is included. PDF import, cloud sync, accounts, subscription payments, automatic calendar notifications, server-side processing, and Play Store release signing are not included. Text is stored locally in app preferences; Android backup is disabled.

## Build locally
- Android Studio with JDK 17
- Android SDK 35
- Gradle 8.9 (or use Android Studio's Gradle integration)
- Open the repository root and build the `app` debug variant, or run `gradle assembleDebug`.

The project does not include a Gradle wrapper JAR. GitHub Actions installs Gradle 8.9 and builds the debug APK on pushes to `main` or when manually triggered.
