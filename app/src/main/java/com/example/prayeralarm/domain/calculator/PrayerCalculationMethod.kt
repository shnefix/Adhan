package com.example.prayeralarm.domain.calculator

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab

enum class PrayerCalculationMethod(val displayName: String, val summary: String) {
    MUSLIM_WORLD_LEAGUE("Muslim World League", "Fajr 18°, Isha 17°"),
    EGYPTIAN("Egyptian General Authority of Survey", "Fajr 19.5°, Isha 17.5°"),
    KARACHI("Univ. of Islamic Sciences, Karachi", "Fajr 18°, Isha 18°"),
    UMM_AL_QURA("Umm al-Qura University, Makkah", "Fajr 18.5°, Isha 90 min after Maghrib (120 in Ramadan)"),
    NORTH_AMERICA("Islamic Society of North America", "Fajr 15°, Isha 15°"),
    TUNISIA("Tunisia (18°/18°)", "Fajr 18°, Isha 18°");

    /** Fresh parameters each call so callers cannot mutate shared state. */
    fun createParameters(
        madhab: Madhab = Madhab.SHAFI,
        highLatitude: HighLatitudeMethod = HighLatitudeMethod.DEFAULT
    ): CalculationParameters {
        val p = when (this) {
            MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            EGYPTIAN -> CalculationMethod.EGYPTIAN.parameters
            KARACHI -> CalculationMethod.KARACHI.parameters
            UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA.parameters
            NORTH_AMERICA -> CalculationMethod.NORTH_AMERICA.parameters
            TUNISIA -> CalculationMethod.OTHER.parameters.also {
                it.fajrAngle = 18.0
                it.ishaAngle = 18.0
            }
        }
        p.madhab = madhab
        p.highLatitudeRule = highLatitude.rule
        return p
    }

    companion object {
        val DEFAULT: PrayerCalculationMethod = TUNISIA
    }
}

/**
 * Limits how early Fajr and how late Isha can be on short summer nights, when the sun never
 * gets far enough below the horizon. Far from the poles the limits are not reached.
 *
 * The library's own default, the middle of the night, puts Fajr and Isha at the same minute
 * there (01:52 in Paris in June), so it is offered but is not the default here.
 */
enum class HighLatitudeMethod(val rule: HighLatitudeRule) {
    TWILIGHT_ANGLE(HighLatitudeRule.TWILIGHT_ANGLE),
    SEVENTH_OF_THE_NIGHT(HighLatitudeRule.SEVENTH_OF_THE_NIGHT),
    MIDDLE_OF_THE_NIGHT(HighLatitudeRule.MIDDLE_OF_THE_NIGHT);

    companion object {
        val DEFAULT: HighLatitudeMethod = TWILIGHT_ANGLE
    }
}

data class PrayerCalculationSettings(
    val method: PrayerCalculationMethod = PrayerCalculationMethod.DEFAULT,
    val madhab: Madhab = Madhab.SHAFI,
    val highLatitude: HighLatitudeMethod = HighLatitudeMethod.DEFAULT
)
