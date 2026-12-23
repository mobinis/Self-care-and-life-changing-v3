# Cairn Curated Resources & Research Packs — Canonical Data Ownership

- **Phase:** Prompt 6 — Canonical curated-resource and research-pack model
- **Date:** 2026-12-23
- **Room Schema:** Unchanged (`v5`).
- **AppState Schema Version:** Unchanged (`v = 23`). All new fields are additive, optional/nullable, and default safely for legacy snapshots and backups.

---

## 1. Canonical Stores vs Read-Only Projections

| Capability | Canonical Store (Single Source of Truth) | Projected Views (Zero Duplicate Copies) | Stable Projection ID |
|---|---|---|---|
| **Books & chapters** | `AppState.bookResources` (Native) / `AppState.books` (Web) | `Learn -> Library`, `Vault -> Resources`, `CuratedResourceEngine.projectExistingLibraryResources` | `book:<id>` |
| **Videos** | `AppState.videoResources` (Native) | `Learn -> Library`, `Vault -> Resources`, `CuratedResourceEngine` | `video:<id>` |
| **Courses & lessons** | `AppState.courses` (Native) | `Learn -> Library`, `Vault -> Resources`, `CuratedResourceEngine` | `course:<id>` |
| **`.clx` Learning Packs** | `AppState.clxLibrary` (Native & Web) | `Learn -> Library`, `Vault -> Resources`, `CuratedResourceEngine` | `clx:<packageId>` |
| **Exploration links** | `AppState.explorationItems[*].savedResources` (Native) / `AppState.explorations` (Web) | `Learn -> Library`, `Vault -> Resources`, `CuratedResourceEngine` | `saved_link:<expId>:<index>` |
| **Learned items & recall** | `AppState.learnedItems` (Native & Web) | `Learn -> Practice (Recall)`, `Vault -> Notes` (linked by ID only) | `learned:<id>` |
| **Curated resources** *(new, additive)* | `AppState.curatedLibrary.resources` (Native & Web) | `Learn -> Library`, `Vault -> Resources`, `ResearchPack.references` | `curated:<id>` |
| **Research packs / collections** *(new, additive)* | `AppState.curatedLibrary.researchPacks` (Native & Web) | `Learn -> Library`, `Vault -> Resources` | `pack:<id>` |

**Rule:** `CuratedResourceEngine.projectExistingLibraryResources(...)` returns unified **read-only projections** with `legacyRef` pointing back to the canonical owner store. It never copies legacy books, videos, courses, `.clx` packs, or exploration links into `curatedLibrary.resources`.

---

## 2. Zero-Fabrication & Source-Attribution Contract

1. Unknown authors, publishers, publication dates, DOIs, ISBNs, arXiv IDs, durations, page counts, and evidence strength remain `null` / `undefined` / `"unknown"`.
2. Generated summaries live exclusively inside `generatedSummary` (`isGenerated: true`, `modelOrOrigin`, `sourceReferenceIds[]`, `createdAtMs`) — strictly separated from `description` (original source description) and `userNotes` (user-authored notes).
3. Research Pack synthesis explicitly separates `sourceFacts`, `interpretation`, and `openQuestions`, with every claim traceable to one or more `ResearchPackReference.id` entries.
4. Citations omit absent fields instead of fabricating placeholder metadata.
5. Unknown future `kind` strings are preserved verbatim (`extraMetadata` keeps unknown extension key/value pairs).

---

## 3. Privacy & Safety Guarantees

- **URL validation:** Only `http://` and `https://` URLs without embedded credentials (`user:pass@`), control characters, or excessive length (`<= 2048` chars) are accepted. Tracking query parameters (`utm_*`, `fbclid`, `gclid`, `yclid`, `mc_cid`, `mc_eid`, `igshid`) are stripped during canonicalization.
- **AI boundary:** User notes, highlights, and research annotations inside `curatedLibrary` are excluded from external AI prompts by default unless explicitly opted in per item.
- **Reversible operations:** Archive, soft-delete (`deletedArchive`), and duplicate merge (`mergeHistory` + `undoLastMerge`) preserve prior state for undo/recovery.
- **Sanitization:** `sanitizeCuratedLibraryState` strips prototype-pollution keys (`__proto__`, `constructor`, `prototype`), enforces bounds, validates URLs, and keeps legacy snapshots without `curatedLibrary` valid (`undefined` / `null`).
