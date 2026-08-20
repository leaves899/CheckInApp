package com.checkin.app.domain.batch

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchCheckInPlannerTest {

    private val date = "2024-06-03"
    private val now = 1000L

    private fun task(
        id: Long,
        type: String = "CHECKBOX",
        target: Int? = null,
        unit: String? = null
    ) = DailyTask(
        id = id,
        templateId = 1L,
        dayOfWeek = 1,
        taskName = "任务$id",
        taskType = type,
        unit = unit,
        targetValue = target,
        sortOrder = 0,
        description = null
    )

    private fun record(
        taskId: Long,
        completed: Boolean,
        value: Int? = null
    ) = CheckInRecord(
        id = taskId * 10,
        taskId = taskId,
        date = date,
        value = value,
        note = null,
        completedAt = if (completed) 1L else 0L,
        isCompleted = completed
    )

    @Test
    fun `checkbox task produces completed record`() {
        val plans = BatchCheckInPlanner.planCompletion(
            tasks = listOf(task(1L)),
            existingRecords = emptyMap(),
            date = date,
            nowMillis = now
        )
        assertEquals(1, plans.size)
        assertTrue(plans.single().isCompleted)
        assertEquals(now, plans.single().completedAt)
        assertEquals(date, plans.single().date)
        assertEquals(1L, plans.single().taskId)
    }

    @Test
    fun `number task fills target value and completes`() {
        val plans = BatchCheckInPlanner.planCompletion(
            tasks = listOf(task(2L, type = "NUMBER", target = 20, unit = "个")),
            existingRecords = emptyMap(),
            date = date,
            nowMillis = now
        )
        assertEquals(1, plans.size)
        assertEquals(20, plans.single().value)
        assertTrue(plans.single().isCompleted)
    }

    @Test
    fun `timer task fills target value and completes`() {
        val plans = BatchCheckInPlanner.planCompletion(
            tasks = listOf(task(3L, type = "TIMER", target = 60, unit = "秒")),
            existingRecords = emptyMap(),
            date = date,
            nowMillis = now
        )
        assertEquals(1, plans.size)
        assertEquals(60, plans.single().value)
        assertTrue(plans.single().isCompleted)
    }

    @Test
    fun `already completed task is skipped`() {
        val plans = BatchCheckInPlanner.planCompletion(
            tasks = listOf(task(1L)),
            existingRecords = mapOf(1L to record(1L, completed = true)),
            date = date,
            nowMillis = now
        )
        assertTrue(plans.isEmpty())
    }

    @Test
    fun `incomplete numeric task without target is skipped`() {
        val plans = BatchCheckInPlanner.planCompletion(
            tasks = listOf(task(2L, type = "NUMBER")),
            existingRecords = emptyMap(),
            date = date,
            nowMillis = now
        )
        assertTrue(plans.isEmpty())
    }

    @Test
    fun `existing incomplete numeric record is upgraded to target`() {
        val plans = BatchCheckInPlanner.planCompletion(
            tasks = listOf(task(2L, type = "NUMBER", target = 20, unit = "个")),
            existingRecords = mapOf(2L to record(2L, completed = false, value = 5)),
            date = date,
            nowMillis = now
        )
        assertEquals(1, plans.size)
        assertEquals(20, plans.single().value)
        assertTrue(plans.single().isCompleted)
        // 复用已有记录 id（update 而非 insert）
        assertEquals(20L, plans.single().id)
    }

    @Test
    fun `mixed tasks plan only the unfinished ones`() {
        val tasks = listOf(
            task(1L),
            task(2L, type = "NUMBER", target = 20, unit = "个"),
            task(3L, type = "TIMER", target = 60, unit = "秒"),
            task(4L, type = "NUMBER") // 无目标
        )
        val existing = mapOf(1L to record(1L, completed = true)) // 1 已完成
        val plans = BatchCheckInPlanner.planCompletion(
            tasks = tasks,
            existingRecords = existing,
            date = date,
            nowMillis = now
        )
        assertEquals(2, plans.size)
        assertEquals(listOf(2L, 3L), plans.map { it.taskId })
        assertTrue(plans.all { it.isCompleted })
    }

    @Test
    fun `empty tasks produce empty plan`() {
        val plans = BatchCheckInPlanner.planCompletion(
            tasks = emptyList(),
            existingRecords = emptyMap(),
            date = date,
            nowMillis = now
        )
        assertTrue(plans.isEmpty())
    }
}