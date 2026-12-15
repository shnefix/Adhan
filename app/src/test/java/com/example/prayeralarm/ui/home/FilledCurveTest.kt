package com.example.prayeralarm.ui.home

import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.ui.home.components.filledCurve
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class FilledCurveTest {
    private fun day(next: PrayerType?, isha: LocalTime = LocalTime.of(19, 30)) = listOf(
        PrayerType.FAJR to LocalTime.of(6, 0),
        PrayerType.DHUHR to LocalTime.of(12, 0),
        PrayerType.ASR to LocalTime.of(15, 0),
        PrayerType.MAGHRIB to LocalTime.of(18, 0),
        PrayerType.ISHA to isha
    ).map { (type, time) -> PrayerScheduleItem(type, time, isNextPrayer = type == next) }

    private fun filled(next: PrayerType, remaining: Long) = filledCurve(day(next), remaining, false)

    // Circles sit at 0.7, 1.7, 2.7, 3.7 and 4.7 of 5.4.
    @Test
    fun `gold moves from one circle to the next with the countdown`() {
        assertEquals(0.7f / 5.4f, filled(PrayerType.DHUHR, 6 * 3600), 0.001f)
        assertEquals(1.2f / 5.4f, filled(PrayerType.DHUHR, 3 * 3600), 0.001f)
        assertEquals(0.5f, filled(PrayerType.ASR, 0), 0.001f)
        assertEquals(0.5f, filled(PrayerType.MAGHRIB, 3 * 3600), 0.001f)
    }

    @Test
    fun `empty before Fajr and full after Isha`() {
        assertEquals(0f, filled(PrayerType.FAJR, 60), 0f)
        assertEquals(1f, filledCurve(day(null), 60, isPastAllPrayers = true), 0f)
        assertEquals(0f, filledCurve(day(null), 60, isPastAllPrayers = false), 0f)
    }

    @Test
    fun `Isha after midnight still fills gradually`() {
        val day = day(PrayerType.ISHA, isha = LocalTime.of(0, 0))
        assertEquals(4.2f / 5.4f, filledCurve(day, 3 * 3600, false), 0.001f)
    }
}
