package com.example.prayeralarm.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prayeralarm.R
import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.ui.components.MosqueSkyline
import com.example.prayeralarm.ui.components.SkyLights
import com.example.prayeralarm.ui.home.HomeUiState
import com.example.prayeralarm.ui.home.PrayerScheduleItem
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import java.time.Duration
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** The next prayer and its countdown in the sky above the mosque. */
@Composable
fun SkyHero(uiState: HomeUiState, modifier: Modifier = Modifier) {
    val next = uiState.nextPrayer
    val hours = uiState.remainingHours.coerceAtLeast(0)
    val minutes = uiState.remainingMinutes.coerceAtLeast(0)
    val seconds = uiState.remainingSeconds.coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        SkyLights(
            dayFraction = dayFraction(next, uiState.prayerTimetable, uiState.remainingTotalSeconds),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(if (uiState.isSampleData) R.string.sample else R.string.next_prayer),
            fontSize = 14.sp,
            color = TextSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = next?.type?.displayName.orEmpty(),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp, lineHeight = 38.sp),
                fontFamily = FontFamily.Serif,
                color = TextPrimary
            )
            Text(text = next?.type?.arabicName.orEmpty(), fontSize = 23.sp, color = GoldPrimary)
        }
        Text(
            text = "%02d:%02d:%02d".format(hours, minutes, seconds),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 44.sp,
                lineHeight = 52.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            softWrap = false,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        if (next != null) {
            Text(
                text = stringResource(R.string.at_time, next.time.format(timeFormatter)),
                fontSize = 15.sp,
                color = TextSecondary
            )
        }
        Spacer(Modifier.weight(1f))
        MosqueSkyline(Modifier.padding(top = 12.dp).fillMaxWidth().height(140.dp))
    }
}

/**
 * How far the day is between Fajr and Maghrib, or null at night. Derived from the countdown,
 * so it follows the chosen city's clock and not the phone's.
 */
internal fun dayFraction(
    next: PrayerScheduleItem?,
    timetable: List<PrayerScheduleItem>,
    remainingSeconds: Long
): Float? {
    if (next == null || next.type == PrayerType.FAJR || next.type == PrayerType.ISHA) return null
    val fajr = timetable.firstOrNull { it.type == PrayerType.FAJR }?.time ?: return null
    val maghrib = timetable.firstOrNull { it.type == PrayerType.MAGHRIB }?.time ?: return null
    val day = Duration.between(fajr, maghrib).seconds
    if (day <= 0) return null
    val elapsed = Duration.between(fajr, next.time).seconds - remainingSeconds
    return (elapsed.toFloat() / day).coerceIn(0f, 1f)
}
