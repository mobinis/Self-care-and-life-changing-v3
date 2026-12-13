# Cloud AI Hub Stage Status

## 1. Overview and Implementation Stages
The Cloud AI Hub is designed across 5 distinct phases to ensure safe, secure, opt-in AI assistance while preserving Cairn's local-first architecture.

| Stage | Description | Implementation Surface | Test Evidence | Stage Status |
|---|---|---|---|---|
| **Stage 1** | Universal Provider Blueprint & Protocol Adapters | `server/aiGatewayHandler.js`, `src/utils/cloudAiHubEngine.ts`, `CloudAiHubEngine.kt` | Tests in `tests/audit/quality-fixes-regression.test.ts` (11 providers catalog) | **COMPLETE & VERIFIED** |
| **Stage 2** | Security Boundary, SSRF Filtering & Privacy Opt-in | `aiGatewayHandler.js`, `cloudAiHubEngine.ts`, `CloudAiHubEngine.kt` | SSRF tests in `tests/audit/quality-fixes-regression.test.ts`, privacy defaults | **COMPLETE & VERIFIED** |
| **Stage 3** | Proposal Lifecycle, Idempotency & Reversion (Undo) | `CloudAiHubPanel.tsx`, `SanctuaryViewModel.kt`, `CloudAiHubEngine.kt` | Double-click guard, status "undone" in `CloudAiHubEngineTest.kt` | **COMPLETE & VERIFIED** |
| **Stage 4** | Declarative Plugin Drafting & Distiller Fallback | `pluginTier2Engine.ts`, `CloudAiHubEngine.kt` | DeterministicRuleDistiller offline tests, draft capabilities | **COMPLETE & VERIFIED** |
| **Stage 5** | Native Android Runtime Execution & INTERNET Permission | `AndroidManifest.xml`, `CloudAiHubEngine.kt` | Gated by DEF-NAT-001 (protected AndroidManifest.xml boundary) | **GATED ON USER APPROVAL** |

---

## 2. Universal Providers Matrix (11 Built-in Platforms)

| Provider ID | Provider Name | Supported Protocol | Models Supported | Cost/Speed Profile | Fallback Status |
|---|---|---|---|---|---|
| `google_gemini` | Google Gemini | `google_gemini` | `gemini-4-hydrogen`, `gemini-4-neon`, `gemini-4-carbon`, `gemini-3.5-flash-lite`, `gemini-2.5-flash` | Balanced / Deep reasoning | Verified fallback |
| `qwen_dashscope` | Alibaba Qwen | `openai_compatible` | `qwen3-235b-a22b`, `qwen-max`, `qwen-plus`, `qwen-turbo`, `qwq-32b`, `qwen2.5-72b-instruct` | High reasoning / Fast tier | Verified fallback |
| `deepseek` | DeepSeek AI | `openai_compatible` | `deepseek-chat` (V3), `deepseek-reasoner` (R1) | Low cost / Deep reasoning | Verified fallback |
| `openai` | OpenAI | `openai_compatible` | `gpt-4o`, `gpt-4o-mini`, `o1`, `o3-mini` | Flagship tool calling | Verified fallback |
| `anthropic` | Anthropic | `anthropic` | `claude-3-7-sonnet`, `claude-3-5-sonnet`, `claude-3-5-haiku` | Nuanced reflection & writing | Verified fallback |
| `openrouter` | OpenRouter | `openai_compatible` | `auto`, `anthropic/claude-3.5-sonnet`, `deepseek/deepseek-r1` | Aggregator / Multi-model | Verified fallback |
| `xai_grok` | xAI Grok | `openai_compatible` | `grok-2`, `grok-2-mini` | Direct reasoning | Verified fallback |
| `mistral` | Mistral AI | `openai_compatible` | `mistral-large-latest`, `mistral-small-latest`, `codestral-latest` | European hosting / Open weights | Verified fallback |
| `groq` | Groq | `openai_compatible` | `llama-3.3-70b-versatile`, `llama-3.1-8b-instant`, `mixtral-8x7b-32768` | Ultra-low latency LPUs | Verified fallback |
| `together` | Together AI | `openai_compatible` | `meta-llama/Llama-3.3-70B-Instruct-Turbo`, `Qwen/Qwen2.5-72B-Instruct-Turbo` | Fast open source hosting | Verified fallback |
| `ollama_local` | Ollama Local | `ollama` / `openai_compatible` | `llama3.2`, `mistral`, `qwen2.5`, `deepseek-r1:14b` | 100% On-Device / Local network | Verified fallback |

---

## 3. Native Android Status & DEF-NAT-001 Gating
The Kotlin `CloudAiHubEngine.kt` implements complete HTTP request dispatching, JSON streaming, polyglot tool decoding, and proposal mapping. However, `native/app/src/main/AndroidManifest.xml` does not declare `<uses-permission android:name="android.permission.INTERNET" />`.

Because modifying `AndroidManifest.xml` is explicitly prohibited by user constraints without authorization, the engine implements defensive `SecurityException` handling that traps permission denials and emits structured diagnostic errors rather than crashing the application.
