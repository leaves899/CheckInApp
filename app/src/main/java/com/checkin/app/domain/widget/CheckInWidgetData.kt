package com.checkin.app.domain.widget

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.domain.stats.StatsCalculator
import java.time.LocalDate

/** 桌面小部件展示数据。 */
data class CheckInWidgetData(
    val completionRate: Float,
    val completedCount: Int,
    val totalCount: Int,
    val streakDays: Int
) {
    val isTrainingDay: Boolean get() = totalCount > 0
}

/**
 * 小部件数据计算器（纯逻辑，无 Android 依赖）。
 *
 * 从今日任务与打卡记录计算完成率/完成数/连续打卡，
 * 供桌面小部件渲染。
 */
object CheckInWidgetDataCalculator {

    fun build(
        tasks: List<DailyTask>,
        records: List<CheckInRecord>,
        today: LocalDate
    ): CheckInWidgetData {
        val tasksByDay = tasks.groupBy { it.dayOfWeek }
        val stats = StatsCalculator.calculateDailyStats(today, tasksByDay, records)
        val streak = StatsCalculator.calculateStreak(today, tasksByDay, records)
        return CheckInWidgetData(
            completionRate = stats.completionRate,
            completedCount = stats.completedTasks,
            totalCount = stats.totalTasks,
            streakDays = streak
        )
    }
}
