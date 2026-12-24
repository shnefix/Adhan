package com.example.prayeralarm.ui.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime
import java.time.ZonedDateTime

class SleepLineTest {
    private fun line(isha: String, fajr: String) =
        SleepLine(LocalTime.parse(isha), ZonedDateTime.parse("2026-06-21T$fajr:00+01:00[Africa/Tunis]"))

    @Test
    fun `is 7 hours before Fajr when that is after Isha`() {
        assertEquals(LocalTime.of(22, 51), line("18:40", "05:51").time)
        assertEquals(LocalTime.of(0, 30), line("23:00", "07:30").time)
    }

    @Test
    fun `stays at Isha when fewer than 7 hours are left by then`() {
        assertNull(line("21:20", "03:05").time)
        assertNull(line("00:20", "03:05").time)
        assertEquals(1f, line("21:20", "03:05").shareSinceIsha(3600), 0f)
    }

    @Test
    fun `exactly 7 hours at Isha still shows the time`() {
        assertEquals(LocalTime.of(21, 0), line("21:00", "04:00").time)
    }

    @Test
    fun `fills up from Isha to the line`() {
        // Isha at 20:00, the line at 22:00.
        val line = line("20:00", "05:00")
        assertEquals(0f, line.shareSinceIsha(9 * 3600), 0.001f)
        assertEquals(0.5f, line.shareSinceIsha(8 * 3600), 0.001f)
        assertEquals(1f, line.shareSinceIsha(3 * 3600), 0.001f)
    }
}
