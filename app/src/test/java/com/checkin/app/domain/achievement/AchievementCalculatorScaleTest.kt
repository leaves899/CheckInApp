package com.checkin.app.domain.achievement

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 大数据集回归：验证性能优化（records 分组）后语义不变。
 */
class AchievementCalculatorScaleTest {

    // 500 条记录：50 周 × 每周一至周五 2 条完成记录
    private fun largeRecords(): List<CheckInRecord> {
        val records = mutableListOf<CheckInRecord>()
        var id = 1L
        for (week in 0 until 50) {
            for (day in 0 until 5) {
                val date = LocalDate.of(2026, 1, 5).plusWeeks(week.toLong()).plusDays(day.toLong())
                for (taskId in 1L..2L) {
                    records += CheckInRecord(
                        id = id++, taskId = taskId, date = date.toString(), value = null,
                        note = null, completedAt = 1L, isCompleted = true
                    )
                }
            }
        }
        return records
    }

    private fun tasks(): Map<Int, List<DailyTask>> =
        (1..5).associateWith { day ->
            (1L..2L).map { id ->
                DailyTask(
                    id = id, templateId = 1L, dayOfWeek = day, taskName = "任务" + id,
                    taskType = "CHECKBOX", unit = null, targetValue = null,
                    sortOrder = 0, description = null, category = TaskCategory.OTHER
                )
            }
        }

    @Test
    fun `large dataset counts perfect weeks correctly`() {
        val records = largeRecords()

        val perfectWeeks = AchievementCalculator.countPerfectWeeks(tasks(), records)

        // 50 周全完成（周一至周五训练日全部打卡）
        assertEquals(50, perfectWeeks)
    }

    @Test
    fun `large dataset best streak covers all training days`() {
        val records = largeRecords()

        val best = AchievementCalculator.bestStreakDays(tasks(), records)

        // 周一至周五连续训练，周末休息不中断 → 250 天连续
        assertEquals(250, best)
    }

    @Test
    fun `large dataset completes without timeout`() {
        val records = largeRecords()

        val result = AchievementCalculator.calculate(
            tasks = records.take(2).map { it.taskId }.distinct().flatMap { id ->
                tasks().values.flatten().filter { it.id == id }
            },
            tasksByDay = tasks(),
            records = records,
            goals = emptyList(),
            today = LocalDate.of(2026, 12, 31)
        )

        assertTrue(result.isNotEmpty())
        assertEquals(9, result.size)
    }
}
