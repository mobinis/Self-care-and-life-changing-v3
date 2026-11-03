# ADR-003: Offline On-Device Copilot & Zero-Remote AI

## Status
Accepted

## Context
Personal reflections, mental health entries (CBT cognitive distortion logs), calisthenics records, and habit histories are deeply private. Sending this information to third-party cloud LLM APIs creates privacy concerns, introduces network latency, and breaks the core offline-first requirement when running without internet or inside an APK.

## Decision
1. Implement a 100% offline, client-side AI engine in `copilotEngine.ts`.
2. Provide built-in instant local heuristics (rule-based cognitive distortion detection, habit friction analysis, Socratic evening reflections) that execute in 0ms with zero RAM overhead.
3. Provide an optional on-device quantized model loader supporting open weights (SmolLM-135M, Llama-3.2-1B, Gemma-2-2B, Phi-3.5-Mini) using in-browser WebGPU or WASM SIMD, downloaded only on explicit user request.
4. Support state-injected dynamic blueprint generators that export directly to local Markdown files.

## Consequences
- **Positive**: Absolute privacy guarantee; zero API subscription costs; functions fully in airplane mode.
- **Negative**: High-parameter LLMs (>1B parameters) require devices with WebGPU support and sufficient RAM. The lightweight built-in heuristic engine serves as the reliable universal fallback.
