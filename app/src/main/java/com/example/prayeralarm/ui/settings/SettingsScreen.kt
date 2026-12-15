package com.example.prayeralarm.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.batoulapps.adhan.Madhab
import com.example.prayeralarm.R
import com.example.prayeralarm.alarm.AlarmProblem
import com.example.prayeralarm.alarm.CountdownNotificationService
import com.example.prayeralarm.data.preferences.ThemeMode
import com.example.prayeralarm.domain.calculator.HighLatitudeMethod
import com.example.prayeralarm.domain.calculator.PrayerCalculationMethod
import com.example.prayeralarm.domain.calculator.PrayerTimeCalculator
import com.example.prayeralarm.domain.calendar.HijriDate
import com.example.prayeralarm.domain.model.PrayerTimeAdjustments
import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.domain.model.SavedLocation
import com.example.prayeralarm.ui.alarms.rememberAlarmProblems
import com.example.prayeralarm.ui.components.AppDialog
import com.example.prayeralarm.ui.components.AppSwitch
import com.example.prayeralarm.ui.components.Choice
import com.example.prayeralarm.ui.components.ChoiceDialog
import com.example.prayeralarm.ui.components.GroupCard
import com.example.prayeralarm.ui.components.GroupLabel
import com.example.prayeralarm.ui.components.RowDivider
import com.example.prayeralarm.ui.components.ScreenColumn
import com.example.prayeralarm.ui.components.ScreenTitle
import com.example.prayeralarm.ui.components.SettingRow
import com.example.prayeralarm.ui.components.Stepper
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.GreenActive
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private enum class OpenDialog { METHOD, ASR, ADJUST, SUMMER_NIGHTS, THEME, HIJRI, ALARM_CHECK }

/** Short rows showing the current choice; the explanation and the options open in a dialog. */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onLocationChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val location by viewModel.selectedLocation.collectAsState(initial = null)
    val method by viewModel.calculationMethod.collectAsState(initial = PrayerCalculationMethod.DEFAULT)
    val madhab by viewModel.madhab.collectAsState(initial = Madhab.SHAFI)
    val highLatitude by viewModel.highLatitude.collectAsState(initial = HighLatitudeMethod.DEFAULT)
    val hijriAdjustment by viewModel.hijriAdjustment.collectAsState(initial = 0)
    val themeMode by viewModel.themeMode.collectAsState(initial = ThemeMode.DARK)
    val countdownEnabled by viewModel.countdownEnabled.collectAsState(initial = false)
    // Checked even while the alarm is off, so it can be put right before it is needed.
    val problems = rememberAlarmProblems(alarmsEnabled = true)
    var dialog by remember { mutableStateOf<OpenDialog?>(null) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        if (countdownEnabled) CountdownNotificationService.start(context)
    }

    ScreenColumn(modifier) {
        ScreenTitle(stringResource(R.string.settings))

        GroupLabel(stringResource(R.string.prayer_times))
        GroupCard {
            SettingRow(
                title = stringResource(R.string.location),
                value = location?.name ?: stringResource(R.string.choose),
                onClick = onLocationChange
            )
            RowDivider()
            SettingRow(
                title = stringResource(R.string.method),
                // A city can have its own method, which then wins over this one.
                subtitle = location?.calculationMethod?.let {
                    stringResource(R.string.city_uses_own_method, location?.name.orEmpty(), it.displayName)
                },
                value = method.displayName,
                onClick = { dialog = OpenDialog.METHOD }
            )
            RowDivider()
            SettingRow(
                title = stringResource(R.string.asr_time),
                value = stringResource(if (madhab == Madhab.HANAFI) R.string.asr_hanafi else R.string.asr_standard),
                onClick = { dialog = OpenDialog.ASR }
            )
            RowDivider()
            SettingRow(
                title = stringResource(R.string.adjust_times),
                value = stringResource(
                    if (location?.adjustments?.isEmpty != false) R.string.no_change else R.string.adjusted
                ),
                onClick = { if (location != null) dialog = OpenDialog.ADJUST else onLocationChange() }
            )
            RowDivider()
            SettingRow(
                title = stringResource(R.string.high_latitude),
                value = stringResource(highLatitude.label),
                onClick = { dialog = OpenDialog.SUMMER_NIGHTS }
            )
        }

        GroupLabel(stringResource(R.string.display))
        GroupCard {
            SettingRow(
                title = stringResource(R.string.theme),
                value = themeMode.label,
                onClick = { dialog = OpenDialog.THEME }
            )
            RowDivider()
            SettingRow(
                title = stringResource(R.string.hijri_date),
                value = hijriShiftLabel(hijriAdjustment),
                onClick = { dialog = OpenDialog.HIJRI }
            )
            RowDivider()
            val countdownLabel = stringResource(R.string.countdown_notification)
            SettingRow(
                title = countdownLabel,
                subtitle = stringResource(R.string.countdown_notification_description),
                trailing = {
                    AppSwitch(countdownEnabled, countdownLabel) { enabled ->
                        viewModel.setCountdownEnabled(enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }
            )
        }

        GroupLabel(stringResource(R.string.reliability))
        GroupCard {
            SettingRow(
                title = stringResource(R.string.alarm_check),
                value = if (problems.isEmpty()) stringResource(R.string.all_good)
                else stringResource(R.string.count_to_fix, problems.size),
                valueColor = if (problems.isEmpty()) GreenActive else GoldPrimary,
                onClick = { dialog = OpenDialog.ALARM_CHECK }
            )
        }
    }

    val close = { dialog = null }
    when (dialog) {
        OpenDialog.METHOD -> ChoiceDialog(
            title = stringResource(R.string.calculation_method),
            choices = PrayerCalculationMethod.entries.map { Choice(it, it.displayName, it.summary) },
            selected = method,
            onSelect = viewModel::setCalculationMethod,
            onDismiss = close
        )

        OpenDialog.ASR -> ChoiceDialog(
            title = stringResource(R.string.asr_time),
            choices = listOf(
                Choice(
                    Madhab.SHAFI,
                    stringResource(R.string.asr_standard),
                    stringResource(R.string.asr_standard_detail)
                ),
                Choice(
                    Madhab.HANAFI,
                    stringResource(R.string.asr_hanafi),
                    stringResource(R.string.asr_hanafi_detail)
                )
            ),
            selected = madhab,
            onSelect = viewModel::setMadhab,
            onDismiss = close
        )

        OpenDialog.SUMMER_NIGHTS -> ChoiceDialog(
            title = stringResource(R.string.high_latitude),
            description = stringResource(R.string.high_latitude_description),
            choices = HighLatitudeMethod.entries.map { Choice(it, stringResource(it.label)) },
            selected = highLatitude,
            onSelect = viewModel::setHighLatitude,
            onDismiss = close
        )

        OpenDialog.THEME -> ChoiceDialog(
            title = stringResource(R.string.theme),
            choices = ThemeMode.entries.map { Choice(it, it.label) },
            selected = themeMode,
            onSelect = viewModel::setThemeMode,
            onDismiss = close
        )

        OpenDialog.HIJRI -> ChoiceDialog(
            title = stringResource(R.string.hijri_date),
            description = stringResource(R.string.hijri_description),
            choices = (HijriDate.MIN_ADJUSTMENT..HijriDate.MAX_ADJUSTMENT).map {
                Choice(it, HijriDate.format(LocalDate.now(), it), hijriShiftLabel(it))
            },
            selected = hijriAdjustment,
            onSelect = viewModel::setHijriAdjustment,
            onDismiss = close
        )

        OpenDialog.ADJUST -> location?.let { city ->
            AdjustTimesDialog(
                location = city,
                timesFor = { PrayerTimeCalculator.calculateTimetable(
                    it, LocalDate.now(PrayerTimeCalculator.zoneIdFor(it)), method, madhab, highLatitude
                ).items.associate { item -> item.type to item.time.format(timeFormatter) } },
                onSave = { viewModel.setAdjustments(city, it) },
                onDismiss = close
            )
        }

        OpenDialog.ALARM_CHECK -> AlarmCheckDialog(problems, close)
        null -> Unit
    }
}

private val HighLatitudeMethod.label: Int
    get() = when (this) {
        HighLatitudeMethod.TWILIGHT_ANGLE -> R.string.high_latitude_angle
        HighLatitudeMethod.SEVENTH_OF_THE_NIGHT -> R.string.high_latitude_seventh
        HighLatitudeMethod.MIDDLE_OF_THE_NIGHT -> R.string.high_latitude_middle
    }

@Composable
private fun hijriShiftLabel(days: Int): String = stringResource(
    when {
        days <= -2 -> R.string.hijri_minus_2
        days == -1 -> R.string.hijri_minus_1
        days == 0 -> R.string.no_change
        days == 1 -> R.string.hijri_plus_1
        else -> R.string.hijri_plus_2
    }
)

/** Minutes added to each prayer of one city, next to the time they result in. */
@Composable
private fun AdjustTimesDialog(
    location: SavedLocation,
    timesFor: (SavedLocation) -> Map<PrayerType, String>,
    onSave: (PrayerTimeAdjustments) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(location.adjustments) }
    val times = remember(draft) { timesFor(location.copy(adjustments = draft)) }
    AppDialog(
        title = stringResource(R.string.adjust_times),
        onDismiss = onDismiss,
        closeLabel = stringResource(R.string.cancel),
        confirmButton = {
            TextButton(onClick = { onSave(draft); onDismiss() }) {
                Text(stringResource(R.string.save), color = GoldPrimary, fontWeight = FontWeight.Bold)
            }
        }
    ) {
        Text(
            text = stringResource(R.string.adjust_times_description, location.name),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        val max = PrayerTimeAdjustments.MAX_MINUTES
        PrayerType.entries.forEach { type ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = times[type].orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Stepper(
                    title = type.displayName,
                    value = draft.minutesFor(type),
                    range = -max..max,
                    editable = false,
                    format = { if (it == 0) "0" else "%+d".format(it) },
                    onChange = { draft = draft.with(type, it) }
                )
            }
        }
    }
}

private fun PrayerTimeAdjustments.with(type: PrayerType, minutes: Int) = when (type) {
    PrayerType.FAJR -> copy(fajr = minutes)
    PrayerType.DHUHR -> copy(dhuhr = minutes)
    PrayerType.ASR -> copy(asr = minutes)
    PrayerType.MAGHRIB -> copy(maghrib = minutes)
    PrayerType.ISHA -> copy(isha = minutes)
}

/** Everything on the phone that could keep an alarm from waking the user, each with its fix. */
@Composable
private fun AlarmCheckDialog(problems: List<AlarmProblem>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AppDialog(stringResource(R.string.alarm_check), onDismiss) {
        if (problems.isEmpty()) {
            Text(
                text = stringResource(R.string.alarm_check_ok),
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
        }
        problems.forEach { problem ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(problem.message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { problem.openFix(context) }) {
                    Text(stringResource(R.string.fix), color = GoldPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
