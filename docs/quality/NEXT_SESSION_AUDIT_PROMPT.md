# Next Session Comprehensive Audit & Verification Prompt

Copy and paste the prompt below at the start of your next session to perform a rigorous end-to-end verification, deep OS-level integration check, and gap-filling sweep across the Cairn native ecosystem codebase:

---

```text
Please conduct an exhaustive, zero-tolerance audit and verification sweep across the entire Cairn Native Android codebase (native/ and tests/) to ensure absolute production readiness, architectural integrity, zero logic gaps, and real-world usability. 

Please execute the following verification and repair phases step by step:

1. CODEBASE & CONTRACT AUDIT:
- Inspect all Room database schemas (AppDatabase v5, migration 4_5, entities, and JSON snapshots) to ensure zero schema drift, correct indices, and lossless encryption round-trips for companion stores and the ecosystem feed.
- Review EcosystemCascadeAndUndoEngine and SanctuaryViewModel state mutations to verify that every action across habits, workouts, reading, roadmap, systems, focus, recall, and reflection triggers correct cross-hub cascades, XP/coin rewards, and 1-tap undo snapshot ring buffers.
- Verify that all UI screens (Today, Insights, Reflect, Growth, Time Blocking, Reminders, Settings) adhere strictly to the Ink & Ember theme contract (zero raw colors or font weights outside ui/theme/).

2. DEEP OS-LEVEL & ALARM RELIABILITY AUDIT:
- Verify alarm scheduling, exact alarm permissions, foreground notification channels, and battery optimization bypass flows in native Java/Kotlin services (AlarmKlaxonPlayer, AlarmRingingService, HardAlarmActivity, AlarmScheduler) without violating locked alarm files or scripts/verify-alarm-lock.mjs.
- Ensure all alarm diagnostic event logging and recovery mechanisms operate reliably under simulated OS restrictions and background constraints.

3. GAP-FILLING & BUG-HUNTING:
- Scan for any stubbed data, placeholder logic, unconnected feature toggles, or incomplete UI dialog footers. Ensure every button has a working handler and proper touch feedback (>=48dp).
- Run `node scripts/verify-alarm-lock.mjs && npm test` and inspect all test suites (including kotlin-parity-and-contract.test.ts and WholeAppSynergyAndOverhaulTest.kt) to guarantee 100% test pass rates and zero syntax/compilation issues.

4. HANDOVER & REPAIR REPORT:
- Summarize any identified edge cases, minor regressions, or polish enhancements discovered, and implement instant, surgical fixes so the app is pristine, robust, and fully real-life usable.
```
