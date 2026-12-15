package com.example.prayeralarm.alarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat
import com.example.prayeralarm.R

/** Something on the phone that would stop an alarm from being heard or seen, worst first. */
enum class AlarmProblem(@StringRes val message: Int) {
    EXACT_ALARMS_OFF(R.string.problem_exact_alarms_off),
    VOLUME_LOW(R.string.problem_volume_low),
    TOTAL_SILENCE(R.string.problem_total_silence),
    NOTIFICATIONS_BLOCKED(R.string.problem_notifications_blocked),
    FULL_SCREEN_BLOCKED(R.string.problem_full_screen_blocked),

    /** Only a risk, not a certain failure, so it is reported less insistently. */
    BATTERY_RESTRICTED(R.string.problem_battery_restricted);

    /** The system screen where the user can fix this. */
    @SuppressLint("BatteryLife")
    fun fixIntent(context: Context): Intent {
        val packageUri = Uri.parse("package:${context.packageName}")
        val intent = when (this) {
            EXACT_ALARMS_OFF -> Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", packageUri)
            VOLUME_LOW -> Intent(Settings.ACTION_SOUND_SETTINGS)
            TOTAL_SILENCE -> Intent("android.settings.ZEN_MODE_SETTINGS")
            NOTIFICATIONS_BLOCKED -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            FULL_SCREEN_BLOCKED ->
                Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", packageUri)
            BATTERY_RESTRICTED ->
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri)
        }
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Opens [fixIntent], or the app's details page on phones that lack that screen. */
    fun openFix(context: Context) {
        runCatching { context.startActivity(fixIntent(context)) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    companion object {
        /** Bottom fifth of the scale. Many phones never let the alarm volume reach 0. */
        internal fun isTooQuiet(volume: Int, max: Int): Boolean = volume * 5 <= max

        fun detect(context: Context): List<AlarmProblem> {
            val notifications = context.getSystemService(NotificationManager::class.java)
            val audio = context.getSystemService(AudioManager::class.java)
            val power = context.getSystemService(PowerManager::class.java)
            val alarms = context.getSystemService(AlarmManager::class.java)
            val ringChannelBlocked = notifications
                .getNotificationChannel(NotificationChannels.ALARM_RING_CHANNEL)
                ?.importance == NotificationManager.IMPORTANCE_NONE

            return buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarms.canScheduleExactAlarms()) {
                    add(EXACT_ALARMS_OFF)
                }
                if (isTooQuiet(
                        volume = audio.getStreamVolume(AudioManager.STREAM_ALARM),
                        max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                    )
                ) {
                    add(VOLUME_LOW)
                }
                if (notifications.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE) {
                    add(TOTAL_SILENCE)
                }
                if (ringChannelBlocked || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                    add(NOTIFICATIONS_BLOCKED)
                }
                if (Build.VERSION.SDK_INT >= 34 && !notifications.canUseFullScreenIntent()) {
                    add(FULL_SCREEN_BLOCKED)
                }
                if (!power.isIgnoringBatteryOptimizations(context.packageName)) add(BATTERY_RESTRICTED)
            }
        }
    }
}
