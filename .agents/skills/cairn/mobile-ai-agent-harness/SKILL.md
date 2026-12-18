---
name: mobile-ai-agent-harness
description: Architecture and security contract for Cairn direct in-app AI providers (Google Gemini REST, OpenAI-compatible, Anthropic, local bridges, and offline fallback), agent harness flight modes (Freefall, OpenSky, Spacedive), and whole-app transactional control.
---

# Mobile AI Agent Harness & Whole-App Control in Cairn

## Architecture & Flight Modes

1. **Direct Mobile Providers (No Server Required for BYOK / Local):**
   - **Direct Google Gemini (`generativelanguage.googleapis.com/v1beta/models/{model}:generateContent`)**: Authenticate strictly via `x-goog-api-key` HTTP header (never query params). Send `system_instruction`, `contents`, and `tools` (`functionDeclarations` using lowercase JSON Schema types). Handle `functionCall` / `functionResponse` multi-turn continuations, and support curated Gemini aliases (`gemini-4-hydrogen`, `gemini-4-neon`, `gemini-4-carbon`, `gemini-3.5-flash-lite`, `gemini-2.5-flash`) plus user custom IDs.
   - **Direct OpenAI-compatible (`/v1/chat/completions`)** & **Direct Anthropic (`/v1/messages` with `anthropic-version: 2023-06-01`)** & **Cairn Gateway Proxy (`/api/ai/chat`)** & **Local No-Key Bridges (`localhost` / `10.0.2.2`)**.
   - **Polyglot Tool Harness + Offline Multi-Intent Fallback**: When a model lacks native function calling or network is offline, use structured JSON ReAct blocks (`{"replyText": ..., "toolCalls": [...]}`) and fall back to Cairn's deterministic offline agent planner without fabricated network claims.
2. **Three Skydive Autonomy Flight Modes:**
   - **Freefall (`FREEFALL`)**: Autonomous Plan -> Execute `READ_ONLY` + `LOW_RISK` write actions immediately under `stateMutationMutex`, capturing before/after undo snapshots; automatically holds `CONSEQUENTIAL` / `SENSITIVE` actions for 1-tap approval.
   - **OpenSky (`OPENSKY`)**: Transparent Plan-Act-Observe — runs `READ_ONLY` inspections automatically, presents exact diff cards, and waits for approval on all writes.
   - **Spacedive (`SPACEDIVE`)**: Deep cross-hub research & cascading planning loop (up to 6 read/inspection iterations across Today, Time Blocking, Growth/Roadmap, Life Systems, Recall, Life Atlas, Reflect, and Urge metrics) synthesizing cohesive multi-hub plans with collapsible trace inspection.
3. **Security, Privacy & Hard Alarm Boundaries:**
   - Store BYOK keys **only** inside Keystore-backed encrypted Room `companion_stores` (`cairn_ai_agent_vault_json`). Never include keys in URLs, context diffs, logs, or unencrypted backups.
   - Enforce `instanceFollowRedirects = false`, `isSafeServerBaseUrl` SSRF validation, `AtomicBoolean` request cancellation, and custom text redaction before outbound context leaves the device.
   - **Hard Alarm Boundary:** AI tools may **never** delete, silence, or overwrite hard wake/medicine alarms (`hardAlarmEnabled == true` or `deliveryMode == "hard"`). AI reminder creation is strictly scoped to gentle `"normal"` reminders.
