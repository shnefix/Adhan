package com.example.prayeralarm.ui.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.prayeralarm.data.local.dao.PlanDao
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.TaskEntity
import com.example.prayeralarm.data.local.entity.TopicEntity
import com.example.prayeralarm.data.local.entity.TopicIcon
import com.example.prayeralarm.domain.model.PrayerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class PlanUiState(
    val topics: List<TopicEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    /** The topic open on the Goals side; null only when there are no topics. */
    val openTopic: TopicEntity? = null,
    val isLoading: Boolean = true
) {
    fun goalsOf(topic: TopicEntity): List<GoalEntity> = goals.filter { it.topicId == topic.id }

    /** Average progress of the topic's goals, from 0 to 1. */
    fun shareOf(topic: TopicEntity): Float =
        goalsOf(topic).map { it.share }.average().let { if (it.isNaN()) 0f else it.toFloat() }

    /** What to do after [prayer] on [today]. */
    fun itemsAfter(prayer: PrayerType, today: LocalDate): List<DayItem> = items(prayer, isBefore = false, today)

    /** What to do before [prayer] on [today]. */
    fun itemsBefore(prayer: PrayerType, today: LocalDate): List<DayItem> = items(prayer, isBefore = true, today)

    /** Habits first, then the goals' next steps, then the one-off tasks. */
    private fun items(prayer: PrayerType, isBefore: Boolean, today: LocalDate): List<DayItem> {
        val day = today.toEpochDay()
        val icons = topics.associate { it.id to it.icon }
        val steps = goals.filter { it.prayer == prayer && it.isBefore == isBefore && it.isPlannedOn(day) }
            .map { DayItem.Step(it, icons[it.topicId], it.isDoneOn(day)) }
        val (habits, oneOffs) = tasks
            .filter { it.prayer == prayer && it.isBefore == isBefore && it.isPlannedOn(day) }
            .map { DayItem.Task(it, it.isDoneOn(day)) }
            .partition { it.task.isRepeating }
        return habits + steps + oneOffs
    }
}

/** One line of the day. */
sealed interface DayItem {
    val title: String
    val isDone: Boolean

    data class Step(val goal: GoalEntity, val icon: TopicIcon?, override val isDone: Boolean) : DayItem {
        override val title get() = goal.stepTitle
    }

    data class Task(val task: TaskEntity, override val isDone: Boolean) : DayItem {
        override val title get() = task.title
    }
}

/** The "My day" tab: tasks and goal steps placed around the prayers, and the goals by topic. */
class PlanViewModel(private val dao: PlanDao) : ViewModel() {

    private val openTopicId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<PlanUiState> =
        combine(dao.getTopics(), dao.getGoals(), dao.getTasks(), openTopicId) { topics, goals, tasks, openId ->
            PlanUiState(
                topics = topics,
                goals = goals,
                tasks = tasks,
                openTopic = topics.firstOrNull { it.id == openId } ?: topics.firstOrNull(),
                isLoading = false
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanUiState())

    fun openTopic(topic: TopicEntity) {
        openTopicId.value = topic.id
    }

    fun toggle(item: DayItem, today: LocalDate) {
        val day = today.toEpochDay()
        when (item) {
            is DayItem.Step -> save(item.goal.withStepToggled(day))
            is DayItem.Task -> save(item.task.withToggled(day))
        }
    }

    fun save(topic: TopicEntity) {
        viewModelScope.launch {
            dao.saveTopic(topic)
                // A new topic is opened, ready for its first goal.
                .takeIf { topic.id == 0L }?.let { openTopicId.value = it }
        }
    }

    fun save(goal: GoalEntity) {
        viewModelScope.launch { dao.saveGoal(goal) }
    }

    fun save(task: TaskEntity) {
        viewModelScope.launch { dao.saveTask(task) }
    }

    fun delete(topic: TopicEntity) {
        viewModelScope.launch { dao.deleteTopic(topic) }
    }

    fun delete(goal: GoalEntity) {
        viewModelScope.launch { dao.deleteGoal(goal) }
    }

    fun delete(task: TaskEntity) {
        viewModelScope.launch { dao.deleteTask(task) }
    }

    class Factory(private val dao: PlanDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PlanViewModel::class.java)) return PlanViewModel(dao) as T
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
