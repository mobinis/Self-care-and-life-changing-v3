# Defect and Repair Ledger

## 1. Summary of Audited and Resolved Defects

| Defect ID | Severity | Scope | Title / Symptom | Status | Resolution / Gating Reason |
|---|---|---|---|---|---|
| **DEF-WEB-003** | CRITICAL | Web Preview | 14-day `PlannedVsActualBarChart` caused 140px horizontal viewport blowout on 360x800 | **FIXED** | Wrapped chart in `overflow-x-auto min-w-[420px]` in `src/components/analytics/AnalyticsCharts.tsx`. Tested on 360x800 viewport. |
| **DEF-SEC-002** | CRITICAL | Web & Native | VideoLibraryScreen allowed arbitrary URL schemes (`javascript:`, `data:`) on video cards | **FIXED** | Applied `validateHttpUrl()` in `src/screens/VideoLibraryScreen.tsx` and `src/utils/libraryResourceEngine.ts`. Disallowed non-HTTP/HTTPS. |
| **DEF-SEC-001** | CRITICAL | Full-Stack | SSRF vulnerability: custom platform URLs allowed private, loopback, and metadata IPs | **FIXED** | Implemented `isPrivateOrReservedHostname` blocking RFC1918, CGNAT, link-local, loopback, and metadata hosts in `server/aiGatewayHandler.js`, `src/utils/cloudAiHubEngine.ts`, and `CloudAiHubEngine.kt`. |
| **DEF-WEB-001** | HIGH | Web Preview | Unhandled rejection when server AI Gateway returns 503 or empty catalog | **FIXED** | Exported and integrated `createFallbackProvidersCatalog()` in `src/utils/cloudAiHubEngine.ts`, `CloudAiHubPanel.tsx`, and `JournalSelectionRewriteModal.tsx`. |
| **DEF-WEB-002** | HIGH | Web Preview | Double-click race condition on proposal Apply button dispatched duplicate actions | **FIXED** | Added `if (proposal.status !== 'pending_approval') return;` idempotency check in `CloudAiHubPanel.tsx`. |
| **DEF-NAT-003** | MEDIUM | Native Android | Reverting goal/roadmap adjustment left proposal status ambiguously as "applied" | **FIXED** | Updated proposal status to `"undone"` upon revert in `CloudAiHubEngine.kt`. Added unit test in `CloudAiHubEngineTest.kt`. |
| **DEF-NAT-004** | HIGH | Native Android | `buildAndValidatePluginDraft` omitted `record_list` / `timer_countdown` capabilities | **FIXED** | Added capability derivation and preserved `durationMinutes`, `recordCollection`, and `fields` in `CloudAiHubEngine.kt`. |
| **DEF-NAT-002** | MEDIUM | Native Android | `CloudContextSharePolicy` had over-permissive default opt-ins for user context | **FIXED** | Changed default opt-ins to `false` for goals, roadmaps, habits, and skills in `CloudAiHubEngine.kt`. |
| **DEF-NAT-001** | CRITICAL | Native Android | `AndroidManifest.xml` lacks `android.permission.INTERNET`, causing `SecurityException` | **GATED** | `AndroidManifest.xml` is protected by user prompt constraint. Added null-safe stream reading and explicit diagnostic exception handling for `DEF-NAT-001` in `CloudAiHubEngine.kt`. |
| **DEF-UI-001** | LOW | Web & Native | Sage-green hex color tokens in reminder modals diverge from calm monochrome tokens | **GATED** | `src/components/reminders/AdaptiveReminderCenterModal.tsx` and `HighPriorityAlarmModal.tsx` are locked by `verify:alarm-lock` SHA-256 baseline. Preserved as protected boundary. |

---

## 2. Detailed Technical Repair Reports

### DEF-WEB-003: Horizontal Chart Viewport Blowout
- **Location:** `src/components/analytics/AnalyticsCharts.tsx`
- **Issue:** On the 360px wide Samsung Galaxy M31s portrait viewport, rendering 14 individual day bars with labels and spacing required 420px. Without an overflow container, this widened the document body to 500px+, creating horizontal scrolling and broken navigation.
- **Fix:** Enclosed the SVG bar chart inside `<div className="overflow-x-auto pb-2"><div className="min-w-[420px]">...</div></div>`.
- **Verification:** Playwright DOM inspection confirms `document.documentElement.scrollWidth === 360` with zero viewport blowout.

### DEF-SEC-002: Video/Book Resource URL Sanitization
- **Location:** `src/screens/VideoLibraryScreen.tsx` & `src/utils/libraryResourceEngine.ts`
- **Issue:** Resource cards rendered anchor links with `href={video.url}` without verifying protocol safety, permitting `javascript:` or `data:text/html` payloads.
- **Fix:** Integrated `validateHttpUrl(url)` which enforces `http:` or `https:` protocols and strips unsafe schemes.
- **Verification:** Automated unit test in `tests/audit/quality-fixes-regression.test.ts` confirms rejection of malicious schemes.

### DEF-SEC-001: Cloud AI Hub SSRF Prevention
- **Location:** `server/aiGatewayHandler.js`, `src/utils/cloudAiHubEngine.ts`, `native/.../CloudAiHubEngine.kt`
- **Issue:** Users configuring custom AI platform endpoints could supply internal IP addresses (e.g., `http://169.254.169.254/latest/meta-data/` or `http://10.0.0.1`), exposing local services to Server-Side Request Forgery.
- **Fix:** Introduced `isPrivateOrReservedHostname` across Node server, Web client, and Kotlin domain engines. Disallows loopback (127.0.0.0/8, ::1, localhost), private networks (10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16), link-local (169.254.0.0/16), CGNAT (100.64.0.0/10), IPv6 ULA (fc00::/7), and cloud metadata endpoints (`metadata.google.internal`).
- **Verification:** Unit tested in `tests/audit/quality-fixes-regression.test.ts` and `CloudAiHubEngineTest.kt`.
