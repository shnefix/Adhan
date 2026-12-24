package com.example.prayeralarm.ui.plan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.R
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.TopicEntity
import com.example.prayeralarm.data.local.entity.TopicIcon
import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.ui.components.GroupCard
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.NavyCard
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import java.time.LocalDate
import kotlin.math.floor

/** The topics as circles that fill with gold, and the goals of the open one. */
@Composable
internal fun GoalsByTopic(
    plan: PlanUiState,
    today: LocalDate,
    onOpenTopic: (TopicEntity) -> Unit,
    onToggle: (DayItem) -> Unit,
    onMove: (GoalEntity, PrayerType) -> Unit,
    onEdit: (Editing) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            plan.topics.forEach { topic ->
                TopicCircle(topic, plan.shareOf(topic), topic == plan.openTopic) { onOpenTopic(topic) }
            }
            NewTopicCircle { onEdit(Editing.Topic(TopicEntity(name = "", icon = TopicIcon.STAR))) }
        }

        val topic = plan.openTopic
        if (topic == null) {
            Hint(stringResource(R.string.no_topics))
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = topic.name,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() }
            )
            EditButton(topic.name) { onEdit(Editing.Topic(topic)) }
        }
        val goals = plan.goalsOf(topic)
        if (goals.isEmpty()) Hint(stringResource(R.string.no_goals))
        goals.forEach { goal ->
            GoalCard(
                goal = goal,
                day = today.toEpochDay(),
                onToggle = { onToggle(DayItem.Step(goal, topic.icon, goal.isDoneOn(today.toEpochDay()))) },
                onMove = { onMove(goal, it) },
                onEdit = { onEdit(Editing.Goal(goal)) }
            )
        }
        OutlinedButton(
            onClick = {
                onEdit(Editing.Goal(GoalEntity(topicId = topic.id, title = "", target = 10, prayer = PrayerType.FAJR)))
            },
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text(stringResource(R.string.add_goal), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = TextSecondary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun EditButton(name: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            Icons.Outlined.Edit,
            contentDescription = stringResource(R.string.edit_item, name),
            tint = TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun TopicCircle(topic: TopicEntity, share: Float, isOpen: Boolean, onClick: () -> Unit) {
    val track = NavyBorder
    val gold = GoldPrimary
    val inside = if (isOpen) NavyCard else Color.Transparent
    val percent = percent(share)
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = isOpen, role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) { stateDescription = percent }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(68.dp).drawBehind {
                val width = 5.dp.toPx()
                val radius = (size.minDimension - width) / 2
                drawCircle(inside, radius)
                drawCircle(track, radius, style = Stroke(width))
                if (share > 0f) {
                    drawArc(
                        color = gold,
                        startAngle = -90f,
                        sweepAngle = 360f * share,
                        useCenter = false,
                        topLeft = Offset(width / 2, width / 2),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width, cap = StrokeCap.Round)
                    )
                }
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                topic.icon.image,
                contentDescription = null,
                tint = if (isOpen) GoldPrimary else TextPrimary,
                modifier = Modifier.size(28.dp)
            )
        }
        CircleLabel(topic.name, if (isOpen) GoldPrimary else TextPrimary, isOpen)
    }
}

@Composable
private fun NewTopicCircle(onClick: () -> Unit) {
    val color = TextSecondary
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(68.dp).drawBehind {
                val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))
                drawCircle(color, (size.minDimension - 5.dp.toPx()) / 2, style = Stroke(2.dp.toPx(), pathEffect = dash))
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
        }
        CircleLabel(stringResource(R.string.new_topic), color, isBold = false)
    }
}

@Composable
private fun CircleLabel(text: String, color: Color, isBold: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun GoalCard(
    goal: GoalEntity,
    day: Long,
    onToggle: () -> Unit,
    onMove: (PrayerType) -> Unit,
    onEdit: () -> Unit
) {
    GroupCard {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = percent(goal.share),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary,
                    modifier = Modifier.padding(start = 10.dp)
                )
                EditButton(goal.title, onEdit)
            }
            Box(
                Modifier
                    .padding(end = 12.dp)
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(NavyBorder)
            ) {
                Box(Modifier.fillMaxWidth(goal.share).fillMaxHeight().background(GoldPrimary, RoundedCornerShape(4.dp)))
            }
            Text(
                text = stringResource(R.string.goal_count, goal.progress, goal.target, goal.unit).trim() +
                    if (goal.isReached) "" else " \u00b7 " + repeatLabel(goal.days),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
            if (goal.isPlannedOn(day) || !goal.isReached) {
                // Lines the circle up with the text above it.
                Row(Modifier.padding(end = 12.dp)) {
                    if (goal.isPlannedOn(day)) {
                        TickRow(goal.stepTitle, goal.isDoneOn(day), onToggle, onEdit)
                    } else if (goal.nextStep.isNotBlank()) {
                        // Not one of its days, so there is nothing to tick.
                        Text(
                            text = goal.nextStep,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                Row(Modifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = momentLabel(goal.prayer, goal.isBefore),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.width(92.dp)
                    )
                    PrayerPicker(goal.prayer, onMove, Modifier.weight(1f), goal.isBefore)
                }
            } else {
                Text(
                    text = stringResource(R.string.goal_reached),
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldPrimary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                )
            }
        }
    }
}

/** Rounded down, so only a reached goal says 100%. */
private fun percent(share: Float): String = "${floor(share * 100 + 0.001f).toInt()}%"
