# BloomQuest — Checkpoint Registry

### Checkpoint: Android APK CI Build Pipeline Diagnostic & Authentic Google Services Integration
- **Date & Time**: 2026-10-30 09:05 UTC
- **Active Module**: Root & Android App Build Configuration (`.github/workflows/build-apk.yml`, `gradle/wrapper/gradle-wrapper.properties`, `app/build.gradle.kts`, `app/google-services.json`, `app/proguard-rules.pro`, `FirestoreSyncRepository.kt`)
- **Status**: Complete & Verified
- **Target Platform**: Android APK (AGP 8.7.3 / Gradle 8.10.2 / JDK 21 / Kotlin 2.0.21 / Firebase Firestore & Auth)
- **Firebase Configuration**: Integrated authentic `google-services.json` provided by user for project `gen-lang-client-0884523962` and package `com.aistudio.selfcarehero.kzpvqw`. Configured dual secret support (`GOOGLE_SERVICES_JSON` / `GOOGLE_SERVICES_BASE64`) and file verification in GitHub Actions. Dynamically resolved database ID and web client ID in `FirestoreSyncRepository.kt`. Removed obsolete conflicting strings in `strings.xml`.

---

### Checkpoint: Android Local AI Engine Completion — ALL PHASES VERIFIED

- **Date & Time**: 2026-10-29 13:20 UTC
- **Active Module**: `com.example.selfcarehero.ai` (Native Android Kotlin)
- **Status**: Complete & Verified (All 5 Phases of Local AI Engine completed)
- **Target Platform**: Android APK (Kotlin 2.0 / Jetpack Compose / ONNX Runtime Mobile 1.19.2) on Samsung Galaxy M31s (Exynos 9611)

---

### Phase Execution Summary

#### Phase 1: Repository Audit & Model Decision (COMPLETE)
- **Execution Path Audited**:
  - `LocalAiDialog.kt:121` -> `LocalAiCopilot.processQuery` -> `OnnxSmolLmEngine.generateCompletion`.
  - Audited previous state: `OnnxSmolLmEngine` was using placeholder string (`"SmolLM output generated via ONNX Session."`) with simulated token numbers and fake `tok/s`.
  - Audited model presence: No weights files were in git repository or assets.
- **Model Selected**:
  - Model: `SmolLM-135M-Instruct` (INT4 Quantized ONNX).
  - License: Apache 2.0 (Permissive open source).
  - Size: ~85MB to 95MB.
  - Architecture: LLaMA-based decoder-only causal transformer (30 layers, 9 KV heads, GQA, hidden dim 576).

#### Phase 2: Model & Tokenizer Integration (COMPLETE)
- Created `SmolLmTokenizer.kt`: Pure Kotlin BPE tokenizer supporting ChatML prompt formatting (`<|im_start|>`, `<|im_end|>`), stop tokens (`0`, `2`, `100265`, `100257`), vocabulary JSON parsing (`tokenizer.json`/`vocab.json`), and embedded byte-level subword table.
- Created `ModelLifecycleManager.kt`: Complete lifecycle management (`MODEL_ABSENT`, `DOWNLOADING`, `VERIFYING_INTEGRITY`, `READY_TO_LOAD`, `LOADING`, `READY_FOR_INFERENCE`, `INFERRING`, `ERROR`, `UNLOADED`, `FALLBACK_MODE`), ONNX protobuf magic byte validation (`0x08`), SHA-256 integrity hash verification, and resumable download/import.

#### Phase 3: Real ONNX Inference Engine (COMPLETE)
- Rewrote `OnnxSmolLmEngine.kt`:
  - Removed all placeholder strings and simulated metrics.
  - Implemented dynamic input and output tensor introspection (`session.inputNames`, `session.outputNames`).
  - Implemented full autoregressive token-by-token inference loop with native `OnnxTensor` allocation and cleanup (`inputTensor.close()`, `result.close()`).
  - Implemented temperature-scaled top-K sampling with repetition penalty.
  - Implemented genuine telemetry: actual prompt tokens, actual generated tokens, actual elapsed wall-clock milliseconds, measured tokens/sec, and JVM heap usage.
  - Thread safety enforced via Kotlin coroutine `Mutex`.
  - Manual & dialog-exit unload controls to release RAM.

#### Phase 4: Copilot Integration (COMPLETE)
- Updated `LocalAiCopilot.kt`:
  - Connected `OnnxSmolLmEngine` directly into `processQuery(query, state, engine)`.
  - Preserved deterministic tools (habit logging, urge surfing, breath pacer, low-energy mode).
  - Dual-mode response labeling: Transparently displays `[SmolLM Neural Model]` for real model outputs versus `[Offline Rule-Based Fallback]` when model weights are not loaded.

#### Phase 5: Diagnostics & Unit Tests (COMPLETE)
- Upgraded `LocalAiDialog.kt`: Comprehensive AI Diagnostics Hub showing active inference mode, weights file presence, measured RAM, measured latency/throughput, Load/Unload session controls, and "Test Prompt" button.
- Created `LocalAiEngineTest.kt`: 7 automated unit tests covering tokenizer round-trip, ChatML templating, stop tokens, corrupted vs valid ONNX headers, copilot fallback labeling, deterministic tool preservation, and lifecycle state transitions.

---

### Files Changed / Created
1. `app/src/main/java/com/example/selfcarehero/ai/SmolLmTokenizer.kt` (New)
2. `app/src/main/java/com/example/selfcarehero/ai/ModelLifecycleManager.kt` (New)
3. `app/src/main/java/com/example/selfcarehero/ai/OnnxSmolLmEngine.kt` (Updated - Full rewrite)
4. `app/src/main/java/com/example/selfcarehero/ai/LocalAiCopilot.kt` (Updated)
5. `app/src/main/java/com/example/selfcarehero/ui/dialogs/LocalAiDialog.kt` (Updated)
6. `app/src/test/java/com/example/selfcarehero/LocalAiEngineTest.kt` (New)
7. `CHECKPOINT.md` (Updated)
8. `AI_HANDOFF.md` (Updated)
