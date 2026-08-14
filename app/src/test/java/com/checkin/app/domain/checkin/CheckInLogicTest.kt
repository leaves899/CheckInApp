package com.checkin.app.domain.checkin

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckInLogicTest {

    private fun checkbox(id: Long = 1L) = DailyTask(
        id = id,
        templateId = 1L,
        dayOfWeek = 1,
        taskName = "深蹲",
        taskType = "CHECKBOX",
        unit = null,
        targetValue = null,
        sortOrder = 0,
        description = null
    )

    private fun number(id: Long = 2L, target: Int = 20) = DailyTask(
        id = id,
        templateId = 1L,
        dayOfWeek = 1,
        taskName = "俯卧撑",
        taskType = "NUMBER",
        unit = "个",
        targetValue = target,
        sortOrder = 0,
        description = null
    )

    private fun timer(id: Long = 3L, target: Int = 60) = DailyTask(
        id = id,
        templateId = 1L,
        dayOfWeek = 1,
        taskName = "平板支撑",
        taskType = "TIMER",
        unit = "秒",
        targetValue = target,
        sortOrder = 0,
        description = null
    )

    @Test
    fun checkbox_createsCompletedRecord() {
        val record = CheckInLogic.buildRecord(
            task = checkbox(),
            taskId = 1L,
            date = "2024-06-03",
            existingRecord = null,
            value = null,
            isCompleted = true,
            nowMillis = 1000L
        )
        assertTrue(record.isCompleted)
        assertEquals(1000L, record.completedAt)
        assertEquals("2024-06-03", record.date)
    }

    @Test
    fun checkbox_togglesOffWhenExistingCompleted() {
        val existing = CheckInRecord(
            id = 5L,
            taskId = 1L,
            date = "2024-06-03",
            value = null,
            note = null,
            completedAt = 1L,
            isCompleted = true
        )
        val record = CheckInLogic.buildRecord(
            task = checkbox(),
            taskId = 1L,
            date = "2024-06-03",
            existingRecord = existing,
            value = null,
            isCompleted = null,
            nowMillis = 2000L
        )
        assertFalse(record.isCompleted)
        assertEquals(0L, record.completedAt)
        assertEquals(5L, record.id)
    }

    @Test
    fun number_incompleteBelowTarget() {
        val record = CheckInLogic.buildRecord(
            task = number(target = 20),
            taskId = 2L,
            date = "2024-06-03",
            existingRecord = null,
            value = 10,
            isCompleted = null,
            nowMillis = 3000L
        )
        assertEquals(10, record.value)
        assertFalse(record.isCompleted)
    }

    @Test
    fun number_completeAtOrAboveTarget() {
        val record = CheckInLogic.buildRecord(
            task = number(target = 20),
            taskId = 2L,
            date = "2024-06-03",
            existingRecord = null,
            value = 20,
            isCompleted = null,
            nowMillis = 3000L
        )
        assertTrue(record.isCompleted)
        assertEquals(3000L, record.completedAt)
    }

    @Test
    fun timer_incompleteBelowTarget() {
        val record = CheckInLogic.buildRecord(
            task = timer(target = 60),
            taskId = 3L,
            date = "2024-06-03",
            existingRecord = null,
            value = 30,
            isCompleted = null,
            nowMillis = 3000L
        )
        assertEquals(30, record.value)
        assertFalse(record.isCompleted)
        assertEquals(0L, record.completedAt)
    }

    @Test
    fun timer_completeAtOrAboveTarget() {
        val record = CheckInLogic.buildRecord(
            task = timer(target = 60),
            taskId = 3L,
            date = "2024-06-03",
            existingRecord = null,
            value = 60,
            isCompleted = null,
            nowMillis = 3000L
        )
        assertTrue(record.isCompleted)
        assertEquals(3000L, record.completedAt)
        assertEquals(60, record.value)
    }

    @Test
    fun timer_overTargetStillCompletes() {
        val record = CheckInLogic.buildRecord(
            task = timer(target = 60),
            taskId = 3L,
            date = "2024-06-03",
            existingRecord = null,
            value = 75,
            isCompleted = null,
            nowMillis = 4000L
        )
        assertTrue(record.isCompleted)
        assertEquals(75, record.value)
    }

    @Test
    fun photoPath_newPhotoApplied() {
        val record = CheckInLogic.buildRecord(
            task = checkbox(),
            taskId = 1L,
            date = "2024-06-03",
            existingRecord = null,
            value = null,
            isCompleted = true,
            nowMillis = 1000L,
            photoPath = "/data/checkin_photos/photo.jpg"
        )
        assertEquals("/data/checkin_photos/photo.jpg", record.photoPath)
    }

    @Test
    fun photoPath_preservedWhenNotProvided() {
        val existing = CheckInRecord(
            id = 5L,
            taskId = 1L,
            date = "2024-06-03",
            value = null,
            note = "今天状态不错",
            photoPath = "/data/checkin_photos/old.jpg",
            completedAt = 1L,
            isCompleted = true
        )
        val record = CheckInLogic.buildRecord(
            task = checkbox(),
            taskId = 1L,
            date = "2024-06-03",
            existingRecord = existing,
            value = null,
            isCompleted = null,
            nowMillis = 2000L
        )
        assertEquals("/data/checkin_photos/old.jpg", record.photoPath)
        assertEquals("今天状态不错", record.note)
    }

    @Test
    fun photoPath_replacedWhenProvided() {
        val existing = CheckInRecord(
            id = 5L,
            taskId = 1L,
            date = "2024-06-03",
            value = null,
            note = null,
            photoPath = "/data/checkin_photos/old.jpg",
            completedAt = 1L,
            isCompleted = true
        )
        val record = CheckInLogic.buildRecord(
            task = checkbox(),
            taskId = 1L,
            date = "2024-06-03",
            existingRecord = existing,
            value = null,
            isCompleted = null,
            nowMillis = 2000L,
            photoPath = "/data/checkin_photos/new.jpg"
        )
        assertEquals("/data/checkin_photos/new.jpg", record.photoPath)
    }
}
