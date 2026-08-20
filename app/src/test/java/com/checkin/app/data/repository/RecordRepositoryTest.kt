package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.CheckInRecordDao
import com.checkin.app.data.model.CheckInRecord
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordRepositoryTest {

    private val dao = mockk<CheckInRecordDao>(relaxed = true)
    private val repository = RecordRepository(dao)

    private fun record(id: Long, taskId: Long, date: String) = CheckInRecord(
        id = id, taskId = taskId, date = date, value = null,
        note = null, completedAt = 1L, isCompleted = true
    )

    @Test
    fun `getRecordsByDate delegates to dao`() = runTest {
        val records = listOf(record(1L, 1L, "2026-08-15"))
        coEvery { dao.getRecordsByDate("2026-08-15") } returns flowOf(records)

        val result = repository.getRecordsByDate("2026-08-15").first()

        assertEquals(1, result.size)
        coVerify { dao.getRecordsByDate("2026-08-15") }
    }

    @Test
    fun `getRecordsByDateRange delegates with range`() = runTest {
        coEvery { dao.getRecordsByDateRange("2026-08-01", "2026-08-31") } returns flowOf(emptyList())

        val result = repository.getRecordsByDateRange("2026-08-01", "2026-08-31").first()

        assertTrue(result.isEmpty())
        coVerify { dao.getRecordsByDateRange("2026-08-01", "2026-08-31") }
    }

    @Test
    fun `getRecordByTaskAndDate returns null when absent`() = runTest {
        coEvery { dao.getRecordByTaskAndDate(1L, "2026-08-15") } returns null

        assertNull(repository.getRecordByTaskAndDate(1L, "2026-08-15"))
    }

    @Test
    fun `insertRecord returns dao id`() = runTest {
        coEvery { dao.insert(any()) } returns 42L

        val id = repository.insertRecord(record(0L, 1L, "2026-08-15"))

        assertEquals(42L, id)
    }
}
