package com.example.prayeralarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.prayeralarm.PrayerAlarmApplication
import com.example.prayeralarm.data.notification.NotificationHelper
import com.example.prayeralarm.domain.calculator.PrayerTimeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * Re-applies alarms and the countdown notification after reboot, app update, date change,
 * manual time change, time-zone change and when exact alarms are allowed again (Android
 * deletes them when that permission is revoked). AlarmManager forgets all alarms on reboot.
 *
 * Until the first unlock after a reboot the settings can't be read, so the alarms are
 * restored from [ScheduledAlarmStore]; BOOT_COMPLETED follows after the unlock.
 */
class PrayerAlarmRecoveryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val application = context.applicationContext as PrayerAlarmApplication
        if (!context.isUserUnlocked()) {
            application.prayerAlarmScheduler.schedule(ScheduledAlarmStore(context).upcoming())
            return
        }
        application.prepareStorage()
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val done = try {
                    withTimeoutOrNull(5_000L) { reconcile(application); true } ?: false
                } catch (e: Exception) {
                    Log.e(TAG, "Could not re-plan the alarms", e)
                    false
                }
                // Settings unreadable: after a reboot nothing is scheduled any more, so put
                // back the alarms that were.
                if (!done) {
                    application.prayerAlarmScheduler.schedule(ScheduledAlarmStore(application).upcoming())
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun reconcile(application: PrayerAlarmApplication) {
        LegacyAlarms.cancel(application)

        val location = application.locationRepository.getActiveLocation().first()
        val config = application.alarmPlanPreferences.config.first()
        if (location == null) {
            NotificationHelper.cancel(application)
            return
        }
        val settings = application.preferencesManager.calculationSettings.first()

        FajrAlarmReconciler.reconcile(
            scheduler = application.prayerAlarmScheduler,
            location = location,
            config = config,
            settings = settings
        )

        if (!application.preferencesManager.countdownEnabled.first()) {
            NotificationHelper.cancel(application)
            return
        }

        val clock = Clock.systemUTC()
        val zone = PrayerTimeCalculator.zoneIdFor(location)
        val today = LocalDate.now(clock.withZone(zone))
        val todayTimetable =
            PrayerTimeCalculator.calculateTimetable(location, today, settings.method, settings.madhab, settings.highLatitude)
        val tomorrowTimetable =
            PrayerTimeCalculator.calculateTimetable(location, today.plusDays(1), settings.method, settings.madhab, settings.highLatitude)
        val now = Instant.now(clock)
        val countdown = PrayerTimeCalculator.computeNextPrayerAndCountdown(
            location = location,
            currentDate = today,
            now = now,
            todayTimetable = todayTimetable,
            tomorrowTimetable = tomorrowTimetable
        )
        val remainingMillis = countdown.nextPrayerDateTime
            ?.let { Duration.between(now, it).toMillis() }
            ?: 0L
        NotificationHelper.postWhenEnabled(
            context = application,
            selectedLocation = location,
            nextPrayer = countdown.nextPrayerItem,
            remainingMillis = remainingMillis
        )
        CountdownNotificationService.start(application)
    }

    private companion object {
        const val TAG = "PrayerAlarmRecovery"
    }
}
