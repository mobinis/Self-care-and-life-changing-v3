package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Serializable
enum class SelfTestStatus {
    PASS,
    FAIL,
    NEEDS_ATTENTION,
    COULD_NOT_RUN,
    NOT_RUN
}

@Serializable
enum class GuidedAnswer {
    UNANSWERED,
    YES,
    NO,
    SKIP
}

@Serializable
enum class ChecklistStatus {
    NOT_TRIED,
    PASS,
    FAIL
}

enum class SelfTestFixAction {
    RUN_AUTO_TESTS,
    OPEN_NOTIFICATION_SETTINGS,
    REQUEST_NOTIFICATION_PERMISSION,
    OPEN_EXACT_ALARM_SETTINGS,
    OPEN_FULL_SCREEN_INTENT_SETTINGS,
    OPEN_HARD_CHANNEL_SETTINGS,
    OPEN_NORMAL_CHANNEL_SETTINGS,
    OPEN_BATTERY_OPTIMIZATION_SETTINGS,
    OPEN_SOUND_SETTINGS,
    OPEN_POWER_SAVER_SETTINGS,
    OPEN_APP_DETAILS_SETTINGS,
    ENSURE_WATCHDOG_WORK
}

@Serializable
data class SelfTestAutoResult(
    val id: String,
    val number: Int,
    val title: String,
    val status: SelfTestStatus = SelfTestStatus.NOT_RUN,
    val reason: String = "Not run yet — tap Run all automatic tests.",
    val checkedAtMs: Long = 0L,
    val fixActionName: String? = null,
    val fixLabel: String? = null
) {
    val fixAction: SelfTestFixAction?
        get() = fixActionName?.let { raw ->
            runCatching { SelfTestFixAction.valueOf(raw) }.getOrNull()
        }
}

@Serializable
data class GuidedQuestion(
    val id: String,
    val prompt: String,
    val answer: GuidedAnswer = GuidedAnswer.UNANSWERED,
    val answeredAtMs: Long = 0L
)

@Serializable
data class GuidedTestItem(
    val id: String,
    val number: Int,
    val title: String,
    val instructions: String,
    val actionLabel: String,
    val delaySeconds: Int = 0,
    val questions: List<GuidedQuestion> = emptyList(),
    val lastTriggeredAtMs: Long = 0L
) {
    val overallStatus: SelfTestStatus
        get() = SelfTestEngine.evaluateGuidedTestStatus(questions)
}

@Serializable
data class PhoneChecklistItem(
    val id: String,
    val number: Int,
    val title: String,
    val howTo: String,
    val status: ChecklistStatus = ChecklistStatus.NOT_TRIED,
    val note: String = "",
    val updatedAtMs: Long = 0L
)

@Serializable
data class RebootProbeState(
    val armedAtMs: Long = 0L,
    val expectedTriggerMs: Long = 0L,
    val uniqueKey: String = "__selftest_reboot_3m",
    val lastCheckedAtMs: Long = 0L,
    val summary: String = "Not armed yet."
)

@Serializable
data class PersistedSelfTestState(
    val lastAutoRunAtMs: Long = 0L,
    val autoResults: List<SelfTestAutoResult> = SelfTestEngine.defaultAutoCatalog(),
    val guidedTests: List<GuidedTestItem> = SelfTestEngine.defaultGuidedTests(),
    val checklist: List<PhoneChecklistItem> = SelfTestEngine.defaultPhoneChecklist(),
    val rebootProbe: RebootProbeState = RebootProbeState()
)

data class SelfTestSummary(
    val passed: Int,
    val failed: Int,
    val needMe: Int,
    val autoPassed: Int,
    val autoTotal: Int,
    val guidedPassed: Int,
    val guidedTotal: Int,
    val checklistPassed: Int,
    val checklistTotal: Int
) {
    val headline: String
        get() = "$passed passed, $failed failed, $needMe need me"
}

data class SelfTestDeviceInfoSnapshot(
    val versionName: String,
    val versionCode: Long,
    val androidRelease: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val timeZoneId: String,
    val localeTag: String,
    val buildInfoLine: String = ""
) {
    fun resolvedBuildInfoLine(): String = buildInfoLine.takeIf { it.isNotBlank() }
        ?: NativeBuildIdentity.formatBuildInfoLine(
            versionName = versionName,
            versionCode = versionCode,
            buildTimeUtc = "runtime",
            sourceHash = "runtime"
        )
}

@Serializable
data class SelfTestInspectorSnapshot(
    val capturedAtMs: Long = 0L,
    val nextSystemAlarmClockMs: Long? = null,
    val watchdogStates: List<String> = emptyList(),
    val activeRoomInstances: List<String> = emptyList(),
    val directBootInstanceCount: Int = 0,
    val directBootKeys: List<String> = emptyList(),
    val pendingSnoozeCount: Int = 0,
    val recentDriftSummary: String = "No timed trigger drift samples logged yet."
)

@Serializable
data class SelfTestJsonEventEntry(
    val timestampMs: Long,
    val timestampIso: String,
    val alarmId: String,
    val eventType: String,
    val detail: String
)

@Serializable
data class SelfTestJsonReport(
    val buildInfoLine: String = "",
    val generatedAtMs: Long,
    val generatedAtIso: String,
    val zeroPii: Boolean = true,
    val headline: String,
    val autoPassed: Int,
    val autoTotal: Int,
    val guidedPassed: Int,
    val guidedTotal: Int,
    val checklistPassed: Int,
    val checklistTotal: Int,
    val versionName: String,
    val versionCode: Long,
    val androidRelease: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val timeZoneId: String,
    val localeTag: String,
    val autoResults: List<SelfTestAutoResult>,
    val guidedTests: List<GuidedTestItem>,
    val checklistStatuses: List<String>,
    val rebootProbe: RebootProbeState,
    val inspector: SelfTestInspectorSnapshot? = null,
    val recentEvents: List<SelfTestJsonEventEntry>
)

object SelfTestEngine {

    const val CHECK_A01_INFO = "A01_APP_DEVICE_INFO"
    const val CHECK_A02_DB = "A02_DATABASE"
    const val CHECK_A03_DATASTORE = "A03_DATASTORE"
    const val CHECK_A04_BACKUP = "A04_ENCRYPTED_BACKUP"
    const val CHECK_A05_PIN = "A05_PIN_ROUNDTRIP"
    const val CHECK_A06_MATH = "A06_ALARM_MATH"
    const val CHECK_A07_SCHED = "A07_REAL_SCHEDULING"
    const val CHECK_A08_PERMS = "A08_PERMISSIONS_SETTINGS"
    const val CHECK_A09_WATCHDOG = "A09_WATCHDOG"
    const val CHECK_A10_RECEIVERS = "A10_RECEIVERS_DIRECT_BOOT"
    const val CHECK_A11_SOUND = "A11_DEFAULT_SOUND"
    const val CHECK_A12_EVENT_LOG = "A12_EVENT_LOG"
    const val CHECK_A13_STORAGE = "A13_STORAGE"

    const val GUIDED_B1_SCREEN_ON = "B1_RING_SCREEN_ON"
    const val GUIDED_B2_LOCKED = "B2_RING_LOCKED"
    const val GUIDED_B3_SWIPED = "B3_SWIPED_AWAY"
    const val GUIDED_B4_VIBRATION = "B4_VIBRATION"
    const val GUIDED_B5_NOTIFICATION = "B5_NOTIFICATION"
    const val GUIDED_B6_MISSED = "B6_MISSED_ALARM"

    const val CHECKLIST_C01_REBOOT_BEFORE_UNLOCK = "C01_REBOOT_BEFORE_UNLOCK"
    const val CHECKLIST_C02_REBOOT_AFTER_UNLOCK = "C02_REBOOT_AFTER_UNLOCK"

    fun defaultAutoCatalog(): List<SelfTestAutoResult> = listOf(
        SelfTestAutoResult(CHECK_A01_INFO, 1, "App & device info"),
        SelfTestAutoResult(CHECK_A02_DB, 2, "Room database read/write/delete"),
        SelfTestAutoResult(CHECK_A03_DATASTORE, 3, "Settings storage (DataStore)"),
        SelfTestAutoResult(CHECK_A04_BACKUP, 4, "Encrypted backup round trip (in memory)"),
        SelfTestAutoResult(CHECK_A05_PIN, 5, "PIN hash & verify round trip (test PIN)"),
        SelfTestAutoResult(CHECK_A06_MATH, 6, "Alarm time math (weekdays, month end, DST, TZ)"),
        SelfTestAutoResult(CHECK_A07_SCHED, 7, "Real scheduling (+1h AlarmClock & Direct Boot)"),
        SelfTestAutoResult(CHECK_A08_PERMS, 8, "Permissions, channels, battery, DND & volume"),
        SelfTestAutoResult(CHECK_A09_WATCHDOG, 9, "Watchdog periodic WorkManager job"),
        SelfTestAutoResult(CHECK_A10_RECEIVERS, 10, "Receivers & Direct Boot flags"),
        SelfTestAutoResult(CHECK_A11_SOUND, 11, "Default alarm sound resolves & prepares"),
        SelfTestAutoResult(CHECK_A12_EVENT_LOG, 12, "Alarm event log writable"),
        SelfTestAutoResult(CHECK_A13_STORAGE, 13, "Free storage & file write test")
    )

    fun defaultGuidedTests(): List<GuidedTestItem> = listOf(
        GuidedTestItem(
            id = GUIDED_B1_SCREEN_ON,
            number = 1,
            title = "Ring test (screen on, 10s)",
            instructions = "Keep phone unlocked and screen on. Wait 10s. Test Snooze, then wait/re-trigger Dismiss.",
            actionLabel = "Start 10s Screen-On Alarm",
            delaySeconds = 10,
            questions = listOf(
                GuidedQuestion("B1_Q1_LOUD", "Did it ring loudly?"),
                GuidedQuestion("B1_Q2_SCREEN", "Did the alarm screen show?"),
                GuidedQuestion("B1_Q3_DISMISS", "Does Dismiss work cleanly?"),
                GuidedQuestion("B1_Q4_SNOOZE", "Does Snooze work cleanly?")
            )
        ),
        GuidedTestItem(
            id = GUIDED_B2_LOCKED,
            number = 2,
            title = "Ring test (locked screen, 30s)",
            instructions = "Tap Start, immediately press power button to lock screen, and wait 30 seconds.",
            actionLabel = "Arm 30s Locked-Screen Alarm",
            delaySeconds = 30,
            questions = listOf(
                GuidedQuestion("B2_Q1_WOKE", "Did the screen turn on and show the alarm?")
            )
        ),
        GuidedTestItem(
            id = GUIDED_B3_SWIPED,
            number = 3,
            title = "Swiped-away test (60s)",
            instructions = "Tap Start, swipe Self-Care Hero away from Recents right away, and wait 60 seconds.",
            actionLabel = "Arm 60s Swiped-Away Alarm",
            delaySeconds = 60,
            questions = listOf(
                GuidedQuestion("B3_Q1_RANG", "Did it ring after swiping app away?")
            )
        ),
        GuidedTestItem(
            id = GUIDED_B4_VIBRATION,
            number = 4,
            title = "Vibration test",
            instructions = "Tap Start to play a 2-second alarm-usage vibration pulse.",
            actionLabel = "Play 2s Vibration",
            delaySeconds = 0,
            questions = listOf(
                GuidedQuestion("B4_Q1_VIBRATED", "Did you feel the vibration pattern?")
            )
        ),
        GuidedTestItem(
            id = GUIDED_B5_NOTIFICATION,
            number = 5,
            title = "Notification test (reminder channel)",
            instructions = "Tap Start to post a standard high-priority reminder notification now.",
            actionLabel = "Post Test Reminder Notification",
            delaySeconds = 0,
            questions = listOf(
                GuidedQuestion("B5_Q1_SHOWN", "Did the reminder notification appear?")
            )
        ),
        GuidedTestItem(
            id = GUIDED_B6_MISSED,
            number = 6,
            title = "Missed-alarm test (10s trigger, 12s auto-timeout)",
            instructions = "Tap Start and leave the ringing alarm untouched (~22s total). Verify it silences and posts a Missed Alarm notification.",
            actionLabel = "Start Missed-Alarm Test",
            delaySeconds = 22,
            questions = listOf(
                GuidedQuestion("B6_Q1_MISSED_NOTIF", "Did a 'Missed alarm' notification appear?")
            )
        )
    )

    fun defaultPhoneChecklist(): List<PhoneChecklistItem> = listOf(
        PhoneChecklistItem(
            id = CHECKLIST_C01_REBOOT_BEFORE_UNLOCK,
            number = 1,
            title = "Reboot before unlock",
            howTo = "Enable an alarm 3-5 minutes ahead (or use 'Set 3-Min Reboot Alarm' below), restart your phone, and stay on the lockscreen WITHOUT unlocking PIN/biometrics until after trigger time."
        ),
        PhoneChecklistItem(
            id = CHECKLIST_C02_REBOOT_AFTER_UNLOCK,
            number = 2,
            title = "Reboot after unlock (3-min probe)",
            howTo = "Tap 'Set 3-Min Reboot Alarm', immediately reboot your phone, unlock it once it boots, wait ~3 min to confirm it rings, then tap 'Check Reboot Log'."
        ),
        PhoneChecklistItem(
            id = "C03_DND_ON",
            number = 3,
            title = "Do Not Disturb on",
            howTo = "Turn on phone Do Not Disturb, run Guided B1 (+10s alarm), and verify the hard alarm rings loudly and shows full-screen."
        ),
        PhoneChecklistItem(
            id = "C04_BATTERY_SAVER_ON",
            number = 4,
            title = "Battery saver on",
            howTo = "Enable OS Battery Saver, run Guided B2 (+30s locked-screen alarm), lock the phone, and verify wake & ringtone."
        ),
        PhoneChecklistItem(
            id = "C05_AIRPLANE_MODE",
            number = 5,
            title = "Airplane mode",
            howTo = "Turn on Airplane Mode and run Guided B1. Confirm 100% offline AlarmManager scheduling and local audio playback work normally."
        ),
        PhoneChecklistItem(
            id = "C06_CHANGE_TIMEZONE",
            number = 6,
            title = "Change time zone",
            howTo = "With a recurring alarm enabled, change phone time zone in Android Date & Time settings (e.g. +3h), return here, and check the next trigger / event log."
        ),
        PhoneChecklistItem(
            id = "C07_CHANGE_CLOCK",
            number = 7,
            title = "Change the clock",
            howTo = "Turn off Automatic Time, shift system clock forward/back by 1h, wait 5s, and check Health Check / event log to confirm TIME_SET rescheduled without double-firing."
        ),
        PhoneChecklistItem(
            id = "C08_PHONE_CALL",
            number = 8,
            title = "Phone call during an alarm",
            howTo = "Receive or place a voice call while a hard test alarm triggers. Confirm audio focus handles the call gracefully without crashing."
        ),
        PhoneChecklistItem(
            id = "C09_NOTIFICATIONS_OFF",
            number = 9,
            title = "Notifications off",
            howTo = "Disable Notifications in Android App Info, re-run automatic checks, confirm Check #8 fails with a Fix button, then re-enable."
        ),
        PhoneChecklistItem(
            id = "C10_EXACT_ALARM_OFF",
            number = 10,
            title = "Exact alarm permission off",
            howTo = "Revoke Alarms & reminders permission in Android Settings, re-run Check #7/#8 to confirm honest warning, test safe fallback, then re-allow."
        ),
        PhoneChecklistItem(
            id = "C11_TWO_SAME_MINUTE",
            number = 11,
            title = "Two alarms in the same minute",
            howTo = "Schedule two enabled hard alarms for the exact same HH:MM. Verify one rings and the superseded one posts a 'Missed alarm' notice."
        ),
        PhoneChecklistItem(
            id = "C12_UPGRADE_KEEPS_DATA",
            number = 12,
            title = "Install over an older build keeps my data",
            howTo = "Add a test habit or note, install a newer APK signed with the same key without uninstalling, and confirm all data & PIN remain intact."
        )
    )

    fun mergeWithCatalog(loaded: PersistedSelfTestState): PersistedSelfTestState {
        val loadedAutoById = loaded.autoResults.associateBy { it.id }
        val mergedAuto = defaultAutoCatalog().map { def ->
            val old = loadedAutoById[def.id]
            if (old != null) old.copy(number = def.number, title = def.title) else def
        }

        val loadedGuidedById = loaded.guidedTests.associateBy { it.id }
        val mergedGuided = defaultGuidedTests().map { def ->
            val old = loadedGuidedById[def.id]
            if (old == null) {
                def
            } else {
                val oldQs = old.questions.associateBy { it.id }
                def.copy(
                    lastTriggeredAtMs = old.lastTriggeredAtMs,
                    questions = def.questions.map { dq ->
                        val oq = oldQs[dq.id]
                        if (oq != null) dq.copy(answer = oq.answer, answeredAtMs = oq.answeredAtMs) else dq
                    }
                )
            }
        }

        val loadedChecklistById = loaded.checklist.associateBy { it.id }
        val mergedChecklist = defaultPhoneChecklist().map { def ->
            val old = loadedChecklistById[def.id]
            if (old != null) {
                def.copy(status = old.status, note = old.note, updatedAtMs = old.updatedAtMs)
            } else {
                def
            }
        }

        return loaded.copy(
            autoResults = mergedAuto,
            guidedTests = mergedGuided,
            checklist = mergedChecklist
        )
    }

    fun evaluateGuidedTestStatus(questions: List<GuidedQuestion>): SelfTestStatus {
        if (questions.isEmpty()) return SelfTestStatus.NOT_RUN
        if (questions.any { it.answer == GuidedAnswer.NO }) return SelfTestStatus.FAIL
        if (questions.any { it.answer == GuidedAnswer.UNANSWERED }) return SelfTestStatus.NOT_RUN
        if (questions.all { it.answer == GuidedAnswer.YES }) return SelfTestStatus.PASS
        // All answered, mix of YES and SKIP or all SKIP -> needs user attention
        return SelfTestStatus.NEEDS_ATTENTION
    }

    fun evaluateAppDeviceInfo(
        info: SelfTestDeviceInfoSnapshot,
        nowMs: Long
    ): SelfTestAutoResult {
        val hasCore = info.versionName.isNotBlank() && info.sdkInt >= 26 && info.model.isNotBlank() && info.timeZoneId.isNotBlank()
        val detail = "${info.resolvedBuildInfoLine()} | Android ${info.androidRelease} (API ${info.sdkInt}) | ${info.manufacturer} ${info.model} | TZ=${info.timeZoneId} | Locale=${info.localeTag}"
        return SelfTestAutoResult(
            id = CHECK_A01_INFO,
            number = 1,
            title = "App & device info",
            status = if (hasCore) SelfTestStatus.PASS else SelfTestStatus.COULD_NOT_RUN,
            reason = if (hasCore) detail else "Device or build metadata unavailable ($detail).",
            checkedAtMs = nowMs
        )
    }

    fun evaluateDatabaseProbe(
        schemaVersion: Int,
        writeOk: Boolean,
        readMatched: Boolean,
        deleteCleaned: Boolean,
        errorMessage: String?,
        nowMs: Long
    ): SelfTestAutoResult {
        val status: SelfTestStatus
        val reason: String
        when {
            errorMessage != null -> {
                status = if (errorMessage.contains("locked", ignoreCase = true)) SelfTestStatus.COULD_NOT_RUN else SelfTestStatus.FAIL
                reason = "Room v$schemaVersion error: $errorMessage"
            }
            writeOk && readMatched && deleteCleaned -> {
                status = SelfTestStatus.PASS
                reason = "Room schema v$schemaVersion write, read & cleanup verified (zero real rows touched)."
            }
            else -> {
                status = SelfTestStatus.FAIL
                reason = "Room schema v$schemaVersion probe failed (write=$writeOk, read=$readMatched, cleanup=$deleteCleaned)."
            }
        }
        return SelfTestAutoResult(CHECK_A02_DB, 2, "Room database read/write/delete", status, reason, nowMs)
    }

    fun evaluateDataStoreProbe(
        writeReadMatched: Boolean,
        cleanedUp: Boolean,
        errorMessage: String?,
        nowMs: Long
    ): SelfTestAutoResult {
        val (status, reason) = when {
            errorMessage != null -> SelfTestStatus.COULD_NOT_RUN to "DataStore probe could not run: $errorMessage"
            writeReadMatched && cleanedUp -> SelfTestStatus.PASS to "DataStore probe key write, read & delete succeeded."
            else -> SelfTestStatus.FAIL to "DataStore round trip mismatch (matched=$writeReadMatched, cleaned=$cleanedUp)."
        }
        return SelfTestAutoResult(CHECK_A03_DATASTORE, 3, "Settings storage (DataStore)", status, reason, nowMs)
    }

    fun runEncryptedBackupMemoryTest(
        nowMs: Long,
        iterations: Int = EncryptedBackupCodec.PBKDF2_ITERATIONS
    ): SelfTestAutoResult {
        return try {
            val probeState = SeedDataFactory.createInitialState().copy(
                coins = 4321,
                lastVisitDate = "2026-11-19"
            )
            val pass = "sc-test-pass-#2026"
            val archive = EncryptedBackupCodec.encryptBackupArchive(
                state = probeState,
                passphrase = pass,
                iterations = iterations,
                nowMs = nowMs
            )
            val decrypted = EncryptedBackupCodec.decryptBackupArchive(archive, pass, currentState = null)
            val matchesCoins = decrypted.valid && decrypted.parsedState?.coins == 4321 &&
                decrypted.parsedState?.nodes?.size == probeState.nodes.size

            val wrongPassRes = EncryptedBackupCodec.decryptBackupArchive(archive, "wrong-password", currentState = null)
            val wrongRejected = !wrongPassRes.valid

            val tampered = archive.copyOf().also { bytes ->
                val idx = bytes.size - 1
                bytes[idx] = (bytes[idx].toInt() xor 0xFF).toByte()
            }
            val tamperRes = EncryptedBackupCodec.decryptBackupArchive(tampered, pass, currentState = null)
            val tamperRejected = !tamperRes.valid

            if (matchesCoins && wrongRejected && tamperRejected) {
                SelfTestAutoResult(
                    CHECK_A04_BACKUP,
                    4,
                    "Encrypted backup round trip (in memory)",
                    SelfTestStatus.PASS,
                    "In-memory AES-256-GCM ($iterations KDF) matched state; wrong password & tamper rejected.",
                    nowMs
                )
            } else {
                SelfTestAutoResult(
                    CHECK_A04_BACKUP,
                    4,
                    "Encrypted backup round trip (in memory)",
                    SelfTestStatus.FAIL,
                    "Backup crypto check failed (match=$matchesCoins, wrongRej=$wrongRejected, tamperRej=$tamperRejected).",
                    nowMs
                )
            }
        } catch (err: Throwable) {
            SelfTestAutoResult(
                CHECK_A04_BACKUP,
                4,
                "Encrypted backup round trip (in memory)",
                SelfTestStatus.FAIL,
                "Backup round-trip exception: ${err.message ?: err::class.java.simpleName}",
                nowMs
            )
        }
    }

    fun runPinRoundTripTest(nowMs: Long): SelfTestAutoResult {
        return try {
            val syntheticPin = "7391"
            val hash = PinSecurity.hashPin(syntheticPin)
            val correctOk = PinSecurity.verifyPin(syntheticPin, hash)
            val wrongRejected = !PinSecurity.verifyPin("0000", hash)
            val malformedRejected = !PinSecurity.verifyPin(syntheticPin, "v2$999$00$11")
            if (hash.startsWith("v2$") && correctOk && wrongRejected && malformedRejected) {
                SelfTestAutoResult(
                    CHECK_A05_PIN,
                    5,
                    "PIN hash & verify round trip (test PIN)",
                    SelfTestStatus.PASS,
                    "Synthetic PBKDF2 PIN verified; wrong PIN & malformed hash rejected (real PIN untouched).",
                    nowMs
                )
            } else {
                SelfTestAutoResult(
                    CHECK_A05_PIN,
                    5,
                    "PIN hash & verify round trip (test PIN)",
                    SelfTestStatus.FAIL,
                    "PIN crypto check failed (ok=$correctOk, wrongRej=$wrongRejected, malRej=$malformedRejected).",
                    nowMs
                )
            }
        } catch (err: Throwable) {
            SelfTestAutoResult(
                CHECK_A05_PIN,
                5,
                "PIN hash & verify round trip (test PIN)",
                SelfTestStatus.FAIL,
                "PIN crypto exception: ${err.message ?: err::class.java.simpleName}",
                nowMs
            )
        }
    }

    fun runAlarmMathCasesOnDevice(nowMs: Long): SelfTestAutoResult {
        return try {
            val utc = ZoneId.of("UTC")
            // 1. Weekday wrap: Fri 14:00 -> Mon/Wed/Fri (days 1,3,5 in JS Sun=0..Sat=6) must jump to Monday 09:00
            val fridayNow = ZonedDateTime.of(2026, 11, 20, 14, 0, 0, 0, utc) // Friday
            val weekdayAlarm = MultiDayAlarm(
                id = "math_weekday",
                label = "Weekday wrap",
                times = listOf("09:00"),
                intervalDays = 1,
                startDate = "2026-11-01",
                enabled = true,
                daysOfWeek = listOf(1, 3, 5)
            )
            val nextWeekday = AlarmNextTriggerCalculator.computeNextTriggerMs(
                weekdayAlarm,
                fridayNow.toInstant().toEpochMilli(),
                zoneId = utc
            )
            val expectedMonday = ZonedDateTime.of(2026, 11, 23, 9, 0, 0, 0, utc).toInstant().toEpochMilli()

            // 2. Month end / leap day rollover: Feb 28 2024 10:00 -> Feb 29 2024 08:00
            val leapBefore = ZonedDateTime.of(2024, 2, 28, 10, 0, 0, 0, utc)
            val dailyLeapAlarm = MultiDayAlarm(
                id = "math_leap",
                label = "Leap day",
                times = listOf("08:00"),
                intervalDays = 1,
                startDate = "2024-02-01",
                enabled = true
            )
            val nextLeap = AlarmNextTriggerCalculator.computeNextTriggerMs(
                dailyLeapAlarm,
                leapBefore.toInstant().toEpochMilli(),
                zoneId = utc
            )
            val expectedLeap = ZonedDateTime.of(2024, 2, 29, 8, 0, 0, 0, utc).toInstant().toEpochMilli()

            // 3. DST spring-forward gap (America/New_York 2026-03-08 02:30 jumps to 03:30 EDT)
            val nyZone = ZoneId.of("America/New_York")
            val preDst = ZonedDateTime.of(2026, 3, 8, 1, 0, 0, 0, nyZone)
            val dstAlarm = MultiDayAlarm(
                id = "math_dst",
                label = "DST spring",
                times = listOf("02:30"),
                intervalDays = 1,
                startDate = "2026-03-01",
                enabled = true
            )
            val nextDstMs = AlarmNextTriggerCalculator.computeNextTriggerMs(
                dstAlarm,
                preDst.toInstant().toEpochMilli(),
                zoneId = nyZone
            )
            val dstZdt = nextDstMs?.let { Instant.ofEpochMilli(it).atZone(nyZone) }
            val dstValid = dstZdt != null && dstZdt.toLocalDate().toString() == "2026-03-08" && dstZdt.hour == 3

            // 4. Timezone shift: 09:00 in Asia/Tokyo vs UTC
            val tokyo = ZoneId.of("Asia/Tokyo")
            val tzMoment = ZonedDateTime.of(2026, 11, 19, 8, 0, 0, 0, tokyo)
            val tzNext = AlarmNextTriggerCalculator.computeNextTriggerMs(
                dailyLeapAlarm.copy(id = "math_tz", startDate = "2026-11-19", times = listOf("09:00")),
                tzMoment.toInstant().toEpochMilli(),
                zoneId = tokyo
            )
            val expectedTokyo = ZonedDateTime.of(2026, 11, 19, 9, 0, 0, 0, tokyo).toInstant().toEpochMilli()

            val allOk = nextWeekday == expectedMonday &&
                nextLeap == expectedLeap &&
                dstValid &&
                tzNext == expectedTokyo

            if (allOk) {
                SelfTestAutoResult(
                    CHECK_A06_MATH,
                    6,
                    "Alarm time math (weekdays, month end, DST, TZ)",
                    SelfTestStatus.PASS,
                    "4/4 cases exact: weekday wrap, Feb 29 leap rollover, NY DST gap, and Asia/Tokyo TZ shift.",
                    nowMs
                )
            } else {
                SelfTestAutoResult(
                    CHECK_A06_MATH,
                    6,
                    "Alarm time math (weekdays, month end, DST, TZ)",
                    SelfTestStatus.FAIL,
                    "Math mismatch (wk=${nextWeekday == expectedMonday}, leap=${nextLeap == expectedLeap}, dst=$dstValid, tz=${tzNext == expectedTokyo}).",
                    nowMs
                )
            }
        } catch (err: Throwable) {
            SelfTestAutoResult(
                CHECK_A06_MATH,
                6,
                "Alarm time math (weekdays, month end, DST, TZ)",
                SelfTestStatus.FAIL,
                "Alarm math exception: ${err.message ?: err::class.java.simpleName}",
                nowMs
            )
        }
    }

    fun evaluateRealSchedulingResult(
        canScheduleExact: Boolean,
        pendingIntentCreated: Boolean,
        expectedTriggerMs: Long,
        nextAlarmClockMs: Long?,
        roomCopyPresent: Boolean,
        directBootCopyPresent: Boolean,
        cleanedUp: Boolean,
        errorMessage: String?,
        nowMs: Long
    ): SelfTestAutoResult {
        if (errorMessage != null) {
            return SelfTestAutoResult(
                CHECK_A07_SCHED,
                7,
                "Real scheduling (+1h AlarmClock & Direct Boot)",
                SelfTestStatus.COULD_NOT_RUN,
                "Scheduling probe could not run: $errorMessage",
                nowMs,
                if (!canScheduleExact) SelfTestFixAction.OPEN_EXACT_ALARM_SETTINGS.name else null,
                if (!canScheduleExact) "Allow Exact Alarms" else null
            )
        }
        if (!canScheduleExact) {
            return SelfTestAutoResult(
                CHECK_A07_SCHED,
                7,
                "Real scheduling (+1h AlarmClock & Direct Boot)",
                SelfTestStatus.NEEDS_ATTENTION,
                "Exact alarm permission is OFF (PI=$pendingIntentCreated, Room=$roomCopyPresent, DirectBoot=$directBootCopyPresent, cleaned=$cleanedUp).",
                nowMs,
                SelfTestFixAction.OPEN_EXACT_ALARM_SETTINGS.name,
                "Allow Exact Alarms"
            )
        }
        val clockMatchesProbe = nextAlarmClockMs != null &&
            kotlin.math.abs(nextAlarmClockMs - expectedTriggerMs) <= 5_000L
        val earlierClockMasked = nextAlarmClockMs != null && nextAlarmClockMs < expectedTriggerMs - 5_000L

        val status: SelfTestStatus
        val reason: String
        var fixAction: SelfTestFixAction? = null
        var fixLabel: String? = null

        when {
            !pendingIntentCreated || !roomCopyPresent || !directBootCopyPresent || !cleanedUp -> {
                status = SelfTestStatus.FAIL
                reason = "Missing persistence after scheduling (PI=$pendingIntentCreated, nextClock=${nextAlarmClockMs != null}, Room=$roomCopyPresent, DirectBoot=$directBootCopyPresent, cleaned=$cleanedUp)."
            }
            clockMatchesProbe -> {
                status = SelfTestStatus.PASS
                reason = "1h test alarm confirmed in getNextAlarmClock(), Room, & Direct Boot store, then cancelled."
            }
            earlierClockMasked -> {
                status = SelfTestStatus.NEEDS_ATTENTION
                reason = "PendingIntent, Room & Direct Boot verified, but an earlier system/real alarm masks getNextAlarmClock()."
            }
            else -> {
                status = SelfTestStatus.FAIL
                reason = "AlarmManager.getNextAlarmClock() returned ${nextAlarmClockMs ?: "null"} instead of probe timestamp."
                fixAction = SelfTestFixAction.OPEN_EXACT_ALARM_SETTINGS
                fixLabel = "Check Exact Alarm"
            }
        }
        return SelfTestAutoResult(
            id = CHECK_A07_SCHED,
            number = 7,
            title = "Real scheduling (+1h AlarmClock & Direct Boot)",
            status = status,
            reason = reason,
            checkedAtMs = nowMs,
            fixActionName = fixAction?.name,
            fixLabel = fixLabel
        )
    }

    data class PermissionAuditSignals(
        val sdkInt: Int,
        val exactAlarmGranted: Boolean,
        val notificationsGranted: Boolean,
        val systemNotificationsEnabled: Boolean,
        val fullScreenIntentGranted: Boolean,
        val hardChannelUsable: Boolean,
        val normalChannelUsable: Boolean,
        val hardBypassDnd: Boolean,
        val ignoringBatteryOptimizations: Boolean,
        val backgroundRestricted: Boolean,
        val alarmVolumeLevel: Int,
        val alarmVolumeMax: Int,
        val dndActive: Boolean,
        val powerSaveActive: Boolean
    )

    fun evaluatePermissionsAndSettings(
        signals: PermissionAuditSignals,
        nowMs: Long
    ): SelfTestAutoResult {
        val blockers = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        var fixAction: SelfTestFixAction? = null
        var fixLabel: String? = null

        fun setFix(action: SelfTestFixAction, label: String) {
            if (fixAction == null) {
                fixAction = action
                fixLabel = label
            }
        }

        if (!signals.notificationsGranted) {
            blockers.add("POST_NOTIFICATIONS denied")
            setFix(
                if (signals.sdkInt >= 33) SelfTestFixAction.REQUEST_NOTIFICATION_PERMISSION
                else SelfTestFixAction.OPEN_NOTIFICATION_SETTINGS,
                "Allow Notifications"
            )
        }
        if (!signals.systemNotificationsEnabled) {
            blockers.add("OS notifications disabled")
            setFix(SelfTestFixAction.OPEN_NOTIFICATION_SETTINGS, "Enable Notifications")
        }
        if (!signals.exactAlarmGranted) {
            blockers.add("Exact alarms OFF")
            setFix(SelfTestFixAction.OPEN_EXACT_ALARM_SETTINGS, "Allow Exact Alarms")
        }
        if (!signals.hardChannelUsable) {
            blockers.add("Hard alarm channel missing/muted")
            setFix(SelfTestFixAction.OPEN_HARD_CHANNEL_SETTINGS, "Fix Alarm Channel")
        }
        if (!signals.normalChannelUsable) {
            blockers.add("Reminder channel missing/muted")
            setFix(SelfTestFixAction.OPEN_NORMAL_CHANNEL_SETTINGS, "Fix Reminder Channel")
        }
        if (!signals.fullScreenIntentGranted) {
            warnings.add("Full-screen alerts OFF")
            setFix(SelfTestFixAction.OPEN_FULL_SCREEN_INTENT_SETTINGS, "Allow Full-Screen")
        }
        if (signals.alarmVolumeLevel <= 0) {
            warnings.add("Alarm volume is 0")
            setFix(SelfTestFixAction.OPEN_SOUND_SETTINGS, "Raise Alarm Volume")
        }
        if (!signals.ignoringBatteryOptimizations || signals.backgroundRestricted) {
            warnings.add(
                if (signals.backgroundRestricted) "Background restricted"
                else "Battery optimization active"
            )
            setFix(
                if (signals.backgroundRestricted) SelfTestFixAction.OPEN_APP_DETAILS_SETTINGS
                else SelfTestFixAction.OPEN_BATTERY_OPTIMIZATION_SETTINGS,
                "Fix Battery Mode"
            )
        }
        if (signals.dndActive && !signals.hardBypassDnd) {
            warnings.add("DND ON & alarm channel bypass OFF")
            setFix(SelfTestFixAction.OPEN_HARD_CHANNEL_SETTINGS, "Allow DND Bypass")
        }

        val status = when {
            blockers.isNotEmpty() -> SelfTestStatus.FAIL
            warnings.isNotEmpty() -> SelfTestStatus.NEEDS_ATTENTION
            else -> SelfTestStatus.PASS
        }
        val reason = when {
            blockers.isNotEmpty() -> "Blocked: ${(blockers + warnings).joinToString(", ")}."
            warnings.isNotEmpty() -> "Core granted, needs attention: ${warnings.joinToString(", ")}."
            else -> "Exact, notifications, FSI, channels, battery exempt, DND${if (signals.dndActive) " bypassed" else " clear"}, vol ${signals.alarmVolumeLevel}/${signals.alarmVolumeMax}."
        }
        return SelfTestAutoResult(
            id = CHECK_A08_PERMS,
            number = 8,
            title = "Permissions, channels, battery, DND & volume",
            status = status,
            reason = reason,
            checkedAtMs = nowMs,
            fixActionName = fixAction?.name,
            fixLabel = fixLabel
        )
    }

    fun evaluateWatchdogWorkInfo(
        enqueuedStates: List<String>,
        errorMessage: String?,
        nowMs: Long
    ): SelfTestAutoResult {
        if (errorMessage != null) {
            return SelfTestAutoResult(
                CHECK_A09_WATCHDOG,
                9,
                "Watchdog periodic WorkManager job",
                SelfTestStatus.COULD_NOT_RUN,
                "WorkManager query could not run: $errorMessage",
                nowMs,
                SelfTestFixAction.ENSURE_WATCHDOG_WORK.name,
                "Enqueue Watchdog"
            )
        }
        val active = enqueuedStates.any { it == "ENQUEUED" || it == "RUNNING" || it == "BLOCKED" }
        return if (active) {
            SelfTestAutoResult(
                CHECK_A09_WATCHDOG,
                9,
                "Watchdog periodic WorkManager job",
                SelfTestStatus.PASS,
                "15m periodic AlarmWatchdogWorker enqueued (states=${enqueuedStates.joinToString(",")}).",
                nowMs
            )
        } else {
            SelfTestAutoResult(
                CHECK_A09_WATCHDOG,
                9,
                "Watchdog periodic WorkManager job",
                SelfTestStatus.FAIL,
                "Periodic watchdog missing or cancelled (states=${enqueuedStates.ifEmpty { listOf("NONE") }.joinToString(",")}).",
                nowMs,
                SelfTestFixAction.ENSURE_WATCHDOG_WORK.name,
                "Enqueue Watchdog"
            )
        }
    }

    data class ReceiverManifestSignals(
        val hasBootCompleted: Boolean,
        val hasLockedBootCompleted: Boolean,
        val hasTimeSet: Boolean,
        val hasTimezoneChanged: Boolean,
        val hasPackageReplaced: Boolean,
        val bootReceiverDirectBootAware: Boolean,
        val alarmReceiverDirectBootAware: Boolean,
        val ringingServiceDirectBootAware: Boolean,
        val hardActivityDirectBootAware: Boolean
    )

    fun evaluateReceiversAndDirectBoot(
        signals: ReceiverManifestSignals?,
        errorMessage: String?,
        nowMs: Long
    ): SelfTestAutoResult {
        if (signals == null || errorMessage != null) {
            return SelfTestAutoResult(
                CHECK_A10_RECEIVERS,
                10,
                "Receivers & Direct Boot flags",
                SelfTestStatus.COULD_NOT_RUN,
                "PackageManager inspection could not run: ${errorMessage ?: "null result"}",
                nowMs
            )
        }
        val missing = buildList {
            if (!signals.hasBootCompleted) add("BOOT_COMPLETED")
            if (!signals.hasLockedBootCompleted) add("LOCKED_BOOT_COMPLETED")
            if (!signals.hasTimeSet) add("TIME_SET")
            if (!signals.hasTimezoneChanged) add("TIMEZONE_CHANGED")
            if (!signals.hasPackageReplaced) add("MY_PACKAGE_REPLACED")
            if (!signals.bootReceiverDirectBootAware) add("BootReceiver.directBootAware")
            if (!signals.alarmReceiverDirectBootAware) add("AlarmReceiver.directBootAware")
            if (!signals.ringingServiceDirectBootAware) add("RingingService.directBootAware")
            if (!signals.hardActivityDirectBootAware) add("HardAlarmActivity.directBootAware")
        }
        return if (missing.isEmpty()) {
            SelfTestAutoResult(
                CHECK_A10_RECEIVERS,
                10,
                "Receivers & Direct Boot flags",
                SelfTestStatus.PASS,
                "All 5 system actions & 4 directBootAware flags confirmed via PackageManager.",
                nowMs
            )
        } else {
            SelfTestAutoResult(
                CHECK_A10_RECEIVERS,
                10,
                "Receivers & Direct Boot flags",
                SelfTestStatus.FAIL,
                "Missing manifest registration or directBootAware: ${missing.joinToString(", ")}.",
                nowMs
            )
        }
    }

    fun evaluateDefaultAlarmSound(
        resolvedUriString: String?,
        mediaPlayerPrepared: Boolean,
        durationMs: Int,
        errorMessage: String?,
        nowMs: Long
    ): SelfTestAutoResult {
        val (status, reason) = when {
            resolvedUriString.isNullOrBlank() ->
                SelfTestStatus.COULD_NOT_RUN to "No default TYPE_ALARM / TYPE_RINGTONE URI configured on device."
            mediaPlayerPrepared ->
                SelfTestStatus.PASS to "Resolved & prepared alarm sound ($resolvedUriString, ${durationMs}ms)."
            else ->
                SelfTestStatus.FAIL to "Failed preparing alarm sound ($resolvedUriString): ${errorMessage ?: "unknown"}."
        }
        return SelfTestAutoResult(
            id = CHECK_A11_SOUND,
            number = 11,
            title = "Default alarm sound resolves & prepares",
            status = status,
            reason = reason,
            checkedAtMs = nowMs,
            fixActionName = if (status != SelfTestStatus.PASS) SelfTestFixAction.OPEN_SOUND_SETTINGS.name else null,
            fixLabel = if (status != SelfTestStatus.PASS) "Sound Settings" else null
        )
    }

    fun evaluateAlarmEventLogProbe(
        writeAndReadOk: Boolean,
        totalRowsAfterCleanup: Int,
        cleanedUp: Boolean,
        errorMessage: String?,
        nowMs: Long
    ): SelfTestAutoResult {
        val (status, reason) = when {
            errorMessage != null ->
                SelfTestStatus.COULD_NOT_RUN to "Event log check could not run: $errorMessage"
            writeAndReadOk && cleanedUp ->
                SelfTestStatus.PASS to "alarm_events insert, query & cleanup passed ($totalRowsAfterCleanup real events logged)."
            else ->
                SelfTestStatus.FAIL to "alarm_events probe failed (rw=$writeAndReadOk, cleaned=$cleanedUp)."
        }
        return SelfTestAutoResult(CHECK_A12_EVENT_LOG, 12, "Alarm event log writable", status, reason, nowMs)
    }

    fun evaluateStorageAndFileProbe(
        freeBytes: Long?,
        fileRoundTripOk: Boolean,
        cleanedUp: Boolean,
        errorMessage: String?,
        nowMs: Long
    ): SelfTestAutoResult {
        if (freeBytes == null || errorMessage != null) {
            return SelfTestAutoResult(
                CHECK_A13_STORAGE,
                13,
                "Free storage & file write test",
                SelfTestStatus.COULD_NOT_RUN,
                "Storage check could not run: ${errorMessage ?: "unavailable"}",
                nowMs
            )
        }
        val freeMb = freeBytes / (1024L * 1024L)
        val lowSpace = freeMb < 50L
        val status = when {
            !fileRoundTripOk || !cleanedUp -> SelfTestStatus.FAIL
            lowSpace -> SelfTestStatus.NEEDS_ATTENTION
            else -> SelfTestStatus.PASS
        }
        val reason = when (status) {
            SelfTestStatus.PASS -> "${freeMb} MiB free in app storage; temp file write/read/delete succeeded."
            SelfTestStatus.NEEDS_ATTENTION -> "Low storage (${freeMb} MiB free < 50 MiB); file write probe passed."
            else -> "App storage write/read/delete probe failed (${freeMb} MiB free, ok=$fileRoundTripOk, clean=$cleanedUp)."
        }
        return SelfTestAutoResult(CHECK_A13_STORAGE, 13, "Free storage & file write test", status, reason, nowMs)
    }

    fun evaluateReboot3MinLog(
        armedAtMs: Long,
        expectedTriggerMs: Long,
        events: List<AlarmEventDiagnosticPolicy.DiagnosticEventRow>,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        if (armedAtMs <= 0L) return "Not armed yet."
        val sinceArmed = events.filter { it.timestampMs >= armedAtMs }
        val bootEvents = sinceArmed.filter {
            it.alarmId == "boot_receiver" && it.eventType == AlarmEventDiagnosticPolicy.EVENT_RESCHEDULED
        }
        val lockedBoot = bootEvents.firstOrNull { it.detail.contains("LOCKED_BOOT_COMPLETED") }
        val unlockedBoot = bootEvents.firstOrNull {
            it.detail.contains("BOOT_COMPLETED") && !it.detail.contains("LOCKED_BOOT_COMPLETED") ||
                it.detail.contains("QUICKBOOT_POWERON")
        }
        val rescheduled = unlockedBoot ?: lockedBoot ?: bootEvents.firstOrNull()
        val fired = sinceArmed.firstOrNull {
            it.alarmId.contains("selftest_reboot_3m") &&
                (it.eventType == AlarmEventDiagnosticPolicy.EVENT_FIRED ||
                    it.eventType == AlarmEventDiagnosticPolicy.EVENT_RINGING_STARTED)
        }
        val missed = sinceArmed.firstOrNull {
            it.alarmId.contains("selftest_reboot_3m") && it.eventType == AlarmEventDiagnosticPolicy.EVENT_MISSED
        }
        val targetStr = formatShortTime(expectedTriggerMs, zoneId)
        val bootFlags = "LockedBoot=${lockedBoot != null};Boot=${unlockedBoot != null}"
        return when {
            fired != null ->
                "FIRED after reboot! Boot reschedule=${rescheduled != null} ($bootFlags) | Triggered at ${formatShortTime(fired.timestampMs, zoneId)}."
            missed != null ->
                "MISSED (${missed.detail}) at ${formatShortTime(missed.timestampMs, zoneId)}. Boot reschedule=${rescheduled != null} ($bootFlags)."
            nowMs < expectedTriggerMs ->
                "Armed for $targetStr (${((expectedTriggerMs - nowMs) / 1000L).coerceAtLeast(0L)}s left). $bootFlags."
            rescheduled != null ->
                "BootReceiver rescheduled (${rescheduled.detail}; $bootFlags), but no fired event logged after $targetStr yet."
            else ->
                "Past $targetStr with neither BootReceiver reschedule nor fired event found in log yet."
        }
    }

    fun computeSummary(state: PersistedSelfTestState): SelfTestSummary {
        val autoPassed = state.autoResults.count { it.status == SelfTestStatus.PASS }
        val autoFailed = state.autoResults.count { it.status == SelfTestStatus.FAIL }
        val autoNeedMe = state.autoResults.count {
            it.status == SelfTestStatus.NEEDS_ATTENTION ||
                it.status == SelfTestStatus.COULD_NOT_RUN ||
                it.status == SelfTestStatus.NOT_RUN
        }

        val guidedStatuses = state.guidedTests.map { it.overallStatus }
        val guidedPassed = guidedStatuses.count { it == SelfTestStatus.PASS }
        val guidedFailed = guidedStatuses.count { it == SelfTestStatus.FAIL }
        val guidedNeedMe = guidedStatuses.count {
            it != SelfTestStatus.PASS && it != SelfTestStatus.FAIL
        }

        val checklistPassed = state.checklist.count { it.status == ChecklistStatus.PASS }
        val checklistFailed = state.checklist.count { it.status == ChecklistStatus.FAIL }
        val checklistNeedMe = state.checklist.count { it.status == ChecklistStatus.NOT_TRIED }

        return SelfTestSummary(
            passed = autoPassed + guidedPassed + checklistPassed,
            failed = autoFailed + guidedFailed + checklistFailed,
            needMe = autoNeedMe + guidedNeedMe + checklistNeedMe,
            autoPassed = autoPassed,
            autoTotal = state.autoResults.size,
            guidedPassed = guidedPassed,
            guidedTotal = state.guidedTests.size,
            checklistPassed = checklistPassed,
            checklistTotal = state.checklist.size
        )
    }

    fun formatCopyReport(
        deviceInfo: SelfTestDeviceInfoSnapshot,
        state: PersistedSelfTestState,
        events: List<AlarmEventDiagnosticPolicy.DiagnosticEventRow>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        maxEvents: Int = 100
    ): String {
        val summary = computeSummary(state)
        val sb = StringBuilder()
        sb.appendLine(deviceInfo.resolvedBuildInfoLine())
        sb.appendLine("=== Self-Care Hero Device Self-Test & Checklist Report (Zero Personal Text) ===")
        sb.appendLine("Generated: ${formatFullTime(nowMs, zoneId)}")
        sb.appendLine("Summary: ${summary.headline} (Auto ${summary.autoPassed}/${summary.autoTotal}, Guided ${summary.guidedPassed}/${summary.guidedTotal}, Checklist ${summary.checklistPassed}/${summary.checklistTotal})")
        sb.appendLine("App: v${deviceInfo.versionName} (build ${deviceInfo.versionCode})")
        sb.appendLine("Device: ${deviceInfo.manufacturer} ${deviceInfo.model} | Android ${deviceInfo.androidRelease} (API ${deviceInfo.sdkInt})")
        sb.appendLine("TimeZone: ${deviceInfo.timeZoneId} | Locale: ${deviceInfo.localeTag}")
        sb.appendLine()
        sb.appendLine("--- A) Automatic Checks (${state.autoResults.size}) ---")
        state.autoResults.forEach { r ->
            val ts = if (r.checkedAtMs > 0L) formatFullTime(r.checkedAtMs, zoneId) else "never"
            sb.appendLine("A${r.number}. ${r.title}: ${r.status.name} [$ts] — ${r.reason}")
        }
        sb.appendLine()
        sb.appendLine("--- B) Guided Live Tests (${state.guidedTests.size}) ---")
        state.guidedTests.forEach { g ->
            val trigTs = if (g.lastTriggeredAtMs > 0L) formatFullTime(g.lastTriggeredAtMs, zoneId) else "not triggered"
            sb.appendLine("B${g.number}. ${g.title}: ${g.overallStatus.name} [last=$trigTs]")
            g.questions.forEach { q ->
                val ansTs = if (q.answeredAtMs > 0L) formatFullTime(q.answeredAtMs, zoneId) else "-"
                sb.appendLine("   - ${q.prompt} -> ${q.answer.name} [$ansTs]")
            }
        }
        sb.appendLine()
        sb.appendLine("--- C) My Phone Checklist (${state.checklist.size}) ---")
        state.checklist.forEach { item ->
            val ts = if (item.updatedAtMs > 0L) formatFullTime(item.updatedAtMs, zoneId) else "-"
            val noteSuffix = if (item.id == CHECKLIST_C02_REBOOT_AFTER_UNLOCK && state.rebootProbe.armedAtMs > 0L) {
                " | rebootProbe=${state.rebootProbe.summary}"
            } else {
                ""
            }
            val safeNoteTag = if (item.note.isNotBlank()) " | hasNote=true(len=${item.note.trim().length})" else ""
            sb.appendLine("C${item.number}. ${item.title}: ${item.status.name} [$ts]$safeNoteTag$noteSuffix")
        }
        sb.appendLine()
        val cappedEvents = events.take(maxEvents.coerceIn(1, 100))
        sb.appendLine("--- D) Last ${cappedEvents.size} Alarm Events (technical IDs only, zero PII) ---")
        if (cappedEvents.isEmpty()) {
            sb.appendLine("  (none)")
        } else {
            cappedEvents.forEach { ev ->
                val ts = formatFullTime(ev.timestampMs, zoneId)
                val safeId = AlarmEventDiagnosticPolicy.sanitizeAlarmId(ev.alarmId)
                val safeType = AlarmEventDiagnosticPolicy.normalizeEventType(ev.eventType)
                val safeDetail = AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail(ev.detail)
                val detSuffix = if (safeDetail.isNotBlank()) " | $safeDetail" else ""
                sb.appendLine("  [$ts] $safeType ($safeId)$detSuffix")
            }
        }
        return sb.toString().trimEnd()
    }

    fun summarizeRecentTriggerDrift(
        events: List<AlarmEventDiagnosticPolicy.DiagnosticEventRow>
    ): String {
        val driftRegex = Regex("""driftMs=(-?\d+)""")
        val samples = events.mapNotNull { row ->
            if (AlarmEventDiagnosticPolicy.normalizeEventType(row.eventType) != AlarmEventDiagnosticPolicy.EVENT_FIRED) {
                null
            } else {
                driftRegex.find(row.detail)?.groupValues?.getOrNull(1)?.toLongOrNull()
            }
        }
        if (samples.isEmpty()) {
            return "No timed trigger drift samples logged yet (run 5s/15s/60s firing test)."
        }
        val latest = samples.first()
        val avg = samples.sum() / samples.size
        val minVal = samples.minOrNull() ?: latest
        val maxVal = samples.maxOrNull() ?: latest
        return "${samples.size} sample(s): latest=${latest}ms, avg=${avg}ms, range=${minVal}..${maxVal}ms"
    }

    fun formatMarkdownReport(
        deviceInfo: SelfTestDeviceInfoSnapshot,
        state: PersistedSelfTestState,
        events: List<AlarmEventDiagnosticPolicy.DiagnosticEventRow>,
        inspector: SelfTestInspectorSnapshot? = null,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        maxEvents: Int = 100
    ): String {
        val summary = computeSummary(state)
        val sb = StringBuilder()
        sb.appendLine(deviceInfo.resolvedBuildInfoLine())
        sb.appendLine("# Self-Care Hero Native Diagnostics Report (Zero PII)")
        sb.appendLine()
        sb.appendLine("- **Build Identity:** ${deviceInfo.resolvedBuildInfoLine()}")
        sb.appendLine("- **Generated:** ${formatFullTime(nowMs, zoneId)}")
        sb.appendLine("- **Summary:** ${summary.headline} (Auto ${summary.autoPassed}/${summary.autoTotal}, Guided ${summary.guidedPassed}/${summary.guidedTotal}, Checklist ${summary.checklistPassed}/${summary.checklistTotal})")
        sb.appendLine("- **App:** v${deviceInfo.versionName} (build ${deviceInfo.versionCode})")
        sb.appendLine("- **Device:** ${deviceInfo.manufacturer} ${deviceInfo.model} | Android ${deviceInfo.androidRelease} (API ${deviceInfo.sdkInt})")
        sb.appendLine("- **TimeZone / Locale:** ${deviceInfo.timeZoneId} | ${deviceInfo.localeTag}")
        sb.appendLine()
        if (inspector != null) {
            sb.appendLine("## Live Schedule Inspector")
            sb.appendLine("- **Next AlarmClock:** ${inspector.nextSystemAlarmClockMs?.let { formatFullTime(it, zoneId) } ?: "none"}")
            sb.appendLine("- **Watchdog States:** ${inspector.watchdogStates.ifEmpty { listOf("NONE") }.joinToString(", ")}")
            sb.appendLine("- **Active Room Instances:** ${inspector.activeRoomInstances.size}")
            sb.appendLine("- **Direct Boot Snapshot:** ${inspector.directBootInstanceCount} instance(s)")
            sb.appendLine("- **Pending Snoozes:** ${inspector.pendingSnoozeCount}")
            sb.appendLine("- **Trigger Drift:** ${inspector.recentDriftSummary}")
            sb.appendLine()
        }
        sb.appendLine("## A) Automatic Device Checks (${state.autoResults.size})")
        sb.appendLine("| # | Check | Status | Checked | Detail |")
        sb.appendLine("|---|---|---|---|---|")
        state.autoResults.forEach { r ->
            val ts = if (r.checkedAtMs > 0L) formatFullTime(r.checkedAtMs, zoneId) else "never"
            sb.appendLine("| A${r.number} | ${r.title.replace("|", "/")} | ${r.status.name} | $ts | ${r.reason.replace("|", "/")} |")
        }
        sb.appendLine()
        sb.appendLine("## B) Guided Live Phone Tests (${state.guidedTests.size})")
        state.guidedTests.forEach { g ->
            val trigTs = if (g.lastTriggeredAtMs > 0L) formatFullTime(g.lastTriggeredAtMs, zoneId) else "not triggered"
            sb.appendLine("- **B${g.number}. ${g.title}**: `${g.overallStatus.name}` (last: $trigTs)")
            g.questions.forEach { q ->
                sb.appendLine("  - ${q.prompt} -> `${q.answer.name}`")
            }
        }
        sb.appendLine()
        sb.appendLine("## C) My Phone Checklist (${state.checklist.size})")
        state.checklist.forEach { item ->
            val ts = if (item.updatedAtMs > 0L) formatFullTime(item.updatedAtMs, zoneId) else "-"
            val safeNoteTag = if (item.note.isNotBlank()) " | hasNote=true(len=${item.note.trim().length})" else ""
            sb.appendLine("- **C${item.number}. ${item.title}**: `${item.status.name}` ($ts)$safeNoteTag")
        }
        sb.appendLine()
        val cappedEvents = events.take(maxEvents.coerceIn(1, 100))
        sb.appendLine("## D) Last ${cappedEvents.size} Alarm Events (Technical Only, Zero PII)")
        if (cappedEvents.isEmpty()) {
            sb.appendLine("_None_")
        } else {
            cappedEvents.forEach { ev ->
                val ts = formatFullTime(ev.timestampMs, zoneId)
                val safeId = AlarmEventDiagnosticPolicy.sanitizeAlarmId(ev.alarmId)
                val safeType = AlarmEventDiagnosticPolicy.normalizeEventType(ev.eventType)
                val safeDetail = AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail(ev.detail)
                val detSuffix = if (safeDetail.isNotBlank()) " — $safeDetail" else ""
                sb.appendLine("- `$ts` **$safeType** (`$safeId`)$detSuffix")
            }
        }
        return sb.toString().trimEnd()
    }

    private val prettyExportJson: Json = Json(SanctuaryJson) {
        prettyPrint = true
    }

    fun formatJsonReport(
        deviceInfo: SelfTestDeviceInfoSnapshot,
        state: PersistedSelfTestState,
        events: List<AlarmEventDiagnosticPolicy.DiagnosticEventRow>,
        inspector: SelfTestInspectorSnapshot? = null,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        maxEvents: Int = 100
    ): String {
        val summary = computeSummary(state)
        val cappedEvents = events.take(maxEvents.coerceIn(1, 100)).map { ev ->
            SelfTestJsonEventEntry(
                timestampMs = ev.timestampMs,
                timestampIso = Instant.ofEpochMilli(ev.timestampMs).toString(),
                alarmId = AlarmEventDiagnosticPolicy.sanitizeAlarmId(ev.alarmId),
                eventType = AlarmEventDiagnosticPolicy.normalizeEventType(ev.eventType),
                detail = AlarmEventDiagnosticPolicy.sanitizeTechnicalDetail(ev.detail)
            )
        }
        // Never export free-form checklist personal notes in shareable JSON
        val sanitizedChecklist = state.checklist.map { item ->
            val noteFlag = if (item.note.isNotBlank()) ";hasNote=true(len=${item.note.trim().length})" else ""
            "C${item.number}:${item.id}:${item.status.name}$noteFlag"
        }
        val payload = SelfTestJsonReport(
            buildInfoLine = deviceInfo.resolvedBuildInfoLine(),
            generatedAtMs = nowMs,
            generatedAtIso = Instant.ofEpochMilli(nowMs).toString(),
            headline = summary.headline,
            autoPassed = summary.autoPassed,
            autoTotal = summary.autoTotal,
            guidedPassed = summary.guidedPassed,
            guidedTotal = summary.guidedTotal,
            checklistPassed = summary.checklistPassed,
            checklistTotal = summary.checklistTotal,
            versionName = deviceInfo.versionName,
            versionCode = deviceInfo.versionCode,
            androidRelease = deviceInfo.androidRelease,
            sdkInt = deviceInfo.sdkInt,
            manufacturer = deviceInfo.manufacturer,
            model = deviceInfo.model,
            timeZoneId = deviceInfo.timeZoneId,
            localeTag = deviceInfo.localeTag,
            autoResults = state.autoResults,
            guidedTests = state.guidedTests,
            checklistStatuses = sanitizedChecklist,
            rebootProbe = state.rebootProbe,
            inspector = inspector,
            recentEvents = cappedEvents
        )
        return prettyExportJson.encodeToString(payload)
    }

    private fun formatFullTime(epochMs: Long, zoneId: ZoneId): String = runCatching {
        Instant.ofEpochMilli(epochMs).atZone(zoneId).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"))
    }.getOrDefault(epochMs.toString())

    private fun formatShortTime(epochMs: Long, zoneId: ZoneId): String = runCatching {
        Instant.ofEpochMilli(epochMs).atZone(zoneId).format(DateTimeFormatter.ofPattern("HH:mm:ss"))
    }.getOrDefault(epochMs.toString())
}
