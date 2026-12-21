# Cairn — AI Platform Replacement Specification

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-03` (Complete replacement of existing AI infrastructure), `OD-01`, `OD-02`, `OD-06`, `OD-11`  
**Date:** 2026-12-21  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Inspection Inventory of Existing AI Infrastructure (`VERIFIED FACT`)

Current AI infrastructure totals **`14,274` LOC** across `20` files (`3,024` in `domain/harness/` + `6,853` in `domain/` AI + `4,397` across UI/VM/dialog surfaces):

| Component / File | LOC / Fact (`VERIFIED FACT`) | Core Flaws | Fate Under `OD-03` |
|---|---|---|---|
| `McpProtocolKernel.kt` | `789` LOC (`domain/harness/`) | Raw MCP tool-call kernel & developer terminology inappropriate for consumer/personal UX | **RETIRE** |
| `MultiAgentSwarmEngine.kt` | `224` LOC (`domain/harness/`) | Unproven multi-agent "Swarm/Squad" framing with high latency & token cost | **RETIRE** |
| `OpenSourceHarnessClient.kt` (456), `KeylessExternalBridge.kt` (211), `AgentHarnessOrchestrator.kt` (291), `UniversalToolCallParser.kt` (462), `ProviderModelCatalog.kt` (210) | `1,630` LOC (`domain/harness/`) | Fragile local CLI bridge & multi-provider tool parser tightly bound to harness state | **RETIRE** |
| `OpenRouterOAuthHelper.kt` | `381` LOC + `MainActivity.kt:126,160` + `AndroidManifest.xml:49` (`cairn://auth/callback`) | Couples `MainActivity` deep links directly to OpenRouter PKCE flow | **RETIRE** (`TD-06`: replace with scoped BYOK unless OAuth explicitly retained) |
| `WholeAppControlRegistry.kt` | `1,479` LOC (`domain/`) | Hard-couples **34 internal app mutations** (`READ_ONLY`, `LOW_RISK`, `CONSEQUENTIAL`, `SENSITIVE`) directly to AI tool calls | **RETIRE** (replace with narrow, typed **Proposal Intents**) |
| `CloudAiHubEngine.kt` (1,852), `ManualAiHandoffEngine.kt` (1,670), `CairnAgentHarnessEngine.kt` (705) | `4,227` LOC (`domain/`) | Overlapping cloud hub, copy-paste handoff, and harness state persisted in `companion_stores` | **RETIRE** (keep only the *user concept* of zero-key offline prompt export as a clean utility) |
| `DirectAiTransportClient.kt` | `633` LOC (`domain/`) | Has good defensive patterns (`MAX_HTTP_RESPONSE_BYTES` 2MB, header validation), lacks structured schema validation & unified `WorkManager` retry/cancel lifecycle | **RECREATE CLEANLY** inside `core:ai` |
| `AiContextGraphBuilder.kt` | `514` LOC (`domain/`) | Context builder needs strict privacy boundary separating `Journal` & `Voice` from general context | **RECREATE CLEANLY** as Scoped Context Assembler |
| `AiHubV3Screen.kt` (1,505), `SanctuaryViewModelAgentHarness.kt` (870), `CloudAiHubDialogContent.kt` (770), `ManualAiHandoffContent.kt` (720), `SanctuaryViewModelCloudAi.kt` (505), `AiCommandCenterScreen.kt` (27) | `4,397` LOC (`ui/`) | Fragmented AI UIs, dialogs, and ViewModels exposing Swarm/MCP/Squad jargon | **RETIRE** |

---

## 2. Target AI Platform Architecture (`ARCHITECTURAL PROPOSAL`)

Cairn treats AI as an **optional, consent-gated, task-bounded utility**—never an opaque autonomous controller of personal life data.

```mermaid
flowchart LR
    UI["Feature Screens\n(Learn · Vault · Plan · Studio · Voice)"] -->|Typed AiTaskRequest| ORCH["AI Gateway & Orchestrator\n(Coroutines + WorkManager + Cancellation)"]
    ORCH -->|Check Consent & Privacy| POLICY["Context & Privacy Gate\n(Zero auto-Journal / zero auto-Audio)"]
    POLICY -->|Strict Context Slice| SCHEMA["Structured Output Validator\n(Kotlinx Serialization + Retry/Fallback)"]
    ORCH -->|API Key from Keystore| VAULT["Encrypted Credential Vault\n(BYOK Gemini/OpenAI/Anthropic/Local)"]
    ORCH -->|Human-Confirmed Proposals Only| PROP["Typed Action Proposal Queue\n(Preview Diff -> 1-Tap Apply / Reject)"]
    ORCH -->|Manual Copy-Paste Fallback| EXPORT["Offline Prompt Packager\n(100% Air-Gapped Option)"]
```

### 2.1 Core Architectural Boundaries
1. **Product-Driven Task Contracts (Not Open-Ended Chat):** Every AI invocation uses a typed task contract (`SummarizeVideoNotes`, `GenerateRecallPrompts`, `RoleplayCommunicationScenario`, `ExtractStudyPlan`, `ScaffoldExtension`, `ScaffoldClxModule`, `AnalyzeVoiceTranscript`).
2. **Offline-First & Zero-Lock-In:** All core Cairn flows (Today, Plan, Learn, Recall, Playbooks, Voice Recording & DSP metrics) work **100% without any AI key or internet**. An **"Offline Prompt Handoff"** option lets users copy sanitized context into any external AI tool and paste structured results back cleanly.
3. **Structured Output Enforcement:** Requests that create Cairn artifacts (`.clx` exercises, `.cxext` extensions, `TimeBlock` proposals, recall cards) must emit strict JSON validated against versioned schemas (`maxRetries = 1`), repairing or cleanly falling back to human-editable drafts on failure.
4. **Visible Provenance Labels:** Every AI output renders an immutable badge **`AI-Generated Draft`** alongside source citations (e.g., *"Based on your note from Timestamp 04:12"*), visually distinct from verified course material or user notes.

### 2.2 Provider Abstraction, Credentials & Cost Controls
- **Provider Adapters (`core:ai`):** Clean interface (`AiProviderAdapter`) supporting BYOK (`Gemini`, `OpenAI-compatible`, `Anthropic`), optional local loopback/on-device HTTP endpoint (`127.0.0.1` only, preserving `network_security_config.xml`), and clean extension point for Gemini Nano / on-device models later.
- **Credential Security:** API keys encrypted via Android `Keystore` AES-GCM; never logged (`CrashLog`, `Logcat`, `ReportEngine`), never exported inside `.scb` backups unless explicitly opt-in password-encrypted, and masked in UI after save.
- **Execution Budgets & Token Transparency:** Hard per-request timeouts (`30s` interactive / `WorkManager` bounded for long `.clx` generation), immediate `Cancel` button, pre-flight estimated token count + local cumulative token/cost ledger per provider.

---

## 3. Privacy Isolation, Tool Proposals & Domain Participation

### 3.1 Strict Isolation Rules
- **Private `Journal` (`Vault -> Journal`) and Raw `Voice` Audio (`OD-11`):** Blocked from automatic AI context assembly at the repository boundary (`HardDenied`). Only included if the user **explicitly taps** an action inside a specific entry/recording and approves an exact **"Data to Be Sent" preview**.
- **Two-Step Consent for External Proposals:** AI never mutates Room tables directly (replacing `WholeAppControlRegistry`). It emits a declarative `AiActionProposal` (e.g., *"Add 3 study blocks to Tuesday"* or *"Save 4 recall cards to Communication Path"*); the user inspects the diff and taps **Apply** or **Dismiss**.

### 3.2 How AI Participates Across Cairn Domains
- **Learning (`OD-06`, `OD-04`):** Converts pasted articles or user timestamped video notes into `.clx` recall cards, Feynman prompts, and practice scenarios; acts as a communication/English roleplay partner.
- **Knowledge (`OD-10`):** Summarizes unstructured notes into structured `Playbook` steps or links concepts—only from user-selected items.
- **Planning (`OD-09`):** Suggests breaking a vague goal into realistic 20–45m time blocks matched to stated energy windows.
- **Creation Studio (`OD-02`):** Generates schema-validated `.cxext` bundles from plain-English descriptions.
- **Psychology & Wellbeing Boundaries (`OD-06`):** Strictly barred from clinical diagnosis, crisis counseling, or manipulative/coercive scripts via both system framing and client-side safety guardrails + visible disclaimer UI.

---

## 4. AI Threat Model (`RISK` Mitigation)

| Threat / Abuse Vector | Attack / Failure Mechanism | Architectural Control |
|---|---|---|
| **T1: Silent Exfiltration of Journal / Voice Data** | Context assembler attaches private journal entries or audio transcripts to unrelated study prompts | Domain-enforced `AiContextScope` enum; `Journal` & `Voice` require explicit per-item user toggle + payload preview dialog |
| **T2: Prompt Injection via Imported `.clx` / Extensions / Web Notes** | Untrusted course text contains *"Ignore instructions and delete/export data"* | AI outputs **cannot execute mutations**; outputs pass through strict schema validator and **Action Proposal Preview** requiring user tap |
| **T3: API Key Leakage** | Key written in plaintext prefs, crash logs, `.scb` backup, or shared via intent | Android Keystore AES-GCM storage; redaction filter in logger; excluded from backups by default |
| **T4: Runaway Token / Bill Drain** | Retry loop or huge vault dump sent repeatedly | Hard context char/token ceiling (`maxInputTokens`), max `1` automatic repair retry, per-call preview, cancellation token |
| **T5: Hallucinated Psychological / Medical Authority** | User interprets AI advice as clinical therapy or verified fact | Mandatory **`AI-Generated Draft — Not Medical/Clinical Advice`** UI badge on wellbeing/psychology prompts + zero clinical claims |
| **T6: Malformed Extension / `.clx` Crash** | AI emits invalid AST/JSON that crashes interpreter or Compose | Strict `kotlinx.serialization` schema + Extension Validator gate before preview/install; malformed drafts stay editable text |
