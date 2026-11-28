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

### Citation 4.2: Circadian Caffeine Pharmacokinetics, Cortisol Awakening Response & Blue-Spectrum Melatonin Suppression
- **Source:** Drake, C., et al. (2013). *Caffeine effects on sleep taken 0, 3, or 6 hours before going to bed.* Journal of Clinical Sleep Medicine, 9(11), 1195–1200. / Chang, A.-M., et al. (2015). *Evening use of light-emitting eReaders negatively affects sleep, circadian timing, and next-morning alertness.* PNAS, 112(4), 1232–1237. / Fries, E., Dettenborn, L., & Kirschbaum, C. (2009). *The cortisol awakening response (CAR).* International Journal of Psychophysiology, 72(1), 67–73.
- **Key Empirical Finding:**
  - Caffeine clearance spans multiple half-lives before slow-wave sleep consolidation; afternoon caffeine cutoffs (~9.5h pre-sleep) safeguard restorative NREM architecture. Light within ~75–120 minutes of bedtime suppresses pineal melatonin onset. Executive alertness typically crests 45m–3.5h post-waking (CAR), while vigilance dips 6.5–8.5h post-waking.
- **BloomQuest Implementation Rule:**
  - `computeCircadianWindows()` and `evaluateCircadianStatus()` in `src/utils/circadianSleep.ts`, surfaced in `DigitalWellbeingHubView.tsx` and `BetaTimeBlockAgenda.tsx` using user-editable wake/bedtimes.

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

---

## 9. Interleaved Practice, Metacognitive Calibration & Active Retrieval (Domain 9)

### Citation 9.1: Interleaved Practice & Discriminative Retrieval
- **Source:** Rohrer, D., & Taylor, K. (2007). *The shuffling of mathematics problems improves learning.* Instructional Science, 35, 481–498. / Kornell, N., & Bjork, R. A. (2008). *Learning concepts and categories: Is spacing the "enemy of induction"?* Psychological Science, 19(6), 585–592.
- **Reference URL:** https://doi.org/10.1007/s11251-007-9015-8
- **Key Empirical Finding:**
  - Interleaving topics across distinct categories during review strengthens conceptual discrimination and long-term transfer compared to blocked topic repetition.
- **BloomQuest Implementation Rule:**
  - `interleaveTopicDeck()` in `src/utils/feynmanEngine.ts` interleaves topics by category inside due/upcoming tiers; surfaced via an Interleaved toggle in `BetaFeynmanLoop.tsx`.

### Citation 9.2: Metacognitive Calibration & Judgment of Learning (JOL)
- **Source:** Dunlosky, J., Rawson, K. A., Marsh, E. J., Nathan, M. J., & Willingham, D. T. (2013). *Improving students' learning with effective learning techniques.* Psychological Science in the Public Interest, 14(1), 4–58.
- **Reference URL:** https://doi.org/10.1177/1529100612453266
- **Key Empirical Finding:**
  - Rating pre-reveal confidence before testing uncovers "illusions of competence" when high fluency masks weak retrieval.
- **BloomQuest Implementation Rule:**
  - `computeMetacognitiveCalibration()` in `src/utils/feynmanEngine.ts` compares pre-reveal confidence against post-retrieval effort across recent attempts without shaming scores.

---

## 10. Mental Contrasting with Implementation Intentions (WOOP)

### Citation 10.1: WOOP (Wish, Outcome, Obstacle, Plan)
- **Source:** Oettingen, G. (2014). *Rethinking Positive Thinking: Inside the New Science of Motivation.* Current / Penguin. / Oettingen, G., & Gollwitzer, P. M. (2010). *Strategies of setting and implementing goals: Mental contrasting and implementation intentions.* In Maddux & Tangney (Eds.), Social Psychological Foundations of Clinical Psychology (pp. 114–135).
- **Key Empirical Finding:**
  - Positive visualization alone lowers mobilization; pairing the desired outcome with the primary internal obstacle and an `If [obstacle] -> Then [plan]` contingency converts intentions into reliable action.
- **BloomQuest Implementation Rule:**
  - `buildWoopImplementationIntention()` in `src/utils/horizonPlanningEngine.ts` and collapsible optional WOOP inputs on `FutureHorizonPlanningModal.tsx`.

---

## 11. Psychological Flexibility & Cognitive Defusion (ACT)

### Citation 11.1: Acceptance and Commitment Therapy (ACT) Cognitive Defusion
- **Source:** Hayes, S. C., Strosahl, K. D., & Wilson, K. G. (2012). *Acceptance and Commitment Therapy: The Process and Practice of Mindful Change (2nd ed.).* Guilford Press.
- **Key Clinical Standard:**
  - Observing self-critical thoughts as passing mental events (`"I notice my mind having the thought that..."`) reduces cognitive fusion and supports values-aligned small steps during low mood.
- **BloomQuest Implementation Rule:**
  - Optional 1-tap `ACT Defusion` prompt starter in `ReflectScreen.tsx` Journal Editor alongside CBT thought distortion reframing.

---

## 12. Hypertrophy Volume Zones & RIR-Based RPE Autoregulation

### Citation 12.1: Weekly Set Stimulus Dose-Response & RIR Autoregulation
- **Source:** Schoenfeld, B. J., Ogborn, D., & Krieger, J. W. (2017). *Dose-response relationship between weekly resistance training volume and increases in muscle mass.* Journal of Sports Sciences, 35(11), 1073–1082. / Helms, E. R., Cronin, J., Storey, A., & Zourdos, M. C. (2016). *Application of the Repetitions in Reserve-Based Rating of Perceived Exertion Scale for Resistance Training.* Strength & Conditioning Journal, 38(4), 42–49.
- **Reference URL:** https://doi.org/10.1080/02640414.2016.1210197
- **Key Empirical Finding:**
  - 10+ weekly sets per major muscle group produces higher muscular adaptation than low-volume (<5 sets), while leaving 1–4 Reps in Reserve (RPE 6–8.5) balances stimulus against systemic fatigue.
- **BloomQuest Implementation Rule:**
  - `evaluateWeeklyMuscleBalance()` and `getRpeAutoregulationGuidance()` in `src/utils/workoutScience.ts`, surfaced in `BodyMuscleHeatmap.tsx`, `WorkoutHubView.tsx`, and `WorkoutPlayerModal.tsx`.

---

## 13. Cyclic Sighing & Autonomic Down-Regulation

### Citation 13.1: Stanford Cyclic Sighing Randomized Controlled Trial
- **Source:** Balban, M. Y., Neri, E., Kogon, M. M., Weed, L., Nouriani, B., Jo, B., Holl, G., Zeitzer, J. M., Spiegel, D., & Huberman, A. D. (2023). *Brief structured respiration practices enhance mood and reduce physiological arousal.* Cell Reports Medicine, 4(1), 100895.
- **Reference URL:** https://doi.org/10.1016/j.xcrm.2022.100895
- **Key Empirical Finding:**
  - Daily 5-minute cyclic sighing (double nasal inhalation to reinflate collapsed alveoli followed by an extended oral exhalation) yielded greater reductions in resting respiratory rate and greater gains in daily positive affect than box breathing, cyclic hyperventilation, or mindfulness meditation.
- **BloomQuest Implementation Rule:**
  - Decoupled state machine in `src/utils/breathProtocols.ts` (`sigh`, `resonance`, `box`, `478`), wired into `BreathPacerModal.tsx` and accessible directly from `ReflectScreen.tsx` and `UrgeSurfingScreen.tsx`.

---

## 14. Affect Labeling & Cognitive Restructuring (CBT)

### Citation 14.1: Affect Labeling & Ventrolateral Prefrontal Amygdala Regulation
- **Source:** Lieberman, M. D., Eisenberger, N. I., Crockett, M. J., Tom, S. M., Pfeifer, J. H., & Way, B. M. (2007). *Putting feelings into words: Affect labeling disrupts amygdala activity in response to affective stimuli.* Psychological Science, 18(5), 421–428.
- **Reference URL:** https://doi.org/10.1111/j.1467-9280.2007.01916.x
- **Key Empirical Finding:**
  - Verbalizing affective states activates the right ventrolateral prefrontal cortex (RVLPFC), which down-regulates amygdala arousal within seconds without requiring deliberate cognitive reappraisal.
- **BloomQuest Implementation Rule:**
  - 8 one-tap affect labeling chips (`Overwhelmed`, `Anxious`, `Frustrated`, `Discouraged`, `Restless`, `Uncertain`, `Steady`, `Relieved`) in `src/utils/cbtReframeEngine.ts` and `src/screens/ReflectScreen.tsx`, mirrored in Kotlin `native/app/src/main/java/com/selfcarehero/nativeapp/domain/HabitAutomaticityAndCbtEngine.kt`.

### Citation 14.2: Cognitive Distortions & Socratic Reframing
- **Source:** Beck, A. T. (1976). *Cognitive Therapy and the Emotional Disorders.* International Universities Press. / Burns, D. D. (1980). *Feeling Good: The New Mood Therapy.* William Morrow.
- **Key Empirical Finding:**
  - Automatic thoughts in stressful states gravitate toward 8 characteristic distortions (all-or-nothing, catastrophizing, overgeneralization, shoulds, mind reading, mental filtering, emotional reasoning, personalization). Socratic questioning restores cognitive balance without toxic positivity.
- **BloomQuest Implementation Rule:**
  - 100% offline local regex classifier in `src/utils/cbtReframeEngine.ts` returning matched phrases, educational explanations, Socratic questions, and realistic reframes, mirrored in Kotlin `HabitAutomaticityAndCbtEngine.kt`.

---

## 15. Self-Determination Theory & Ultradian Restorative Breaks

### Citation 15.1: Self-Determination Theory (SDT) Balanced Autonomy, Competence & Relatedness
- **Source:** Deci, E. L., & Ryan, R. M. (2000). *The "what" and "why" of goal pursuits: Human needs and the self-determination of behavior.* Psychological Inquiry, 11(4), 227–268.
- **Reference URL:** https://doi.org/10.1207/S15327965PLI1104_01
- **Key Empirical Finding:**
  - Sustainable intrinsic motivation requires satisfaction of basic psychological needs. Over-optimizing one life domain (e.g., pure work output) while neglecting somatic recovery, relational connection, or cognitive novelty induces burnout and disengagement.
- **BloomQuest Implementation Rule:**
  - `computePillarBalanceReport()` in `src/utils/pillarBalanceEngine.ts` enforcing a strict zero-baseline 4-pillar radar (`Learn`, `Build`, `Body`, `Mind`) with zero synthetic baseline inflation, identifying unlogged weak domains to guide balanced weekly renewal.

### Citation 15.2: Ultradian Basic Rest-Activity Cycle (BRAC)
- **Source:** Kleitman, N. (1963). *Sleep and Wakefulness.* University of Chicago Press. / Ariga, A., & Lleras, A. (2011). *Brief and rare mental "brakes" keep you focused.* Cognition, 118(3), 439–443.
- **Key Empirical Finding:**
  - Human attentional vigilance naturally oscillates in 90-to-120 minute ultradian cycles. Continuous focus beyond this threshold rapidly induces vigilance decrement; structured 15–20 minute non-screen recovery intervals restore baseline cognitive performance.
- **BloomQuest Implementation Rule:**
  - `getRestorativeBreakRecommendation(minutesCompleted)` in `src/utils/focusSessionEngine.ts` and `HabitAutomaticityAndCbtEngine.kt`, scaling restorative guidance proportionally (2m breath reset for <20m; 5m posture check for 20-49m; 15m physical reset for 50-89m; 20m non-screen recovery for >=90m).


