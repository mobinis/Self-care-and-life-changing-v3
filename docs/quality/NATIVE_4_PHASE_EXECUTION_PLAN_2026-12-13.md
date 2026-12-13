# Cairn / BloomQuest — 4-Phase Native Android Overhaul Plan

**Date:** 2026-12-13  
**Target App:** `native/` (`io.github.mobinis.cairn`, `v3.5.0`, `versionCode = 36`)  
**Target Device:** Samsung Galaxy M31s (`360x800 dp`, Android 12 / One UI 4.1)

---

## Phase 1 — Toolchain, Cleanup, Unified Companion Backups & Safe Network Permissions
1. Workspace cleanup & baseline verification (`app/applet/`, scratch root artifacts removed).
2. Low-memory container JDK 17 & Android SDK setup (`-Xmx960m -XX:+UseSerialGC`).
3. Zero-migration companion backup unification (`AppState` optional fields + `CompanionStateBackupBridge`).
4. Opt-in `INTERNET` + `ACCESS_NETWORK_STATE` permissions with loopback-only cleartext exception.
5. Real Native compile, JUnit/Robolectric verification, and APK assembly (`app-debug.apk`).

## Phase 2 — Cross-Feature ID Graph & Canonical Activity Event Spine (PLANNED)
Unify goal/task/habit/system/journal/time-block cross-feature links via stable IDs and deterministic cascades without changing Room v4.

## Phase 3 — Plain-Language UX, M31s `360x800 dp` Layout & Reliability Polish (PLANNED)
Audit every screen and modal dialog on `360x800 dp` (`imePadding`, `verticalScroll`, `48.dp` targets, plain English wording, accessibility).

## Phase 4 — Cloud AI Gateway, Declarative Plugin Sandbox & Release Sign-Off (PLANNED)
End-to-end Cairn Cloud AI Gateway client & approval/undo hardening, visual plugin builder round-trip verification, release checks, and Galaxy M31s handoff.
