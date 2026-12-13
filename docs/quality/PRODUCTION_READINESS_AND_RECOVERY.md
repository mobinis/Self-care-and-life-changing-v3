# Production Readiness and Recovery Guide

## 1. Release Readiness Summary
- **Primary Platform:** Native Android (Kotlin / Jetpack Compose).
- **Secondary Surface:** Web Preview / Parity PWA (React 19 / Vite 6).
- **Current Version:** `3.5.0` (versionCode `36`).
- **Target Device:** Samsung Galaxy M31s (Android 12 One UI 4.1, 360x800 dp).

---

## 2. Protected Boundaries and Immutable Checkpoints
To prevent regressions and protect user trust, the following boundaries must remain immutable unless explicitly authorized by the user:

1. **Alarm Subsystem & Bridges:**
   - 7 locked files monitored by `scripts/verify-alarm-lock.mjs`.
   - Never edit without updating SHA-256 baseline and running unit regression suites.
2. **Database Schemas:**
   - `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/4.json` (Room v4).
   - `src/services/storagePersistence.ts` (`STORAGE_VERSION = 25`).
3. **Safety Checkpoints:**
   - `checkpoints/pre-audit-2026-12-13/` (SHA-256 archive and file manifest).
   - `checkpoints/pre-overhaul-2026-12-12/`.
   - `checkpoints/pre-s14-2026-12-12/`.

---

## 3. Disaster Recovery and Rollback Procedures

### Procedure A: Restoring from Pre-Audit Checkpoint
If an unintended file change occurs:
```bash
# 1. Verify checkpoint archive integrity
sha256sum -c checkpoints/pre-audit-2026-12-13/ARCHIVE.sha256

# 2. Extract clean baseline files
tar -xzf checkpoints/pre-audit-2026-12-13/snapshot.tar.gz -C /app/applet/

# 3. Verify alarm integrity
npm run verify:alarm-lock

# 4. Re-run complete test suite
npm test
```

### Procedure B: Database Corruption Recovery
If client-side persistence detects corruption:
1. `StoragePersistenceService` automatically attempts recovery from Layer 2 (`localStorage`).
2. If both layers fail, user is prompted to import their latest Storage Access Framework (SAF) JSON backup.
3. Backup imports require SHA-256 checksum verification before overwriting database records.

---

## 4. Pre-Deployment Verification Checklist
- [x] Run `npm run verify:alarm-lock` -> All 7 files match baseline SHA-256.
- [x] Run `npx tsc --noEmit` -> 0 errors.
- [x] Run `npm test` -> 461 tests passing across 57 suites.
- [x] Run `node scripts/validate-quality-catalog.mjs` -> 1,450 checks valid.
- [x] Run Playwright browser viewport check on 360x800 -> 0 horizontal overflow.
