# FUTURE VISION CLASSES — Android App

Official AI-powered study & mentor Android app for **FUTURE VISION CLASSES**.

## GitHub se APK Kaise Banayein (Step-by-Step)

1. Is project ko **GitHub** repository par push karein (AI Studio ke GitHub push option se ya git push se).
2. GitHub par apni repository kholein aur upar **Actions** tab par click karein.
3. Left side me **Build Android APK** workflow select karein. Har push par yeh automatically start hota hai (ya **Run workflow** button se manually start karein).
4. Build complete hone par (green tick ✅ aane ke baad) us workflow run ko open karein.
5. Sabse neeche **Artifacts** section me **`FutureVisionClasses-APK`** par click karke ZIP download karein.
6. ZIP extract karein — aapko **`FutureVisionClasses.apk`** milega, jise Android phone me install kar sakte hain.

## Local / Android Studio Build Steps

```bash
# 1. Restore keystore (first time only)
base64 -d debug.keystore.base64 > debug.keystore

# 2. Build APK
chmod +x gradlew
./gradlew :app:assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
