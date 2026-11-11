package com.example.prayeralarm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.prayeralarm.data.preferences.ThemeMode
import com.example.prayeralarm.ui.navigation.MainScreen
import com.example.prayeralarm.ui.theme.PrayerAlarmTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = (application as PrayerAlarmApplication).preferencesManager
        setContent {
            val mode by preferences.themeMode.collectAsState(initial = ThemeMode.DARK)
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            PrayerAlarmTheme(darkTheme = dark) {
                MainScreen()
            }
        }
    }
}
