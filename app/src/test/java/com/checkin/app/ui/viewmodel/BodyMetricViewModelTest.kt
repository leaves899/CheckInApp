package com.checkin.app.ui.viewmodel

import com.checkin.app.data.model.BodyMetric
import com.checkin.app.data.repository.BodyMetricRepository
import com.checkin.app.domain.signal.DataGenerationSignal
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BodyMetricViewModelTest {

    private lateinit var viewModel: BodyMetricViewModel
    private lateinit var repository: BodyMetricRepository
    private lateinit var dataGenerationSignal: DataGenerationSignal

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        dataGenerationSignal = DataGenerationSignal()
        every { repository.getAllMetrics() } returns flowOf(emptyList())
        viewModel = BodyMetricViewModel(repository, dataGenerationSignal)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads metrics on init`() = runTest {
        val metric = BodyMetric(id = 1L, date = "2026-08-15", weightKg = 70f, bodyFatPercent = 18f)
        every { repository.getAllMetrics() } returns flowOf(listOf(metric))

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(1, viewModel.metrics.value.size)
        assertEquals(70f, viewModel.metrics.value.single().weightKg!!, 0.01f)
    }

    @Test
    fun `addOrUpdate upserts valid metric`() = runTest {
        coEvery { repository.upsert(any()) } returns Unit

        val ok = viewModel.addOrUpdate("2026-08-15", 70.5f, 18f)
        advanceUntilIdle()

        assertTrue(ok)
        coVerify {
            repository.upsert(match {
                it.date == "2026-08-15" && it.weightKg == 70.5f && it.bodyFatPercent == 18f
            })
        }
    }

    @Test
    fun `addOrUpdate rejects empty values`() = runTest {
        val ok = viewModel.addOrUpdate("2026-08-15", null, null)

        assertFalse(ok)
        assertEquals("请输入体重或体脂率", viewModel.error.value)
        coVerify(exactly = 0) { repository.upsert(any()) }
    }

    @Test
    fun `addOrUpdate rejects out-of-range weight`() = runTest {
        val ok = viewModel.addOrUpdate("2026-08-15", 500f, null)

        assertFalse(ok)
        assertTrue(viewModel.error.value!!.contains("体重"))
    }

    @Test
    fun `delete removes metric`() = runTest {
        val metric = BodyMetric(id = 1L, date = "2026-08-15", weightKg = 70f, bodyFatPercent = null)
        coEvery { repository.delete(any()) } returns Unit

        viewModel.delete(metric)
        advanceUntilIdle()

        coVerify { repository.delete(metric) }
    }
}
