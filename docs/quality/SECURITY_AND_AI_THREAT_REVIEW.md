# Security and AI Threat Review

## 1. Threat Modeling Overview
Cairn / BloomQuest operates under a strict **Local-First, Zero-Telemetry, High-Privacy** security model. The application stores personal health, habit, reflective journal, and scheduling data on the user's physical device.

---

## 2. Threat Vectors and Defenses

### Threat 1: Server-Side Request Forgery (SSRF) via Custom AI Platform Endpoints
- **Attack Vector:** An attacker or malicious configuration injects cloud metadata endpoints (`http://169.254.169.254/latest/meta-data/` or `http://metadata.google.internal`) or internal network IPs (e.g., `http://10.0.0.1:8080`, `http://127.0.0.1:6379`) as a custom LLM base URL.
- **Defense Implemented (DEF-SEC-001):**
  - Robust IP range and hostname inspection in `server/aiGatewayHandler.js`, `src/utils/cloudAiHubEngine.ts`, and `native/.../CloudAiHubEngine.kt`.
  - Rejects:
    - Loopback: `127.0.0.0/8`, `::1`, `localhost` (unless running in explicit local dev preset for Ollama port 11434).
    - Private networks: `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`.
    - Link-local: `169.254.0.0/16`, `fe80::/10`.
    - Carrier-grade NAT: `100.64.0.0/10`.
    - IPv6 Unique Local: `fc00::/7`.
    - Internal domain suffixes: `.internal`, `.local`, `.lan`, `metadata.google.internal`.
  - Blocks requests prior to socket creation or DNS resolution.

### Threat 2: Client-Side Script Injection via Resource and Media Links
- **Attack Vector:** Video guides, reading links, or external masterclass links containing `javascript:eval(...)` or `data:text/html,...` schemes executed in the browser context upon click.
- **Defense Implemented (DEF-SEC-002):**
  - Strict URL protocol parser `validateHttpUrl(url)` in `src/utils/libraryResourceEngine.ts`.
  - Allows only `http:` and `https:`.
  - Strips credentials from URLs (`http://user:pass@host/`).
  - Blocks all `javascript:`, `data:`, `file:`, `blob:`, and `intent:` URLs.

### Threat 3: Data Exfiltration via Over-Permissive AI Context Sharing
- **Attack Vector:** Cloud AI Hub requests automatically bundling private user journal entries, habits, and schedules without explicit consent.
- **Defense Implemented (DEF-NAT-002):**
  - `CloudContextSharePolicy` default opt-ins set to `false` for:
    - `includeGoalsAndRoadmap = false`
    - `includeHabitsAndSkills = false`
    - `includeJournalSelection = false`
  - Explicit UI toggle switches required for any data sharing.
  - Zero telemetry: no background analytics or third-party tracking scripts.

### Threat 4: Agent Overreach & Uncontrolled Code Execution
- **Attack Vector:** LLM-generated agent modifying application source code or installing unvetted native binaries.
- **Defense Implemented:**
  - In-app agent is restricted strictly to declarative actions (`propose_goal_or_roadmap_adjustment`, `propose_reminder_schedule`, `propose_journal_selection_rewrite`, `propose_declarative_plugin_draft`).
  - No direct repository access, terminal execution, or filesystem modification.
  - Declarative plugins validated against strict schemas (7 approved capability primitives).

### Threat 5: Alarm & Backup Integrity Tampering
- **Attack Vector:** Modification of high-priority alarm logic or tampering with SAF backup archives.
- **Defense Implemented:**
  - 7 critical alarm and bridge files SHA-256 locked via `scripts/verify-alarm-lock.mjs`.
  - SAF JSON backups incorporate SHA-256 integrity checksums. Corrupt or tampered files are rejected upon import.
