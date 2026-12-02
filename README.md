# FUTURE VISION CLASSES — Android App

Official AI-powered study & mentor Android app for **FUTURE VISION CLASSES**.

## How to Build the APK from GitHub

1. Push this repository to GitHub (on the `main` or `master` branch).
2. Open your repository on GitHub and click the **Actions** tab.
3. Select the **Build Android APK** workflow (it starts automatically on every push, or click **Run workflow**).
4. Once the green checkmark finishes, scroll down to **Artifacts** and download **`FutureVision-APK`**.
5. Extract the ZIP to get `app-debug.apk` (signed with the Firebase-registered keystore so Gemini AI Chat, Quiz Mode, and App Check work out of the box) and install it on Android phones.

## Local Build Instructions (Android Studio / Terminal)

```bash
# 1. Restore the keystore from the tracked base64 file (first time only)
base64 -d debug.keystore.base64 > debug.keystore

# 2. Build the APK
./gradlew :app:assembleDebug
```

Output APK path:
`app/build/outputs/apk/debug/app-debug.apk`
