package com.checkin.app.domain.report

import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCardGeneratorTest {

    @Test
    fun `generate includes all metrics`() {
        val text = ShareCardGenerator.generate(
            dateLabel = "2026-08-15",
            weeklyRate = 0.85f,
            streakDays = 5,
            totalCheckIns = 32,
            unlockedBadges = 4,
            totalBadges = 9,
            achievedGoals = 2
        )

        assertTrue(text.contains("💪 CheckInApp 打卡分享"))
        assertTrue(text.contains("📅 2026-08-15"))
        assertTrue(text.contains("✅ 本周完成率 85%"))
        assertTrue(text.contains("🔥 连续打卡 5 天"))
        assertTrue(text.contains("📌 累计完成 32 次"))
        assertTrue(text.contains("🏆 已解锁 4/9 枚徽章"))
        assertTrue(text.contains("🎯 达成 2 个目标"))
        assertTrue(text.contains("——来自 CheckInApp"))
    }

    @Test
    fun `generate omits zero streak and goals`() {
        val text = ShareCardGenerator.generate(
            dateLabel = "2026-08-15",
            weeklyRate = 0f,
            streakDays = 0,
            totalCheckIns = 0,
            unlockedBadges = 0,
            totalBadges = 9,
            achievedGoals = 0
        )

        assertTrue(!text.contains("🔥"))
        assertTrue(!text.contains("🎯"))
        assertTrue(text.contains("✅ 本周完成率 0%"))
        assertTrue(text.contains("📌 累计完成 0 次"))
    }

    @Test
    fun `generate omits badge line when total is zero`() {
        val text = ShareCardGenerator.generate(
            dateLabel = "2026-08-15",
            weeklyRate = 1f,
            streakDays = 1,
            totalCheckIns = 1,
            unlockedBadges = 0,
            totalBadges = 0,
            achievedGoals = 0
        )

        assertTrue(!text.contains("🏆"))
    }
}
