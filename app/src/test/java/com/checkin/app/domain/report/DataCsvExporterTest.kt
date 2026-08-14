package com.checkin.app.domain.report

import com.checkin.app.data.model.BodyMetric
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.TrainingGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataCsvExporterTest {

    @Test
    fun `recordsCsv has header and rows`() {
        val task = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null, category = TaskCategory.OTHER
        )
        val record = CheckInRecord(
            id = 1L, taskId = 1L, date = "2026-08-15", value = null,
            note = "状态好", completedAt = 1L, isCompleted = true
        )

        val csv = DataCsvExporter.recordsCsv(listOf(record), mapOf(1L to task))

        assertTrue(csv.startsWith("日期,任务,类型,数值,完成,备注"))
        assertTrue(csv.contains("2026-08-15,深蹲,CHECKBOX,,是,状态好"))
    }

    @Test
    fun `recordsCsv escapes commas and quotes`() {
        val task = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深,蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null, category = TaskCategory.OTHER
        )
        val record = CheckInRecord(
            id = 1L, taskId = 1L, date = "2026-08-15", value = null,
            note = "说\"好\"", completedAt = 1L, isCompleted = false
        )

        val csv = DataCsvExporter.recordsCsv(listOf(record), mapOf(1L to task))

        assertTrue(csv.contains("\"深,蹲\""))
        assertTrue(csv.contains("\"说\"\"好\"\""))
    }

    @Test
    fun `bodyMetricsCsv writes metrics`() {
        val metrics = listOf(
            BodyMetric(id = 1L, date = "2026-08-15", weightKg = 70.5f, bodyFatPercent = 18f)
        )

        val csv = DataCsvExporter.bodyMetricsCsv(metrics)

        assertTrue(csv.startsWith("日期,体重(kg),体脂(%)"))
        assertTrue(csv.contains("2026-08-15,70.5,18.0"))
    }

    @Test
    fun `goalsCsv writes goals`() {
        val goals = listOf(
            TrainingGoal(
                id = 1L, title = "跑步100", category = TaskCategory.RUNNING,
                targetValue = 100, unit = "km", startDate = "2026-01-01",
                deadline = "2026-12-31", createdAt = 1L, isAchieved = true
            )
        )

        val csv = DataCsvExporter.goalsCsv(goals)

        assertTrue(csv.startsWith("标题,分类,目标值,单位,开始日期,截止日期,已达成"))
        assertTrue(csv.contains("跑步100,RUNNING,100,km,2026-01-01,2026-12-31,是"))
    }

    @Test
    fun `escape quotes fields with special chars`() {
        assertEquals("plain", DataCsvExporter.escape("plain"))
        assertEquals("\"a,b\"", DataCsvExporter.escape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", DataCsvExporter.escape("say \"hi\""))
    }
}
