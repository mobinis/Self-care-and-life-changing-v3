# Cairn — Design System & Interaction Specification (Phase 2)

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY** (zero code changed).  
**Evidence Base:** Direct inspection of `native/app/src/main/java/com/selfcarehero/nativeapp/ui/theme/Color.kt`, `Type.kt`, and `src/index.css`.  
**Supersedes:** Previous teardown version of `DESIGN_SYSTEM_SPECIFICATION.md`, adding verified Web token deltas, interaction rules, feedback states, responsive breakpoints, and Android accessibility requirements.

---

## 1. Visual Identity & Verified Divergence (`VERIFIED FACT`)

| Token Role | Native `Color.kt` (Canonical Candidate) | Current Web `src/index.css` (Divergent) | Action (`OD-05`) |
|---|---|---|---|
| `bg` (canvas) | `#F7F4EC` (light) / `#1D1B18` (dark) | `#f6f5f2` (light) | Sync Web if active |
| `surface` | `#FCFBF7` / `#25221E` | `#ffffff` | Sync Web if active |
| `surfaceSunken` | `#EEE9DD` / `#191714` | `#efede8` | Sync Web if active |
| `line` / `lineStrong` | `#E0D9CB` / `#C9C0AE` (dark `#38332D` / `#4B453C`) | `#e2e0da` / `#c9c6be` | Sync Web if active |
| `text` / `text2` / `text3` | `#302F29` / `#5F5C52` / `#757266` | `#111111` / `#5c5a55` / `#62605a` | Sync Web if active |
| `accent` *(ember)* | `#A5583E` / `#D9947A` (dark) | `#e4572e` | Sync Web if active |
| `ok` / `warn` / `danger` | `#4A5B41` / `#735611` / `#A6423E` (dark `#9FB492` / `#E9CF83` / `#E08C86`) | `#2f7a4d` / `#b56e18` / `#b83232` | Sync Web if active |
| **Body Font** | `Inter` (`res/font/inter_*.otf`) | `'Plus Jakarta Sans'` | Align to `Inter` |
| **Display Font** | `Noto Serif Display` (`res/font/noto_serif_display_*`) | Serif fallback / `Fraunces` | Align pairing |
| **Mono / Timers** | `JetBrains Mono` (`tabular-nums`) | `JetBrains Mono` | Already aligned |
| **Legacy Named Token** | `CairnPillarFaith` (`Color.kt:257`) | — | Rename to neutral category token during future cleanup (`OD-01`) |

**Direction (`PROPOSED DESIGN`):** Standardize on **Warm Organic Editorial** — calm literary paper light + warm evening charcoal dark (never stark `#000000` black or neon gradients). Keep `Nordic Slate` and `Solaris Warmth` as optional Settings presets only.

---

## 2. Typography Scale (Verified Against `Type.kt:116-208`)

`buildTypographyForPreset()` scales cleanly from **`0.85×` to `2.0×`** (`s = fontScaleFactor.coerceIn(0.85f, 2.0f)`).

| Style | Base Size / Line-Height | Weight | Usage |
|---|---|---|---|
| `displaySmall` | `32sp / 38sp` (`tnum`) | SemiBold (`600`) | Large timers / key hero numbers |
| `headlineLarge` / `Medium` | `26sp / 32sp` · `22sp / 28sp` | SemiBold (`600`) | Screen greetings & titles (serif display) |
| `headlineSmall` / `titleLarge` | `19sp / 25sp` · `17sp / 22sp` | SemiBold / Medium | Section & card headers (sentence case!) |
| `titleMedium` / `titleSmall` | `15sp / 21sp` · `13.5sp / 18sp` | SemiBold (`600`) | List row titles, button labels |
| `bodyLarge` / `bodyMedium` | `15sp / 23sp` · `13sp / 20sp` | Regular (`400`) | Lesson text, scripts, journal prose (`<= 65ch` max measure!) |
| `bodySmall` | `12sp / 16sp` | Regular (`400`) | Metadata, timestamps, hints |
| `labelLarge` / `Medium` / `Small` | `13sp` / `11.5sp` / `10.5sp` | Medium (`500`) | Tabs, stage words (raise `10.5sp` → `>= 11sp` floor in future polish!) |

**Hard Rules:**
- **No `FontWeight.Black` (`900`)** anywhere.
- **No decorative ALL-CAPS eyebrow spam.** Use calm sentence case.
- **Tabular numerals (`tnum`)** on every timer, date column, and count.

---

## 3. Spacing, Layout & Responsive Rules

- **Base grid:** `4dp` / `4px` (`4, 8, 12, 16, 20, 24, 32`).
- **Mobile (`360–599dp`):** Single-column layout, `16dp` outer horizontal margin, sticky bottom navigation bar (`Today`, `Learn`, `+`, `Journal`, `Progress`).
- **Compact/Foldable/Tablet (`600–899dp`):** Centered reading column (`max-width: 640dp`) with comfortable outer linen margin; optional side rail on desktop (`>= 900px`).
- **Desktop Web (`>= 900px`, if kept):** `max-width: 1040px`, 2-column where genuinely useful (e.g., Lesson + Note beside it, Journal Archive + Editor split), **never** stretching prose across `1400px`!
- **Reading measure:** Lesson/Script/Journal prose capped at **`~60–65` characters/line**.
- **Edge-to-edge (Android `targetSdk = 36`):** Proper `statusBarsPadding()`, `navigationBarsPadding()`, and `imePadding()` placed **inside** inner scrollable containers — zero double padding and zero obscured `Save` buttons above keyboards.

---

## 4. Component & Interaction Specification

| Component | Visual & Layout Rule | Interaction & Feedback Rule |
|---|---|---|
| **Navigation Bar** | Flat `surface` bg, `1dp line` top border; `4` text-labeled tabs + center accent `+` (`>= 48dp` targets) | Selected tab uses `accentText` + subtle `accentSoft` pill/underline + `selected` semantics (never color alone!) |
| **Primary Button** | `10dp` radius, `>= 48dp` height, `accent` fill, `onAccent` text | **Max 1 Primary Button per screen section.** Shows inline spinner/disabled state during async save; never double-submits |
| **Secondary Button** | `surfaceSunken` fill, `1dp line` border, `>= 48dp` height | Quiet hover/ripple feedback; safe neutral tone |
| **Cards (Hero Only)** | `14dp` radius, `surfaceRaised` / `surface` fill, `1dp line` border, **`0dp` shadow** | **Anti-nesting rule:** Never place bordered cards inside bordered cards inside cards! |
| **Editorial List Row** | Flat row separated by `1dp line` hairline divider, `>= 52dp` min height | Leading status icon/dot + title + max 1 subtitle line + trailing action/chevron |
| **Forms & Inputs** | Persistent label **above** field (never placeholder-only!), `surfaceSunken` bg, `1dp line` (`accent` on focus) | Inline plain-language error directly underneath; preserves typed text on validation failure |
| **Dialogs & Bottom Sheets** | Mobile: `ModalBottomSheet` (`20dp` top radius, drag handle, safe bottom inset). Desktop: centered modal (`Escape` closes, focus trapped) | Confirm **only** destructive/unsaved-loss actions (never nag on routine saves!) |
| **Progress Indicators** | Thin `4–6dp` rounded `ok` or `accent` track on `surfaceSunken`; **no rainbow gradients** | Always paired with plain words (*"3 of 5 practised · 1 applied"*), never ambiguous bare percentages |
| **Capability Stage Marker** | Small colored dot + **1 plain word** (`Explored`, `Practised`, `Applied`, `Consistent`) | Never a row of noisy glowing pills or emoji badges |
| **Practice Timer** | Large `JetBrains Mono` (`36–48sp`, `tnum`), calm pause/finish buttons (`>= 52dp`) | Gentle haptic on completion (if enabled); zero frantic flashing animations |
| **Feedback States** | **Success:** quiet inline toast/check (1–2s). **Warning / Low-Energy:** `warnSoft` calm banner. **Error:** `dangerSoft` banner with explicit *non-destructive recovery action* | **Ban:** confetti bursts, red guilt banners, idle pulsing buttons, fake progress bars |

---

## 5. Motion, Iconography & Theme Discipline

- **Motion:** Subtle `180–260ms` ease-out transitions. Respect OS `reducedMotion` / `prefers-reduced-motion` globally (instant fade/swap when enabled).
- **Icons:** Consistent single stroke set (`CairnIcons` on Android, `lucide-react` on Web), `18–20dp` inside `48dp` interactive hitbox. Keep emojis strictly out of chrome/navigation (optional user content only).
- **Contrast:** All text/background pairs must pass **WCAG AA** (`>= 4.5:1` normal text, `>= 3:1` large text/UI controls) in **both** Light Paper and Warm Evening Dark.

---

## 6. Android Accessibility & Font-Scale Checklist (To Verify on Real API 34+ Emulator)

- Minimum `48dp × 48dp` touch target on every button, tab, icon button, and checkbox.
- Tested dynamically at **`0.85×`, `1.0×`, `1.5×`, and `2.0×`** font scales: zero clipped labels, zero horizontal overflow, buttons wrap gracefully.
- Screen-reader (`TalkBack`): heading semantics, descriptive `contentDescription` on icon-only controls (`Low-Energy Day`, `Search`, `Reminders`, `More options`, `Quick capture`), `stateDescription` on toggles/habits, polite completion announcement on Practice Timer.
- Non-color-only signaling: every mood, status, error, and capability stage includes **text (and/or icon)** alongside color.
- **Honest Status (`VERIFIED FACT` from Phase 0):** Real Compose Accessibility Test Framework (ATF) checks on API 34+ are currently **`BLOCKED` / `UNVERIFIED`** locally and must execute on emulator CI during implementation phases.
