package com.checkin.app.domain.task

import com.checkin.app.data.model.DailyTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskHistoryMergeTest {

    private fun task(
        id: Long,
        name: String,
        day: Int = 1,
        type: String = "CHECKBOX",
        stable: String = "key-$id",
        archived: Boolean = false
    ) = DailyTask(
        id = id,
        templateId = 1L,
        dayOfWeek = day,
        taskName = name,
        taskType = type,
        unit = if (type == "NUMBER") "个" else null,
        targetValue = if (type == "NUMBER") 10 else null,
        sortOrder = 0,
        description = null,
        stableKey = stable,
        isArchived = archived
    )

    @Test
    fun matchingNameKeepsIdAndStableKey() {
        val existing = listOf(task(10L, "深蹲", stable = "stable-squat"))
        val incoming = listOf(task(0L, "深蹲", stable = "new-key"))

        val result = TaskHistoryMerge.merge(1L, existing, incoming)

        assertEquals(1, result.toUpdate.size)
        assertEquals(10L, result.toUpdate.first().id)
        assertEquals("stable-squat", result.toUpdate.first().stableKey)
        assertTrue(result.toInsert.isEmpty())
        assertTrue(result.toArchive.isEmpty())
    }

    @Test
    fun removedTaskIsArchivedNotDeleted() {
        val existing = listOf(task(10L, "深蹲"), task(11L, "硬拉"))
        val incoming = listOf(task(0L, "深蹲"))

        val result = TaskHistoryMerge.merge(1L, existing, incoming)

        assertEquals(1, result.toArchive.size)
        assertEquals(11L, result.toArchive.first().id)
        assertTrue(result.toArchive.first().isArchived)
    }

    @Test
    fun newTaskIsInserted() {
        val existing = listOf(task(10L, "深蹲"))
        val incoming = listOf(task(0L, "深蹲"), task(0L, "平板支撑"))

        val result = TaskHistoryMerge.merge(1L, existing, incoming)

        assertEquals(1, result.toUpdate.size)
        assertEquals(1, result.toInsert.size)
        assertEquals("平板支撑", result.toInsert.first().taskName)
        assertEquals(0L, result.toInsert.first().id)
    }
}
