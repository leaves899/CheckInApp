package com.checkin.app.domain.achievement

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.TrainingGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AchievementCalculatorTest {

    private val today = LocalDate.of(2026, 8, 15)

    private fun task(id: Long, dayOfWeek: Int = 1) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = dayOfWeek, taskName = "任务" + id,
        taskType = "CHECKBOX", unit = null, targetValue = null,
        sortOrder = 0, description = null, category = TaskCategory.OTHER
    )

    private fun record(taskId: Long, date: String, completed: Boolean = true) = CheckInRecord(
        id = taskId * 1000 + date.hashCode().toLong(), taskId = taskId, date = date,
        value = null, note = null, completedAt = if (completed) 1L else 0L,
        isCompleted = completed
    )

    private fun tasksByDay(vararg tasks: DailyTask): Map<Int, List<DailyTask>> =
        tasks.groupBy { it.dayOfWeek }

    @Test
    fun `no data unlocks nothing`() {
        val result = AchievementCalculator.calculate(
            tasks = emptyList(),
            tasksByDay = emptyMap(),
            records = emptyList(),
            goals = emptyList(),
            today = today
        )
        assertTrue(result.all { !it.unlocked })
        assertEquals(9, result.size)
    }

    @Test
    fun `first check-in unlocks first badge`() {
        val tasks = listOf(task(1L))
        val records = listOf(record(1L, "2026-08-10"))
        val result = AchievementCalculator.calculate(
            tasks, tasksByDay(*tasks.toTypedArray()), records, emptyList(), today
        )
        val first = result.first { it.id == "first-checkin" }
        assertTrue(first.unlocked)
    }

    @Test
    fun `ten completed records unlock checkins-10`() {
        val tasks = listOf(task(1L))
        val records = (1..10).map { record(1L, "2026-08-%02d".format(it)) }
        val result = AchievementCalculator.calculate(
            tasks, tasksByDay(*tasks.toTypedArray()), records, emptyList(), today
        )
        assertTrue(result.first { it.id == "checkins-10" }.unlocked)
        assertFalse(result.first { it.id == "checkins-50" }.unlocked)
    }

    @Test
    fun `best streak counts consecutive fully-completed training days`() {
        val tasks = listOf(task(1L, 1), task(2L, 2), task(3L, 3))
        val records = listOf(
            record(1L, "2026-08-10"),
            record(2L, "2026-08-11"),
            record(3L, "2026-08-12")
        )
        assertEquals(3, AchievementCalculator.bestStreakDays(tasksByDay(*tasks.toTypedArray()), records))
    }

    @Test
    fun `best streak resets on incomplete training day`() {
        val tasks = listOf(task(1L, 1), task(2L, 2), task(3L, 3))
        val records = listOf(
            record(1L, "2026-08-10"),
            record(2L, "2026-08-11", completed = false),
            record(3L, "2026-08-12")
        )
        assertEquals(1, AchievementCalculator.bestStreakDays(tasksByDay(*tasks.toTypedArray()), records))
    }

    @Test
    fun `streak badge unlocks at target streak`() {
        val tasks = listOf(task(1L, 1), task(2L, 2), task(3L, 3))
        val records = listOf(
            record(1L, "2026-08-10"),
            record(2L, "2026-08-11"),
            record(3L, "2026-08-12")
        )
        val result = AchievementCalculator.calculate(
            tasks, tasksByDay(*tasks.toTypedArray()), records, emptyList(), today
        )
        assertTrue(result.first { it.id == "streak-3" }.unlocked)
        assertFalse(result.first { it.id == "streak-7" }.unlocked)
    }

    @Test
    fun `perfect week counts weeks with full completion`() {
        val tasks = listOf(
            task(1L, 1), task(2L, 2), task(3L, 3), task(4L, 4), task(5L, 5)
        )
        val records = listOf(
            record(1L, "2026-08-10"),
            record(2L, "2026-08-11"),
            record(3L, "2026-08-12"),
            record(4L, "2026-08-13"),
            record(5L, "2026-08-14")
        )
        assertEquals(1, AchievementCalculator.countPerfectWeeks(tasksByDay(*tasks.toTypedArray()), records))
    }

    @Test
    fun `perfect week requires all days complete`() {
        val tasks = listOf(
            task(1L, 1), task(2L, 2), task(3L, 3), task(4L, 4), task(5L, 5)
        )
        val records = listOf(
            record(1L, "2026-08-10"),
            record(2L, "2026-08-11"),
            record(3L, "2026-08-12", completed = false),
            record(4L, "2026-08-13"),
            record(5L, "2026-08-14")
        )
        assertEquals(0, AchievementCalculator.countPerfectWeeks(tasksByDay(*tasks.toTypedArray()), records))
    }

    @Test
    fun `achieved goal unlocks goal badge`() {
        val goal = TrainingGoal(
            id = 1L, title = "跑步100", category = TaskCategory.RUNNING,
            targetValue = 100, unit = "km", startDate = "2026-08-01",
            deadline = null, createdAt = 1L, isAchieved = true
        )
        val result = AchievementCalculator.calculate(
            tasks = emptyList(), tasksByDay = emptyMap(),
            records = emptyList(), goals = listOf(goal), today = today
        )
        assertTrue(result.first { it.id == "goal-achieved" }.unlocked)
    }
}
