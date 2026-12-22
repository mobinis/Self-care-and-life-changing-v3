package com.selfcarehero.nativeapp.domain

/**
 * Structured, honest, strictly non-advisory Money & Venture Pillar curriculum catalog.
 * Covers personal financial awareness, foundational economics, cash flow & resilience,
 * earning skills & 10 business models, sales/distribution/content, operations & unit economics,
 * investing education & behavioural biases, plus 4 practical execution programmes including
 * the configurable 90-day short-form editing first-income path (M0-M8).
 *
 * ZERO invented income guarantees, market promises, or financial advice.
 */

data class MoneyTrackBlueprint(
    val id: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val domainTag: String,
    val competencyIds: List<String>
)

data class MoneyCompetencyBlueprint(
    val id: String,
    val trackId: String,
    val title: String,
    val outcomeSummary: String
)

data class MoneyExerciseBlueprint(
    val id: String,
    val lessonId: String,
    val kind: MoneyExerciseKind,
    val prompt: String,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int? = null,
    val expectedNumericValue: Double? = null,
    val numericTolerance: Double = 0.05,
    val rubricHint: String = "",
    val explanation: String = ""
)

data class MoneyLessonBlueprint(
    val id: String,
    val trackId: String,
    val order: Int,
    val title: String,
    val estimatedMinutes: Int,
    val coreConcept: String,
    val practicalAction: String,
    val honestCaveat: String,
    val recallPrompt: String,
    val recallAnswer: String,
    val competencyId: String,
    val exercise: MoneyExerciseBlueprint
)

data class MoneyBusinessModelPlaybook(
    val kind: MoneyVentureModelKind,
    val title: String,
    val tagline: String,
    val capitalProfile: String,
    val timeToFirstSignal: String,
    val prerequisites: List<String>,
    val validationSteps: List<String>,
    val unitEconomicsFocus: List<String>,
    val commonRisks: List<String>,
    val honestCaveat: String
)

data class MoneyProgrammeMilestoneBlueprint(
    val id: String,
    val code: String,
    val windowLabel: String,
    val title: String,
    val objective: String,
    val verifiableDeliverable: String,
    val suggestedMinutes: Int = 45
)

data class MoneyProgrammeBlueprint(
    val id: String,
    val title: String,
    val durationLabel: String,
    val summary: String,
    val isConfigurableStartingPath: Boolean,
    val recommendedModels: List<MoneyVentureModelKind>,
    val honestOutcomeNote: String,
    val milestones: List<MoneyProgrammeMilestoneBlueprint>
)

data class MoneyBiasCheckItem(
    val id: String,
    val label: String,
    val warningSign: String,
    val counterQuestion: String
)

object MoneyPillarCurriculumCatalog {

    val tracks: List<MoneyTrackBlueprint> = listOf(
        MoneyTrackBlueprint(
            id = "trk_awareness",
            order = 1,
            title = "Financial Awareness & Mindset",
            subtitle = "Money scripts, honesty with numbers, and separating self-worth from net worth.",
            domainTag = "awareness",
            competencyIds = listOf("cmp_money_awareness", "cmp_bias_check")
        ),
        MoneyTrackBlueprint(
            id = "trk_literacy",
            order = 2,
            title = "Foundational Economics & Literacy",
            subtitle = "Inflation, compounding, opportunity cost, taxes, and real vs nominal value.",
            domainTag = "literacy",
            competencyIds = listOf("cmp_econ_basics", "cmp_cash_vs_networth")
        ),
        MoneyTrackBlueprint(
            id = "trk_cashflow",
            order = 3,
            title = "Cash Flow, Saving & Resilience",
            subtitle = "Income vs expense reality, emergency runway, debt clarity, and personal/business separation.",
            domainTag = "resilience",
            competencyIds = listOf("cmp_ledger_hygiene", "cmp_runway_planning")
        ),
        MoneyTrackBlueprint(
            id = "trk_earning",
            order = 4,
            title = "Earning Skills & Income Paths",
            subtitle = "Skill-to-income progression across employment, freelancing, agencies, and products.",
            domainTag = "earning",
            competencyIds = listOf("cmp_offer_clarity")
        ),
        MoneyTrackBlueprint(
            id = "trk_distribution",
            order = 5,
            title = "Sales, Marketing & Audience Assets",
            subtitle = "Customer research, ethical outreach, positioning, and content as a compounding asset.",
            domainTag = "distribution",
            competencyIds = listOf("cmp_customer_discovery", "cmp_distribution_habits")
        ),
        MoneyTrackBlueprint(
            id = "trk_business",
            order = 6,
            title = "Validation, Pricing & Operations",
            subtitle = "Evidence-based validation, unit economics, SOPs, delegation, and WIP focus guardrails.",
            domainTag = "business",
            competencyIds = listOf("cmp_unit_economics", "cmp_ops_wip")
        ),
        MoneyTrackBlueprint(
            id = "trk_wealth",
            order = 7,
            title = "Investing Education & Long-Term Wealth",
            subtitle = "Risk, diversification, liquidity, fees, and disciplined review (educational only).",
            domainTag = "wealth",
            competencyIds = listOf("cmp_investing_basics")
        )
    )

    val competencies: List<MoneyCompetencyBlueprint> = listOf(
        MoneyCompetencyBlueprint("cmp_money_awareness", "trk_awareness", "Money Self-Awareness", "State actual cash, obligations, and emotional triggers without avoidance."),
        MoneyCompetencyBlueprint("cmp_bias_check", "trk_awareness", "Bias & Decision Hygiene", "Pause before high-stakes spending or venture bets using a written checklist."),
        MoneyCompetencyBlueprint("cmp_econ_basics", "trk_literacy", "Core Economic Reasoning", "Account for inflation, opportunity cost, and compounding in decisions."),
        MoneyCompetencyBlueprint("cmp_cash_vs_networth", "trk_literacy", "Accounting Distinctions", "Separate revenue vs profit, received vs expected, and cash vs net worth."),
        MoneyCompetencyBlueprint("cmp_ledger_hygiene", "trk_cashflow", "Personal/Business Separation", "Record personal and business entries cleanly in the right currency."),
        MoneyCompetencyBlueprint("cmp_runway_planning", "trk_cashflow", "Emergency Runway Design", "Calculate real essential burn and plan resilient savings targets."),
        MoneyCompetencyBlueprint("cmp_offer_clarity", "trk_earning", "Scoped Offer Design", "Turn a demonstrable skill into a clear deliverable, timeline, and revision limit."),
        MoneyCompetencyBlueprint("cmp_customer_discovery", "trk_distribution", "Customer Research", "Gather real buyer pain signals before building large deliverables."),
        MoneyCompetencyBlueprint("cmp_distribution_habits", "trk_distribution", "Distribution & Content", "Maintain consistent outreach or content loops tied to real feedback."),
        MoneyCompetencyBlueprint("cmp_unit_economics", "trk_business", "Unit Economics & Pricing", "Compute gross margin, contribution margin, CAC, LTV, and break-even safely."),
        MoneyCompetencyBlueprint("cmp_ops_wip", "trk_business", "Systems & Portfolio Focus", "Document repeatable SOPs and cap active ventures to prevent overextension."),
        MoneyCompetencyBlueprint("cmp_investing_basics", "trk_wealth", "Wealth & Risk Literacy", "Explain diversification, fees, horizon, and liquidity without chasing hype.")
    )

    val lessons: List<MoneyLessonBlueprint> = listOf(
        // Track 1: Financial Awareness & Mindset
        MoneyLessonBlueprint(
            id = "ml_awareness_01",
            trackId = "trk_awareness",
            order = 1,
            title = "Baseline Reality Before Optimization",
            estimatedMinutes = 8,
            coreConcept = "Avoidance amplifies financial stress. Knowing exact balances, recurring bills, and owed money turns vague anxiety into concrete facts you can act on calmly.",
            practicalAction = "List your active accounts and top 3 recurring essential bills in the Ledger tab without judging past choices.",
            honestCaveat = "Tracking alone does not raise income, but flying blind guarantees avoidable mistakes.",
            recallPrompt = "What is the first step before choosing any budgeting or earning strategy?",
            recallAnswer = "Record an honest current baseline of liquid cash, liabilities, and essential monthly obligations.",
            competencyId = "cmp_money_awareness",
            exercise = MoneyExerciseBlueprint(
                id = "ex_aw_01",
                lessonId = "ml_awareness_01",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "Which action most effectively reduces financial avoidance at the start?",
                options = listOf(
                    "Wait until income increases before checking balances",
                    "Record exact cash, liabilities, and essential monthly bills once without self-blame",
                    "Open three new side-hustles immediately"
                ),
                correctOptionIndex = 1,
                explanation = "Clear facts reduce uncertainty and reveal real constraints before you allocate time or money."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_awareness_02",
            trackId = "trk_awareness",
            order = 2,
            title = "Emotional Triggers & Sunk-Cost Discipline",
            estimatedMinutes = 7,
            coreConcept = "Impulse spending and sticking with failing bets often come from status pressure, exhaustion, or sunk-cost fallacy rather than forward-looking value.",
            practicalAction = "Add a 48-hour pause rule for any non-essential expense or tool subscription above a threshold you choose.",
            honestCaveat = "Writing down rules helps most when you review them while rested, not mid-stress.",
            recallPrompt = "How should past money already spent influence a decision today?",
            recallAnswer = "It should not — only future expected cost, effort, and benefit matter (ignore sunk costs).",
            competencyId = "cmp_bias_check",
            exercise = MoneyExerciseBlueprint(
                id = "ex_aw_02",
                lessonId = "ml_awareness_02",
                kind = MoneyExerciseKind.DECISION_CHECK,
                prompt = "You spent ৳8,000 on a course/tool that clearly doesn't fit your goal. What is the rational decision?",
                options = listOf(
                    "Spend 40 more hours solely to 'get your money back'",
                    "Evaluate strictly whether future time/money spent yields worthwhile value now",
                    "Buy a second pricier bundle to force motivation"
                ),
                correctOptionIndex = 1,
                explanation = "Already-spent money is irrecoverable; protecting your future hours and capital is the real win."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_awareness_03",
            trackId = "trk_awareness",
            order = 3,
            title = "Scarcity vs Sustainable Decision Horizon",
            estimatedMinutes = 8,
            coreConcept = "Extreme urgency pushes people toward high-fee debt, scams, or spreading effort across five ventures at once. Building a small cash cushion restores decision quality.",
            practicalAction = "Complete the Financial Self-Assessment in Plan & Tools and write one calm money boundary.",
            honestCaveat = "Mindset shifts work best alongside concrete cash-flow and skill actions.",
            recallPrompt = "Why does a small buffer improve earning decisions?",
            recallAnswer = "It reduces desperation, making it easier to decline bad-fit offers, scams, or unsustainable debt.",
            competencyId = "cmp_money_awareness",
            exercise = MoneyExerciseBlueprint(
                id = "ex_aw_03",
                lessonId = "ml_awareness_03",
                kind = MoneyExerciseKind.REFLECTION,
                prompt = "Write one money decision you rushed in the past and the pause rule you would apply next time (min 20 characters).",
                rubricHint = "Name the trigger (e.g., urgency, FOMO, exhaustion) and a concrete wait/check rule.",
                explanation = "Naming triggers ahead of time improves real-world impulse control."
            )
        ),

        // Track 2: Foundational Economics & Literacy
        MoneyLessonBlueprint(
            id = "ml_lit_01",
            trackId = "trk_literacy",
            order = 1,
            title = "Opportunity Cost & Time ROI",
            estimatedMinutes = 7,
            coreConcept = "Every hour spent learning a low-leverage tactic or managing an extra venture has an invisible cost: the best alternative use of that hour.",
            practicalAction = "Pick the single highest-evidence earning skill you can practise this month and name what you are temporarily pausing.",
            honestCaveat = "Not everything has to be monetized; rest and relationships have intrinsic value beyond cash ROI.",
            recallPrompt = "What is opportunity cost?",
            recallAnswer = "The value of the next-best alternative you give up when choosing one option.",
            competencyId = "cmp_econ_basics",
            exercise = MoneyExerciseBlueprint(
                id = "ex_lit_01",
                lessonId = "ml_lit_01",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "A 'free' strategy takes 25 hours/week with weak demand evidence. Why is it NOT truly free?",
                options = listOf(
                    "Software fees always show up later",
                    "Its opportunity cost is the 25 hours/week unavailable for stronger skills, rest, or sales",
                    "Free tools are legally restricted"
                ),
                correctOptionIndex = 1,
                explanation = "Time and focused attention are scarce capital — especially early on."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_lit_02",
            trackId = "trk_literacy",
            order = 2,
            title = "Inflation, Purchasing Power & Real Value",
            estimatedMinutes = 8,
            coreConcept = "Nominal currency balances can stay flat while purchasing power falls. Comparing income, pricing, and savings over time requires keeping inflation and currency differences in mind.",
            practicalAction = "Review your primary currency (e.g. BDT) separately from any foreign-currency income (e.g. USD) — never blend balances blindly.",
            honestCaveat = "Short-term emergency cash prioritizes safety and liquidity over beating inflation.",
            recallPrompt = "What is the difference between nominal value and real value?",
            recallAnswer = "Nominal is the face currency amount; real adjusts for inflation/purchasing power.",
            competencyId = "cmp_econ_basics",
            exercise = MoneyExerciseBlueprint(
                id = "ex_lit_02",
                lessonId = "ml_lit_02",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "If your nominal income rises 3% while inflation is 8%, what happened to real purchasing power?",
                options = listOf(
                    "It increased by 5%",
                    "It stayed unchanged",
                    "It declined because prices rose faster than income"
                ),
                correctOptionIndex = 2,
                explanation = "When price growth exceeds income growth, the same unit of work buys fewer real goods."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_lit_03",
            trackId = "trk_literacy",
            order = 3,
            title = "Revenue vs Profit & Cash vs Net Worth",
            estimatedMinutes = 9,
            coreConcept = "Invoiced sales are not cash in hand. Gross revenue is not profit. Liquid cash is not net worth (assets minus liabilities). Mixing these causes painful surprises.",
            practicalAction = "Record expected/invoiced items with status 'Expected' or 'Invoiced', and only count 'Received' money as cash.",
            honestCaveat = "Keep tax set-asides separate mentally and in your ledger so gross receipts never look wholly spendable.",
            recallPrompt = "Name three pairs you should never treat as identical in a ledger.",
            recallAnswer = "Received vs expected revenue, gross revenue vs net profit, and liquid cash vs net worth.",
            competencyId = "cmp_cash_vs_networth",
            exercise = MoneyExerciseBlueprint(
                id = "ex_lit_03",
                lessonId = "ml_lit_03",
                kind = MoneyExerciseKind.UNIT_ECONOMICS_CALC,
                prompt = "A project invoices ৳50,000 (not yet paid). Direct costs paid so far are ৳12,000. How much NET CASH profit has been received so far?",
                expectedNumericValue = -12000.0,
                numericTolerance = 1.0,
                rubricHint = "Only count cash actually received minus cash actually paid (enter negative number if outflow exceeds received).",
                explanation = "Unpaid invoices are receivables, not spendable cash. Until payment clears, cash profit is -৳12,000."
            )
        ),

        // Track 3: Cash Flow, Saving & Resilience
        MoneyLessonBlueprint(
            id = "ml_cash_01",
            trackId = "trk_cashflow",
            order = 1,
            title = "Separating Personal & Business Money",
            estimatedMinutes = 7,
            coreConcept = "Mixing household spending and business expenses destroys profit visibility. Use explicit Owner Draws (business to personal) and Owner Contributions (personal to business).",
            practicalAction = "Tag every ledger entry as Personal or Business, and record transfers between them as Owner Draw or Owner Deposit.",
            honestCaveat = "Even solo freelancers benefit from separate tracking before opening a dedicated bank account.",
            recallPrompt = "Why is an owner draw NOT a business operating expense?",
            recallAnswer = "Because it moves equity/cash to the owner rather than measuring the cost of delivering the product or service.",
            competencyId = "cmp_ledger_hygiene",
            exercise = MoneyExerciseBlueprint(
                id = "ex_cf_01",
                lessonId = "ml_cash_01",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "You transfer ৳10,000 from your personal bank into your venture to pay software hosting. How should it be classified?",
                options = listOf(
                    "As business sales revenue",
                    "As an Owner Deposit / Contribution (not sales revenue)",
                    "Ignore it so profit looks higher"
                ),
                correctOptionIndex = 1,
                explanation = "Counting your own deposit as revenue creates false profitability."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_cash_02",
            trackId = "trk_cashflow",
            order = 2,
            title = "Emergency Runway & Essential Burn",
            estimatedMinutes = 8,
            coreConcept = "Emergency runway = Liquid cash reserves ÷ Monthly essential expenses (housing, food, utilities, minimum debt). Target depends on income volatility and dependents.",
            practicalAction = "Set your monthly essential expense baseline in Plan & Tools and inspect your current runway months.",
            honestCaveat = "Higher-risk entrepreneurship requires a larger buffer than salaried employment.",
            recallPrompt = "Which expenses belong in the emergency runway denominator?",
            recallAnswer = "Non-discretionary essentials needed to survive and keep earning (housing, food, core bills, minimum debt payments).",
            competencyId = "cmp_runway_planning",
            exercise = MoneyExerciseBlueprint(
                id = "ex_cf_02",
                lessonId = "ml_cash_02",
                kind = MoneyExerciseKind.UNIT_ECONOMICS_CALC,
                prompt = "With ৳120,000 liquid cash and ৳30,000/month essential burn, how many months of runway do you have?",
                expectedNumericValue = 4.0,
                numericTolerance = 0.05,
                rubricHint = "Liquid cash divided by essential monthly expenses.",
                explanation = "120,000 / 30,000 = 4 months of essential runway."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_cash_03",
            trackId = "trk_cashflow",
            order = 3,
            title = "Multi-Currency Hygiene Without Silent Blending",
            estimatedMinutes = 7,
            coreConcept = "Earning in USD while living in BDT creates exchange-rate drift, transfer fees, and tax reporting needs. Always store transactions in their native currency.",
            practicalAction = "Record international income in its actual currency (e.g. USD) and only add a dated reference FX rate if you want an approximate display note.",
            honestCaveat = "Reference FX rates entered manually are estimates only — never official bank settlement amounts.",
            recallPrompt = "Why should BDT and USD transactions stay separate in core totals?",
            recallAnswer = "Adding raw numbers across currencies corrupts totals and hides FX volatility and fees.",
            competencyId = "cmp_ledger_hygiene",
            exercise = MoneyExerciseBlueprint(
                id = "ex_cf_03",
                lessonId = "ml_cash_03",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "Which is the cleanest way to track earning $200 USD while spending ৳15,000 BDT?",
                options = listOf(
                    "Display 15,200 as a single combined total",
                    "Store each transaction in its native currency and view per-currency totals separately",
                    "Guess an exchange rate once a year and overwrite past records"
                ),
                correctOptionIndex = 1,
                explanation = "Preserving original currency ensures accurate reconciliation and honest historical records."
            )
        ),

        // Track 4: Earning Skills & Income Paths
        MoneyLessonBlueprint(
            id = "ml_earn_01",
            trackId = "trk_earning",
            order = 1,
            title = "Skill-to-Income Ladder",
            estimatedMinutes = 8,
            coreConcept = "Reliable income rarely starts with passive products. Most durable paths move: usable skill -> proof/portfolio -> scoped paid offer -> repeatable delivery -> systems/products.",
            practicalAction = "Open the Models tab and compare two paths: one near-term cash-flow skill and one longer-term asset model.",
            honestCaveat = "Skipping straight to automation or products without understanding buyer problems usually wastes months.",
            recallPrompt = "What usually bridges the gap between learning a skill and earning from it?",
            recallAnswer = "Demonstrable proof (samples/outcomes) packaged into a clearly scoped offer that solves a buyer problem.",
            competencyId = "cmp_offer_clarity",
            exercise = MoneyExerciseBlueprint(
                id = "ex_ea_01",
                lessonId = "ml_earn_01",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "When starting from zero revenue, what gives the fastest honest market feedback?",
                options = listOf(
                    "Building a 6-month platform in private before speaking to anyone",
                    "Showing proof-of-work samples and offering a tightly scoped pilot to a specific group",
                    "Designing a logo and registering three domains"
                ),
                correctOptionIndex = 1,
                explanation = "Small, clear offers test real willingness to pay with minimal upfront risk."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_earn_02",
            trackId = "trk_earning",
            order = 2,
            title = "Services vs Agencies vs Products",
            estimatedMinutes = 9,
            coreConcept = "Services trade time for faster feedback and low capital. Agencies add team/SOP leverage plus management overhead. Products (SaaS, digital, AI apps) scale distribution but demand heavier validation and maintenance.",
            practicalAction = "Evaluate one model inside Models and write its biggest risk before creating a venture.",
            honestCaveat = "Employment remains a valid, often lower-stress wealth-building base alongside careful skill compounding.",
            recallPrompt = "Which income model typically requires the lowest upfront cash and gives the fastest customer signal?",
            recallAnswer = "Focused freelancing or scoped service work (solving one clear problem for real buyers).",
            competencyId = "cmp_offer_clarity",
            exercise = MoneyExerciseBlueprint(
                id = "ex_ea_02",
                lessonId = "ml_earn_02",
                kind = MoneyExerciseKind.DECISION_CHECK,
                prompt = "You have 10 hours/week and very low cash savings. Which venture profile usually fits best first?",
                options = listOf(
                    "Inventory-heavy e-commerce with large upfront stock orders",
                    "One narrowly scoped service or skill-building offer with low upfront cost",
                    "Running three simultaneous agencies"
                ),
                correctOptionIndex = 1,
                explanation = "Matching capital/time constraints prevents burnout and preserves runway."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_earn_03",
            trackId = "trk_earning",
            order = 3,
            title = "Designing a Clear Offer Scope",
            estimatedMinutes = 8,
            coreConcept = "Good offers state who it is for, exact deliverables, turnaround window, revision limit, price, and what is explicitly excluded.",
            practicalAction = "Create one scoped Offer under Ventures (deliverables, turnaround days, revision cap, price).",
            honestCaveat = "Clear boundaries protect quality and margin without promising outcomes outside your control.",
            recallPrompt = "Which four items prevent most scope creep in service delivery?",
            recallAnswer = "Exact deliverables, turnaround time, revision limit, and explicit exclusions.",
            competencyId = "cmp_offer_clarity",
            exercise = MoneyExerciseBlueprint(
                id = "ex_ea_03",
                lessonId = "ml_earn_03",
                kind = MoneyExerciseKind.REFLECTION,
                prompt = "Draft a 1-sentence scoped offer: who it helps, exact deliverable, turnaround, and revision cap (min 20 chars).",
                rubricHint = "Example: '4 short-form vertical edits for solo educators, 48h turnaround per draft, max 2 revisions.'",
                explanation = "Specificity lets buyers evaluate fit quickly and protects your hours."
            )
        ),

        // Track 5: Sales, Marketing & Distribution
        MoneyLessonBlueprint(
            id = "ml_dist_01",
            trackId = "trk_distribution",
            order = 1,
            title = "Customer Research Over Guessing",
            estimatedMinutes = 8,
            coreConcept = "Real demand appears in what buyers already spend time or money trying to fix — not polite compliments from friends.",
            practicalAction = "Talk to or inspect 10 real target prospects and note recurring bottlenecks verbatim.",
            honestCaveat = "Interest ('cool idea!') is not demand; committed time, data sharing, or payment is.",
            recallPrompt = "What distinguishes genuine demand evidence from polite feedback?",
            recallAnswer = "Observable buyer effort — current spending, urgent pain, active workarounds, or a paid test.",
            competencyId = "cmp_customer_discovery",
            exercise = MoneyExerciseBlueprint(
                id = "ex_di_01",
                lessonId = "ml_dist_01",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "Which signal counts as the strongest validation evidence?",
                options = listOf(
                    "Five friends say they like the concept",
                    "A post gets 100 likes with zero replies",
                    "A target buyer agrees to a concrete paid pilot or shares real workflow pain/data"
                ),
                correctOptionIndex = 2,
                explanation = "Commitment of money, data, or real workflow time outweighs casual praise."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_dist_02",
            trackId = "trk_distribution",
            order = 2,
            title = "Ethical Outreach & Pipeline Consistency",
            estimatedMinutes = 8,
            coreConcept = "Short, relevant, respectful outreach focused on a specific observation beats mass spam. Track stages calmly (Discovered -> Contacted -> Replied -> Call -> Proposal -> Won/Lost).",
            practicalAction = "Log 3–5 real leads inside Ventures with clear next follow-up dates and zero spam.",
            honestCaveat = "Low reply rates early on are normal learning data — refine targeting, proof, and clarity rather than sending louder messages.",
            recallPrompt = "What makes an outreach message worth replying to?",
            recallAnswer = "Clear relevance to the recipient, concise proof of competence, and a low-friction next step.",
            competencyId = "cmp_distribution_habits",
            exercise = MoneyExerciseBlueprint(
                id = "ex_di_02",
                lessonId = "ml_dist_02",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "After sending 20 outreach notes with zero replies, what is the healthiest next step?",
                options = listOf(
                    "Send 500 identical messages immediately",
                    "Review target fit, hook clarity, proof samples, and adjust one variable in the next batch",
                    "Assume the skill itself can never work"
                ),
                correctOptionIndex = 1,
                explanation = "Small measured iterations improve conversion without burning your reputation."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_dist_03",
            trackId = "trk_distribution",
            order = 3,
            title = "Content as a Compounding Business Asset",
            estimatedMinutes = 8,
            coreConcept = "Educational, process-driven, or case-study content builds trust before a sales call. It works best when tied to a clear audience problem and production workflow.",
            practicalAction = "Add 3 ideas into the Content Pipeline in Ventures moving from Idea -> Script -> Edit -> Published -> Retro.",
            honestCaveat = "Audience building compounds slowly; pair it with direct conversations if near-term income matters.",
            recallPrompt = "Why does pairing content with direct outreach help beginners?",
            recallAnswer = "Content builds credibility and warm proof over time while direct outreach produces faster feedback.",
            competencyId = "cmp_distribution_habits",
            exercise = MoneyExerciseBlueprint(
                id = "ex_di_03",
                lessonId = "ml_dist_03",
                kind = MoneyExerciseKind.REFLECTION,
                prompt = "Name one repeatable content format that shows your work or solves a specific buyer question (min 20 chars).",
                rubricHint = "Include audience, format (short breakdown/demo), and what trust signal it proves.",
                explanation = "Useful proof-of-work content attracts better-fit inquiries."
            )
        ),

        // Track 6: Validation, Pricing & Operations
        MoneyLessonBlueprint(
            id = "ml_biz_01",
            trackId = "trk_business",
            order = 1,
            title = "Unit Economics: Margin, CAC, LTV & Break-Even",
            estimatedMinutes = 10,
            coreConcept = "A business grows cleanly only when contribution margin (price minus variable delivery cost) covers fixed overhead and customer acquisition cost (CAC) within a sustainable payback window.",
            practicalAction = "Test your offer numbers in the Unit Economics Calculator inside Plan & Tools.",
            honestCaveat = "Revenue growth with negative unit economics accelerates losses.",
            recallPrompt = "How is contribution margin per unit calculated?",
            recallAnswer = "Price per unit minus variable cost per unit.",
            competencyId = "cmp_unit_economics",
            exercise = MoneyExerciseBlueprint(
                id = "ex_bz_01",
                lessonId = "ml_biz_01",
                kind = MoneyExerciseKind.UNIT_ECONOMICS_CALC,
                prompt = "Price is ৳10,000, variable cost is ৳4,000, and monthly fixed cost is ৳30,000. How many units/clients are needed to break even?",
                expectedNumericValue = 5.0,
                numericTolerance = 0.05,
                rubricHint = "Break-even = Fixed Costs / (Price - Variable Cost).",
                explanation = "Contribution margin = 6,000. 30,000 / 6,000 = 5 clients to break even."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_biz_02",
            trackId = "trk_business",
            order = 2,
            title = "SOPs, Automation & Smart Delegation",
            estimatedMinutes = 8,
            coreConcept = "Document a process only after doing it well manually. SOPs (checklists, templates, QA steps) cut errors before you automate or delegate.",
            practicalAction = "Write a 3-step delivery SOP note inside one Active or Validating venture.",
            honestCaveat = "Automating a broken or unvalidated workflow only scales confusion.",
            recallPrompt = "In what order should you scale a repeatable task?",
            recallAnswer = "Do it reliably -> document checklist/SOP -> simplify -> automate or delegate.",
            competencyId = "cmp_ops_wip",
            exercise = MoneyExerciseBlueprint(
                id = "ex_bz_02",
                lessonId = "ml_biz_02",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "When should you delegate or heavily automate a client workflow?",
                options = listOf(
                    "Before your first client, so it looks impressive",
                    "After completing it manually enough times to document clear quality criteria",
                    "Whenever a task feels boring"
                ),
                correctOptionIndex = 1,
                explanation = "Clear QA standards make automation and delegation predictable instead of chaotic."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_biz_03",
            trackId = "trk_business",
            order = 3,
            title = "Multi-Business Portfolio & WIP Guardrails",
            estimatedMinutes = 8,
            coreConcept = "Managing multiple ventures early causes constant context switching. Capping active ventures (default: max 2) lets you compound one cash-flow engine before layering another.",
            practicalAction = "Review your Ventures portfolio; keep exploratory ideas in Evaluating/Validating rather than Active.",
            honestCaveat = "Diversifying income streams makes sense once systems exist — not before finding traction in one.",
            recallPrompt = "Why does Cairn cap concurrent Active ventures by default?",
            recallAnswer = "To protect focused execution and prevent premature overextension across unfinished projects.",
            competencyId = "cmp_ops_wip",
            exercise = MoneyExerciseBlueprint(
                id = "ex_bz_03",
                lessonId = "ml_biz_03",
                kind = MoneyExerciseKind.DECISION_CHECK,
                prompt = "You already have 2 active ventures not yet systemized, and spot a shiny new AI idea. What is best?",
                options = listOf(
                    "Split your hours three ways immediately",
                    "Park the new idea as Evaluating with a brief scorecard until a slot opens or one is paused",
                    "Abandon both current ventures without a retro"
                ),
                correctOptionIndex = 1,
                explanation = "Capturing ideas without activating them protects both creativity and momentum."
            )
        ),

        // Track 7: Investing Education & Long-Term Wealth
        MoneyLessonBlueprint(
            id = "ml_wealth_01",
            trackId = "trk_wealth",
            order = 1,
            title = "Foundations: Time Horizon, Liquidity & Risk",
            estimatedMinutes = 9,
            coreConcept = "Money needed in under 1–3 years prioritizes safety and liquidity. Longer horizons can accept more volatility in exchange for potential growth — always weighing risk tolerance and real fees. (Educational only, not advice.)",
            practicalAction = "Separate short-term emergency savings goals from long-term education notes.",
            honestCaveat = "No return is guaranteed; past performance never guarantees future results. Consult qualified licensed professionals for personal investment decisions.",
            recallPrompt = "Why should emergency money generally NOT be tied to volatile assets?",
            recallAnswer = "Market drawdowns often coincide with emergencies, forcing sales at a loss when cash is needed.",
            competencyId = "cmp_investing_basics",
            exercise = MoneyExerciseBlueprint(
                id = "ex_wl_01",
                lessonId = "ml_wealth_01",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "Which principle matters most when deciding where short-term emergency money belongs?",
                options = listOf(
                    "Chasing the highest advertised return",
                    "Safety of principal and reliable liquidity when needed",
                    "Concentrating in one trending asset"
                ),
                correctOptionIndex = 1,
                explanation = "Emergency reserves exist to absorb shocks calmly — not to maximize yield."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_wealth_02",
            trackId = "trk_wealth",
            order = 2,
            title = "Diversification, Fees & Concentration Risk",
            estimatedMinutes = 8,
            coreConcept = "Diversification spreads exposure across uncorrelated risks rather than betting everything on one employer, currency, asset, or business. Recurring fees compound negatively over decades.",
            practicalAction = "Check one recurring fee or concentration risk in your personal or business setup.",
            honestCaveat = "Diversification reduces single-point catastrophe risk; it does not eliminate market losses.",
            recallPrompt = "Why do seemingly small percentage fees matter greatly over 15–20 years?",
            recallAnswer = "They compound every year on the full balance, consuming a substantial share of long-term outcomes.",
            competencyId = "cmp_investing_basics",
            exercise = MoneyExerciseBlueprint(
                id = "ex_wl_02",
                lessonId = "ml_wealth_02",
                kind = MoneyExerciseKind.MULTIPLE_CHOICE,
                prompt = "What is the primary goal of diversification?",
                options = listOf(
                    "Guarantee zero losses in every year",
                    "Reduce reliance on any single point of failure across assets or income",
                    "Eliminate the need to understand what you own"
                ),
                correctOptionIndex = 1,
                explanation = "Broad diversification cushions severe idiosyncratic setbacks."
            )
        ),
        MoneyLessonBlueprint(
            id = "ml_wealth_03",
            trackId = "trk_wealth",
            order = 3,
            title = "Spotting Scams, Guarantees & Hype",
            estimatedMinutes = 7,
            coreConcept = "Any scheme promising guaranteed high returns, zero risk, urgent 'secret' access, or recruitment payouts is a major red flag. Wealth compounds through durable earning, saving, and risk-aware allocation.",
            practicalAction = "Check every warning sign in the Behavioural Bias Checklist inside Plan & Tools.",
            honestCaveat = "If something sounds effortless and urgent at the same time, verify independently or walk away.",
            recallPrompt = "What combination is the clearest warning sign of a financial scam?",
            recallAnswer = "Guaranteed high returns paired with low/no risk and urgency to act immediately.",
            competencyId = "cmp_investing_basics",
            exercise = MoneyExerciseBlueprint(
                id = "ex_wl_03",
                lessonId = "ml_wealth_03",
                kind = MoneyExerciseKind.DECISION_CHECK,
                prompt = "A pitch guarantees '30% monthly profit, zero risk, spots closing tonight'. Best response?",
                options = listOf(
                    "Test with a small loan just in case",
                    "Walk away immediately — high guaranteed returns with zero risk are a classic red flag",
                    "Invite friends to verify"
                ),
                correctOptionIndex = 1,
                explanation = "No legitimate investment guarantees high short-term returns without meaningful risk."
            )
        )
    )

    val businessModelPlaybooks: List<MoneyBusinessModelPlaybook> = listOf(
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.EMPLOYMENT_CAREER,
            title = "Employment & Career Growth",
            tagline = "Strong stable cash-flow base while building high-value skills and savings.",
            capitalProfile = "Very Low",
            timeToFirstSignal = "Depends on hiring market & readiness",
            prerequisites = listOf("Role-aligned portfolio or track record", "Clear communication & interview prep", "Targeted applications"),
            validationSteps = listOf("Audit 10 live job specs for recurring skills", "Ship 2 relevant work samples", "Track applications & feedback rates"),
            unitEconomicsFocus = listOf("Net take-home pay vs commuting/time cost", "Savings rate %", "Skill compounding per year"),
            commonRisks = listOf("Single-employer concentration", "Lifestyle inflation erasing raises"),
            honestCaveat = "A solid job often provides better risk-adjusted stability than premature entrepreneurship."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.FREELANCING_SERVICES,
            title = "Freelancing & Skill Services",
            tagline = "Direct skill-to-income path (e.g., short-form editing, design, writing, dev).",
            capitalProfile = "Very Low",
            timeToFirstSignal = "Often fastest honest feedback cycle",
            prerequisites = listOf("One concrete marketable skill", "3–5 quality samples", "Scoped offer with revision limit"),
            validationSteps = listOf("Publish/send focused portfolio pieces", "Reach out to specific relevant buyers", "Deliver a small paid pilot cleanly"),
            unitEconomicsFocus = listOf("Effective hourly rate", "Revision hours vs fee", "Client retention / repeat rate"),
            commonRisks = listOf("Scope creep", "Feast-or-famine pipeline", "Trading all hours with no systems"),
            honestCaveat = "Early client acquisition commonly requires sustained outreach and iteration with zero guaranteed timelines."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.AI_AUTOMATION_AGENCY,
            title = "AI Automation Agency",
            tagline = "Designing reliable workflow automations (intake, ops, support, content) for businesses.",
            capitalProfile = "Low–Moderate",
            timeToFirstSignal = "Requires proven workflow reliability first",
            prerequisites = listOf("API/no-code/scripting fundamentals", "Error-handling & privacy awareness", "Working demo workflow"),
            validationSteps = listOf("Map a real repetitive bottleneck in 1 niche", "Build a safe sandbox prototype", "Pitch measurable time-saved pilot"),
            unitEconomicsFocus = listOf("Setup fee + maintenance margin", "API/tool pass-through cost", "Support hours per client"),
            commonRisks = listOf("Brittle automations breaking silently", "Data/privacy exposure", "Overpromising AI accuracy"),
            honestCaveat = "Businesses pay for reliable business outcomes and maintenance — not hype demos."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.SOFTWARE_DEV_AGENCY,
            title = "Software Development Agency",
            tagline = "Custom web, mobile, or internal tool delivery for clients.",
            capitalProfile = "Low–Moderate",
            timeToFirstSignal = "Portfolio/network dependent",
            prerequisites = listOf("Solid engineering & QA discipline", "Clear scoping & milestone contracts", "Deployment/handoff checklists"),
            validationSteps = listOf("Specialize in 1 stack or problem domain", "Build 1–2 deployed case studies", "Quote fixed-milestone discovery first"),
            unitEconomicsFocus = listOf("Utilization rate", "Gross margin after contractor cost", "Rework / bug-fix drag"),
            commonRisks = listOf("Fixed-price underestimation", "Late payments / scope drift", "Founder bottleneck on sales + code"),
            honestCaveat = "Under-scoping fixed bids is the fastest way a dev agency loses money while working full time."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.SAAS_SUBSCRIPTION,
            title = "SaaS & Subscription Businesses",
            tagline = "Recurring software solving an ongoing workflow pain.",
            capitalProfile = "Moderate (mostly time + hosting)",
            timeToFirstSignal = "Slow to build, compounds with retention",
            prerequisites = listOf("Verified recurring problem", "Ability to ship & support software", "Distribution channel"),
            validationSteps = listOf("Interview target users on current workarounds", "Test landing/waitlist or manual concierge MVP", "Measure repeat usage & churn"),
            unitEconomicsFocus = listOf("MRR vs churn", "CAC payback period", "LTV:CAC ratio & gross margin"),
            commonRisks = listOf("Building months with zero distribution", "High churn", "Ongoing bug/security burden"),
            honestCaveat = "Most SaaS projects stall on distribution and retention, not code."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.AI_PRODUCT_STARTUP,
            title = "AI-Powered Products & Startups",
            tagline = "Focused product embedding AI into a concrete user workflow.",
            capitalProfile = "Moderate–High (compute/API costs)",
            timeToFirstSignal = "Validation-heavy",
            prerequisites = listOf("Clear domain edge or workflow insight", "Eval/reliability testing", "Cost-per-request budget"),
            validationSteps = listOf("Prototype core workflow with real users", "Measure API token cost per active user", "Verify users prefer it over raw general tools"),
            unitEconomicsFocus = listOf("Inference cost per task", "Gross margin after compute", "Retention beyond initial novelty"),
            commonRisks = listOf("Thin wrapper easily copied", "Unpredictable API costs", "Hallucination/trust issues"),
            honestCaveat = "Novelty fades fast — solve a real recurring problem with trustworthy UX."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.DIGITAL_PRODUCTS,
            title = "Digital Products, Templates & Courses",
            tagline = "Packaged guides, templates, Notion/spreadsheet systems, or educational assets.",
            capitalProfile = "Low",
            timeToFirstSignal = "Distribution-dependent",
            prerequisites = listOf("Real solved problem or audience trust", "Clear transformation promise", "Simple checkout & support"),
            validationSteps = listOf("Pre-sell or test interest with a free sample", "Observe repeat questions from your audience", "Ship v1 lean and iterate from buyer notes"),
            unitEconomicsFocus = listOf("Conversion rate", "Refund rate", "Platform fees & audience acquisition time"),
            commonRisks = listOf("Zero organic traffic", "High effort for tiny audience", "Outdated material"),
            honestCaveat = "Digital products rarely sell passively without an existing trust channel or ongoing marketing."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.AFFILIATE_MARKETING,
            title = "Affiliate Marketing",
            tagline = "Earning disclosed referral commissions on tools or products you genuinely test.",
            capitalProfile = "Low",
            timeToFirstSignal = "Slow (SEO/content compounding)",
            prerequisites = listOf("Focused niche & comparison skill", "Strict disclosure honesty", "Reliable traffic source"),
            validationSteps = listOf("Create honest side-by-side comparisons", "Track clicks and conversion honestly", "Check program terms & payout minimums"),
            unitEconomicsFocus = listOf("Commission per click / EPC", "Audience trust retention", "Platform dependency risk"),
            commonRisks = listOf("Commission cuts overnight", "Algorithm drops", "Losing credibility by promoting weak items"),
            honestCaveat = "Treat affiliate programs as an addition to a genuine media/review asset, not a shortcut."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.ECOMMERCE,
            title = "E-Commerce & Online Selling",
            tagline = "Selling physical goods online (local or cross-border).",
            capitalProfile = "Moderate–High (inventory/ads)",
            timeToFirstSignal = "Depends on fulfillment & ads",
            prerequisites = listOf("Reliable supplier & QA check", "Shipping/returns logistics", "Cash buffer for inventory"),
            validationSteps = listOf("Calculate landed cost incl. shipping & returns", "Run small batch test before bulk ordering", "Track cash conversion cycle"),
            unitEconomicsFocus = listOf("COGS + shipping + returns + ad CPA", "Inventory turnover", "Contribution margin per order"),
            commonRisks = listOf("Dead inventory tying up cash", "High return/COD rejection rates", "Ad cost spikes"),
            honestCaveat = "Profitable e-commerce is an operations and cash-cycle game; gross sales numbers can hide thin margins."
        ),
        MoneyBusinessModelPlaybook(
            kind = MoneyVentureModelKind.CONTENT_MEDIA,
            title = "Content Creation & Audience Asset",
            tagline = "Consistent publishing that builds reputation, deal flow, and optionality.",
            capitalProfile = "Low",
            timeToFirstSignal = "Long horizon",
            prerequisites = listOf("Repeatable topic pillar", "Sustainable production cadence", "Clear call-to-action or learning goal"),
            validationSteps = listOf("Publish 20 consistent pieces before judging", "Track retention/saves/meaningful replies", "Connect to a skill, offer, or product"),
            unitEconomicsFocus = listOf("Hours per piece", "Leads or opportunities generated", "Audience trust over vanity views"),
            commonRisks = listOf("Burnout chasing algorithms", "Views with no monetization fit", "Comparison fatigue"),
            honestCaveat = "Audience building compounds over quarters/years — keep it tied to real skill growth."
        )
    )

    val programmes: List<MoneyProgrammeBlueprint> = listOf(
        MoneyProgrammeBlueprint(
            id = "prog_editing_90d",
            title = "90-Day Short-Form Editing Path (M0–M8)",
            durationLabel = "90 days · Configurable",
            summary = "One practical starting pathway inside Cairn's Money Pillar: learn short-form editing, build portfolio proof, test ethical outreach, and run an honest 90-day retro.",
            isConfigurableStartingPath = true,
            recommendedModels = listOf(MoneyVentureModelKind.FREELANCING_SERVICES, MoneyVentureModelKind.CONTENT_MEDIA),
            honestOutcomeNote = "Zero clients at Day 90 is valid data, not failure. The goal is real skill, shipped proof, measured outreach, and an honest next decision.",
            milestones = listOf(
                MoneyProgrammeMilestoneBlueprint("m0", "M0", "Days 1–5", "Baseline, Tools & Constraints", "Confirm weekly hours, hardware, software, and cash buffer.", "Written weekly hour cap + workspace ready + 30-day ledger started", 30),
                MoneyProgrammeMilestoneBlueprint("m1", "M1", "Days 6–15", "Core Editing Mechanics", "Practise cuts, pacing, audio leveling, clean captions, and hook timing.", "3 private practice edits completed using a QA checklist", 60),
                MoneyProgrammeMilestoneBlueprint("m2", "M2", "Days 16–28", "Niche & Style Teardowns", "Analyze what holds attention for 1 target creator/business group.", "Notes from 10 short-form breakdowns + 1 clear style sheet", 45),
                MoneyProgrammeMilestoneBlueprint("m3", "M3", "Days 29–42", "Portfolio Proof Pack", "Turn skill practice into demonstrable, clean public samples.", "3–5 polished portfolio samples added to Portfolio tracker", 90),
                MoneyProgrammeMilestoneBlueprint("m4", "M4", "Days 43–50", "Scoped Offer & Pricing", "Package deliverables, turnaround time, revision cap, and fair floor price.", "1 saved Offer in Ventures + unit-economics time estimate", 40),
                MoneyProgrammeMilestoneBlueprint("m5", "M5", "Days 51–65", "Targeted Outreach Wave 1", "Send respectful, relevant sample-based outreach to well-fit prospects.", "20 tracked leads with honest reply/feedback notes", 60),
                MoneyProgrammeMilestoneBlueprint("m6", "M6", "Days 66–75", "Iterate & Outreach Wave 2", "Improve hook/offer/targeting using Wave 1 replies or silence.", "1 documented revision + 20 additional targeted leads", 60),
                MoneyProgrammeMilestoneBlueprint("m7", "M7", "Days 76–85", "Pilot Delivery or Spec Case Study", "Deliver a paid pilot cleanly or ship 2 deep spec case studies if no pilot yet.", "Delivered milestone checklist OR 2 detailed case studies logged", 90),
                MoneyProgrammeMilestoneBlueprint("m8", "M8", "Days 86–90", "Honest 90-Day Retro & Decision", "Review skills gained, hours spent, replies, revenue (even if 0), and decide: double down, pivot offer, or pause.", "Completed M8 retro saved inside Cairn", 45)
            )
        ),
        MoneyProgrammeBlueprint(
            id = "prog_resilience_30d",
            title = "30-Day Financial Resilience Starter",
            durationLabel = "30 days",
            summary = "Build complete visibility over cash flow, recurring commitments, and your emergency runway baseline.",
            isConfigurableStartingPath = false,
            recommendedModels = listOf(MoneyVentureModelKind.EMPLOYMENT_CAREER),
            honestOutcomeNote = "Focuses purely on clarity, stability, and savings discipline — no speculative strategies.",
            milestones = listOf(
                MoneyProgrammeMilestoneBlueprint("r1", "R1", "Days 1–7", "Accounts & Baseline", "Log active accounts, balances, and liabilities in their native currencies.", "All primary accounts recorded in Ledger", 30),
                MoneyProgrammeMilestoneBlueprint("r2", "R2", "Days 8–14", "Recurring Commitment Audit", "List rent, utilities, subscriptions, and debt minimums; cancel unused drag.", "Recurring commitments entered + 1 audit note", 35),
                MoneyProgrammeMilestoneBlueprint("r3", "R3", "Days 15–21", "Essential Burn & Runway Math", "Separate essentials from discretionary spend and set budget caps.", "Monthly essential baseline + runway target saved", 30),
                MoneyProgrammeMilestoneBlueprint("r4", "R4", "Days 22–30", "30-Day Review & Milestone", "Review actual vs budget and set a realistic first emergency reserve milestone.", "1 linked Money milestone created", 30)
            )
        ),
        MoneyProgrammeBlueprint(
            id = "prog_service_launch_60d",
            title = "60-Day Service / Agency Validation",
            durationLabel = "60 days",
            summary = "Structured validation loop for freelancing, AI automation agencies, or software dev agencies.",
            isConfigurableStartingPath = false,
            recommendedModels = listOf(
                MoneyVentureModelKind.AI_AUTOMATION_AGENCY,
                MoneyVentureModelKind.SOFTWARE_DEV_AGENCY,
                MoneyVentureModelKind.FREELANCING_SERVICES
            ),
            honestOutcomeNote = "Avoid building expensive branding or multi-tool stacks before verifying real buyer pain.",
            milestones = listOf(
                MoneyProgrammeMilestoneBlueprint("s1", "S1", "Days 1–10", "Problem & Opportunity Scorecard", "Pick 1 target customer and score demand evidence honestly.", "1 Venture scored in Ventures tab", 45),
                MoneyProgrammeMilestoneBlueprint("s2", "S2", "Days 11–22", "Customer Discovery Notes", "Collect 10 real workflow pain observations without pitching prematurely.", "10 buyer signals logged in notes", 60),
                MoneyProgrammeMilestoneBlueprint("s3", "S3", "Days 23–35", "Prototype / Proof & Offer", "Build 1 working demo/sample and a tightly scoped pilot offer.", "1 Offer + 1 Portfolio proof item created", 90),
                MoneyProgrammeMilestoneBlueprint("s4", "S4", "Days 36–50", "Targeted Validation Outreach", "Run focused outreach and log replies/objections honestly.", "25 leads tracked in pipeline", 60),
                MoneyProgrammeMilestoneBlueprint("s5", "S5", "Days 51–60", "Unit Economics & Keep/Pivot Call", "Verify time-per-delivery, gross margin, and decide next 60-day focus.", "Saved unit economics check + retro decision", 45)
            )
        ),
        MoneyProgrammeBlueprint(
            id = "prog_wealth_literacy_45d",
            title = "45-Day Wealth & Bias Education Path",
            durationLabel = "45 days · Non-advisory",
            summary = "Core literacy in compounding, inflation, diversification, fees, scams, and behavioural bias checks.",
            isConfigurableStartingPath = false,
            recommendedModels = listOf(MoneyVentureModelKind.INVESTING_EDUCATION),
            honestOutcomeNote = "Educational self-study only. Cairn never recommends securities or predicts market returns.",
            milestones = listOf(
                MoneyProgrammeMilestoneBlueprint("w1", "W1", "Days 1–10", "Economics Core", "Complete Literacy Track lessons (opportunity cost, inflation, cash vs net worth).", "Track 2 lessons completed", 40),
                MoneyProgrammeMilestoneBlueprint("w2", "W2", "Days 11–22", "Bias & Decision Checklist", "Run the 10-bias audit on your past financial habits.", "Self-assessment & bias checklist saved", 30),
                MoneyProgrammeMilestoneBlueprint("w3", "W3", "Days 23–35", "Risk, Fees & Scam Literacy", "Complete Track 7 Wealth Literacy lessons & recall cards.", "Track 7 exercises passed + Recall cards saved", 40),
                MoneyProgrammeMilestoneBlueprint("w4", "W4", "Days 36–45", "Long-Term Review Cadence", "Set a calm quarterly review milestone (educational reflection only).", "1 quarterly wealth-literacy milestone scheduled", 25)
            )
        )
    )

    val biasChecklist: List<MoneyBiasCheckItem> = listOf(
        MoneyBiasCheckItem("bias_sunk_cost", "Sunk-Cost Fallacy", "Keeping a losing tool/project solely because you already paid or worked on it.", "If I started fresh today, would I choose this again?"),
        MoneyBiasCheckItem("bias_fomo", "FOMO / Urgency", "Buying courses, tools, or assets because 'everyone else is winning now'.", "Will this still make sense after a 72-hour wait?"),
        MoneyBiasCheckItem("bias_shiny_object", "Shiny-Object Switching", "Starting a 3rd venture before the 1st gets validated.", "Am I avoiding the boring validation work on my current bet?"),
        MoneyBiasCheckItem("bias_optimism", "Over-Optimistic Revenue", "Assuming best-case clients/views/conversions while ignoring costs.", "What does my budget look like at 0 revenue for 90 days?"),
        MoneyBiasCheckItem("bias_lifestyle", "Lifestyle Inflation", "Immediately raising fixed expenses after one good month.", "Can I lock in savings first before increasing recurring burn?"),
        MoneyBiasCheckItem("bias_anchoring", "Price Anchoring", "Choosing prices or purchases from a single arbitrary number.", "Does the price cover my hours, taxes, revisions, and margin?"),
        MoneyBiasCheckItem("bias_confirmation", "Confirmation Bias", "Only reading stories from winners while ignoring failure rates.", "What evidence would prove this idea isn't working?"),
        MoneyBiasCheckItem("bias_aversion", "Balance Avoidance", "Ignoring statements or unpaid invoices because looking feels stressful.", "What single fact becomes easier once I write it down today?"),
        MoneyBiasCheckItem("bias_concentration", "Single-Point Fragility", "Relying on one client, platform, or asset with zero fallback.", "What happens if my top source drops by 50% next month?"),
        MoneyBiasCheckItem("bias_guarantee_trap", "Guaranteed-Return Trap", "Trusting 'risk-free high return' pitches.", "Who bears the real risk if this fails?")
    )

    private val trackMap: Map<String, MoneyTrackBlueprint> by lazy { tracks.associateBy { it.id } }
    private val lessonMap: Map<String, MoneyLessonBlueprint> by lazy { lessons.associateBy { it.id } }
    private val lessonsByTrackMap: Map<String, List<MoneyLessonBlueprint>> by lazy { lessons.groupBy { it.trackId } }
    private val modelMap: Map<MoneyVentureModelKind, MoneyBusinessModelPlaybook> by lazy { businessModelPlaybooks.associateBy { it.kind } }
    private val programmeMap: Map<String, MoneyProgrammeBlueprint> by lazy { programmes.associateBy { it.id } }
    private val competencyMap: Map<String, MoneyCompetencyBlueprint> by lazy { competencies.associateBy { it.id } }

    fun trackById(id: String?): MoneyTrackBlueprint? = id?.let { trackMap[it] }
    fun lessonById(id: String?): MoneyLessonBlueprint? = id?.let { lessonMap[it] }
    fun lessonsForTrack(trackId: String): List<MoneyLessonBlueprint> = lessonsByTrackMap[trackId].orEmpty().sortedBy { it.order }
    fun playbookForModel(kind: MoneyVentureModelKind): MoneyBusinessModelPlaybook? = modelMap[kind]
    fun programmeById(id: String?): MoneyProgrammeBlueprint? = id?.let { programmeMap[it] }
    fun competencyById(id: String?): MoneyCompetencyBlueprint? = id?.let { competencyMap[it] }

    /**
     * Validates catalog integrity (unique IDs, valid links, valid exercise keys, non-empty honest caveats).
     * Returns empty list when clean.
     */
    fun validateIntegrity(): List<String> {
        val issues = mutableListOf<String>()
        fun checkUnique(label: String, ids: List<String>) {
            val seen = mutableSetOf<String>()
            ids.forEach { id ->
                if (id.isBlank()) issues.add("$label has blank ID")
                if (!seen.add(id)) issues.add("$label has duplicate ID: $id")
            }
        }
        checkUnique("tracks", tracks.map { it.id })
        checkUnique("competencies", competencies.map { it.id })
        checkUnique("lessons", lessons.map { it.id })
        checkUnique("exercises", lessons.map { it.exercise.id })
        checkUnique("programmes", programmes.map { it.id })
        checkUnique("milestones", programmes.flatMap { p -> p.milestones.map { "${p.id}:${it.id}" } })
        checkUnique("biases", biasChecklist.map { it.id })

        lessons.forEach { l ->
            if (trackById(l.trackId) == null) issues.add("Lesson ${l.id} references missing track ${l.trackId}")
            if (competencyById(l.competencyId) == null) issues.add("Lesson ${l.id} references missing competency ${l.competencyId}")
            if (l.honestCaveat.isBlank()) issues.add("Lesson ${l.id} missing honestCaveat")
            val ex = l.exercise
            when (ex.kind) {
                MoneyExerciseKind.MULTIPLE_CHOICE, MoneyExerciseKind.DECISION_CHECK -> {
                    val idx = ex.correctOptionIndex
                    if (ex.options.size < 2 || idx == null || idx !in ex.options.indices) {
                        issues.add("Exercise ${ex.id} has invalid options/correctOptionIndex")
                    }
                }
                MoneyExerciseKind.UNIT_ECONOMICS_CALC -> {
                    if (ex.expectedNumericValue == null || !ex.expectedNumericValue.isFinite()) {
                        issues.add("Exercise ${ex.id} missing finite expectedNumericValue")
                    }
                }
                MoneyExerciseKind.REFLECTION -> {
                    if (ex.rubricHint.isBlank()) issues.add("Exercise ${ex.id} missing rubricHint")
                }
            }
        }

        val editingProg = programmeById("prog_editing_90d")
        if (editingProg == null || editingProg.milestones.size != 9) {
            issues.add("Expected prog_editing_90d with M0-M8 (9 milestones)")
        }
        return issues
    }
}
