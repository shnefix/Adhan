package com.example.prayeralarm.alarm

import android.content.Context
import android.os.UserManager

/** False from a restart until the first unlock: the database and settings can't be read yet. */
fun Context.isUserUnlocked(): Boolean =
    getSystemService(UserManager::class.java)?.isUserUnlocked ?: true

/**
 * A copy of the currently scheduled alarms in device-protected storage, which is readable
 * before the first unlock. AlarmManager forgets everything on restart, so without it a phone
 * that restarts overnight would stay silent until someone unlocks it.
 */
class ScheduledAlarmStore(context: Context) {

    private val prefs = context.applicationContext
        .createDeviceProtectedStorageContext()
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(alarms: List<ScheduledPrayerAlarm>) {
        prefs.edit().putStringSet(KEY_ALARMS, alarms.map(::encode).toSet()).apply()
    }

    /** Alarms that have not rung yet, earliest first. */
    fun upcoming(nowMillis: Long = System.currentTimeMillis()): List<ScheduledPrayerAlarm> =
        prefs.getStringSet(KEY_ALARMS, emptySet()).orEmpty()
            .mapNotNull(::decode)
            .filter { it.triggerAtMillis > nowMillis }
            .sortedBy { it.triggerAtMillis }

    companion object {
        private const val PREFS = "scheduled_alarms"
        private const val KEY_ALARMS = "alarms"
        private const val SEPARATOR = "\u001F"

        internal fun encode(alarm: ScheduledPrayerAlarm): String = listOf(
            alarm.requestCode, alarm.triggerAtMillis, alarm.prayerName, alarm.locationName
        ).joinToString(SEPARATOR)

        internal fun decode(line: String): ScheduledPrayerAlarm? {
            val parts = line.split(SEPARATOR, limit = 4)
            if (parts.size != 4) return null
            return ScheduledPrayerAlarm(
                requestCode = parts[0].toIntOrNull() ?: return null,
                triggerAtMillis = parts[1].toLongOrNull() ?: return null,
                prayerName = parts[2],
                locationName = parts[3]
            )
        }
    }
}
