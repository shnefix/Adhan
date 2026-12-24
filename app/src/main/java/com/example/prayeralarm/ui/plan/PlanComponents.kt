package com.example.prayeralarm.ui.plan

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.R
import com.example.prayeralarm.data.local.entity.RepeatDays
import com.example.prayeralarm.data.local.entity.TopicIcon
import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.ui.home.components.PrayerIcon
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import com.example.prayeralarm.ui.theme.TextTertiary
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

internal val TopicIcon.image: ImageVector
    get() = when (this) {
        TopicIcon.NETWORK -> Icons.Outlined.Hub
        TopicIcon.HEART -> Icons.Outlined.FavoriteBorder
        TopicIcon.BOOK -> Icons.AutoMirrored.Outlined.MenuBook
        TopicIcon.LANGUAGE -> Icons.Outlined.Translate
        TopicIcon.WORK -> Icons.Outlined.WorkOutline
        TopicIcon.SPORT -> Icons.Outlined.FitnessCenter
        TopicIcon.MONEY -> Icons.Outlined.Savings
        TopicIcon.HOME -> Icons.Outlined.Home
        TopicIcon.STAR -> Icons.Outlined.StarBorder
    }

@get:StringRes
internal val TopicIcon.label: Int
    get() = when (this) {
        TopicIcon.NETWORK -> R.string.icon_network
        TopicIcon.HEART -> R.string.icon_heart
        TopicIcon.BOOK -> R.string.icon_book
        TopicIcon.LANGUAGE -> R.string.icon_language
        TopicIcon.WORK -> R.string.icon_work
        TopicIcon.SPORT -> R.string.icon_sport
        TopicIcon.MONEY -> R.string.icon_money
        TopicIcon.HOME -> R.string.icon_home
        TopicIcon.STAR -> R.string.icon_star
    }

/** "After Asr" or "Before Asr". */
@Composable
internal fun momentLabel(prayer: PrayerType, isBefore: Boolean): String =
    stringResource(if (isBefore) R.string.before_prayer else R.string.after_prayer, prayer.displayName)

/** "Every day", "Every Friday" or "Every Mon, Thu". */
@Composable
internal fun repeatLabel(days: Int): String {
    val chosen = DayOfWeek.entries.filter { days and RepeatDays.of(it) != 0 }
    return when (chosen.size) {
        0 -> stringResource(R.string.repeat_once)
        7 -> stringResource(R.string.repeat_daily)
        1 -> stringResource(R.string.repeat_on, chosen.single().getDisplayName(TextStyle.FULL, Locale.ENGLISH))
        else -> stringResource(
            R.string.repeat_on,
            chosen.joinToString { it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
        )
    }
}

/** Something to tick. The circle ticks it, the text opens it for editing. */
@Composable
internal fun TickRow(
    title: String,
    isDone: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    icon: ImageVector? = null
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .toggleable(value = isDone, role = Role.Checkbox, onValueChange = { onToggle() })
                .semantics { contentDescription = title },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(if (isDone) GoldPrimary else Color.Transparent, CircleShape)
                    .border(2.dp, if (isDone) GoldPrimary else TextSecondary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = OnGold, modifier = Modifier.size(16.dp))
                }
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = stringResource(R.string.edit), role = Role.Button, onClick = onEdit)
                .heightIn(min = 48.dp)
                .padding(start = 2.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isDone) TextTertiary else TextPrimary,
                textDecoration = if (isDone) TextDecoration.LineThrough else null,
                modifier = Modifier.weight(1f)
            )
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.padding(start = 8.dp).size(20.dp)
                )
            }
        }
    }
}

/** Which prayer something is done after, or before. */
@Composable
internal fun PrayerPicker(
    selected: PrayerType,
    onSelect: (PrayerType) -> Unit,
    modifier: Modifier = Modifier,
    isBefore: Boolean = false
) {
    Row(modifier.selectableGroup()) {
        PrayerType.entries.forEach { prayer ->
            val isSelected = prayer == selected
            val description = momentLabel(prayer, isBefore)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(prayer) }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (isSelected) GoldPrimary else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    PrayerIcon(
                        type = prayer,
                        color = if (isSelected) OnGold else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
