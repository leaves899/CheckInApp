package com.checkin.app.ui.viewmodel

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private lateinit var viewModel: HomeViewModel
    private lateinit var templateRepository: TemplateRepository
    private lateinit var recordRepository: RecordRepository

    private val testDispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("UTC")
    // Fixed Monday 2024-06-03 10:00 UTC
    private val fixedInstant = Instant.parse("2024-06-03T10:00:00Z")
    private val clock: Clock = Clock.fixed(fixedInstant, zone)
    private val today = "2024-06-03"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        templateRepository = mockk(relaxed = true)
        recordRepository = mockk(relaxed = true)
        every { recordRepository.getRecordsByDate(any()) } returns flowOf(emptyList())
        every { templateRepository.getCurrentTemplate() } returns flowOf(null)
        viewModel = HomeViewModel(templateRepository, recordRepository, clock)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun greetingUsesInjectedClock() {
        val greeting = viewModel.generateGreeting(
            LocalDate.of(2024, 6, 3),
            LocalTime.of(10, 0)
        )
        assertTrue(greeting.contains("上午好") || greeting.contains("早上好"))
        assertTrue(greeting.contains("训练日"))
    }

    @Test
    fun sundayGreetingIsRestDay() {
        val greeting = viewModel.generateGreeting(
            LocalDate.of(2024, 6, 2),
            LocalTime.of(10, 0)
        )
        assertTrue(greeting.contains("休息日"))
    }

    @Test
    fun checkIn_checkbox_insertsCompletedRecord() = runTest {
        val task = DailyTask(
            id = 1L,
            templateId = 1L,
            dayOfWeek = 1,
            taskName = "深蹲",
            taskType = "CHECKBOX",
            unit = null,
            targetValue = null,
            sortOrder = 0,
            description = null
        )
        viewModel.seedTodayState(listOf(task), emptyMap())
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns null
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        viewModel.checkIn(1L, isCompleted = true)
        advanceUntilIdle()

        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 1L && it.isCompleted && it.date == today
            })
        }
    }

    @Test
    fun checkIn_number_belowTarget_notCompleted() = runTest {
        val task = DailyTask(
            id = 2L,
            templateId = 1L,
            dayOfWeek = 1,
            taskName = "俯卧撑",
            taskType = "NUMBER",
            unit = "个",
            targetValue = 20,
            sortOrder = 0,
            description = null
        )
        viewModel.seedTodayState(listOf(task), emptyMap())
        coEvery { recordRepository.getRecordByTaskAndDate(2L, today) } returns null
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        viewModel.checkIn(2L, value = 10)
        advanceUntilIdle()

        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 2L && it.value == 10 && !it.isCompleted
            })
        }
    }

    @Test
    fun checkIn_number_atTarget_completed() = runTest {
        val task = DailyTask(
            id = 2L,
            templateId = 1L,
            dayOfWeek = 1,
            taskName = "俯卧撑",
            taskType = "NUMBER",
            unit = "个",
            targetValue = 20,
            sortOrder = 0,
            description = null
        )
        viewModel.seedTodayState(listOf(task), emptyMap())
        coEvery { recordRepository.getRecordByTaskAndDate(2L, today) } returns null
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        viewModel.checkIn(2L, value = 20)
        advanceUntilIdle()

        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 2L && it.value == 20 && it.isCompleted
            })
        }
    }

    @Test
    fun completionRate_partial() = runTest {
        val tasks = listOf(
            DailyTask(
                id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "A",
                taskType = "CHECKBOX", unit = null, targetValue = null,
                sortOrder = 0, description = null, category = TaskCategory.STRENGTH
            ),
            DailyTask(
                id = 2L, templateId = 1L, dayOfWeek = 1, taskName = "B",
                taskType = "CHECKBOX", unit = null, targetValue = null,
                sortOrder = 1, description = null, category = TaskCategory.STRENGTH
            )
        )
        val records = mapOf(
            1L to CheckInRecord(
                id = 1L, taskId = 1L, date = today, value = null,
                note = null, completedAt = 1L, isCompleted = true
            )
        )
        viewModel.seedTodayState(tasks, records)
        assertEquals(0.5f, viewModel.completionRate.value, 0.001f)
        assertEquals(0.5f, viewModel.calculateStrengthProgress(), 0.001f)
    }

    @Test
    fun checkIn_updatesExistingRecord() = runTest {
        val task = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        viewModel.seedTodayState(listOf(task), emptyMap())
        val existing = CheckInRecord(
            id = 9L, taskId = 1L, date = today, value = null,
            note = null, completedAt = 1L, isCompleted = true
        )
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns existing
        coEvery { recordRepository.updateRecord(any()) } returns Unit

        viewModel.checkIn(1L)
        advanceUntilIdle()

        coVerify {
            recordRepository.updateRecord(match {
                it.id == 9L && !it.isCompleted
            })
        }
    }
}
