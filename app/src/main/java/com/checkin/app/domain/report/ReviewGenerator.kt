package com.checkin.app.domain.report

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TrainingGoal
import com.checkin.app.domain.achievement.AchievementCalculator
import com.checkin.app.domain.goal.GoalProgressCalculator
import com.checkin.app.domain.stats.StatsCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 月/年回顾结果。 */
data class ReviewSummary(
    val periodLabel: String,
    val totalCheckIns: Int,
    val completionRate: Float,
    val bestStreak: Int,
    val totalNumericValue: Int,
    val achievedGoals: Int,
    val message: String
)

/**
 * 月/年回顾生成器（纯逻辑，无 Android 依赖）。
 *
 * 汇总周期内打卡次数、完成率、最长连续、数值累计与目标达成数，
 * 并生成一段可读的中文回顾文本。
 */
object ReviewGenerator {

    /** 本月回顾。 */
    fun generateMonthly(
        today: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>,
        goals: List<TrainingGoal>,
        tasks: List<DailyTask>
    ): ReviewSummary {
        val start = today.withDayOfMonth(1)
        val label = today.format(DateTimeFormatter.ofPattern("yyyy年M月"))
        return generate(start, today, label, tasksByDay, records, goals, tasks)
    }

    /** 今年回顾。 */
    fun generateYearly(
        today: LocalDate,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>,
        goals: List<TrainingGoal>,
        tasks: List<DailyTask>
    ): ReviewSummary {
        val start = today.withDayOfYear(1)
        val label = today.year.toString() + "年"
        return generate(start, today, label, tasksByDay, records, goals, tasks)
    }

    /** 通用回顾生成。 */
    fun generate(
        startDate: LocalDate,
        endDate: LocalDate,
        periodLabel: String,
        tasksByDay: Map<Int, List<DailyTask>>,
        records: List<CheckInRecord>,
        goals: List<TrainingGoal>,
        tasks: List<DailyTask>
    ): ReviewSummary {
        val start = startDate.toString()
        val end = endDate.toString()
        val periodRecords = records.filter { it.date in start..end }
        val completed = periodRecords.count { it.isCompleted }
        val totalValue = periodRecords.sumOf { it.value ?: 0 }
        val summary = StatsCalculator.summarize(
            StatsCalculator.calculateRange(startDate, endDate, tasksByDay, records)
        )
        val bestStreak = AchievementCalculator.bestStreakDays(tasksByDay, periodRecords)
        val achievedGoals = goals.count { goal ->
            goal.isAchieved || GoalProgressCalculator.isAchieved(
                GoalProgressCalculator.currentValue(goal, tasks, records),
                goal.targetValue
            )
        }

        val message = buildMessage(periodLabel, completed, summary.completionRate, bestStreak, totalValue, achievedGoals)
        return ReviewSummary(
            periodLabel = periodLabel,
            totalCheckIns = completed,
            completionRate = summary.completionRate,
            bestStreak = bestStreak,
            totalNumericValue = totalValue,
            achievedGoals = achievedGoals,
            message = message
        )
    }

    private fun buildMessage(
        label: String,
        checkIns: Int,
        rate: Float,
        streak: Int,
        totalValue: Int,
        achievedGoals: Int
    ): String {
        val sb = StringBuilder()
        sb.append(label).append("：完成打卡 ").append(checkIns).append(" 次，完成率 ")
            .append((rate * 100).toInt()).append("%")
        if (streak > 0) {
            sb.append("，最长连续 ").append(streak).append(" 天")
        }
        if (totalValue > 0) {
            sb.append("，累计完成 ").append(totalValue).append(" 单位")
        }
        if (achievedGoals > 0) {
            sb.append("，达成 ").append(achievedGoals).append(" 个目标")
        }
        sb.append("。").append(encouragement(rate))
        return sb.toString()
    }

    private fun encouragement(rate: Float): String = when {
        rate >= 0.9f -> "完美！继续保持！"
        rate >= 0.6f -> "状态不错！"
        rate >= 0.3f -> "再接再厉！"
        else -> "别放弃，明天继续！"
    }
}
