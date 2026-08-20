package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.BodyMetricDao
import com.checkin.app.data.model.BodyMetric
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BodyMetricRepositoryTest {

    private val dao = mockk<BodyMetricDao>(relaxed = true)
    private val repository = BodyMetricRepository(dao)

    private fun metric(date: String, weight: Float? = 70f) =
        BodyMetric(id = 0L, date = date, weightKg = weight, bodyFatPercent = null)

    @Test
    fun `getByDate delegates`() = runTest {
        coEvery { dao.getByDate("2026-08-15") } returns metric("2026-08-15")

        assertEquals(70f, repository.getByDate("2026-08-15")!!.weightKg!!, 0.01f)
    }

    @Test
    fun `upsert inserts when no existing record`() = runTest {
        coEvery { dao.getByDate("2026-08-15") } returns null
        coEvery { dao.insert(any()) } returns 1L

        repository.upsert(metric("2026-08-15"))

        coVerify { dao.insert(any()) }
        coVerify(exactly = 0) { dao.update(any()) }
    }

    @Test
    fun `upsert updates when record exists`() = runTest {
        val existing = metric("2026-08-15").copy(id = 5L, weightKg = 68f)
        coEvery { dao.getByDate("2026-08-15") } returns existing

        repository.upsert(metric("2026-08-15", weight = 70f))

        coVerify { dao.update(match { it.id == 5L && it.weightKg == 70f }) }
        coVerify(exactly = 0) { dao.insert(any()) }
    }

    @Test
    fun `upsert preserves an existing field when only the other field is supplied`() = runTest {
        val existing = metric("2026-08-15").copy(
            id = 5L,
            weightKg = 68f,
            bodyFatPercent = 20f
        )
        coEvery { dao.getByDate("2026-08-15") } returns existing

        repository.upsert(
            BodyMetric(date = "2026-08-15", weightKg = null, bodyFatPercent = 18f)
        )

        coVerify {
            dao.update(match {
                it.id == 5L && it.weightKg == 68f && it.bodyFatPercent == 18f
            })
        }
    }

    @Test
    fun `getAllMetricsOnce delegates`() = runTest {
        coEvery { dao.getAllMetricsOnce() } returns listOf(metric("2026-08-15"))

        assertEquals(1, repository.getAllMetricsOnce().size)
    }
}
