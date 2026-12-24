package com.example.prayeralarm.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.R
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.RepeatDays
import com.example.prayeralarm.data.local.entity.TaskEntity
import com.example.prayeralarm.data.local.entity.TopicEntity
import com.example.prayeralarm.data.local.entity.TopicIcon
import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.ui.components.AppDialog
import com.example.prayeralarm.ui.components.SegmentedControl
import com.example.prayeralarm.ui.components.Stepper
import com.example.prayeralarm.ui.components.dialogTextFieldColors
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun TaskDialog(
    task: TaskEntity,
    today: LocalDate,
    onSave: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var prayer by remember { mutableStateOf(task.prayer) }
    var isBefore by remember { mutableStateOf(task.isBefore) }
    var days by remember { mutableIntStateOf(task.days) }
    val isNew = task.id == 0L
    EditDialog(
        title = stringResource(if (isNew) R.string.add_task else R.string.edit_task),
        canSave = title.isNotBlank(),
        onSave = { onSave(task.copy(title = title.trim(), prayer = prayer, isBefore = isBefore, days = days)) },
        onDelete = if (isNew) null else ({ onDelete(task) }),
        onDismiss = onDismiss
    ) {
        Field(title, { title = it }, stringResource(R.string.task))
        WhenPicker(prayer, isBefore, { prayer = it }, { isBefore = it })
        RepeatPicker(days, today, canBeOnce = true) { days = it }
    }
}

@Composable
internal fun GoalDialog(
    goal: GoalEntity,
    today: LocalDate,
    onSave: (GoalEntity) -> Unit,
    onDelete: (GoalEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(goal.title) }
    var nextStep by remember { mutableStateOf(goal.nextStep) }
    var target by remember { mutableIntStateOf(goal.target) }
    var progress by remember { mutableIntStateOf(goal.progress) }
    var unit by remember { mutableStateOf(goal.unit) }
    var prayer by remember { mutableStateOf(goal.prayer) }
    var isBefore by remember { mutableStateOf(goal.isBefore) }
    var days by remember { mutableIntStateOf(goal.days) }
    val isNew = goal.id == 0L
    EditDialog(
        title = stringResource(if (isNew) R.string.add_goal else R.string.edit_goal),
        canSave = title.isNotBlank(),
        onSave = {
            onSave(
                goal.copy(
                    title = title.trim(),
                    nextStep = nextStep.trim(),
                    target = target,
                    progress = progress.coerceAtMost(target),
                    unit = unit.trim(),
                    prayer = prayer,
                    isBefore = isBefore,
                    days = days
                )
            )
        },
        onDelete = if (isNew) null else ({ onDelete(goal) }),
        onDismiss = onDismiss,
        deleteQuestion = stringResource(R.string.confirm_delete_goal, goal.title)
    ) {
        Field(title, { title = it }, stringResource(R.string.goal))
        Field(nextStep, { nextStep = it }, stringResource(R.string.next_step), stringResource(R.string.next_step_example))
        StepperRow(stringResource(R.string.target), target, 1..999) { target = it }
        StepperRow(stringResource(R.string.done_so_far), progress.coerceAtMost(target), 0..target) { progress = it }
        Field(unit, { unit = it }, stringResource(R.string.unit), stringResource(R.string.unit_example), KeyboardCapitalization.None)
        WhenPicker(prayer, isBefore, { prayer = it }, { isBefore = it })
        RepeatPicker(days, today, canBeOnce = false) { days = it }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TopicDialog(
    topic: TopicEntity,
    onSave: (TopicEntity) -> Unit,
    onDelete: (TopicEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(topic.name) }
    var icon by remember { mutableStateOf(topic.icon) }
    val isNew = topic.id == 0L
    EditDialog(
        title = stringResource(if (isNew) R.string.new_topic else R.string.edit_topic),
        canSave = name.isNotBlank(),
        onSave = { onSave(topic.copy(name = name.trim(), icon = icon)) },
        onDelete = if (isNew) null else ({ onDelete(topic) }),
        onDismiss = onDismiss,
        deleteQuestion = stringResource(R.string.confirm_delete_topic, topic.name)
    ) {
        Field(name, { name = it }, stringResource(R.string.city_location_name))
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TopicIcon.entries.forEach { option ->
                val isSelected = option == icon
                val description = stringResource(option.label)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .selectable(selected = isSelected, role = Role.RadioButton) { icon = option }
                        .semantics { contentDescription = description }
                        .padding(3.dp)
                        .then(
                            if (isSelected) Modifier.background(GoldPrimary, CircleShape)
                            else Modifier.border(1.dp, NavyBorder, CircleShape)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        option.image,
                        contentDescription = null,
                        tint = if (isSelected) OnGold else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/** Saving or deleting closes the dialog. With [deleteQuestion], Delete asks that first. */
@Composable
private fun EditDialog(
    title: String,
    canSave: Boolean,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    deleteQuestion: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var isAsking by remember { mutableStateOf(false) }
    val delete = {
        onDelete?.invoke()
        onDismiss()
    }
    if (isAsking && deleteQuestion != null) {
        AppDialog(
            title = stringResource(R.string.delete_question),
            onDismiss = { isAsking = false },
            closeLabel = stringResource(R.string.cancel),
            titleColor = MaterialTheme.colorScheme.error,
            confirmButton = {
                TextButton(onClick = delete) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
        ) {
            Text(deleteQuestion, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        }
        return
    }
    AppDialog(
        title = title,
        onDismiss = onDismiss,
        closeLabel = stringResource(R.string.cancel),
        confirmButton = {
            Button(
                onClick = {
                    onSave()
                    onDismiss()
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = OnGold)
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
            if (onDelete != null) {
                TextButton(onClick = { if (deleteQuestion != null) isAsking = true else delete() }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    placeholder: String? = null,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = capitalization),
        colors = dialogTextFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun StepperRow(title: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Stepper(title, value, range, onChange = onChange)
    }
}

@Composable
private fun WhenPicker(
    prayer: PrayerType,
    isBefore: Boolean,
    onSelect: (PrayerType) -> Unit,
    onBefore: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = momentLabel(prayer, isBefore),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        SegmentedControl(
            options = listOf(stringResource(R.string.before), stringResource(R.string.after)),
            selectedIndex = if (isBefore) 0 else 1,
            onSelect = { onBefore(it == 0) }
        )
        PrayerPicker(prayer, onSelect, Modifier.fillMaxWidth(), isBefore)
    }
}

/** Once, every day, or every week on the weekdays picked below. "Every week" starts with today's. */
@Composable
private fun RepeatPicker(days: Int, today: LocalDate, canBeOnce: Boolean, onChange: (Int) -> Unit) {
    val once = if (canBeOnce) listOf(stringResource(R.string.repeat_once)) else emptyList()
    val isWeekly = days != RepeatDays.ONCE && days != RepeatDays.EVERY_DAY
    val daily = once.size
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(repeatLabel(days), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        SegmentedControl(
            options = once + stringResource(R.string.repeat_daily) + stringResource(R.string.repeat_weekly),
            selectedIndex = if (isWeekly) daily + 1 else if (days == RepeatDays.EVERY_DAY) daily else 0,
            onSelect = { index ->
                when {
                    index == daily -> onChange(RepeatDays.EVERY_DAY)
                    index < daily -> onChange(RepeatDays.ONCE)
                    !isWeekly -> onChange(RepeatDays.of(today.dayOfWeek))
                }
            }
        )
        if (isWeekly) {
            Row {
                DayOfWeek.entries.forEach { day ->
                    val bit = RepeatDays.of(day)
                    val isOn = days and bit != 0
                    val name = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .toggleable(value = isOn, role = Role.Checkbox) {
                                // At least one day stays picked.
                                if (days != bit) onChange(days xor bit)
                            }
                            .semantics { contentDescription = name },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(if (isOn) GoldPrimary else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isOn) OnGold else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
