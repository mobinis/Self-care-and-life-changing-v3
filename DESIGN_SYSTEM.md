# BloomQuest — Modern Glass OS Design System

**Visual Identity:** Modern Glass OS  
**Visual Intensity:** Immersive  
**Organization:** Hybrid  
**Design Authority:** Section 2 of BloomQuest Canonical Product Specification  

---

## 1. Design Philosophy

Modern Glass OS provides an immersive, tactile, and calm computing environment. It balances deep optical depth with razor-sharp typography, high-contrast legibility, and refined micro-motion.

### Core Principles
1. **Translucent Glass Hierarchies**: Surfaces use subtle backdrops (`backdrop-blur-md` to `backdrop-blur-xl`) with fine 1px hairline borders (`border-white/10` to `border-white/15`) to establish depth without visual clutter.
2. **Deep Slate & Charcoal Canvas**: Deep dark backgrounds (`#0a0e17` and `#0f172a`) prevent eye fatigue, conserve OLED battery life on mobile devices, and make vibrant accent states stand out.
3. **Intentional Chromatic Accents**: Color is used strictly to convey meaning and domain identity—never as decorative noise:
   - **Learn / Mind**: Electric Cyan (`#06b6d4`, `rgb(6, 182, 212)`)
   - **Build / Focus**: Warm Amber (`#f59e0b`, `rgb(245, 158, 11)`)
   - **Body / Calisthenics**: Emerald Mint (`#10b981`, `rgb(16, 185, 129)`)
   - **Spirit / Virtues**: Royal Violet (`#8b5cf6`, `rgb(139, 92, 246)`)
   - **Urge Surfing / Calm**: Deep Oceanic Teal (`#0d9488`, `rgb(13, 148, 136)`)
   - **Anti-Goals / Destructive**: Crimson Red (`#ef4444`, `rgb(239, 68, 68)`)
4. **Accessible Contrast & Touch Targets**: All interactive elements maintain a minimum 44×44px touch target, WCAG AA contrast ratio (>= 4.5:1), and accessible text alternatives.

---

## 2. Design Tokens & CSS Variables

Tailwind CSS v4 is used with custom utility classes and design tokens:

### Surface Tokens
```css
/* Glass Card Level 1: Standard content card */
.glass-card {
  background: rgba(15, 23, 42, 0.75);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(255, 255, 255, 0.08);
  box-shadow: 0 4px 20px -2px rgba(0, 0, 0, 0.35);
}

/* Glass Card Level 2: Elevated popover / floating action panel */
.glass-modal {
  background: rgba(10, 14, 23, 0.92);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border: 1px solid rgba(255, 255, 255, 0.12);
  box-shadow: 0 20px 40px -4px rgba(0, 0, 0, 0.6);
}

/* Glass Interactive: Buttons, switches, pills */
.glass-interactive {
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  transition: all 180ms cubic-bezier(0.4, 0, 0.2, 1);
}
.glass-interactive:hover {
  background: rgba(255, 255, 255, 0.09);
  border-color: rgba(255, 255, 255, 0.2);
}
.glass-interactive:active {
  transform: scale(0.98);
}
```

---

## 3. Typography & Hierarchy

BloomQuest uses clean, humanistic typography optimized for mobile screens:
- **Headings (H1, H2)**: Bold / Extrabold, tracking-tight, with high readability.
- **Body & Captions**: Medium weight, relaxed line-height (1.5), anti-aliased.
- **Data & Numbers**: Monospaced font features (`font-mono` / `tabular-nums`) for timers, countdowns, reps, weights, and percentage calculations to prevent visual layout shifts.

| Element | Class | Size / Weight | Usage |
|---|---|---|---|
| Page Title | `text-2xl font-bold` | 24px / 700 | Primary screen headers (Today, Growth, etc.) |
| Section Header | `text-lg font-semibold` | 18px / 600 | Card titles and grouping headers |
| Body Text | `text-sm font-normal text-slate-300` | 14px / 400 | Standard descriptive paragraphs & checklists |
| Micro / Meta | `text-xs font-medium text-slate-400` | 12px / 500 | Badges, tags, timestamps, secondary labels |
| Metric Display | `text-3xl font-extrabold font-mono` | 30px / 800 | Timer counts, streak numbers, XP gains |

---

## 4. Component Standards

### 1. Primary Navigation Bar (`BottomNav.tsx`)
- Fixed bottom dock with safe-area padding for mobile displays.
- Floating translucent glass pill with backdrop blur.
- Center elevated Floating Action Button (FAB) with radial speed-dial action sheet.

### 2. Modals & Drawers
- Mobile bottom-sheet layout on small viewports (<640px) expanding up to 90vh with touch swipe-to-dismiss.
- Centered floating glass dialog on tablet/desktop viewports (>=640px).
- Strict keyboard escape and backdrop click dismissal.

### 3. Visual Charts & Canvases
- **Urge Surfing Wave**: 60fps dynamic HTML5 Canvas rendering sine wave oscillations with smooth anti-aliased Bézier curves.
- **Radar Charts & Heatmaps**: Clean responsive SVG rendering avoiding heavy external charting bundles.
- **High-DPI Muscle Anatomy**: Scaled SVG paths with vector gradients and responsive interactive hit-zones.

---

## 5. Animation & Motion Guidelines

- **Duration**: Fast and crisp (150ms to 250ms) for micro-interactions (button presses, checkboxes, tab switches); moderate (300ms to 400ms) for modal entries and drawers.
- **Easing**: Exponential ease-out (`cubic-bezier(0.16, 1, 0.3, 1)`) for natural, physical deceleration.
- **Reduced Motion Support**: All CSS and JS transitions must honor `@media (prefers-reduced-motion: reduce)` by falling back to instantaneous opacity shifts.
