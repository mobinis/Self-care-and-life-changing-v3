# Pre-Audit Durable Recovery Checkpoint (`2026-12-13`)

- **Created At:** `2026-12-13T08:40:20Z` (`2026-12-13T00:40:20-08:00`)
- **Workspace Path:** `/app/applet`
- **VCS / Sync Status:** `.git` directory is **ABSENT** (`NO_GIT`); `gh` CLI is **ABSENT**; upstream GitHub sync is **UNCONFIRMED / NOT RUN**.
- **Available Host Tools:** `node v22.23.5`, `npm 10.9.9`, `tsx`, `playwright-cli`, `git`, `openssl`, `python3`, `tar`, `sha256sum`.
- **Blocked Host Tools:** `java`, `javac`, `gradle`, `adb`, `apksigner`, `.local-signing/` keystore absent (`BLOCKED`).
- **Existing Backups Preserved:**
  - `/app/applet/checkpoints/pre-overhaul-2026-12-12/` (`1,572` files)
  - `/app/applet/checkpoints/pre-s14-2026-12-12/` (`953` files)
- **Inventory Reconciliation ("114 Edited Files" Claim):** Because `.git` is absent (`NO_GIT`), no local git commit/diff tree exists to prove an exact "114 edited files" delta. Live project inventory at checkpoint time contains **`1,732` files** (including `kt_main=110`, `kt_test=37`, `ts_src=177`, `tests=62`, docs, public assets, `app/`, `android/`, `server/`, `scripts/`), excluding `node_modules/`, `dist/`, `.playwright-cli/`, and `checkpoints/`.
- **Archive File:** `cairn-workspace-pre-audit-2026-12-13.tar.gz` (`173 MB`, `1,732` files)
- **Archive Checksum:** See `ARCHIVE.sha256` (`sha256sum -c ARCHIVE.sha256` -> `OK`)
- **Per-File Manifest & Checksums:** `MANIFEST_FILES.txt` + `WORKSPACE_SHA256SUMS.txt` (`1,732 / 1,732` verified `OK` after staging extract)

## Exclusions
- `node_modules/`
- `dist/`
- `.playwright-cli/`
- `checkpoints/`

## Exact Restore Instructions

```bash
# 1. Verify archive integrity before modifying anything
cd /app/applet/checkpoints/pre-audit-2026-12-13
sha256sum -c ARCHIVE.sha256

# 2. Extract into a clean staging directory first to verify every file checksum
rm -rf /tmp/cairn-restore-stage && mkdir -p /tmp/cairn-restore-stage
tar -xzf /app/applet/checkpoints/pre-audit-2026-12-13/cairn-workspace-pre-audit-2026-12-13.tar.gz -C /tmp/cairn-restore-stage
(cd /tmp/cairn-restore-stage && sha256sum -c /app/applet/checkpoints/pre-audit-2026-12-13/WORKSPACE_SHA256SUMS.txt)

# 3. Apply back into /app/applet (preserving node_modules and checkpoints)
tar -xzf /app/applet/checkpoints/pre-audit-2026-12-13/cairn-workspace-pre-audit-2026-12-13.tar.gz -C /app/applet
rm -rf /tmp/cairn-restore-stage
```
