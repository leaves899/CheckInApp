package com.checkin.app.domain.stats

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatsCalculatorTest {
    @Test
    fun `numeric task is incomplete below target and complete at target`() {
        val task = task(id = 1, type = "NUMBER", target = 5)
        val below = record(task.id, "2024-01-01", 4, true)
        val reached = record(task.id, "2024-01-01", 5, true)

        assertFalse(StatsCalculator.isTaskCompleted(task, below))
        assertTrue(StatsCalculator.isTaskCompleted(task, reached))
        assertEquals(0.8f, StatsCalculator.progress(task, below), 0.001f)
    }

    @Test
    fun `timer task completion uses target semantics`() {
        val task = task(id = 7, type = "TIMER", target = 60)
        val below = record(task.id, "2024-01-01", 30, false)
        val reached = record(task.id, "2024-01-01", 60, true)

        assertFalse(StatsCalculator.isTaskCompleted(task, below))
        assertTrue(StatsCalculator.isTaskCompleted(task, reached))
        assertEquals(0.5f, StatsCalculator.progress(task, below), 0.001f)
        assertEquals(1f, StatsCalculator.progress(task, reached), 0.001f)
    }

    @Test
    fun `timer progress clamps at one and treats value above target as complete`() {
        val task = task(id = 8, type = "TIMER", target = 60)
        val over = record(task.id, "2024-01-01", 90, true)

        assertTrue(StatsCalculator.isTaskCompleted(task, over))
        assertEquals(1f, StatsCalculator.progress(task, over), 0.001f)
    }

    @Test
    fun `daily summary counts scheduled tasks rather than existing records`() {
        val tasks = mapOf(
            1 to listOf(task(id = 1, type = "CHECKBOX"), task(id = 2, type = "CHECKBOX"))
        )
        val stats = StatsCalculator.calculateDailyStats(
            LocalDate.of(2024, 1, 1),
            tasks,
            listOf(record(1, "2024-01-01", null, true))
        )

        assertEquals(2, stats.totalTasks)
        assertEquals(1, stats.completedTasks)
        assertEquals(0.5f, stats.completionRate, 0.001f)
    }

    @Test
    fun `streak skips rest days but stops at incomplete training day`() {
        val tasks = mapOf(
            1 to listOf(task(id = 1)),
            2 to listOf(task(id = 2)),
            4 to listOf(task(id = 4))
        )
        val records = listOf(
            record(4, "2024-01-04", null, true),
            record(2, "2024-01-02", null, true)
        )

        val streak = StatsCalculator.calculateStreak(
            today = LocalDate.of(2024, 1, 4),
            tasksByDay = tasks,
            records = records
        )

        assertEquals(2, streak)
    }

    @Test
    fun `summarize aggregates completion rate across days`() {
        val tasks = mapOf(
            1 to listOf(task(id = 1), task(id = 11)),
            2 to listOf(task(id = 2))
        )
        val range = StatsCalculator.calculateRange(
            startDate = LocalDate.of(2024, 1, 1),
            endDate = LocalDate.of(2024, 1, 2),
            tasksByDay = tasks,
            records = listOf(
                record(1, "2024-01-01", null, true),
                record(2, "2024-01-02", null, true)
            )
        )
        val summary = StatsCalculator.summarize(range)
        assertEquals(3, summary.totalTasks)
        assertEquals(2, summary.completedTasks)
        assertEquals(2f / 3f, summary.completionRate, 0.001f)
    }

    @Test
    fun `streak is zero when today incomplete`() {
        val tasks = mapOf(1 to listOf(task(id = 1)))
        val streak = StatsCalculator.calculateStreak(
            today = LocalDate.of(2024, 1, 1),
            tasksByDay = tasks,
            records = emptyList()
        )
        assertEquals(0, streak)
    }

    @Test
    fun `streak counts consecutive full training days`() {
        val tasks = mapOf(
            1 to listOf(task(id = 1)),
            2 to listOf(task(id = 2)),
            3 to listOf(task(id = 3))
        )
        val records = listOf(
            record(1, "2024-01-01", null, true),
            record(2, "2024-01-02", null, true),
            record(3, "2024-01-03", null, true)
        )
        val streak = StatsCalculator.calculateStreak(
            today = LocalDate.of(2024, 1, 3),
            tasksByDay = tasks,
            records = records
        )
        assertEquals(3, streak)
    }

    @Test
    fun `best streak finds historical run when today is incomplete`() {
        val tasks = mapOf(
            1 to listOf(task(id = 1)),
            2 to listOf(task(id = 2)),
            3 to listOf(task(id = 3)),
            4 to listOf(task(id = 4))
        )
        val records = listOf(
            record(1, "2024-01-01", null, true),
            record(2, "2024-01-02", null, true),
            record(3, "2024-01-03", null, false)
        )

        val best = StatsCalculator.calculateBestStreak(
            today = LocalDate.of(2024, 1, 4),
            tasksByDay = tasks,
            records = records
        )

        assertEquals(2, best)
    }

    private fun task(id: Long, type: String = "CHECKBOX", target: Int? = null) = DailyTask(
        id = id,
        templateId = 1,
        dayOfWeek = id.toInt(),
        taskName = "任务$id",
        taskType = type,
        unit = if (type == "NUMBER") "个" else null,
        targetValue = target,
        sortOrder = 0,
        description = null
    )

    private fun record(taskId: Long, date: String, value: Int?, completed: Boolean) = CheckInRecord(
        taskId = taskId,
        date = date,
        value = value,
        note = null,
        completedAt = if (completed) 1L else 0L,
        isCompleted = completed
    )
}
