# Screen and Control Inventory

## 1. Native Android (Jetpack Compose) Screen Inventory
*Namespace:* `com.selfcarehero.nativeapp`  
*Architecture:* Kotlin, Jetpack Compose, Material 3, Clean Architecture ViewModel + StateFlow  
*Display Target:* Samsung Galaxy M31s (360 x 800 dp, ~403 dpi)

| Screen Name | File Path | Primary Controls | Lifecycle & Data Sources | Verification Status |
|---|---|---|---|---|
| **TodayScreen** | `native/.../ui/screens/TodayScreen.kt` | Now Card, Next Block, Planned Timeline, Focus Quick Create, MVD/Low-Energy Toggle | StateFlow from `SanctuaryViewModel`, Room `TimeBlockDao`, AlarmManager | Unit contract written; Android runtime BLOCKED |
| **HabitsScreen** | `native/.../ui/screens/HabitsScreen.kt` | Daily Habit Cards, Streak Counter, Friction Gate Sheet, XP Badge, New Habit FAB | Room `HabitDao`, `SkillTreeDao`, StateFlow | Unit contract written; Android runtime BLOCKED |
| **GrowthScreen** | `native/.../ui/screens/GrowthScreen.kt` | 12 Specialist Hubs Grid, Franklin Virtues Card, Systems Library Link, Roadmap Tree | StateFlow, `JournalHubEngine`, `LibraryResourceEngine` | Unit contract written; Android runtime BLOCKED |
| **InsightsScreen** | `native/.../ui/screens/InsightsScreen.kt` | Deep Analytics, Planned vs Actual Chart, Energy Distribution, Weekly Review Button | Room analytics aggregation, StateFlow | Unit contract written; Android runtime BLOCKED |
| **SettingsScreen** | `native/.../ui/screens/SettingsScreen.kt` | PIN Security, Backup/Restore SAF, Cloud AI Hub Config, Sound & Haptics | `BackupSafManager`, `PinSecurityAndBackupEngine`, `CloudAiHubEngine` | Unit contract written; Android runtime BLOCKED |
| **JournalHubDialog** | `native/.../ui/components/JournalHubDialog.kt` | Note Editor, Markdown Preview, Tags Chips, Distill Button, Rewrite Modal | `JournalHubEngine`, Room `JournalEntryDao` | Unit contract written; Android runtime BLOCKED |
| **CloudAiHubDialog** | `native/.../ui/components/CloudAiHubDialogContent.kt` | 11 Provider Radios, API Key / Secret Input, Privacy Opt-in Toggles, Proposal Review | `CloudAiHubEngine`, `aiGatewayHandler` proxy | Unit contract written; Android runtime BLOCKED |

---

## 2. Web Preview Parity Inventory
*Framework:* React 19, TypeScript 5.7, Tailwind CSS v4, Vite 6  
*Palette:* Calm Monochrome Ink & Ember (`#0F172A`, `#E2E8F0`, `#F59E0B`, `#10B981`)  
*Viewport Standard:* 360 x 800 px portrait (Galaxy M31s reference)

| Screen / Component | File Path | Visual & Behavioral Invariants | Web Preview Status |
|---|---|---|---|
| **App Shell & HeaderBar** | `src/components/HeaderBar.tsx` | Sticky 48px header, Date display, Low-Energy toggle, Sanctuary mode indicator | PASS (Verified in browser) |
| **Bottom Navigation** | `src/components/Navigation.tsx` | 4 Tabs (Today, Habits, Growth, Insights), 48dp touch targets, SVG icons | PASS (Verified in browser) |
| **Action Sheet** | `src/components/ActionSheet.tsx` | Bottom drawer with Focus Timer, Add Block, Quick Note, Cloud AI Hub | PASS (Verified in browser) |
| **PlannedVsActualBarChart** | `src/components/analytics/AnalyticsCharts.tsx` | Horizontal scroll (`overflow-x-auto min-w-[420px]`), 14-day bars, zero page blowout | PASS (DEF-WEB-003 Fixed & Verified) |
| **VideoLibraryScreen** | `src/screens/VideoLibraryScreen.tsx` | Category tabs, Video cards, Progress bar, Sanitized HTTP/HTTPS links | PASS (DEF-SEC-002 Fixed & Verified) |
| **BookLibraryScreen** | `src/screens/BookLibraryScreen.tsx` | Reading progress, Chapters logged, Quote capture, Safe web URLs | PASS (Verified in browser) |
| **FranklinVirtuesScreen** | `src/screens/FranklinVirtuesScreen.tsx` | 13 Virtues rotation, Daily fault matrix, Weekly compounding tracker | PASS (Verified in browser) |
| **CloudAiHubPanel** | `src/components/copilot/CloudAiHubPanel.tsx` | 11 Providers selector, Status pill, Proposal review card, Undo action | PASS (DEF-WEB-001 & DEF-WEB-002 Verified) |
| **PluginStudioScreen** | `src/screens/PluginStudioScreen.tsx` | Installed plugins, Declarative manifest import, Deterministic Distiller | PASS (Verified in browser) |

---

## 3. Visual Parity Compliance Matrix
1. **Typography:** Standard system sans font stack matching Roboto / One UI 3.
2. **Spacing & Padding:** Strict 8dp grid (8, 16, 24, 32px), touch targets >= 48dp.
3. **Ink & Ember Theme Tokens:**
   - Background Light: `#FFFFFF` / Slate-50; Dark: `#090D16` / Slate-950.
   - Text Primary Light: `#0F172A`; Dark: `#F8FAFC`.
   - Accent Ember: `#D97706` / Amber-600.
4. **Horizontal Overflow Check:** Full DOM audits on 360x800 confirm `window.innerWidth === 360` and `document.documentElement.scrollWidth === 360`. Zero horizontal scrollbars.
