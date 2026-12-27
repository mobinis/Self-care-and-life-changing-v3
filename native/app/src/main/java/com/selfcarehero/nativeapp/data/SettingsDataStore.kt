package com.selfcarehero.nativeapp.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.PinSecurity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.IOException

private val Context.sanctuaryDataStore by preferencesDataStore(name = "selfcare_hero_settings")

data class UserPreferencesSnapshot(
    val isDarkMode: Boolean? = null,
    val mvdModeEnabled: Boolean = false,
    val lowEnergyMode: Boolean = false,
    val coins: Int = 0,
    val restDayTokens: Int = 0,
    val dailyThreeCur: Int = 0,
    val dailyThreeBest: Int = 0,
    val dailyThreeLastDate: String = "",
    val pinLockEnabled: Boolean = false,
    val pinHash: String = "",
    val lockJournal: Boolean = false,
    val lockUrges: Boolean = false,
    val lockAppLaunch: Boolean = false,
    val lockReviews: Boolean = false,
    val biometricUnlockEnabled: Boolean = false,
    val pinFailedAttempts: Int = 0,
    val pinLockedUntilEpochMs: Long = 0L,
    val defaultDeliveryMode: String = "normal",
    val allowHardAlarms: Boolean = true,
    val quietHoursStart: String = "22:30",
    val quietHoursEnd: String = "07:00",
    val lastImportTimestamp: Long = 0L,
    val lastImportSource: String = "",
    val userName: String = "Cairn Explorer",
    val stylePreset: String = "ink_ember_default",
    val userAvatarPath: String = ""
)

class SettingsDataStore(context: Context) {
    private val dataStore = context.applicationContext.sanctuaryDataStore

    private object Keys {
        val HAS_DARK_PREF = booleanPreferencesKey("has_dark_pref")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val MVD_MODE_ENABLED = booleanPreferencesKey("mvd_mode_enabled")
        val LOW_ENERGY_MODE = booleanPreferencesKey("low_energy_mode")
        val COINS = intPreferencesKey("coins")
        val REST_DAY_TOKENS = intPreferencesKey("rest_day_tokens")
        val DAILY_THREE_CUR = intPreferencesKey("daily_three_cur")
        val DAILY_THREE_BEST = intPreferencesKey("daily_three_best")
        val DAILY_THREE_LAST_DATE = stringPreferencesKey("daily_three_last_date")
        val PIN_LOCK_ENABLED = booleanPreferencesKey("pin_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val LOCK_JOURNAL = booleanPreferencesKey("lock_journal")
        val LOCK_URGES = booleanPreferencesKey("lock_urges")
        val LOCK_APP_LAUNCH = booleanPreferencesKey("lock_app_launch")
        val LOCK_REVIEWS = booleanPreferencesKey("lock_reviews")
        val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("biometric_unlock_enabled")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKED_UNTIL_MS = longPreferencesKey("pin_locked_until_ms")
        val DEFAULT_DELIVERY_MODE = stringPreferencesKey("default_delivery_mode")
        val ALLOW_HARD_ALARMS = booleanPreferencesKey("allow_hard_alarms")
        val QUIET_HOURS_START = stringPreferencesKey("quiet_hours_start")
        val QUIET_HOURS_END = stringPreferencesKey("quiet_hours_end")
        val LAST_IMPORT_TIMESTAMP = longPreferencesKey("last_import_timestamp")
        val LAST_IMPORT_SOURCE = stringPreferencesKey("last_import_source")
        val USER_NAME = stringPreferencesKey("user_name")
        val STYLE_PRESET = stringPreferencesKey("style_preset")
        val USER_AVATAR_PATH = stringPreferencesKey("user_avatar_path")
        val SELFTEST_PROBE_TOKEN = stringPreferencesKey("__selftest_probe_token")
        val SELFTEST_STATE_JSON = stringPreferencesKey("__selftest_state_json")
    }

    val preferencesFlow: Flow<UserPreferencesSnapshot> = dataStore.data
        .catch { err ->
            if (err is IOException) {
                emit(emptyPreferences())
            } else {
                throw err
            }
        }
        .map { prefs: Preferences ->
        UserPreferencesSnapshot(
            isDarkMode = if (prefs[Keys.HAS_DARK_PREF] == true) prefs[Keys.IS_DARK_MODE] else null,
            mvdModeEnabled = prefs[Keys.MVD_MODE_ENABLED] ?: false,
            lowEnergyMode = prefs[Keys.LOW_ENERGY_MODE] ?: false,
            coins = prefs[Keys.COINS] ?: 0,
            restDayTokens = prefs[Keys.REST_DAY_TOKENS] ?: 0,
            dailyThreeCur = prefs[Keys.DAILY_THREE_CUR] ?: 0,
            dailyThreeBest = prefs[Keys.DAILY_THREE_BEST] ?: 0,
            dailyThreeLastDate = prefs[Keys.DAILY_THREE_LAST_DATE] ?: "",
            pinLockEnabled = prefs[Keys.PIN_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            lockJournal = prefs[Keys.LOCK_JOURNAL] ?: false,
            lockUrges = prefs[Keys.LOCK_URGES] ?: false,
            lockAppLaunch = prefs[Keys.LOCK_APP_LAUNCH] ?: false,
            lockReviews = prefs[Keys.LOCK_REVIEWS] ?: false,
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false,
            pinFailedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
            pinLockedUntilEpochMs = prefs[Keys.PIN_LOCKED_UNTIL_MS] ?: 0L,
            defaultDeliveryMode = prefs[Keys.DEFAULT_DELIVERY_MODE] ?: "normal",
            allowHardAlarms = prefs[Keys.ALLOW_HARD_ALARMS] ?: true,
            quietHoursStart = prefs[Keys.QUIET_HOURS_START] ?: "22:30",
            quietHoursEnd = prefs[Keys.QUIET_HOURS_END] ?: "07:00",
            lastImportTimestamp = prefs[Keys.LAST_IMPORT_TIMESTAMP] ?: 0L,
            lastImportSource = prefs[Keys.LAST_IMPORT_SOURCE] ?: "",
            userName = prefs[Keys.USER_NAME] ?: "Cairn Explorer",
            stylePreset = prefs[Keys.STYLE_PRESET] ?: "ink_ember_default",
            userAvatarPath = prefs[Keys.USER_AVATAR_PATH] ?: ""
        )
    }

    suspend fun getSnapshot(): UserPreferencesSnapshot = preferencesFlow.first()

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_DARK_PREF] = true
            prefs[Keys.IS_DARK_MODE] = enabled
        }
    }

    suspend fun setMvdMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.MVD_MODE_ENABLED] = enabled
            prefs[Keys.LOW_ENERGY_MODE] = enabled
        }
    }

    suspend fun setDefaultDeliveryMode(mode: String) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_DELIVERY_MODE] = mode
        }
    }

    suspend fun setPin(
        rawPin: String,
        lockApp: Boolean = false,
        lockJournal: Boolean = false,
        lockUrges: Boolean = false,
        lockReviews: Boolean = false,
        biometricEnabled: Boolean = false,
        precomputedHash: String? = null
    ) {
        if (precomputedHash == null && rawPin.isNotBlank()) {
            require(rawPin.length == 4 && rawPin.all { it.isDigit() }) { "PIN must be exactly 4 digits." }
        }
        if (precomputedHash != null && precomputedHash.isNotBlank()) {
            require(PinSecurity.isValidStoredHashFormat(precomputedHash)) { "Invalid PIN hash format." }
        }
        val hash = precomputedHash ?: if (rawPin.isBlank()) "" else PinSecurity.hashPin(rawPin)
        dataStore.edit { prefs ->
            prefs[Keys.PIN_LOCK_ENABLED] = hash.isNotBlank()
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.LOCK_APP_LAUNCH] = lockApp && hash.isNotBlank()
            prefs[Keys.LOCK_JOURNAL] = lockJournal && hash.isNotBlank()
            prefs[Keys.LOCK_URGES] = lockUrges && hash.isNotBlank()
            prefs[Keys.LOCK_REVIEWS] = lockReviews && hash.isNotBlank()
            prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] = biometricEnabled && hash.isNotBlank()
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKED_UNTIL_MS] = 0L
        }
    }

    suspend fun recordPinFailure(nowMs: Long = System.currentTimeMillis()): PinLockoutState {
        var nextState = PinLockoutState()
        dataStore.edit { prefs ->
            val current = PinLockoutState(
                failedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
                lockedUntilEpochMs = prefs[Keys.PIN_LOCKED_UNTIL_MS] ?: 0L
            )
            nextState = PinAttemptLimiter.recordFailure(current, nowMs)
            prefs[Keys.PIN_FAILED_ATTEMPTS] = nextState.failedAttempts
            prefs[Keys.PIN_LOCKED_UNTIL_MS] = nextState.lockedUntilEpochMs
        }
        return nextState
    }

    suspend fun resetPinAttempts() {
        dataStore.edit { prefs ->
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKED_UNTIL_MS] = 0L
        }
    }

    suspend fun setProfileAndTheme(userName: String, stylePreset: String, avatarPath: String? = null) {
        dataStore.edit { prefs ->
            if (userName.isNotBlank()) prefs[Keys.USER_NAME] = userName.trim()
            if (stylePreset.isNotBlank()) prefs[Keys.STYLE_PRESET] = stylePreset
            if (avatarPath != null) {
                val trimmed = avatarPath.trim()
                val hasControlChars = trimmed.any { it.code < 0x20 || it.code == 0x7F }
                val hasTraversal = trimmed.replace('\\', '/').split('/').any { it == ".." }
                if (!hasControlChars && !hasTraversal) {
                    prefs[Keys.USER_AVATAR_PATH] = trimmed
                }
            }
        }
    }

    suspend fun getSelfTestJson(): String? = dataStore.data.first()[Keys.SELFTEST_STATE_JSON]

    suspend fun saveSelfTestJson(json: String) {
        dataStore.edit { prefs ->
            prefs[Keys.SELFTEST_STATE_JSON] = json
        }
    }

    suspend fun probeWriteReadDelete(token: String): Pair<Boolean, Boolean> {
        var readMatched = false
        var cleanedUp = false
        try {
            dataStore.edit { prefs ->
                prefs[Keys.SELFTEST_PROBE_TOKEN] = token
            }
            val readBack = dataStore.data.first()[Keys.SELFTEST_PROBE_TOKEN]
            readMatched = readBack == token
        } finally {
            runCatching {
                dataStore.edit { prefs ->
                    prefs.remove(Keys.SELFTEST_PROBE_TOKEN)
                }
                cleanedUp = dataStore.data.first()[Keys.SELFTEST_PROBE_TOKEN] == null
            }
        }
        return readMatched to cleanedUp
    }

    suspend fun syncFromAppState(state: AppState, importSource: String? = null, nowMs: Long = System.currentTimeMillis()) {
        val rem = state.adaptiveReminderSettings
        dataStore.edit { prefs ->
            prefs[Keys.MVD_MODE_ENABLED] = state.mvdModeEnabled ?: state.lowEnergyMode
            prefs[Keys.LOW_ENERGY_MODE] = state.lowEnergyMode
            prefs[Keys.COINS] = state.coins
            prefs[Keys.REST_DAY_TOKENS] = state.restDayTokens
            prefs[Keys.DAILY_THREE_CUR] = state.dailyThreeStreak.cur
            prefs[Keys.DAILY_THREE_BEST] = state.dailyThreeStreak.best
            prefs[Keys.DAILY_THREE_LAST_DATE] = state.dailyThreeStreak.lastCompletedDate
            prefs[Keys.DEFAULT_DELIVERY_MODE] = rem?.defaultDeliveryMode ?: "normal"
            prefs[Keys.ALLOW_HARD_ALARMS] = rem?.allowHardAlarms ?: true
            prefs[Keys.QUIET_HOURS_START] = rem?.quietHoursStart ?: "22:30"
            prefs[Keys.QUIET_HOURS_END] = rem?.quietHoursEnd ?: "07:00"
            // Only persist an explicit theme preference when the vault has an actual theme setting;
            // first-run system dark mode must not be overwritten by AppState's default false.
            if (state.isDarkMode) {
                prefs[Keys.HAS_DARK_PREF] = true
                prefs[Keys.IS_DARK_MODE] = true
            } else if (prefs[Keys.HAS_DARK_PREF] == true) {
                // Keep an explicitly chosen light preference in sync with the vault without
                // turning a first-run/system-following install (pref unset) into forced light.
                prefs[Keys.IS_DARK_MODE] = false
            }
            (state.userSettings?.get("name") as? JsonPrimitive)?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?.let { prefs[Keys.USER_NAME] = it }
            (state.themePersonalization?.activePreset ?: state.themePersonalization?.preset)
                ?.takeIf { it.isNotBlank() }
                ?.let { prefs[Keys.STYLE_PRESET] = it }
            if (state.pinLockEnabled == true && !state.pinHash.isNullOrBlank() && PinSecurity.isValidStoredHashFormat(state.pinHash)) {
                prefs[Keys.PIN_LOCK_ENABLED] = true
                prefs[Keys.PIN_HASH] = state.pinHash
                prefs[Keys.LOCK_APP_LAUNCH] = state.lockAppLaunch == true
                prefs[Keys.LOCK_JOURNAL] = state.lockJournal == true
                prefs[Keys.LOCK_URGES] = state.lockUrges == true
                prefs[Keys.LOCK_REVIEWS] = state.lockReviews == true
                prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] = state.biometricUnlockEnabled == true
            } else {
                prefs[Keys.PIN_LOCK_ENABLED] = false
                prefs[Keys.PIN_HASH] = ""
                prefs[Keys.LOCK_APP_LAUNCH] = false
                prefs[Keys.LOCK_JOURNAL] = false
                prefs[Keys.LOCK_URGES] = false
                prefs[Keys.LOCK_REVIEWS] = false
                prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] = false
            }
            if (importSource != null) {
                prefs[Keys.LAST_IMPORT_TIMESTAMP] = nowMs
                prefs[Keys.LAST_IMPORT_SOURCE] = importSource
            }
        }
    }

    suspend fun resetToDefaults(freshState: AppState) {
        dataStore.edit { it.clear() }
        syncFromAppState(freshState)
    }
}
