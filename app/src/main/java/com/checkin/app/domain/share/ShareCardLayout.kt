package com.checkin.app.domain.share

/**
 * 图片分享卡片布局（纯逻辑，无 Android 依赖）。
 *
 * 把打卡指标组织为图片卡片上的文本行（emoji + 文本），
 * 供 Compose Canvas 绘制分享图片。
 */
object ShareCardLayout {

    /** 图片逻辑尺寸（宽/高，单位任意，绘制时缩放）。 */
    const val WIDTH = 1080f
    const val HEIGHT = 1440f

    /** 卡片标题。 */
    const val TITLE = "💪 CheckInApp 打卡分享"

    /** 卡片底部签名。 */
    const val FOOTER = "——来自 CheckInApp（纯本地打卡助手）"

    /** 图片上的一行。 */
    data class Line(val text: String)

    /**
     * 构建指标行（跳过零值项，与文本卡片保持一致）。
     */
    fun buildLines(
        dateLabel: String,
        weeklyRate: Float,
        streakDays: Int,
        totalCheckIns: Int,
        unlockedBadges: Int,
        totalBadges: Int,
        achievedGoals: Int
    ): List<Line> {
        val lines = mutableListOf<Line>()
        lines += Line("📅 " + dateLabel)
        lines += Line("✅ 本周完成率 " + (weeklyRate * 100).toInt() + "%")
        if (streakDays > 0) {
            lines += Line("🔥 连续打卡 " + streakDays + " 天")
        }
        lines += Line("📌 累计完成 " + totalCheckIns + " 次")
        if (totalBadges > 0) {
            lines += Line("🏆 已解锁 " + unlockedBadges + "/" + totalBadges + " 枚徽章")
        }
        if (achievedGoals > 0) {
            lines += Line("🎯 达成 " + achievedGoals + " 个目标")
        }
        return lines
    }
}
