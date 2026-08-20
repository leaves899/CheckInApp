package com.checkin.app.domain.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DayRotationCalculatorTest {

    @Test
    fun `parseDays parses comma separated days`() {
        assertEquals(setOf(1, 3, 5), DayRotationCalculator.parseDays("1,3,5"))
        assertEquals(setOf(2, 4), DayRotationCalculator.parseDays(" 2 , 4 "))
    }

    @Test
    fun `parseDays null for blank or invalid`() {
        assertNull(DayRotationCalculator.parseDays(""))
        assertNull(DayRotationCalculator.parseDays("  "))
        assertNull(DayRotationCalculator.parseDays(null))
        assertNull(DayRotationCalculator.parseDays("8,0"))
    }

    @Test
    fun `parseConfig builds template map`() {
        val map = DayRotationCalculator.parseConfig("1:1,3,5;2:2,4")

        assertEquals(setOf(1, 3, 5), map[1L])
        assertEquals(setOf(2, 4), map[2L])
        assertEquals(2, map.size)
    }

    @Test
    fun `parseConfig ignores malformed segment and keeps unlimited entry`() {
        val map = DayRotationCalculator.parseConfig("1:1,3,5;bad;3:")

        assertEquals(setOf(1, 3, 5), map[1L])
        assertEquals(2, map.size)
        // "3:" → 无限制（null）
        assertNull(map[3L])
    }

    @Test
    fun `formatConfig round trips`() {
        val map = mapOf(1L to setOf(1, 3, 5), 2L to setOf(2, 4))

        assertEquals("1:1,3,5;2:2,4", DayRotationCalculator.formatConfig(map))
    }

    @Test
    fun `templatesForDay filters by weekday`() {
        val templates = listOf(
            1L to setOf(1, 3, 5),
            2L to null,
            3L to setOf(2, 4),
        )

        val monday = DayRotationCalculator.templatesForDay(templates, 1)
        val tuesday = DayRotationCalculator.templatesForDay(templates, 2)
        val saturday = DayRotationCalculator.templatesForDay(templates, 6)

        assertEquals(listOf(1L, 2L), monday)
        assertEquals(listOf(2L, 3L), tuesday)
        assertEquals(listOf(2L), saturday) // 无限制模板每天生效
    }
}
