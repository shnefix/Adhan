package com.example.prayeralarm.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.TaskEntity
import com.example.prayeralarm.data.local.entity.TopicEntity
import kotlinx.coroutines.flow.Flow

/** Topics, their goals, and the one-off tasks of the "My day" tab, each in the order they were added. */
@Dao
interface PlanDao {

    @Query("SELECT * FROM topics ORDER BY id")
    fun getTopics(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM goals ORDER BY id")
    fun getGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM tasks ORDER BY id")
    fun getTasks(): Flow<List<TaskEntity>>

    // Upsert and not REPLACE: replacing a topic would delete its goals.
    /** @return The new row ID, or -1 when an existing row was updated. */
    @Upsert
    suspend fun saveTopic(topic: TopicEntity): Long

    @Upsert
    suspend fun saveGoal(goal: GoalEntity)

    @Upsert
    suspend fun saveTask(task: TaskEntity)

    /** Also deletes the topic's goals. */
    @Delete
    suspend fun deleteTopic(topic: TopicEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)
}
