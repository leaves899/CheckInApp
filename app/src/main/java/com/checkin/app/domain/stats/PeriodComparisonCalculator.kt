package com.checkin.app.domain.stats

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import java.time.LocalDate

/** 周期对比结果（本期 vs 上一周期）。 */
data class PeriodComparison(
    val currentRate: Float,
    val previousRate: Float,
    val currentCompleted: Int,
    val previousCompleted: Int
) {
    /** 完成率变化（百分点，正数表示提升）。 */
    val deltaRate: Float get() = currentRate - previousRate

    /** 完成次数变化。 */
    val deltaCompleted: Int get() = currentCompleted - previousCompleted

    val improved: Boolean get() = deltaRate >= 0f
}

/**
 * 周期对比计算器（纯逻辑）。
 *
 * 对比本期与上一周期（本周/本月 vs 上周/上月）的完成率与完成次数，
 * 复用 [StatsCalculator] 的区间统计。
 */
object PeriodComparisonCalculator {

    /** 本周 vs 上周（周一为一周起点）。 */
    fun compareWeeks(
        today: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>
    ): PeriodComparison {
        val weekStart = today.minusDays(today.dayOfWeek.value - 1L)
        return compare(
            currentStart = weekStart,
            currentEnd = today,
            previousStart = weekStart.minusDays(7),
            previousEnd = weekStart.minusDays(1),
            tasksByDay = tasksByDay,
            records = records
        )
    }

    /** 本月 vs 上月。 */
    fun compareMonths(
        today: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>
    ): PeriodComparison {
        val monthStart = today.withDayOfMonth(1)
        val previousMonthEnd = monthStart.minusDays(1)
        val previousMonthStart = previousMonthEnd.withDayOfMonth(1)
        return compare(
            currentStart = monthStart,
            currentEnd = today,
            previousStart = previousMonthStart,
            previousEnd = previousMonthEnd,
            tasksByDay = tasksByDay,
            records = records
        )
    }

    /** 通用对比：分别统计两个区间后汇总。 */
    fun compare(
        currentStart: LocalDate,
        currentEnd: LocalDate,
        previousStart: LocalDate,
        previousEnd: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>
    ): PeriodComparison {
        val current = StatsCalculator.summarize(
            StatsCalculator.calculateRange(currentStart, currentEnd, tasksByDay, records)
        )
        val previous = StatsCalculator.summarize(
            StatsCalculator.calculateRange(previousStart, previousEnd, tasksByDay, records)
        )
        return PeriodComparison(
            currentRate = current.completionRate,
            previousRate = previous.completionRate,
            currentCompleted = current.completedTasks,
            previousCompleted = previous.completedTasks
        )
    }
}
