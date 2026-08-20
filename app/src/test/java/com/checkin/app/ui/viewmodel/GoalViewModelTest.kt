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
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class GoalViewModelTest {

    private lateinit var viewModel: GoalViewModel
    private lateinit var goalRepository: GoalRepository
    private lateinit var recordRepository: RecordRepository
    private lateinit var templateRepository: TemplateRepository
    private lateinit var dataGenerationSignal: DataGenerationSignal

    private val testDispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("UTC")
    private val clock: Clock = Clock.fixed(Instant.parse("2026-08-15T10:00:00Z"), zone)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        goalRepository = mockk(relaxed = true)
        recordRepository = mockk(relaxed = true)
        templateRepository = mockk(relaxed = true)
        dataGenerationSignal = DataGenerationSignal()
        viewModel = GoalViewModel(goalRepository, recordRepository, templateRepository, dataGenerationSignal, clock)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun goal(id: Long = 1L, target: Int = 100) = TrainingGoal(
        id = id, title = "跑步累计",
        category = TaskCategory.RUNNING, targetValue = target, unit = "km",
        startDate = "2026-08-01", deadline = null, createdAt = 1L
    )

    private fun runningTask(id: Long) = DailyTask(
        id = id, templateId = 1L, dayOfWeek = 1, taskName = "跑步",
        taskType = "NUMBER", unit = "km", targetValue = 5,
        sortOrder = 0, description = null, category = TaskCategory.RUNNING
    )

    @Test
    fun loadsGoalsWithProgressOnInit() = runTest {
        coEvery { goalRepository.getAllGoalsOnce() } returns listOf(goal())
        coEvery { templateRepository.getAllTasksOnce() } returns listOf(runningTask(1L))
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(
            listOf(
                CheckInRecord(
                    id = 1L, taskId = 1L, date = "2026-08-05", value = 40,
                    note = null, completedAt = 1L, isCompleted = true
                )
            )
        )

        advanceUntilIdle()

        assertEquals(1, viewModel.goals.value.size)
        val item = viewModel.goals.value.single()
        assertEquals(40, item.currentValue)
        assertEquals(0.4f, item.progress, 0.001f)
        assertFalse(item.achieved)
    }

    @Test
    fun emptyGoals_loadsEmptyList() = runTest {
        coEvery { goalRepository.getAllGoalsOnce() } returns emptyList()

        advanceUntilIdle()

        assertTrue(viewModel.goals.value.isEmpty())
    }

    @Test
    fun addGoal_validInputInsertsAndRefreshes() = runTest {
        coEvery { goalRepository.insertGoal(any()) } returns 1L

        val ok = viewModel.addGoal("核心 100 次", TaskCategory.CORE, 100, "次", null)
        advanceUntilIdle()

        assertTrue(ok)
        coVerify { goalRepository.insertGoal(match { it.title == "核心 100 次" && it.targetValue == 100 }) }
    }

    @Test
    fun addGoal_blankTitleRejected() = runTest {
        val ok = viewModel.addGoal("   ", TaskCategory.CORE, 100, null, null)

        assertFalse(ok)
        assertEquals("请输入目标名称", viewModel.error.value)
        coVerify(exactly = 0) { goalRepository.insertGoal(any()) }
    }

    @Test
    fun addGoal_nonPositiveTargetRejected() = runTest {
        val ok = viewModel.addGoal("目标", TaskCategory.CORE, 0, null, null)

        assertFalse(ok)
        assertEquals("目标值必须大于0", viewModel.error.value)
        coVerify(exactly = 0) { goalRepository.insertGoal(any()) }
    }

    @Test
    fun deleteGoal_deletesAndRefreshes() = runTest {
        coEvery { goalRepository.getAllGoalsOnce() } returns emptyList()
        advanceUntilIdle()

        viewModel.deleteGoal(goal())
        advanceUntilIdle()

        coVerify { goalRepository.deleteGoal(any()) }
    }

    @Test
    fun toggleAchieved_flipsFlag() = runTest {
        viewModel.toggleAchieved(goal())
        advanceUntilIdle()

        coVerify { goalRepository.updateGoal(match { it.isAchieved }) }
    }
}