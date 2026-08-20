package com.checkin.app.domain.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TrainingCycleCalculatorTest {

    private val start = LocalDate.of(2026, 8, 10) // 周一

    @Test
    fun `parseConfig parses phases from text`() {
        val phases = TrainingCycleCalculator.parseConfig("增肌期:4, 减脂期:4")

        assertEquals(2, phases.size)
        assertEquals("增肌期", phases[0].name)
        assertEquals(4, phases[0].weeks)
        assertEquals("减脂期", phases[1].name)
    }

    @Test
    fun `parseConfig ignores invalid segments`() {
        val phases = TrainingCycleCalculator.parseConfig("增肌期:4,坏格式,空:")

        assertEquals(1, phases.size)
        assertEquals("增肌期", phases.single().name)
    }

    @Test
    fun `parseConfig blank returns empty`() {
        assertTrue(TrainingCycleCalculator.parseConfig("").isEmpty())
        assertTrue(TrainingCycleCalculator.parseConfig("  ").isEmpty())
    }

    @Test
    fun `formatConfig round trips`() {
        val phases = listOf(CyclePhase("增肌期", 4), CyclePhase("减脂期", 4))

        assertEquals("增肌期:4,减脂期:4", TrainingCycleCalculator.formatConfig(phases))
    }

    @Test
    fun `first week is in first phase`() {
        val phases = listOf(CyclePhase("增肌期", 4), CyclePhase("减脂期", 4))

        val progress = TrainingCycleCalculator.progress(phases, start, start)

        assertEquals(0, progress.currentPhaseIndex)
        assertEquals("增肌期", progress.currentPhase!!.name)
        assertEquals(1, progress.weekInCycle)
        assertEquals(1, progress.weekInPhase)
        assertEquals(8, progress.totalWeeks)
        assertEquals(0.125f, progress.progress, 0.001f)
        assertEquals(56L, progress.daysLeft)
    }

    @Test
    fun `fifth week moves to second phase`() {
        val phases = listOf(CyclePhase("增肌期", 4), CyclePhase("减脂期", 4))
        val fifthWeek = start.plusWeeks(4) // 第 5 周

        val progress = TrainingCycleCalculator.progress(phases, start, fifthWeek)

        assertEquals(1, progress.currentPhaseIndex)
        assertEquals("减脂期", progress.currentPhase!!.name)
        assertEquals(5, progress.weekInCycle)
        assertEquals(1, progress.weekInPhase)
        assertEquals(0.625f, progress.progress, 0.001f)
    }

    @Test
    fun `after total weeks cycle is complete`() {
        val phases = listOf(CyclePhase("增肌期", 4), CyclePhase("减脂期", 4))
        val afterEnd = start.plusWeeks(8).plusDays(2)

        val progress = TrainingCycleCalculator.progress(phases, start, afterEnd)

        assertTrue(progress.isComplete)
        assertEquals(1f, progress.progress, 0.001f)
        assertEquals(0L, progress.daysLeft)
    }

    @Test
    fun `empty phases yield empty progress`() {
        val progress = TrainingCycleCalculator.progress(emptyList(), start, start)

        assertNull(progress.currentPhase)
        assertFalse(progress.hasPhase)
        assertEquals(0, progress.totalWeeks)
    }
}
