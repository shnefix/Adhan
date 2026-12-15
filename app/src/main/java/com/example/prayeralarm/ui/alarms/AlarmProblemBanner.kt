package com.example.prayeralarm.ui.alarms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.prayeralarm.R
import com.example.prayeralarm.alarm.AlarmProblem
import com.example.prayeralarm.ui.theme.GoldContainer
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.TextPrimary
import kotlinx.coroutines.delay

/** Current problems, re-checked while the screen is visible (volume keys, return from settings). */
@Suppress("DEPRECATION")
@Composable
fun rememberAlarmProblems(alarmsEnabled: Boolean): List<AlarmProblem> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var problems by remember { mutableStateOf(emptyList<AlarmProblem>()) }
    LaunchedEffect(alarmsEnabled, lifecycleOwner) {
        if (!alarmsEnabled) {
            problems = emptyList()
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                problems = AlarmProblem.detect(context)
                delay(2_000L)
            }
        }
    }
    return problems
}

@Composable
fun AlarmProblemBanner(problem: AlarmProblem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GoldContainer)
            .border(1.dp, GoldPrimary.copy(alpha = 0.5f), shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(problem.message),
            fontSize = 14.sp,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.fix),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = OnGold,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(GoldPrimary)
                .clickable(role = Role.Button) { problem.openFix(context) }
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
