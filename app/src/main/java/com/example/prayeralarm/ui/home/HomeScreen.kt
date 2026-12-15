package com.example.prayeralarm.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.alarm.AlarmProblem
import com.example.prayeralarm.ui.alarms.AlarmProblemBanner
import com.example.prayeralarm.ui.components.ScreenTitle
import com.example.prayeralarm.ui.home.components.PrayerTimetable
import com.example.prayeralarm.ui.home.components.SkyHero
import com.example.prayeralarm.ui.theme.NavyDark
import com.example.prayeralarm.ui.theme.PrayerAlarmTheme

/**
 * The sky takes whatever height the date and the prayer list leave. Scrolls only when the
 * screen is too small for everything (large text, a warning).
 */
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    modifier: Modifier = Modifier,
    alarmProblem: AlarmProblem? = null
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize().background(NavyDark)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .height(IntrinsicSize.Max)
        ) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
                ScreenTitle(uiState.hijriDate)
                alarmProblem?.let { AlarmProblemBanner(it, Modifier.padding(top = 10.dp)) }
            }
            SkyHero(uiState, Modifier.weight(1f))
            PrayerTimetable(
                timetable = uiState.prayerTimetable,
                remainingSeconds = uiState.remainingTotalSeconds,
                isPastAllPrayers = uiState.isPastAllPrayers,
                modifier = Modifier.padding(top = 22.dp, bottom = 14.dp)
            )
        }
    }
}

@Preview(name = "Home Screen", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenPreview() {
    PrayerAlarmTheme(darkTheme = true) {
        HomeScreen(uiState = HomeViewModel.createPreviewState())
    }
}
