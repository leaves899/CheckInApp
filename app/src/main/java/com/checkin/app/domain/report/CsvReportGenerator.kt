package com.checkin.app.domain.report

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.domain.stats.StatsCalculator
import java.time.LocalDate

/**
 * Generates CSV content for weekly check-in reports (pure, unit-testable).
 *
 * Rows cover the days of a week that have tasks (rest days are skipped);
 * each row reports the date, weekday, completion rate and a per-task detail
 * list. Fields are RFC 4180 escaped.
 */
object CsvReportGenerator {

    private val weekDayLabels = arrayOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    /** Escapes a CSV field per RFC 4180 (quote fields containing , " or newline). */
    fun escape(field: String): String =
        if (field.contains(',') || field.contains('"') || field.contains('\n')) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else {
            field
        }

    /**
     * Generates the report for the 7 days starting at [weekStart].
     *
     * @param weekStart the Monday of the reported week.
     * @param tasksByDay tasks grouped by weekday (1 = 周一 … 7 = 周日).
     * @param records all check-in records of the week (filtered by date inside).
     */
    fun generateWeeklyReport(
        weekStart: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>,
    ): String {
        val sb = StringBuilder()
        sb.append("日期,星期,完成率,打卡明细\n")
        for (dayOffset in 0..6) {
            val date = weekStart.plusDays(dayOffset.toLong())
            val tasks = tasksByDay[date.dayOfWeek.value].orEmpty().filter { !it.isArchived }
            if (tasks.isEmpty()) continue
            val dailyRecords = records.filter { it.date == date.toString() }
            val stats = StatsCalculator.calculateDailyStats(date, tasksByDay, dailyRecords)
            val detail = tasks.joinToString("; ") { task ->
                val record = dailyRecords.firstOrNull { it.taskId == task.id }
                taskDetail(task, record)
            }
            sb.append(
                listOf(
                    date.toString(),
                    weekDayLabels[date.dayOfWeek.value - 1],
                    "${(stats.completionRate * 100).toInt()}%",
                    detail,
                ).joinToString(",") { escape(it) }
            )
            sb.append('\n')
        }
        return sb.toString()
    }

    private fun taskDetail(task: DailyTask, record: CheckInRecord?): String {
        return if (task.taskType == "NUMBER" || task.taskType == "TIMER") {
            val value = record?.value?.toString().orEmpty()
            val target = task.targetValue?.toString()
            if (target != null) "${task.taskName} $value/$target" else "${task.taskName} $value"
        } else {
            val mark = if (StatsCalculator.isTaskCompleted(task, record)) "✓" else "✗"
            "$mark ${task.taskName}"
        }
    }
}
