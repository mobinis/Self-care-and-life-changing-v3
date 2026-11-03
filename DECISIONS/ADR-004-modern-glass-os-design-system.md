# ADR-004: Modern Glass OS Visual Direction

## Status
Accepted

## Context
Earlier drafts and notes in the repository referenced various visual themes (e.g. Sage Sanctuary, warm earth tones, flat cards). Section 2 of the BloomQuest Canonical Project Specification firmly establishes **Modern Glass OS** as the authoritative visual identity:
- Organization: Hybrid
- Visual Intensity: Immersive
- Aesthetics: Translucent glass layers, deep slate canvas, cyan/amber/emerald chromatic accents, restrained micro-motion.

## Decision
1. Standardize UI styling on Modern Glass OS design tokens using Tailwind CSS v4.
2. Deprecate flat opaque container styling in favor of `backdrop-blur-md` glass panels with delicate `rgba(255, 255, 255, 0.08)` hairline borders.
3. Use dark slate canvas (`#0b0f17` / `#0f172a`) to enhance visual depth, save battery on OLED displays, and eliminate visual clutter.
4. Maintain strict contrast (WCAG AA) and provide instant transitions when `prefers-reduced-motion` is active.

## Consequences
- **Positive**: Cohesive, premium, modern aesthetic that feels like a unified operating system rather than a collection of separate web pages.
- **Negative**: Visual layers must be audited to ensure rendering performance remains 60fps on low-end mobile devices without excessive GPU compositor layer bloat.
