# BloomQuest — Evidence-Based Research Register

**Document Authority:** Appendix A of BloomQuest Canonical Product, Design & Engineering Specification  
**Purpose:** Formal academic, institutional, and clinical citation register grounding BloomQuest's product copy, habit algorithms, calisthenics recovery curves, time-blocking psychology, and 14 transformation domains in verified evidence.  
**Standards:** Primary sources, systematic reviews, and institutional health/ergonomics/competency frameworks only. No pseudoscientific wellness claims, body-shaming rating scales, or unverified productivity dogma.

---

## 1. Habit Formation, Automaticity & Behavioral Architecture

### Citation 1.1: Automaticity & The Habit Formation Curve
- **Source:** Lally, P., van Jaarsveld, C. H., Potts, H. W., & Wardle, J. (2010). *How are habits formed: Modelling habit formation in the real world.* European Journal of Social Psychology, 40(6), 998–1009.
- **Reference URL:** https://doi.org/10.1002/ejsp.674
- **Key Empirical Finding:**
  - Habit automaticity asymptotically plateaus between 18 and 254 days, with a median of 66 days depending on behavioral complexity.
  - **Crucial Invariant:** Missing a single day or occasional repetition does **not** statistically impair the long-term process of habit acquisition.
- **BloomQuest Implementation Rule:**
  - Eliminate all streak-punishing UI or guilt-inducing shame warnings ("You lost your streak!").
  - Offer graceful resumption and "Streak Shield" / "Rest Day" acknowledgments. Focus progression on consistency index and total historical repetitions rather than fragile fragile consecutive-day counts.

### Citation 1.2: Implementation Intentions & Action Cues (Habit Anchoring)
- **Source:** Gollwitzer, P. M., & Sheeran, P. (2006). *Implementation intentions and goal achievement: A meta-analysis of effects and processes.* Advances in Experimental Social Psychology, 38, 69–119.
- **Reference URL:** https://doi.org/10.1016/S0065-2601(06)38002-1
- **Key Empirical Finding:**
  - Formulating explicit "If [Context/Cue] → Then [Action]" implementation intentions yields a medium-to-large effect size ($d = 0.65$) on goal attainment compared to mere goal intentions.
- **BloomQuest Implementation Rule:**
  - All habit creation workflows must explicitly prompt for an implementation anchor cue: `⚓ [Anchor Cue: "After I pour my morning coffee..."] -> [Keystone Action]`.

---

## 2. Time-Blocking, Energy-Aware Scheduling & Cognitive Load

### Citation 2.1: Time Management & Well-being Meta-Analysis
- **Source:** Aeon, B., & Aguinis, H. (2017). *It's about time: New perspectives and insights on time management.* Academy of Management Annals, 11(1), 309–343. / Claessens, B. J., et al. (2007). *A review of the time management literature.* Personnel Review, 36(2), 255–276.
- **Reference URL:** https://doi.org/10.5465/annals.2016.0121
- **Key Empirical Finding:**
  - Rigid, hyper-scheduled calendars increase stress and failure rates when disruptions occur.
  - Flexible time-boxing with deliberate buffer zones enhances perceived control over time, which directly correlates with reduced somatic anxiety and higher job/study satisfaction.
- **BloomQuest Implementation Rule:**
  - Never auto-fill every blank minute of the user's day.
  - Provide built-in buffer blocks (10m–15m transition buffers).
  - Explicitly support "Low-Energy Mode" and "Unscheduled Backlog" triage.

### Citation 2.2: Dual-Process Cognitive Rest & Pomodoro Pacing
- **Source:** Ariga, A., & Lleras, A. (2011). *Brief and rare mental "brakes" keep you focused: Deactivation and reactivation of task goals preempt vigilance decrements.* Cognition, 118(3), 439–443.
- **Reference URL:** https://doi.org/10.1016/j.cognition.2010.12.007
- **Key Empirical Finding:**
  - Prolonged continuous cognitive effort causes involuntary goal deactivation ("vigilance decrement"). Brief mental breaks reactivate attentional networks and sustain peak vigilance.
- **BloomQuest Implementation Rule:**
  - Time blocks and focus sessions must provide configurable session lengths (15m, 25m, 45m, 60m, 90m) with structured restorative intervals (Box breathing, movement, hydration).

---

## 3. Physical Health, Calisthenics & Movement (Domains 1, 2, 3)

### Citation 3.1: WHO Guidelines on Physical Activity and Sedentary Behaviour
- **Source:** World Health Organization. (2020). *WHO guidelines on physical activity and sedentary behaviour.* Geneva: World Health Organization.
- **Reference URL:** https://www.who.int/publications/i/item/9789240015128
- **Key Clinical Standard:**
  - Adults require 150–300 minutes of moderate-intensity or 75–150 minutes of vigorous-intensity aerobic physical activity weekly, plus muscle-strengthening activities involving all major muscle groups on 2 or more days a week.
  - Replacing sedentary time with any physical activity (even light intensity) confers significant health benefits.
- **BloomQuest Implementation Rule:**
  - Body Pillar and Calisthenics Tracker must calculate muscle volume across the 6 major muscle groups (Chest, Back, Shoulders, Arms, Core, Legs).
  - Daily Three accepts light movement (walking, stretching) to lower friction and prevent all-or-nothing dropoff.

### Citation 3.2: NIOSH Ergonomics, Posture & Cumulative Trauma Prevention
- **Source:** National Institute for Occupational Safety and Health (NIOSH). (2016). *Elements of Ergonomics Programs: A Primer Based on Workplace Evaluations of Musculoskeletal Disorders.* CDC/NIOSH Publications No. 97-117.
- **Reference URL:** https://www.cdc.gov/niosh/docs/97-117/
- **Key Ergonomic Standard:**
  - Prolonged static postures induce local muscle fatigue and ischemia. Micro-breaks every 30 to 60 minutes involving postural reset, scapular retraction, and chin tucks significantly attenuate musculoskeletal strain.
- **BloomQuest Implementation Rule:**
  - Integrate 60-minute posture reset notifications and somatic desk stretch routines into the Posture & Movement domain.

---

## 4. Sleep, Circadian Rhythm & Recovery (Domain 5)

### Citation 4.1: CDC Sleep Hygiene & Circadian Entrainment Guidelines
- **Source:** Centers for Disease Control and Prevention (CDC). (2022). *Sleep and Sleep Disorders: Tips for Better Sleep.* U.S. Department of Health and Human Services.
- **Reference URL:** https://www.cdc.gov/sleep/about_sleep/sleep_hygiene.html
- **Key Clinical Standard:**
  - Consistent sleep-wake scheduling (within 30–60 minutes even on weekends), avoidance of blue light/stimulating screen activity 60 minutes before bed, cool dark ambient sleeping conditions, and avoiding caffeine 6 hours before bedtime.
- **BloomQuest Implementation Rule:**
  - Evening reflection tool includes wind-down checklist and quiet-hour enforcement.
  - Sleep domain avoids pseudoscientific sleep phase scoring in favor of behavioral sleep routines and subjective wake energy tracking (1–5 scale).

---

## 5. Emotional Resilience, Somatic Mindfulness & Craving Regulation (Domains 7, 8)

### Citation 5.1: Clinical Urge Surfing & Relapse Prevention
- **Source:** Marlatt, G. A., & Donovan, D. M. (Eds.). (2005). *Relapse prevention: Maintenance strategies in the treatment of addictive behaviors (2nd ed.).* Guilford Press. / Bowen, S., & Marlatt, A. (2009). *Surfing the urge: Brief mindfulness-based intervention for college student smokers.* Nicotine & Tobacco Research, 11(12), 1433–1438.
- **Reference URL:** https://doi.org/10.1093/ntr/ntp145
- **Key Clinical Finding:**
  - Urges crest like ocean waves, typically peaking within 3–7 minutes and declining within 10–12 minutes if the individual observes somatic cues without either acting or cognitive suppression.
- **BloomQuest Implementation Rule:**
  - Dedicated 10-Minute Urge Surfing visualizer with dynamic 60fps wave canvas, interoceptive somatic sensation tagging (chest tightness, jaw clench, facial flush), and dual pre/post craving intensity delta tracking.

### Citation 5.2: Coherent Breathing & Autonomic Nervous System Regulation
- **Source:** Jerath, R., Edry, J. W., Barnes, V. A., & Jerath, V. (2006). *Physiology of long pranayamic breathing: Neural respiratory elements may provide a mechanism that explains how slow deep breathing shifts the autonomic nervous system.* Medical Hypotheses, 67(3), 566–571.
- **Reference URL:** https://doi.org/10.1016/j.mehy.2006.02.042
- **Key Physiological Finding:**
  - Controlled slow respiration at approximately 5.5 to 6 breaths per minute maximizes heart rate variability (HRV) and stimulates parasympathetic tone via the vagus nerve.
- **BloomQuest Implementation Rule:**
  - Somatic breath pacer with 3 verified tempos: Coherent Resonance (5-5s), Box Breathing (4-4-4-4s), and Relaxing Breath (4-7-8s).

### Citation 5.3: Cognitive Behavioral Therapy (CBT) Cognitive Restructuring
- **Source:** Beck, A. T. (1979). *Cognitive Therapy of Depression.* Guilford Press. / Burns, D. D. (1980). *Feeling Good: The New Mood Therapy.* William Morrow and Company.
- **Reference URL:** https://psycnet.apa.org/record/1980-50567-000
- **Key Clinical Standard:**
  - Identifying and labeling automatic cognitive distortions (All-or-Nothing Thinking, Overgeneralization, Catastrophizing, Mental Filtering, Personalization, 'Should' Statements, Emotional Reasoning, Fortune Telling) decouples negative affect and facilitates realistic rational reframing.
- **BloomQuest Implementation Rule:**
  - 8-pattern local cognitive distortion classifier in `ReflectScreen` and `copilotEngine.ts`. 100% on-device privacy.

---

## 6. Spaced Repetition, Active Recall & Knowledge Retention (Domain 9)

### Citation 6.1: SuperMemo SM-2 Spaced Repetition Algorithm
- **Source:** Wozniak, P. A. (1990). *Optimization of learning: A new approach to the problem of learning.* University of Technology in Poznań.
- **Reference URL:** https://www.supermemo.com/en/archives1990-2015/english/ol/sm2
- **Key Computational Formula:**
  - $EF' = EF + (0.1 - (5 - q) \times (0.08 + (5 - q) \times 0.02))$, with $EF \ge 1.3$.
  - Interval progression: $I(1) = 1$, $I(2) = 6$, $I(n) = I(n-1) \times EF$.
- **BloomQuest Implementation Rule:**
  - Implemented cleanly in `src/services/sm2Algorithm.ts`. Fully covered by automated test suite (`tests/regression-baseline.test.ts`).

---

## 7. Financial Literacy & Competence (Domain 11)

### Citation 7.1: OECD/INFE Core Competencies Framework on Financial Literacy
- **Source:** OECD/INFE. (2016). *OECD/INFE Core Competencies Framework on Financial Literacy for Adults.* Paris: OECD Publishing.
- **Reference URL:** https://www.oecd.org/financial/education/core-competencies-framework-on-financial-literacy-for-adults.htm
- **Key Competency Pillars:**
  - 1. Money and transactions (budgeting, tracking income vs outgoings, payment safety).
  - 2. Planning and managing finances (emergency buffers, disciplined saving, retirement planning).
  - 3. Risk and reward (understanding debt interest, credit utilization, scam identification).
  - 4. Financial landscape (rights, consumer protections, avoiding predatory lending).
- **BloomQuest Implementation Rule:**
  - Financial domain focuses strictly on mindful personal habit structures: weekly budget review, recurring subscription audit, emergency cushion milestones, and scam awareness checklists.
  - Zero stock tips, crypto speculation, or "guaranteed wealth" claims.

---

## 8. Employability & Transferable Skills (Domain 10)

### Citation 8.1: European Commission EntreComp & ESCO Skill Frameworks
- **Source:** Bacigalupo, M., et al. (2016). *EntreComp: The Entrepreneurship Competence Framework.* European Commission Joint Research Centre. / European Commission ESCO (European Skills, Competences, Qualifications and Occupations).
- **Reference URL:** https://ec.europa.eu/social/main.jsp?catId=1317&langId=en
- **Key Competency Groupings:**
  - Into Action: Planning & management, coping with ambiguity/uncertainty, working with others, learning through experience.
  - Resources: Self-awareness & self-efficacy, motivation & perseverance, financial & economic literacy, mobilizing resources.
- **BloomQuest Implementation Rule:**
  - Career & Earning domain maps career roadmaps, portfolio actions, CV iterations, and networking habits directly into verifiable skills and weekly time-blocks.
