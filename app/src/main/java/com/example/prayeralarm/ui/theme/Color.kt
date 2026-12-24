package com.example.prayeralarm.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Every colour the app paints with, in one palette. The named values below (NavyDark,
 * GoldPrimary...) are read from the palette of the current theme, so screens keep using the
 * same names and follow the dark/light choice automatically. They can only be read inside
 * composables.
 */
data class AppPalette(
    val navyDark: Color,
    val navySurface: Color,
    val navyCard: Color,
    val navyBorder: Color,
    val navyInset: Color,
    val navyBar: Color,
    val goldPrimary: Color,
    val goldSecondary: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val onGold: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val greenActive: Color,
    val greenActiveContainer: Color,
    val redLine: Color
)

val DarkPalette = AppPalette(
    navyDark = Color(0xFF0A1020),
    navySurface = Color(0xFF121A33),
    navyCard = Color(0xFF1D2A53),
    navyBorder = Color(0xFF26325A),
    navyInset = Color(0xFF0C1329),
    navyBar = Color(0xFF151F3D),
    goldPrimary = Color(0xFFE8B964),
    goldSecondary = Color(0xFFC99700),
    goldContainer = Color(0xFF332900),
    onGoldContainer = Color(0xFFFFE082),
    onGold = Color(0xFF1A1405),
    textPrimary = Color(0xFFF2EFE6),
    textSecondary = Color(0xFFA9B3CE),
    textTertiary = Color(0xFF8E9AB8),
    greenActive = Color(0xFF8FE3CC),
    greenActiveContainer = Color(0xFF163B36),
    redLine = Color(0xFFFF5A52)
)

val LightPalette = AppPalette(
    navyDark = Color(0xFFF6F3EA),
    navySurface = Color(0xFFFFFFFF),
    navyCard = Color(0xFFEFE9DA),
    navyBorder = Color(0xFFD9D0B8),
    navyInset = Color(0xFFE9E3D3),
    navyBar = Color(0xFFFFFFFF),
    goldPrimary = Color(0xFF8A5F00),
    goldSecondary = Color(0xFF7A5800),
    goldContainer = Color(0xFFF5E3B0),
    onGoldContainer = Color(0xFF4A3500),
    onGold = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF1B2238),
    textSecondary = Color(0xFF4A5472),
    textTertiary = Color(0xFF6A7390),
    greenActive = Color(0xFF0B7A5E),
    greenActiveContainer = Color(0xFFCDEFE4),
    redLine = Color(0xFFC62828)
)

val LocalAppPalette = staticCompositionLocalOf { DarkPalette }

val NavyDark: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.navyDark
val NavySurface: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.navySurface
val NavyCard: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.navyCard
val NavyBorder: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.navyBorder
val NavyInset: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.navyInset
val NavyBar: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.navyBar

val GoldPrimary: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.goldPrimary
val GoldSecondary: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.goldSecondary
val GoldContainer: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.goldContainer
val OnGoldContainer: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onGoldContainer
val OnGold: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onGold

val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.textPrimary
val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.textSecondary
val TextTertiary: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.textTertiary

val GreenActive: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.greenActive
val GreenActiveContainer: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.greenActiveContainer

val RedLine: Color @Composable @ReadOnlyComposable get() = LocalAppPalette.current.redLine
