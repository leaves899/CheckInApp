package com.checkin.app.domain.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCardLayoutTest {

    @Test
    fun `buildLines includes all metrics`() {
        val lines = ShareCardLayout.buildLines(
            dateLabel = "2026-08-15",
            weeklyRate = 0.85f,
            streakDays = 5,
            totalCheckIns = 32,
            unlockedBadges = 4,
            totalBadges = 9,
            achievedGoals = 2
        )

        assertEquals(6, lines.size)
        assertTrue(lines[0].text.contains("2026-08-15"))
        assertTrue(lines[1].text.contains("85%"))
        assertTrue(lines[2].text.contains("连续打卡 5"))
        assertTrue(lines[3].text.contains("累计完成 32"))
        assertTrue(lines[4].text.contains("4/9"))
        assertTrue(lines[5].text.contains("2 个目标"))
    }

    @Test
    fun `buildLines skips zero streak and goals`() {
        val lines = ShareCardLayout.buildLines(
            dateLabel = "2026-08-15",
            weeklyRate = 0f,
            streakDays = 0,
            totalCheckIns = 0,
            unlockedBadges = 0,
            totalBadges = 0,
            achievedGoals = 0
        )

        assertEquals(3, lines.size)
        assertTrue(lines.none { it.text.contains("连续") })
        assertTrue(lines.none { it.text.contains("目标") })
    }

    @Test
    fun `card dimensions are fixed`() {
        assertTrue(ShareCardLayout.WIDTH > 0f)
        assertTrue(ShareCardLayout.HEIGHT > ShareCardLayout.WIDTH)
    }
}
