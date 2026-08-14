package com.checkin.app.domain.stats

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodComparisonCalculatorTest {

    private val today = LocalDate.of(2026, 8, 15) // 周六

    private fun mondayTask(id: Long) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = 1, taskName = "任务" + id,
        taskType = "CHECKBOX", unit = null, targetValue = null,
        sortOrder = 0, description = null, category = TaskCategory.OTHER
    )

    private fun record(taskId: Long, date: String, completed: Boolean = true) = CheckInRecord(
        id = taskId * 100, taskId = taskId, date = date, value = null,
        note = null, completedAt = if (completed) 1L else 0L, isCompleted = completed
    )

    @Test
    fun `compareWeeks computes current and previous week rates`() {
        val tasksByDay = mapOf(1 to listOf(mondayTask(1L)))
        // 本周一 8/10 完成；上周一 8/3 未完成
        val records = listOf(record(1L, "2026-08-10"))

        val result = PeriodComparisonCalculator.compareWeeks(today, tasksByDay, records)

        assertEquals(1f, result.currentRate, 0.001f)
        assertEquals(0f, result.previousRate, 0.001f)
        assertEquals(1, result.currentCompleted)
        assertEquals(0, result.previousCompleted)
        assertTrue(result.improved)
        assertEquals(1f, result.deltaRate, 0.001f)
    }

    @Test
    fun `compareWeeks detects regression`() {
        val tasksByDay = mapOf(1 to listOf(mondayTask(1L)))
        // 本周一未完成；上周一完成
        val records = listOf(record(1L, "2026-08-03"))

        val result = PeriodComparisonCalculator.compareWeeks(today, tasksByDay, records)

        assertEquals(0f, result.currentRate, 0.001f)
        assertEquals(1f, result.previousRate, 0.001f)
        assertFalse(result.improved)
        assertEquals(-1f, result.deltaRate, 0.001f)
    }

    @Test
    fun `compareMonths computes current and previous month rates`() {
        val tasksByDay = mapOf(1 to listOf(mondayTask(1L)))
        // 本月周一 8/10、8/3 完成（2 周）；上月 7/6 完成 1 次
        val records = listOf(
            record(1L, "2026-08-03"),
            record(1L, "2026-08-10"),
            record(1L, "2026-07-06"),
        )

        val result = PeriodComparisonCalculator.compareMonths(today, tasksByDay, records)

        assertEquals(1f, result.currentRate, 0.001f)
        assertEquals(2, result.currentCompleted)
        assertEquals(1, result.previousCompleted)
        assertTrue(result.improved)
    }

    @Test
    fun `empty records yield zero rates`() {
        val result = PeriodComparisonCalculator.compare(
            currentStart = LocalDate.of(2026, 8, 10),
            currentEnd = LocalDate.of(2026, 8, 16),
            previousStart = LocalDate.of(2026, 8, 3),
            previousEnd = LocalDate.of(2026, 8, 9),
            tasksByDay = emptyMap(),
            records = emptyList()
        )

        assertEquals(0f, result.currentRate, 0.001f)
        assertEquals(0f, result.previousRate, 0.001f)
        assertTrue(result.improved)
    }
}
