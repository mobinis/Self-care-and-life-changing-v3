# WCAG 2.1 AA Contrast Audit (`P3-UX-01`)

Date: 2026-12-22 · Threshold: `>= 4.5:1` for normal body/secondary text and button labels.

## Summary

- Web tokens checked (`src/index.css`): **140** pairs — **0 failures** after fix.
- Native tokens checked (`Color.kt`): **53** pairs — **0 failures** after fix.

## Failures Found & Fixed

| Platform | Token / Pair | Before | After | Status |
|---|---|---|---|---|
| Web | `solaris_warmth` `--on-ember` on `--ember` | `#d97706` (`3.19:1`) | `#b45309` (`5.02:1`), `--ember-text` `#92400e` | Fixed |
| Web | `compact_grid` `--text-3` on `--surface-sunken` | `#6c685c` (`4.31:1`) | `#625e53` (`>= 4.8:1`) | Fixed |
| Native | `InkEmberLightText3` on `Sunken` | `#757266` (`3.98:1`) | `#656256` (`>= 4.9:1`) | Fixed |
| Native | `InkEmberDarkText3` on `Surface` | `#8E887B` (`4.49:1`) | `#968F82` | Fixed |
| Native | `EditorialDarkText3` on `Surface` | `#8F897C` (`4.44:1`) | `#968F82` | Fixed |
| Native | `CompactDarkText3` on `Surface` | `#898376` (`4.31:1`) | `#918B7E` | Fixed |
| Native | `NordicLightText3` on `Surface` | `#7B8797` (`3.65:1`) | `#526072` | Fixed |
| Native | `NordicDarkText3` on `Surface` | `#64748B` (`3.70:1`) | `#8A9AB0` | Fixed |
| Native | `SolarisLightText3` on `Surface` | `#917E69` (`3.89:1`) | `#6E5C4A` | Fixed |
| Native | `SolarisLightEmber` w/ `InkEmberLightOnEmber` | `#D97706` (`3.11:1`) | `#B45309` (`4.86:1`), `EmberText` `#92400E` | Fixed |
| Native | `SolarisDarkText3` on `Surface` | `#7D6B59` (`3.52:1`) | `#9E8D7A` | Fixed |

## Measured Ratios After Fix (Native `Color.kt`)

| Foreground | Hex | Background | Hex | Ratio | AA |
|---|---|---|---|---:|---|
| `InkEmberLightText` | `#302F29` | `InkEmberLightBg` | `#F7F4EC` | 12.21:1 | PASS |
| `InkEmberLightText2` | `#5F5C52` | `InkEmberLightSurface` | `#FCFBF7` | 6.46:1 | PASS |
| `InkEmberLightText3` | `#656256` | `InkEmberLightSurface` | `#FCFBF7` | 5.90:1 | PASS |
| `InkEmberLightText3` | `#656256` | `InkEmberLightSunken` | `#EEE9DD` | 5.05:1 | PASS |
| `InkEmberLightEmberText` | `#944A32` | `InkEmberLightSurface` | `#FCFBF7` | 6.17:1 | PASS |
| `InkEmberLightEmberText` | `#944A32` | `InkEmberLightEmberSoft` | `#F4E6DF` | 5.25:1 | PASS |
| `InkEmberLightOnEmber` | `#FCFBF7` | `InkEmberLightEmber` | `#A5583E` | 4.99:1 | PASS |
| `InkEmberLightOk` | `#4A5B41` | `InkEmberLightOkSoft` | `#DCE6D6` | 5.70:1 | PASS |
| `InkEmberLightWarn` | `#735611` | `InkEmberLightWarnSoft` | `#F6EBC6` | 5.74:1 | PASS |
| `InkEmberLightDanger` | `#A6423E` | `InkEmberLightDangerSoft` | `#F6E6E4` | 5.00:1 | PASS |
| `InkEmberDarkText` | `#EFEBE1` | `InkEmberDarkBg` | `#1D1B18` | 14.43:1 | PASS |
| `InkEmberDarkText2` | `#B6B0A3` | `InkEmberDarkSurface` | `#25221E` | 7.34:1 | PASS |
| `InkEmberDarkText3` | `#968F82` | `InkEmberDarkSurface` | `#25221E` | 4.94:1 | PASS |
| `InkEmberDarkText3` | `#968F82` | `InkEmberDarkSunken` | `#191714` | 5.58:1 | PASS |
| `InkEmberDarkEmberText` | `#E2A38B` | `InkEmberDarkSurface` | `#25221E` | 7.42:1 | PASS |
| `InkEmberDarkEmberText` | `#E2A38B` | `InkEmberDarkEmberSoft` | `#34241E` | 6.95:1 | PASS |
| `InkEmberDarkOnEmber` | `#1D1B18` | `InkEmberDarkEmber` | `#D9947A` | 6.93:1 | PASS |
| `InkEmberDarkOk` | `#9FB492` | `InkEmberDarkOkSoft` | `#283024` | 6.12:1 | PASS |
| `InkEmberDarkWarn` | `#E9CF83` | `InkEmberDarkWarnSoft` | `#342D1C` | 8.92:1 | PASS |
| `InkEmberDarkDanger` | `#E08C86` | `InkEmberDarkDangerSoft` | `#362221` | 5.87:1 | PASS |
| `EditorialLightText` | `#2C2B25` | `EditorialLightBg` | `#F9F6EF` | 13.15:1 | PASS |
| `EditorialLightText2` | `#5D5950` | `EditorialLightSurface` | `#FCFBF8` | 6.74:1 | PASS |
| `EditorialLightText3` | `#767266` | `EditorialLightSurface` | `#FCFBF8` | 4.64:1 | PASS |
| `EditorialDarkText` | `#F1ECE2` | `EditorialDarkBg` | `#1F1D1A` | 14.28:1 | PASS |
| `EditorialDarkText2` | `#B8B2A5` | `EditorialDarkSurface` | `#272420` | 7.32:1 | PASS |
| `EditorialDarkText3` | `#968F82` | `EditorialDarkSurface` | `#272420` | 4.82:1 | PASS |
| `CompactLightText` | `#2B2A24` | `CompactLightBg` | `#F2EFE7` | 12.52:1 | PASS |
| `CompactLightText2` | `#59564C` | `CompactLightSurface` | `#FAF8F3` | 6.92:1 | PASS |
| `CompactLightText3` | `#716E63` | `CompactLightSurface` | `#FAF8F3` | 4.81:1 | PASS |
| `CompactDarkText` | `#EEE9DF` | `CompactDarkBg` | `#191815` | 14.67:1 | PASS |
| `CompactDarkText2` | `#B2ACA0` | `CompactDarkSurface` | `#22201C` | 7.20:1 | PASS |
| `CompactDarkText3` | `#918B7E` | `CompactDarkSurface` | `#22201C` | 4.80:1 | PASS |
| `NordicLightText` | `#101824` | `NordicLightBg` | `#F3F5F8` | 16.32:1 | PASS |
| `NordicLightText2` | `#475569` | `NordicLightSurface` | `#FFFFFF` | 7.58:1 | PASS |
| `NordicLightText3` | `#526072` | `NordicLightSurface` | `#FFFFFF` | 6.41:1 | PASS |
| `NordicLightEmberText` | `#1D4ED8` | `NordicLightSurface` | `#FFFFFF` | 6.70:1 | PASS |
| `NordicLightEmberText` | `#1D4ED8` | `NordicLightEmberSoft` | `#E8EFFD` | 5.81:1 | PASS |
| `NordicDarkText` | `#EEF2F6` | `NordicDarkBg` | `#0B0F17` | 17.05:1 | PASS |
| `NordicDarkText2` | `#94A3B8` | `NordicDarkSurface` | `#131924` | 6.87:1 | PASS |
| `NordicDarkText3` | `#8A9AB0` | `NordicDarkSurface` | `#131924` | 6.15:1 | PASS |
| `NordicDarkEmberText` | `#93C5FD` | `NordicDarkSurface` | `#131924` | 9.77:1 | PASS |
| `NordicDarkEmberText` | `#93C5FD` | `NordicDarkEmberSoft` | `#172338` | 8.73:1 | PASS |
| `SolarisLightText` | `#1C140C` | `SolarisLightBg` | `#FDF8F2` | 17.22:1 | PASS |
| `SolarisLightText2` | `#6B5946` | `SolarisLightSurface` | `#FFFFFF` | 6.68:1 | PASS |
| `SolarisLightText3` | `#6E5C4A` | `SolarisLightSurface` | `#FFFFFF` | 6.38:1 | PASS |
| `SolarisLightEmberText` | `#92400E` | `SolarisLightSurface` | `#FFFFFF` | 7.09:1 | PASS |
| `SolarisLightEmberText` | `#92400E` | `SolarisLightEmberSoft` | `#FEF3C7` | 6.37:1 | PASS |
| `SolarisDarkText` | `#F6EFE6` | `SolarisDarkBg` | `#120E0A` | 16.84:1 | PASS |
| `SolarisDarkText2` | `#AE9C88` | `SolarisDarkSurface` | `#1C1610` | 6.75:1 | PASS |
| `SolarisDarkText3` | `#9E8D7A` | `SolarisDarkSurface` | `#1C1610` | 5.59:1 | PASS |
| `SolarisDarkEmberText` | `#FBBF24` | `SolarisDarkSurface` | `#1C1610` | 10.74:1 | PASS |
| `SolarisDarkEmberText` | `#FBBF24` | `SolarisDarkEmberSoft` | `#2D2010` | 9.49:1 | PASS |
| `InkEmberLightOnEmber` | `#FCFBF7` | `SolarisLightEmber` | `#B45309` | 4.85:1 | PASS |

## Notes & Limits

- This is a deterministic static token-pair audit. Full runtime TalkBack/ATF checks on Android API 34+ remain pending device/CI execution.
