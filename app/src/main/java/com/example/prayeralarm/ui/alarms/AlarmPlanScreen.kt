package com.example.prayeralarm.ui.alarms

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.prayeralarm.R
import com.example.prayeralarm.domain.alarm.AlarmPlanConfig
import com.example.prayeralarm.domain.alarm.AlarmPlanGenerator
import com.example.prayeralarm.domain.alarm.FajrAlarmMode
import com.example.prayeralarm.ui.components.AppSwitch
import com.example.prayeralarm.ui.components.ErrorBanner
import com.example.prayeralarm.ui.components.GroupCard
import com.example.prayeralarm.ui.components.GroupLabel
import com.example.prayeralarm.ui.components.MosqueSkyline
import com.example.prayeralarm.ui.components.RowDivider
import com.example.prayeralarm.ui.components.ScreenColumn
import com.example.prayeralarm.ui.components.ScreenTitle
import com.example.prayeralarm.ui.components.SegmentedControl
import com.example.prayeralarm.ui.components.SettingRow
import com.example.prayeralarm.ui.components.Stepper
import com.example.prayeralarm.ui.home.HomeUiState
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** When the next alarm rings, one switch for it, and the settings of the chosen mode. */
@Composable
fun AlarmPlanScreen(
    homeUiState: HomeUiState,
    viewModel: AlarmPlanViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    var showSoundDialog by remember { mutableStateOf(false) }
    val problems = rememberAlarmProblems(config.enabled)
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* A refusal shows up as a problem banner. */ }

    // config.activeMode is null while the alarm is off; the chosen mode stays editable then.
    val active = FajrAlarmMode.entries.firstOrNull { config.isModeEnabled(it) }
    val now = Instant.now()
    val series = active?.let { AlarmPlanGenerator.nextSeries(homeUiState.fajrTimes, config, it, now) }
    val upcoming = series?.times.orEmpty().filter { it.toInstant().isAfter(now) }

    ScreenColumn(modifier) {
        ScreenTitle(stringResource(R.string.fajr_alarms))

        NextAlarmCard(
            config = config,
            upcoming = upcoming,
            fajrAt = series?.fajrAt,
            today = homeUiState.currentDate,
            onEnabledChange = { enabled ->
                viewModel.setEnabled(enabled)
                if (enabled) {
                    if (active == null) viewModel.setModeEnabled(FajrAlarmMode.BEFORE_FAJR, true)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        )

        problems.forEach { AlarmProblemBanner(it) }
        errorMessage?.let { ErrorBanner(message = it) }

        GroupLabel(stringResource(R.string.when_to_wake_me))
        val modes = FajrAlarmMode.entries
        SegmentedControl(
            options = modes.map { stringResource(it.shortLabel) },
            selectedIndex = modes.indexOf(active),
            onSelect = { if (modes[it] != active) viewModel.setModeEnabled(modes[it], true) }
        )

        GroupCard {
            when (active) {
                FajrAlarmMode.BEFORE_FAJR, FajrAlarmMode.QIYAM_AL_LAYL -> {
                    val minutesTitle = stringResource(R.string.minutes_before_fajr)
                    SettingRow(
                        title = minutesTitle,
                        subtitle = stringResource(R.string.range_tap_to_type, active.minMinutes, active.maxMinutes),
                        trailing = {
                            Stepper(minutesTitle, config.minutesFor(active), active.range, step = 5) {
                                viewModel.setMinutes(active, it)
                            }
                        }
                    )
                    RowDivider()
                    val countTitle = stringResource(R.string.number_of_alarms)
                    SettingRow(
                        title = countTitle,
                        subtitle = stringResource(R.string.one_minute_apart),
                        trailing = {
                            Stepper(countTitle, config.countFor(active), 1..FajrAlarmMode.MAX_COUNT) {
                                viewModel.setCount(active, it)
                            }
                        }
                    )
                    RowDivider()
                }

                FajrAlarmMode.AROUND_FAJR -> {
                    val beforeTitle = stringResource(R.string.alarms_before_fajr)
                    SettingRow(
                        title = beforeTitle,
                        subtitle = stringResource(R.string.one_minute_apart),
                        trailing = {
                            Stepper(beforeTitle, config.aroundBefore, 0..FajrAlarmMode.MAX_COUNT) {
                                viewModel.setAroundCounts(before = it)
                            }
                        }
                    )
                    RowDivider()
                    val afterTitle = stringResource(R.string.alarms_after_fajr)
                    SettingRow(
                        title = afterTitle,
                        subtitle = stringResource(R.string.also_rings_at_fajr),
                        trailing = {
                            Stepper(afterTitle, config.aroundAfter, 0..FajrAlarmMode.MAX_COUNT) {
                                viewModel.setAroundCounts(after = it)
                            }
                        }
                    )
                    RowDivider()
                }

                null -> Unit
            }
            SettingRow(
                title = stringResource(R.string.alarm_sound),
                value = config.soundName ?: stringResource(
                    if (config.soundUri == null) R.string.sound_default else R.string.sound_custom
                ),
                onClick = { showSoundDialog = true }
            )
        }

        Text(
            text = stringResource(R.string.alarm_footnote),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }

    if (showSoundDialog) {
        AlarmSoundDialog(
            currentUriString = config.soundUri,
            currentName = config.soundName,
            onUse = { picked ->
                viewModel.setSound(picked.uriString, picked.name)
                showSoundDialog = false
            },
            onDismiss = { showSoundDialog = false }
        )
    }
}

private val FajrAlarmMode.shortLabel: Int
    get() = when (this) {
        FajrAlarmMode.BEFORE_FAJR -> R.string.mode_before
        FajrAlarmMode.QIYAM_AL_LAYL -> R.string.mode_qiyam
        FajrAlarmMode.AROUND_FAJR -> R.string.mode_around
    }

/** The time that matters, computed with the same code that schedules the alarms. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NextAlarmCard(
    config: AlarmPlanConfig,
    upcoming: List<ZonedDateTime>,
    fajrAt: ZonedDateTime?,
    today: LocalDate,
    onEnabledChange: (Boolean) -> Unit
) {
    val first = upcoming.firstOrNull()
    GroupCard {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        !config.enabled -> stringResource(R.string.alarm_is_off)
                        first == null -> stringResource(R.string.no_alarm_planned)
                        else -> stringResource(R.string.rings_on_day, dayLabel(first.toLocalDate(), today))
                    },
                    fontSize = 15.sp,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                AppSwitch(config.enabled, stringResource(R.string.fajr_alarm), onEnabledChange)
            }
            Text(
                text = first?.format(timeFormatter) ?: "--:--",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 56.sp,
                    lineHeight = 64.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (config.enabled) TextPrimary else TextSecondary
            )
            if (fajrAt != null) {
                Text(
                    text = stringResource(R.string.fajr_is_at, fajrAt.format(timeFormatter)),
                    fontSize = 15.sp,
                    color = TextSecondary
                )
            }
            if (upcoming.size > 1) {
                Text(
                    text = pluralStringResource(R.plurals.alarms_in_total, upcoming.size, upcoming.size),
                    fontSize = 14.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    upcoming.forEach { time ->
                        val atFajr = time == fajrAt
                        Text(
                            text = time.format(timeFormatter),
                            fontSize = 15.sp,
                            fontWeight = if (atFajr) FontWeight.Bold else FontWeight.Medium,
                            color = if (atFajr) GoldPrimary else TextPrimary
                        )
                    }
                }
            }
        }
        MosqueSkyline(Modifier.fillMaxWidth().height(64.dp))
    }
}

@Composable
private fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.today_inline)
    today.plusDays(1) -> stringResource(R.string.tomorrow_inline)
    else -> stringResource(R.string.on_weekday, date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH))
}
