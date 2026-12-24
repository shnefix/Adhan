package com.example.prayeralarm.ui.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.prayeralarm.PrayerAlarmApplication
import com.example.prayeralarm.alarm.AlarmProblem
import com.example.prayeralarm.alarm.CountdownNotificationService
import com.example.prayeralarm.alarm.PrayerAlarmSchedulingViewModel
import com.example.prayeralarm.ui.alarms.AlarmPlanScreen
import com.example.prayeralarm.ui.alarms.AlarmPlanViewModel
import com.example.prayeralarm.ui.alarms.rememberAlarmProblems
import com.example.prayeralarm.ui.home.HomeScreen
import com.example.prayeralarm.ui.home.HomeViewModel
import com.example.prayeralarm.ui.locations.LocationsScreen
import com.example.prayeralarm.ui.locations.LocationsViewModel
import com.example.prayeralarm.ui.plan.MyDayScreen
import com.example.prayeralarm.ui.plan.PlanViewModel
import com.example.prayeralarm.ui.settings.SettingsScreen
import com.example.prayeralarm.ui.settings.SettingsViewModel
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.NavyBar
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.NavyDark
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun MainScreen() {
    val context = LocalContext.current.applicationContext as PrayerAlarmApplication
    val locationRepository = context.locationRepository
    val clock = java.time.Clock.systemUTC()

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            repository = locationRepository,
            calculationSettings = context.preferencesManager.calculationSettings,
            hijriAdjustment = context.preferencesManager.hijriAdjustment,
            clock = clock
        )
    )
    val locationsViewModel: LocationsViewModel = viewModel(
        factory = LocationsViewModel.Factory(
            locationRepository,
            context.preferencesManager.calculationSettings
        )
    )
    val alarmPlanViewModel: AlarmPlanViewModel = viewModel(
        factory = AlarmPlanViewModel.Factory(context.alarmPlanPreferences)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(locationRepository, context.preferencesManager)
    )
    val planViewModel: PlanViewModel = viewModel(
        factory = PlanViewModel.Factory(context.database.planDao())
    )
    viewModel<PrayerAlarmSchedulingViewModel>(
        factory = PrayerAlarmSchedulingViewModel.Factory(
            locationRepository = locationRepository,
            alarmPreferences = context.alarmPlanPreferences,
            scheduler = context.prayerAlarmScheduler,
            calculationSettings = context.preferencesManager.calculationSettings
        )
    )

    // Its switch lives in Settings, so the persistent countdown notification
    // is started/stopped here, where it is always active.
    // Read the stored value directly: the view model starts from a default (disabled)
    // config, which would stop a running service every time the app is opened.
    val storedAlarmConfig by context.alarmPlanPreferences.config.collectAsState(initial = null)
    val alarmEnabled = storedAlarmConfig?.enabled
    val countdownEnabled by context.preferencesManager.countdownEnabled.collectAsState(initial = null)
    LaunchedEffect(countdownEnabled) {
        val enabled = countdownEnabled ?: return@LaunchedEffect
        if (enabled) {
            CountdownNotificationService.start(context)
        } else {
            CountdownNotificationService.stop(context)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    fun navigateToTopLevel(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val screens = listOf(
        Screen.Home,
        Screen.MyDay,
        Screen.Alarms,
        Screen.Settings
    )

    Scaffold(
        containerColor = NavyDark,
        bottomBar = {
            HorizonBottomBar(
                screens = screens,
                // Locations is opened from Settings, so keep the Settings tab lit there.
                selectedRoute = if (currentRoute == Screen.Locations.route) Screen.Settings.route else currentRoute,
                onSelect = {
                    // Restoring the Settings tab would bring Locations straight back.
                    if (it == Screen.Settings && currentRoute == Screen.Locations.route) {
                        navController.popBackStack()
                    } else {
                        navigateToTopLevel(it.route)
                    }
                }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                val uiState by homeViewModel.uiState.collectAsState()
                val problems = rememberAlarmProblems(alarmEnabled == true)
                HomeScreen(
                    uiState = uiState,
                    // Only the worst one, so the screen still fits; the Alarms tab lists all.
                    alarmProblem = problems.firstOrNull { it != AlarmProblem.BATTERY_RESTRICTED }
                )
            }

            composable(Screen.MyDay.route) {
                val uiState by homeViewModel.uiState.collectAsState()
                MyDayScreen(homeUiState = uiState, viewModel = planViewModel)
            }

            composable(Screen.Locations.route) {
                val locationsUiState by locationsViewModel.uiState.collectAsState()
                LocationsScreen(
                    uiState = locationsUiState,
                    onBack = { navController.popBackStack() },
                    onPlaceFound = locationsViewModel::addAndSelect,
                    onSelectLocation = { location ->
                        locationsViewModel.selectLocation(location)
                    },
                    onOpenAddDialog = {
                        locationsViewModel.openAddDialog()
                    },
                    onOpenEditDialog = { location ->
                        locationsViewModel.openEditDialog(location)
                    },
                    onDismissDialog = {
                        locationsViewModel.dismissAddEditDialog()
                    },
                    onSaveLocation = locationsViewModel::saveLocation,
                    onRequestDelete = { location ->
                        locationsViewModel.requestDeleteLocation(location)
                    },
                    onCancelDelete = {
                        locationsViewModel.cancelDeleteLocation()
                    },
                    onConfirmDelete = {
                        locationsViewModel.confirmDeleteLocation()
                    }
                )
            }

            composable(Screen.Alarms.route) {
                val uiState by homeViewModel.uiState.collectAsState()
                AlarmPlanScreen(homeUiState = uiState, viewModel = alarmPlanViewModel)
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    // On top of Settings, so Back returns there.
                    onLocationChange = {
                        navController.navigate(Screen.Locations.route) { launchSingleTop = true }
                    }
                )
            }
        }
    }
}

/**
 * Icon-only bar shaped like a horizon. The open tab's icon sits in a gold sun that slides
 * along the bar, and the horizon rises over it.
 */
@Composable
private fun HorizonBottomBar(
    screens: List<Screen>,
    selectedRoute: String?,
    onSelect: (Screen) -> Unit
) {
    // The route is null for a moment when the app opens; the first tab is the start screen.
    val selectedIndex = screens.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    val sun by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 300),
        label = "sun"
    )
    val ground = NavyBar
    val horizon = NavyBorder
    val gold = GoldPrimary

    Row(
        modifier = Modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .height(80.dp)
            .drawBehind {
                // The row of tabs is mirrored in right-to-left languages.
                val fromStart = size.width * (sun + 0.5f) / screens.size
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - fromStart else fromStart
                val path = horizonPath(x)
                drawPath(path, ground)
                drawPath(path, horizon, style = Stroke(1.dp.toPx()))
                drawCircle(gold, radius = 25.dp.toPx(), center = Offset(x, SUN_CENTRE.toPx()))
            }
            .selectableGroup()
    ) {
        screens.forEachIndexed { index, screen ->
            BarItem(
                screen = screen,
                selected = index == selectedIndex,
                // 1 when the sun is on this tab, 0 when it is a whole tab away.
                lift = (1f - abs(sun - index)).coerceAtLeast(0f),
                onClick = { onSelect(screen) }
            )
        }
    }
}

@Composable
private fun RowScope.BarItem(
    screen: Screen,
    selected: Boolean,
    lift: Float,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                // Shown around the icon instead of across the whole tab.
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .offset(y = lerp(ICON_CENTRE, SUN_CENTRE, lift) - 25.dp)
                .size(50.dp)
                .indication(interactionSource, ripple(bounded = false, radius = 25.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = screen.icon,
                // The bar shows no names, so screen readers need them here.
                contentDescription = screen.title,
                tint = lerp(TextSecondary, OnGold, lift),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

private val HORIZON = 28.dp
private val SUN_CENTRE = 33.dp
private val ICON_CENTRE = 54.dp

/**
 * The ground with a hill over [x]. Runs past the sides and the bottom of the bar, so it also
 * fills the space behind the system navigation buttons.
 */
private fun DrawScope.horizonPath(x: Float) = Path().apply {
    val level = HORIZON.toPx()
    val top = 1.dp.toPx()
    val foot = 62.dp.toPx()
    val low = 36.dp.toPx()
    val high = 34.dp.toPx()
    moveTo(-size.width, level)
    lineTo(x - foot, level)
    cubicTo(x - low, level, x - high, top, x, top)
    cubicTo(x + high, top, x + low, level, x + foot, level)
    lineTo(size.width * 2, level)
    lineTo(size.width * 2, size.height * 3)
    lineTo(-size.width, size.height * 3)
    close()
}
