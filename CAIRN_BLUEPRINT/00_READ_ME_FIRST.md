
# Cairn — Blueprint Handoff for OpenCode

**Purpose:** Authoritative product, architecture, cleanup, visual-design, and implementation handoff for rebuilding Cairn as a real native Android application.

**Owner decision:** The user has approved the complete whole-life blueprint described in the preceding conversation, including every domain, feature family, workflow, learning/progress model, accessibility requirement, visual direction, and visual reference. Treat the hybrid defaults below as the approved starting behavior unless later changed by the owner.

## The non-negotiable product decision

Cairn is to be rebuilt on the existing **native Android application skeleton**. The current React/Vite preview/companion is to be deleted. The agent must remove obsolete, broken, duplicate, abandoned, experimental, misleading, or out-of-scope implementation and repository clutter. Existing code is not protected merely because it exists. Existing personal data and proven useful capabilities are protected until they have been safely migrated, replaced, or explicitly shown to be disposable.

This is a **controlled teardown and rebuild**, not a clean-slate rewrite and not a feature-preservation exercise:

- Keep and strengthen the viable native Android foundation.
- Inventory and debug the entire repository and application.
- Preserve the user's valuable data, privacy guarantees, and essential Android behavior.
- Consolidate useful capabilities into one coherent product architecture.
- Delete the current web preview and the junk that exists only to support it.
- Delete obsolete product structures after their useful content/data has been migrated and replacements verified.
- Do not add a second app, a parallel web product, or a sprawling developer tool suite.

## Read these documents in order

1. `00_READ_ME_FIRST.md` — scope, decisions and usage.
2. `01_MASTER_PRODUCT_BLUEPRINT.md` — complete product definition and features.
3. `02_REPOSITORY_TEARDOWN_REBUILD.md` — what to inspect, preserve, consolidate, replace and delete.
4. `03_DATA_MODEL_AND_INTEGRATION.md` — canonical records, ownership, events, relationships and privacy.
5. `04_VISUAL_REFERENCE_PROMPTS.md` — all visual references from the previous discussion, preserved by name and translated into actionable design prompts.
6. `07_VISUAL_ARCHITECTURE_DIAGRAMS.md` — ecosystem, information architecture, learning, progress, data, privacy and rebuild diagrams.
7. `08_SCREEN_INVENTORY_AND_CONTRACTS.md` — the concrete screen inventory and interaction contracts.
8. `06_ACCEPTANCE_GATES_AND_QA.md` — objective verification requirements and end-to-end workflows.
9. `05_OPENCODE_EXECUTION_PROMPTS.md` — staged prompts to give OpenCode one at a time.

## Approved hybrid defaults

The user's blanket approval covers the full blueprint and the recommended hybrid defaults:

1. **Learning:** guided foundations and prerequisites by default, with free exploration and the ability to skip demonstrated knowledge. Gaps remain visible and revisitable.
2. **Visual experience:** calm, elegant and editorial in daily management; immersive, visual and subtly game-like in learning and capability progression.
3. **Content:** built-in foundational curricula plus the user's own resources, external research, imported learning packs, and custom paths.

## Target product in one sentence

Cairn is a private, offline-first personal life and development environment that helps a person understand their life, organize responsibilities, learn anything from fundamentals, develop real capabilities, apply them in the world, and retain visible evidence of effort and change.

## Product principle

> Nothing important should disappear, nothing meaningful should go unrecorded, and nothing should be considered learned or improved without an appropriate level of evidence.

## Target navigation

Five root destinations only: **Today · Plan · Learn · Vault · You**. Global Capture and Global Search are available across the app. Life domains are not separate root tabs.

## Platform and scope

- Primary and production target: native Android in `native/`.
- Preserve the existing application identity and the viable Kotlin/Jetpack Compose skeleton unless a measured technical reason justifies a change.
- Remove the React/Vite preview/companion (`src/` and its preview-only support files); no parallel web app is part of this product.
- Keep the core app useful offline and without AI credentials or subscriptions.
- Do not turn Cairn into an enterprise project-management suite or a generic social network.

## How to use the execution prompts

Give OpenCode **one phase prompt at a time**. Do not paste all phase prompts as one task. The first prompt is discovery-only. OpenCode must return an inventory, risks, deletion candidates, migrations, and a proposed sequence before making code changes. After that, use the phase prompts in order and require evidence at every gate.

The owner manually reviews and synchronizes repository changes. The agent must not claim that changes were pushed or merged unless it actually performed and verified that action.

## Important distinction

This bundle is a complete product target, not a claim that the current repository already implements it. Repository status below is a point-in-time snapshot and must be refreshed by OpenCode before implementation. When existing code, repository documents and this owner-approved product blueprint disagree, use this hierarchy:

1. Owner-approved product requirements in this bundle.
2. Verified current code behavior and data contracts.
3. Current repository engineering invariants and security guarantees.
4. Repository proposal documents, which may be stale or contradictory.
5. README status labels and old claims, which are not proof of behavior.

Never destroy data or weaken security to make a cleanup phase simpler.
