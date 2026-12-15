package com.example.prayeralarm.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.preferencesDataStoreFile
import com.batoulapps.adhan.Madhab
import com.example.prayeralarm.alarm.ScheduledAlarmStore
import com.example.prayeralarm.domain.alarm.AlarmPlanConfig
import com.example.prayeralarm.domain.alarm.FajrAlarmMode
import com.example.prayeralarm.domain.calculator.HighLatitudeMethod
import com.example.prayeralarm.domain.calculator.PrayerCalculationMethod
import com.example.prayeralarm.domain.calculator.PrayerCalculationSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import java.io.IOException

/**
 * Manages key-value application settings using Jetpack DataStore Preferences.
 * Create only one: DataStore allows a single instance per file.
 */
class UserPreferencesManager(private val context: Context) : LocationSelectionStore {

    companion object {
        val KEY_SELECTED_LOCATION_ID = longPreferencesKey("selected_location_id")
        val KEY_CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        private val KEY_ASR_MADHAB = stringPreferencesKey("asr_madhab")
        private val KEY_HIGH_LATITUDE = stringPreferencesKey("high_latitude_method")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment_days")

        // Alarm settings. KEY_ALARM_ENABLED is unchanged so the master switch survives upgrade.
        private val KEY_ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
        private val KEY_BEFORE_ENABLED = booleanPreferencesKey("alarm_before_fajr_enabled")
        private val KEY_BEFORE_MINUTES = intPreferencesKey("alarm_before_fajr_minutes")
        private val KEY_QIYAM_ENABLED = booleanPreferencesKey("alarm_qiyam_enabled")
        private val KEY_QIYAM_MINUTES = intPreferencesKey("alarm_qiyam_minutes")
        private val KEY_BEFORE_COUNT = intPreferencesKey("alarm_before_fajr_count")
        private val KEY_QIYAM_COUNT = intPreferencesKey("alarm_qiyam_count")
        private val KEY_AROUND_ENABLED = booleanPreferencesKey("alarm_around_enabled")
        private val KEY_AROUND_BEFORE = intPreferencesKey("alarm_around_before")
        private val KEY_AROUND_AFTER = intPreferencesKey("alarm_around_after")
        private val KEY_ALARM_SOUND_URI = stringPreferencesKey("alarm_sound_uri")
        private val KEY_ALARM_SOUND_NAME = stringPreferencesKey("alarm_sound_name")
        private val KEY_COUNTDOWN_ENABLED = booleanPreferencesKey("countdown_notification_enabled")
        private const val BACKED_UP_LOCATION = "selected_location_id"
    }

    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        // The file is damaged and the settings are lost. If alarms were scheduled, keep them
        // on (with default settings) rather than silently switching them off.
        corruptionHandler = ReplaceFileCorruptionHandler {
            val alarmsWereOn = ScheduledAlarmStore(context).upcoming().isNotEmpty()
            preferencesOf(KEY_ALARM_ENABLED to alarmsWereOn)
        },
        produceFile = { context.applicationContext.preferencesDataStoreFile("prayer_alarm_preferences") }
    )

    /**
     * Never falls back to defaults when a read fails: "alarms off" would then look like the
     * user's choice and cancel every alarm. It retries instead, so a reader that cannot wait
     * (a broadcast, a ringing alarm) must use a timeout.
     */
    private val prefsFlow: Flow<Preferences> = dataStore.data
        .retryWhen { cause, attempt ->
            if (cause !is IOException) return@retryWhen false
            delay((100L * (attempt + 1)).coerceAtMost(5_000L))
            true
        }

    // ---- Calculation settings -------------------------------------------------------------

    val calculationMethod: Flow<PrayerCalculationMethod> = prefsFlow.map { preferences ->
        preferences[KEY_CALCULATION_METHOD]?.let { name ->
            runCatching { PrayerCalculationMethod.valueOf(name) }.getOrNull()
        } ?: PrayerCalculationMethod.DEFAULT
    }

    suspend fun setCalculationMethod(method: PrayerCalculationMethod) {
        dataStore.edit { it[KEY_CALCULATION_METHOD] = method.name }
    }

    val madhab: Flow<Madhab> = prefsFlow.map { preferences ->
        preferences[KEY_ASR_MADHAB]?.let { runCatching { Madhab.valueOf(it) }.getOrNull() }
            ?: Madhab.SHAFI
    }

    suspend fun setMadhab(madhab: Madhab) {
        dataStore.edit { it[KEY_ASR_MADHAB] = madhab.name }
    }

    val highLatitude: Flow<HighLatitudeMethod> = prefsFlow.map { preferences ->
        preferences[KEY_HIGH_LATITUDE]?.let { runCatching { HighLatitudeMethod.valueOf(it) }.getOrNull() }
            ?: HighLatitudeMethod.DEFAULT
    }

    suspend fun setHighLatitude(method: HighLatitudeMethod) {
        dataStore.edit { it[KEY_HIGH_LATITUDE] = method.name }
    }

    /** Days added to the calculated Hijri date to match the locally announced one. */
    val hijriAdjustment: Flow<Int> = prefsFlow.map { it[KEY_HIJRI_ADJUSTMENT] ?: 0 }

    suspend fun setHijriAdjustment(days: Int) {
        dataStore.edit { it[KEY_HIJRI_ADJUSTMENT] = days }
    }

    /** Dark is the default so the app looks as it always has until the user changes it. */
    val themeMode: Flow<ThemeMode> = prefsFlow.map { preferences ->
        preferences[KEY_THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.DARK
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    /** Until the user chooses, the countdown follows the alarm switch, as it always did. */
    val countdownEnabled: Flow<Boolean> = prefsFlow.map { preferences ->
        preferences[KEY_COUNTDOWN_ENABLED]
            ?: preferences[KEY_ALARM_ENABLED]
            ?: AlarmPlanConfig.DEFAULT.enabled
    }

    suspend fun setCountdownEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_COUNTDOWN_ENABLED] = enabled }
    }

    // ---- Location selection ---------------------------------------------------------------

    override val selectedLocationId: Flow<Long?> =
        prefsFlow.map { preferences -> preferences[KEY_SELECTED_LOCATION_ID] }

    override suspend fun setSelectedLocationId(locationId: Long) {
        dataStore.edit { it[KEY_SELECTED_LOCATION_ID] = locationId }
        backUpLocationId(locationId)
    }

    // The settings file is not backed up (alarms and sounds belong to one phone), so the
    // selected location is also kept in a small file that is.
    private val backedUp by lazy {
        context.applicationContext.getSharedPreferences("backed_up_selection", Context.MODE_PRIVATE)
    }

    override suspend fun backedUpLocationId(): Long? =
        backedUp.getLong(BACKED_UP_LOCATION, -1L).takeIf { it >= 0L }

    override suspend fun backUpLocationId(locationId: Long) {
        backedUp.edit().putLong(BACKED_UP_LOCATION, locationId).apply()
    }

    override suspend fun clearSelectedLocationId() {
        dataStore.edit { it.remove(KEY_SELECTED_LOCATION_ID) }
        backedUp.edit().remove(BACKED_UP_LOCATION).apply()
    }

    // ---- Fajr alarm settings --------------------------------------------------------------

    val alarmPlanConfig: Flow<AlarmPlanConfig> = prefsFlow.map { preferences ->
        val defaults = AlarmPlanConfig.DEFAULT
        val beforeEnabled = preferences[KEY_BEFORE_ENABLED] ?: defaults.beforeFajrEnabled
        // Only one mode may be active; if storage ever holds both, Before Fajr wins.
        val qiyamEnabled = (preferences[KEY_QIYAM_ENABLED] ?: defaults.qiyamEnabled) && !beforeEnabled
        val aroundEnabled = (preferences[KEY_AROUND_ENABLED] ?: defaults.aroundEnabled) &&
            !beforeEnabled && !qiyamEnabled
        AlarmPlanConfig(
            enabled = preferences[KEY_ALARM_ENABLED] ?: defaults.enabled,
            beforeFajrEnabled = beforeEnabled,
            beforeFajrMinutes = (preferences[KEY_BEFORE_MINUTES] ?: defaults.beforeFajrMinutes)
                .coerceIn(FajrAlarmMode.BEFORE_FAJR.range),
            qiyamEnabled = qiyamEnabled,
            qiyamMinutes = (preferences[KEY_QIYAM_MINUTES] ?: defaults.qiyamMinutes)
                .coerceIn(FajrAlarmMode.QIYAM_AL_LAYL.range),
            beforeFajrCount = (preferences[KEY_BEFORE_COUNT] ?: 1).coerceIn(1, FajrAlarmMode.MAX_COUNT),
            qiyamCount = (preferences[KEY_QIYAM_COUNT] ?: 1).coerceIn(1, FajrAlarmMode.MAX_COUNT),
            aroundEnabled = aroundEnabled,
            aroundBefore = (preferences[KEY_AROUND_BEFORE] ?: defaults.aroundBefore).coerceIn(0, FajrAlarmMode.MAX_COUNT),
            aroundAfter = (preferences[KEY_AROUND_AFTER] ?: defaults.aroundAfter).coerceIn(0, FajrAlarmMode.MAX_COUNT),
            soundUri = preferences[KEY_ALARM_SOUND_URI],
            soundName = preferences[KEY_ALARM_SOUND_NAME]
        )
    }

    suspend fun setAlarmPlanConfig(config: AlarmPlanConfig) {
        config.validationError()?.let { throw IllegalArgumentException(it) }
        dataStore.edit { preferences ->
            preferences[KEY_ALARM_ENABLED] = config.enabled
            preferences[KEY_BEFORE_ENABLED] = config.beforeFajrEnabled
            preferences[KEY_BEFORE_MINUTES] = config.beforeFajrMinutes
            preferences[KEY_QIYAM_ENABLED] = config.qiyamEnabled
            preferences[KEY_QIYAM_MINUTES] = config.qiyamMinutes
            preferences[KEY_BEFORE_COUNT] = config.beforeFajrCount
            preferences[KEY_QIYAM_COUNT] = config.qiyamCount
            preferences[KEY_AROUND_ENABLED] = config.aroundEnabled
            preferences[KEY_AROUND_BEFORE] = config.aroundBefore
            preferences[KEY_AROUND_AFTER] = config.aroundAfter
            if (config.soundUri == null) {
                preferences.remove(KEY_ALARM_SOUND_URI)
                preferences.remove(KEY_ALARM_SOUND_NAME)
            } else {
                preferences[KEY_ALARM_SOUND_URI] = config.soundUri
                preferences[KEY_ALARM_SOUND_NAME] = config.soundName ?: "Custom sound"
            }
        }
    }

    // Declared last: depends on the flows above being initialised.
    val calculationSettings: Flow<PrayerCalculationSettings> =
        combine(calculationMethod, madhab, highLatitude) { method, asr, highLat ->
            PrayerCalculationSettings(method, asr, highLat)
        }
}

/** Which colour theme the app uses. */
enum class ThemeMode(val label: String) {
    SYSTEM("System"), DARK("Dark"), LIGHT("Light")
}
