# FUTURE VISION CLASSES — Android App

Official AI-powered study & mentor Android app for **FUTURE VISION CLASSES**.

## GitHub se Working AI APK Kaise Banayein (Step-by-Step)

1. Is project ko **GitHub** par push karein.
2. **Firebase AI ke liye zaroori step:** Agar AI Studio ne `app/google-services.json` ko GitHub par push nahi kiya ho, to GitHub repo me **Settings -> Secrets and variables -> Actions -> New repository secret** kholein:
   - **Name:** `GOOGLE_SERVICES_JSON`
   - **Secret:** Apni `app/google-services.json` file ka poora JSON text paste karke save karein.
3. GitHub par **Actions** tab -> **Build Android APK** -> **Run workflow** (ya push par auto-run) chalayein.
4. Green tick ✅ aane ke baad **Artifacts** me **`FutureVisionClasses-APK`** download karke **`FutureVisionClasses.apk`** install karein.

> Ya aap AI Studio ke **Settings -> Generate APK** option se bhi seedha APK bana sakte hain (wahan `app/google-services.json` pehle se maujood hai).

## Local / Android Studio Build Steps

```bash
gradle :app:assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
