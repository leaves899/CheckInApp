package com.checkin.app.domain.goal

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TrainingGoal
import java.time.LocalDate

/**
 * 目标进度计算器（纯逻辑，无 Android 依赖）。
 *
 * 目标进度按“同分类任务在目标日期范围内的打卡数值之和”自动累计，
 * 例如“跑步累计 100 公里”= 该分类下所有任务的 value 之和。
 */
object GoalProgressCalculator {

    /**
     * 计算目标当前累计值。
     *
     * @param goal 目标
     * @param tasks 参与聚合的任务（按 [TrainingGoal.category] 过滤，忽略已归档）
     * @param records 打卡记录（内部按日期范围过滤）
     * @return 当前累计值
     */
    fun currentValue(
        goal: TrainingGoal,
        tasks: List<DailyTask>,
        records: List<CheckInRecord>
    ): Int {
        val taskIds = tasks
            .filter { it.category == goal.category && !it.isArchived }
            .map { it.id }
            .toSet()
        if (taskIds.isEmpty()) return 0

        val start = LocalDate.parse(goal.startDate)
        val end = goal.deadline?.let { deadline ->
            minOf(LocalDate.parse(deadline), LocalDate.now())
        } ?: LocalDate.now()
        if (end < start) return 0

        return records
            .filter { record ->
                record.taskId in taskIds &&
                    record.value != null &&
                    record.date >= start.toString() &&
                    record.date <= end.toString()
            }
            .sumOf { it.value ?: 0 }
    }

    /** 进度比例（0..1），目标值非正时返回 0。 */
    fun progress(current: Int, target: Int): Float =
        if (target <= 0) 0f else (current.toFloat() / target).coerceIn(0f, 1f)

    /** 是否达成：目标值 > 0 且当前值 >= 目标值。 */
    fun isAchieved(current: Int, target: Int): Boolean = target > 0 && current >= target
}
