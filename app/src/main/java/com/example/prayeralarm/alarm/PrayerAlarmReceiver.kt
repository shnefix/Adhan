package com.example.prayeralarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.prayeralarm.PrayerAlarmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Fires when AlarmManager delivers a Fajr / Qiyam alarm. It does NOT post an ordinary
 * notification: it starts [AlarmRingService], which plays the chosen sound on the alarm
 * audio stream, then extends the rolling schedule window.
 */
class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Alarms scheduled by the pre-redesign version carry no action; ignore any leftovers.
        if (intent.action != ACTION_FAJR_ALARM) return

        val title = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Fajr alarm"
        val locationName = intent.getStringExtra(EXTRA_LOCATION_NAME) ?: ""
        val application = context.applicationContext as PrayerAlarmApplication

        if (!context.isUserUnlocked()) {
            // Restarted and not unlocked yet: settings are unreadable, so just ring.
            AlarmRingService.start(application, title, locationName)
            return
        }
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Safety net against a stale alarm firing after the user switched it off.
                // If storage is slow or unreadable we fail OPEN: missing Fajr is worse.
                val stillWanted = try {
                    withTimeoutOrNull(2_000L) {
                        val config = application.alarmPlanPreferences.config.first()
                        config.enabled && config.activeMode != null
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Could not read the alarm settings; ringing anyway", e)
                    null
                } ?: true
                if (stillWanted) {
                    AlarmRingService.start(application, title, locationName)
                }
                // Unreadable settings leave the already scheduled days untouched.
                withTimeoutOrNull(5_000L) { FajrAlarmReconciler.refresh(application) }
            } catch (e: Exception) {
                Log.e(TAG, "Could not extend the alarm schedule", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "PrayerAlarmReceiver"
        const val ACTION_FAJR_ALARM = "com.example.prayeralarm.action.FAJR_ALARM"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_LOCATION_NAME = "extra_location_name"
    }
}
