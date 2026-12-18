package com.selfcarehero.nativeapp.domain

/**
 * 120 curated real-life blueprints across all 12 LifeRealms (10 per realm) plus 5 one-tap Starter Packs.
 * Combined with unlimited custom trackers, Life Atlas scales effortlessly from 10 to 1,000+ tracked areas.
 */
object LifeAtlasCatalog {

    val blueprints: List<LifeAtlasBlueprint> = listOf(
        // 1. BODY & VITALS (10)
        LifeAtlasBlueprint("bp_water", "Hydration", LifeRealm.BODY_VITALS, LifeTrackerType.COUNTER, LifeCadence.DAILY, 1, "glasses", 1.0, 8.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("health", "daily"), "8 glasses across morning and afternoon"),
        LifeAtlasBlueprint("bp_sleep_hours", "Sleep Duration", LifeRealm.BODY_VITALS, LifeTrackerType.METRIC, LifeCadence.DAILY, 1, "hrs", 0.5, 8.0, LifeDirection.TARGET_RANGE, LifePriority.ESSENTIAL, listOf("sleep", "recovery"), "Actual sleep window"),
        LifeAtlasBlueprint("bp_body_weight", "Body Weight", LifeRealm.BODY_VITALS, LifeTrackerType.METRIC, LifeCadence.WEEKLY, 7, "kg", 0.5, null, LifeDirection.TARGET_RANGE, LifePriority.ACTIVE, listOf("vitals", "trend"), "Morning weigh-in trend"),
        LifeAtlasBlueprint("bp_resting_hr", "Resting Heart Rate", LifeRealm.BODY_VITALS, LifeTrackerType.METRIC, LifeCadence.WEEKLY, 7, "bpm", 1.0, 60.0, LifeDirection.LOWER_BETTER, LifePriority.ACTIVE, listOf("cardio", "vitals"), "Morning pulse baseline"),
        LifeAtlasBlueprint("bp_blood_pressure", "Blood Pressure", LifeRealm.BODY_VITALS, LifeTrackerType.COLLECTION, LifeCadence.MONTHLY, 30, "mmHg", 1.0, null, LifeDirection.TARGET_RANGE, LifePriority.ACTIVE, listOf("medical", "vitals"), "Log systolic/diastolic in note"),
        LifeAtlasBlueprint("bp_supplements", "Daily Supplements / Meds", LifeRealm.BODY_VITALS, LifeTrackerType.CHECKLIST, LifeCadence.DAILY, 1, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("meds", "daily"), "Vitamin D, omega-3, or prescriptions"),
        LifeAtlasBlueprint("bp_steps", "Daily Steps", LifeRealm.BODY_VITALS, LifeTrackerType.METRIC, LifeCadence.DAILY, 1, "steps", 1000.0, 8000.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("movement"), "Low-friction walking baseline"),
        LifeAtlasBlueprint("bp_dental_check", "Dental Cleaning", LifeRealm.BODY_VITALS, LifeTrackerType.CADENCE_DUE, LifeCadence.CUSTOM_DAYS, 180, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("medical", "renewal"), "Every 6 months"),
        LifeAtlasBlueprint("bp_bloodwork", "Annual Blood Panel & Physical", LifeRealm.BODY_VITALS, LifeTrackerType.CADENCE_DUE, LifeCadence.YEARLY, 365, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("medical", "longevity"), "Labs, lipids, A1C, vitamin levels"),
        LifeAtlasBlueprint("bp_skincare", "Evening Skincare & Floss", LifeRealm.BODY_VITALS, LifeTrackerType.CHECKLIST, LifeCadence.DAILY, 1, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("hygiene", "night"), "Cleanse, moisturize, floss"),

        // 2. MONEY & ASSETS (10)
        LifeAtlasBlueprint("bp_emergency_fund", "Emergency Fund Runway", LifeRealm.MONEY_ASSETS, LifeTrackerType.METRIC, LifeCadence.MONTHLY, 30, "months", 0.5, 6.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("safety", "finance"), "Months of essential living expenses"),
        LifeAtlasBlueprint("bp_savings_rate", "Monthly Savings Deposited", LifeRealm.MONEY_ASSETS, LifeTrackerType.METRIC, LifeCadence.MONTHLY, 30, "$", 50.0, 500.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("wealth", "finance"), "Automated transfer before spending"),
        LifeAtlasBlueprint("bp_net_worth", "Net Worth Snapshot", LifeRealm.MONEY_ASSETS, LifeTrackerType.METRIC, LifeCadence.MONTHLY, 30, "$", 100.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("wealth", "snapshot"), "Assets minus liabilities"),
        LifeAtlasBlueprint("bp_discretionary_cap", "Discretionary Spend Cap", LifeRealm.MONEY_ASSETS, LifeTrackerType.BUDGET_CAP, LifeCadence.MONTHLY, 30, "$", 25.0, 300.0, LifeDirection.LOWER_BETTER, LifePriority.ACTIVE, listOf("budget", "cap"), "Impulse & non-essential spending limit"),
        LifeAtlasBlueprint("bp_subscription_audit", "Subscription & Bill Audit", LifeRealm.MONEY_ASSETS, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("bills", "audit"), "Cancel unused recurring charges"),
        LifeAtlasBlueprint("bp_rent_bills", "Monthly Bills & Utilities Paid", LifeRealm.MONEY_ASSETS, LifeTrackerType.CADENCE_DUE, LifeCadence.MONTHLY, 30, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("bills", "irl"), "Rent, electric, internet, phone"),
        LifeAtlasBlueprint("bp_debt_paydown", "Debt Paydown Progress", LifeRealm.MONEY_ASSETS, LifeTrackerType.METRIC, LifeCadence.MONTHLY, 30, "$", 50.0, 0.0, LifeDirection.LOWER_BETTER, LifePriority.ACTIVE, listOf("debt", "finance"), "Remaining principal balance"),
        LifeAtlasBlueprint("bp_portfolio_rebalance", "Investment Rebalance Check", LifeRealm.MONEY_ASSETS, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("investing"), "Allocation drift & fee review"),
        LifeAtlasBlueprint("bp_tax_folder", "Tax Receipts & Deductions Vault", LifeRealm.MONEY_ASSETS, LifeTrackerType.COLLECTION, LifeCadence.MONTHLY, 30, "$", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("taxes", "receipts"), "Log deductible expenses all year"),
        LifeAtlasBlueprint("bp_warranty_vault", "Warranties & Major Purchases", LifeRealm.MONEY_ASSETS, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("assets", "vault"), "Serial numbers, purchase dates & coverage"),

        // 3. HOME & MAINTENANCE (10)
        LifeAtlasBlueprint("bp_weekly_reset", "Home 20-Min Tidy Reset", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CHECKLIST, LifeCadence.WEEKLY, 7, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("home", "clean"), "Surfaces, floors, trash, sink"),
        LifeAtlasBlueprint("bp_laundry_linens", "Bed Sheets & Towels Wash", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CADENCE_DUE, LifeCadence.BIWEEKLY, 14, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("laundry", "home"), "Fresh bedding every 1-2 weeks"),
        LifeAtlasBlueprint("bp_air_filter", "HVAC / Air Purifier Filter", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("maintenance", "air"), "Replace or vacuum filter"),
        LifeAtlasBlueprint("bp_car_oil", "Vehicle Oil & Tire Pressure", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CADENCE_DUE, LifeCadence.CUSTOM_DAYS, 120, "km", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("car", "maintenance"), "Record odometer in log note"),
        LifeAtlasBlueprint("bp_plant_care", "Water & Feed Houseplants", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CADENCE_DUE, LifeCadence.WEEKLY, 7, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("plants", "home"), "Check soil moisture before watering"),
        LifeAtlasBlueprint("bp_smoke_detectors", "Smoke & CO Alarm Battery Test", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CADENCE_DUE, LifeCadence.CUSTOM_DAYS, 180, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("safety", "home"), "Test alarms and inspect extinguisher"),
        LifeAtlasBlueprint("bp_fridge_pantry", "Fridge & Pantry Expiry Sweep", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CADENCE_DUE, LifeCadence.BIWEEKLY, 14, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("kitchen", "waste"), "Clear expired items before grocery run"),
        LifeAtlasBlueprint("bp_device_backup", "Offline Drive & Cairn Backup", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CADENCE_DUE, LifeCadence.MONTHLY, 30, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("backup", "tech"), "Export encrypted .scb & sync photos"),
        LifeAtlasBlueprint("bp_home_repairs", "Home Repair & Fix Log", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("repairs", "home"), "Track small fixes, paint codes, parts"),
        LifeAtlasBlueprint("bp_deep_clean", "Seasonal Deep Clean", LifeRealm.HOME_MAINTENANCE, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("clean", "seasonal"), "Windows, vents, behind appliances"),

        // 4. DOCS & ADMIN (10)
        LifeAtlasBlueprint("bp_passport_id", "Passport & Gov ID Validity", LifeRealm.DOCS_ADMIN, LifeTrackerType.CADENCE_DUE, LifeCadence.YEARLY, 365, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("identity", "travel"), "Verify >6 months validity remaining"),
        LifeAtlasBlueprint("bp_driver_license", "Driver License & Car Registration", LifeRealm.DOCS_ADMIN, LifeTrackerType.CADENCE_DUE, LifeCadence.YEARLY, 365, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("car", "legal"), "Renewal date and insurance card"),
        LifeAtlasBlueprint("bp_password_2fa", "Password Manager & 2FA Audit", LifeRealm.DOCS_ADMIN, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("security", "digital"), "Rotate weak creds & test recovery codes"),
        LifeAtlasBlueprint("bp_inbox_zero", "Email & Paper Mail Triage", LifeRealm.DOCS_ADMIN, LifeTrackerType.CHECKLIST, LifeCadence.WEEKLY, 7, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("admin", "weekly"), "Process bills, letters & action items"),
        LifeAtlasBlueprint("bp_insurance_review", "Health / Home / Auto Insurance", LifeRealm.DOCS_ADMIN, LifeTrackerType.CADENCE_DUE, LifeCadence.YEARLY, 365, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("insurance", "legal"), "Compare rates, deductibles & coverage"),
        LifeAtlasBlueprint("bp_medical_records", "Medical & Vaccination Record Log", LifeRealm.DOCS_ADMIN, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("medical", "docs"), "Doctors, allergies, prescriptions & dates"),
        LifeAtlasBlueprint("bp_credit_check", "Credit Report & Freeze Check", LifeRealm.DOCS_ADMIN, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("security", "finance"), "Verify no unauthorized accounts"),
        LifeAtlasBlueprint("bp_emergency_contacts", "Emergency Plan & Contacts Sheet", LifeRealm.DOCS_ADMIN, LifeTrackerType.CADENCE_DUE, LifeCadence.YEARLY, 365, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("safety", "family"), "ICE contacts, blood type, beneficiaries"),
        LifeAtlasBlueprint("bp_contracts_leases", "Leases, Contracts & Commitments", LifeRealm.DOCS_ADMIN, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("legal", "vault"), "Notice periods and renewal dates"),
        LifeAtlasBlueprint("bp_cloud_declutter", "Downloads & Cloud Storage Cleanup", LifeRealm.DOCS_ADMIN, LifeTrackerType.CADENCE_DUE, LifeCadence.MONTHLY, 30, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("digital", "clean"), "Clear screenshots, temp zips & duplicates"),

        // 5. PEOPLE & FAMILY (10)
        LifeAtlasBlueprint("bp_call_family", "Call Parents / Close Family", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "calls", 1.0, 2.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("family", "warmth"), "Unrushed voice check-in"),
        LifeAtlasBlueprint("bp_friend_outreach", "Reach Out to a Friend", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "notes", 1.0, 3.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("friends", "social"), "Text, voice note, or invite for coffee"),
        LifeAtlasBlueprint("bp_quality_time", "Dedicated Partner / Family Time", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.CHECKLIST, LifeCadence.WEEKLY, 7, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("love", "presence"), "Phones away, shared meal or walk"),
        LifeAtlasBlueprint("bp_gift_ideas", "Gift Ideas & Preferences Vault", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("gifts", "thoughtful"), "Capture sizes, wishes & favorites year-round"),
        LifeAtlasBlueprint("bp_birthdays_check", "Upcoming Birthdays & Anniversaries", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.CADENCE_DUE, LifeCadence.MONTHLY, 30, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("dates", "care"), "Review next 30 days so nobody is missed"),
        LifeAtlasBlueprint("bp_gratitude_notes", "Thank-You / Appreciation Messages", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "sent", 1.0, 2.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("kindness"), "Specific appreciation to someone who helped"),
        LifeAtlasBlueprint("bp_pet_care", "Pet Vet, Flea & Grooming Log", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.CADENCE_DUE, LifeCadence.MONTHLY, 30, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("pet", "care"), "Preventatives, nails, annual shots"),
        LifeAtlasBlueprint("bp_mentor_circle", "Mentors & Peers Catch-Up", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.CADENCE_DUE, LifeCadence.MONTHLY, 30, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("network", "growth"), "Share updates and ask how to help"),
        LifeAtlasBlueprint("bp_community_act", "Community / Volunteering Hours", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.COUNTER, LifeCadence.MONTHLY, 30, "hrs", 1.0, 4.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("service", "impact"), "Local mutual aid, mentoring, giving"),
        LifeAtlasBlueprint("bp_shared_memories", "Shared Moments & Funny Quotes", LifeRealm.PEOPLE_FAMILY, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("memories", "family"), "Little moments worth remembering years later"),

        // 6. WORK & CRAFT (10)
        LifeAtlasBlueprint("bp_deep_work", "Deep Work Hours", LifeRealm.WORK_CRAFT, LifeTrackerType.METRIC, LifeCadence.DAILY, 1, "hrs", 0.5, 4.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("focus", "craft"), "Distraction-free maker blocks"),
        LifeAtlasBlueprint("bp_shipped_work", "Shipped Deliverables Log", LifeRealm.WORK_CRAFT, LifeTrackerType.COLLECTION, LifeCadence.WEEKLY, 7, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("brag-doc", "career"), "Concrete wins for reviews & portfolio"),
        LifeAtlasBlueprint("bp_side_project", "Personal Project Progress", LifeRealm.WORK_CRAFT, LifeTrackerType.MASTERY, LifeCadence.WEEKLY, 7, "%", 5.0, 100.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("build", "maker"), "Track milestone completion %"),
        LifeAtlasBlueprint("bp_writing_words", "Writing / Publishing Words", LifeRealm.WORK_CRAFT, LifeTrackerType.COUNTER, LifeCadence.DAILY, 1, "words", 250.0, 500.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("writing", "output"), "Essays, docs, newsletters, or book"),
        LifeAtlasBlueprint("bp_resume_portfolio", "Resume & Portfolio Refresh", LifeRealm.WORK_CRAFT, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("career", "renewal"), "Update projects, metrics & links"),
        LifeAtlasBlueprint("bp_meeting_cap", "Daily Meeting Load Cap", LifeRealm.WORK_CRAFT, LifeTrackerType.BUDGET_CAP, LifeCadence.DAILY, 1, "hrs", 0.5, 2.5, LifeDirection.LOWER_BETTER, LifePriority.SOMEDAY, listOf("focus", "cap"), "Protect maker time from calendar sprawl"),
        LifeAtlasBlueprint("bp_outreach_leads", "Client / Opportunity Outreach", LifeRealm.WORK_CRAFT, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "pings", 1.0, 5.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("career", "growth"), "Warm pitches, applications, or follow-ups"),
        LifeAtlasBlueprint("bp_retrospective", "Weekly Craft Post-Mortem", LifeRealm.WORK_CRAFT, LifeTrackerType.CHECKLIST, LifeCadence.WEEKLY, 7, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("review", "craft"), "What bottlenecked output this week?"),
        LifeAtlasBlueprint("bp_tools_shortcuts", "Tooling & Workflow Improvements", LifeRealm.WORK_CRAFT, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("leverage", "systems"), "Shortcuts, templates & automations built"),
        LifeAtlasBlueprint("bp_public_artifacts", "Published Artifacts / Demos", LifeRealm.WORK_CRAFT, LifeTrackerType.COUNTER, LifeCadence.MONTHLY, 30, "shipped", 1.0, 2.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("shipping"), "Finish and share publicly"),

        // 7. SKILLS & MASTERY (10)
        LifeAtlasBlueprint("bp_language_immersion", "Language Immersion & Vocab", LifeRealm.SKILLS_MASTERY, LifeTrackerType.MASTERY, LifeCadence.DAILY, 1, "min", 15.0, 100.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("language", "skill"), "Listening, speaking, spaced vocab"),
        LifeAtlasBlueprint("bp_music_instrument", "Instrument Deliberate Practice", LifeRealm.SKILLS_MASTERY, LifeTrackerType.MASTERY, LifeCadence.DAILY, 1, "min", 15.0, 100.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("music", "skill"), "Slow metronome reps + repertoire"),
        LifeAtlasBlueprint("bp_cooking_repertoire", "Signature Recipes Mastered", LifeRealm.SKILLS_MASTERY, LifeTrackerType.COLLECTION, LifeCadence.WEEKLY, 7, "dishes", 1.0, 25.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("cooking", "irl"), "Log dishes you can cook from memory"),
        LifeAtlasBlueprint("bp_typing_wpm", "Touch Typing Speed", LifeRealm.SKILLS_MASTERY, LifeTrackerType.METRIC, LifeCadence.WEEKLY, 7, "wpm", 2.0, 90.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("speed", "skill"), "Accuracy >= 97%"),
        LifeAtlasBlueprint("bp_public_speaking", "Speaking & Storytelling Reps", LifeRealm.SKILLS_MASTERY, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "reps", 1.0, 3.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("voice", "skill"), "2-min recorded or live explanation"),
        LifeAtlasBlueprint("bp_chess_elo", "Chess / Strategy Rating", LifeRealm.SKILLS_MASTERY, LifeTrackerType.METRIC, LifeCadence.WEEKLY, 7, "elo", 10.0, 1500.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("strategy", "game"), "Rapid rating + post-game blunder review"),
        LifeAtlasBlueprint("bp_drawing_studies", "Visual Art / Sketching Studies", LifeRealm.SKILLS_MASTERY, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "studies", 1.0, 5.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("art", "skill"), "Figure, perspective, or value sketches"),
        LifeAtlasBlueprint("bp_mobility_skill", "Mobility & Handstand / Flexibility", LifeRealm.SKILLS_MASTERY, LifeTrackerType.MASTERY, LifeCadence.DAILY, 1, "%", 2.0, 100.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("body", "skill"), "Joint range, splits, balance holds"),
        LifeAtlasBlueprint("bp_coding_katas", "Technical Drills & Architecture", LifeRealm.SKILLS_MASTERY, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "drills", 1.0, 4.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("engineering", "skill"), "Algorithms, debugging, system design"),
        LifeAtlasBlueprint("bp_first_aid_irl", "Practical Life & First-Aid Skills", LifeRealm.SKILLS_MASTERY, LifeTrackerType.MASTERY, LifeCadence.MONTHLY, 30, "%", 5.0, 100.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("irl", "resilience"), "CPR, knots, basic repairs, navigation"),

        // 8. KNOWLEDGE & IDEAS (10)
        LifeAtlasBlueprint("bp_mental_models", "Mental Models Vault", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COLLECTION, LifeCadence.WEEKLY, 7, "models", 1.0, 50.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("thinking", "knowledge"), "Capture model + real situation applied"),
        LifeAtlasBlueprint("bp_atomic_notes", "Atomic Knowledge Notes (Zettels)", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "notes", 1.0, 5.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("pkm", "knowledge"), "One distilled concept in your own words"),
        LifeAtlasBlueprint("bp_book_pages", "Deep Reading Pages", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COUNTER, LifeCadence.DAILY, 1, "pages", 10.0, 25.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("reading", "knowledge"), "Non-fiction or literature"),
        LifeAtlasBlueprint("bp_course_progress", "Active Course / Textbook Mastery", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.MASTERY, LifeCadence.WEEKLY, 7, "%", 5.0, 100.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("study", "course"), "Lectures + problem sets"),
        LifeAtlasBlueprint("bp_quotes_commonplace", "Commonplace Book (Quotes)", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("quotes", "wisdom"), "Passages worth revisiting"),
        LifeAtlasBlueprint("bp_research_papers", "Papers & Longform Essays Read", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COLLECTION, LifeCadence.WEEKLY, 7, "papers", 1.0, 2.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("research", "depth"), "Log key takeaway & open question"),
        LifeAtlasBlueprint("bp_vocabulary_words", "Precision Words & Concepts", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "words", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("lexicon", "knowledge"), "Words, idioms & domain jargon"),
        LifeAtlasBlueprint("bp_mistakes_lessons", "Decision & Mistake Ledger", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COLLECTION, LifeCadence.MONTHLY, 30, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("judgment", "wisdom"), "Decision made, assumptions & outcome"),
        LifeAtlasBlueprint("bp_curiosity_questions", "Open Questions & Rabbit Holes", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("curiosity"), "Questions to investigate later"),
        LifeAtlasBlueprint("bp_teach_others", "Explain-It-Simple Outputs", LifeRealm.KNOWLEDGE_IDEAS, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "explanations", 1.0, 2.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("feynman", "mastery"), "Teach a concept cleanly without jargon"),

        // 9. GEAR & INVENTORY (10)
        LifeAtlasBlueprint("bp_running_shoes", "Running Shoe Mileage", LifeRealm.GEAR_INVENTORY, LifeTrackerType.METRIC, LifeCadence.WEEKLY, 7, "km", 5.0, 600.0, LifeDirection.LOWER_BETTER, LifePriority.SOMEDAY, listOf("gear", "running"), "Retire shoes around 500-700 km"),
        LifeAtlasBlueprint("bp_loaned_items", "Loaned & Borrowed Items", LifeRealm.GEAR_INVENTORY, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("inventory", "irl"), "Books, tools, money lent or borrowed"),
        LifeAtlasBlueprint("bp_travel_kit", "Travel & Packing Checklist", LifeRealm.GEAR_INVENTORY, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("travel", "kit"), "Chargers, adapters, meds, passport"),
        LifeAtlasBlueprint("bp_emergency_kit", "Home Emergency & Go-Bag Check", LifeRealm.GEAR_INVENTORY, LifeTrackerType.CADENCE_DUE, LifeCadence.CUSTOM_DAYS, 180, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("safety", "kit"), "Water, flashlight, power bank, first aid"),
        LifeAtlasBlueprint("bp_consumables_restock", "Household Staples Restock", LifeRealm.GEAR_INVENTORY, LifeTrackerType.COLLECTION, LifeCadence.WEEKLY, 7, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("shopping", "home"), "Soap, coffee, batteries, filter cartridges"),
        LifeAtlasBlueprint("bp_toothbrush_head", "Toothbrush Head Swap", LifeRealm.GEAR_INVENTORY, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("hygiene", "renewal"), "Replace every 3 months"),
        LifeAtlasBlueprint("bp_wardrobe_audit", "Wardrobe & Unused Gear Purge", LifeRealm.GEAR_INVENTORY, LifeTrackerType.CADENCE_DUE, LifeCadence.CUSTOM_DAYS, 180, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("minimalism", "gear"), "Donate what wasn't worn in a year"),
        LifeAtlasBlueprint("bp_tech_health", "Devices & Battery Health Check", LifeRealm.GEAR_INVENTORY, LifeTrackerType.CADENCE_DUE, LifeCadence.QUARTERLY, 90, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("tech", "maintenance"), "OS updates, clean fans/ports, cables"),
        LifeAtlasBlueprint("bp_tool_chest", "Tools & Spare Parts Inventory", LifeRealm.GEAR_INVENTORY, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("tools", "home"), "Know what you already own before buying"),
        LifeAtlasBlueprint("bp_wishlist_cooldown", "30-Day Purchase Cooldown List", LifeRealm.GEAR_INVENTORY, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "$", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("minimalism", "money"), "Wait 30 days before buying wants"),

        // 10. FOOD & NUTRITION (10)
        LifeAtlasBlueprint("bp_protein_grams", "Daily Protein", LifeRealm.FOOD_NUTRITION, LifeTrackerType.METRIC, LifeCadence.DAILY, 1, "g", 10.0, 120.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("nutrition", "body"), "Whole-food protein target"),
        LifeAtlasBlueprint("bp_caffeine_cap", "Daily Caffeine Cap", LifeRealm.FOOD_NUTRITION, LifeTrackerType.BUDGET_CAP, LifeCadence.DAILY, 1, "mg", 50.0, 200.0, LifeDirection.LOWER_BETTER, LifePriority.ACTIVE, listOf("sleep", "cap"), "Cut off 8-10 hours before bed"),
        LifeAtlasBlueprint("bp_home_cooked", "Home-Cooked Meals", LifeRealm.FOOD_NUTRITION, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "meals", 1.0, 14.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("cooking", "health"), "Cooked at home instead of takeout"),
        LifeAtlasBlueprint("bp_veggies_fiber", "Fruit & Veggie Servings", LifeRealm.FOOD_NUTRITION, LifeTrackerType.COUNTER, LifeCadence.DAILY, 1, "servings", 1.0, 5.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("fiber", "nutrition"), "Color and micronutrients"),
        LifeAtlasBlueprint("bp_grocery_budget", "Weekly Grocery Spend", LifeRealm.FOOD_NUTRITION, LifeTrackerType.BUDGET_CAP, LifeCadence.WEEKLY, 7, "$", 10.0, 120.0, LifeDirection.LOWER_BETTER, LifePriority.ACTIVE, listOf("budget", "food"), "Keep pantry stocked without waste"),
        LifeAtlasBlueprint("bp_meal_prep", "Weekly Meal Prep Session", LifeRealm.FOOD_NUTRITION, LifeTrackerType.CHECKLIST, LifeCadence.WEEKLY, 7, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("prep", "food"), "Batch grains, proteins & washed greens"),
        LifeAtlasBlueprint("bp_sugar_cap", "Added Sugar Cap", LifeRealm.FOOD_NUTRITION, LifeTrackerType.BUDGET_CAP, LifeCadence.DAILY, 1, "g", 5.0, 25.0, LifeDirection.LOWER_BETTER, LifePriority.SOMEDAY, listOf("nutrition", "cap"), "Keep blood sugar steady"),
        LifeAtlasBlueprint("bp_alcohol_free", "Alcohol-Free Days", LifeRealm.FOOD_NUTRITION, LifeTrackerType.CHECKLIST, LifeCadence.DAILY, 1, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("clarity", "sleep"), "Protect deep sleep and recovery"),
        LifeAtlasBlueprint("bp_coffee_tea_tasting", "Coffee / Tea / Flavor Notes", LifeRealm.FOOD_NUTRITION, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("craft", "taste"), "Roasters, brew ratios & tasting notes"),
        LifeAtlasBlueprint("bp_restaurant_spots", "Favorite Local Food Spots", LifeRealm.FOOD_NUTRITION, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("places", "food"), "Must-order dishes & neighborhoods"),

        // 11. MEDIA & CULTURE (10)
        LifeAtlasBlueprint("bp_films_watched", "Films & Documentaries Log", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("cinema", "culture"), "Title, rating 1-5 & one-line takeaway"),
        LifeAtlasBlueprint("bp_albums_listened", "Full Albums Listened", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("music", "culture"), "Intentional front-to-back listening"),
        LifeAtlasBlueprint("bp_trails_hikes", "Trails, Parks & Hikes Explored", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.MONTHLY, 30, "km", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("outdoors", "places"), "Distance, views & season"),
        LifeAtlasBlueprint("bp_travel_atlas", "Cities & Places Visited", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("travel", "atlas"), "Highlights, stays & local gems"),
        LifeAtlasBlueprint("bp_museums_events", "Museums, Talks & Live Shows", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.MONTHLY, 30, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("art", "culture"), "Feed creative inspiration offline"),
        LifeAtlasBlueprint("bp_games_finished", "Games & Interactive Worlds", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("play", "culture"), "Log favorites, hours & thoughts"),
        LifeAtlasBlueprint("bp_podcasts_gems", "Standout Podcast Episodes", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("audio", "ideas"), "Only the episodes worth re-listening"),
        LifeAtlasBlueprint("bp_creative_sparks", "Aesthetic & Design Sparks", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.ANYTIME, 0, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("taste", "design"), "Typography, architecture, craft details"),
        LifeAtlasBlueprint("bp_scroll_cap", "Recreational Feed / Scroll Cap", LifeRealm.MEDIA_CULTURE, LifeTrackerType.BUDGET_CAP, LifeCadence.DAILY, 1, "min", 10.0, 45.0, LifeDirection.LOWER_BETTER, LifePriority.ACTIVE, listOf("attention", "cap"), "Keep passive scrolling bounded"),
        LifeAtlasBlueprint("bp_new_experiences", "First-Time Experiences This Year", LifeRealm.MEDIA_CULTURE, LifeTrackerType.COLLECTION, LifeCadence.MONTHLY, 30, "", 1.0, 12.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("novelty", "life"), "Expand subjective time with novelty"),

        // 12. MIND & STILLNESS (10)
        LifeAtlasBlueprint("bp_morning_sunlight", "Morning Outdoor Light", LifeRealm.MIND_STILLNESS, LifeTrackerType.CHECKLIST, LifeCadence.DAILY, 1, "min", 10.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("circadian", "calm"), "10 min daylight within 1 hr of waking"),
        LifeAtlasBlueprint("bp_digital_sunset", "Digital Sunset (Screens Off)", LifeRealm.MIND_STILLNESS, LifeTrackerType.CHECKLIST, LifeCadence.DAILY, 1, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("sleep", "calm"), "No feeds 60 min before bed"),
        LifeAtlasBlueprint("bp_nature_time", "Unplugged Nature Hours", LifeRealm.MIND_STILLNESS, LifeTrackerType.METRIC, LifeCadence.WEEKLY, 7, "hrs", 0.5, 3.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("nature", "mind"), "Trees, water, sky — no earbuds"),
        LifeAtlasBlueprint("bp_solitude_walk", "Phone-Free Thinking Walk", LifeRealm.MIND_STILLNESS, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "walks", 1.0, 3.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("clarity", "mind"), "Let ideas settle naturally"),
        LifeAtlasBlueprint("bp_boundaries_held", "Clear Boundaries Honored", LifeRealm.MIND_STILLNESS, LifeTrackerType.COLLECTION, LifeCadence.WEEKLY, 7, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("self-respect"), "Record a polite 'no' that protected energy"),
        LifeAtlasBlueprint("bp_clutter_purged", "Items Decluttered / Released", LifeRealm.MIND_STILLNESS, LifeTrackerType.COUNTER, LifeCadence.MONTHLY, 30, "items", 1.0, 10.0, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("minimalism", "space"), "Physical or digital friction removed"),
        LifeAtlasBlueprint("bp_sabbath_rest", "True Unstructured Rest Block", LifeRealm.MIND_STILLNESS, LifeTrackerType.CHECKLIST, LifeCadence.WEEKLY, 7, "", 1.0, 1.0, LifeDirection.HIGHER_BETTER, LifePriority.ESSENTIAL, listOf("rest", "recovery"), "Half-day with zero productivity pressure"),
        LifeAtlasBlueprint("bp_energy_drains", "Energy Givers vs. Drainers Log", LifeRealm.MIND_STILLNESS, LifeTrackerType.COLLECTION, LifeCadence.WEEKLY, 7, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("energy", "awareness"), "Spot patterns that charge or deplete you"),
        LifeAtlasBlueprint("bp_therapy_prep", "Therapy / Coaching Topics Vault", LifeRealm.MIND_STILLNESS, LifeTrackerType.COLLECTION, LifeCadence.BIWEEKLY, 14, "", 1.0, null, LifeDirection.HIGHER_BETTER, LifePriority.SOMEDAY, listOf("reflection", "mind"), "Capture thoughts between sessions"),
        LifeAtlasBlueprint("bp_creative_play", "Zero-Stakes Creative Play", LifeRealm.MIND_STILLNESS, LifeTrackerType.COUNTER, LifeCadence.WEEKLY, 7, "sessions", 1.0, 2.0, LifeDirection.HIGHER_BETTER, LifePriority.ACTIVE, listOf("joy", "play"), "Make something purely for delight")
    )

    val starterPacks: List<LifeAtlasStarterPack> = listOf(
        LifeAtlasStarterPack(
            id = "pack_irl_essentials",
            title = "IRL Adulting Essentials",
            subtitle = "Bills, renewals, backups, home reset, passwords & passport",
            blueprintIds = listOf(
                "bp_rent_bills", "bp_weekly_reset", "bp_device_backup",
                "bp_password_2fa", "bp_passport_id", "bp_subscription_audit",
                "bp_smoke_detectors", "bp_dental_check"
            )
        ),
        LifeAtlasStarterPack(
            id = "pack_health_fuel",
            title = "Body, Sleep & Fuel",
            subtitle = "Hydration, sleep, steps, protein, caffeine cap & morning light",
            blueprintIds = listOf(
                "bp_water", "bp_sleep_hours", "bp_steps",
                "bp_protein_grams", "bp_caffeine_cap", "bp_morning_sunlight",
                "bp_supplements", "bp_bloodwork"
            )
        ),
        LifeAtlasStarterPack(
            id = "pack_polymath",
            title = "Skills & Knowledge Polymath",
            subtitle = "Mental models, atomic notes, reading pages, deep work & skill drills",
            blueprintIds = listOf(
                "bp_deep_work", "bp_mental_models", "bp_atomic_notes",
                "bp_book_pages", "bp_language_immersion", "bp_public_speaking",
                "bp_mistakes_lessons", "bp_teach_others"
            )
        ),
        LifeAtlasStarterPack(
            id = "pack_money_calm",
            title = "Financial & Asset Calm",
            subtitle = "Emergency runway, savings, spend cap, net worth & warranties",
            blueprintIds = listOf(
                "bp_emergency_fund", "bp_savings_rate", "bp_net_worth",
                "bp_discretionary_cap", "bp_tax_folder", "bp_wishlist_cooldown"
            )
        ),
        LifeAtlasStarterPack(
            id = "pack_people_culture",
            title = "Relationships, Play & Culture",
            subtitle = "Family calls, friend check-ins, gift vault, films, trails & rest",
            blueprintIds = listOf(
                "bp_call_family", "bp_friend_outreach", "bp_gift_ideas",
                "bp_birthdays_check", "bp_films_watched", "bp_trails_hikes",
                "bp_sabbath_rest"
            )
        )
    )

    fun blueprintById(id: String): LifeAtlasBlueprint? = blueprints.firstOrNull { it.id == id }
}
