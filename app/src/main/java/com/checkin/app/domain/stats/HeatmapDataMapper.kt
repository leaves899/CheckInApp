package com.checkin.app.domain.stats

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import java.time.LocalDate

/** 热力图单日数据。 */
data class HeatmapDay(
    val date: LocalDate,
    val completionRate: Float,
    val isTrainingDay: Boolean
)

/**
 * 日历热力图数据映射（纯逻辑）。
 *
 * 计算日期范围内每日完成率，并按周分组为 GitHub 贡献图风格的结构
 * （列 = 周，行 = 星期，周一在顶部；不足 7 天以 null 对齐）。
 */
object HeatmapDataMapper {

    /** 计算 [startDate]..[endDate]（含）的每日完成率。 */
    fun buildDailyCells(
        startDate: LocalDate,
        endDate: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>
    ): List<HeatmapDay> {
        val result = mutableListOf<HeatmapDay>()
        var date = startDate
        while (!date.isAfter(endDate)) {
            val stats = StatsCalculator.calculateDailyStats(date, tasksByDay, records)
            result += HeatmapDay(date, stats.completionRate, stats.isTrainingDay)
            date = date.plusDays(1)
        }
        return result
    }

    /**
     * 按周分组：每个子列表为一周 7 天（索引 0 = 周一）；
     * 跨越范围边界的空位以 null 填充，保证所有列对齐。
     */
    fun groupByWeeks(days: List<HeatmapDay>): List<List<HeatmapDay?>> {
        val byMonday = days.groupBy { day ->
            day.date.minusDays((day.date.dayOfWeek.value - 1).toLong())
        }
        return byMonday.keys.sorted().map { monday ->
            (0..6).map { offset ->
                val date = monday.plusDays(offset.toLong())
                byMonday[monday]?.firstOrNull { it.date == date }
            }
        }
    }

    /** 完成率颜色分级：0=无打卡，1..4 随完成率递增。 */
    fun colorLevel(rate: Float): Int = when {
        rate <= 0f -> 0
        rate < 0.25f -> 1
        rate < 0.5f -> 2
        rate < 0.75f -> 3
        else -> 4
    }
}
