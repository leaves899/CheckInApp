package com.checkin.app.domain.report

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.TrainingGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReviewGeneratorTest {

    private val today = LocalDate.of(2026, 8, 15)

    private fun mondayTask(id: Long) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = 1, taskName = "任务" + id,
        taskType = "CHECKBOX", unit = null, targetValue = null,
        sortOrder = 0, description = null, category = TaskCategory.OTHER
    )

    private fun numericTask(id: Long) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = 1, taskName = "跑步",
        taskType = "NUMBER", unit = "km", targetValue = 5,
        sortOrder = 0, description = null, category = TaskCategory.RUNNING
    )

    private fun record(taskId: Long, date: String, completed: Boolean = true, value: Int? = null) =
        CheckInRecord(
            id = taskId * 100, taskId = taskId, date = date, value = value,
            note = null, completedAt = if (completed) 1L else 0L, isCompleted = completed
        )

    @Test
    fun `monthly review aggregates check-ins and rate`() {
        val tasksByDay = mapOf(1 to listOf(mondayTask(1L)))
        // 8/3、8/10 两个周一完成
        val records = listOf(record(1L, "2026-08-03"), record(1L, "2026-08-10"))

        val review = ReviewGenerator.generateMonthly(
            today, tasksByDay, records, emptyList(), listOf(mondayTask(1L))
        )

        assertEquals("2026年8月", review.periodLabel)
        assertEquals(2, review.totalCheckIns)
        assertEquals(1f, review.completionRate, 0.001f)
        assertTrue(review.message.contains("2026年8月"))
        assertTrue(review.message.contains("完成打卡 2 次"))
    }

    @Test
    fun `monthly review sums numeric values`() {
        val tasksByDay = mapOf(1 to listOf(numericTask(1L)))
        val records = listOf(record(1L, "2026-08-03", value = 3), record(1L, "2026-08-10", value = 5))

        val review = ReviewGenerator.generateMonthly(
            today, tasksByDay, records, emptyList(), listOf(numericTask(1L))
        )

        assertEquals(8, review.totalNumericValue)
        assertTrue(review.message.contains("累计完成 8"))
    }

    @Test
    fun `yearly review covers whole year so far`() {
        val tasksByDay = mapOf(1 to listOf(mondayTask(1L)))
        // 年初 1 月与本月各一次
        val records = listOf(record(1L, "2026-01-05"), record(1L, "2026-08-10"))

        val review = ReviewGenerator.generateYearly(
            today, tasksByDay, records, emptyList(), listOf(mondayTask(1L))
        )

        assertEquals("2026年", review.periodLabel)
        assertEquals(2, review.totalCheckIns)
    }

    @Test
    fun `achieved goal is counted in review`() {
        val goal = TrainingGoal(
            id = 1L, title = "跑步100", category = TaskCategory.RUNNING,
            targetValue = 100, unit = "km", startDate = "2026-01-01",
            deadline = null, createdAt = 1L, isAchieved = true
        )

        val review = ReviewGenerator.generateMonthly(
            today, emptyMap(), emptyList(), listOf(goal), emptyList()
        )

        assertEquals(1, review.achievedGoals)
        assertTrue(review.message.contains("达成 1 个目标"))
    }

    @Test
    fun `empty period produces zeroed review with encouragement`() {
        val review = ReviewGenerator.generateMonthly(
            today, emptyMap(), emptyList(), emptyList(), emptyList()
        )

        assertEquals(0, review.totalCheckIns)
        assertEquals(0f, review.completionRate, 0.001f)
        assertTrue(review.message.contains("别放弃"))
    }
}
