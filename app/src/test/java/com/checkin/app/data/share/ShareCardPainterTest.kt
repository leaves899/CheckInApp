package com.checkin.app.data.share

import android.app.Application
import com.checkin.app.domain.share.ShareCardLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareCardPainterTest {

    @Test
    fun `draw produces bitmap with expected size`() {
        val bitmap = ShareCardPainter.draw(
            dateLabel = "2026-08-15",
            weeklyRate = 0.8f,
            streakDays = 3,
            totalCheckIns = 20,
            unlockedBadges = 4,
            totalBadges = 9,
            achievedGoals = 1
        )

        assertNotNull(bitmap)
        assertEquals(ShareCardLayout.WIDTH.toInt(), bitmap.width)
        assertEquals(ShareCardLayout.HEIGHT.toInt(), bitmap.height)
    }

    @Test
    fun `draw with zero metrics still renders`() {
        val bitmap = ShareCardPainter.draw(
            dateLabel = "2026-08-15",
            weeklyRate = 0f,
            streakDays = 0,
            totalCheckIns = 0,
            unlockedBadges = 0,
            totalBadges = 0,
            achievedGoals = 0
        )

        assertTrue(bitmap.width > 0)
        assertTrue(bitmap.height > 0)
    }
}
