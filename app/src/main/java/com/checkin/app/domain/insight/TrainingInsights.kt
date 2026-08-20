package com.checkin.app.domain.insight

/**
 * 本地训练建议引擎（纯逻辑，无 Android 依赖）。
 *
 * 基于打卡统计数据生成个性化建议（替代云 AI 的本地规则方案）。
 */
object TrainingInsights {

    /** 单条建议。 */
    data class TrainingInsight(
        val emoji: String,
        val text: String,
        val priority: Int
    )

    /**
     * 根据统计指标生成建议（按优先级降序，最多 [maxResults] 条）。
     *
     * @param weeklyRate 本周完成率（0..1）
     * @param lastWeekRate 上周完成率（0..1）
     * @param streakDays 当前连续天数
     * @param bestStreakDays 历史最长连续
     * @param completedToday 今日完成数
     * @param totalTasksToday 今日任务总数
     * @param maxResults 返回条数上限
     */
    fun generate(
        weeklyRate: Float,
        lastWeekRate: Float?,
        streakDays: Int,
        bestStreakDays: Int,
        completedToday: Int,
        totalTasksToday: Int,
        maxResults: Int = 3
    ): List<TrainingInsight> {
        val insights = mutableListOf<TrainingInsight>()

        // 今日未完成
        if (totalTasksToday > 0 && completedToday < totalTasksToday) {
            insights += TrainingInsight("⏳", "今日还有 " + (totalTasksToday - completedToday) + " 项任务未完成，加油！", 90)
        }

        // 完成率对比上周
        if (lastWeekRate != null) {
            if (weeklyRate > lastWeekRate + 0.1f) {
                insights += TrainingInsight("📈", "本周完成率较上周提升，进步明显！", 80)
            } else if (weeklyRate < lastWeekRate - 0.1f) {
                insights += TrainingInsight("📉", "本周完成率较上周下降，注意保持节奏", 75)
            }
        }

        // 连续打卡里程碑
        if (streakDays >= 7) {
            insights += TrainingInsight("🔥", "已连续打卡 " + streakDays + " 天，习惯正在养成！", 70)
        } else if (streakDays >= 3) {
            insights += TrainingInsight("⚡", "连续打卡 " + streakDays + " 天，保持住！", 60)
        }

        // 完美周
        if (weeklyRate >= 0.95f && totalTasksToday > 0) {
            insights += TrainingInsight("🏆", "接近完美的一周，可以考虑进阶训练强度", 50)
        }

        // 历史最佳提示
        if (bestStreakDays > 0 && streakDays < bestStreakDays && streakDays >= bestStreakDays - 1) {
            insights += TrainingInsight("🎯", "距离最长连续纪录（" + bestStreakDays + " 天）仅差一步！", 55)
        }

        // 低完成率鼓励
        if (weeklyRate < 0.3f && totalTasksToday == 0) {
            insights += TrainingInsight("💪", "别灰心，从完成一个小目标开始", 40)
        }

        return insights.sortedByDescending { it.priority }.take(maxResults)
    }
}
