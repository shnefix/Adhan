package com.example.prayeralarm.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.prayeralarm.domain.model.PrayerType
import java.time.DayOfWeek
import java.time.LocalDate

/** Which weekdays something repeats on, one bit per day from Monday (1) to Sunday (64). */
object RepeatDays {
    const val ONCE = 0
    const val EVERY_DAY = 0b1111111

    fun of(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun contains(days: Int, epochDay: Long): Boolean = days and of(LocalDate.ofEpochDay(epochDay).dayOfWeek) != 0
}

/** Icons a topic can have. Stored by name, so never rename or remove one. */
enum class TopicIcon { NETWORK, HEART, BOOK, LANGUAGE, WORK, SPORT, MONEY, HOME, STAR }

/** An area of life that goals belong to, e.g. "Machine learning". */
@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "icon")
    val icon: TopicIcon
)

/**
 * Something to reach in [target] steps. Until then its next step shows up on its [days], after
 * [prayer] or before it; ticking it adds one to [progress].
 *
 * @property days [RepeatDays] bits, never [RepeatDays.ONCE].
 * @property unit What is counted, e.g. "lessons". May be empty.
 * @property nextStep What to do next, e.g. "Lesson 7". When empty the title is shown instead.
 * @property lastDoneOn Epoch day on which the step was last ticked.
 */
@Entity(
    tableName = "goals",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topic_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("topic_id")]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "topic_id")
    val topicId: Long,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "next_step")
    val nextStep: String = "",

    @ColumnInfo(name = "progress")
    val progress: Int = 0,

    @ColumnInfo(name = "target")
    val target: Int,

    @ColumnInfo(name = "unit")
    val unit: String = "",

    @ColumnInfo(name = "prayer")
    val prayer: PrayerType,

    @ColumnInfo(name = "last_done_on")
    val lastDoneOn: Long? = null,

    @ColumnInfo(name = "is_before", defaultValue = "0")
    val isBefore: Boolean = false,

    @ColumnInfo(name = "days", defaultValue = "127")
    val days: Int = RepeatDays.EVERY_DAY
) {
    val isReached: Boolean get() = progress >= target

    /** From 0 to 1. */
    val share: Float get() = progress.toFloat() / target

    val stepTitle: String get() = nextStep.ifBlank { title }

    fun isDoneOn(day: Long): Boolean = lastDoneOn == day

    /** A reached goal stays in the list for the rest of the day, so the tick can be undone. */
    fun isPlannedOn(day: Long): Boolean =
        isDoneOn(day) || (!isReached && RepeatDays.contains(days, day))

    /** Ticks the step of [day], or takes the tick back. */
    fun withStepToggled(day: Long): GoalEntity = if (isDoneOn(day)) {
        copy(progress = (progress - 1).coerceAtLeast(0), lastDoneOn = null)
    } else {
        copy(progress = (progress + 1).coerceAtMost(target), lastDoneOn = day)
    }
}

/**
 * A task to do after [prayer], or before it. A one-off task stays in the list until it is done;
 * a repeating one is there on each of its [days], open again every time.
 *
 * @property doneOn Epoch day on which it was last ticked.
 * @property days [RepeatDays] bits, or [RepeatDays.ONCE].
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "prayer")
    val prayer: PrayerType,

    @ColumnInfo(name = "done_on")
    val doneOn: Long? = null,

    @ColumnInfo(name = "is_before", defaultValue = "0")
    val isBefore: Boolean = false,

    @ColumnInfo(name = "days", defaultValue = "0")
    val days: Int = RepeatDays.ONCE
) {
    val isRepeating: Boolean get() = days != RepeatDays.ONCE

    fun isDoneOn(day: Long): Boolean = doneOn == day

    /** A done one-off task disappears the next day. */
    fun isPlannedOn(day: Long): Boolean =
        isDoneOn(day) || if (isRepeating) RepeatDays.contains(days, day) else doneOn == null

    fun withToggled(day: Long): TaskEntity = copy(doneOn = if (isDoneOn(day)) null else day)
}
