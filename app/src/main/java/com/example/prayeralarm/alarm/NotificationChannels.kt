package com.example.prayeralarm.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

object NotificationChannels {
    const val PRAYER_ALARM_CHANNEL = "prayer_alarm"
    const val PRAYER_COUNTDOWN_CHANNEL = "prayer_countdown"

    /** Ringing alarm. Silent as a channel: the sound is played by AlarmRingService. */
    const val ALARM_RING_CHANNEL = "fajr_alarm_ring"

    /** Used only when Android refuses to start AlarmRingService: the channel itself rings. */
    const val ALARM_FALLBACK_CHANNEL = "fajr_alarm_fallback"

    /** Evening warning that tonight's alarm would not be heard or seen. */
    const val ALARM_CHECK_CHANNEL = "alarm_check"

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val alarmChannel = NotificationChannel(
            PRAYER_ALARM_CHANNEL,
            "Prayer alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications for scheduled prayer alarms."
        }

        val countdownChannel = NotificationChannel(
            PRAYER_COUNTDOWN_CHANNEL,
            "Next prayer countdown",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent countdown to the next prayer."
            setShowBadge(false)
        }

        val ringChannel = NotificationChannel(
            ALARM_RING_CHANNEL,
            "Ringing alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Shown while a Fajr or Qiyam Al-Layl alarm is ringing."
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val fallbackChannel = NotificationChannel(
            ALARM_FALLBACK_CHANNEL,
            "Backup alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Rings when Android blocks the normal alarm."
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 700, 700)
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val checkChannel = NotificationChannel(
            ALARM_CHECK_CHANNEL,
            "Alarm warnings",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Warns in the evening when the next alarm would not be heard."
        }

        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannels(
                listOf(alarmChannel, countdownChannel, ringChannel, fallbackChannel, checkChannel)
            )
    }
}
