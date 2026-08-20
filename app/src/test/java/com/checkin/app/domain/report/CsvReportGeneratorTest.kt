package com.checkin.app.domain.report

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvReportGeneratorTest {

    private val monday = LocalDate.of(2026, 8, 10) // 周一

    private fun task(
        id: Long,
        dayOfWeek: Int,
        name: String,
        type: String = "CHECKBOX",
        target: Int? = null,
        archived: Boolean = false,
    ) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = dayOfWeek, taskName = name,
        taskType = type, unit = null, targetValue = target,
        sortOrder = 0, description = null, isArchived = archived
    )

    private fun record(taskId: Long, date: LocalDate, completed: Boolean = true, value: Int? = null) =
        CheckInRecord(
            id = taskId, taskId = taskId, date = date.toString(), value = value,
            note = null, completedAt = 1L, isCompleted = completed
        )

    @Test
    fun headerRow_isPresent() {
        val csv = CsvReportGenerator.generateWeeklyReport(monday, emptyMap(), emptyList())
        assertEquals("日期,星期,完成率,打卡明细\n", csv)
    }

    @Test
    fun checkboxTask_completedShowsCheck() {
        val tasksByDay = mapOf(1 to listOf(task(1L, 1, "深蹲")))
        val records = listOf(record(1L, monday))
        val csv = CsvReportGenerator.generateWeeklyReport(monday, tasksByDay, records)
        val row = csv.lineSequence().elementAt(1)
        assertTrue(row.startsWith("2026-08-10,周一,100%,✓ 深蹲"))
    }

    @Test
    fun checkboxTask_notCompletedShowsCross() {
        val tasksByDay = mapOf(1 to listOf(task(1L, 1, "深蹲")))
        val csv = CsvReportGenerator.generateWeeklyReport(monday, tasksByDay, emptyList())
        val row = csv.lineSequence().elementAt(1)
        assertTrue(row.contains("✗ 深蹲"))
    }

    @Test
    fun numberTask_showsValueAndTarget() {
        val tasksByDay = mapOf(
            2 to listOf(task(2L, 2, "俯卧撑", type = "NUMBER", target = 20))
        )
        val tuesday = monday.plusDays(1)
        val csv = CsvReportGenerator.generateWeeklyReport(
            monday, tasksByDay, listOf(record(2L, tuesday, value = 15))
        )
        val row = csv.lineSequence().elementAt(1)
        assertTrue(row.startsWith("$tuesday,周二,0%,俯卧撑 15/20"))
    }

    @Test
    fun timerTask_showsValueAndTarget() {
        val tasksByDay = mapOf(
            3 to listOf(task(3L, 3, "平板支撑", type = "TIMER", target = 60))
        )
        val wednesday = monday.plusDays(2)
        val csv = CsvReportGenerator.generateWeeklyReport(
            monday, tasksByDay, listOf(record(3L, wednesday, value = 45))
        )
        val row = csv.lineSequence().elementAt(1)
        assertTrue(row.startsWith("$wednesday,周三,0%,平板支撑 45/60"))
    }

    @Test
    fun timerTask_completedReportsFullCompletionRate() {
        val tasksByDay = mapOf(
            3 to listOf(task(3L, 3, "平板支撑", type = "TIMER", target = 60))
        )
        val wednesday = monday.plusDays(2)
        val csv = CsvReportGenerator.generateWeeklyReport(
            monday, tasksByDay, listOf(record(3L, wednesday, completed = true, value = 60))
        )
        val row = csv.lineSequence().elementAt(1)
        assertTrue(row.startsWith("$wednesday,周三,100%,平板支撑 60/60"))
    }

    @Test
    fun restDays_areSkipped() {
        // 任务只在周一和周三；周日为休息日
        val tasksByDay = mapOf(
            1 to listOf(task(1L, 1, "深蹲")),
            3 to listOf(task(3L, 3, "跑步"))
        )
        val records = listOf(record(1L, monday))
        val csv = CsvReportGenerator.generateWeeklyReport(monday, tasksByDay, records)
        val rows = csv.lineSequence().drop(1).filter { it.isNotBlank() }.toList()
        assertEquals(2, rows.size)
        assertTrue(rows[0].startsWith("2026-08-10,周一,100%"))
        assertTrue(rows[1].startsWith("2026-08-12,周三,0%"))
    }

    @Test
    fun archivedTasks_areExcluded() {
        val tasksByDay = mapOf(
            1 to listOf(
                task(1L, 1, "深蹲"),
                task(2L, 1, "已归档", archived = true)
            )
        )
        val csv = CsvReportGenerator.generateWeeklyReport(monday, tasksByDay, emptyList())
        val row = csv.lineSequence().elementAt(1)
        assertFalse(row.contains("已归档"))
        assertTrue(row.contains("✗ 深蹲"))
    }

    @Test
    fun escape_quotesFieldsWithCommaOrQuote() {
        assertEquals("plain", CsvReportGenerator.escape("plain"))
        assertEquals("\"a,b\"", CsvReportGenerator.escape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", CsvReportGenerator.escape("say \"hi\""))
        assertEquals("\"line\nbreak\"", CsvReportGenerator.escape("line\nbreak"))
    }
}
