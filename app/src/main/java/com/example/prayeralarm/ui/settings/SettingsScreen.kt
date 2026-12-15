package com.example.prayeralarm.ui.settings

import androidx.compose.ui.res.stringResource
import com.example.prayeralarm.R
import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.prayeralarm.alarm.AlarmProblem
import com.example.prayeralarm.alarm.CountdownNotificationService
import com.example.prayeralarm.domain.calculator.HighLatitudeMethod
import com.example.prayeralarm.domain.calculator.PrayerCalculationMethod
import com.example.prayeralarm.domain.calendar.HijriDate
import com.example.prayeralarm.data.preferences.ThemeMode
import androidx.compose.material3.FilterChip
import java.time.LocalDate
import com.batoulapps.adhan.Madhab
import com.example.prayeralarm.ui.alarms.AlarmPlanViewModel
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.GoldContainer
import com.example.prayeralarm.ui.theme.GreenActive
import com.example.prayeralarm.ui.theme.GreenActiveContainer
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.NavyCard
import com.example.prayeralarm.ui.theme.NavyDark
import com.example.prayeralarm.ui.theme.NavySurface
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.OnGoldContainer
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary

private fun ignoringBatteryOptimizations(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java)
        .isIgnoringBatteryOptimizations(context.packageName)

private fun notificationsAllowed(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    alarmPlanViewModel: AlarmPlanViewModel,
    onLocationChange: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedLocation by viewModel.selectedLocation.collectAsState(initial = null)
    val calculationMethod by viewModel.calculationMethod.collectAsState(initial = PrayerCalculationMethod.DEFAULT)
    val madhab by viewModel.madhab.collectAsState(initial = Madhab.SHAFI)
    val highLatitude by viewModel.highLatitude.collectAsState(initial = HighLatitudeMethod.DEFAULT)
    val hijriAdjustment by viewModel.hijriAdjustment.collectAsState(initial = 0)
    val themeMode by viewModel.themeMode.collectAsState(initial = ThemeMode.DARK)
    val countdownEnabled by viewModel.countdownEnabled.collectAsState(initial = false)
    val planConfig by alarmPlanViewModel.config.collectAsState()

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val exactAlarmAvailable = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        alarmManager.canScheduleExactAlarms()

    var notificationsGranted by remember { mutableStateOf(notificationsAllowed(context)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        notificationsGranted = notificationsAllowed(context)
        if (countdownEnabled) {
            CountdownNotificationService.start(context)
        }
    }

    // Battery optimization lets many phones (Xiaomi, Samsung, Oppo...) kill the countdown
    // and delay alarms. The user changes it in a system dialog, so re-check on return.
    var batteryUnrestricted by remember { mutableStateOf(ignoringBatteryOptimizations(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryUnrestricted = ignoringBatteryOptimizations(context)
                notificationsGranted = notificationsAllowed(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // openFix falls back to the app's details page on phones without these screens.
    val requestBatteryExemption = { AlarmProblem.BATTERY_RESTRICTED.openFix(context) }
    val openExactAlarmPermission = { AlarmProblem.EXACT_ALARMS_OFF.openFix(context) }
    val openNotificationSettings = { AlarmProblem.NOTIFICATIONS_BLOCKED.openFix(context) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.settings),
            style = MaterialTheme.typography.headlineLarge,
            fontFamily = FontFamily.Serif,
            color = GoldPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        // ---- Location ----
        SectionLabel(stringResource(R.string.location))
        SettingsCard {
            selectedLocation?.let { location ->
                SettingsItem(
                    icon = Icons.Default.LocationOn,
                    title = stringResource(R.string.active_location),
                    subtitle = stringResource(R.string.timezone_value, location.timeZoneId),
                    onClick = onLocationChange
                ) {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = TextSecondary
                    )
                }
            } ?: run {
                SettingsItem(
                    icon = Icons.Default.LocationOff,
                    title = stringResource(R.string.no_active_location),
                    subtitle = stringResource(R.string.select_a_location_to_see_prayer)
                ) {}
                ActionButton("Select location", onLocationChange)
            }
        }

        // ---- Prayer calculation ----
        SectionLabel(
            title = stringResource(R.string.prayer_calculation),
            description = "Convention used to compute prayer times."
        )
        SettingsCard {
            var expanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth()) {
                SettingsItem(
                    icon = Icons.Default.WbSunny,
                    title = calculationMethod.displayName,
                    subtitle = calculationMethod.summary,
                    onClick = { expanded = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = stringResource(R.string.select_calculation_method),
                        modifier = Modifier.size(28.dp),
                        tint = GoldPrimary
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier
                        .background(NavySurface)
                        .border(1.dp, NavyBorder, RoundedCornerShape(12.dp))
                ) {
                    PrayerCalculationMethod.values().forEach { method ->
                        val isSelected = method == calculationMethod
                        DropdownMenuItem(
                            text = {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text(
                                        text = method.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isSelected) GoldPrimary else TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = method.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            },
                            trailingIcon = {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = stringResource(R.string.selected),
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                viewModel.setCalculationMethod(method)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        SectionLabel(stringResource(R.string.asr_calculation), "Standard is used by Shafi'i, Maliki, and Hanbali. Hanafi gives a later Asr.")
        SettingsCard {
            SettingsItem(icon = Icons.Default.WbSunny, title = stringResource(R.string.hanafi_asr),
                subtitle = if (madhab == Madhab.HANAFI) "Shadow = 2× object height" else "Shadow = 1× object height") {
                val hanafiLabel = stringResource(R.string.hanafi_asr)
                Switch(checked = madhab == Madhab.HANAFI,
                    modifier = Modifier.semantics { contentDescription = hanafiLabel },
                    onCheckedChange = { viewModel.setMadhab(if (it) Madhab.HANAFI else Madhab.SHAFI) },
                    colors = SwitchDefaults.colors(checkedThumbColor = NavyDark, checkedTrackColor = GoldPrimary,
                        uncheckedThumbColor = TextSecondary, uncheckedTrackColor = NavyCard, uncheckedBorderColor = NavyBorder))
            }
        }

        SectionLabel(
            stringResource(R.string.high_latitude),
            stringResource(R.string.high_latitude_description)
        )
        SettingsCard {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HighLatitudeMethod.entries.forEach { method ->
                    FilterChip(
                        selected = method == highLatitude,
                        onClick = { viewModel.setHighLatitude(method) },
                        label = {
                            Text(
                                stringResource(
                                    when (method) {
                                        HighLatitudeMethod.TWILIGHT_ANGLE -> R.string.high_latitude_angle
                                        HighLatitudeMethod.SEVENTH_OF_THE_NIGHT -> R.string.high_latitude_seventh
                                        HighLatitudeMethod.MIDDLE_OF_THE_NIGHT -> R.string.high_latitude_middle
                                    }
                                )
                            )
                        }
                    )
                }
            }
        }

        SectionLabel(stringResource(R.string.appearance))
        SettingsCard {
            SettingsItem(
                icon = Icons.Default.CalendarMonth,
                title = stringResource(R.string.theme),
                subtitle = themeMode.label
            ) {}
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.values().forEach { mode ->
                    FilterChip(
                        selected = mode == themeMode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
        }

        SectionLabel(stringResource(R.string.hijri_date), "Shift the calculated date when your country announces the month a day earlier or later. The date changes at midnight, not at Maghrib.")
        SettingsCard {
            SettingsItem(
                icon = Icons.Default.CalendarMonth,
                title = stringResource(R.string.date_adjustment),
                subtitle = HijriDate.format(LocalDate.now(), hijriAdjustment)
            ) {
                DayAdjuster(value = hijriAdjustment, onChange = viewModel::setHijriAdjustment)
            }
        }

        // ---- Fajr alarms (moved here from the Fajr Alarms screen) ----
        SectionLabel(title = stringResource(R.string.fajr_alarms))
        SettingsCard {
            SettingsItem(
                icon = Icons.Default.NotificationsActive,
                title = stringResource(R.string.enabled),
                subtitle = if (planConfig.enabled) {
                    "Alarms are active and will fire at the scheduled times."
                } else {
                    "Alarms are off. Turn on to schedule Fajr alarms."
                }
            ) {
                val alarmsLabel = stringResource(R.string.fajr_alarms)
                Switch(
                    checked = planConfig.enabled,
                    modifier = Modifier.semantics { contentDescription = alarmsLabel },
                    onCheckedChange = { enabled ->
                        alarmPlanViewModel.setEnabled(enabled)
                        if (enabled &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NavyDark,
                        checkedTrackColor = GoldPrimary,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = NavyCard,
                        uncheckedBorderColor = NavyBorder
                    )
                )
            }
            ItemDivider()
            SettingsItem(
                icon = Icons.Default.Info,
                title = stringResource(R.string.plan_status),
                subtitle = if (planConfig.enabled) "The alarm plan is active." else "The alarm plan is disabled. No alarms will fire."
            ) {
                StatusPill(
                    text = if (planConfig.enabled) "Active" else "Disabled",
                    positive = planConfig.enabled
                )
            }
            ItemDivider()
            SettingsItem(
                icon = Icons.Default.Alarm,
                title = stringResource(R.string.exact_alarms)
            ) {
                StatusPill(
                    text = if (exactAlarmAvailable) "Available" else "Permission required",
                    positive = exactAlarmAvailable
                )
            }
            if (!exactAlarmAvailable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ActionButton("Open exact-alarm permission", openExactAlarmPermission)
            }
            ItemDivider()
            SettingsItem(
                icon = Icons.Default.BatteryAlert,
                title = stringResource(R.string.background_running),
                subtitle = if (batteryUnrestricted) {
                    "Adhan can keep running in the background."
                } else {
                    "Battery optimization may stop alarms and the countdown."
                }
            ) {
                StatusPill(
                    text = if (batteryUnrestricted) "Allowed" else "Restricted",
                    positive = batteryUnrestricted
                )
            }
            if (!batteryUnrestricted) {
                ActionButton("Allow background running", requestBatteryExemption)
            }
        }

        // ---- Notifications ----
        SectionLabel(title = stringResource(R.string.notifications))
        SettingsCard {
            val countdownLabel = stringResource(R.string.countdown_notification)
            SettingsItem(
                icon = Icons.Default.Notifications,
                title = countdownLabel,
                subtitle = stringResource(R.string.countdown_notification_description)
            ) {
                Switch(
                    checked = countdownEnabled,
                    modifier = Modifier.semantics { contentDescription = countdownLabel },
                    onCheckedChange = { enabled ->
                        viewModel.setCountdownEnabled(enabled)
                        if (enabled && !notificationsGranted && Build.VERSION.SDK_INT >= 33) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NavyDark,
                        checkedTrackColor = GoldPrimary,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = NavyCard,
                        uncheckedBorderColor = NavyBorder
                    )
                )
            }
            ItemDivider()
            SettingsItem(
                icon = if (notificationsGranted) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                title = stringResource(R.string.notifications)
            ) {
                StatusPill(
                    text = if (notificationsGranted) "Allowed" else "Permission required",
                    positive = notificationsGranted
                )
            }
            if (!notificationsGranted) {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    ActionButton("Allow notifications") {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                ActionButton("Open notification settings", openNotificationSettings)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Building blocks
// ---------------------------------------------------------------------------------------------

@Composable
private fun SectionLabel(title: String, description: String? = null) {
    Column(
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            fontFamily = FontFamily.Serif,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NavySurface)
            .border(1.dp, NavyBorder, shape)
            .padding(bottom = 4.dp)
    ) { content() }
}

@Composable
private fun ItemDivider() {
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(NavyBorder.copy(alpha = 0.8f))
    )
}

/** One row: gold icon, title + optional subtitle on the left, trailing content on the right. */
/** − / +1 day / + control for the Hijri date adjustment. */
@Composable
private fun DayAdjuster(value: Int, onChange: (Int) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(shape)
            .border(1.dp, NavyBorder, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AdjustButton("−", "One day earlier", enabled = value > HijriDate.MIN_ADJUSTMENT) { onChange(value - 1) }
        Text(
            text = if (value == 0) "0" else "%+d".format(value),
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.Center
        )
        AdjustButton("+", "One day later", enabled = value < HijriDate.MAX_ADJUSTMENT) { onChange(value + 1) }
    }
}

@Composable
private fun AdjustButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GoldPrimary,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = TextSecondary
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) { trailing() }
    }
}

@Composable
private fun StatusPill(text: String, positive: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (positive) GreenActive else OnGoldContainer,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (positive) GreenActiveContainer else GoldContainer)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
private fun ActionButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(GoldPrimary)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = OnGold,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
