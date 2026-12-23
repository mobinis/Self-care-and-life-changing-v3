# Cairn — GitHub Documentation Synchronization Manifest

**Purpose:** Reviewable manifest for reconciling the verified GitHub `main` branch with the latest Phase 2.5 audit findings.

**Repository:** `mobinis/Self-care-and-life-changing-v3`  
**Branch:** `main`  
**Remote HEAD inspected:** `ab3af74a7063bd92bfad97f9900f579621838fe5`  
**HEAD date:** 2026-12-21 09:55:37 UTC  
**HEAD message:** `docs(phase-2.5): add governance authority links and status metadata`

## Important boundary

This is a remote-repository audit and proposed synchronization manifest. The separate AI Studio workspace is not mounted or otherwise available in this session. Therefore, byte-for-byte workspace-to-remote comparison, workspace SHA-256 verification, and checkpoint recoverability cannot be claimed. The latest audit figures below are corroborated against the GitHub source files where stated; importer counts are carried forward from the preceding audit report and still require an independently reproducible source scan before being represented as independently re-counted here.

No repository files were modified, committed, pushed, deleted, or moved while preparing this manifest. No application code, tests, CI, schemas, manifests, build configuration, or existing features were changed.

## 1. Remote inventory verified

The recursive Git tree at the inspected HEAD is complete (`truncated=false`) and contains:

- `docs/governance/`: **6/6** expected Markdown files.
- `docs/product/phase_2_5/`: **14/14** expected Markdown files.
- All 14 Phase 2.5 files include links to all six governance files.
- All 14 Phase 2.5 files explicitly state that Phase 3 implementation is **NOT AUTHORIZED**.

The remote repository has a real Git history. This does not prove that the AI Studio checkpoint is recoverable or that the remote tree equals the current AI Studio workspace.

## 2. Code-backed LOC reconciliation

The following counts were recalculated from the source files fetched from the remote GitHub tree at the inspected HEAD. Line counts exclude the final newline, matching ordinary `wc -l` counts.

### Plugin / builder

| Boundary | Files | LOC |
|---|---:|---:|
| `plugins/*.kt` plus `plugins/studio/*.kt` | 13 | 17,260 |
| Dedicated plugin UI/VM files (excluding `AiHubV3Screen.kt`) | 7 | 11,340 |
| **Core plugin/studio footprint** | **20** | **28,600** |
| Host bridge: `PluginHostAndAppearanceComponents.kt` + `SanctuaryViewModelPlatformV2.kt` | 2 | 1,730 |
| **Expanded footprint including host bridge** | **22** | **30,330** |

### AI infrastructure

| Directory / group | Files | LOC |
|---|---:|---:|
| `domain/harness/` | 8 | 3,024 |
| AI domain engines (`AiContextGraphBuilder`, `CairnAgentHarnessEngine`, `CloudAiHubEngine`, `DirectAiTransportClient`, `ManualAiHandoffEngine`, `WholeAppControlRegistry`) | 6 | 6,853 |
| AI UI / ViewModel / dialogs (`SanctuaryViewModelAgentHarness`, `SanctuaryViewModelCloudAi`, `CloudAiHubDialogContent`, `ManualAiHandoffContent`, `AiCommandCenterScreen`, `AiHubV3Screen`) | 6 | 4,397 |
| **Total AI infrastructure** | **20** | **14,274** |

The previous `11,382+` / `11.4k` figure is incomplete: it counted the 9,877 LOC of harness + domain AI files and the 1,505 LOC `AiHubV3Screen`, but omitted 2,892 LOC across five additional AI UI/VM/dialog files.

### Importer counts

The prior audit reported plugin importers as 25 files outside `plugins/`, or 18 after excluding the seven dedicated plugin UI/VM files. It reported AI caller counts as 8 callers in the specified narrower boundary and 9 non-AI Kotlin callers outside the 20-file AI set. Those counts are **not recalculated in this remote-only pass** and must retain their audit provenance until a reproducible all-source scan is attached.

## 3. Canonical TD-01–TD-07 mapping for synchronization

`OPEN_TECHNICAL_DECISIONS_AND_RISKS.md` on GitHub already contains these canonical titles and stage dependencies:

| ID | Canonical decision | Dependency / blocker |
|---|---|---|
| TD-01 | Room v5 → v6 dual-truth conflict precedence (`state_vault.fullStateJson` vs normalized Room tables) | Blocks Stage 1; requires real v5 fixture and migration spike |
| TD-02 | Release keystore continuity enforcement | Blocks release APK; hard-fail release build when canonical `RELEASE_KEYSTORE_PATH` is absent |
| TD-03 | Local video player strategy (local SAF / Media3 vs external link launcher) | Stage 2 |
| TD-04 | Extension AST capability ceiling | Stage 3 |
| TD-05 | Voice PCM analysis and encrypted M4A / `MediaDataSource` seek behavior | Stage 5 only; not a global Phase 3 entry blocker |
| TD-06 | Optional OpenRouter OAuth retention vs complete PKCE/deep-link retirement | Stage 4 |
| TD-07 | React Web companion end-state | Non-blocking; post-Stage-3 option |

Theme decoupling (`Theme.kt` / `ThemePresets.kt` out of `plugins/` into `:core:designsystem`) is **not TD-02**. It is a Stage 1 prerequisite / `P3-GATE-05` concern.

## 4. Proposed synchronization path manifest

The blob SHAs below are the exact remote versions inspected. Any later update must first re-fetch each file and verify its current SHA to avoid overwriting concurrent changes.

### Governance files — all six require reconciliation

| Path | Remote blob SHA | Proposed documentation-only reconciliation |
|---|---|---|
| `docs/governance/CAIRN_MASTER_CONTEXT.md` | `a115f5a3fe9cca63969eedd593ad60c0b282d428` | Replace stale AI `11,382+` LOC with 14,274 and include the directory-level breakdown; retain 28,600 as the 20-file core plugin/studio boundary and explain 30,330 including two host-bridge files. Preserve OD-01–OD-11 as approved owner decisions. |
| `docs/governance/CURRENT_PROJECT_STATE.md` | `f0d170a4a82643a922dc2d42c3acc35e1b452272` | Correct AI LOC and plugin boundary counts; distinguish local `GIT_ABSENT` workspace state from an existing remote GitHub repo; add remote snapshot evidence; replace generic readiness wording with stage-specific gates and explicit Phase 3 unauthorized status. |
| `docs/governance/DECISION_REGISTER.md` | `3771166a7dfc4ff17e973a0d4a995f2f36ec7967` | Correct LOC totals and expand TD-03–TD-07 individually with canonical title, dependency, stage, and blocking scope. Retain full approved OD decision history. |
| `docs/governance/ENGINEERING_LESSONS.md` | `8df38e8a02ff2ade151e309924f94239b935db63` | Clarify 28,600 core vs 30,330 host-bridge-inclusive footprint; annotate 25 vs 18 plugin importer count boundaries (pending independent re-count); add corrected AI infrastructure breakdown. |
| `docs/governance/PRODUCT_ROADMAP.md` | `36691b1918a0fb5950c74fbd8d9a2534d6618d4d` | Replace stale 11.4k AI figure; add stable P3-GATE-01–05 IDs, evidence requirements, owners/approvals, and stage-specific pass/fail states. Make clear only explicit owner approval can authorize Stage 0; other gates apply to later stage entry/exit or release. |
| `docs/governance/VERIFICATION_LEDGER.md` | `c651f704d879a7ca5631f34297994c3e5cf65b82` | Add a separate remote GitHub verification record at HEAD `ab3af74…`: 6/6 governance and 14/14 Phase 2.5 docs present, linked, and Phase 3-not-authorized. Explicitly state workspace equality and checkpoint recoverability are not verified, and remote presence is not a claim that AI Studio files are synchronized. |

### Phase 2.5 specifications — five require substantive correction

| Path | Remote blob SHA | Proposed documentation-only reconciliation |
|---|---|---|
| `docs/product/phase_2_5/AI_PLATFORM_REPLACEMENT_SPEC.md` | `1a3365e17d6fa12dfa5814553d6daa588e3c6d39` | Replace 11,382+ LOC with 14,274 and include the 8 + 6 + 6 file / 3,024 + 6,853 + 4,397 LOC breakdown. |
| `docs/product/phase_2_5/IMPLEMENTATION_ROADMAP_AND_PHASE_3_READINESS.md` | `f8f4cdbdc14bd69f660f1901472eaab7f912ee37` | Correct Theme Decoupling Spike from TD-02 to P3-GATE-05 / Stage 1 prerequisite; repair the unresolved-decision summary; align TD-01–TD-07 names and stage dependencies; remove the implication that TD-05 blocks earlier stages; correct 11.4k AI LOC; distinguish Stage 0 readiness from authorization to implement. |
| `docs/product/phase_2_5/OPEN_TECHNICAL_DECISIONS_AND_RISKS.md` | `57ce75e3d06b5b78bfad97f9900f579621838fe5` | Preserve its already-correct TD-01–TD-07 canonical mapping; update R-04 stale 11.4k AI footprint to 14,274 and state the plugin count boundary consistently. No ID reassignment. |
| `docs/product/phase_2_5/PHASE_2_5_DECISION_RECONCILIATION.md` | `43421450141c8ca46ba48deaad4d9166dfbd47e9` | Correct C-03 AI footprint from 11,382+ to 14,274 with its complete directory breakdown; clarify 28,600 vs 30,330 plugin counting boundaries and importer-count provenance. |
| `docs/product/phase_2_5/PRODUCT_SCOPE_AND_PRIORITIES.md` | `90a3feeb2621307f1a80643bc87dda24c88f489d` | Replace stale AI 11,382+ LOC with 14,274; preserve 28,600 as the core plugin/studio total and explain host-bridge-inclusive 30,330 where scope totals are discussed. |

`EXTENSION_PLATFORM_AND_CREATION_STUDIO_SPEC.md` currently uses 28,600 for the core plugin/studio replacement scope; this is correct for that stated boundary and should not be blindly changed to 30,330. The other nine Phase 2.5 specs have all six governance links and explicit Phase 3-not-authorized wording and have no identified LOC/TD correction in this pass.

## 5. Gate interpretation to carry into governance

| Gate | Evidence requirement | Owner approval | Current status |
|---|---|---|---|
| P3-GATE-01 — Owner Stage Authorization | Written approval naming the exact authorized stage and exclusions | Explicit written owner approval required | FAIL / PENDING |
| P3-GATE-02 — Android CI / compile / emulator baseline | Green `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, and API 35 emulator instrumentation run after the Run #13 compile fixes | Owner must authorize the stage that runs CI repair; passing evidence then recorded | FAIL / BLOCKED |
| P3-GATE-03 — Release keystore continuity | Canonical release keystore configured; release build fails safely when absent; signing continuity/upgrade test evidence | Owner confirms canonical keystore continuity and approves release use | FAIL / PENDING |
| P3-GATE-04 — Golden Room v5 fixture | Verified `.scb` backup plus anonymized Room v5 database fixture, then `MigrationTestHelper` evidence for the proposed migration | Owner supplies/approves fixture provenance and backup handling | FAIL / PENDING |
| P3-GATE-05 — Theme decoupling prerequisite | Exact extraction map for `Theme.kt` / `ThemePresets.kt`, import graph, target module, and acceptance checks; actual extraction and zero inbound theme-to-plugins imports must be verified before the dependent Stage 1 cutover completes | Owner approval required before Stage 1 architecture changes | DOCUMENTED ONLY; execution not verified (do not label PASS) |

**Readiness interpretation:** `CONDITIONALLY READY` means the Phase 2.5 product/architecture documentation is coherent enough to be considered for a separately authorized Stage 0. It is not Stage 0 authorization and does not authorize Stages 1–5. TD-01 blocks Stage 1; TD-02 blocks release APKs; TD-03/04/06 apply to their assigned stages; TD-05 applies to Stage 5 only; TD-07 is non-blocking. Do not demand the Stage 5 voice spike as a global prerequisite for entering Stage 0.

## 6. Explicit exclusions

- No Kotlin/Java/TypeScript/TSX source edits.
- No changes to tests, CI workflows, Gradle, manifests, Room schemas, build configuration, dependencies, or app features.
- No implementation of theme decoupling, Room migration, plugins, AI Gateway, voice, navigation, or UI.
- No deletion or rewriting of historical Phase 0/1/2 or deprecated redesign documents.
- No GitHub writes, commits, pushes, branch creation, pull requests, or checkpoint changes until this manifest is reviewed and approved.
- No Phase 3 work; Phase 3 remains **NOT AUTHORIZED**.

## 7. Review decision requested

Review and approve or amend this path list and scope before any GitHub documentation synchronization. After approval, each target file must be re-fetched, its current blob SHA checked against the expected base SHA (or reconciled if changed), updated documentation-only on a dedicated branch, and independently verified for links, IDs, status wording, and protected-file non-changes. A pull request is preferable to a direct push to `main`.
