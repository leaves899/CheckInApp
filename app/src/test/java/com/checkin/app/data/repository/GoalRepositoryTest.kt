package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.TrainingGoalDao
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.TrainingGoal
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalRepositoryTest {

    private val dao = mockk<TrainingGoalDao>(relaxed = true)
    private val repository = GoalRepository(dao)

    private fun goal(id: Long = 1L) = TrainingGoal(
        id = id, title = "跑步", category = TaskCategory.RUNNING,
        targetValue = 100, unit = "km", startDate = "2026-01-01",
        deadline = null, createdAt = 1L, isAchieved = false
    )

    @Test
    fun `getAllGoalsOnce delegates`() = runTest {
        coEvery { dao.getAllGoalsOnce() } returns listOf(goal())

        val result = repository.getAllGoalsOnce()

        assertEquals(1, result.size)
        assertEquals("跑步", result.single().title)
    }

    @Test
    fun `insertGoal returns dao id`() = runTest {
        coEvery { dao.insert(any()) } returns 7L

        assertEquals(7L, repository.insertGoal(goal()))
    }

    @Test
    fun `deleteGoal delegates`() = runTest {
        repository.deleteGoal(goal())

        coVerify { dao.delete(any()) }
    }

    @Test
    fun `updateGoal delegates`() = runTest {
        val g = goal().copy(isAchieved = true)

        repository.updateGoal(g)

        coVerify { dao.update(g) }
    }
}
