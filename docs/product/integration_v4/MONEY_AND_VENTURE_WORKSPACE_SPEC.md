# Cairn — Money & Venture Workspace Specification

**Status:** `PROPOSED` (read-only gap analysis & spec; **zero** source code written; `G5` deliverable)  
**Honesty Rule:** Zero invented income promises, fake customer demand statistics, guaranteed conversion rates, or projected investment returns. All targets, rates, and timelines are **user-configurable templates** grounded in honest tracking of actuals.

---

## 1. Source-Proven Current Gap (`OBSERVED` `2026-12-22`)

| Concept | Found in Codebase? | Exact Evidence |
|---|---|---|
| Personal finance metric blueprints | **`PARTIAL` (`10` blueprints)** | `LifeAtlasCatalog.kt:23-32` (`LifeRealm.MONEY_ASSETS`): `bp_emergency_fund`, `bp_savings_rate`, `bp_net_worth`, `bp_discretionary_cap`, `bp_subscription_audit`, `bp_rent_bills`, `bp_debt_paydown`, `bp_portfolio_rebalance`, `bp_tax_folder`, `bp_warranty_vault` — **hardcoded `"$"` currency, zero transaction rows**. |
| `BDT` / multi-currency support | **`MISSING`** | `0` hits for `BDT` or `Tk ` in `native/app/src/main/java/`. One incidental `"taka"` string inside `EnglishFlagshipCurriculumCatalog.kt` dialogue text only. |
| Transaction ledger (income/expense/transfers) | **`MISSING`** | `0` entities, `0` DAOs, `0` UI views. |
| Revenue/Expense accounting distinctions | **`MISSING`** | `0` hits for `netWorth`, `grossRevenue`, `profit`, `cashFlow` (only string mentions in `CrossHubSynergyEngine`/`RoadmapHubOverhaul`). |
| Venture CRM (opportunities/leads/offers/delivery/portfolio) | **`MISSING`** | `0` hits for `clientLead`, `prospect`, `venture`, `shortForm`, `monetiz`, `affiliate`, `ecommerce`, `SaaS`. |
| Content production pipeline | **`MISSING`** | `0` content pipeline models or screens. |

---

## 2. Finance Workspace (`Vault -> Money`, Opt-In Module)

### 2.1 Explicit Accounting Distinctions (Never Conflated!)
Every financial model and summary card **must** keep these six boundaries visually and structurally separate:

| Boundary | Required Representation | UI/Logic Invariant |
|---|---|---|
| **1. Personal vs. Business** | `scope: FinanceScope = PERSONAL | BUSINESS` on every account, transaction, commitment, and budget | Separate P&L and cash totals; owner transfers recorded as `OWNER_DRAW` / `OWNER_CONTRIBUTION`, **never** double-counted as business expense or personal salary revenue |
| **2. Revenue Received vs. Expected** | `status: RECEIVED | EXPECTED | INVOICED | OVERDUE | CANCELLED` | `Received Cash` NEVER includes `Expected`/`Invoiced` money until user marks settled with settlement date |
| **3. Paid vs. Committed Expense** | `status: PAID | COMMITTED | RECURRING_DUE | CANCELLED` | Upcoming rent/subscriptions/contractor commitments reduce *Projected Available Cash*, NOT *Historical Cash Spent* |
| **4. Gross Revenue vs. Profit** | `Profit = Business Received Revenue − Business Paid Direct/Operating Expenses` | Always display Gross Revenue, Expenses, and Net Profit side by side (never label revenue as "earnings/profit") |
| **5. Cash vs. Net Worth** | `Liquid Cash = Sum(CASH/BANK/MOBILE_WALLET accounts)` vs. `Net Worth = Total Assets − Total Liabilities` | Never blend illiquid gear/assets or receivables into spendable Cash |
| **6. Budget vs. Actual** | `BudgetCapEntity` (period limit per category + scope + currency) vs. `Sum(PAID transactions)` | Shows remaining headroom calmly (`"$120 / BDT 15,000 left"`) without red shame alerts |

### 2.2 `BDT` + Multi-Currency Rules (No Silent FX Math!)
- Every account, transaction, commitment, and invoice stores an explicit ISO-4217 `currencyCode: String` (e.g., `BDT`, `USD`, `EUR`, `GBP`) and integer **minor units** (`amountMinor: Long`, avoiding floating-point rounding drift!).
- **Default Aggregation:** Group totals **per currency** (e.g., `BDT 24,500` and `USD 320` displayed side-by-side).
- **Optional Display Conversion Only:** If user manually enters a reference FX rate (`rateDate`, `rateSource = USER_ENTERED`), show converted total **clearly labeled `Approx. converted at user rate X (updated YYYY-MM-DD)`** while keeping the original `currencyCode` + `amountMinor` immutable. Never fetch live FX silently in offline-first mode.

### 2.3 Core Entities (Normalized Room v6+ Candidate, `G5`)
- `FinanceAccountEntity` (`id`, `name`, `scope`, `kind = CASH|BANK|MOBILE_WALLET|CARD|ASSET|LIABILITY`, `currencyCode`, `openingBalanceMinor`, `archivedAtMs`)
- `FinanceTransactionEntity` (`id`, `accountId`, `scope`, `direction = INCOME|EXPENSE|TRANSFER`, `status = PAID|RECEIVED|EXPECTED|COMMITTED|CANCELLED`, `category`, `amountMinor`, `currencyCode`, `txDate`, `settledDate`, `note`, `linkedEntityRef?`)
- `FinanceCommitmentEntity` (`id`, `scope`, `title`, `cadence`, `nextDueDate`, `amountMinor`, `currencyCode`, `status`) → surfaces due date in `Plan -> Horizon`!
- `BudgetCapEntity` (`id`, `scope`, `category`, `currencyCode`, `limitMinor`, `period = MONTHLY|WEEKLY`)
- **Migration Bridge from `LifeAtlas`:** Keep existing `10` `MONEY_ASSETS` blueprints inside `Vault -> Life Ledger`; allow linking `bp_emergency_fund`, `bp_discretionary_cap`, and `bp_rent_bills` cleanly as read-only projections over `Vault -> Money` when enabled.

### 2.4 Privacy & Lock Controls
- `Finance` entities carry `privacyClass = SENSITIVE_FINANCE`.
- When Vault Lock / App Lock is enabled: mask monetary totals in `Today` cards, notifications, and Global Search.
- Hard-excluded from automatic AI context and `.cxext` extensions (`Never-Grant` raw ledger).

---

## 3. Venture Workspace (`Vault -> Venture`, Opt-In Module)

### 3.1 Domain-Agnostic Execution Pipeline
Built to support **any** ethical solo venture or skill-to-income path without hardcoding one niche into core Kotlin:
- **`OpportunityEntity`:** Hypothesis, problem observed, target audience, evidence strength (`ASSUMPTION | OBSERVED_TALK | PAID_TEST`), status (`IDEA | RESEARCHING | ACTIVE | PAUSED | RETIRED`).
- **`OfferEntity`:** Name, scope boundaries, deliverables, turnaround, revision cap, configurable base price + `currencyCode`, delivery checklist template.
- **`LeadEntity`:** `contactId` (optional link to `Vault -> People` — **keeps family/personal contacts isolated!**), source channel, status (`DISCOVERED | CONTACTED | REPLIED | CALL | PROPOSAL_SENT | WON | LOST | PAUSED`), next follow-up date (surfaces in `Plan -> Horizon`).
- **`ClientDeliveryEntity`:** Linked `offerId`, `leadId`, agreed fee (`amountMinor`, `currencyCode`), deadline (`scheduled_as` `TimeBlock`), milestone checklist, revision log, payment link (`paid_for` → `FinanceTransactionEntity`).
- **`PortfolioItemEntity`:** Title, skill/niche tag, local media URI / external link, problem solved, client permission flag (`PUBLIC_OK | PRIVATE_ONLY`), linked `ContentItemEntity`.
- **`ContentItemEntity` (Content Production Pipeline):** Stage (`IDEA | RESEARCH | SCRIPT | RECORD | EDIT | REVIEW | SCHEDULED | PUBLISHED | RETRO`), format, target platform, optional user-entered performance notes (no scraped fake analytics!), linked `TimeBlock`s.

### 3.2 Configurable Future Venture Model Templates (Data-Driven, Zero Fake Claims)
Supported seamlessly using the exact same `Opportunity` / `Offer` / `ContentItem` / `Finance` entities (activated only if user chooses):
- Short-form video editing services
- AI workflow / automation services
- Software / web / mobile development services
- Micro-SaaS / subscription utility products
- Digital products & templates (e.g., `.clx` packs, checklists, presets)
- Content creation / educational media
- Ethical affiliate / referral partnerships
- E-commerce / physical-goods experiments
- Investing education (**educational tracking & literacy only — NOT brokerage/investment advice**)

---

## 4. Configurable Path Example: 90-Day First-Income Short-Form Editing Programme (`M0–M8`)

**Positioning Rule:** This is **ONE optional, configurable venture-learning template** (combining `.clx` lessons + `Plan` blocks + `Vault -> Venture` milestones + `Vault -> Money` tracking) — **NOT** the entire Money pillar and **NOT** a guarantee of earning income within 90 days!

| Milestone | Suggested Configurable Window | Focus & Verifiable Output Artifact (User Sets Actual Dates/Targets) | Cairn Subsystems Used |
|---|---|---|---|
| **`M0`** | Days 1–7 | **Setup, Reality Check & Tooling:** Hardware/software audit, workspace folder discipline, schedule sustainable weekly editing blocks in `Plan`. | `Plan`, `Vault -> Playbooks`, `Vault -> Life Ledger` |
| **`M1`** | Days 8–17 | **Core Craft Fundamentals:** Cutting rhythm, J/L cuts, pacing, audio leveling, readable captions, aspect-ratio safe zones; log completed drills. | `Learn` (`.clx`), `Vault -> Playbooks` |
| **`M2`** | Days 18–28 | **Spec Sample Cuts (Portfolio Seed):** Create `3–5` original/fair-use practice edits in chosen style (user defines count); self-check against quality rubric. | `Vault -> Venture (Portfolio)`, `Learn` rubric |
| **`M3`** | Days 29–38 | **Offer Framing & Pricing Sheet:** Define 1 clear starter offer (scope, turnaround, revision limit, price in `BDT`/`USD`); honest terms, zero exaggerated promises. | `Vault -> Venture (Offer)`, `Vault -> Money` |
| **`M4`** | Days 39–48 | **Portfolio Presentation & Sample Delivery:** Organize shareable links/files, write concise 2-line descriptions, verify permissions on every sample. | `Vault -> Venture (Portfolio)` |
| **`M5`** | Days 49–62 | **Ethical Outreach System:** Research genuinely relevant creators/businesses, send respectful personalized messages, log replies & follow-up dates honestly. | `Vault -> Venture (Leads)`, `Plan` |
| **`M6`** | Days 63–74 | **Test Edit / First Paid Scope & Agreement:** Clarify expectations in writing (scope, deadline, revisions, payment terms/currency) before starting work. | `Vault -> Venture (Delivery)`, `Vault -> Money` (`EXPECTED`) |
| **`M7`** | Days 75–84 | **Reliable Client Delivery & Revision Loop:** Hit deadline, track actual editing hours vs. estimate (`Plan`), handle feedback professionally, confirm payment settlement. | `Plan` (est vs actual), `Vault -> Money` (`RECEIVED` + direct costs) |
| **`M8`** | Days 85–90 | **Honest 90-Day Retrospective:** Review *actual* hours spent, *actual* outreach/replies, *actual* received cash vs. expenses (net profit), skills gained, and decide next quarter: iterate offer, pivot model, or pause. | `Vault -> Money`, `You -> Competence`, `Vault -> Journal` |

*(If a user finishes zero paid clients in 90 days, Cairn treats `M8` honestly as real market/craft feedback—never faking success or penalizing streaks.)*
