# Cairn Design Principles — The Hybrid *Editorial Calm* Language

- **Phase:** Prompt 1 — Whole-repository UX architecture and complete screen inventory
- **Date:** 2026-12-23
- **Status:** Ratified design contract for Prompts 2–13 (no UI code changes in Prompt 1).

---

## 1. Six Ingredients, One Coherent Language

Cairn deliberately blends six complementary influences into a single, restrained visual and interaction system — never mixing six separate themes on different screens:

| Ingredient | Exact Responsibility in Cairn | Where It Leads |
|---|---|---|
| **Editorial Calm** *(Foundation)* | Surface hierarchy, generous whitespace, calm warm-paper/warm-charcoal palette, serif-display / sans-body typography, hairline dividers, grouped sections | Shell chrome, `Reflect`, `Vault`, `Learn`, cards, modals |
| **Canopy** *(Whole-Life Context)* | Connected perspective across life domains, gentle balance indicators, relationships between habits/goals/knowledge rather than a wall of numeric scores | `You`, `Insights`, `Living Life Web`, `Today` horizon peek |
| **Signal** *(Action Hierarchy)* | Unmistakable **one dominant next action** per view, crisp primary vs secondary vs quiet button roles, honest semantic status (`ok` / `warn` / `danger` / `ember`) | `Today`, `Time Blocking` (`Now`), `Alarms`, validation gates |
| **Focus System** *(Operational Clarity)* | Compact scannable rows, predictable control positions, low-friction capture, crisp narrow-screen breakpoints (`< 380dp`), zero nested tab mazes | `Plan`, `Money` ledger, `Plugins`, dense forms |
| **Nocturne** *(Dark & Focus Restraint)* | Low-glare dark-mode contrast, soft elevated surfaces (never pure black/neon slop), restrained accent ember reserved for active focus & key CTAs | Dark theme across all screens, `Time Blocking` timer, `Reflect`, `Urge` |
| **Monastic Minimal** *(Editing Discipline)* | Subtract before adding: remove redundant titles, duplicate badges, decorative confetti, unnecessary borders, and chrome that steals viewport height | Above-the-fold framing, `Urge`, empty states, low-energy/MVD mode |

---

## 2. Explicit Trade-Off Resolutions

When two principles pull in opposite directions, use these binding tie-breakers:

1. **Whole-Life Context (*Canopy*) vs Action Focus (*Signal*):**
   - Show **one dominant next action** above the fold. Place whole-life domain context, ripple connections, and historical charts **below the fold** or inside expandable/secondary sections.
2. **Operational Density (*Focus System*) vs Calm Breathing Room (*Monastic Minimal*):**
   - Operational lists (tasks, ledger transactions, alarms) may be compact **vertically** (`minHeight = 48dp` interactive rows separated by hairline `CairnEditorialDivider`), **never** cramped **horizontally**. Give numbers monospace tabular alignment; remove redundant pill badges from every row.
3. **Expressive Richness vs Visual Calm:**
   - Color carries **meaning**, never decoration. Keep **90%+** of any screen on neutral surface tiers (`bg`, `surface`, `surfaceSunken`, `surfaceRaised`). Reserve `ember` for the single active highlight or primary CTA; use category hues solely in small icon tiles (`CategoryIconTile`), subtle dots, or charts.
4. **Honesty vs Optimism:**
   - Never fabricate active courses, streaks, market demand, mastery scores, or OS-level capabilities (e.g., Web alarms honestly disclose browser-only scheduling). Empty states invite one gentle first step instead of showing fake sample metrics.

---

## 3. Non-Negotiable Interaction & Accessibility Rules

1. **Single Header Band (`<= 128dp` overhead on phones):** Never stack three separate headers (shell bar + full search bar + repeated workspace title). Show at most **2–3 utility icons** in the narrow top header (`< 412dp`); keep secondary toggles inside `SanctuaryMoreMenuSheet`.
2. **Minimum Touch Targets:** **`48dp × 48dp`** on Android (`HeaderSquareButton`, chips, rows, icons) and **`48px`** on Web mobile bottom navigation (`UX-012`).
3. **Semantic Heading & Label Discipline:** Every screen title and grouped card header carries `semantics { heading() }`. Icon-only controls have concise action-oriented `contentDescription`. Never rely on color alone for status (pair dot/tint with text label or icon).
4. **Token Purity (Preserve Prompt 1 Baseline):** Zero raw `Color(0x...)` literals and zero `FontWeight.Black` outside `ui/theme/`. All surfaces, borders, text inks, radii, and elevation flow from `LocalSanctuaryStyle.current` (Native) and CSS custom properties (Web).
5. **No Truncated Identity or Multi-Line Clipping:** Primary route labels fit on one line at `320dp`/`360dp` (use `"Money"` on compact widths, `"Money & Ventures"` on wider bars). Long freeform statements (like `"Core Direction Statement"`) use multi-line `<textarea>` / wrapping `OutlinedTextField`, never single-line clipping inputs (`UX-008`).
6. **Zero Nested Scroll Traps:** Each workspace uses a single flat `LazyColumn` (or responsive pane on tablets) with `imePadding()` inside inner scrollable containers — never nesting vertically scrolling lists inside scrollable columns.
7. **Calm Progressive Disclosure:** Show summary + primary action first; tuck advanced filters, legacy hub links, and verbose explanations behind expanders, sheets, or secondary tabs (`FlowRow` or single scrollable segmented strip — never 7 hidden horizontal tabs).
8. **Strict Privacy & Security Affordances:** Vault summaries redact journal prose/tags/moods and enable `FLAG_SECURE` when locked. Money exposes a single accessible `Mask`/`Show` toggle. Utility screens never falsely highlight an unrelated primary bottom-nav tab.
9. **Consistent Empty, Loading, Error & Offline States:** Every workspace explicitly designs:
   - *Loading:* Subtle centered mark or calm spinner (never jarring empty-state flash before hydration).
   - *Empty:* `CairnEmptyState` with honest plain-language copy + 1 clear action.
   - *Error:* Actionable non-destructive recovery card preserving existing data (e.g., *Open Backups* / *Retry Restore*).
   - *Low-Energy / MVD:* Visually softer scope showing essentials only without red/guilt warnings.
10. **Motion & Haptics Restraint:** Respect `tier4ReducedMotion` and `style.hapticsEnabled`. Use subtle, brisk transitions (`150–250ms`) with zero gratuitous bounce or confetti.

---

## 4. Breakpoint & Adaptive Targets

| Width Class | Devices | Shell & Layout Rules |
|---|---|---|
| **Compact Narrow (`< 380dp`)** | Small phones, `1.5x` font scale | Max 2–3 header utility icons; 2×2 grid for 4-item primary sub-nav (e.g., `MoneyPillarScreen.kt:214`); full-width stacked actions |
| **Standard Phone (`380dp–599dp`)** | Typical Android phones | 5-tab bottom bar (`48dp` min), single-column `LazyColumn` (`16dp` horizontal padding), calm hairline dividers |
| **Medium / Foldable (`600dp–839dp`)** | Large foldables, small tablets | Centered `max = 900.dp` content rail or subtle 2-column summary grid where appropriate |
| **Expanded (`>= 840dp` / Web desktop)** | Tablets, desktop Web | Desktop 3-zone top nav (`src/App.tsx`), spacious 2-column editorial cards, preserved single-line labels |

---

## 5. Prompt 2 Handoff Checklist (What Comes Next)
- Consolidate header bar chrome & utility icon count (`UX-001`, `UX-006`).
- Align Native & Web `GrowthHub` / `urge` / utility-route owner specs (`UX-002`, `UX-003`).
- Elevate shared Editorial Calm primitives in `CairnDesignKit.kt` and Web tokens (`min-h-[48px]` mobile nav, `textarea` for `Core Direction Statement` — `UX-008`, `UX-012`).
- Document & enforce `BackHandler` / overlay dismissal precedence (`UX-011`).
