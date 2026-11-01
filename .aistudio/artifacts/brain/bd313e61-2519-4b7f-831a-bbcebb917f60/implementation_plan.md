# Package Web Preview into Android APK

Bridge the AI Studio web preview and the Android APK so that the installed application on Android phones is 100% identical in design, features, and ergonomics to the live AI Studio preview.

---

### User Decision
- **Selected Architecture**: Package the React 19 web preview directly into the Android APK.
- **Goal**: What the user sees and interacts with in AI Studio (4-tab Sage Sanctuary navigation, floating `+` quick action sheet, Progression Lab, Workouts, Reading Hub, Digital Wellbeing, Impact Tracker, and Visual Analytics) will be the exact application rendered inside the Android APK.

---

### Architecture & Technical Design

```
┌─────────────────────────────────────────────────────────────┐
│                 REACT 19 + VITE WEB APP                     │
│    (src/ — 4-tab Sage Sanctuary, Progression Lab, etc.)     │
└──────────────────────────────┬──────────────────────────────┘
                               │ npm run build (base: './')
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                   COMPILED WEB BUNDLE                       │
│      dist/ (HTML, JS bundles, CSS, local SVG assets)        │
└──────────────────────────────┬──────────────────────────────┘
                               │ Copied to APK assets
                               ▼
┌─────────────────────────────────────────────────────────────┐
│            ANDROID APK ASSET STORE (Offline)                │
│                 app/src/main/assets/web/                    │
└──────────────────────────────┬──────────────────────────────┘
                               │
                               ▼
┌─────────────────────────────────────────────────────────────┐
│              NATIVE ANDROID CONTAINER (app/)                │
│  • Edge-to-edge hardware accelerated Android WebView        │
│  • androidx.webkit.WebViewAssetLoader (secure origin)       │
│  • 100% offline persistence (localStorage / IndexedDB)     │
│  • Full Web Audio API tone synthesis and haptics            │
│  • Native Android back-button handling                      │
└─────────────────────────────────────────────────────────────┘
```

---

### Step-by-Step Implementation Steps

1. **Vite Configuration for Embedded Asset Resolution**:
   - Update `vite.config.ts` to include `base: './'` so all script and asset URLs are relative, allowing them to load properly under Android asset paths without root-domain collisions.

2. **Android WebView Container in `MainActivity.kt`**:
   - Update `MainActivity.kt` to embed a full-screen, edge-to-edge hardware-accelerated `WebView`.
   - Configure `WebViewAssetLoader` with `AssetsPathHandler("web")` mapped to domain `https://appassets.androidplatform.net/`.
   - Enable `javaScriptEnabled = true`, `domStorageEnabled = true`, `databaseEnabled = true`, and smooth touch scrolling.
   - Implement Android back-button interception: pressing back navigates the web history or returns to the Today screen before exiting.

3. **Android Dependencies & Manifest**:
   - Add `implementation(libs.androidx.webkit)` (or `androidx.webkit:webkit:1.12.1`) to `app/build.gradle.kts`.
   - Verify `AndroidManifest.xml` has edge-to-edge display and hardware acceleration enabled.

4. **Asset Synchronization & Build Automation**:
   - Pre-build and populate `app/src/main/assets/web/` from `dist/` so the repository always contains the pre-bundled assets.
   - Update `.github/workflows/build-apk.yml` to automatically run `npm ci && npm run build` and synchronize `dist/` into `app/src/main/assets/web/` prior to `./gradlew assembleDebug`.

5. **End-to-End Verification**:
   - Run `npm run build` to verify clean frontend compilation.
   - Run `./gradlew clean && ./gradlew assembleDebug` to verify that the APK compiles, packages the web assets, signs cleanly, and succeeds.
   - Package the updated files into the downloadable zip archive.
