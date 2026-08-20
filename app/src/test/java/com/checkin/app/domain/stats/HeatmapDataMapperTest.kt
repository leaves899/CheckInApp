package com.checkin.app.domain.stats

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HeatmapDataMapperTest {

    private fun task(id: Long, dayOfWeek: Int) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = dayOfWeek, taskName = "任务" + id,
        taskType = "CHECKBOX", unit = null, targetValue = null,
        sortOrder = 0, description = null, category = TaskCategory.OTHER
    )

    private fun record(taskId: Long, date: String, completed: Boolean = true) = CheckInRecord(
        id = taskId * 100, taskId = taskId, date = date, value = null,
        note = null, completedAt = if (completed) 1L else 0L, isCompleted = completed
    )

    @Test
    fun `buildDailyCells computes completion rate per day`() {
        // 2026-08-10 是周一，任务在周一（day 1）
        val tasksByDay = mapOf(1 to listOf(task(1L, 1), task(2L, 1)))
        val records = listOf(record(1L, "2026-08-10"))

        val cells = HeatmapDataMapper.buildDailyCells(
            LocalDate.of(2026, 8, 10),
            LocalDate.of(2026, 8, 12),
            tasksByDay,
            records
        )

        assertEquals(3, cells.size)
        assertEquals(0.5f, cells[0].completionRate, 0.001f)
        assertTrue(cells[0].isTrainingDay)
        assertFalse(cells[1].isTrainingDay) // 周二无任务
        assertEquals(0f, cells[1].completionRate, 0.001f)
    }

    @Test
    fun `buildDailyCells includes both ends of range`() {
        val cells = HeatmapDataMapper.buildDailyCells(
            LocalDate.of(2026, 8, 1),
            LocalDate.of(2026, 8, 31),
            emptyMap(),
            emptyList()
        )

        assertEquals(31, cells.size)
        assertEquals(LocalDate.of(2026, 8, 1), cells.first().date)
        assertEquals(LocalDate.of(2026, 8, 31), cells.last().date)
    }

    @Test
    fun `groupByWeeks aligns columns by week starting Monday`() {
        // 2026-08-10（周一）和 2026-08-14（周五）同一周；08-17（周一）下一周
        val days = listOf(
            HeatmapDay(LocalDate.of(2026, 8, 10), 1f, true),
            HeatmapDay(LocalDate.of(2026, 8, 14), 0.5f, true),
            HeatmapDay(LocalDate.of(2026, 8, 17), 0f, true),
        )

        val weeks = HeatmapDataMapper.groupByWeeks(days)

        assertEquals(2, weeks.size)
        assertEquals(7, weeks[0].size)
        assertEquals("2026-08-10", weeks[0][0]!!.date.toString())
        assertEquals("2026-08-14", weeks[0][4]!!.date.toString())
        assertNull(weeks[0][1]) // 周二无数据
        assertEquals("2026-08-17", weeks[1][0]!!.date.toString())
    }

    @Test
    fun `colorLevel maps completion rate to four levels`() {
        assertEquals(0, HeatmapDataMapper.colorLevel(0f))
        assertEquals(1, HeatmapDataMapper.colorLevel(0.1f))
        assertEquals(2, HeatmapDataMapper.colorLevel(0.3f))
        assertEquals(3, HeatmapDataMapper.colorLevel(0.6f))
        assertEquals(4, HeatmapDataMapper.colorLevel(1f))
    }

    @Test
    fun `empty days group to empty weeks`() {
        assertTrue(HeatmapDataMapper.groupByWeeks(emptyList()).isEmpty())
    }
}
