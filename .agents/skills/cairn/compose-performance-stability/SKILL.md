---
name: compose-performance-stability
description: Enforces nested-scroll hygiene, zero-raw-color theme token discipline, 48dp touch targets, edge-to-edge IME inset ordering, and LazyColumn key stability across Cairn Compose screens.
---

# Compose Performance & UI Stability in Cairn

## Core Rules

1. **Zero raw colors or black weights outside `ui/theme/`.**
   - Never write `Color.White`, `Color.Black`, `Color(0x...)`, or `FontWeight.Black` in screens or components; always read `LocalSanctuaryStyle.current` (`style.text`, `style.surfaceRaised`, `style.ember`, `style.onPrimary`, `style.line`, etc.) or `MaterialTheme.colorScheme.*`.
2. **Respect edge-to-edge & IME inset order on `Scaffold`.**
   - Configure `android:windowSoftInputMode="adjustResize"` in `AndroidManifest.xml`, call `enableEdgeToEdge()`, and set `window.isNavigationBarContrastEnforced = false` on API 29+.
   - Apply `.padding(innerPadding).consumeWindowInsets(innerPadding).imePadding()` on the inner content wrapper—never place `.imePadding()` on the outer `Scaffold` with a persistent `bottomBar`.
3. **Never nest unbounded scrollable containers in the same axis.**
   - Do not embed a `verticalScroll(rememberScrollState())` inside another `verticalScroll` or inside a `LazyColumn` item without explicit bounded `heightIn(max = ...)` or flattening all sections into a single `LazyColumn` with stable `key`s.
4. **48dp minimum touch targets & accessible tab/checkbox roles.**
   - All header square actions, tab chips, checkboxes, close buttons, and primary CTAs must satisfy `.heightIn(min = 48.dp)` or `.sizeIn(minWidth = 48.dp, minHeight = 48.dp)` with explicit `Role.Tab`, `Role.Checkbox`, or `Role.Button` semantics.
   - Prefer horizontally scrollable `LazyRow` tab strips with untruncated labels over cramped multi-row `chunked(3)` grids that clip on narrow phones.
5. **Respect reduced motion preferences.**
   - Read `LocalSanctuaryStyle.current.reducedMotion` and substitute `snap()` / zero-duration transitions when enabled.

## Review Checklist

- [ ] No raw color literals or `FontWeight.Black` outside `ui/theme/`.
- [ ] Single flat scroll hierarchy per screen/sheet; all `LazyColumn` items have stable keys.
- [ ] Minimum 48dp hitboxes on every interactive control and untruncated tab labels.
- [ ] Dialogs & composers respond cleanly to IME without pushing bottom navigation offscreen.
