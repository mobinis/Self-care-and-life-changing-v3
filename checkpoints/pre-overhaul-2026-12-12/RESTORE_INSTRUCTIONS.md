# Pre-Overhaul Durable Recovery Checkpoint (`2026-12-12`)

- **Created At:** `2026-12-12T14:01:55Z` (`2026-12-12T06:01:55-08:00`)
- **Workspace Path:** `/app/applet`
- **VCS / Sync Status:** `.git` directory is **ABSENT** (`NO_GIT`); `gh` CLI is **ABSENT**; upstream GitHub sync is **UNCONFIRMED / NOT RUN**.
- **Previous Session Artifacts:** Previous `/app/.cairn-checkpoints/pre-audit-2026-12-11/` and `/tmp/cairn-checkpoints/` lived outside `/app/applet/` and did not survive container restart (`13:31Z`). `/public/downloads/Cairn-v3.5.0-debug.apk` (`.gitignore` `*.apk`) was likewise excluded from snapshot persistence, while `public/downloads/Cairn-v3.5.0-debug.apk.sha256`, `mirrors.json`, and existing ZIP archives under `public/downloads/` remained intact.
- **114-File Claim Reconciliation:** Because `.git` is absent, there is no local git diff tree against an earlier baseline commit; the workspace contains `1,572` tracked/untracked project files (excluding `node_modules/`, `dist/`, `.playwright-cli/`, and `checkpoints/`), all checksummed in `WORKSPACE_SHA256SUMS.txt`. All `7/7` Web alarm-lock files (`npm run verify:alarm-lock`) match their baseline SHA-256 digests (`exit 0`).
- **Two-Track Phase Naming Resolution:**
  - **App Track (`App Phase 1–5`):** Core Cairn / Time Blocking / Mind Map / Life Systems / Insights / Settings (`2026-12-09_0650_phase5-area3-and-closeout.md`, Milestones 1–16).
  - **BloomPlugin Track (`BloomPlugin Phase 1–8`):** Declarative `.bloomplugin` runtime, Visual Builder, Multi-Screen Route Manager (`Phase 5`), Tier-3 Host Slots (`Phase 6`), Appearance & Media (`Phase 7`), Full Parity (`Phase 8`, Milestones 17–23).
- **Archive File:** `cairn-workspace-pre-overhaul-2026-12-12.tar.gz` (`146 MB`, `1,572` files)
- **Archive Checksum:** See `ARCHIVE.sha256` (`sha256sum -c ARCHIVE.sha256` -> `OK`)
- **Per-File Manifest & Checksums:** `MANIFEST_FILES.txt` + `WORKSPACE_SHA256SUMS.txt` (`1,572 / 1,572 OK`)

## Exact Restore Instructions

```bash
# 1. Verify archive integrity before touching anything
cd /app/applet/checkpoints/pre-overhaul-2026-12-12
sha256sum -c ARCHIVE.sha256

# 2. Extract into a clean staging directory first to inspect before overwriting
mkdir -p /tmp/cairn-restore-stage
tar -xzf /app/applet/checkpoints/pre-overhaul-2026-12-12/cairn-workspace-pre-overhaul-2026-12-12.tar.gz -C /tmp/cairn-restore-stage

# 3. Verify all 1,572 restored files match recorded checksums
(cd /tmp/cairn-restore-stage && sha256sum -c /app/applet/checkpoints/pre-overhaul-2026-12-12/WORKSPACE_SHA256SUMS.txt)

# 4. Apply back into /app/applet (preserving node_modules and checkpoints)
tar -xzf /app/applet/checkpoints/pre-overhaul-2026-12-12/cairn-workspace-pre-overhaul-2026-12-12.tar.gz -C /app/applet
```
