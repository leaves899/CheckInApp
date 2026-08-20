package com.checkin.app.domain.share

/** 图片分享卡片的指标数据。 */
data class ShareMetrics(
    val totalCheckIns: Int = 0,
    val unlockedBadges: Int = 0,
    val totalBadges: Int = 0,
    val achievedGoals: Int = 0
)
