package com.checkin.app.domain.widget

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CheckInWidgetDataTest {

    private val today = LocalDate.of(2026, 8, 10) // 周一

    private fun task(id: Long, dayOfWeek: Int = 1) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = dayOfWeek, taskName = "任务" + id,
        taskType = "CHECKBOX", unit = null, targetValue = null,
        sortOrder = 0, description = null, category = TaskCategory.OTHER
    )

    private fun record(taskId: Long, date: String, completed: Boolean = true) = CheckInRecord(
        id = taskId * 100, taskId = taskId, date = date, value = null,
        note = null, completedAt = if (completed) 1L else 0L, isCompleted = completed
    )

    @Test
    fun `build computes completion rate and totals`() {
        val tasks = listOf(task(1L), task(2L))
        val records = listOf(record(1L, "2026-08-10"))

        val data = CheckInWidgetDataCalculator.build(tasks, records, today)

        assertEquals(0.5f, data.completionRate, 0.001f)
        assertEquals(1, data.completedCount)
        assertEquals(2, data.totalCount)
        assertTrue(data.isTrainingDay)
    }

    @Test
    fun `rest day reports no training`() {
        // 今天（周一）无任务，任务在周二
        val tasks = listOf(task(1L, dayOfWeek = 2))
        val data = CheckInWidgetDataCalculator.build(tasks, emptyList(), today)

        assertEquals(0, data.totalCount)
        assertFalse(data.isTrainingDay)
        assertEquals(0f, data.completionRate, 0.001f)
    }

    @Test
    fun `build computes streak across consecutive days`() {
        val tasks = listOf(task(1L), task(2L, dayOfWeek = 2), task(3L, dayOfWeek = 3))
        val records = listOf(
            record(1L, "2026-08-10"),
            record(2L, "2026-08-11"),
            record(3L, "2026-08-12"),
        )

        val data = CheckInWidgetDataCalculator.build(tasks, records, LocalDate.of(2026, 8, 12))

        assertEquals(3, data.streakDays)
    }
}
