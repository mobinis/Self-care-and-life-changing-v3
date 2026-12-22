# Cairn — Open Decisions, Ranked Risks & Mandatory Adversarial Review

**Status:** `UNDER REVIEW` (read-only reconciliation `2026-12-22`; **zero** approved owner decisions silently reversed)

---

## 1. Reconciled Decision Status (`OD-01`–`OD-11`, `TD-01`–`TD-07`, & New Integration Decisions)

### 1.1 Permanent Approved Owner Decisions (`OD-01`–`OD-11`, `DECISION_REGISTER.md`)
All eleven remain **`APPROVED` (`2026-12-21`)**: `OD-01` (personal-first, public-ready), `OD-02` (replace plugins; extensibility mandatory), `OD-03` (replace AI), `OD-04` (curated + personal video), `OD-05` (Android first), `OD-06` (personal dev + universal `.clx`), `OD-07` (sideloaded APK), `OD-08` (competence redesign), `OD-09` (Time Blocking redesign), `OD-10` (merge `Fieldbook` + `Life Atlas`), `OD-11` (optional local-first voice).

### 1.2 Open Technical Decisions (`TD-01`–`TD-07`)
| ID | Decision | Live Status (`2026-12-22`) | Blocks Gate |
|---|---|---|---|
| `TD-01` | Room `v5 → v6` dual-truth conflict precedence (`state_vault` vs `9` mirrored + `5` companion stores) | `PROPOSED` (needs owner golden v5 fixture `P3-GATE-04` + spike) | `G2` |
| `TD-02` | Canonical release keystore fail-closed enforcement | `PARTIALLY VERIFIED` locally (`verifyReleaseSigning` + `native.yml` gate); owner `RELEASE_KEYSTORE_*` secrets & CI run pending | `G0` / Release |
| `TD-03` | Local SAF `Media3` video player vs. external browser launcher (`OD-04`) | `PROPOSED` (recommend Option B: embedded Media3 for SAF + honest external launcher) | `G4` |
| `TD-04` | Extension AST capability ceiling vs. deferred QuickJS (`OD-02`) | `PROPOSED` (recommend Option A: pure-Kotlin AST only in v1) | `G6` |
| `TD-05` | Encrypted `.m4a` + dual-stream PCM DSP seek latency (`OD-11`) | `PROPOSED` (real-device spike required; TTS already works!) | `G8` |
| `TD-06` | Retire `OpenRouterOAuthHelper` + `cairn://auth/callback` (`OD-03`) | `PROPOSED` (recommend Option A: full retirement in favor of BYOK) | `G7` |
| `TD-07` | React Web companion (`54` files / `31,503` LOC) end-state (`OD-05`) | `PROPOSED` (recommend freeze now, port `lifeSkillsPlaybook.ts`, optional stateless `.clx`/`.cxext` studio later) | Non-blocking |

### 1.3 New Integration Decisions Requiring Explicit Owner Choice (`ID-01`–`ID-06`)
| ID | Decision Needed | Options | Recommendation & Consequences |
|---|---|---|---|
| **`ID-01`** | **Reconcile Phase 3 Hold Conflict (`CURRENT_PROJECT_STATE.md` vs. `POST_PHASE_3_TASK_REGISTRY.json`)** | A) Re-affirm hold until `G0` CI green<br>B) Update `CURRENT_PROJECT_STATE.md` to match `2026-12-22` task registry | **Option A then B:** Confirm exact authorization boundary per gate (`G0`..`G8`) in writing so future sessions never read conflicting governance records. |
| **`ID-02`** | **Root Archive Clutter (`bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `app/`, `checkpoints/`)** | A) Keep on disk for safety<br>B) Archive off-repo & delete zips/`app/` (keep `checkpoints/` sha256) | **Confirm explicitly** — `CURRENT_PROJECT_STATE.md:67` inaccurately claims these were removed; verify whether owner needs the 24 MB zips before any deletion. |
| **`ID-03`** | **Opt-In Default Visibility for `Money` & `Venture` Tabs inside `Vault`** | A) Hidden until toggled ON in `You -> Modules`<br>B) Visible by default | **Option A** keeps `Vault` calm for non-business users while remaining 1-tap accessible for the owner (`OD-01`). |
| **`ID-04`** | **Default Primary Currency for `Vault -> Money`** | A) No default (user picks on first entry: `BDT`, `USD`, etc.)<br>B) Default `BDT` with multi-currency enabled | **Option A** for public-readiness (`OD-01`), with `BDT` prominent in quick-pick list (zero hardcoded `"$"` like `LifeAtlasCatalog.kt`). |
| **`ID-05`** | **Phase 4/5 Hardcoded Catalog Migration Timing** | A) Keep Kotlin catalogs running while `.clx` engine ships (`G4`), export to `.clx` assets incrementally<br>B) Rewrite immediately into `.clx` during `G4` | **Option A** minimizes regression risk on `1,120` tests (`38` Phase 4/5 tests!) while guaranteeing seamless coexistence. |
| **`ID-06`** | **Unresolved Sample Video Content (`P3-CONTENT-01`)** | A) Convert `7` entries to honest offline study guides w/ optional blank URL<br>B) Supply owner-curated HTTPS links (`Requires Internet`) | **Option A** immediately removes dishonest Google cartoon MP4s while keeping structure intact until owner curates URLs. |

---

## 2. Ranked Integration Risk Register

| Rank | Risk | Likelihood × Impact | Evidence Anchor | Mitigation & Gate |
|---|---|---|---|---|
| **IR-01** | **Silent Data Loss During Room `v5 → v6` Cutover** | High × Critical | `state_vault` + `9` mirrored + `5` `companion_stores` + `22` unmirrored `AppState` fields | Golden v5 fixture (`P3-GATE-04`), pre-cutover `.scb` backup, read-only `legacy_state_vault_snapshot`, `MigrationTestHelper` (`G2`). |
| **IR-02** | **Scope Explosion Turning `194k` LOC Into `300k+` LOC** | High × High | Workspace grew `+17.8k` LOC during Phase 4+5 **without** retiring `30.4k` plugin or `13.5k` AI LOC! | Enforce strict retirement gates (`G6` plugins, `G7` AI) and deliver domains `7–17` as `.clx` packs instead of hardcoded Kotlin. |
| **IR-03** | **Uncompiled Local Workspace Drift (`GIT_ABSENT`, No JDK 17)** | High × High | `.git`, `java`, `kotlinc`, `gradle`, `adb`, `/dev/kvm` absent; Phase 4/5 Ultimate Upgrade + `P3-*` edits unverified on real Android CI | Push workspace to GitHub, run full JDK 17 + API 26/34/35 CI (`G0`) before any `G2+` work. |
| **IR-04** | **Stale Governance Records Causing Wrong Agent Decisions** | High × Medium | `CURRENT_PROJECT_STATE.md` misreports file counts, `NONE_FOUND` TTS, `4` companion keys, root zip removal, and Phase 3 hold | Reconcile `CURRENT_PROJECT_STATE.md`, `VERIFICATION_LEDGER.md`, and `TASK_REGISTRY.json` in `G0` (`ID-01`). |
| **IR-05** | **Silent FX / Accounting Misstatements in `Money`** | Medium × High | `LifeAtlasCatalog.kt` currently hardcodes `"$"` and mixes metric types | Store `amountMinor: Long` + explicit `currencyCode`, separate personal/business, received/expected, paid/committed (`G5`). |
| **IR-06** | **Privacy Leak via Search, AI, or Cross-Domain Backlinks** | Medium × Critical | `Journal` + `Finance` + `Contacts` + future `Voice` connected via `entity_links` | `privacyClass = max(source, target)`, repository-level `HardDenied` for auto-AI, lock-masked search (`G2`/`G3`/`G7`). |
| **IR-07** | **Corrupt-Vault Silent Overwrite by `SeedDataFactory`** | Low × Critical | `SanctuaryRepository.kt:157-162` still returns `SeedDataFactory.createInitialState()` on `LockedOrCorrupt` if `lastValidAppState == null` | Fail-closed dedicated Recovery UI (`IA-09`, `G2`). |
| **IR-08** | **Sideload Signature Mismatch (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`)** | Medium × Critical | `TD-02` owner `RELEASE_KEYSTORE_*` secrets still pending | Fail-closed `verifyReleaseSigning` + offline owner keystore backup (`G0`). |
| **IR-09** | **Intermittent App-Lock UI Desync (`#74` / `QA-RUN26-API34-LOCK-SYNC`)** | Medium × High | Reproduced on Run `50992431866` (`isUnlocked=true` while UI shows `Locked`) | Keep test unweakened; resolve root state-emission race in `G0`. |

---

## 3. Mandatory Adversarial Review (`CAIRN_REPO_AWARE_IMPLEMENTATION_PROMPT_V4.md` §12)

1. **Could integrating `Money`, `Venture`, `17` domains, `.clx`, `.cxext`, AI Gateway, and Voice collapse Cairn into unusable bloat?**
   - **Yes — that is the #1 real product risk (`IR-02`).** Adding `17.8k` LOC in Phase 4+5 *before* retiring `30.4k` plugin LOC and `13.5k` AI LOC proves how easily sprawl happens. *Mitigation:* Hard rule — **zero** new hardcoded Kotlin curriculum catalogs (use `.clx`), **zero** new root tabs (5 tabs only), optional `Vault` modules hidden unless enabled (`ID-03`), and execute `G6`/`G7` deletions instead of layering on top.
2. **Are we assuming the V4 reference audit reflects current reality?**
   - **No — we disproved several V4/governance assumptions directly from disk:** codebase is `195` main `.kt` / `194,468` LOC (not `182` / `176,629`), Phase 4 & Phase 5 Ultimate Upgrade exist, `EnglishSpeechAndVoiceBridge.kt` already has real `TextToSpeech` + `MANIFEST_GATED` inspection, `CloudAiHubDialogContent.kt` is already deleted (`19` AI files / `13,542` LOC), `EntityRelationEngine.kt` already exists (`562` LOC), `companion_stores` has `5` keys (not `4`), `LifeAtlasCatalog.kt` already has `10` `"$"` `MONEY_ASSETS` blueprints, and root clutter zips/`app/`/`checkpoints/` are still present.
3. **Why not just build `Money` & `Venture` as separate lightweight apps or `.cxext` extensions?**
   - Separate apps shatter the unified `Plan` (`scheduled_as` edit/outreach blocks), `Today` dues, and `Vault` link graph (`paid_for`, `contact_for`). Building them as `.cxext` extensions *might* work for simple trackers, **except** multi-currency accounting invariants (`amountMinor: Long`, personal vs. business P&L, `SENSITIVE_FINANCE` lock masking, non-cascading ledger deletion) require kernel-grade transactional integrity that bounded AST extensions intentionally do not have (`TD-04`).
4. **Is Room `v5 → v6` worth the migration risk vs. keeping `state_vault.fullStateJson` forever?**
   - Keeping `state_vault` forever causes escalating serialization cost per tap, prevents indexed queries/FTS search, hides `22` rich domains inside one encrypted blob, and sustains `3`-way Journal / `4`-way course drift. Migrating **only after** `G0` + golden v5 `.scb` fixture (`P3-GATE-04`) + read-only `legacy_state_vault_snapshot` is strictly safer long-term.
5. **What if the 90-day short-form editing path (`M0–M8`) creates false hope or locks Cairn into one niche?**
   - Hard mitigation: `M0–M8` is strictly **one optional data-driven template** using generic `Opportunity`/`Offer`/`Lead`/`ClientDelivery`/`Portfolio`/`ContentItem`/`Finance` entities. Zero income guarantees, zero fake demand numbers, and `M8` treats `0` paid clients as honest diagnostic data.
6. **Is `EnglishTtsController` enough for `OD-11`, or is full mic recording actually necessary?**
   - `TextToSpeech` helps modeling/listening, NOT self-monitoring spoken output. Real speaking mastery benefits greatly from private playback + pause-ratio DSP + A/B self-rubric (`OD-11`). However, keeping recording **deferred behind `P3-VOICE-01` + `TD-05`** prevents breaking Manifest/backup invariants or relying on flaky OEM `SpeechRecognizer`.
7. **What is the single biggest blind spot left after this reconciliation?**
   - **Runtime truth.** Because `.git`, JDK 17, Android SDK 36, `adb`, and `/dev/kvm` are absent in this container, **none** of the `195` main `.kt` files, `1,120` unit tests, `87` `androidTest` methods, or recent Phase 4/5 Ultimate Upgrade changes have been compiled or executed on Android inside this pass. **Zero** architectural conclusions here should be treated as runtime-verified until `G0` passes in GitHub Actions CI.
