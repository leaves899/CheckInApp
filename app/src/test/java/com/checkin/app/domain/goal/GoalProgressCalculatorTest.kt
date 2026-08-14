package com.checkin.app.domain.goal

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.TrainingGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalProgressCalculatorTest {

    private fun goal(
        category: TaskCategory = TaskCategory.RUNNING,
        target: Int = 100,
        start: String = "2024-01-01",
        deadline: String? = null
    ) = TrainingGoal(
        id = 1L,
        title = "跑步累计",
        category = category,
        targetValue = target,
        unit = "km",
        startDate = start,
        deadline = deadline,
        createdAt = 1L
    )

    private fun task(id: Long, category: TaskCategory) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = 1, taskName = "任务$id",
        taskType = "NUMBER", unit = "km", targetValue = 5,
        sortOrder = 0, description = null, category = category
    )

    private fun record(taskId: Long, date: String, value: Int) = CheckInRecord(
        id = taskId * 100, taskId = taskId, date = date, value = value,
        note = null, completedAt = 1L, isCompleted = true
    )

    @Test
    fun `currentValue sums matching category records in range`() {
        val g = goal()
        val tasks = listOf(task(1L, TaskCategory.RUNNING), task(2L, TaskCategory.STRENGTH))
        val records = listOf(
            record(1L, "2024-01-05", 5),   // RUNNING 命中
            record(1L, "2024-01-10", 3),   // RUNNING 命中
            record(2L, "2024-01-05", 99)   // 其他分类，不参与
        )

        assertEquals(8, GoalProgressCalculator.currentValue(g, tasks, records))
    }

    @Test
    fun `currentValue ignores records outside date range`() {
        val g = goal(start = "2024-02-01")
        val tasks = listOf(task(1L, TaskCategory.RUNNING))
        val records = listOf(
            record(1L, "2024-01-05", 10), // 开始前
            record(1L, "2024-02-15", 4),  // 范围内
            record(1L, "2024-03-01", 2),  // 今天之后（模拟未来）
        )

        // 2024-01-05 在开始日期前被过滤；其余两条均在范围内（2024-03-01 早于“今天”）
        val current = GoalProgressCalculator.currentValue(g, tasks, records)
        assertEquals(6, current)
    }

    @Test
    fun `currentValue respects deadline cap`() {
        val g = goal(start = "2024-01-01", deadline = "2024-01-31")
        val tasks = listOf(task(1L, TaskCategory.RUNNING))
        val records = listOf(
            record(1L, "2024-01-10", 5),  // 截止前
            record(1L, "2024-02-10", 50)  // 截止后
        )

        assertEquals(5, GoalProgressCalculator.currentValue(g, tasks, records))
    }

    @Test
    fun `currentValue is zero when no matching tasks`() {
        val g = goal(category = TaskCategory.CORE)
        val tasks = listOf(task(1L, TaskCategory.RUNNING))
        val records = listOf(record(1L, "2024-01-05", 5))

        assertEquals(0, GoalProgressCalculator.currentValue(g, tasks, records))
    }

    @Test
    fun `progress clamps between zero and one`() {
        assertEquals(0.5f, GoalProgressCalculator.progress(50, 100), 0.001f)
        assertEquals(1f, GoalProgressCalculator.progress(150, 100), 0.001f)
        assertEquals(0f, GoalProgressCalculator.progress(0, 100), 0.001f)
        assertEquals(0f, GoalProgressCalculator.progress(10, 0), 0.001f)
    }

    @Test
    fun `isAchieved requires positive target and reached value`() {
        assertTrue(GoalProgressCalculator.isAchieved(100, 100))
        assertTrue(GoalProgressCalculator.isAchieved(120, 100))
        assertFalse(GoalProgressCalculator.isAchieved(99, 100))
        assertFalse(GoalProgressCalculator.isAchieved(50, 0))
    }

    @Test
    fun `archived tasks are excluded from aggregation`() {
        val g = goal()
        val active = task(1L, TaskCategory.RUNNING)
        val archived = task(2L, TaskCategory.RUNNING).copy(isArchived = true)
        val tasks = listOf(active, archived)
        val records = listOf(
            record(1L, "2024-01-05", 5),
            record(2L, "2024-01-06", 90),
        )

        assertEquals(5, GoalProgressCalculator.currentValue(g, tasks, records))
    }
}