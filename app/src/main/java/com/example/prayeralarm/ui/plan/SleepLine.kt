package com.example.prayeralarm.ui.plan

import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

private val SLEEP: Duration = Duration.ofHours(7)

/**
 * The red line at the end of the day: from there on, less than 7 hours are left until [fajr].
 *
 * @property time When that is, or null when it is already so at Isha. The line then stands for
 *   Isha itself, as it never goes before it.
 */
internal class SleepLine(isha: LocalTime, private val fajr: ZonedDateTime) {
    private val ishaAt = fajr.with(isha).let { if (it.isAfter(fajr)) it.minusDays(1) else it }
    private val lineAt = fajr.minus(SLEEP)

    val time: LocalTime? = if (lineAt.isBefore(ishaAt)) null else lineAt.toLocalTime()

    /** How far the time from Isha to the line has passed, from 0 to 1. */
    fun shareSinceIsha(secondsToFajr: Long): Float {
        val all = Duration.between(ishaAt, lineAt).seconds
        val passed = Duration.between(ishaAt, fajr).seconds - secondsToFajr
        return if (all <= 0) 1f else (passed.toFloat() / all).coerceIn(0f, 1f)
    }
}
