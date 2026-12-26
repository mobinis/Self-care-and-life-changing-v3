
# Cairn — Visual Architecture and Workflow Diagrams

These diagrams are functional models, not decorative artwork. Keep them in repository documentation and use them when building the actual native UI and architecture. Update them only when an approved design/data decision changes.

---

## 1. Cairn as one connected ecosystem

```mermaid
flowchart TB
    CAIRN[CAIRN — Personal Life & Development Ecosystem]
    CAIRN --> LIFE[Life OS]
    CAIRN --> LEARN[Learning OS]
    CAIRN --> PROGRESS[Progress OS]
    LIFE <--> LEARN
    LEARN <--> PROGRESS
    PROGRESS <--> LIFE
    LIFE --> L1[Understand life]
    LIFE --> L2[Decide outcomes]
    LIFE --> L3[Organize and execute]
    LEARN --> E1[Foundations and prerequisites]
    LEARN --> E2[Understand and practise]
    LEARN --> E3[Apply and assess]
    PROGRESS --> P1[Activity]
    PROGRESS --> P2[Completion]
    PROGRESS --> P3[Knowledge]
    PROGRESS --> P4[Skill]
    PROGRESS --> P5[Outcomes]
    PROGRESS --> P6[Consistency]
```

## 2. Five-area information architecture

```mermaid
flowchart TB
    APP[CAIRN Android App]
    APP --> TODAY[Today — What matters now?]
    APP --> PLAN[Plan — Where am I going?]
    APP --> LEARN[Learn — What am I developing?]
    APP --> VAULT[Vault — What should I retain?]
    APP --> YOU[You — What is changing?]
    APP --> CAPTURE[Global Capture]
    APP --> SEARCH[Global Search]
    TODAY --> T1[Next action / priorities]
    TODAY --> T2[Schedule / routines]
    TODAY --> T3[Learning resume / recall]
    TODAY --> T4[Low-energy / recovery]
    PLAN --> P1[Day / Week]
    PLAN --> P2[Horizon / goals]
    PLAN --> P3[Projects / tasks]
    PLAN --> P4[Systems / reviews]
    LEARN --> L1[Paths / subjects]
    LEARN --> L2[Concepts / prerequisites]
    LEARN --> L3[Lessons / practice / recall]
    LEARN --> L4[Resources / import]
    VAULT --> V1[Inbox / notes / concepts]
    VAULT --> V2[Resources / playbooks]
    VAULT --> V3[Life Ledger / Money / Venture / People]
    VAULT --> V4[Private Journal]
    YOU --> U1[Profile / values / life map]
    YOU --> U2[Competence / evidence]
    YOU --> U3[Insights / reviews]
    YOU --> U4[Settings / privacy / backup]
```

## 3. The life-development operating loop

```mermaid
flowchart LR
    U[Understand current life] --> D[Decide outcomes and priorities]
    D --> DEV[Develop knowledge and capabilities]
    DEV --> X[Execute actions and application]
    X --> E[Evaluate evidence and outcomes]
    E --> U
    E --> D
    E --> DEV
```

## 4. Learning OS lifecycle

```mermaid
flowchart TB
    S[Subject / question captured] --> B[Baseline / prior knowledge]
    B --> G[Prerequisite graph]
    G --> F[Foundational concepts]
    F --> M[Modules and lessons]
    M --> GP[Guided practice]
    GP --> IP[Independent practice]
    IP --> AP[Realistic application]
    AP --> AS[Assessment / teach-back]
    AS -->|Evidence sufficient| MS[Demonstrated capability]
    AS -->|Gap found| PR[Identify missing prerequisite]
    PR --> F
    MS --> R[Recall and maintenance]
    R -->|Forgetting or changed context| PR
    MS --> N[Next branch / advanced application]
```

## 5. Progress OS — six dimensions, not one score

```mermaid
flowchart TB
    EV[Canonical activity events and evidence]
    EV --> A[Activity — what happened]
    EV --> C[Completion — what finished]
    EV --> K[Knowledge — what can be explained/recalled]
    EV --> S[Skill — what can be performed]
    EV --> O[Outcomes — what changed]
    EV --> R[Consistency — how regularly]
    A --> DASH[You → Progress dashboard]
    C --> DASH
    K --> DASH
    S --> DASH
    O --> DASH
    R --> DASH
    DASH --> REVIEW[Reflection and reassessment]
    REVIEW --> PLAN[Adjust goals, practice and schedule]
```

## 6. One action updates connected views through canonical records

```mermaid
flowchart TB
    USER[User completes communication exercise]
    USER --> ATTEMPT[PracticeAttempt — one canonical attempt]
    ATTEMPT --> EVENT[ActivityEvent — PracticeCompleted]
    ATTEMPT --> EVIDENCE[PracticeEvidenceEvent / artifact]
    ATTEMPT --> ASSESS[Assessment result with rubric snapshot]
    EVIDENCE --> CAP[Capability/Competence projection]
    ASSESS --> CAP
    EVENT --> TIMELINE[Activity timeline]
    CAP --> SKILLTREE[Skill tree]
    CAP --> GOAL[Linked goal / project progress]
    ATTEMPT --> LEARN[Learning path progress]
    TIMELINE --> TODAY[Today / You summaries]
    SKILLTREE --> YOU[You → Competence]
    GOAL --> PLAN[Plan → Horizon/Projects]
    LEARN --> LEARNVIEW[Learn → Path]
```

No module makes another copy of the attempt or capability. Screens read projections of the same records.

## 7. Canonical data architecture

```mermaid
flowchart TB
    UI[Compose screens]
    VM[ViewModels / screen state]
    UC[Use cases / commands]
    REPO[Domain repositories]
    DB[(Room — canonical structured data)]
    FILES[(Encrypted/local files and SAF references)]
    PREF[DataStore — UI preferences only]
    EVENTS[Append-only activity/evidence events]
    REL[Typed relationship graph]
    SEARCH[Privacy-aware search projection]
    NOTIFY[Notification and alarm services]
    BACKUP[Backup/export/restore]
    UI --> VM --> UC --> REPO
    REPO --> DB
    REPO --> FILES
    VM --> PREF
    UC --> EVENTS
    UC --> REL
    DB --> SEARCH
    REL --> SEARCH
    EVENTS --> SEARCH
    DB --> BACKUP
    FILES --> BACKUP
    UC --> NOTIFY
```

Room becomes the durable structured source of truth after a tested migration. `DataStore` is not a second domain database. Search is a rebuildable projection, not an owner.

## 8. Capture-to-use lifecycle

```mermaid
flowchart LR
    CAP[Capture anywhere] --> INBOX[Durable Inbox item]
    INBOX --> CLASSIFY[Classify / link / defer]
    CLASSIFY --> TASK[Task → Plan]
    CLASSIFY --> GOAL[Goal / Project → Plan]
    CLASSIFY --> NOTE[Note / Concept → Vault]
    CLASSIFY --> RESOURCE[Resource → Vault/Learn]
    CLASSIFY --> PRACTICE[Practice log → Learn/You]
    CLASSIFY --> JOURNAL[Journal → Private Vault]
    CLASSIFY --> FINANCE[Finance record → Money]
    CLASSIFY --> VENTURE[Opportunity → Venture]
    CLASSIFY --> ARCHIVE[Archive / retain]
```

Saving to Inbox is always possible before classification is complete.

## 9. Goal-to-capability integration

```mermaid
flowchart TB
    GOAL[Goal / desired outcome]
    GOAL --> PROJECT[Project and milestones]
    GOAL --> CAP[Capabilities required]
    CAP --> PREREQ[Prerequisite concepts]
    PREREQ --> PATH[Learning paths and lessons]
    PATH --> PRACTICE[Practice and assessment]
    PRACTICE --> EVIDENCE[Evidence and real-world application]
    EVIDENCE --> COMP[Competence state]
    PROJECT --> TASK[Tasks and time blocks]
    TASK --> EVENT[Activity events]
    COMP --> REVIEW[Review outcome and remaining gaps]
    EVENT --> REVIEW
    REVIEW --> GOAL
```

## 10. Vault structure

```mermaid
flowchart TB
    VAULT[Vault]
    VAULT --> INBOX[Inbox]
    VAULT --> KNOW[Notes and Concepts]
    VAULT --> RES[Resources]
    VAULT --> PB[Playbooks]
    VAULT --> LEDGER[Life Ledger]
    VAULT --> JOURNAL[Private Journal]
    VAULT --> MONEY[Money — optional]
    VAULT --> VENTURE[Venture — optional]
    VAULT --> PEOPLE[People — optional]
    KNOW <--> RES
    KNOW <--> PB
    PB --> TODAY[Pin to Today]
    LEDGER --> PLAN[Due commitments in Plan]
    MONEY --> PLAN
    VENTURE --> PLAN
    JOURNAL -. explicit unlock/consent only .-> REVIEW[Authorized reflection workflow]
```

## 11. Privacy and AI boundary

```mermaid
flowchart TB
    USER[User request]
    POLICY[Privacy policy / grants]
    USER --> POLICY
    POLICY -->|Allowed, task-relevant| CONTEXT[Minimal scoped context]
    POLICY -->|Denied or private by default| BLOCK[Block and explain]
    CONTEXT --> AI[Optional AI Gateway]
    AI --> DRAFT[Clearly labeled suggestion / answer]
    DRAFT --> REVIEW[User reviews and confirms]
    REVIEW --> WRITE[Approved write through canonical repository]
    JOURNAL[Journal] -. excluded by default .-> BLOCK
    FINANCE[Finance] -. excluded by default .-> BLOCK
    PEOPLE[Private People] -. excluded by default .-> BLOCK
    RECORDING[Recordings] -. excluded by default .-> BLOCK
    SECRETS[Security secrets] -. never allowed .-> BLOCK
```

AI can propose. The user approves consequential changes. Journal, recordings, finance and personal People data do not enter context automatically.

## 12. Controlled teardown and rebuild sequence

```mermaid
flowchart TB
    A[Read-only full audit] --> B[Backup and restore proof]
    B --> C[Map data and unique content]
    C --> D[Port useful web-only content]
    D --> E[Delete React/Vite preview and preview-only support]
    E --> F[Canonical owners and migration]
    F --> G[Five-area shell and design system]
    G --> H[Life OS]
    H --> I[Learning OS]
    I --> J[Progress OS]
    J --> K[Domain depth and optional AI]
    K --> L[Production hardening]
    L --> M[Verified release or explicit blockers]
```

Do not reverse the order by deleting data owners before backup/migration. The web preview itself is explicitly slated for removal; useful content must be ported first.

## 13. Implementation gates overview

```mermaid
flowchart LR
    G0[G0 Baseline & data safety] --> G1[G1 Preview deletion]
    G1 --> G2[G2 Canonical data/migration]
    G2 --> G3[G3 Shell & design system]
    G3 --> G4[G4 Life OS]
    G4 --> G5[G5 Learning OS]
    G5 --> G6[G6 Progress OS]
    G6 --> G7[G7 Domain depth]
    G7 --> G8[G8 Optional AI]
    G8 --> G9[G9 Production readiness]
```
