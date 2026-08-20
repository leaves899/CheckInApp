package com.checkin.app.domain.stats

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class CompletionSummary(
    val totalTasks: Int,
    val completedTasks: Int,
    val completionRate: Float
)

data class DailyStats(
    val date: LocalDate,
    val totalTasks: Int,
    val completedTasks: Int,
    val completionRate: Float
) {
    val isTrainingDay: Boolean
        get() = totalTasks > 0
}

object StatsCalculator {
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun isTaskCompleted(task: DailyTask, record: CheckInRecord?): Boolean {
        if (record == null) return false
        return if (task.taskType == "NUMBER" || task.taskType == "TIMER") {
            val value = record.value ?: return false
            task.targetValue?.let { value >= it } ?: (value > 0)
        } else {
            record.isCompleted
        }
    }

    fun progress(task: DailyTask, record: CheckInRecord?): Float {
        if (task.taskType != "NUMBER" && task.taskType != "TIMER") {
            return if (isTaskCompleted(task, record)) 1f else 0f
        }
        val value = record?.value?.toFloat() ?: 0f
        val target = task.targetValue?.toFloat()
        return if (target != null && target > 0f) {
            (value / target).coerceIn(0f, 1f)
        } else if (value > 0f) {
            1f
        } else {
            0f
        }
    }

    fun calculateDailyStats(
        date: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>
    ): DailyStats {
        val tasks = tasksByDay[date.dayOfWeek.value].orEmpty().filter { !it.isArchived }
        val recordsByTask = records.associateBy { it.taskId }
        val completed = tasks.count { isTaskCompleted(it, recordsByTask[it.id]) }
        return DailyStats(
            date = date,
            totalTasks = tasks.size,
            completedTasks = completed,
            completionRate = if (tasks.isEmpty()) 0f else completed.toFloat() / tasks.size
        )
    }

    fun summarize(stats: Iterable<DailyStats>): CompletionSummary {
        val total = stats.sumOf { it.totalTasks }
        val completed = stats.sumOf { it.completedTasks }
        return CompletionSummary(
            totalTasks = total,
            completedTasks = completed,
            completionRate = if (total == 0) 0f else completed.toFloat() / total
        )
    }

    fun calculateRange(
        startDate: LocalDate,
        endDate: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>
    ): List<DailyStats> {
        val result = mutableListOf<DailyStats>()
        var current = startDate
        while (!current.isAfter(endDate)) {
            result += calculateDailyStats(current, tasksByDay, recordsForDate(records, current))
            current = current.plusDays(1)
        }
        return result
    }

    fun calculateStreak(
        today: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>,
        maxLookbackDays: Int = 365
    ): Int {
        val recordsByDate = records.groupBy { it.date }
        var current = today
        var streak = 0
        var checkedDays = 0

        while (checkedDays < maxLookbackDays) {
            val stats = calculateDailyStats(
                current,
                tasksByDay,
                recordsForDate(recordsByDate[current.format(formatter)].orEmpty(), current)
            )
            if (!stats.isTrainingDay) {
                current = current.minusDays(1)
                checkedDays++
                continue
            }
            if (stats.completedTasks == stats.totalTasks) {
                streak++
                current = current.minusDays(1)
                checkedDays++
            } else {
                break
            }
        }
        return streak
    }

    /**
     * Find the longest completed run in the lookback window.
     * Rest days do not break a run, matching [calculateStreak] semantics.
     */
    fun calculateBestStreak(
        today: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>,
        maxLookbackDays: Int = 365
    ): Int {
        if (maxLookbackDays <= 0) return 0
        val start = today.minusDays((maxLookbackDays - 1).toLong())
        var current = 0
        var best = 0
        calculateRange(start, today, tasksByDay, records).forEach { stats ->
            if (!stats.isTrainingDay) return@forEach
            if (stats.completedTasks == stats.totalTasks) {
                current++
                best = maxOf(best, current)
            } else {
                current = 0
            }
        }
        return best
    }

    fun dateString(date: LocalDate): String = date.format(formatter)

    private fun recordsForDate(records: List<CheckInRecord>, date: LocalDate): List<CheckInRecord> {
        val dateString = date.format(formatter)
        return records.filter { it.date == dateString }
    }
}
