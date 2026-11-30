# Cairn — Ink & Ember Design Tokens

**Status:** Canonical UI Token Specification (`src/` web CSS tokens)  
**Applies To:** All unlocked web screens, components, sheets, modals, and charts (`src/`).  
**Excluded (Locked):** The 7 protected alarm/native files (`scripts/verify-alarm-lock.mjs`).  
> **DOCUMENTED-CONFLICT Note (2026-11-29):** Line 5 originally excluded `native/`, which was later migrated to matching Ink & Ember palettes and 3 theme presets (`native/.../ui/theme/Color.kt` & `ThemePresets.kt`). See [`docs/CURRENT_ARCHITECTURE.md`](CURRENT_ARCHITECTURE.md).

---

## 1. Design Philosophy & Visual Posture

- **Quiet Paper + Sharp Ink:** 95% of every screen uses neutral paper (`#F6F5F2` light / `#0C0C0C` dark) and ink (`#111111` light / `#F1F0EC` dark).
- **Single Ember Signal:** `#E4572E` (light) / `#FF7A45` (dark) is reserved strictly for what needs attention *now*: active bottom-nav indicator, timeline "Now" line, running focus timer bar, unread notification indicator, and active today heatmap markers.
- **Flat Figure-Ground Depth:** Depth comes strictly from tonal surface steps (`--bg` -> `--surface` -> `--surface-raised` / `--surface-sunken`) plus `1px solid var(--line)`. Zero gradients, zero `backdrop-blur`, zero colored glows, zero scale-on-hover card bounces.
- **Phone-First Posture:** Built primarily for `360x800`–`430px` phone viewports with `>= 44px` (`44–48dp`) interactive targets, calm single-column layout by default, and optional opt-in wide 2-column desktop mode (`>= 1024px`).

---

## 2. Core Surface, Text, Border & Accent Tokens

### Light Mode (`:root`, `[data-theme="light"]`, `.light`)
| Token | Value | Role |
|---|---|---|
| `--bg` | `#F6F5F2` | Canvas background (warm stone paper) |
| `--surface` | `#FFFFFF` | Cards & primary containers |
| `--surface-raised` | `#FFFFFF` | Sheets, modals, dropdowns, overlays |
| `--surface-sunken` | `#EFEDE8` | Segmented tracks, sunken input wells, subtle inner groups |
| `--line` | `#E2E0DA` | Default 1px structural borders & hairline dividers |
| `--line-strong` | `#C9C6BE` | Emphasized borders & focus boundaries |
| `--outline` | `#8A8882` | Input strokes & subtle graphic outlines |
| `--text` | `#111111` | Primary ink text |
| `--text-2` | `#605E59` | Secondary labels, subtitles, metadata |
| `--text-3` | `#8A8882` | Tertiary hints & placeholders (non-critical) |
| `--primary` | `#151515` | Primary ink CTA background & active segment fill |
| `--on-primary` | `#FFFFFF` | Text/icons inside `--primary` fill |
| `--ember` | `#E4572E` | Ember accent (Now bar, active tab, today marker, running timer) |
| `--ember-text` | `#B33F1C` | Accessible Ember text on light paper/surface |
| `--ember-soft` | `#FBE9E3` | Quiet tinted Ember container fill |

### Dark Mode (`body.dark`, `[data-theme="dark"]`, `.dark`)
| Token | Value | Role |
|---|---|---|
| `--bg` | `#0C0C0C` | True ink canvas background (not inverted gray) |
| `--surface` | `#161616` | Cards & primary containers |
| `--surface-raised` | `#1F1F1F` | Raised modals, action sheets, tooltips |
| `--surface-sunken` | `#111111` | Segmented tracks & recessed wells |
| `--line` | `#262626` | Default 1px structural borders & hairline dividers |
| `--line-strong` | `#363530` | Emphasized borders & focus boundaries |
| `--outline` | `#6E6C66` | Input strokes |
| `--text` | `#F1F0EC` | Primary warm-white ink text |
| `--text-2` | `#9A9893` | Secondary labels & metadata |
| `--text-3` | `#6E6C66` | Tertiary hints |
| `--primary` | `#F1F0EC` | High-contrast ink CTA fill in dark mode |
| `--on-primary` | `#111111` | Text/icons inside `--primary` fill |
| `--ember` | `#FF7A45` | Ember active marker in dark mode |
| `--ember-text` | `#FF9468` | Accessible Ember text on `#161616` |
| `--ember-soft` | `#2A1912` | Quiet dark Ember container fill |

---

## 3. Non-Punitive Status Tokens

| Token | Light | Dark | Allowed Usage |
|---|---|---|---|
| `--ok` | `#2F7A4D` | `#58B87D` | Verified completion, active checkmarks, valid backup |
| `--warn` | `#B56E18` | `#E5A93C` | Low-energy/recovery/paused informational cues |
| `--danger` | `#B83232` | `#E66767` | Real system errors & explicit delete confirmation ONLY |

Missed habits, missed time blocks, and skipped days **never** use `--danger`. They render calmly in `--text-2` (`"Not done yet"`, `"Recovery available"`).

---

## 4. Semantic Category Tokens (`--cat-*`)

Used strictly as `3px` stripe/dot indicators paired with explicit text labels (never rainbow boxes or gradient pills):

| Category | Token | Light | Dark |
|---|---|---|---|
| Body / Health | `--cat-body` | `#3D7A5A` | `#5DA67F` |
| Mind / Clarity | `--cat-mind` | `#4E6E8E` | `#7499BD` |
| Work / Craft | `--cat-work` | `#B86A36` | `#DF8F57` |
| Learn / Study | `--cat-learn` | `#6E5A8A` | `#9780B8` |
| Rest / Recovery | `--cat-rest` | `#7B7870` | `#A29F96` |
| People / Impact | `--cat-people` | `#A65252` | `#CF7474` |

---

## 5. Heatmap Ember Ramp (`--heat-0..4`)

5-step monochromatic ember intensity ramp:

| Step | Light | Dark |
|---|---|---|
| `--heat-0` | `#EFEDE8` | `#1A1A1A` |
| `--heat-1` | `#F7D2C6` | `#442318` |
| `--heat-2` | `#F0A48C` | `#7A3923` |
| `--heat-3` | `#EA7955` | `#BA5330` |
| `--heat-4` | `#E4572E` | `#FF7A45` |

---

## 6. Typography & Tabular Numerals

- **Font Stack:** System sans-serif (`-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif`) without external Google Fonts or decorative Georgia serif overrides.
- **Font Weights:** **`400` (regular)** and **`500` (medium)** only (plus `600` sparingly only when native UI hierarchy requires it; never `font-black` `900`).
- **Scale:** `12px`, `14px`, `16px`, `20px`, `24px`, `32px`.
- **Tabular Numerals:** Every clock time, duration, timer, XP number, streak day, and coin counter uses `.tabular-nums` (`font-variant-numeric: tabular-nums`).

---

## 7. Shape & Radii

| Surface Role | Radius | Token / Utility |
|---|---|---|
| Chips / Tags | `8px` | `rounded-lg` |
| Controls / Inputs / Buttons | `10px` | `rounded-[10px]` / `rounded-xl` |
| Cards | `12px` | `rounded-xl` (`0.75rem`) |
| Bottom Sheets / Modals | `16px` | `rounded-2xl` / `rounded-t-[16px]` |

---

## 8. Spacing Rhythm, Density & Touch Targets

- **Spacing Scale:** Multiples of `4px` (`4 / 8 / 12 / 16 / 24 / 32px`).
- **Minimum Touch Target:** `44px × 44px` (`min-h-[44px] min-w-[44px]`, preferring `48dp` primary controls).
- **Density Presets (`data-density`):**
  - `spacious`: `p-6`, `gap-4`, `48px` controls
  - `comfortable` (default): `p-4`, `gap-3`, `44px` controls
  - `compact`: `p-3`, `gap-2`, `44px` controls preserved

---

## 9. Presets & Legacy Migration

5 legacy presets consolidate cleanly into **3 Light+Dark Ink & Ember presets**:

| Canonical ID | Display Name | Legacy IDs Migrated |
|---|---|---|
| `ink_ember_default` | Ink & Ember Default | `modern_glass`, `material_sanctuary` |
| `editorial_paper` | Editorial Paper | `clean_minimal`, `deep_editorial` |
| `compact_grid` | Compact Grid | `compact_productivity` |

`normalizeStylePresetId()` and `normalizeThemePersonalization()` run deterministically during `storagePersistence.ensureCompleteSchema()` and `resolveScreenStyle()`.

---

## 10. Anti-Slop Prohibitions & Alarm Lock Boundary

- **Prohibited in UI:** `bg-gradient-*`, `backdrop-blur*`, colored drop shadows (`shadow-orange-*`, `shadow-purple-*`, `shadow-emerald-*`), `.glass-card:hover` scale/translate bounce, `animate-pulse`/`animate-bounce`/`animate-ping`, `font-black` shouting, fake progress/equilibrium percentages, and UI chrome emojis (`⚙️`, `🧭`, `🪷`, etc.). User-created entity icons (`NodeItem.e`, `LifeSystem.icon`) remain supported via `EntityIcon`.
- **Alarm Lock Boundary:** Zero edits permitted to `nativeReminderBridge.ts`, `NativeAlarmBridge.ts`, `adaptiveReminderEngine.ts`, `mediaStore.ts`, `AdaptiveReminderCenterModal.tsx`, `HighPriorityAlarmModal.tsx`, `MultiDayAlarmManager.tsx`, or `native/`.
