package com.example.prayeralarm.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private fun schemeFor(palette: AppPalette, dark: Boolean) =
    if (dark) darkColorScheme(
        primary = palette.goldPrimary,
        onPrimary = palette.navyDark,
        primaryContainer = palette.goldContainer,
        onPrimaryContainer = palette.onGoldContainer,
        secondary = palette.goldSecondary,
        onSecondary = palette.navyDark,
        background = palette.navyDark,
        onBackground = palette.textPrimary,
        surface = palette.navySurface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.navyCard,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.navyBorder
    ) else lightColorScheme(
        primary = palette.goldPrimary,
        onPrimary = palette.onGold,
        primaryContainer = palette.goldContainer,
        onPrimaryContainer = palette.onGoldContainer,
        secondary = palette.goldSecondary,
        onSecondary = palette.onGold,
        background = palette.navyDark,
        onBackground = palette.textPrimary,
        surface = palette.navySurface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.navyCard,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.navyBorder
    )

@Composable
fun PrayerAlarmTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = schemeFor(palette, darkTheme)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
