# FUTURE VISION CLASSES — Android App

Official AI-powered study & mentor Android app for **FUTURE VISION CLASSES**.

## AI Setup (Direct Gemini API Key — No Firebase Needed)

Is app me ab Firebase ki koi zaroorat nahi hai — AI seedhe **`GEMINI_API_KEY`** ke through kaam karta hai.

### 1. AI Studio me APK / Preview ke liye
- AI Studio ke **Secrets panel** me `GEMINI_API_KEY` add karein aur apna Gemini API key paste karein.

### 2. GitHub se Working APK Banane ke liye (Step-by-Step)
1. Is project ko **GitHub** par push karein.
2. GitHub repository me **Settings -> Secrets and variables -> Actions -> New repository secret** kholein:
   - **Name:** `GEMINI_API_KEY`
   - **Secret:** Apna Google AI Studio Gemini API Key paste karke save karein.
3. GitHub par **Actions** tab -> **Build Android APK** -> **Run workflow** (ya push par auto-run) chalayein.
4. Green tick aane ke baad **Artifacts** me **`FutureVisionClasses-APK`** download karke **`FutureVisionClasses.apk`** install karein.

## Local Build Steps

```bash
gradle :app:assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
