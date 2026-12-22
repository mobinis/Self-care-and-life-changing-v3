# Cairn — Dependency, Asset & Compatibility Audit

## Package Management & Lockfiles

- **Web Companion (`package.json`):** Single authoritative lockfile (`bun.lock`, Bun `1.4.5`). `package-lock.json` was previously removed in Run #28. Runtime dependencies are strictly minimal (`lucide-react`, `react`, `react-dom`); build/typecheck/test tooling lives in `devDependencies` (`@tailwindcss/vite`, `@types/*`, `@vitejs/plugin-react`, `tailwindcss`, `tsx`, `typescript`, `vite`).
- **Observed Non-Blocking Warning:** Vite `8.4.4` warns about ESM syntax in `vite.config.ts` without `"type": "module"` in `package.json`. Kept unchanged (`ACCEPTED_RISK`) because CommonJS scripts such as `scripts/quality/sync-bugs-to-github-issues.js` rely on default module resolution.
- **Bundle Size:** Web `dist/` shrank from `~47 MB` to **`1.3 MB`** after deleting dead files from `public/`. Main JS chunk (`index-*.js`) is `676.46 kB` (`200.08 kB` gzip) — acceptable for a local companion, optional future split candidate.

## Android Toolchain (`native/gradle/libs.versions.toml`)

- **Core:** AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, JDK `17`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`.
- **UI & Persistence:** Compose BOM `2024.12.01`, Material 3 `1.3.1`, Navigation Compose `2.8.4`, Room `2.6.1` (schema `v5`).
- **Release Optimization:** R8 shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) enabled.
- **Dependencies Added in This Cycle:** None (`docs/site/` is zero-dependency static HTML/CSS/JS).

## Asset Cleanup Summary (`ASSET-BLOAT-01`)

| Removed Path | Size | Reason |
|---|---|---|
| `public/downloads/BloomQuest-App-Release.zip` | `23 MB` | Legacy duplicate archive; zero code/CI/test refs; copied into `dist/`. |
| `public/assets/aistudio/` (101 files) | `22 MB` | Unreferenced old screenshots, HTML reports, JSONs, and notes; copied into `dist/`. |
| `src/assets/images/` (12 legacy JPGs) | `7.9 MB` | Zero references in web or native code; the 4 active Cairn illustrations live in `native/app/src/main/res/drawable-nodpi/` (`3.6 MB`). |

## GitHub Actions Workflows

- `.github/workflows/repo-checks.yml` — Node 24-era actions (`checkout@v7`, `setup-node@v6`, `setup-bun@v2` pinned `1.4.5`).
- `.github/workflows/cairn-qa-emulator.yml` — Split `web-companion` and `android-static-and-jvm` lanes; API 26/34/35 matrix; chaos exploration.
- `.github/workflows/native.yml` — Debug APK, verification gates, lint, unit tests.
- `.github/workflows/pages.yml` — **Added** to deploy `docs/site/` to GitHub Pages (`actions/configure-pages@v5`, `actions/upload-pages-artifact@v3`, `actions/deploy-pages@v4`).
