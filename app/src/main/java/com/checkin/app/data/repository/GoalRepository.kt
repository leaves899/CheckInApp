package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.TrainingGoalDao
import com.checkin.app.data.model.TrainingGoal
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 训练目标仓库。
 */
@Singleton
class GoalRepository @Inject constructor(
    private val goalDao: TrainingGoalDao
) {

    fun getAllGoals(): Flow<List<TrainingGoal>> = goalDao.getAllGoals()

    suspend fun getAllGoalsOnce(): List<TrainingGoal> = goalDao.getAllGoalsOnce()

    suspend fun insertGoal(goal: TrainingGoal): Long = goalDao.insert(goal)

    suspend fun updateGoal(goal: TrainingGoal) {
        goalDao.update(goal)
    }

    suspend fun deleteGoal(goal: TrainingGoal) {
        goalDao.delete(goal)
    }
}
