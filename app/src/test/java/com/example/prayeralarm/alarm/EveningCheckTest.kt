package com.example.prayeralarm.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

class EveningCheckTest {
    private val zone = ZoneId.of("Africa/Tunis")
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone)

    @Test
    fun checksTonight_orTomorrowOnceTonightHasPassed() {
        assertEquals(at(15, 21).toInstant(), EveningCheck.nextCheckAt(at(15, 10), null))
        assertEquals(at(16, 21).toInstant(), EveningCheck.nextCheckAt(at(15, 21), null))
    }

    @Test
    fun aCheckThatIsDueButNotDelivered_isNotPushedToTomorrow() {
        val pending = at(15, 21).toInstant()
        assertEquals(pending, EveningCheck.nextCheckAt(at(15, 21, 20), pending))
        assertEquals(at(16, 21).toInstant(), EveningCheck.nextCheckAt(at(16, 2), pending))
    }

    @Test
    fun batteryAlone_isReportedWeekly_butAlwaysNextToARealProblem() {
        val now = at(15, 21).toInstant()
        val battery = listOf(AlarmProblem.BATTERY_RESTRICTED)
        val both = listOf(AlarmProblem.VOLUME_LOW, AlarmProblem.BATTERY_RESTRICTED)
        val yesterday = now - Duration.ofDays(1)
        assertEquals(battery, EveningCheck.toReport(battery, now, null))
        assertEquals(emptyList<AlarmProblem>(), EveningCheck.toReport(battery, now, yesterday))
        assertEquals(battery, EveningCheck.toReport(battery, now, now - Duration.ofDays(8)))
        assertEquals(both, EveningCheck.toReport(both, now, yesterday))
    }

    @Test
    fun onlyTheBottomFifthOfTheVolumeScale_isTooQuiet() {
        assertEquals(listOf(0, 1, 2, 3), (0..16).filter { AlarmProblem.isTooQuiet(it, 16) })
        assertEquals(listOf(0, 1), (0..7).filter { AlarmProblem.isTooQuiet(it, 7) })
    }

    @Test
    fun storedAlarms_surviveARoundTrip_andBadLinesAreIgnored() {
        val alarm = ScheduledPrayerAlarm(42, 1_797_326_820_000L, "Fajr alarm", "Sousse | المدينة, 2")
        assertEquals(alarm, ScheduledAlarmStore.decode(ScheduledAlarmStore.encode(alarm)))
        assertNull(ScheduledAlarmStore.decode("garbage"))
    }
}
