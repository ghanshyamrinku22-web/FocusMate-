# FocusMate — Native Android App (Kotlin + Jetpack Compose + Room)

Free, privacy-first study productivity app for students. Zero ads, zero subscriptions, and 100% local Room database storage.

## Free Cloud APK Build (Android Phone / Tablet — No PC Required)

This repository includes `.github/workflows/android.yml`, which automatically builds a debug APK on GitHub's free Ubuntu servers (JDK 17 + Android SDK 35 + Gradle 8.9). No signing keystore is required.

1. Create a free GitHub account at https://github.com and create a new **Public** repository named `FocusMate`.
2. Unzip `FocusMate-Android-Kotlin-Compose.zip` on your Android device and upload the files inside `FocusMate-Android/` (including `.github/workflows/android.yml`) to your repository.
3. Open the **Actions** tab in your GitHub repository.
4. Select **Build FocusMate Debug APK** and tap **Run workflow** (or wait for the automatic run triggered by your upload).
5. Once the green checkmark appears (~3–5 minutes), scroll down to **Artifacts** and tap **FocusMate-debug-apk** to download the ZIP containing `app-debug.apk`.
6. Extract `app-debug.apk` and tap it to install FocusMate on your Android device (allow "Install unknown apps" for your Files app if prompted).

## Local Build in Android Studio (Optional)
- Android Studio Ladybug (2024.2+) with JDK 17 and Android SDK 35.
- Run unit tests: `./gradlew testDebugUnitTest`
- Build debug APK: `./gradlew assembleDebug`
