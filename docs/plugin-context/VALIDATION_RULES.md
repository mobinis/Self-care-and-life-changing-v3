# Validation Rules (Authoritative Native Validator)

- **JSON Strictness**: `ignoreUnknownKeys = false`, `isLenient = false`, strict UTF-8 decoding, duplicate JSON keys rejected (`DUPLICATE_JSON_KEY`).
- **Archive & Folder Safety**: Rejects `..`, leading `/`, `\`, NUL, hidden dotfiles (`.`), symlinks (`SYMLINK_PROHIBITED` via `Files.isSymbolicLink` + ZIP central directory `S_IFLNK`), duplicate paths, zip bombs (> `262144` bytes or compression ratio > `25`), > `32` files, forbidden extensions (`apk, aab, dex, jar, so, elf, dll, exe, sh, bat, cmd, ps1, js, mjs, cjs, ts, tsx, jsx, html, htm, xhtml, class, wasm, py, rb, pl, php, kt, java`), binary ELF/DEX/PK headers, network URLs, and `<script` tags.
- **Manifest & Capability Broker**: Only `plugin.metadata, plugin.storage, plugin.themeTokens, plugin.localComputation` are permitted. `networkAllowed`, `alarmsAllowed`, `notificationsAllowed`, `backgroundWorkAllowed` must all be `false`.
- **Graph Bounds**: Max `48` nodes, `64` edges, `24` variables, DAG depth <= `10`, zero cycles (`GRAPH_CYCLE_PROHIBITED`), zero self-loops (`SELF_LOOP`), strict port type & field type matching.
- **Checksums**: Every package entry except `SHA256SUMS.json` must match its 64-char SHA-256 hex digest.
