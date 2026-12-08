# Package Format v1 (Dual Normalized Support)

- Archive extension: `.bloomplugin` (standard deterministic ZIP) or unpacked folder containing identical paths; both normalize to `PluginPackageBundle`.
- Supported layouts:
  1. **S2 Declarative Package Layout**: `manifest.json` (`formatVersion: 1`), `graph/{screens,workflows,selectors,commands}.json`, `SIGNATURE_STATUS.txt`, `checksums.sha256`, plus optional/validated `assets/*.svg`, `migrations/README.md`, `docs/*.md`, `tests/*.json`.
  2. **Native v1 Builder Layout**: `manifest.json` (`schemaVersion: 1`, `tier: 1|2`), `document.json`, `SHA256SUMS.json`, plus optional/validated `assets/*.svg` and `docs/*.md`.
