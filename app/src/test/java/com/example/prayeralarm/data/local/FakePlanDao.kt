package com.example.prayeralarm.data.local

import com.example.prayeralarm.data.local.dao.PlanDao
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.TaskEntity
import com.example.prayeralarm.data.local.entity.TopicEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [PlanDao] that behaves like the Room one, including the topic-to-goals cascade. */
class FakePlanDao : PlanDao {
    val topics = MutableStateFlow(emptyList<TopicEntity>())
    val goals = MutableStateFlow(emptyList<GoalEntity>())
    val tasks = MutableStateFlow(emptyList<TaskEntity>())
    private var lastId = 0L

    override fun getTopics(): Flow<List<TopicEntity>> = topics
    override fun getGoals(): Flow<List<GoalEntity>> = goals
    override fun getTasks(): Flow<List<TaskEntity>> = tasks

    override suspend fun saveTopic(topic: TopicEntity): Long {
        if (topic.id != 0L) {
            topics.update { all -> all.map { if (it.id == topic.id) topic else it } }
            return -1
        }
        topics.update { it + topic.copy(id = ++lastId) }
        return lastId
    }

    override suspend fun saveGoal(goal: GoalEntity) = goals.update { all ->
        if (goal.id == 0L) all + goal.copy(id = ++lastId) else all.map { if (it.id == goal.id) goal else it }
    }

    override suspend fun saveTask(task: TaskEntity) = tasks.update { all ->
        if (task.id == 0L) all + task.copy(id = ++lastId) else all.map { if (it.id == task.id) task else it }
    }

    override suspend fun deleteTopic(topic: TopicEntity) {
        topics.update { all -> all.filter { it.id != topic.id } }
        goals.update { all -> all.filter { it.topicId != topic.id } }
    }

    override suspend fun deleteGoal(goal: GoalEntity) = goals.update { all -> all.filter { it.id != goal.id } }
    override suspend fun deleteTask(task: TaskEntity) = tasks.update { all -> all.filter { it.id != task.id } }
}
