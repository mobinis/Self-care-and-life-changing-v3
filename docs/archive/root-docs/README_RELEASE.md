# BloomQuest — Standalone Release & Mobile Install Guide

All GitHub Actions and CI workflows have been completely removed from this repository.
All inbuilt AI / SmolLM / ONNX neural dependencies have been completely removed.

---

## 1. Release Files Marked in the Root Directory

- **`bloomquest-release.zip`** (6.0 MB)
  - Full production build containing `index.html`, PWA offline service worker (`sw.js`), web manifest (`manifest.webmanifest`), and all optimized JavaScript, CSS, and sound assets.
- **`bloomquest-dist-web.zip`** (6.0 MB)
  - Pre-packaged standalone web release ready to extract or wrap.

---

## 2. Instant 1-Tap Installation on Android Phone (No PC Needed)

You can install BloomQuest directly onto your Android phone as a standalone offline app in 10 seconds:

1. Open **Chrome** on your phone.
2. Open your live app link:
   `https://ais-pre-irql7fg2bhexqo7o6p4zlp-667504598487.asia-northeast1.run.app`
3. Tap the **3 vertical dots menu** (⋮) in the top-right corner of Chrome.
4. Tap **"Install app"** (or **"Add to Home screen"**).
5. Tap **Install**.
6. The BloomQuest 8-bit sprout icon will appear directly on your Android app drawer / home screen.
7. **It works 100% offline**: the built-in Service Worker precaches all 40 assets automatically. You can turn on Airplane mode and open the app anytime.

---

## 3. Converting `bloomquest-release.zip` to a Standalone `.apk` File

If you specifically require an `.apk` installer file:

1. **Option 1 — Website 2 APK Builder (Windows / Wine / Phone APK Creator)**:
   - Download or extract `bloomquest-release.zip`.
   - Point the tool to the extracted directory containing `index.html`.
   - Set App Name: `BloomQuest`, Package: `com.selfcarehero.app`.
   - Click "Generate APK" to output your signed `.apk`.

2. **Option 2 — Native Android Studio**:
   - The native source project remains in `/app` and `/android`.
   - Open `/app` or `/android` in Android Studio and select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
