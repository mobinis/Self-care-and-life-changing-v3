# Package Format v1

- Archive extension: `.bloomplugin` (standard deterministic ZIP) or unpacked folder containing identical paths.
- Required root files: `manifest.json`, `document.json` (or `manifest.entryDocument`), `SHA256SUMS.json` (or `manifest.integrityFile`).
- Optional safe files: declared `assets/*.svg` (script-free SVG only) and `docs/*.md`, all included in `SHA256SUMS.json`.
