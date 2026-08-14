package com.checkin.app.domain.health

import com.checkin.app.data.model.BodyMetric
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthAggregatorTest {

    private fun metric(date: String, weight: Float? = null, fat: Float? = null) =
        BodyMetric(id = 0L, date = date, weightKg = weight, bodyFatPercent = fat)

    @Test
    fun `empty metrics produce empty summary`() {
        val result = HealthAggregator.aggregate(emptyList(), weeklyRate = 0.5f)

        assertFalse(result.hasTrendData)
        assertNull(result.latestWeightKg)
        assertTrue(result.summary.contains("暂无健康数据"))
    }

    @Test
    fun `weight change computed from first to latest`() {
        val metrics = listOf(
            metric("2026-08-01", weight = 72f),
            metric("2026-08-15", weight = 70f),
        )

        val result = HealthAggregator.aggregate(metrics, weeklyRate = 0.8f)

        assertTrue(result.hasTrendData)
        assertEquals(-2.0f, result.weightChange!!, 0.01f)
        assertEquals(70f, result.latestWeightKg!!, 0.01f)
        assertTrue(result.summary.contains("-2.0"))
        assertTrue(result.summary.contains("训练节奏良好"))
    }

    @Test
    fun `body fat change computed`() {
        val metrics = listOf(
            metric("2026-08-01", fat = 20f),
            metric("2026-08-15", fat = 18f),
        )

        val result = HealthAggregator.aggregate(metrics, weeklyRate = 0.3f)

        assertEquals(-2.0f, result.bodyFatChange!!, 0.01f)
        assertTrue(result.summary.contains("训练偏少"))
    }

    @Test
    fun `weight gain shows plus sign`() {
        val metrics = listOf(
            metric("2026-08-01", weight = 68f),
            metric("2026-08-15", weight = 69.5f),
        )

        val result = HealthAggregator.aggregate(metrics, weeklyRate = 0.5f)

        assertEquals(1.5f, result.weightChange!!, 0.01f)
        assertTrue(result.summary.contains("+1.5"))
    }
}
