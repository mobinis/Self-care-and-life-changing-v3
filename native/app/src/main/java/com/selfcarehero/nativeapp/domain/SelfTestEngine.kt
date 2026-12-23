package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    val reason: String = "Not run yet — tap Run everything or Run automatic tests.",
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
    val deepAlarmResults: List<SelfTestAutoResult> = SelfTestEngine.defaultDeepAlarmCatalog(),
    val featureCoverage: List<FeatureCoverageResult> = FeatureTestRegistryEngine.defaultCatalog(),
    val screenTourResults: List<ScreenTourEntry> = SelfTestEngine.defaultScreenTourCatalog(),
    val guidedTests: List<GuidedTestItem> = SelfTestEngine.defaultGuidedTests(),
    val checklist: List<PhoneChecklistItem> = SelfTestEngine.defaultPhoneChecklist(),
    val rebootProbe: RebootProbeState = RebootProbeState(),
    val lastCrashSummary: String? = null
)

data class SelfTestSummary(
    val passed: Int,
    val failed: Int,
    val needMe: Int,
    val autoPassed: Int,
    val autoTotal: Int,
    val deepPassed: Int,
    val deepTotal: Int,
    val featureCovered: Int,
    val featureTotal: Int,
    val featurePassed: Int,
    val featureFailed: Int,
    val tourPassed: Int,
    val tourTotal: Int,
    val guidedPassed: Int,
    val guidedTotal: Int,
    val checklistPassed: Int,
    val checklistTotal: Int,
    val skipped: Int = 0,
    val blocked: Int = 0,
    val notRun: Int = 0,
    val inconclusive: Int = 0,
    val routeContractsCount: Int = QaContractRegistry.ROUTE_CONTRACTS.size,
    val hubContractsCount: Int = QaContractRegistry.GROWTH_HUB_CONTRACTS.size
) {
    val headline: String
        get() = "$passed passed, $failed failed, $needMe need me"

    val detailedCountsLine: String
        get() = "pass=$passed · fail=$failed · skip=$skipped · blocked=$blocked · notRun=$notRun · inconclusive=$inconclusive"

    val fullChecklistHeadline: String
        get() {
            val notCovered = (featureTotal - featureCovered).coerceAtLeast(0)
            return "$featureTotal features: $featureCovered covered, $notCovered NOT COVERED; $passed passed, $failed failed, $needMe need me"
        }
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
    val recentDriftSummary: String = "No timed trigger drift samples logged yet.",
    val vaultDriftSummary: String = "Not checked yet."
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
    val fullChecklistHeadline: String = "",
    val autoPassed: Int,
    val autoTotal: Int,
    val deepPassed: Int = 0,
    val deepTotal: Int = 20,
    val featureCovered: Int = 0,
    val featureTotal: Int = 32,
    val featurePassed: Int = 0,
    val tourPassed: Int = 0,
    val tourTotal: Int = 8,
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
    val deepAlarmResults: List<SelfTestAutoResult> = emptyList(),
    val featureCoverage: List<FeatureCoverageResult> = emptyList(),
    val screenTourResults: List<ScreenTourEntry> = emptyList(),
    val guidedTests: List<GuidedTestItem>,
    val checklistStatuses: List<String>,
    val rebootProbe: RebootProbeState,
    val inspector: SelfTestInspectorSnapshot? = null,
    val recentEvents: List<SelfTestJsonEventEntry>,
    val lastCrashSummary: String? = null,
    val limitationsDisclosure: String = QaContractRegistry.ON_DEVICE_LIMITATION_DISCLOSURE,
    val passedCount: Int = 0,
    val failedCount: Int = 0,
    val skippedCount: Int = 0,
    val blockedCount: Int = 0,
    val notRunCount: Int = 0,
    val inconclusiveCount: Int = 0,
    val routeContractsCount: Int = QaContractRegistry.ROUTE_CONTRACTS.size,
    val hubContractsCount: Int = QaContractRegistry.GROWTH_HUB_CONTRACTS.size,
    val openFindings: List<QaFindingRecord> = emptyList()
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

    // 20 Deep Alarm Tests (Checklist Section 2.1: AD1..AD20)
    const val CHECK_AD01 = "AD01_REAL_ALARM_CLOCK_1H"
    const val CHECK_AD02 = "AD02_INSTANCE_STATE_MACHINE"
    const val CHECK_AD03 = "AD03_DIRECT_BOOT_STORE"
    const val CHECK_AD04 = "AD04_PACKAGE_RECEIVERS_DIRECT_BOOT"
    const val CHECK_AD05 = "AD05_BOOT_RESCHEDULE_SIM"
    const val CHECK_AD06 = "AD06_WATCHDOG_REPAIR"
    const val CHECK_AD07 = "AD07_TIME_MATH_COMPLETE"
    const val CHECK_AD08 = "AD08_MISSED_DETECTION_NOTIF"
    const val CHECK_AD09 = "AD09_CHANNEL_HEALTH_RECREATE"
    const val CHECK_AD10 = "AD10_PERMISSION_POLICY_LIVE"
    const val CHECK_AD11 = "AD11_AUDIO_FOCUS_ROUTE"
    const val CHECK_AD12 = "AD12_VIBRATOR_PATTERN"
    const val CHECK_AD13 = "AD13_FSI_KEYGUARD"
    const val CHECK_AD14 = "AD14_SILENT_FGS_PROBE"
    const val CHECK_AD15 = "AD15_WAKELOCK_TIMEOUT"
    const val CHECK_AD16 = "AD16_SNOOZE_REPO_REOPEN"
    const val CHECK_AD17 = "AD17_SAME_MINUTE_COLLISION"
    const val CHECK_AD18 = "AD18_EVENT_LOG_RETENTION"
    const val CHECK_AD19 = "AD19_BATTERY_STANDBY_DOZE"
    const val CHECK_AD20 = "AD20_RESTORE_RESCHEDULE_SIM"

    // 20 Guided Live Phone Tests (Checklist Section 2.4: GD1..GD20)
    const val GUIDED_GD01_SCREEN_ON = "GD01_RING_SCREEN_ON"
    const val GUIDED_GD02_LOCKED = "GD02_RING_LOCKED"
    const val GUIDED_GD03_SWIPED = "GD03_SWIPED_AWAY"
    const val GUIDED_GD04_DND = "GD04_DND_ON"
    const val GUIDED_GD05_BATTERY_SAVER = "GD05_BATTERY_SAVER"
    const val GUIDED_GD06_SCREEN_OFF_5M = "GD06_SCREEN_OFF_5M"
    const val GUIDED_GD07_REBOOT_BEFORE_UNLOCK = "GD07_REBOOT_BEFORE_UNLOCK"
    const val GUIDED_GD08_REBOOT_AFTER_UNLOCK = "GD08_REBOOT_AFTER_UNLOCK"
    const val GUIDED_GD09_TIMEZONE = "GD09_CHANGE_TIMEZONE"
    const val GUIDED_GD10_CLOCK_CHANGE = "GD10_CHANGE_CLOCK"
    const val GUIDED_GD11_AIRPLANE = "GD11_AIRPLANE_MODE"
    const val GUIDED_GD12_PHONE_CALL = "GD12_PHONE_CALL"
    const val GUIDED_GD13_BLUETOOTH = "GD13_BLUETOOTH_AUDIO"
    const val GUIDED_GD14_SAME_MINUTE = "GD14_TWO_SAME_MINUTE"
    const val GUIDED_GD15_NOTIFS_OFF = "GD15_NOTIFICATIONS_OFF"
    const val GUIDED_GD16_EXACT_OFF = "GD16_EXACT_ALARM_OFF"
    const val GUIDED_GD17_VOL_ZERO = "GD17_ALARM_VOLUME_ZERO"
    const val GUIDED_GD18_VIBRATION = "GD18_VIBRATION"
    const val GUIDED_GD19_REMINDER_ACTIONS = "GD19_REMINDER_NOTIF_ACTIONS"
    const val GUIDED_GD20_UPGRADE_KEEP_DATA = "GD20_INSTALL_OVER_BUILD"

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

    fun defaultDeepAlarmCatalog(): List<SelfTestAutoResult> = listOf(
        SelfTestAutoResult(CHECK_AD01, 1, "AD1: Real 1h AlarmClock schedule & cancel"),
        SelfTestAutoResult(CHECK_AD02, 2, "AD2: Room alarm_instances state machine & invalid guard"),
        SelfTestAutoResult(CHECK_AD03, 3, "AD3: Device-protected store round trip & corrupt JSON recovery"),
        SelfTestAutoResult(CHECK_AD04, 4, "AD4: PackageManager receivers (6 actions) & Direct Boot flags"),
        SelfTestAutoResult(CHECK_AD05, 5, "AD5: Boot reschedule simulation with fixed clock"),
        SelfTestAutoResult(CHECK_AD06, 6, "AD6: Watchdog repair of missing AlarmManager trigger"),
        SelfTestAutoResult(CHECK_AD07, 7, "AD7: Extended time math (DST, TZ, leap, month-end, interval, per-day)"),
        SelfTestAutoResult(CHECK_AD08, 8, "AD8: Missed-alarm overdue detection & single tagged notice"),
        SelfTestAutoResult(CHECK_AD09, 9, "AD9: Notification channels importance, sound & test channel recreate"),
        SelfTestAutoResult(CHECK_AD10, 10, "AD10: Live permission policy & values snapshot"),
        SelfTestAutoResult(CHECK_AD11, 11, "AD11: Audio focus, USAGE_ALARM stream, volume > 0 & BT/wired check"),
        SelfTestAutoResult(CHECK_AD12, 12, "AD12: Vibrator hardware & waveform pattern check"),
        SelfTestAutoResult(CHECK_AD13, 13, "AD13: Full-screen intent permission & KeyguardManager state"),
        SelfTestAutoResult(CHECK_AD14, 14, "AD14: Silent foreground service test (mediaPlayback, 1s)"),
        SelfTestAutoResult(CHECK_AD15, 15, "AD15: PARTIAL_WAKE_LOCK timed acquire & clean release"),
        SelfTestAutoResult(CHECK_AD16, 16, "AD16: Snooze persistence survives repository re-open"),
        SelfTestAutoResult(CHECK_AD17, 17, "AD17: Same-minute alarm collision deterministic priority"),
        SelfTestAutoResult(CHECK_AD18, 18, "AD18: Alarm event log writes & 2000-row retention cap"),
        SelfTestAutoResult(CHECK_AD19, 19, "AD19: Battery optimization, standby bucket & Doze state"),
        SelfTestAutoResult(CHECK_AD20, 20, "AD20: Post-restore reschedule routine rebuilds empty schedule")
    )

    fun defaultScreenTourCatalog(): List<ScreenTourEntry> = listOf(
        ScreenTourEntry("today", "Home (Today)"),
        ScreenTourEntry("timeblocking", "Time Blocking"),
        ScreenTourEntry("growth", "Growth Hub"),
        ScreenTourEntry("insights", "Insights"),
        ScreenTourEntry("reflect", "Reflect"),
        ScreenTourEntry("urge", "Urge Surfing"),
        ScreenTourEntry("reminders", "Alarms & Reminders"),
        ScreenTourEntry("settings", "Settings")
    )

    fun defaultGuidedTests(): List<GuidedTestItem> = listOf(
        GuidedTestItem(
            id = GUIDED_GD01_SCREEN_ON,
            number = 1,
            title = "GD1: Ring with screen on (10s)",
            instructions = "Keep phone unlocked and screen on for 10s. Verify loud audio, full-screen controls, Mute, Snooze, and Dismiss.",
            actionLabel = "Start 10s Screen-On Alarm",
            delaySeconds = 10,
            questions = listOf(
                GuidedQuestion("GD1_Q1_LOUD", "Did it ring loudly on the alarm volume stream?"),
                GuidedQuestion("GD1_Q2_SCREEN", "Did the full-screen alarm UI open?"),
                GuidedQuestion("GD1_Q3_DISMISS", "Did Dismiss silence immediately and clear the alert?"),
                GuidedQuestion("GD1_Q4_SNOOZE", "Did Snooze schedule the follow-up alarm cleanly?")
            )
        ),
        GuidedTestItem(
            id = GUIDED_GD02_LOCKED,
            number = 2,
            title = "GD2: Ring with screen locked (30s)",
            instructions = "Tap Start, lock the screen right away, and wait 30s without touching the phone.",
            actionLabel = "Arm 30s Locked-Screen Alarm",
            delaySeconds = 30,
            questions = listOf(GuidedQuestion("GD2_Q1_WOKE", "Did the screen wake and show the lockscreen alarm UI?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD03_SWIPED,
            number = 3,
            title = "GD3: Ring after swiping app away (60s)",
            instructions = "Tap Start, swipe Cairn out of Recents (do NOT press Force Stop), lock screen, and wait 60s.",
            actionLabel = "Arm 60s Swiped-Away Alarm",
            delaySeconds = 60,
            questions = listOf(GuidedQuestion("GD3_Q1_RANG", "Did it ring on time after swiping Cairn from Recents?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD04_DND,
            number = 4,
            title = "GD4: Do Not Disturb on (15s)",
            instructions = "Turn ON Android Do Not Disturb, tap Start, wait 15s (check channel DND bypass if silent).",
            actionLabel = "Arm 15s DND Override Alarm",
            delaySeconds = 15,
            questions = listOf(GuidedQuestion("GD4_Q1_BYPASS", "Did the hard alarm ring loudly through Do Not Disturb?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD05_BATTERY_SAVER,
            number = 5,
            title = "GD5: Battery saver on (30s)",
            instructions = "Turn ON OS Battery Saver, tap Start, lock phone, and wait 30s.",
            actionLabel = "Arm 30s Battery-Saver Alarm",
            delaySeconds = 30,
            questions = listOf(GuidedQuestion("GD5_Q1_SAVER", "Did it still wake & ring with Battery Saver ON?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD06_SCREEN_OFF_5M,
            number = 6,
            title = "GD6: Screen off for 5 minutes (Doze)",
            instructions = "Tap Start, unplug charger, lock screen, and leave the phone face-down untouched for 5 minutes.",
            actionLabel = "Arm 5-Minute Doze Alarm",
            delaySeconds = 300,
            questions = listOf(GuidedQuestion("GD6_Q1_DOZE", "Did it ring on time after 5 minutes screen-off?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD07_REBOOT_BEFORE_UNLOCK,
            number = 7,
            title = "GD7: Reboot BEFORE first unlock (Direct Boot)",
            instructions = "Tap 'Arm 3m Probe', restart the phone, and leave it on the PIN screen until after trigger time. Unlock later and tap 'Check Reboot Log'.",
            actionLabel = "Arm 3-Min Pre-Unlock Reboot Alarm",
            delaySeconds = 180,
            questions = listOf(GuidedQuestion("GD7_Q1_LOCKED_BOOT", "Did it ring before unlock and record LOCKED_BOOT_COMPLETED?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD08_REBOOT_AFTER_UNLOCK,
            number = 8,
            title = "GD8: Reboot AFTER unlock (3m)",
            instructions = "Tap 'Arm 3m Probe', restart phone, unlock PIN promptly, wait for the trigger, then tap 'Check Reboot Log'.",
            actionLabel = "Arm 3-Min Post-Unlock Reboot Alarm",
            delaySeconds = 180,
            questions = listOf(GuidedQuestion("GD8_Q1_BOOT", "Did it ring & log BOOT_COMPLETED after unlock?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD09_TIMEZONE,
            number = 9,
            title = "GD9: Change time zone",
            instructions = "Keep at least one recurring alarm enabled, open Date & Time, shift timezone +3h, then inspect the Live Schedule Inspector for clean recompute.",
            actionLabel = "Open Date & Time Settings + Log Check",
            delaySeconds = 0,
            questions = listOf(GuidedQuestion("GD9_Q1_TZ", "Did alarms reschedule to the new timezone with no duplicates?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD10_CLOCK_CHANGE,
            number = 10,
            title = "GD10: Change the clock",
            instructions = "Open Date & Time, turn off automatic time, shift clock +/-1h, confirm TIME_SET appears in the event log without false firing.",
            actionLabel = "Open Date & Time Settings",
            delaySeconds = 0,
            questions = listOf(GuidedQuestion("GD10_Q1_CLOCK", "Did shifting clock reschedule cleanly without false firing?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD11_AIRPLANE,
            number = 11,
            title = "GD11: Airplane mode",
            instructions = "Turn ON Airplane Mode, tap Start, and wait 15s (alarms use local AlarmManager & local preset sound).",
            actionLabel = "Arm 15s Offline Alarm",
            delaySeconds = 15,
            questions = listOf(GuidedQuestion("GD11_Q1_AIRPLANE", "Did the offline alarm ring with zero network connection?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD12_PHONE_CALL,
            number = 12,
            title = "GD12: Phone call during an alarm",
            instructions = "Tap Start (15s), then place or receive a call right before it fires to test audio focus & delayed focus handling.",
            actionLabel = "Arm 15s Call-Concurrency Alarm",
            delaySeconds = 15,
            questions = listOf(GuidedQuestion("GD12_Q1_CALL", "Did Cairn stay crash-free and respect call audio focus?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD13_BLUETOOTH,
            number = 13,
            title = "GD13: Bluetooth headphones connected",
            instructions = "Connect Bluetooth earbuds/speaker, tap Start (15s), and confirm AD11 flags the external audio route.",
            actionLabel = "Arm 15s Bluetooth Output Probe",
            delaySeconds = 15,
            questions = listOf(GuidedQuestion("GD13_Q1_BT", "Did AD11 flag Bluetooth and did you hear the alarm reliably?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD14_SAME_MINUTE,
            number = 14,
            title = "GD14: Two alarms in the same minute",
            instructions = "Tap Start to fire a concurrent Hard + Normal pair and verify priority handling without overlapping audio.",
            actionLabel = "Arm Concurrent 10s Hard + Normal Pair",
            delaySeconds = 10,
            questions = listOf(GuidedQuestion("GD14_Q1_COLLISION", "Did the Hard alarm take priority without double-ringing audio?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD15_NOTIFS_OFF,
            number = 15,
            title = "GD15: Notifications off detection & recovery",
            instructions = "Open App Notifications, turn OFF, re-run A8/AD8/AD10 -> confirm honest FAIL/warning + Fix button, then turn back ON.",
            actionLabel = "Open Notification Settings",
            delaySeconds = 0,
            questions = listOf(GuidedQuestion("GD15_Q1_NOTIF_OFF", "Did turning notifications off show a clear warning and working Fix?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD16_EXACT_OFF,
            number = 16,
            title = "GD16: Exact-alarm permission off detection",
            instructions = "Open Alarms & Reminders permission, turn OFF, re-run A7/A8/AD10 to verify honest warning + Fix button, then restore.",
            actionLabel = "Open Exact-Alarm Settings",
            delaySeconds = 0,
            questions = listOf(GuidedQuestion("GD16_Q1_EXACT_OFF", "Did revoking Exact Alarms trigger an honest warning + Fix button?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD17_VOL_ZERO,
            number = 17,
            title = "GD17: Alarm volume at zero warning",
            instructions = "Open Sound Settings, slide Alarm volume to 0, re-run A8/AD10/AD11 to confirm warning, then restore volume.",
            actionLabel = "Open Sound Settings",
            delaySeconds = 0,
            questions = listOf(GuidedQuestion("GD17_Q1_VOL", "Did alarm volume 0 show NEEDS ATTENTION with a Fix action?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD18_VIBRATION,
            number = 18,
            title = "GD18: Vibration test",
            instructions = "Tap Start to play a 2-second alarm-usage vibration pulse.",
            actionLabel = "Play 2s Vibration",
            delaySeconds = 0,
            questions = listOf(GuidedQuestion("GD18_Q1_VIBRATED", "Did you feel the vibration pattern?"))
        ),
        GuidedTestItem(
            id = GUIDED_GD19_REMINDER_ACTIONS,
            number = 19,
            title = "GD19: Reminder notification & its actions",
            instructions = "Tap Start to post a reminder notification with Complete (+20 XP) & Snooze 5m buttons, then tap one from the shade.",
            actionLabel = "Post Test Reminder With Actions",
            delaySeconds = 0,
            questions = listOf(
                GuidedQuestion("GD19_Q1_SHOWN", "Did the reminder appear with both action buttons?"),
                GuidedQuestion("GD19_Q2_ACTION", "Did tapping Complete/Snooze dismiss the alert and persist cleanly?")
            )
        ),
        GuidedTestItem(
            id = GUIDED_GD20_UPGRADE_KEEP_DATA,
            number = 20,
            title = "GD20: Install over previous build keeps data & alarms",
            instructions = "Create a test note/alarm, install a newer APK signed with the same key over this build, verify all data, PIN & alarms survive.",
            actionLabel = "Verify Current Data Snapshot Count",
            delaySeconds = 0,
            questions = listOf(GuidedQuestion("GD20_Q1_UPGRADE", "Did upgrading over the previous build keep data, PIN & alarms intact?"))
        )
    )

    fun defaultPhoneChecklist(): List<PhoneChecklistItem> = listOf(
        PhoneChecklistItem(
            id = CHECKLIST_C01_REBOOT_BEFORE_UNLOCK,
            number = 1,
            title = "Reboot before unlock (Direct Boot)",
            howTo = "Arm the 3-min Reboot Probe, restart phone, stay locked until after trigger time, unlock, then tap 'Check Reboot Log'."
        ),
        PhoneChecklistItem(
            id = CHECKLIST_C02_REBOOT_AFTER_UNLOCK,
            number = 2,
            title = "Reboot after unlock (3-min probe)",
            howTo = "Arm the 3-min Reboot Probe, restart phone, unlock PIN, confirm ring & tap 'Check Reboot Log'."
        ),
        PhoneChecklistItem(
            id = "C03_CHANGE_TIMEZONE",
            number = 3,
            title = "Change time zone",
            howTo = "Shift Android time zone in Date & Time settings and confirm enabled alarms recompute cleanly with no duplicates."
        ),
        PhoneChecklistItem(
            id = "C04_CHANGE_CLOCK",
            number = 4,
            title = "Change the clock",
            howTo = "Shift system clock +/-1h manually and confirm TIME_SET reschedules without false firing or permanent PIN lockout."
        ),
        PhoneChecklistItem(
            id = "C05_DND_ON",
            number = 5,
            title = "Do Not Disturb on",
            howTo = "Enable OS DND and run GD4 to confirm hard alarm rings through."
        ),
        PhoneChecklistItem(
            id = "C06_BATTERY_SAVER_ON",
            number = 6,
            title = "Battery saver on",
            howTo = "Enable OS Battery Saver and confirm GD5 alarm wakes and rings on locked screen."
        ),
        PhoneChecklistItem(
            id = "C07_AIRPLANE_MODE",
            number = 7,
            title = "Airplane mode",
            howTo = "Enable Airplane Mode and verify GD11 alarm fires 100% offline."
        ),
        PhoneChecklistItem(
            id = "C08_PHONE_CALL",
            number = 8,
            title = "Phone call during an alarm",
            howTo = "Place or receive a voice call as an alarm triggers; confirm graceful audio focus handling."
        ),
        PhoneChecklistItem(
            id = "C09_BLUETOOTH_HEADPHONES",
            number = 9,
            title = "Bluetooth headphones connected",
            howTo = "Connect Bluetooth audio and verify AD11 route warning & audible alarm behavior."
        ),
        PhoneChecklistItem(
            id = "C10_NOTIFICATIONS_OFF",
            number = 10,
            title = "Notifications off detected & fixed",
            howTo = "Toggle app Notifications off, verify A8/AD8/AD10 report warning/fail + Fix button, then re-enable."
        ),
        PhoneChecklistItem(
            id = "C11_EXACT_ALARM_OFF",
            number = 11,
            title = "Exact alarm permission off",
            howTo = "Revoke exact alarms in Settings, verify A7/A8/AD10 report honest warning + Fix button, then re-allow."
        ),
        PhoneChecklistItem(
            id = "C12_VOLUME_ZERO",
            number = 12,
            title = "Alarm volume at zero detected",
            howTo = "Set OS Alarm volume to 0, re-run automatic checks to confirm warning, then restore volume."
        ),
        PhoneChecklistItem(
            id = "C13_UPGRADE_KEEPS_DATA",
            number = 13,
            title = "Install over previous build keeps data",
            howTo = "Install a newer build signed with the same key over an existing install; confirm habits, PIN & alarms survive."
        ),
        PhoneChecklistItem(
            id = "C14_KILLED_FROM_RECENTS",
            number = 14,
            title = "App killed / swiped from Recents",
            howTo = "Swipe Cairn out of Recents while GD3 60s test is armed and confirm alarm still fires."
        ),
        PhoneChecklistItem(
            id = "C15_FORCE_STOP_OS_LIMIT",
            number = 15,
            title = "Force-stop OS limit verified",
            howTo = "Android pauses every scheduled alarm after Settings -> Force Stop until you reopen the app. Confirm alarms reschedule on reopen."
        ),
        PhoneChecklistItem(
            id = "C16_LOW_BATTERY_LOW_STORAGE",
            number = 16,
            title = "Low battery (<15%) & storage almost full",
            howTo = "Confirm A13 reports low free space cleanly without crashing and alarms still work under battery throttling."
        ),
        PhoneChecklistItem(
            id = "C17_ROTATE_DURING_ALARM",
            number = 17,
            title = "Rotate screen during active Hard Alarm",
            howTo = "Open GD1 or Visual Preview, rotate portrait <-> landscape; confirm buttons remain reachable & sound never restarts."
        ),
        PhoneChecklistItem(
            id = "C18_FONT_SIZE_MAXIMUM",
            number = 18,
            title = "Font size at OS maximum (2.0x)",
            howTo = "Set Android Display -> Font Size to max; check Settings, HardAlarmActivity & Self-Test cards for clipped text."
        )
    )

    fun mergeWithCatalog(loaded: PersistedSelfTestState): PersistedSelfTestState {
        val loadedAutoById = loaded.autoResults.associateBy { it.id }
        val mergedAuto = defaultAutoCatalog().map { def ->
            val old = loadedAutoById[def.id]
            if (old != null) old.copy(number = def.number, title = def.title) else def
        }

        val loadedDeepById = loaded.deepAlarmResults.associateBy { it.id }
        val mergedDeep = defaultDeepAlarmCatalog().map { def ->
            val old = loadedDeepById[def.id]
            if (old != null) old.copy(number = def.number, title = def.title) else def
        }

        val loadedFeatById = loaded.featureCoverage.associateBy { it.id }
        val mergedFeatures = FeatureTestRegistryEngine.defaultCatalog().map { def ->
            val old = loadedFeatById[def.id]
            if (old != null) old.copy(title = def.title, paritySection = def.paritySection) else def
        }

        val loadedTourByRoute = loaded.screenTourResults.associateBy { it.route }
        val mergedTour = defaultScreenTourCatalog().map { def ->
            val old = loadedTourByRoute[def.route]
            if (old != null) old.copy(title = def.title) else def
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
            deepAlarmResults = mergedDeep,
            featureCoverage = mergedFeatures,
            screenTourResults = mergedTour,
            guidedTests = mergedGuided,
            checklist = mergedChecklist
        )
    }

    fun evaluateGuidedTestStatus(questions: List<GuidedQuestion>): SelfTestStatus {
        if (questions.isEmpty()) return SelfTestStatus.NOT_RUN
        if (questions.any { it.answer == GuidedAnswer.NO }) return SelfTestStatus.FAIL
        if (questions.any { it.answer == GuidedAnswer.UNANSWERED }) return SelfTestStatus.NOT_RUN
        if (questions.all { it.answer == GuidedAnswer.YES }) return SelfTestStatus.PASS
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
        nowMs: Long,
        vaultDriftStatusName: String? = null,
        vaultDriftSummary: String? = null
    ): SelfTestAutoResult {
        val status: SelfTestStatus
        val reason: String
        when {
            errorMessage != null -> {
                status = if (errorMessage.contains("locked", ignoreCase = true)) SelfTestStatus.COULD_NOT_RUN else SelfTestStatus.FAIL
                reason = "Room v$schemaVersion error: $errorMessage"
            }
            writeOk && readMatched && deleteCleaned -> {
                val isDriftAlert = vaultDriftStatusName == "DRIFT_DETECTED" || vaultDriftStatusName == "DIAGNOSTIC_ERROR"
                if (isDriftAlert && !vaultDriftSummary.isNullOrBlank()) {
                    status = SelfTestStatus.NEEDS_ATTENTION
                    reason = "Room schema v$schemaVersion probe passed, but dual-truth diagnostic reported $vaultDriftStatusName ($vaultDriftSummary). Zero rows were modified."
                } else {
                    status = SelfTestStatus.PASS
                    val driftSuffix = vaultDriftSummary?.takeIf { it.isNotBlank() }?.let { " Dual-truth: $it." } ?: ""
                    reason = "Room schema v$schemaVersion write, read & cleanup verified (zero real rows touched).$driftSuffix"
                }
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
            // Verify clock-rollback cannot lock a user out past MAX_LOCKOUT_MS
            val farFutureState = PinLockoutState(failedAttempts = 8, lockedUntilEpochMs = nowMs + 86_400_000L * 365L)
            val clampedMs = PinAttemptLimiter.remainingCooldownMs(farFutureState, nowMs)
            val lockoutClampOk = clampedMs in 1L..PinAttemptLimiter.MAX_LOCKOUT_MS
            if (hash.startsWith("v2$") && correctOk && wrongRejected && malformedRejected && lockoutClampOk) {
                SelfTestAutoResult(
                    CHECK_A05_PIN,
                    5,
                    "PIN hash & verify round trip (test PIN)",
                    SelfTestStatus.PASS,
                    "Synthetic PBKDF2 PIN verified; wrong PIN, malformed hash & clock-rollback lockout clamp verified (real PIN untouched).",
                    nowMs
                )
            } else {
                SelfTestAutoResult(
                    CHECK_A05_PIN,
                    5,
                    "PIN hash & verify round trip (test PIN)",
                    SelfTestStatus.FAIL,
                    "PIN crypto check failed (ok=$correctOk, wrongRej=$wrongRejected, malRej=$malformedRejected, clamp=$lockoutClampOk).",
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
            val fridayNow = ZonedDateTime.of(2026, 11, 20, 14, 0, 0, 0, utc)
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

    /**
     * AD7 extended device time-math suite covering DST spring-forward, DST fall-back, timezone shift,
     * month-end rollover, leap day, weekday sets, intervalDays > 1, multiple daily times, and per-day times.
     */
    fun runExtendedAlarmMathCasesOnDevice(nowMs: Long): SelfTestAutoResult {
        return try {
            val base = runAlarmMathCasesOnDevice(nowMs)
            val utc = ZoneId.of("UTC")
            val nyZone = ZoneId.of("America/New_York")

            // 5. DST fall-back (America/New_York 2026-11-01 clocks repeat 01:00..02:00)
            val fallBackNow = ZonedDateTime.of(2026, 11, 1, 0, 30, 0, 0, nyZone)
            val fallBackAlarm = MultiDayAlarm(
                id = "math_dst_fall",
                label = "DST fall",
                times = listOf("01:30"),
                intervalDays = 1,
                startDate = "2026-10-30",
                enabled = true
            )
            val fallBackNext = AlarmNextTriggerCalculator.computeNextTriggerMs(
                fallBackAlarm,
                fallBackNow.toInstant().toEpochMilli(),
                zoneId = nyZone
            )
            val fallBackZdt = fallBackNext?.let { Instant.ofEpochMilli(it).atZone(nyZone) }
            val fallBackOk = fallBackZdt != null && fallBackZdt.toLocalDate().toString() == "2026-11-01" && fallBackZdt.hour == 1

            // 6. Month end rollover Jan 31 22:00 -> Feb 1 08:00
            val janEnd = ZonedDateTime.of(2026, 1, 31, 22, 0, 0, 0, utc)
            val monthEndNext = AlarmNextTriggerCalculator.computeNextTriggerMs(
                MultiDayAlarm("math_mo", "Month end", times = listOf("08:00"), intervalDays = 1, startDate = "2026-01-01", enabled = true),
                janEnd.toInstant().toEpochMilli(),
                zoneId = utc
            )
            val monthEndOk = monthEndNext == ZonedDateTime.of(2026, 2, 1, 8, 0, 0, 0, utc).toInstant().toEpochMilli()

            // 7. Interval days = 3 anchored 2026-11-01 -> next after Nov 1 10:00 is Nov 4 09:00
            val intNow = ZonedDateTime.of(2026, 11, 1, 10, 0, 0, 0, utc)
            val intNext = AlarmNextTriggerCalculator.computeNextTriggerMs(
                MultiDayAlarm("math_int3", "Every 3d", times = listOf("09:00"), intervalDays = 3, startDate = "2026-11-01", enabled = true),
                intNow.toInstant().toEpochMilli(),
                zoneId = utc
            )
            val intOk = intNext == ZonedDateTime.of(2026, 11, 4, 9, 0, 0, 0, utc).toInstant().toEpochMilli()

            // 8. Several times per day: 07:00, 14:30, 21:00 at 10:00 -> 14:30
            val multiNow = ZonedDateTime.of(2026, 11, 19, 10, 0, 0, 0, utc)
            val multiNext = AlarmNextTriggerCalculator.computeNextTriggerMs(
                MultiDayAlarm("math_multi", "Multi times", times = listOf("07:00", "14:30", "21:00"), intervalDays = 1, startDate = "2026-11-01", enabled = true),
                multiNow.toInstant().toEpochMilli(),
                zoneId = utc
            )
            val multiOk = multiNext == ZonedDateTime.of(2026, 11, 19, 14, 30, 0, 0, utc).toInstant().toEpochMilli()

            // 9. Per-day variation: Saturday (JS dow=6) overrides 09:00 -> 10:15
            val satNow = ZonedDateTime.of(2026, 11, 21, 8, 0, 0, 0, utc)
            val perDayNext = AlarmNextTriggerCalculator.computeNextTriggerMs(
                MultiDayAlarm(
                    id = "math_perday",
                    label = "Per day",
                    times = listOf("09:00"),
                    perDayTimes = mapOf(6 to listOf("10:15")),
                    intervalDays = 1,
                    startDate = "2026-11-01",
                    enabled = true
                ),
                satNow.toInstant().toEpochMilli(),
                zoneId = utc
            )
            val perDayOk = perDayNext == ZonedDateTime.of(2026, 11, 21, 10, 15, 0, 0, utc).toInstant().toEpochMilli()

            val allOk = base.status == SelfTestStatus.PASS && fallBackOk && monthEndOk && intOk && multiOk && perDayOk
            SelfTestAutoResult(
                id = CHECK_AD07,
                number = 7,
                title = "AD7: Extended time math (DST, TZ, leap, month-end, interval, per-day)",
                status = if (allOk) SelfTestStatus.PASS else SelfTestStatus.FAIL,
                reason = if (allOk) {
                    "9/9 cases exact: weekday wrap, Feb 29, DST spring & fall, Tokyo TZ, Jan31->Feb1, interval=3d, multi-time & per-day."
                } else {
                    "Extended math failure (base=${base.status}, dstFall=$fallBackOk, monthEnd=$monthEndOk, int3=$intOk, multi=$multiOk, perDay=$perDayOk)."
                },
                checkedAtMs = nowMs
            )
        } catch (err: Throwable) {
            SelfTestAutoResult(
                id = CHECK_AD07,
                number = 7,
                title = "AD7: Extended time math (DST, TZ, leap, month-end, interval, per-day)",
                status = SelfTestStatus.FAIL,
                reason = "AD7 exception: ${err.message ?: err::class.java.simpleName}",
                checkedAtMs = nowMs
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
        nowMs: Long,
        osQuotaHealthy: Boolean = true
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
                reason = "Missing persistence after scheduling (PI=$pendingIntentCreated, ownedClock=${nextAlarmClockMs != null}, Room=$roomCopyPresent, DirectBoot=$directBootCopyPresent, cleaned=$cleanedUp)."
            }
            !osQuotaHealthy -> {
                status = SelfTestStatus.NEEDS_ATTENTION
                reason = "PendingIntent, Room & Direct Boot verified, but scheduled alarm count is approaching Android's per-app OS limit."
            }
            clockMatchesProbe -> {
                status = SelfTestStatus.PASS
                reason = "1h test alarm confirmed as Cairn-owned AlarmClock, in Room, & Direct Boot store, then cancelled."
            }
            earlierClockMasked -> {
                status = SelfTestStatus.NEEDS_ATTENTION
                reason = "PendingIntent, Room & Direct Boot verified, but an earlier Cairn alarm masks getNextAlarmClock()."
            }
            else -> {
                status = SelfTestStatus.FAIL
                reason = "Cairn-owned AlarmManager.getNextAlarmClock() returned ${nextAlarmClockMs ?: "null"} instead of probe timestamp."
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
        val hardActivityDirectBootAware: Boolean,
        val hasExactAlarmStateChanged: Boolean = true,
        val hasQuickbootPowerOn: Boolean = true,
        val hasHtcQuickbootPowerOn: Boolean = true,
        val hasLocaleChanged: Boolean = true,
        val internalComponentsNotExported: Boolean = true,
        val ringingServiceMediaPlaybackFgs: Boolean = true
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
            if (!signals.hasQuickbootPowerOn) add("QUICKBOOT_POWERON")
            if (!signals.hasHtcQuickbootPowerOn) add("HTC_QUICKBOOT_POWERON")
            if (!signals.hasTimeSet) add("TIME_SET")
            if (!signals.hasTimezoneChanged) add("TIMEZONE_CHANGED")
            if (!signals.hasLocaleChanged) add("LOCALE_CHANGED")
            if (!signals.hasPackageReplaced) add("MY_PACKAGE_REPLACED")
            if (!signals.hasExactAlarmStateChanged) add("SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED")
            if (!signals.bootReceiverDirectBootAware) add("BootReceiver.directBootAware")
            if (!signals.alarmReceiverDirectBootAware) add("AlarmReceiver.directBootAware")
            if (!signals.ringingServiceDirectBootAware) add("RingingService.directBootAware")
            if (!signals.hardActivityDirectBootAware) add("HardAlarmActivity.directBootAware")
            if (!signals.internalComponentsNotExported) add("internalComponents.exported=false")
            if (!signals.ringingServiceMediaPlaybackFgs) add("RingingService.fgsType=mediaPlayback")
        }
        return if (missing.isEmpty()) {
            SelfTestAutoResult(
                CHECK_A10_RECEIVERS,
                10,
                "Receivers & Direct Boot flags",
                SelfTestStatus.PASS,
                "All 9 system actions, 4 directBootAware flags, mediaPlayback FGS type & non-exported internal guards confirmed.",
                nowMs
            )
        } else {
            SelfTestAutoResult(
                CHECK_A10_RECEIVERS,
                10,
                "Receivers & Direct Boot flags",
                SelfTestStatus.FAIL,
                "Missing manifest registration or security/Direct Boot guard: ${missing.joinToString(", ")}.",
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
            (it.detail.contains("BOOT_COMPLETED") && !it.detail.contains("LOCKED_BOOT_COMPLETED")) ||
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
        fun countResults(statuses: List<SelfTestStatus>): Triple<Int, Int, Int> {
            val p = statuses.count { it == SelfTestStatus.PASS }
            val f = statuses.count { it == SelfTestStatus.FAIL }
            val n = statuses.count {
                it == SelfTestStatus.NEEDS_ATTENTION ||
                    it == SelfTestStatus.COULD_NOT_RUN ||
                    it == SelfTestStatus.NOT_RUN
            }
            return Triple(p, f, n)
        }

        val (autoPassed, autoFailed, autoNeedMe) = countResults(state.autoResults.map { it.status })
        val (deepPassed, deepFailed, deepNeedMe) = countResults(state.deepAlarmResults.map { it.status })

        val featSummary = FeatureTestRegistryEngine.summarize(state.featureCoverage)
        val featNeedMe = state.featureCoverage.count {
            it.covered && (it.status == SelfTestStatus.NEEDS_ATTENTION || it.status == SelfTestStatus.COULD_NOT_RUN || it.status == SelfTestStatus.NOT_RUN)
        } + featSummary.uncoveredIds.size

        val (tourPassed, tourFailed, tourNeedMe) = countResults(state.screenTourResults.map { it.status })

        val guidedStatuses = state.guidedTests.map { it.overallStatus }
        val (guidedPassed, guidedFailed, guidedNeedMe) = countResults(guidedStatuses)

        val checklistPassed = state.checklist.count { it.status == ChecklistStatus.PASS }
        val checklistFailed = state.checklist.count { it.status == ChecklistStatus.FAIL }
        val checklistNeedMe = state.checklist.count { it.status == ChecklistStatus.NOT_TRIED }

        val totalPassed = autoPassed + deepPassed + featSummary.passedCount + tourPassed + guidedPassed + checklistPassed
        val totalFailed = autoFailed + deepFailed + featSummary.failedCount + tourFailed + guidedFailed + checklistFailed
        val totalNeedMe = autoNeedMe + deepNeedMe + featNeedMe + tourNeedMe + guidedNeedMe + checklistNeedMe

        val allStatuses = buildList {
            addAll(state.autoResults.map { it.status })
            addAll(state.deepAlarmResults.map { it.status })
            addAll(state.featureCoverage.map { it.status })
            addAll(state.screenTourResults.map { it.status })
            addAll(guidedStatuses)
        }
        val skippedCount = state.guidedTests.count { g ->
            g.questions.isNotEmpty() && g.questions.all { it.answer == GuidedAnswer.SKIP }
        }
        val blockedCount = allStatuses.count { it == SelfTestStatus.COULD_NOT_RUN }
        val notRunCount = allStatuses.count { it == SelfTestStatus.NOT_RUN } +
            state.checklist.count { it.status == ChecklistStatus.NOT_TRIED }
        val inconclusiveCount = allStatuses.count { it == SelfTestStatus.NEEDS_ATTENTION }

        return SelfTestSummary(
            passed = totalPassed,
            failed = totalFailed,
            needMe = totalNeedMe,
            autoPassed = autoPassed,
            autoTotal = state.autoResults.size,
            deepPassed = deepPassed,
            deepTotal = state.deepAlarmResults.size,
            featureCovered = featSummary.coveredCount,
            featureTotal = featSummary.totalCount,
            featurePassed = featSummary.passedCount,
            featureFailed = featSummary.failedCount,
            tourPassed = tourPassed,
            tourTotal = state.screenTourResults.size,
            guidedPassed = guidedPassed,
            guidedTotal = state.guidedTests.size,
            checklistPassed = checklistPassed,
            checklistTotal = state.checklist.size,
            skipped = skippedCount,
            blocked = blockedCount,
            notRun = notRunCount,
            inconclusive = inconclusiveCount
        )
    }

    /**
     * Collects honest, classified findings from on-device checks so the QA Lab UI and
     * exported reports clearly distinguish app defects from blocked/inconclusive checks.
     */
    fun collectOpenFindings(state: PersistedSelfTestState): List<QaFindingRecord> {
        val findings = mutableListOf<QaFindingRecord>()
        fun classify(status: SelfTestStatus): QaFindingClass = when (status) {
            SelfTestStatus.FAIL -> QaFindingClass.APP_DEFECT
            SelfTestStatus.COULD_NOT_RUN -> QaFindingClass.INFRA_FAILURE
            else -> QaFindingClass.INCONCLUSIVE
        }

        state.deepAlarmResults.filter {
            it.status == SelfTestStatus.FAIL || it.status == SelfTestStatus.NEEDS_ATTENTION || it.status == SelfTestStatus.COULD_NOT_RUN
        }.forEach { item ->
            findings += QaFindingRecord(
                id = item.id,
                title = "AD${item.number}: ${item.title}",
                findingClass = classify(item.status),
                layer = QaVerificationLayer.ON_DEVICE_SELF_INSPECTION,
                routeOrArea = "alarms",
                evidence = item.reason,
                reproCommand = "Settings -> Self-Test -> Run everything (inspect AD${item.number})"
            )
        }
        state.autoResults.filter {
            it.status == SelfTestStatus.FAIL || it.status == SelfTestStatus.NEEDS_ATTENTION || it.status == SelfTestStatus.COULD_NOT_RUN
        }.forEach { item ->
            findings += QaFindingRecord(
                id = item.id,
                title = "A${item.number}: ${item.title}",
                findingClass = classify(item.status),
                layer = QaVerificationLayer.ON_DEVICE_SELF_INSPECTION,
                routeOrArea = "settings",
                evidence = item.reason,
                reproCommand = "Settings -> Self-Test -> Run automatic only (inspect A${item.number})"
            )
        }
        state.featureCoverage.filter {
            !it.covered || it.status == SelfTestStatus.FAIL || it.status == SelfTestStatus.NEEDS_ATTENTION
        }.forEach { f ->
            findings += QaFindingRecord(
                id = f.id,
                title = f.title,
                findingClass = if (!f.covered) QaFindingClass.INCONCLUSIVE else classify(f.status),
                layer = QaVerificationLayer.UNIT_DOMAIN,
                routeOrArea = f.paritySection,
                evidence = if (!f.covered) "NOT COVERED — ${f.detail}" else f.detail,
                reproCommand = "FeatureTestRegistryEngine.executeAllFeatureChecks() [${f.id}]"
            )
        }
        state.screenTourResults.filter {
            it.status == SelfTestStatus.FAIL || it.status == SelfTestStatus.NEEDS_ATTENTION || it.status == SelfTestStatus.COULD_NOT_RUN
        }.forEach { st ->
            findings += QaFindingRecord(
                id = "TOUR_${st.route}",
                title = "Legacy Smoke Tour: ${st.title} (/${st.route})",
                findingClass = classify(st.status),
                layer = QaVerificationLayer.ON_DEVICE_SELF_INSPECTION,
                routeOrArea = st.route,
                evidence = st.detail,
                reproCommand = "adb shell am start -W -n io.github.mobinis.cairn/com.selfcarehero.nativeapp.MainActivity --es extra_open_route ${st.route}"
            )
        }
        return findings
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
        sb.appendLine("=== Cairn Native Device Self-Test & Checklist Report (Zero Personal Text) ===")
        sb.appendLine("Generated: ${formatFullTime(nowMs, zoneId)}")
        sb.appendLine("Summary: ${summary.fullChecklistHeadline}")
        sb.appendLine("Counts: ${summary.detailedCountsLine}")
        sb.appendLine("Contracts: ${summary.routeContractsCount} SanctuaryRoutes, ${summary.hubContractsCount} GrowthHubs")
        sb.appendLine("Scope Notice: ${QaContractRegistry.ON_DEVICE_LIMITATION_DISCLOSURE}")
        sb.appendLine("Breakdown: Auto ${summary.autoPassed}/${summary.autoTotal} | DeepAlarm ${summary.deepPassed}/${summary.deepTotal} | Features ${summary.featurePassed}/${summary.featureTotal} (covered ${summary.featureCovered}/${summary.featureTotal}) | Tour ${summary.tourPassed}/${summary.tourTotal} | Guided ${summary.guidedPassed}/${summary.guidedTotal} | Checklist ${summary.checklistPassed}/${summary.checklistTotal}")
        sb.appendLine("App: v${deviceInfo.versionName} (build ${deviceInfo.versionCode})")
        sb.appendLine("Device: ${deviceInfo.manufacturer} ${deviceInfo.model} | Android ${deviceInfo.androidRelease} (API ${deviceInfo.sdkInt})")
        sb.appendLine("TimeZone: ${deviceInfo.timeZoneId} | Locale: ${deviceInfo.localeTag}")

        val attentionLines = buildList {
            state.deepAlarmResults.filter { it.status == SelfTestStatus.FAIL || it.status == SelfTestStatus.NEEDS_ATTENTION || it.status == SelfTestStatus.COULD_NOT_RUN }
                .forEach { add("AD${it.number} (${it.status.name}): ${it.title} — ${it.reason}") }
            state.autoResults.filter { it.status == SelfTestStatus.FAIL || it.status == SelfTestStatus.NEEDS_ATTENTION || it.status == SelfTestStatus.COULD_NOT_RUN }
                .forEach { add("A${it.number} (${it.status.name}): ${it.title} — ${it.reason}") }
            state.featureCoverage.filter { !it.covered || it.status == SelfTestStatus.FAIL || it.status == SelfTestStatus.NEEDS_ATTENTION }
                .forEach {
                    val tag = if (!it.covered) "NOT COVERED" else it.status.name
                    add("${it.id} ($tag): ${it.title} — ${it.detail}")
                }
            state.screenTourResults.filter { it.status == SelfTestStatus.FAIL || it.status == SelfTestStatus.NEEDS_ATTENTION }
                .forEach { add("TOUR:${it.route} (${it.status.name}): ${it.detail}") }
        }
        if (attentionLines.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("--- ATTENTION / FAILED / NOT COVERED ---")
            attentionLines.forEach { sb.appendLine("  ! $it") }
        }

        sb.appendLine()
        sb.appendLine("--- 1) Deep Alarm Tests AD1-AD20 (${state.deepAlarmResults.size}) ---")
        state.deepAlarmResults.forEach { r ->
            val ts = if (r.checkedAtMs > 0L) formatFullTime(r.checkedAtMs, zoneId) else "never"
            sb.appendLine("AD${r.number}. ${r.title}: ${r.status.name} [$ts] — ${r.reason}")
        }

        sb.appendLine()
        sb.appendLine("--- 2) Feature Coverage Matrix (${summary.featureCovered}/${summary.featureTotal} covered) ---")
        state.featureCoverage.forEach { f ->
            val tag = if (!f.covered) "NOT COVERED" else f.status.name
            sb.appendLine("${f.id} [${f.paritySection}] ${f.title}: $tag — ${f.detail}")
        }

        sb.appendLine()
        sb.appendLine("--- 3) Screen Tour (${state.screenTourResults.size} screens) ---")
        state.screenTourResults.forEach { st ->
            sb.appendLine("${st.route} (${st.title}): ${st.status.name} — ${st.detail}")
        }

        sb.appendLine()
        sb.appendLine("--- 4) Automatic Checks A1-A13 (${state.autoResults.size}) ---")
        state.autoResults.forEach { r ->
            val ts = if (r.checkedAtMs > 0L) formatFullTime(r.checkedAtMs, zoneId) else "never"
            sb.appendLine("A${r.number}. ${r.title}: ${r.status.name} [$ts] — ${r.reason}")
        }

        sb.appendLine()
        sb.appendLine("--- 5) Guided Live Tests GD1-GD20 (${state.guidedTests.size}) ---")
        state.guidedTests.forEach { g ->
            val trigTs = if (g.lastTriggeredAtMs > 0L) formatFullTime(g.lastTriggeredAtMs, zoneId) else "not triggered"
            sb.appendLine("GD${g.number}. ${g.title}: ${g.overallStatus.name} [last=$trigTs]")
            g.questions.forEach { q ->
                val ansTs = if (q.answeredAtMs > 0L) formatFullTime(q.answeredAtMs, zoneId) else "-"
                sb.appendLine("   - ${q.prompt} -> ${q.answer.name} [$ansTs]")
            }
        }

        sb.appendLine()
        sb.appendLine("--- 6) My Phone Checklist (${state.checklist.size}) ---")
        state.checklist.forEach { item ->
            val ts = if (item.updatedAtMs > 0L) formatFullTime(item.updatedAtMs, zoneId) else "-"
            val noteSuffix = if (
                (item.id == CHECKLIST_C02_REBOOT_AFTER_UNLOCK || item.id == CHECKLIST_C01_REBOOT_BEFORE_UNLOCK) &&
                state.rebootProbe.armedAtMs > 0L
            ) {
                " | rebootProbe=${state.rebootProbe.summary}"
            } else {
                ""
            }
            val safeNoteTag = if (item.note.isNotBlank()) " | hasNote=true(len=${item.note.trim().length})" else ""
            sb.appendLine("C${item.number}. ${item.title}: ${item.status.name} [$ts]$safeNoteTag$noteSuffix")
        }

        sb.appendLine()
        val cappedEvents = events.take(maxEvents.coerceIn(1, 100))
        sb.appendLine("--- 7) Last ${cappedEvents.size} Alarm Events (technical IDs only, zero PII) ---")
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

        sb.appendLine()
        sb.appendLine("--- 8) Crash Log Tail ---")
        val crash = state.lastCrashSummary?.takeIf { it.isNotBlank() } ?: "No uncaught crashes recorded."
        sb.appendLine(crash)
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
        sb.appendLine("# Cairn Native Diagnostics Report (Zero PII)")
        sb.appendLine()
        sb.appendLine("- **Build Identity:** ${deviceInfo.resolvedBuildInfoLine()}")
        sb.appendLine("- **Generated:** ${formatFullTime(nowMs, zoneId)}")
        sb.appendLine("- **Summary:** ${summary.fullChecklistHeadline}")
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
            sb.appendLine("- **Vault Dual-Truth:** ${inspector.vaultDriftSummary}")
            sb.appendLine()
        }
        sb.appendLine("## 1) Deep Alarm Tests AD1-AD20 (${summary.deepPassed}/${summary.deepTotal})")
        sb.appendLine("| # | Test | Status | Detail |")
        sb.appendLine("|---|---|---|---|")
        state.deepAlarmResults.forEach { r ->
            sb.appendLine("| AD${r.number} | ${r.title.replace("|", "/")} | ${r.status.name} | ${r.reason.replace("|", "/")} |")
        }
        sb.appendLine()
        sb.appendLine("## 2) Feature Coverage Table (${summary.featureCovered}/${summary.featureTotal})")
        sb.appendLine("| Feature | Section | Coverage | Status | Detail |")
        sb.appendLine("|---|---|---|---|---|")
        state.featureCoverage.forEach { f ->
            val cov = if (f.covered) "COVERED" else "**NOT COVERED**"
            sb.appendLine("| ${f.id} | ${f.paritySection} | $cov | ${f.status.name} | ${f.detail.replace("|", "/")} |")
        }
        sb.appendLine()
        sb.appendLine("## 3) Screen Tour (${summary.tourPassed}/${summary.tourTotal})")
        state.screenTourResults.forEach { st ->
            sb.appendLine("- **${st.route}** (${st.title}): `${st.status.name}` — ${st.detail}")
        }
        sb.appendLine()
        sb.appendLine("## 4) Automatic Device Checks (${state.autoResults.size})")
        sb.appendLine("| # | Check | Status | Checked | Detail |")
        sb.appendLine("|---|---|---|---|---|")
        state.autoResults.forEach { r ->
            val ts = if (r.checkedAtMs > 0L) formatFullTime(r.checkedAtMs, zoneId) else "never"
            sb.appendLine("| A${r.number} | ${r.title.replace("|", "/")} | ${r.status.name} | $ts | ${r.reason.replace("|", "/")} |")
        }
        sb.appendLine()
        sb.appendLine("## 5) Guided Live Phone Tests GD1-GD20 (${state.guidedTests.size})")
        state.guidedTests.forEach { g ->
            val trigTs = if (g.lastTriggeredAtMs > 0L) formatFullTime(g.lastTriggeredAtMs, zoneId) else "not triggered"
            sb.appendLine("- **GD${g.number}. ${g.title}**: `${g.overallStatus.name}` (last: $trigTs)")
            g.questions.forEach { q ->
                sb.appendLine("  - ${q.prompt} -> `${q.answer.name}`")
            }
        }
        sb.appendLine()
        sb.appendLine("## 6) My Phone Checklist (${state.checklist.size})")
        state.checklist.forEach { item ->
            val ts = if (item.updatedAtMs > 0L) formatFullTime(item.updatedAtMs, zoneId) else "-"
            val safeNoteTag = if (item.note.isNotBlank()) " | hasNote=true(len=${item.note.trim().length})" else ""
            sb.appendLine("- **C${item.number}. ${item.title}**: `${item.status.name}` ($ts)$safeNoteTag")
        }
        sb.appendLine()
        val cappedEvents = events.take(maxEvents.coerceIn(1, 100))
        sb.appendLine("## 7) Last ${cappedEvents.size} Alarm Events (Technical Only, Zero PII)")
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
        sb.appendLine()
        sb.appendLine("## 8) Crash Log Tail")
        sb.appendLine("```")
        sb.appendLine(state.lastCrashSummary?.takeIf { it.isNotBlank() } ?: "No uncaught crashes recorded.")
        sb.appendLine("```")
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
        val sanitizedChecklist = state.checklist.map { item ->
            val noteFlag = if (item.note.isNotBlank()) ";hasNote=true(len=${item.note.trim().length})" else ""
            "C${item.number}:${item.id}:${item.status.name}$noteFlag"
        }
        val payload = SelfTestJsonReport(
            buildInfoLine = deviceInfo.resolvedBuildInfoLine(),
            generatedAtMs = nowMs,
            generatedAtIso = Instant.ofEpochMilli(nowMs).toString(),
            headline = summary.headline,
            fullChecklistHeadline = summary.fullChecklistHeadline,
            autoPassed = summary.autoPassed,
            autoTotal = summary.autoTotal,
            deepPassed = summary.deepPassed,
            deepTotal = summary.deepTotal,
            featureCovered = summary.featureCovered,
            featureTotal = summary.featureTotal,
            featurePassed = summary.featurePassed,
            tourPassed = summary.tourPassed,
            tourTotal = summary.tourTotal,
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
            deepAlarmResults = state.deepAlarmResults,
            featureCoverage = state.featureCoverage,
            screenTourResults = state.screenTourResults,
            guidedTests = state.guidedTests,
            checklistStatuses = sanitizedChecklist,
            rebootProbe = state.rebootProbe,
            inspector = inspector,
            recentEvents = cappedEvents,
            lastCrashSummary = state.lastCrashSummary,
            limitationsDisclosure = QaContractRegistry.ON_DEVICE_LIMITATION_DISCLOSURE,
            passedCount = summary.passed,
            failedCount = summary.failed,
            skippedCount = summary.skipped,
            blockedCount = summary.blocked,
            notRunCount = summary.notRun,
            inconclusiveCount = summary.inconclusive,
            routeContractsCount = summary.routeContractsCount,
            hubContractsCount = summary.hubContractsCount,
            openFindings = collectOpenFindings(state)
        )
        return prettyExportJson.encodeToString(payload)
    }

    private fun formatFullTime(epochMs: Long, zoneId: ZoneId): String = runCatching {
        Instant.ofEpochMilli(epochMs).atZone(zoneId).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.US))
    }.getOrDefault(epochMs.toString())

    private fun formatShortTime(epochMs: Long, zoneId: ZoneId): String = runCatching {
        Instant.ofEpochMilli(epochMs).atZone(zoneId).format(DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US))
    }.getOrDefault(epochMs.toString())
}
