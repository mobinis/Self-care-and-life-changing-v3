# Cairn — Test Coverage Matrix

| Suite | Scope | Count | Latest Verified Status |
|---|---|---|---|
| Native JVM Unit & Robolectric | Domain engines, Room/DataStore persistence, StrictMode startup guards, PIN/backup crypto, AI provider scoping, SSRF, navigation | `100` files / `1,048 @Test` | **CI `50971666463`: PASS (`1,047/1,047`)**; `+1` lifecycle test added (`CI_PENDING`); local `SKIP_ENVIRONMENT` (no JDK 17). |
| Android Instrumentation (`androidTest`) | 12 routes, 14 GrowthHubs, sub-tabs, Time-Blocking 24h grid, PIN lock/unlock/recreate, alarms/receivers, plugins, AI Hub | `13` files / `85 @Test` | **API 26: PASS (`85/85`)** · **API 34 & API 35: FAIL (`#74`, `post_recreate_unlock`)** in CI `50971666463`. |
| Aggressive Emulator Exploration & Chaos | Cold launch, 12 routes, 14 hubs, 8 adversarial deep links, font scale `0.85`–`2.0`, rotation, dark/light, memory trim, process death, strict Monkey | `1` harness + UIAutomator verifier | **API 35: PASS (`#101` `CLEAN`)** in CI `50971666463` (job `157360065748`). |
| Web Companion Engine Tests | Pure TS engines, backup sanitization, prototype pollution guards, SM-2, circadian bands, constellation layout, retryable lazy loader | `64` tests (`run-web-tests.mjs`) | **PASS locally** (`64/64`, `0` fail) & **PASS in CI** (`50971666452` / `50971666463`). |
| Static & Governance Checks | `verify_agent_skills.py`, `check_kotlin_syntax.py`, `check_static_quality.py`, `validate-test-inventory.py`, `bash -n`, `node --check` | `6` deterministic checks | **PASS locally** & **PASS in CI** (`50971666452`). |
| QA Script Self-Tests | `verify_uiautomator_screen.py`, `generate-bug-report.py`, `run-android-instrumentation-fast.py` | `3` self-test suites | **PASS locally**. |
| Redesigned GitHub Pages (`docs/site/`) | Live v1 (`1440×900`) & elevated local v2 (`1440×900` light/dark, `390×844` mobile), MVD switcher, animated SVG diagram, console errors | Browser verification (`playwright-cli`) | **Live v1: PASS (`HTTP/2 200`)** · **Local v2: PASS (`0` errors, `0` overflow, `4/4` images loaded)**; redeploy `CI_PENDING`. |
| Physical Device & TalkBack ATF | Real-device Accessibility Test Framework (API 34+), real Doze/Direct-Boot reboot alarms, release keystore signing | Manual | **NOT EXECUTED** (requires physical hardware & release signing config). |
