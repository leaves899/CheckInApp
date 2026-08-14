package com.checkin.app.domain.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartDataMapperTest {

    @Test
    fun completionRateEntries_mapsIndexToXAndClampsRate() {
        val entries = ChartDataMapper.completionRateEntries(
            listOf("周一" to 0.5f, "周二" to 1.2f, "周三" to -0.1f)
        )
        assertEquals(3, entries.size)
        assertEquals(0f, entries[0].x, 0.001f)
        assertEquals(0.5f, entries[0].y, 0.001f)
        assertEquals(1f, entries[1].x, 0.001f)
        assertEquals(1f, entries[1].y, 0.001f) // 1.2 clamped to 1
        assertEquals(2f, entries[2].x, 0.001f)
        assertEquals(0f, entries[2].y, 0.001f) // -0.1 clamped to 0
    }

    @Test
    fun progressEntries_mapsIndexToXAndValueToY() {
        val entries = ChartDataMapper.progressEntries(
            listOf("深蹲" to 120, "跑步" to 42)
        )
        assertEquals(2, entries.size)
        assertEquals(0f, entries[0].x, 0.001f)
        assertEquals(120f, entries[0].y, 0.001f)
        assertEquals(1f, entries[1].x, 0.001f)
        assertEquals(42f, entries[1].y, 0.001f)
    }

    @Test
    fun axisLabels_extractsFirstElementOfEachPair() {
        assertEquals(
            listOf("周一", "周二", "周三"),
            ChartDataMapper.axisLabels(listOf("周一" to 0.5f, "周二" to 0.8f, "周三" to 1f))
        )
    }

    @Test
    fun percent_formatsAsIntegerPercentage() {
        assertEquals("0%", ChartDataMapper.percent(0f))
        assertEquals("85%", ChartDataMapper.percent(0.85f))
        assertEquals("100%", ChartDataMapper.percent(1f))
        assertEquals("42%", ChartDataMapper.percent(0.424f))
    }

    @Test
    fun emptyInput_returnsEmptyLists() {
        assertTrue(ChartDataMapper.completionRateEntries(emptyList()).isEmpty())
        assertTrue(ChartDataMapper.progressEntries(emptyList()).isEmpty())
        assertTrue(ChartDataMapper.axisLabels(emptyList()).isEmpty())
    }
}
