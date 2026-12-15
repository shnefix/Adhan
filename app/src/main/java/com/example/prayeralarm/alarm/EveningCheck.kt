package com.example.prayeralarm.alarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.prayeralarm.R
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Around 21:00, while there is still time to fix it, warns about anything that would keep
 * the coming night's alarm from being heard or seen (see [AlarmProblem]).
 */
object EveningCheck {
    private val CHECK_TIME: LocalTime = LocalTime.of(21, 0)
    private val OVERDUE_LIMIT: Duration = Duration.ofHours(2)
    private val NIGHT: Duration = Duration.ofHours(15)
    private val BATTERY_REMINDER_INTERVAL: Duration = Duration.ofDays(7)

    private const val PREFS = "evening_check"
    private const val KEY_PENDING = "pending_at"
    private const val KEY_BATTERY_WARNED = "battery_warned_at"
    private const val REQUEST_CODE = 5001
    private const val NOTIFICATION_ID = 5002
    private const val TAG = "EveningCheck"

    /**
     * When to check next. The system may deliver the check late; one that is already due is
     * kept, so that re-planning the alarms meanwhile does not push it to tomorrow.
     */
    internal fun nextCheckAt(now: ZonedDateTime, pending: Instant?): Instant {
        val current = now.toInstant()
        if (pending != null && pending <= current && pending > current - OVERDUE_LIMIT) return pending
        val today = now.toLocalDate().atTime(CHECK_TIME).atZone(now.zone)
        val next = if (today.isAfter(now)) today else today.plusDays(1)
        return next.toInstant()
    }

    /** Battery restriction alone is only a risk: mention it weekly instead of every evening. */
    internal fun toReport(
        problems: List<AlarmProblem>,
        now: Instant,
        batteryWarnedAt: Instant?
    ): List<AlarmProblem> {
        val onlyBattery = problems == listOf(AlarmProblem.BATTERY_RESTRICTED)
        val warnedRecently = batteryWarnedAt != null && batteryWarnedAt > now - BATTERY_REMINDER_INTERVAL
        return if (onlyBattery && warnedRecently) emptyList() else problems
    }

    /**
     * Deliberately an inexact alarm: it needs no permission, so it survives the user
     * revoking exact alarms, which is one of the things it has to report.
     */
    fun schedule(context: Context) {
        val prefs = prefs(context)
        val pending = prefs.getLong(KEY_PENDING, 0L).takeIf { it > 0L }?.let(Instant::ofEpochMilli)
        val at = nextCheckAt(ZonedDateTime.now(), pending).toEpochMilli()
        prefs.edit().putLong(KEY_PENDING, at).apply()
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent(context))
    }

    fun cancel(context: Context) {
        prefs(context).edit().remove(KEY_PENDING).apply()
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context))
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    internal fun run(context: Context) {
        val prefs = prefs(context)
        prefs.edit().remove(KEY_PENDING).apply()
        val now = Instant.now()
        val next = ScheduledAlarmStore(context).upcoming(now.toEpochMilli()).firstOrNull() ?: return
        schedule(context)
        if (next.triggerAtMillis > (now + NIGHT).toEpochMilli()) return

        val batteryWarnedAt = prefs.getLong(KEY_BATTERY_WARNED, 0L)
            .takeIf { it > 0L }?.let(Instant::ofEpochMilli)
        val problems = toReport(AlarmProblem.detect(context), now, batteryWarnedAt)
        if (problems.isEmpty()) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            return
        }
        if (AlarmProblem.BATTERY_RESTRICTED in problems) {
            prefs.edit().putLong(KEY_BATTERY_WARNED, now.toEpochMilli()).apply()
        }
        notify(context, problems)
    }

    @SuppressLint("MissingPermission")
    private fun notify(context: Context, problems: List<AlarmProblem>) {
        NotificationChannels.create(context)
        val text = problems.joinToString("\n") { context.getString(it.message) }
        val fix = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            problems.first().fixIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.ALARM_CHECK_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alarm_check_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(fix)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Notifications are blocked; the app shows the same warnings on its own screens.
            Log.w(TAG, "Could not post the alarm check", e)
        }
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, EveningCheckReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun prefs(context: Context) = context.applicationContext
        .createDeviceProtectedStorageContext()
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

class EveningCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = EveningCheck.run(context)
}
