# FUTURE VISION CLASSES — Android App

Official AI-powered study & mentor Android app for **FUTURE VISION CLASSES**.

## GitHub se APK Kaise Banayein (Step-by-Step)

1. Is project ko **GitHub** par push karein (AI Studio ke GitHub Push option se).
2. GitHub par apni repository kholein aur upar **Actions** tab par click karein.
3. Left side me **Build Android APK** workflow select karein. Har push par yeh automatically start hota hai (ya **Run workflow** button dabakar manually chalayein).
4. Build complete hone par (green tick ✅ aane ke baad) us run ko kholein.
5. Sabse neeche **Artifacts** section me **`FutureVisionClasses-APK`** download karein aur ZIP extract karke **`FutureVisionClasses.apk`** phone me install karein.

> Agar kisi wajah se `.github/workflows/build-apk.yml` repo me show na ho, to repo ke **Actions -> New workflow -> set up a workflow yourself** me `.github/workflows/build-apk.yml` ka content paste karke commit kar dein — turant APK build ho jayega.

## Local / Android Studio Build Steps

```bash
gradle :app:assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
