package com.checkin.app.domain.insight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingInsightsTest {

    @Test
    fun `today pending tasks produce reminder`() {
        val insights = TrainingInsights.generate(
            weeklyRate = 0.5f, lastWeekRate = 0.5f,
            streakDays = 0, bestStreakDays = 0,
            completedToday = 1, totalTasksToday = 3
        )

        assertTrue(insights.any { it.text.contains("2 项任务未完成") })
    }

    @Test
    fun `improvement over last week produces praise`() {
        val insights = TrainingInsights.generate(
            weeklyRate = 0.9f, lastWeekRate = 0.5f,
            streakDays = 0, bestStreakDays = 0,
            completedToday = 3, totalTasksToday = 3
        )

        assertTrue(insights.any { it.text.contains("提升") })
    }

    @Test
    fun `regression over last week warns`() {
        val insights = TrainingInsights.generate(
            weeklyRate = 0.2f, lastWeekRate = 0.8f,
            streakDays = 0, bestStreakDays = 0,
            completedToday = 0, totalTasksToday = 3
        )

        assertTrue(insights.any { it.text.contains("下降") })
    }

    @Test
    fun `streak milestones produce encouragement`() {
        val insights = TrainingInsights.generate(
            weeklyRate = 0.8f, lastWeekRate = null,
            streakDays = 7, bestStreakDays = 10,
            completedToday = 3, totalTasksToday = 3
        )

        assertTrue(insights.any { it.text.contains("连续打卡 7") })
    }

    @Test
    fun `perfect week suggests progression`() {
        val insights = TrainingInsights.generate(
            weeklyRate = 1f, lastWeekRate = 1f,
            streakDays = 5, bestStreakDays = 5,
            completedToday = 3, totalTasksToday = 3
        )

        assertTrue(insights.any { it.text.contains("进阶") })
    }

    @Test
    fun `results limited to max count and sorted by priority`() {
        val insights = TrainingInsights.generate(
            weeklyRate = 0.4f, lastWeekRate = 0.2f,
            streakDays = 4, bestStreakDays = 9,
            completedToday = 1, totalTasksToday = 4,
            maxResults = 2
        )

        assertEquals(2, insights.size)
        assertTrue(insights[0].priority >= insights[1].priority)
    }
}
