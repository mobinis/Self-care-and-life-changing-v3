---
name: cairn-defensive-security-bug-hunt
description: >
  Defensive application security review and deep bug-hunting checklist tailored
  to Cairn (offline-first Android Jetpack Compose + React/TypeScript web preview).
  Audits OWASP MASVS v2.0 boundaries, URL/intent/URI validation, archive safety,
  Keystore/PIN/backup integrity, concurrency/alarm races, and React state/storage
  hardening. Strictly defensive—never introduces exploit payloads or offensive tools.
---

# Cairn Defensive Security & Bug-Hunting Checklist

Use this skill whenever performing a whole-repo bug hunt, pre-release security
audit, or hardening pass on **Cairn** (`native/` Android app and `src/` web preview).
Keep every check strictly **defensive**: identify root-cause bugs and hardening
opportunities, patch them safely in place, and verify with automated tests.

## 1. Android Entry Points, URLs & IPC Boundaries

- **Explicit export posture:** Verify every `<activity>`, `<service>`, and
  `<receiver>` in `native/app/src/main/AndroidManifest.xml` declares
  `android:exported` explicitly. Internal components (`AlarmReceiver`,
  `AlarmRingingService`, `HardAlarmActivity`) must remain `exported="false"`.
- **No prefix-bypass URL checks:** Never validate URLs with
  `startsWith("http://localhost")` or `startsWith("http://10.0.2.2")`. Always
  parse with `URI(...)` and verify scheme + exact normalized host via
  `CloudAiHubEngine.isSafeServerBaseUrl(...)` or
  `SafeExternalLinkPolicy.normalizeSafeHttpUrl(...)`.
- **Strict URI schemes for local media/files:** Validate every `content://`,
  `android.resource://`, and `file://` URI before passing to `MediaPlayer`,
  `ContentResolver`, or SAF streams. Canonicalize local paths and confirm they
  stay strictly inside app-owned roots (`canonical.startsWith(root + File.separator)`).
- **Zero WebView / dynamic code loading:** Confirm zero `WebView`,
  `addJavascriptInterface`, `DexClassLoader`, or shell execution calls exist in
  production source.

## 2. Archives, Backups & Untrusted JSON Parsing

- **ZIP extraction safety:** Every `ZipInputStream` consumer must enforce:
  - Maximum entry count cap.
  - Rejection of `..`, leading `/`, `\`, null bytes (`\u0000`), and control characters.
  - Bounded streaming decompression byte limit (never unbounded `readBytes()`).
  - Compression ratio check against spoofed zip-bomb entries.
  - Constant-time hash comparison (`MessageDigest.isEqual`) for integrity files.
- **Atomic writes & recovery:** Critical files (`DeviceProtectedAlarmStore`,
  backup restore points) must write and read through `androidx.core.util.AtomicFile`
  so mid-write power loss recovers cleanly from `.bak`.
- **Prototype-pollution & schema guards (Web):** Every JSON import or
  `localStorage` load in `src/` must strip `__proto__`, `constructor`, and
  `prototype` keys, validate types/bounds, and fall back gracefully on corrupt data.

## 3. Secrets, Crypto, PIN & Logging Hygiene

- **No hardcoded secrets:** Scan for API keys, tokens, or credentials across
  source and resources. Never log PINs, passphrases, tokens, journal text, or
  ciphertext.
- **Strong cryptography only:** Use `AES/GCM/NoPadding` with Android Keystore
  or PBKDF2-HMAC-SHA256 (`>= 210_000` iterations) with random salt. Never use
  `ECB`, `MD5`, `SHA-1`, or `DES`.
- **Monotonic & bounded timers:** Clamp cooldowns (`PinAttemptLimiter.MAX_LOCKOUT_MS`),
  alarm wake-locks, and audio preview `Thread.sleep` durations so clock rollbacks
  or malformed configs cannot hang threads or lock out users indefinitely.
- **Honest privacy copy:** UI disclosures must accurately match declared
  permissions (e.g., optional user-configured AI endpoints stay off by default).

## 4. Alarm, Coroutine & Lifecycle Bug Hunting

- **Foreground service ordering:** Call `ServiceCompat.startForeground(...)`
  before wake-lock acquisition, DB I/O, or media playback inside `startRinging()`.
- **No `GlobalScope`:** Use supervised scopes (`SupervisorJob() + Dispatchers.IO`)
  with bounded timeouts inside receivers.
- **Re-entry & race checks:** Check for stale `useMemo` dependencies (such as
  date rollovers past midnight), non-persisted interactive session state that users
  expect to survive reload, and `AlarmClock` ownership checks so another app's
  alarm never masks Cairn's health probes.
- **Back-to-back scheduling:** Ensure reschedule passes use `minLeadMs = 0L` with
  explicit `excludeFiredKeys` so alarms 1 minute apart are never skipped.

## 5. Verification Workflow

1. Run the repository defensive scan for URL prefix checks, unsafe schemes,
   secrets, WebViews, `GlobalScope`, unbounded `Thread.sleep`, empty catches,
   and `dangerouslySetInnerHTML`/`eval`.
2. Run `npm test && npm run lint` and `python3 .github/scripts/verify_agent_skills.py`.
3. Inspect the running web preview across desktop & mobile (light & dark mode)
   checking console errors, keyboard accessibility, and state persistence across reload.
4. Record fixed root causes, remaining environment-blocked checks (such as Gradle
   or physical Android device tests), and verified safeguards concisely.
