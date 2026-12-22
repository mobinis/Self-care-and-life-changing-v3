import type {
  MoneyCurrencySpec,
  MoneyExerciseKind,
  MoneyVentureModelKind,
} from '../types';

export const MONEY_NON_ADVISORY_NOTICE =
  'Educational planning & tracking only — not licensed financial, tax, legal, or investment advice. No income or return is guaranteed.';

export const SUPPORTED_CURRENCIES: MoneyCurrencySpec[] = [
  { code: 'BDT', symbol: '৳', label: 'Bangladeshi Taka', minorDigits: 2 },
  { code: 'USD', symbol: '$', label: 'US Dollar', minorDigits: 2 },
  { code: 'EUR', symbol: '€', label: 'Euro', minorDigits: 2 },
  { code: 'GBP', symbol: '£', label: 'British Pound', minorDigits: 2 },
  { code: 'INR', symbol: '₹', label: 'Indian Rupee', minorDigits: 2 },
  { code: 'CAD', symbol: 'CA$', label: 'Canadian Dollar', minorDigits: 2 },
  { code: 'AUD', symbol: 'A$', label: 'Australian Dollar', minorDigits: 2 },
  { code: 'JPY', symbol: '¥', label: 'Japanese Yen', minorDigits: 0 },
];

export const MONEY_MODEL_METADATA: Record<
  MoneyVentureModelKind,
  { label: string; group: string }
> = {
  employment_career: { label: 'Employment & Career', group: 'Career' },
  freelancing_services: { label: 'Freelancing & Services', group: 'Services' },
  ai_automation_agency: { label: 'AI Automation Agency', group: 'Agencies' },
  software_dev_agency: { label: 'Software Dev Agency', group: 'Agencies' },
  saas_subscription: { label: 'SaaS & Subscriptions', group: 'Products' },
  ai_product_startup: { label: 'AI Product & Startup', group: 'Products' },
  digital_products: { label: 'Digital Products & Courses', group: 'Products' },
  affiliate_marketing: { label: 'Affiliate Marketing', group: 'Distribution' },
  ecommerce: { label: 'E-Commerce & Selling', group: 'Commerce' },
  content_media: { label: 'Content & Audience Asset', group: 'Distribution' },
  investing_education: { label: 'Investing Education', group: 'Wealth' },
};

export interface MoneyTrackBlueprint {
  id: string;
  order: number;
  title: string;
  subtitle: string;
  domainTag: string;
  competencyIds: string[];
}

export interface MoneyCompetencyBlueprint {
  id: string;
  trackId: string;
  title: string;
  outcomeSummary: string;
}

export interface MoneyExerciseBlueprint {
  id: string;
  lessonId: string;
  kind: MoneyExerciseKind;
  prompt: string;
  options: string[];
  correctOptionIndex?: number;
  expectedNumericValue?: number;
  numericTolerance?: number;
  rubricHint: string;
  explanation: string;
}

export interface MoneyLessonBlueprint {
  id: string;
  trackId: string;
  order: number;
  title: string;
  estimatedMinutes: number;
  coreConcept: string;
  practicalAction: string;
  honestCaveat: string;
  recallPrompt: string;
  recallAnswer: string;
  competencyId: string;
  exercise: MoneyExerciseBlueprint;
}

export interface MoneyBusinessModelPlaybook {
  kind: MoneyVentureModelKind;
  title: string;
  tagline: string;
  capitalProfile: string;
  timeToFirstSignal: string;
  prerequisites: string[];
  validationSteps: string[];
  unitEconomicsFocus: string[];
  commonRisks: string[];
  honestCaveat: string;
}

export interface MoneyProgrammeMilestoneBlueprint {
  id: string;
  code: string;
  windowLabel: string;
  title: string;
  objective: string;
  verifiableDeliverable: string;
  suggestedMinutes: number;
}

export interface MoneyProgrammeBlueprint {
  id: string;
  title: string;
  durationLabel: string;
  summary: string;
  isConfigurableStartingPath: boolean;
  recommendedModels: MoneyVentureModelKind[];
  honestOutcomeNote: string;
  milestones: MoneyProgrammeMilestoneBlueprint[];
}

export interface MoneyBiasCheckItem {
  id: string;
  label: string;
  warningSign: string;
  counterQuestion: string;
}

export const MONEY_TRACKS: MoneyTrackBlueprint[] = [
  {
    id: 'trk_awareness',
    order: 1,
    title: 'Financial Awareness & Mindset',
    subtitle: 'Money scripts, honesty with numbers, and separating self-worth from net worth.',
    domainTag: 'awareness',
    competencyIds: ['cmp_money_awareness', 'cmp_bias_check'],
  },
  {
    id: 'trk_literacy',
    order: 2,
    title: 'Foundational Economics & Literacy',
    subtitle: 'Inflation, compounding, opportunity cost, taxes, and real vs nominal value.',
    domainTag: 'literacy',
    competencyIds: ['cmp_econ_basics', 'cmp_cash_vs_networth'],
  },
  {
    id: 'trk_cashflow',
    order: 3,
    title: 'Cash Flow, Saving & Resilience',
    subtitle: 'Income vs expense reality, emergency runway, debt clarity, and personal/business separation.',
    domainTag: 'resilience',
    competencyIds: ['cmp_ledger_hygiene', 'cmp_runway_planning'],
  },
  {
    id: 'trk_earning',
    order: 4,
    title: 'Earning Skills & Income Paths',
    subtitle: 'Skill-to-income progression across employment, freelancing, agencies, and products.',
    domainTag: 'earning',
    competencyIds: ['cmp_offer_clarity'],
  },
  {
    id: 'trk_distribution',
    order: 5,
    title: 'Sales, Marketing & Audience Assets',
    subtitle: 'Customer research, ethical outreach, positioning, and content as a compounding asset.',
    domainTag: 'distribution',
    competencyIds: ['cmp_customer_discovery', 'cmp_distribution_habits'],
  },
  {
    id: 'trk_business',
    order: 6,
    title: 'Validation, Pricing & Operations',
    subtitle: 'Evidence-based validation, unit economics, SOPs, delegation, and WIP focus guardrails.',
    domainTag: 'business',
    competencyIds: ['cmp_unit_economics', 'cmp_ops_wip'],
  },
  {
    id: 'trk_wealth',
    order: 7,
    title: 'Investing Education & Long-Term Wealth',
    subtitle: 'Risk, diversification, liquidity, fees, and disciplined review (educational only).',
    domainTag: 'wealth',
    competencyIds: ['cmp_investing_basics'],
  },
];

export const MONEY_COMPETENCIES: MoneyCompetencyBlueprint[] = [
  { id: 'cmp_money_awareness', trackId: 'trk_awareness', title: 'Money Self-Awareness', outcomeSummary: 'State actual cash, obligations, and emotional triggers without avoidance.' },
  { id: 'cmp_bias_check', trackId: 'trk_awareness', title: 'Bias & Decision Hygiene', outcomeSummary: 'Pause before high-stakes spending or venture bets using a written checklist.' },
  { id: 'cmp_econ_basics', trackId: 'trk_literacy', title: 'Core Economic Reasoning', outcomeSummary: 'Account for inflation, opportunity cost, and compounding in decisions.' },
  { id: 'cmp_cash_vs_networth', trackId: 'trk_literacy', title: 'Accounting Distinctions', outcomeSummary: 'Separate revenue vs profit, received vs expected, and cash vs net worth.' },
  { id: 'cmp_ledger_hygiene', trackId: 'trk_cashflow', title: 'Personal/Business Separation', outcomeSummary: 'Record personal and business entries cleanly in the right currency.' },
  { id: 'cmp_runway_planning', trackId: 'trk_cashflow', title: 'Emergency Runway Design', outcomeSummary: 'Calculate real essential burn and plan resilient savings targets.' },
  { id: 'cmp_offer_clarity', trackId: 'trk_earning', title: 'Scoped Offer Design', outcomeSummary: 'Turn a demonstrable skill into a clear deliverable, timeline, and revision limit.' },
  { id: 'cmp_customer_discovery', trackId: 'trk_distribution', title: 'Customer Research', outcomeSummary: 'Gather real buyer pain signals before building large deliverables.' },
  { id: 'cmp_distribution_habits', trackId: 'trk_distribution', title: 'Distribution & Content', outcomeSummary: 'Maintain consistent outreach or content loops tied to real feedback.' },
  { id: 'cmp_unit_economics', trackId: 'trk_business', title: 'Unit Economics & Pricing', outcomeSummary: 'Compute gross margin, contribution margin, CAC, LTV, and break-even safely.' },
  { id: 'cmp_ops_wip', trackId: 'trk_business', title: 'Systems & Portfolio Focus', outcomeSummary: 'Document repeatable SOPs and cap active ventures to prevent overextension.' },
  { id: 'cmp_investing_basics', trackId: 'trk_wealth', title: 'Wealth & Risk Literacy', outcomeSummary: 'Explain diversification, fees, horizon, and liquidity without chasing hype.' },
];

export const MONEY_LESSONS: MoneyLessonBlueprint[] = [
  {
    id: 'ml_awareness_01',
    trackId: 'trk_awareness',
    order: 1,
    title: 'Baseline Reality Before Optimization',
    estimatedMinutes: 8,
    coreConcept: 'Avoidance amplifies financial stress. Knowing exact balances, recurring bills, and owed money turns vague anxiety into concrete facts you can act on calmly.',
    practicalAction: 'List your active accounts and top 3 recurring essential bills in the Ledger tab without judging past choices.',
    honestCaveat: 'Tracking alone does not raise income, but flying blind guarantees avoidable mistakes.',
    recallPrompt: 'What is the first step before choosing any budgeting or earning strategy?',
    recallAnswer: 'Record an honest current baseline of liquid cash, liabilities, and essential monthly obligations.',
    competencyId: 'cmp_money_awareness',
    exercise: {
      id: 'ex_aw_01',
      lessonId: 'ml_awareness_01',
      kind: 'multiple_choice',
      prompt: 'Which action most effectively reduces financial avoidance at the start?',
      options: [
        'Wait until income increases before checking balances',
        'Record exact cash, liabilities, and essential monthly bills once without self-blame',
        'Open three new side-hustles immediately',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Clear facts reduce uncertainty and reveal real constraints before you allocate time or money.',
    },
  },
  {
    id: 'ml_awareness_02',
    trackId: 'trk_awareness',
    order: 2,
    title: 'Emotional Triggers & Sunk-Cost Discipline',
    estimatedMinutes: 7,
    coreConcept: 'Impulse spending and sticking with failing bets often come from status pressure, exhaustion, or sunk-cost fallacy rather than forward-looking value.',
    practicalAction: 'Add a 48-hour pause rule for any non-essential expense or tool subscription above a threshold you choose.',
    honestCaveat: 'Writing down rules helps most when you review them while rested, not mid-stress.',
    recallPrompt: 'How should past money already spent influence a decision today?',
    recallAnswer: 'It should not — only future expected cost, effort, and benefit matter (ignore sunk costs).',
    competencyId: 'cmp_bias_check',
    exercise: {
      id: 'ex_aw_02',
      lessonId: 'ml_awareness_02',
      kind: 'decision_check',
      prompt: "You spent ৳8,000 on a course/tool that clearly doesn't fit your goal. What is the rational decision?",
      options: [
        "Spend 40 more hours solely to 'get your money back'",
        'Evaluate strictly whether future time/money spent yields worthwhile value now',
        'Buy a second pricier bundle to force motivation',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Already-spent money is irrecoverable; protecting your future hours and capital is the real win.',
    },
  },
  {
    id: 'ml_awareness_03',
    trackId: 'trk_awareness',
    order: 3,
    title: 'Scarcity vs Sustainable Decision Horizon',
    estimatedMinutes: 8,
    coreConcept: 'Extreme urgency pushes people toward high-fee debt, scams, or spreading effort across five ventures at once. Building a small cash cushion restores decision quality.',
    practicalAction: 'Complete the Financial Self-Assessment in Plan & Tools and write one calm money boundary.',
    honestCaveat: 'Mindset shifts work best alongside concrete cash-flow and skill actions.',
    recallPrompt: 'Why does a small buffer improve earning decisions?',
    recallAnswer: 'It reduces desperation, making it easier to decline bad-fit offers, scams, or unsustainable debt.',
    competencyId: 'cmp_money_awareness',
    exercise: {
      id: 'ex_aw_03',
      lessonId: 'ml_awareness_03',
      kind: 'reflection',
      prompt: 'Write one money decision you rushed in the past and the pause rule you would apply next time (min 20 characters).',
      options: [],
      rubricHint: 'Name the trigger (e.g., urgency, FOMO, exhaustion) and a concrete wait/check rule.',
      explanation: 'Naming triggers ahead of time improves real-world impulse control.',
    },
  },
  {
    id: 'ml_lit_01',
    trackId: 'trk_literacy',
    order: 1,
    title: 'Opportunity Cost & Time ROI',
    estimatedMinutes: 7,
    coreConcept: 'Every hour spent learning a low-leverage tactic or managing an extra venture has an invisible cost: the best alternative use of that hour.',
    practicalAction: 'Pick the single highest-evidence earning skill you can practise this month and name what you are temporarily pausing.',
    honestCaveat: 'Not everything has to be monetized; rest and relationships have intrinsic value beyond cash ROI.',
    recallPrompt: 'What is opportunity cost?',
    recallAnswer: 'The value of the next-best alternative you give up when choosing one option.',
    competencyId: 'cmp_econ_basics',
    exercise: {
      id: 'ex_lit_01',
      lessonId: 'ml_lit_01',
      kind: 'multiple_choice',
      prompt: "A 'free' strategy takes 25 hours/week with weak demand evidence. Why is it NOT truly free?",
      options: [
        'Software fees always show up later',
        'Its opportunity cost is the 25 hours/week unavailable for stronger skills, rest, or sales',
        'Free tools are legally restricted',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Time and focused attention are scarce capital — especially early on.',
    },
  },
  {
    id: 'ml_lit_02',
    trackId: 'trk_literacy',
    order: 2,
    title: 'Inflation, Purchasing Power & Real Value',
    estimatedMinutes: 8,
    coreConcept: 'Nominal currency balances can stay flat while purchasing power falls. Comparing income, pricing, and savings over time requires keeping inflation and currency differences in mind.',
    practicalAction: 'Review your primary currency (e.g. BDT) separately from any foreign-currency income (e.g. USD) — never blend balances blindly.',
    honestCaveat: 'Short-term emergency cash prioritizes safety and liquidity over beating inflation.',
    recallPrompt: 'What is the difference between nominal value and real value?',
    recallAnswer: 'Nominal is the face currency amount; real adjusts for inflation/purchasing power.',
    competencyId: 'cmp_econ_basics',
    exercise: {
      id: 'ex_lit_02',
      lessonId: 'ml_lit_02',
      kind: 'multiple_choice',
      prompt: 'If your nominal income rises 3% while inflation is 8%, what happened to real purchasing power?',
      options: [
        'It increased by 5%',
        'It stayed unchanged',
        'It declined because prices rose faster than income',
      ],
      correctOptionIndex: 2,
      rubricHint: '',
      explanation: 'When price growth exceeds income growth, the same unit of work buys fewer real goods.',
    },
  },
  {
    id: 'ml_lit_03',
    trackId: 'trk_literacy',
    order: 3,
    title: 'Revenue vs Profit & Cash vs Net Worth',
    estimatedMinutes: 9,
    coreConcept: 'Invoiced sales are not cash in hand. Gross revenue is not profit. Liquid cash is not net worth (assets minus liabilities). Mixing these causes painful surprises.',
    practicalAction: "Record expected/invoiced items with status 'Expected' or 'Invoiced', and only count 'Received' money as cash.",
    honestCaveat: 'Keep tax set-asides separate mentally and in your ledger so gross receipts never look wholly spendable.',
    recallPrompt: 'Name three pairs you should never treat as identical in a ledger.',
    recallAnswer: 'Received vs expected revenue, gross revenue vs net profit, and liquid cash vs net worth.',
    competencyId: 'cmp_cash_vs_networth',
    exercise: {
      id: 'ex_lit_03',
      lessonId: 'ml_lit_03',
      kind: 'unit_economics_calc',
      prompt: 'A project invoices ৳50,000 (not yet paid). Direct costs paid so far are ৳12,000. How much NET CASH profit has been received so far?',
      options: [],
      expectedNumericValue: -12000,
      numericTolerance: 1,
      rubricHint: 'Only count cash actually received minus cash actually paid (enter negative number if outflow exceeds received).',
      explanation: 'Unpaid invoices are receivables, not spendable cash. Until payment clears, cash profit is -৳12,000.',
    },
  },
  {
    id: 'ml_cash_01',
    trackId: 'trk_cashflow',
    order: 1,
    title: 'Separating Personal & Business Money',
    estimatedMinutes: 7,
    coreConcept: 'Mixing household spending and business expenses destroys profit visibility. Use explicit Owner Draws (business to personal) and Owner Contributions (personal to business).',
    practicalAction: 'Tag every ledger entry as Personal or Business, and record transfers between them as Owner Draw or Owner Deposit.',
    honestCaveat: 'Even solo freelancers benefit from separate tracking before opening a dedicated bank account.',
    recallPrompt: 'Why is an owner draw NOT a business operating expense?',
    recallAnswer: 'Because it moves equity/cash to the owner rather than measuring the cost of delivering the product or service.',
    competencyId: 'cmp_ledger_hygiene',
    exercise: {
      id: 'ex_cf_01',
      lessonId: 'ml_cash_01',
      kind: 'multiple_choice',
      prompt: 'You transfer ৳10,000 from your personal bank into your venture to pay software hosting. How should it be classified?',
      options: [
        'As business sales revenue',
        'As an Owner Deposit / Contribution (not sales revenue)',
        'Ignore it so profit looks higher',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Counting your own deposit as revenue creates false profitability.',
    },
  },
  {
    id: 'ml_cash_02',
    trackId: 'trk_cashflow',
    order: 2,
    title: 'Emergency Runway & Essential Burn',
    estimatedMinutes: 8,
    coreConcept: 'Emergency runway = Liquid cash reserves ÷ Monthly essential expenses (housing, food, utilities, minimum debt). Target depends on income volatility and dependents.',
    practicalAction: 'Set your monthly essential expense baseline in Plan & Tools and inspect your current runway months.',
    honestCaveat: 'Higher-risk entrepreneurship requires a larger buffer than salaried employment.',
    recallPrompt: 'Which expenses belong in the emergency runway denominator?',
    recallAnswer: 'Non-discretionary essentials needed to survive and keep earning (housing, food, core bills, minimum debt payments).',
    competencyId: 'cmp_runway_planning',
    exercise: {
      id: 'ex_cf_02',
      lessonId: 'ml_cash_02',
      kind: 'unit_economics_calc',
      prompt: 'With ৳120,000 liquid cash and ৳30,000/month essential burn, how many months of runway do you have?',
      options: [],
      expectedNumericValue: 4,
      numericTolerance: 0.05,
      rubricHint: 'Liquid cash divided by essential monthly expenses.',
      explanation: '120,000 / 30,000 = 4 months of essential runway.',
    },
  },
  {
    id: 'ml_cash_03',
    trackId: 'trk_cashflow',
    order: 3,
    title: 'Multi-Currency Hygiene Without Silent Blending',
    estimatedMinutes: 7,
    coreConcept: 'Earning in USD while living in BDT creates exchange-rate drift, transfer fees, and tax reporting needs. Always store transactions in their native currency.',
    practicalAction: 'Record international income in its actual currency (e.g. USD) and only add a dated reference FX rate if you want an approximate display note.',
    honestCaveat: 'Reference FX rates entered manually are estimates only — never official bank settlement amounts.',
    recallPrompt: 'Why should BDT and USD transactions stay separate in core totals?',
    recallAnswer: 'Adding raw numbers across currencies corrupts totals and hides FX volatility and fees.',
    competencyId: 'cmp_ledger_hygiene',
    exercise: {
      id: 'ex_cf_03',
      lessonId: 'ml_cash_03',
      kind: 'multiple_choice',
      prompt: 'Which is the cleanest way to track earning $200 USD while spending ৳15,000 BDT?',
      options: [
        'Display 15,200 as a single combined total',
        'Store each transaction in its native currency and view per-currency totals separately',
        'Guess an exchange rate once a year and overwrite past records',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Preserving original currency ensures accurate reconciliation and honest historical records.',
    },
  },
  {
    id: 'ml_earn_01',
    trackId: 'trk_earning',
    order: 1,
    title: 'Skill-to-Income Ladder',
    estimatedMinutes: 8,
    coreConcept: 'Reliable income rarely starts with passive products. Most durable paths move: usable skill -> proof/portfolio -> scoped paid offer -> repeatable delivery -> systems/products.',
    practicalAction: 'Open the Models tab and compare two paths: one near-term cash-flow skill and one longer-term asset model.',
    honestCaveat: 'Skipping straight to automation or products without understanding buyer problems usually wastes months.',
    recallPrompt: 'What usually bridges the gap between learning a skill and earning from it?',
    recallAnswer: 'Demonstrable proof (samples/outcomes) packaged into a clearly scoped offer that solves a buyer problem.',
    competencyId: 'cmp_offer_clarity',
    exercise: {
      id: 'ex_ea_01',
      lessonId: 'ml_earn_01',
      kind: 'multiple_choice',
      prompt: 'When starting from zero revenue, what gives the fastest honest market feedback?',
      options: [
        'Building a 6-month platform in private before speaking to anyone',
        'Showing proof-of-work samples and offering a tightly scoped pilot to a specific group',
        'Designing a logo and registering three domains',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Small, clear offers test real willingness to pay with minimal upfront risk.',
    },
  },
  {
    id: 'ml_earn_02',
    trackId: 'trk_earning',
    order: 2,
    title: 'Services vs Agencies vs Products',
    estimatedMinutes: 9,
    coreConcept: 'Services trade time for faster feedback and low capital. Agencies add team/SOP leverage plus management overhead. Products (SaaS, digital, AI apps) scale distribution but demand heavier validation and maintenance.',
    practicalAction: 'Evaluate one model inside Models and write its biggest risk before creating a venture.',
    honestCaveat: 'Employment remains a valid, often lower-stress wealth-building base alongside careful skill compounding.',
    recallPrompt: 'Which income model typically requires the lowest upfront cash and gives the fastest customer signal?',
    recallAnswer: 'Focused freelancing or scoped service work (solving one clear problem for real buyers).',
    competencyId: 'cmp_offer_clarity',
    exercise: {
      id: 'ex_ea_02',
      lessonId: 'ml_earn_02',
      kind: 'decision_check',
      prompt: 'You have 10 hours/week and very low cash savings. Which venture profile usually fits best first?',
      options: [
        'Inventory-heavy e-commerce with large upfront stock orders',
        'One narrowly scoped service or skill-building offer with low upfront cost',
        'Running three simultaneous agencies',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Matching capital/time constraints prevents burnout and preserves runway.',
    },
  },
  {
    id: 'ml_earn_03',
    trackId: 'trk_earning',
    order: 3,
    title: 'Designing a Clear Offer Scope',
    estimatedMinutes: 8,
    coreConcept: 'Good offers state who it is for, exact deliverables, turnaround window, revision limit, price, and what is explicitly excluded.',
    practicalAction: 'Create one scoped Offer under Ventures (deliverables, turnaround days, revision cap, price).',
    honestCaveat: 'Clear boundaries protect quality and margin without promising outcomes outside your control.',
    recallPrompt: 'Which four items prevent most scope creep in service delivery?',
    recallAnswer: 'Exact deliverables, turnaround time, revision limit, and explicit exclusions.',
    competencyId: 'cmp_offer_clarity',
    exercise: {
      id: 'ex_ea_03',
      lessonId: 'ml_earn_03',
      kind: 'reflection',
      prompt: 'Draft a 1-sentence scoped offer: who it helps, exact deliverable, turnaround, and revision cap (min 20 chars).',
      options: [],
      rubricHint: "Example: '4 short-form vertical edits for solo educators, 48h turnaround per draft, max 2 revisions.'",
      explanation: 'Specificity lets buyers evaluate fit quickly and protects your hours.',
    },
  },
  {
    id: 'ml_dist_01',
    trackId: 'trk_distribution',
    order: 1,
    title: 'Customer Research Over Guessing',
    estimatedMinutes: 8,
    coreConcept: 'Real demand appears in what buyers already spend time or money trying to fix — not polite compliments from friends.',
    practicalAction: 'Talk to or inspect 10 real target prospects and note recurring bottlenecks verbatim.',
    honestCaveat: "Interest ('cool idea!') is not demand; committed time, data sharing, or payment is.",
    recallPrompt: 'What distinguishes genuine demand evidence from polite feedback?',
    recallAnswer: 'Observable buyer effort — current spending, urgent pain, active workarounds, or a paid test.',
    competencyId: 'cmp_customer_discovery',
    exercise: {
      id: 'ex_di_01',
      lessonId: 'ml_dist_01',
      kind: 'multiple_choice',
      prompt: 'Which signal counts as the strongest validation evidence?',
      options: [
        'Five friends say they like the concept',
        'A post gets 100 likes with zero replies',
        'A target buyer agrees to a concrete paid pilot or shares real workflow pain/data',
      ],
      correctOptionIndex: 2,
      rubricHint: '',
      explanation: 'Commitment of money, data, or real workflow time outweighs casual praise.',
    },
  },
  {
    id: 'ml_dist_02',
    trackId: 'trk_distribution',
    order: 2,
    title: 'Ethical Outreach & Pipeline Consistency',
    estimatedMinutes: 8,
    coreConcept: 'Short, relevant, respectful outreach focused on a specific observation beats mass spam. Track stages calmly (Discovered -> Contacted -> Replied -> Call -> Proposal -> Won/Lost).',
    practicalAction: 'Log 3–5 real leads inside Ventures with clear next follow-up dates and zero spam.',
    honestCaveat: 'Low reply rates early on are normal learning data — refine targeting, proof, and clarity rather than sending louder messages.',
    recallPrompt: 'What makes an outreach message worth replying to?',
    recallAnswer: 'Clear relevance to the recipient, concise proof of competence, and a low-friction next step.',
    competencyId: 'cmp_distribution_habits',
    exercise: {
      id: 'ex_di_02',
      lessonId: 'ml_dist_02',
      kind: 'multiple_choice',
      prompt: 'After sending 20 outreach notes with zero replies, what is the healthiest next step?',
      options: [
        'Send 500 identical messages immediately',
        'Review target fit, hook clarity, proof samples, and adjust one variable in the next batch',
        'Assume the skill itself can never work',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Small measured iterations improve conversion without burning your reputation.',
    },
  },
  {
    id: 'ml_dist_03',
    trackId: 'trk_distribution',
    order: 3,
    title: 'Content as a Compounding Business Asset',
    estimatedMinutes: 8,
    coreConcept: 'Educational, process-driven, or case-study content builds trust before a sales call. It works best when tied to a clear audience problem and production workflow.',
    practicalAction: 'Add 3 ideas into the Content Pipeline in Ventures moving from Idea -> Script -> Edit -> Published -> Retro.',
    honestCaveat: 'Audience building compounds slowly; pair it with direct conversations if near-term income matters.',
    recallPrompt: 'Why does pairing content with direct outreach help beginners?',
    recallAnswer: 'Content builds credibility and warm proof over time while direct outreach produces faster feedback.',
    competencyId: 'cmp_distribution_habits',
    exercise: {
      id: 'ex_di_03',
      lessonId: 'ml_dist_03',
      kind: 'reflection',
      prompt: 'Name one repeatable content format that shows your work or solves a specific buyer question (min 20 chars).',
      options: [],
      rubricHint: 'Include audience, format (short breakdown/demo), and what trust signal it proves.',
      explanation: 'Useful proof-of-work content attracts better-fit inquiries.',
    },
  },
  {
    id: 'ml_biz_01',
    trackId: 'trk_business',
    order: 1,
    title: 'Unit Economics: Margin, CAC, LTV & Break-Even',
    estimatedMinutes: 10,
    coreConcept: 'A business grows cleanly only when contribution margin (price minus variable delivery cost) covers fixed overhead and customer acquisition cost (CAC) within a sustainable payback window.',
    practicalAction: 'Test your offer numbers in the Unit Economics Calculator inside Plan & Tools.',
    honestCaveat: 'Revenue growth with negative unit economics accelerates losses.',
    recallPrompt: 'How is contribution margin per unit calculated?',
    recallAnswer: 'Price per unit minus variable cost per unit.',
    competencyId: 'cmp_unit_economics',
    exercise: {
      id: 'ex_bz_01',
      lessonId: 'ml_biz_01',
      kind: 'unit_economics_calc',
      prompt: 'Price is ৳10,000, variable cost is ৳4,000, and monthly fixed cost is ৳30,000. How many units/clients are needed to break even?',
      options: [],
      expectedNumericValue: 5,
      numericTolerance: 0.05,
      rubricHint: 'Break-even = Fixed Costs / (Price - Variable Cost).',
      explanation: 'Contribution margin = 6,000. 30,000 / 6,000 = 5 clients to break even.',
    },
  },
  {
    id: 'ml_biz_02',
    trackId: 'trk_business',
    order: 2,
    title: 'SOPs, Automation & Smart Delegation',
    estimatedMinutes: 8,
    coreConcept: 'Document a process only after doing it well manually. SOPs (checklists, templates, QA steps) cut errors before you automate or delegate.',
    practicalAction: 'Write a 3-step delivery SOP note inside one Active or Validating venture.',
    honestCaveat: 'Automating a broken or unvalidated workflow only scales confusion.',
    recallPrompt: 'In what order should you scale a repeatable task?',
    recallAnswer: 'Do it reliably -> document checklist/SOP -> simplify -> automate or delegate.',
    competencyId: 'cmp_ops_wip',
    exercise: {
      id: 'ex_bz_02',
      lessonId: 'ml_biz_02',
      kind: 'multiple_choice',
      prompt: 'When should you delegate or heavily automate a client workflow?',
      options: [
        'Before your first client, so it looks impressive',
        'After completing it manually enough times to document clear quality criteria',
        'Whenever a task feels boring',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Clear QA standards make automation and delegation predictable instead of chaotic.',
    },
  },
  {
    id: 'ml_biz_03',
    trackId: 'trk_business',
    order: 3,
    title: 'Multi-Business Portfolio & WIP Guardrails',
    estimatedMinutes: 8,
    coreConcept: 'Managing multiple ventures early causes constant context switching. Capping active ventures (default: max 2) lets you compound one cash-flow engine before layering another.',
    practicalAction: 'Review your Ventures portfolio; keep exploratory ideas in Evaluating/Validating rather than Active.',
    honestCaveat: 'Diversifying income streams makes sense once systems exist — not before finding traction in one.',
    recallPrompt: 'Why does Cairn cap concurrent Active ventures by default?',
    recallAnswer: 'To protect focused execution and prevent premature overextension across unfinished projects.',
    competencyId: 'cmp_ops_wip',
    exercise: {
      id: 'ex_bz_03',
      lessonId: 'ml_biz_03',
      kind: 'decision_check',
      prompt: 'You already have 2 active ventures not yet systemized, and spot a shiny new AI idea. What is best?',
      options: [
        'Split your hours three ways immediately',
        'Park the new idea as Evaluating with a brief scorecard until a slot opens or one is paused',
        'Abandon both current ventures without a retro',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Capturing ideas without activating them protects both creativity and momentum.',
    },
  },
  {
    id: 'ml_wealth_01',
    trackId: 'trk_wealth',
    order: 1,
    title: 'Foundations: Time Horizon, Liquidity & Risk',
    estimatedMinutes: 9,
    coreConcept: 'Money needed in under 1–3 years prioritizes safety and liquidity. Longer horizons can accept more volatility in exchange for potential growth — always weighing risk tolerance and real fees. (Educational only, not advice.)',
    practicalAction: 'Separate short-term emergency savings goals from long-term education notes.',
    honestCaveat: 'No return is guaranteed; past performance never guarantees future results. Consult qualified licensed professionals for personal investment decisions.',
    recallPrompt: 'Why should emergency money generally NOT be tied to volatile assets?',
    recallAnswer: 'Market drawdowns often coincide with emergencies, forcing sales at a loss when cash is needed.',
    competencyId: 'cmp_investing_basics',
    exercise: {
      id: 'ex_wl_01',
      lessonId: 'ml_wealth_01',
      kind: 'multiple_choice',
      prompt: 'Which principle matters most when deciding where short-term emergency money belongs?',
      options: [
        'Chasing the highest advertised return',
        'Safety of principal and reliable liquidity when needed',
        'Concentrating in one trending asset',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Emergency reserves exist to absorb shocks calmly — not to maximize yield.',
    },
  },
  {
    id: 'ml_wealth_02',
    trackId: 'trk_wealth',
    order: 2,
    title: 'Diversification, Fees & Concentration Risk',
    estimatedMinutes: 8,
    coreConcept: 'Diversification spreads exposure across uncorrelated risks rather than betting everything on one employer, currency, asset, or business. Recurring fees compound negatively over decades.',
    practicalAction: 'Check one recurring fee or concentration risk in your personal or business setup.',
    honestCaveat: 'Diversification reduces single-point catastrophe risk; it does not eliminate market losses.',
    recallPrompt: 'Why do seemingly small percentage fees matter greatly over 15–20 years?',
    recallAnswer: 'They compound every year on the full balance, consuming a substantial share of long-term outcomes.',
    competencyId: 'cmp_investing_basics',
    exercise: {
      id: 'ex_wl_02',
      lessonId: 'ml_wealth_02',
      kind: 'multiple_choice',
      prompt: 'What is the primary goal of diversification?',
      options: [
        'Guarantee zero losses in every year',
        'Reduce reliance on any single point of failure across assets or income',
        'Eliminate the need to understand what you own',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'Broad diversification cushions severe idiosyncratic setbacks.',
    },
  },
  {
    id: 'ml_wealth_03',
    trackId: 'trk_wealth',
    order: 3,
    title: 'Spotting Scams, Guarantees & Hype',
    estimatedMinutes: 7,
    coreConcept: "Any scheme promising guaranteed high returns, zero risk, urgent 'secret' access, or recruitment payouts is a major red flag. Wealth compounds through durable earning, saving, and risk-aware allocation.",
    practicalAction: 'Check every warning sign in the Behavioural Bias Checklist inside Plan & Tools.',
    honestCaveat: 'If something sounds effortless and urgent at the same time, verify independently or walk away.',
    recallPrompt: 'What combination is the clearest warning sign of a financial scam?',
    recallAnswer: 'Guaranteed high returns paired with low/no risk and urgency to act immediately.',
    competencyId: 'cmp_investing_basics',
    exercise: {
      id: 'ex_wl_03',
      lessonId: 'ml_wealth_03',
      kind: 'decision_check',
      prompt: "A pitch guarantees '30% monthly profit, zero risk, spots closing tonight'. Best response?",
      options: [
        'Test with a small loan just in case',
        'Walk away immediately — high guaranteed returns with zero risk are a classic red flag',
        'Invite friends to verify',
      ],
      correctOptionIndex: 1,
      rubricHint: '',
      explanation: 'No legitimate investment guarantees high short-term returns without meaningful risk.',
    },
  },
];

export const MONEY_BUSINESS_MODEL_PLAYBOOKS: MoneyBusinessModelPlaybook[] = [
  {
    kind: 'employment_career',
    title: 'Employment & Career Growth',
    tagline: 'Strong stable cash-flow base while building high-value skills and savings.',
    capitalProfile: 'Very Low',
    timeToFirstSignal: 'Depends on hiring market & readiness',
    prerequisites: ['Role-aligned portfolio or track record', 'Clear communication & interview prep', 'Targeted applications'],
    validationSteps: ['Audit 10 live job specs for recurring skills', 'Ship 2 relevant work samples', 'Track applications & feedback rates'],
    unitEconomicsFocus: ['Net take-home pay vs commuting/time cost', 'Savings rate %', 'Skill compounding per year'],
    commonRisks: ['Single-employer concentration', 'Lifestyle inflation erasing raises'],
    honestCaveat: 'A solid job often provides better risk-adjusted stability than premature entrepreneurship.',
  },
  {
    kind: 'freelancing_services',
    title: 'Freelancing & Skill Services',
    tagline: 'Direct skill-to-income path (e.g., short-form editing, design, writing, dev).',
    capitalProfile: 'Very Low',
    timeToFirstSignal: 'Often fastest honest feedback cycle',
    prerequisites: ['One concrete marketable skill', '3–5 quality samples', 'Scoped offer with revision limit'],
    validationSteps: ['Publish/send focused portfolio pieces', 'Reach out to specific relevant buyers', 'Deliver a small paid pilot cleanly'],
    unitEconomicsFocus: ['Effective hourly rate', 'Revision hours vs fee', 'Client retention / repeat rate'],
    commonRisks: ['Scope creep', 'Feast-or-famine pipeline', 'Trading all hours with no systems'],
    honestCaveat: 'Early client acquisition commonly requires sustained outreach and iteration with zero guaranteed timelines.',
  },
  {
    kind: 'ai_automation_agency',
    title: 'AI Automation Agency',
    tagline: 'Designing reliable workflow automations (intake, ops, support, content) for businesses.',
    capitalProfile: 'Low–Moderate',
    timeToFirstSignal: 'Requires proven workflow reliability first',
    prerequisites: ['API/no-code/scripting fundamentals', 'Error-handling & privacy awareness', 'Working demo workflow'],
    validationSteps: ['Map a real repetitive bottleneck in 1 niche', 'Build a safe sandbox prototype', 'Pitch measurable time-saved pilot'],
    unitEconomicsFocus: ['Setup fee + maintenance margin', 'API/tool pass-through cost', 'Support hours per client'],
    commonRisks: ['Brittle automations breaking silently', 'Data/privacy exposure', 'Overpromising AI accuracy'],
    honestCaveat: 'Businesses pay for reliable business outcomes and maintenance — not hype demos.',
  },
  {
    kind: 'software_dev_agency',
    title: 'Software Development Agency',
    tagline: 'Custom web, mobile, or internal tool delivery for clients.',
    capitalProfile: 'Low–Moderate',
    timeToFirstSignal: 'Portfolio/network dependent',
    prerequisites: ['Solid engineering & QA discipline', 'Clear scoping & milestone contracts', 'Deployment/handoff checklists'],
    validationSteps: ['Specialize in 1 stack or problem domain', 'Build 1–2 deployed case studies', 'Quote fixed-milestone discovery first'],
    unitEconomicsFocus: ['Utilization rate', 'Gross margin after contractor cost', 'Rework / bug-fix drag'],
    commonRisks: ['Fixed-price underestimation', 'Late payments / scope drift', 'Founder bottleneck on sales + code'],
    honestCaveat: 'Under-scoping fixed bids is the fastest way a dev agency loses money while working full time.',
  },
  {
    kind: 'saas_subscription',
    title: 'SaaS & Subscription Businesses',
    tagline: 'Recurring software solving an ongoing workflow pain.',
    capitalProfile: 'Moderate (mostly time + hosting)',
    timeToFirstSignal: 'Slow to build, compounds with retention',
    prerequisites: ['Verified recurring problem', 'Ability to ship & support software', 'Distribution channel'],
    validationSteps: ['Interview target users on current workarounds', 'Test landing/waitlist or manual concierge MVP', 'Measure repeat usage & churn'],
    unitEconomicsFocus: ['MRR vs churn', 'CAC payback period', 'LTV:CAC ratio & gross margin'],
    commonRisks: ['Building months with zero distribution', 'High churn', 'Ongoing bug/security burden'],
    honestCaveat: 'Most SaaS projects stall on distribution and retention, not code.',
  },
  {
    kind: 'ai_product_startup',
    title: 'AI-Powered Products & Startups',
    tagline: 'Focused product embedding AI into a concrete user workflow.',
    capitalProfile: 'Moderate–High (compute/API costs)',
    timeToFirstSignal: 'Validation-heavy',
    prerequisites: ['Clear domain edge or workflow insight', 'Eval/reliability testing', 'Cost-per-request budget'],
    validationSteps: ['Prototype core workflow with real users', 'Measure API token cost per active user', 'Verify users prefer it over raw general tools'],
    unitEconomicsFocus: ['Inference cost per task', 'Gross margin after compute', 'Retention beyond initial novelty'],
    commonRisks: ['Thin wrapper easily copied', 'Unpredictable API costs', 'Hallucination/trust issues'],
    honestCaveat: 'Novelty fades fast — solve a real recurring problem with trustworthy UX.',
  },
  {
    kind: 'digital_products',
    title: 'Digital Products, Templates & Courses',
    tagline: 'Packaged guides, templates, Notion/spreadsheet systems, or educational assets.',
    capitalProfile: 'Low',
    timeToFirstSignal: 'Distribution-dependent',
    prerequisites: ['Real solved problem or audience trust', 'Clear transformation promise', 'Simple checkout & support'],
    validationSteps: ['Pre-sell or test interest with a free sample', 'Observe repeat questions from your audience', 'Ship v1 lean and iterate from buyer notes'],
    unitEconomicsFocus: ['Conversion rate', 'Refund rate', 'Platform fees & audience acquisition time'],
    commonRisks: ['Zero organic traffic', 'High effort for tiny audience', 'Outdated material'],
    honestCaveat: 'Digital products rarely sell passively without an existing trust channel or ongoing marketing.',
  },
  {
    kind: 'affiliate_marketing',
    title: 'Affiliate Marketing',
    tagline: 'Earning disclosed referral commissions on tools or products you genuinely test.',
    capitalProfile: 'Low',
    timeToFirstSignal: 'Slow (SEO/content compounding)',
    prerequisites: ['Focused niche & comparison skill', 'Strict disclosure honesty', 'Reliable traffic source'],
    validationSteps: ['Create honest side-by-side comparisons', 'Track clicks and conversion honestly', 'Check program terms & payout minimums'],
    unitEconomicsFocus: ['Commission per click / EPC', 'Audience trust retention', 'Platform dependency risk'],
    commonRisks: ['Commission cuts overnight', 'Algorithm drops', 'Losing credibility by promoting weak items'],
    honestCaveat: 'Treat affiliate programs as an addition to a genuine media/review asset, not a shortcut.',
  },
  {
    kind: 'ecommerce',
    title: 'E-Commerce & Online Selling',
    tagline: 'Selling physical goods online (local or cross-border).',
    capitalProfile: 'Moderate–High (inventory/ads)',
    timeToFirstSignal: 'Depends on fulfillment & ads',
    prerequisites: ['Reliable supplier & QA check', 'Shipping/returns logistics', 'Cash buffer for inventory'],
    validationSteps: ['Calculate landed cost incl. shipping & returns', 'Run small batch test before bulk ordering', 'Track cash conversion cycle'],
    unitEconomicsFocus: ['COGS + shipping + returns + ad CPA', 'Inventory turnover', 'Contribution margin per order'],
    commonRisks: ['Dead inventory tying up cash', 'High return/COD rejection rates', 'Ad cost spikes'],
    honestCaveat: 'Profitable e-commerce is an operations and cash-cycle game; gross sales numbers can hide thin margins.',
  },
  {
    kind: 'content_media',
    title: 'Content Creation & Audience Asset',
    tagline: 'Consistent publishing that builds reputation, deal flow, and optionality.',
    capitalProfile: 'Low',
    timeToFirstSignal: 'Long horizon',
    prerequisites: ['Repeatable topic pillar', 'Sustainable production cadence', 'Clear call-to-action or learning goal'],
    validationSteps: ['Publish 20 consistent pieces before judging', 'Track retention/saves/meaningful replies', 'Connect to a skill, offer, or product'],
    unitEconomicsFocus: ['Hours per piece', 'Leads or opportunities generated', 'Audience trust over vanity views'],
    commonRisks: ['Burnout chasing algorithms', 'Views with no monetization fit', 'Comparison fatigue'],
    honestCaveat: 'Audience building compounds over quarters/years — keep it tied to real skill growth.',
  },
];

export const MONEY_PROGRAMMES: MoneyProgrammeBlueprint[] = [
  {
    id: 'prog_editing_90d',
    title: '90-Day Short-Form Editing Path (M0–M8)',
    durationLabel: '90 days · Configurable',
    summary: "One practical starting pathway inside Cairn's Money Pillar: learn short-form editing, build portfolio proof, test ethical outreach, and run an honest 90-day retro.",
    isConfigurableStartingPath: true,
    recommendedModels: ['freelancing_services', 'content_media'],
    honestOutcomeNote: 'Zero clients at Day 90 is valid data, not failure. The goal is real skill, shipped proof, measured outreach, and an honest next decision.',
    milestones: [
      { id: 'm0', code: 'M0', windowLabel: 'Days 1–5', title: 'Baseline, Tools & Constraints', objective: 'Confirm weekly hours, hardware, software, and cash buffer.', verifiableDeliverable: 'Written weekly hour cap + workspace ready + 30-day ledger started', suggestedMinutes: 30 },
      { id: 'm1', code: 'M1', windowLabel: 'Days 6–15', title: 'Core Editing Mechanics', objective: 'Practise cuts, pacing, audio leveling, clean captions, and hook timing.', verifiableDeliverable: '3 private practice edits completed using a QA checklist', suggestedMinutes: 60 },
      { id: 'm2', code: 'M2', windowLabel: 'Days 16–28', title: 'Niche & Style Teardowns', objective: 'Analyze what holds attention for 1 target creator/business group.', verifiableDeliverable: 'Notes from 10 short-form breakdowns + 1 clear style sheet', suggestedMinutes: 45 },
      { id: 'm3', code: 'M3', windowLabel: 'Days 29–42', title: 'Portfolio Proof Pack', objective: 'Turn skill practice into demonstrable, clean public samples.', verifiableDeliverable: '3–5 polished portfolio samples added to Portfolio tracker', suggestedMinutes: 90 },
      { id: 'm4', code: 'M4', windowLabel: 'Days 43–50', title: 'Scoped Offer & Pricing', objective: 'Package deliverables, turnaround time, revision cap, and fair floor price.', verifiableDeliverable: '1 saved Offer in Ventures + unit-economics time estimate', suggestedMinutes: 40 },
      { id: 'm5', code: 'M5', windowLabel: 'Days 51–65', title: 'Targeted Outreach Wave 1', objective: 'Send respectful, relevant sample-based outreach to well-fit prospects.', verifiableDeliverable: '20 tracked leads with honest reply/feedback notes', suggestedMinutes: 60 },
      { id: 'm6', code: 'M6', windowLabel: 'Days 66–75', title: 'Iterate & Outreach Wave 2', objective: 'Improve hook/offer/targeting using Wave 1 replies or silence.', verifiableDeliverable: '1 documented revision + 20 additional targeted leads', suggestedMinutes: 60 },
      { id: 'm7', code: 'M7', windowLabel: 'Days 76–85', title: 'Pilot Delivery or Spec Case Study', objective: 'Deliver a paid pilot cleanly or ship 2 deep spec case studies if no pilot yet.', verifiableDeliverable: 'Delivered milestone checklist OR 2 detailed case studies logged', suggestedMinutes: 90 },
      { id: 'm8', code: 'M8', windowLabel: 'Days 86–90', title: 'Honest 90-Day Retro & Decision', objective: 'Review skills gained, hours spent, replies, revenue (even if 0), and decide: double down, pivot offer, or pause.', verifiableDeliverable: 'Completed M8 retro saved inside Cairn', suggestedMinutes: 45 },
    ],
  },
  {
    id: 'prog_resilience_30d',
    title: '30-Day Financial Resilience Starter',
    durationLabel: '30 days',
    summary: 'Build complete visibility over cash flow, recurring commitments, and your emergency runway baseline.',
    isConfigurableStartingPath: false,
    recommendedModels: ['employment_career'],
    honestOutcomeNote: 'Focuses purely on clarity, stability, and savings discipline — no speculative strategies.',
    milestones: [
      { id: 'r1', code: 'R1', windowLabel: 'Days 1–7', title: 'Accounts & Baseline', objective: 'Log active accounts, balances, and liabilities in their native currencies.', verifiableDeliverable: 'All primary accounts recorded in Ledger', suggestedMinutes: 30 },
      { id: 'r2', code: 'R2', windowLabel: 'Days 8–14', title: 'Recurring Commitment Audit', objective: 'List rent, utilities, subscriptions, and debt minimums; cancel unused drag.', verifiableDeliverable: 'Recurring commitments entered + 1 audit note', suggestedMinutes: 35 },
      { id: 'r3', code: 'R3', windowLabel: 'Days 15–21', title: 'Essential Burn & Runway Math', objective: 'Separate essentials from discretionary spend and set budget caps.', verifiableDeliverable: 'Monthly essential baseline + runway target saved', suggestedMinutes: 30 },
      { id: 'r4', code: 'R4', windowLabel: 'Days 22–30', title: '30-Day Review & Milestone', objective: 'Review actual vs budget and set a realistic first emergency reserve milestone.', verifiableDeliverable: '1 linked Money milestone created', suggestedMinutes: 30 },
    ],
  },
  {
    id: 'prog_service_launch_60d',
    title: '60-Day Service / Agency Validation',
    durationLabel: '60 days',
    summary: 'Structured validation loop for freelancing, AI automation agencies, or software dev agencies.',
    isConfigurableStartingPath: false,
    recommendedModels: ['ai_automation_agency', 'software_dev_agency', 'freelancing_services'],
    honestOutcomeNote: 'Avoid building expensive branding or multi-tool stacks before verifying real buyer pain.',
    milestones: [
      { id: 's1', code: 'S1', windowLabel: 'Days 1–10', title: 'Problem & Opportunity Scorecard', objective: 'Pick 1 target customer and score demand evidence honestly.', verifiableDeliverable: '1 Venture scored in Ventures tab', suggestedMinutes: 45 },
      { id: 's2', code: 'S2', windowLabel: 'Days 11–22', title: 'Customer Discovery Notes', objective: 'Collect 10 real workflow pain observations without pitching prematurely.', verifiableDeliverable: '10 buyer signals logged in notes', suggestedMinutes: 60 },
      { id: 's3', code: 'S3', windowLabel: 'Days 23–35', title: 'Prototype / Proof & Offer', objective: 'Build 1 working demo/sample and a tightly scoped pilot offer.', verifiableDeliverable: '1 Offer + 1 Portfolio proof item created', suggestedMinutes: 90 },
      { id: 's4', code: 'S4', windowLabel: 'Days 36–50', title: 'Targeted Validation Outreach', objective: 'Run focused outreach and log replies/objections honestly.', verifiableDeliverable: '25 leads tracked in pipeline', suggestedMinutes: 60 },
      { id: 's5', code: 'S5', windowLabel: 'Days 51–60', title: 'Unit Economics & Keep/Pivot Call', objective: 'Verify time-per-delivery, gross margin, and decide next 60-day focus.', verifiableDeliverable: 'Saved unit economics check + retro decision', suggestedMinutes: 45 },
    ],
  },
  {
    id: 'prog_wealth_literacy_45d',
    title: '45-Day Wealth & Bias Education Path',
    durationLabel: '45 days · Non-advisory',
    summary: 'Core literacy in compounding, inflation, diversification, fees, scams, and behavioural bias checks.',
    isConfigurableStartingPath: false,
    recommendedModels: ['investing_education'],
    honestOutcomeNote: 'Educational self-study only. Cairn never recommends securities or predicts market returns.',
    milestones: [
      { id: 'w1', code: 'W1', windowLabel: 'Days 1–10', title: 'Economics Core', objective: 'Complete Literacy Track lessons (opportunity cost, inflation, cash vs net worth).', verifiableDeliverable: 'Track 2 lessons completed', suggestedMinutes: 40 },
      { id: 'w2', code: 'W2', windowLabel: 'Days 11–22', title: 'Bias & Decision Checklist', objective: 'Run the 10-bias audit on your past financial habits.', verifiableDeliverable: 'Self-assessment & bias checklist saved', suggestedMinutes: 30 },
      { id: 'w3', code: 'W3', windowLabel: 'Days 23–35', title: 'Risk, Fees & Scam Literacy', objective: 'Complete Track 7 Wealth Literacy lessons & recall cards.', verifiableDeliverable: 'Track 7 exercises passed + Recall cards saved', suggestedMinutes: 40 },
      { id: 'w4', code: 'W4', windowLabel: 'Days 36–45', title: 'Long-Term Review Cadence', objective: 'Set a calm quarterly review milestone (educational reflection only).', verifiableDeliverable: '1 quarterly wealth-literacy milestone scheduled', suggestedMinutes: 25 },
    ],
  },
];

export const MONEY_BIAS_CHECKLIST: MoneyBiasCheckItem[] = [
  { id: 'bias_sunk_cost', label: 'Sunk-Cost Fallacy', warningSign: 'Keeping a losing tool/project solely because you already paid or worked on it.', counterQuestion: 'If I started fresh today, would I choose this again?' },
  { id: 'bias_fomo', label: 'FOMO / Urgency', warningSign: "Buying courses, tools, or assets because 'everyone else is winning now'.", counterQuestion: 'Will this still make sense after a 72-hour wait?' },
  { id: 'bias_shiny_object', label: 'Shiny-Object Switching', warningSign: 'Starting a 3rd venture before the 1st gets validated.', counterQuestion: 'Am I avoiding the boring validation work on my current bet?' },
  { id: 'bias_optimism', label: 'Over-Optimistic Revenue', warningSign: 'Assuming best-case clients/views/conversions while ignoring costs.', counterQuestion: 'What does my budget look like at 0 revenue for 90 days?' },
  { id: 'bias_lifestyle', label: 'Lifestyle Inflation', warningSign: 'Immediately raising fixed expenses after one good month.', counterQuestion: 'Can I lock in savings first before increasing recurring burn?' },
  { id: 'bias_anchoring', label: 'Price Anchoring', warningSign: 'Choosing prices or purchases from a single arbitrary number.', counterQuestion: 'Does the price cover my hours, taxes, revisions, and margin?' },
  { id: 'bias_confirmation', label: 'Confirmation Bias', warningSign: 'Only reading stories from winners while ignoring failure rates.', counterQuestion: "What evidence would prove this idea isn't working?" },
  { id: 'bias_aversion', label: 'Balance Avoidance', warningSign: 'Ignoring statements or unpaid invoices because looking feels stressful.', counterQuestion: 'What single fact becomes easier once I write it down today?' },
  { id: 'bias_concentration', label: 'Single-Point Fragility', warningSign: 'Relying on one client, platform, or asset with zero fallback.', counterQuestion: 'What happens if my top source drops by 50% next month?' },
  { id: 'bias_guarantee_trap', label: 'Guaranteed-Return Trap', warningSign: "Trusting 'risk-free high return' pitches.", counterQuestion: 'Who bears the real risk if this fails?' },
];

export const COMPETENCY_STAGE_LABELS: Record<number, string> = {
  0: 'Unstarted',
  1: 'Consumed',
  2: 'Recalled',
  3: 'Understood',
  4: 'Practised',
  5: 'Applied',
  6: 'Retained',
};
