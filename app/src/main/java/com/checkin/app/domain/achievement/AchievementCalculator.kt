package com.checkin.app.domain.achievement

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TrainingGoal
import com.checkin.app.domain.goal.GoalProgressCalculator
import com.checkin.app.domain.stats.StatsCalculator
import java.time.LocalDate
import java.time.temporal.IsoFields

/**
 * 成就计算器（纯逻辑，无 Android 依赖）。
 *
 * 所有徽章状态均由现有数据（打卡记录/任务/目标）派生，无需持久化：
 * 首次打卡、累计打卡次数、最长连续打卡、完美周、目标达成。
 */
object AchievementCalculator {

    data class Achievement(
        val id: String,
        val emoji: String,
        val title: String,
        val description: String,
        val unlocked: Boolean,
        val current: Int,
        val target: Int
    )

    /**
     * 计算全部成就状态。
     *
     * @param tasks 全量任务（用于目标进度判定）
     * @param tasksByDay 按星期分组的任务（用于连续打卡/完美周）
     * @param records 全部打卡记录
     * @param goals 全部训练目标
     * @param today 今天（用于连续打卡判定）
     */
    fun calculate(
        tasks: List<DailyTask>,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>,
        goals: List<TrainingGoal>,
        today: LocalDate
    ): List<Achievement> {
        val completedCount = records.count { it.isCompleted }
        val bestStreak = bestStreakDays(tasksByDay, records)
        val currentStreak = StatsCalculator.calculateStreak(today, tasksByDay, records)
        val perfectWeeks = countPerfectWeeks(tasksByDay, records)
        val achievedGoals = goals.count { goal ->
            goal.isAchieved || GoalProgressCalculator.isAchieved(
                GoalProgressCalculator.currentValue(goal, tasks, records),
                goal.targetValue
            )
        }

        return listOf(
            Achievement("first-checkin", "🐣", "第一次打卡", "完成你的第一次打卡", completedCount > 0, completedCount, 1),
            Achievement("checkins-10", "📌", "打卡新人", "累计完成 10 次打卡", completedCount >= 10, completedCount, 10),
            Achievement("checkins-50", "🔥", "坚持打卡", "累计完成 50 次打卡", completedCount >= 50, completedCount, 50),
            Achievement("checkins-100", "💯", "打卡达人", "累计完成 100 次打卡", completedCount >= 100, completedCount, 100),
            Achievement("streak-3", "📅", "连续3天", "最长连续打卡 3 天", bestStreak >= 3, bestStreak, 3),
            Achievement("streak-7", "⚡", "连续7天", "最长连续打卡 7 天", bestStreak >= 7, bestStreak, 7),
            Achievement("streak-30", "🏅", "连续30天", "最长连续打卡 30 天", bestStreak >= 30, bestStreak, 30),
            Achievement("perfect-week", "🌟", "完美一周", "一周内每天完成全部任务", perfectWeeks > 0, perfectWeeks, 1),
            Achievement("goal-achieved", "🎯", "目标达成", "达成一个训练目标", achievedGoals > 0, achievedGoals, 1)
        )
    }

    /** 历史最长连续打卡（跳过休息日，训练日未全完成则中断）。 */
    fun bestStreakDays(
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>
    ): Int {
        if (records.isEmpty()) return 0
        val start = records.minOf { LocalDate.parse(it.date) }
        val end = records.maxOf { LocalDate.parse(it.date) }
        val recordsByDate = records.groupBy { it.date }
        var best = 0
        var current = 0
        var date = start
        while (!date.isAfter(end)) {
            val stats = StatsCalculator.calculateDailyStats(
                date,
                tasksByDay,
                recordsByDate[date.toString()].orEmpty()
            )
            when {
                stats.totalTasks == 0 -> Unit // 休息日跳过
                stats.completionRate >= 1f -> {
                    current++
                    best = maxOf(best, current)
                }
                else -> current = 0
            }
            date = date.plusDays(1)
        }
        return best
    }

    /** 完美周数：按打卡日期分组为 ISO 周，周内所有训练日完成率 100% 计 1 周。 */
    fun countPerfectWeeks(
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>
    ): Int {
        if (records.isEmpty()) return 0
        // 性能优化（v2.2 R36）：按日期分组一次，避免逐日全量过滤 records
        val recordsByDate = records.groupBy { it.date }
        val byWeek = records
            .map { LocalDate.parse(it.date) }
            .distinct()
            .groupBy {
                (it.get(IsoFields.WEEK_BASED_YEAR) to it.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))
            }
        return byWeek.count { (_, dates) ->
            val hasTrainingDay = dates.any { date ->
                tasksByDay[date.dayOfWeek.value].orEmpty().any { !it.isArchived }
            }
            hasTrainingDay && dates.all { date ->
                val stats = StatsCalculator.calculateDailyStats(
                    date,
                    tasksByDay,
                    recordsByDate[date.toString()].orEmpty()
                )
                stats.totalTasks == 0 || stats.completionRate >= 1f
            }
        }
    }
}
