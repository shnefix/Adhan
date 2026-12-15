package com.example.prayeralarm.ui.home

import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.ui.home.components.dayFraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class DayFractionTest {
    private val times = listOf(
        PrayerScheduleItem(PrayerType.FAJR, LocalTime.of(6, 0)),
        PrayerScheduleItem(PrayerType.DHUHR, LocalTime.of(12, 0)),
        PrayerScheduleItem(PrayerType.ASR, LocalTime.of(15, 0)),
        PrayerScheduleItem(PrayerType.MAGHRIB, LocalTime.of(18, 0)),
        PrayerScheduleItem(PrayerType.ISHA, LocalTime.of(19, 30))
    )

    @Test
    fun `sun crosses the sky between Fajr and Maghrib`() {
        assertEquals(0f, dayFraction(times[1], times, 6 * 3600)!!, 0.001f)
        assertEquals(0.5f, dayFraction(times[2], times, 3 * 3600)!!, 0.001f)
        assertEquals(1f, dayFraction(times[3], times, 0)!!, 0.001f)
    }

    @Test
    fun `it is night while waiting for Isha or Fajr`() {
        assertNull(dayFraction(times[4], times, 60))
        assertNull(dayFraction(times[0], times, 60))
        assertNull(dayFraction(null, times, 60))
    }
}
