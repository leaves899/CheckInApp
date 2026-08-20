package com.checkin.app.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.checkin.app.data.model.TrainingGoal
import kotlinx.coroutines.flow.Flow

/**
 * 训练目标数据访问对象。
 */
@Dao
interface TrainingGoalDao {

    @Query("SELECT * FROM training_goals ORDER BY createdAt DESC")
    fun getAllGoals(): Flow<List<TrainingGoal>>

    @Query("SELECT * FROM training_goals ORDER BY createdAt DESC")
    suspend fun getAllGoalsOnce(): List<TrainingGoal>

    @Insert
    suspend fun insert(goal: TrainingGoal): Long

    @Insert
    suspend fun insertAll(goals: List<TrainingGoal>)

    @Update
    suspend fun update(goal: TrainingGoal)

    @Delete
    suspend fun delete(goal: TrainingGoal)

    @Query("DELETE FROM training_goals")
    suspend fun deleteAll()
}
