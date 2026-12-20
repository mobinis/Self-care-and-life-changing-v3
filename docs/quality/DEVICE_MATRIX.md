# Device Matrix

| Target | API Level | ABI / Profile | Execution Mode | Purpose |
|---|---:|---|---|---|
| Cloud Emulator Smoke | API 35 (Android 15) | `x86_64`, `pixel_6`, `google_apis` | PR & push to `main` | Fast edge-to-edge, Keystore, Compose UI, WorkManager, and loopback HTTP gate |
| Cloud Compatibility A | API 34 (Android 14) | `x86_64`, `pixel_6`, `google_apis` | Nightly (`04:20 UTC`) & manual | Android 14 exact-alarm / full-screen intent permission behavior |
| Cloud Compatibility B | API 26 (Android 8.0, `minSdk`) | `x86_64`, `pixel_6`, `google_apis` | Nightly (`04:20 UTC`) & manual | Notification channel creation, Keystore baseline, storage APIs |
| Physical Device (OEM) | API 31–36 | `arm64-v8a` | Manual pre-release | Real reboot Direct Boot unlock, OEM battery killer Doze alarm firing, biometric prompt, real SAF/image picker |

> Note: Cloud emulators validate Android framework APIs cleanly, but **OEM battery optimization, real power-cycle Direct Boot alarms, and hardware biometric sensors** still require a physical device check before production release.
