# BloomQuest — Release & Deployment Checklist

**Document Authority:** Section 10 & 13 of BloomQuest Canonical Product Specification  
**App Version:** v1.6.0  
**Target Formats:** Offline PWA & Hybrid Android APK  

---

## 1. Pre-Release Quality Gates

Every candidate release must pass all checks before tagging or deploying:

- [ ] **1. Automated Test Suite**:
  - Run `npm test`
  - Result: 22/22 unit tests passing, 0 failures.
- [ ] **2. Type Integrity**:
  - Run `npm run lint` (`tsc --noEmit`)
  - Result: 0 errors, 0 warnings.
- [ ] **3. Production Web Bundle**:
  - Run `npm run build`
  - Verify `/dist` directory contains valid `index.html`, hashed assets, and PWA manifest.
- [ ] **4. Security & Credential Audit**:
  - Verify `.env.example` contains only public templates, zero private keys.
  - Verify no private signing keys or developer credentials in repository.
  - Verify no personal user journal entries or photos committed to Git.
- [ ] **5. Offline Verification**:
  - Verify app loads and operates completely offline with network disconnected.
  - Verify procedural Web Audio chimes and brown noise synthesize without CDN assets.
- [ ] **6. Storage & Backward Compatibility**:
  - Test upgrading from earlier schema versions (v1 to v18) to ensure smooth migration to v19+.
  - Verify 10-slot snapshot backup and full JSON export/import works reliably.

---

## 2. Android APK Packaging Workflow

1. Ensure the web bundle is freshly built:
   ```bash
   npm run build
   ```
2. Sync web assets into the Capacitor Android project:
   ```bash
   npx cap sync android
   ```
3. Verify Android permissions in `android/app/src/main/AndroidManifest.xml`:
   - `android.permission.VIBRATE` (Haptics)
   - `android.permission.WAKE_LOCK` (Timer continuity)
   - `android.permission.POST_NOTIFICATIONS` (Local scheduled reminders)
4. Trigger GitHub Actions workflow `.github/workflows/build-apk.yml` or run Gradle locally:
   ```bash
   cd android && ./gradlew assembleDebug
   ```
5. Verify output APK location:
   `android/app/build/outputs/apk/debug/app-debug.apk`
6. Verify SHA-256 checksum generation for release verification.
