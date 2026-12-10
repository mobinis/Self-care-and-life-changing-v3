# Current Continuation Prompt — Cairn / BloomQuest v3.5.0 Plugin Platform

```text
Continue Cairn / BloomQuest (io.github.mobinis.cairn, v3.5.0 / versionCode 36) in /app/applet from Phase 0 completion.

Before editing, read:
- AI_CURRENT_STATE.md
- docs/PHASE_0_REPORT.md
- AI_TEST_EVIDENCE.md
- AI_SESSION_LOGS/2026-12-09_2145_phase0-audit-and-context-baseline.md

Ground truth on disk (verified 2026-12-09 21:45 PST):
- GitHub main is at 973c142; /app/applet matches across src/, samples/, tests/ and has clean docs/archive/, EXCEPT duplicate native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt is still present locally and must be removed first (PluginsScreens.kt owns PluginDeclarativeRenderer).
- Web checks pass right now: npm run verify:alarm-lock (7/7), npx tsc --noEmit (0 errors), npm test (354/354).
- Native toolchain (JDK 17 & Android SDK 36) is NOT currently installed in this container (BLOCKED until provisioned) and no local app-debug.apk exists.
- Protected boundaries (never modify): native/.../alarms/*, DirectBootAlarmCodec.kt, native/.../data/*, native/app/schemas/*, AndroidManifest.xml, native/app/build.gradle.kts, native/gradle/libs.versions.toml, native/debug-only.keystore, src/types/index.ts, and the 7 verify:alarm-lock Web files.

Execute Phase 1 cleanly in controlled chunks (no Phase 6+ host-surface contributions, themes, fonts, audio, ringtone, or watch features until Phase 1 contract parity is verified):
1. Chunk 1.1: Remove duplicate ui/components/PluginDeclarativeRenderer.kt and unify shared schema & validation in src/plugins/pluginSchema.ts and src/plugins/pluginValidator.ts matching canonical docs/plugin-context/HOST_COMPATIBILITY_PROFILE.json & PluginSchemaAndProfile.kt (slot approved.plugin.detail; deny-by-default capabilities plugin.metadata, plugin.storage, plugin.themeTokens, plugin.localComputation; explicit host.* deny list; 13 node types; 7 value types; structured PluginRecordItem collections; Tier 1 & Tier 2 quotas; NFC/SVG/cycle/depth security rules).
2. Chunk 1.2: Align src/plugins/{pluginStorage,pluginInterpreter,pluginHostBridge,pluginEditorEngine}.ts and src/components/plugins/{PluginDeclarativeRenderer,PluginsWorkspaceView}.tsx + TodayScreen.tsx to the unified schema.
3. Chunk 1.3: Sync samples/plugins/daily-calm-checkin*, public/assets/sample_plugins/daily-calm-checkin.bloomplugin, and native/app/src/main/assets/sample_plugins/daily-calm-checkin.bloomplugin byte-for-byte, align tests/fixtures/plugin-contract-v1.json and tests/pluginPlatformParity.test.ts (testing all 4 sample .bloomplugins + negative security corpus), verify Web checks + headless Playwright, provision JDK 17 / Android SDK 36 (if allowed), and run Native tests & lint before declaring Phase 1 complete.
```
