package com.checkin.app.domain.report

/**
 * 分享卡片生成器（纯逻辑，无 Android 依赖）。
 *
 * 把打卡成果汇总成一段可分享的文本卡片（emoji + 指标摘要），
 * 供系统分享面板发送给好友。
 */
object ShareCardGenerator {

    /**
     * 生成分享文本。
     *
     * @param dateLabel 日期标签（如 2026-08-15）
     * @param weeklyRate 本周完成率（0..1）
     * @param streakDays 当前连续打卡天数
     * @param totalCheckIns 累计完成次数
     * @param unlockedBadges 已解锁徽章数
     * @param totalBadges 徽章总数
     * @param achievedGoals 达成目标数
     */
    fun generate(
        dateLabel: String,
        weeklyRate: Float,
        streakDays: Int,
        totalCheckIns: Int,
        unlockedBadges: Int,
        totalBadges: Int,
        achievedGoals: Int
    ): String {
        val sb = StringBuilder()
        sb.append("💪 CheckInApp 打卡分享").append('\n')
        sb.append("📅 ").append(dateLabel).append('\n')
        sb.append("✅ 本周完成率 ").append((weeklyRate * 100).toInt()).append("%").append('\n')
        if (streakDays > 0) {
            sb.append("🔥 连续打卡 ").append(streakDays).append(" 天").append('\n')
        }
        sb.append("📌 累计完成 ").append(totalCheckIns).append(" 次").append('\n')
        if (totalBadges > 0) {
            sb.append("🏆 已解锁 ").append(unlockedBadges).append('/').append(totalBadges).append(" 枚徽章").append('\n')
        }
        if (achievedGoals > 0) {
            sb.append("🎯 达成 ").append(achievedGoals).append(" 个目标").append('\n')
        }
        sb.append("——来自 CheckInApp（纯本地打卡助手）")
        return sb.toString()
    }
}
