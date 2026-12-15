package com.example.prayeralarm

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.prayeralarm.alarm.AlarmRingActivity
import com.example.prayeralarm.alarm.AlarmRingState
import com.example.prayeralarm.data.preferences.ThemeMode
import com.example.prayeralarm.ui.navigation.MainScreen
import com.example.prayeralarm.ui.theme.PrayerAlarmTheme
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The ring screen is not in Recents, so opening the app while an alarm rings must
        // lead back to the stop button (the only way to it when notifications are blocked).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                AlarmRingState.ringing.filterNotNull().collect {
                    startActivity(Intent(this@MainActivity, AlarmRingActivity::class.java))
                }
            }
        }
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
