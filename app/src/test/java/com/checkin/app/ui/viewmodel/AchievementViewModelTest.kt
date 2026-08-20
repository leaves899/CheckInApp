package com.checkin.app.ui.viewmodel

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.TrainingGoal
import com.checkin.app.data.repository.GoalRepository
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.signal.DataGenerationSignal
import io.mockk.coEvery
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
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AchievementViewModelTest {

    private lateinit var viewModel: AchievementViewModel
    private lateinit var templateRepository: TemplateRepository
    private lateinit var recordRepository: RecordRepository
    private lateinit var goalRepository: GoalRepository
    private lateinit var dataGenerationSignal: DataGenerationSignal

    private val testDispatcher = StandardTestDispatcher()
    private val clock: Clock = Clock.fixed(Instant.parse("2026-08-15T10:00:00Z"), ZoneId.of("UTC"))

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        templateRepository = mockk(relaxed = true)
        recordRepository = mockk(relaxed = true)
        goalRepository = mockk(relaxed = true)
        dataGenerationSignal = DataGenerationSignal()
        viewModel = AchievementViewModel(templateRepository, recordRepository, goalRepository, dataGenerationSignal, clock)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads achievements with unlocked count`() = runTest {
        val task = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null, category = TaskCategory.OTHER
        )
        coEvery { templateRepository.getAllTasksOnce() } returns listOf(task)
        coEvery { recordRepository.getAllRecordsOnce() } returns listOf(
            CheckInRecord(
                id = 1L, taskId = 1L, date = "2026-08-10", value = null,
                note = null, completedAt = 1L, isCompleted = true
            )
        )
        coEvery { goalRepository.getAllGoalsOnce() } returns emptyList()

        advanceUntilIdle()

        assertTrue(viewModel.achievements.value.isNotEmpty())
        // 1 条完成记录 → first-checkin；该周仅周一为训练日且完成 → perfect-week
        assertEquals(2, viewModel.unlockedCount.value)
    }

    @Test
    fun `dataGenerationBump reloads achievements`() = runTest {
        coEvery { templateRepository.getAllTasksOnce() } returns emptyList()
        coEvery { recordRepository.getAllRecordsOnce() } returns emptyList()
        coEvery { goalRepository.getAllGoalsOnce() } returns emptyList()
        advanceUntilIdle()
        assertEquals(0, viewModel.unlockedCount.value)

        // 导入后出现一条完成记录
        coEvery { recordRepository.getAllRecordsOnce() } returns listOf(
            CheckInRecord(
                id = 1L, taskId = 1L, date = "2026-08-10", value = null,
                note = null, completedAt = 1L, isCompleted = true
            )
        )
        dataGenerationSignal.notifyDataChanged()
        advanceUntilIdle()

        assertEquals(1, viewModel.unlockedCount.value)
    }
}
