# MYLIVO Job Manager — Android WebView project

This Android Studio project packages the supplied `Mylivo Job Manager.html` as a local offline WebView app.

## Included
- Original HTML app copied to `app/src/main/assets/index.html` without changing its task-management logic or UI.
- JavaScript + DOM storage enabled so tasks and column widths persist in the app's WebView storage.
- Android file picker support for Restore Backup.
- Save-file dialog bridge for the HTML app's Blob-based Excel, Word and JSON backup exports.
- Android Print Framework bridge for the app's PDF/print reports (choose **Save as PDF** in the Android print screen).
- No Internet permission: the HTML app is bundled locally and does not need a network connection.

## Build an APK
1. Install Android Studio (JDK 17 is required) from https://developer.android.com/studio.
2. Open this project folder in Android Studio: `MYLIVO_Job_Manager_Android`.
3. Allow Android Studio to sync Gradle and install Android SDK Platform 35 / Build Tools if prompted.
4. Choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. When complete, use the notification's **locate** link. The APK is normally at `app/build/outputs/apk/debug/app-debug.apk`.
6. Transfer the APK to your Android phone and install it. Android may ask permission to install unknown apps for the app used to open the APK.

## Important data note
Tasks are stored in this app's private WebView local storage. They do not automatically sync with the website or another phone. Use **Backup Data** regularly and keep the JSON backup somewhere safe. Uninstalling the app or clearing its app data can erase locally stored tasks.

## App details
- App name: MYLIVO Job Manager
- Application ID: `com.mylivo.jobmanager`
- Version: 1.0
- Minimum Android: 7.0 (API 24)
- Target SDK: 35

The project source is provided; an APK has not been compiled in this environment because Android SDK/Gradle build tools are not installed here. Build it in Android Studio using the steps above.
