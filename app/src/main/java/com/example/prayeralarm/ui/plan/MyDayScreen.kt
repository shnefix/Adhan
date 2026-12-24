package com.example.prayeralarm.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.R
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.TaskEntity
import com.example.prayeralarm.data.local.entity.TopicEntity
import com.example.prayeralarm.data.notification.CountdownFormat
import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.ui.components.ScreenColumn
import com.example.prayeralarm.ui.components.ScreenTitle
import com.example.prayeralarm.ui.components.SegmentedControl
import com.example.prayeralarm.ui.home.HomeUiState
import com.example.prayeralarm.ui.home.components.PrayerIcon
import com.example.prayeralarm.ui.home.components.shareToNext
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.NavyDark
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.RedLine
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** What the open dialog edits. An ID of 0 means it is being added. */
internal sealed interface Editing {
    data class Task(val task: TaskEntity) : Editing
    data class Goal(val goal: GoalEntity) : Editing
    data class Topic(val topic: TopicEntity) : Editing
}

/** Today's tasks between the prayers, and on the other side the goals behind them. */
@Composable
fun MyDayScreen(homeUiState: HomeUiState, viewModel: PlanViewModel, modifier: Modifier = Modifier) {
    val plan by viewModel.uiState.collectAsState()
    var side by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Editing?>(null) }
    val today = homeUiState.currentDate

    ScreenColumn(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ScreenTitle(stringResource(R.string.my_day)) }
            val all = PrayerType.entries.flatMap { plan.itemsBefore(it, today) + plan.itemsAfter(it, today) }
            if (all.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.done_count, all.count { it.isDone }, all.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }
        SegmentedControl(
            options = listOf(stringResource(R.string.today), stringResource(R.string.goals)),
            selectedIndex = side,
            onSelect = { side = it }
        )
        if (plan.isLoading) return@ScreenColumn
        if (side == 0) {
            DayTimeline(
                homeUiState = homeUiState,
                plan = plan,
                onToggle = { viewModel.toggle(it, today) },
                onEdit = { editing = it }
            )
        } else {
            GoalsByTopic(
                plan = plan,
                today = today,
                onOpenTopic = viewModel::openTopic,
                onToggle = { viewModel.toggle(it, today) },
                onMove = { goal, prayer -> viewModel.save(goal.copy(prayer = prayer)) },
                onEdit = { editing = it }
            )
        }
    }

    val close = { editing = null }
    when (val current = editing) {
        is Editing.Task -> TaskDialog(current.task, today, viewModel::save, viewModel::delete, close)
        is Editing.Goal -> GoalDialog(current.goal, today, viewModel::save, viewModel::delete, close)
        is Editing.Topic -> TopicDialog(current.topic, viewModel::save, viewModel::delete, close)
        null -> Unit
    }
}

/**
 * The day from top to bottom on a line that fills with gold as it passes: what comes before Fajr,
 * the prayers, and the red [SleepLine].
 */
@Composable
private fun DayTimeline(
    homeUiState: HomeUiState,
    plan: PlanUiState,
    onToggle: (DayItem) -> Unit,
    onEdit: (Editing) -> Unit
) {
    val timetable = homeUiState.prayerTimetable
    val today = homeUiState.currentDate
    val remaining = homeUiState.remainingTotalSeconds
    val next = timetable.indexOfFirst { it.isNextPrayer }
    val isPastAll = next == -1 && homeUiState.isPastAllPrayers
    val timeOf = { prayer: PrayerType -> timetable.firstOrNull { it.type == prayer }?.time }
    val addTask = { prayer: PrayerType, isBefore: Boolean ->
        onEdit(Editing.Task(TaskEntity(title = "", prayer = prayer, isBefore = isBefore)))
    }
    val isha = timeOf(PrayerType.ISHA)
    val nextFajr = homeUiState.fajrTimes.firstOrNull { it.toLocalDate() > today }
    val sleepLine = remember(isha, nextFajr) {
        if (isha != null && nextFajr != null) SleepLine(isha, nextFajr) else null
    }

    Column {
        DayPart(
            line = {
                // Puts the circle level with the title, and the line right under it.
                Box(Modifier.height(30.dp), contentAlignment = Alignment.BottomCenter) {
                    val color = if (next > 0 || isPastAll) GoldPrimary else TextSecondary
                    Box(Modifier.size(16.dp).border(2.dp, color, CircleShape))
                }
                val fajr = timeOf(PrayerType.FAJR)
                DayLine(
                    filled = when {
                        next == 0 && fajr != null -> shareSinceMidnight(fajr, remaining)
                        next > 0 || isPastAll -> 1f
                        else -> 0f
                    },
                    showNow = next == 0,
                    modifier = Modifier.weight(1f)
                )
            }
        ) {
            val title = stringResource(R.string.before_prayer, PrayerType.FAJR.displayName)
            val add = stringResource(R.string.add_task_before, PrayerType.FAJR.displayName)
            PartHeader(title, null, null, add) { addTask(PrayerType.FAJR, true) }
            Items(plan.itemsBefore(PrayerType.FAJR, today), onToggle, onEdit)
        }
        PrayerType.entries.forEachIndexed { index, prayer ->
            val isPassed = if (next == -1) isPastAll else index < next
            val isNext = index == next
            DayPart(
                line = {
                    PrayerCircle(prayer, isPassed, isNext)
                    if (prayer != PrayerType.ISHA) {
                        DayLine(
                            filled = when {
                                !isPassed -> 0f
                                index == next - 1 -> shareToNext(timetable, next, remaining)
                                else -> 1f
                            },
                            showNow = index == next - 1,
                            modifier = Modifier.weight(1f)
                        )
                    } else if (sleepLine != null) {
                        val filled = if (isPastAll) sleepLine.shareSinceIsha(remaining) else 0f
                        DayLine(filled, showNow = isPastAll && filled < 1f, modifier = Modifier.weight(1f))
                    }
                }
            ) {
                PartHeader(
                    title = prayer.displayName,
                    time = timeOf(prayer)?.format(timeFormatter),
                    remaining = if (isNext) CountdownFormat.hoursMinutes(remaining * 1000) else null,
                    addLabel = stringResource(R.string.add_task_after, prayer.displayName),
                    onAdd = { addTask(prayer, false) }
                )
                Items(plan.itemsAfter(prayer, today), onToggle, onEdit)
                val following = PrayerType.entries.getOrNull(index + 1)
                val before = following?.let { plan.itemsBefore(it, today) }.orEmpty()
                if (following != null && before.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.before_prayer, following.displayName),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Items(before, onToggle, onEdit)
                }
            }
        }
        if (sleepLine != null) SleepLineRow(sleepLine)
    }
}

/** From midnight to [fajr], from 0 to 1. */
private fun shareSinceMidnight(fajr: LocalTime, remainingSeconds: Long): Float =
    (1f - remainingSeconds.toFloat() / fajr.toSecondOfDay().coerceAtLeast(1)).coerceIn(0f, 1f)

/** One stretch of the day: [line] on the left, what belongs to it on the right. */
@Composable
private fun DayPart(line: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.width(44.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = line
        )
        // Leaves room for the dot on the line when there is nothing to do.
        Column(Modifier.weight(1f).padding(bottom = 16.dp), content = content)
    }
}

@Composable
private fun Items(items: List<DayItem>, onToggle: (DayItem) -> Unit, onEdit: (Editing) -> Unit) {
    items.forEach { item ->
        TickRow(
            title = item.title,
            isDone = item.isDone,
            onToggle = { onToggle(item) },
            onEdit = {
                onEdit(
                    when (item) {
                        is DayItem.Step -> Editing.Goal(item.goal)
                        is DayItem.Task -> Editing.Task(item.task)
                    }
                )
            },
            icon = when (item) {
                is DayItem.Step -> item.icon?.image
                is DayItem.Task -> if (item.task.isRepeating) Icons.Default.Repeat else null
            }
        )
    }
}

@Composable
private fun SleepLineRow(line: SleepLine) {
    val time = line.time
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(RedLine, CircleShape))
        Text(
            text = if (time != null) {
                stringResource(R.string.sleep_line, time.format(timeFormatter))
            } else {
                stringResource(R.string.sleep_line_late)
            },
            style = MaterialTheme.typography.titleMedium,
            color = RedLine,
            modifier = Modifier.padding(start = 54.dp, top = 6.dp)
        )
    }
}

@Composable
private fun PrayerCircle(prayer: PrayerType, isPassed: Boolean, isNext: Boolean) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(if (isPassed) GoldPrimary else NavyDark, CircleShape)
            .border(
                width = if (isNext) 3.dp else 2.dp,
                color = if (isPassed || isNext) GoldPrimary else TextSecondary,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        PrayerIcon(
            type = prayer,
            color = if (isPassed) OnGold else if (isNext) GoldPrimary else TextPrimary,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** The line down to the next prayer, gold up to [filled] (0 to 1), where [showNow] puts a dot. */
@Composable
private fun DayLine(filled: Float, showNow: Boolean, modifier: Modifier = Modifier) {
    val track = NavyBorder
    val gold = GoldPrimary
    val dot = TextPrimary
    Box(
        modifier.width(6.dp).drawBehind {
            drawRect(track)
            drawRect(gold, size = size.copy(height = size.height * filled))
            if (showNow) {
                val radius = 8.dp.toPx()
                // Kept on the line, so it never covers a prayer's icon.
                val y = (size.height * filled).coerceIn(radius, maxOf(radius, size.height - radius))
                drawCircle(gold, radius, Offset(size.width / 2, y))
                drawCircle(dot, 5.dp.toPx(), Offset(size.width / 2, y))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartHeader(title: String, time: String?, remaining: String?, addLabel: String, onAdd: () -> Unit) {
    val color = if (remaining != null) GoldPrimary else TextPrimary
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The countdown moves to its own line when large text leaves no room for it.
        FlowRow(
            modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { heading() },
            itemVerticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = if (remaining != null) FontWeight.Bold else FontWeight.Medium,
                color = color
            )
            if (time != null) {
                Text(
                    text = time,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (remaining != null) GoldPrimary else TextSecondary
                )
            }
            if (remaining != null) {
                Text(
                    text = stringResource(R.string.in_time, remaining),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        IconButton(onClick = onAdd) {
            Icon(
                Icons.Default.Add,
                contentDescription = addLabel,
                tint = TextSecondary
            )
        }
    }
}
