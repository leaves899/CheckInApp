package com.checkin.app.ui.viewmodel

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.repository.BodyMetricRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Statistics screen is read-once from repositories; it must reload when the
 * app-wide data-generation signal bumps (e.g. after a backup import).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModelTest {

    private lateinit var viewModel: StatisticsViewModel
    private lateinit var templateRepository: TemplateRepository
    private lateinit var recordRepository: RecordRepository
    private lateinit var goalRepository: GoalRepository
    private lateinit var bodyMetricRepository: BodyMetricRepository
    private lateinit var dataGenerationSignal: DataGenerationSignal

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        templateRepository = mockk(relaxed = true)
        recordRepository = mockk(relaxed = true)
        goalRepository = mockk(relaxed = true)
        bodyMetricRepository = mockk(relaxed = true)
        dataGenerationSignal = DataGenerationSignal()
        viewModel = StatisticsViewModel(recordRepository, templateRepository, goalRepository, bodyMetricRepository, dataGenerationSignal)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun template(id: Long = 1L, name: String = "T") = PlanTemplate(
        id = id, name = name, description = "", markdownContent = "# $name",
        createdAt = 1L, isActive = true
    )

    private fun mondayTask(id: Long = 1L, taskName: String = "深蹲") = DailyTask(
        id = id, templateId = 1L, dayOfWeek = 1, taskName = taskName,
        taskType = "CHECKBOX", unit = null, targetValue = null,
        sortOrder = 0, description = null
    )

    @Test
    fun loadsStatisticsOnInit() = runTest {
        coEvery { templateRepository.getActiveTemplatesOnce() } returns listOf(template())
        coEvery { templateRepository.getTasksByTemplateOnce(1L) } returns emptyList()
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())

        advanceUntilIdle()

        coVerify(exactly = 1) { templateRepository.getActiveTemplatesOnce() }
        assertEquals(0f, viewModel.weeklyCompletionRate.value, 0.001f)
    }

    @Test
    fun noActiveTemplate_clearsStatistics() = runTest {
        coEvery { templateRepository.getActiveTemplatesOnce() } returns emptyList()

        advanceUntilIdle()

        assertEquals(0, viewModel.streakDays.value)
        assertEquals(0, viewModel.getDailyCompletionData().size)
    }

    @Test
    fun dataGenerationBump_reloadsStatistics() = runTest {
        coEvery { templateRepository.getActiveTemplatesOnce() } returns listOf(template())
        coEvery { templateRepository.getTasksByTemplateOnce(1L) } returns emptyList()
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())
        advanceUntilIdle()
        coVerify(exactly = 1) { templateRepository.getActiveTemplatesOnce() }

        dataGenerationSignal.notifyDataChanged()
        advanceUntilIdle()
        dataGenerationSignal.notifyDataChanged()
        advanceUntilIdle()

        coVerify(exactly = 3) { templateRepository.getActiveTemplatesOnce() }
    }






    @Test
    fun shareCardText_fillsAfterLoad() = runTest {
        coEvery { templateRepository.getActiveTemplatesOnce() } returns listOf(template())
        coEvery { templateRepository.getTasksByTemplateOnce(1L) } returns emptyList()
        coEvery { goalRepository.getAllGoalsOnce() } returns emptyList()
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())

        advanceUntilIdle()

        assertTrue(viewModel.shareCardText.value != null)
        assertTrue(viewModel.shareCardText.value!!.contains("CheckInApp 打卡分享"))
        assertTrue(viewModel.shareCardText.value!!.contains("累计完成 0 次"))
    }

    @Test
    fun review_fillsMonthlyAndYearly() = runTest {
        coEvery { templateRepository.getActiveTemplatesOnce() } returns listOf(template())
        coEvery { templateRepository.getTasksByTemplateOnce(1L) } returns emptyList()
        coEvery { goalRepository.getAllGoalsOnce() } returns emptyList()
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())

        advanceUntilIdle()

        assertTrue(viewModel.monthlyReview.value != null)
        assertTrue(viewModel.yearlyReview.value != null)
        assertEquals(0, viewModel.monthlyReview.value!!.totalCheckIns)
        assertTrue(viewModel.monthlyReview.value!!.message.contains("月"))
    }

    @Test
    fun comparison_fillsWeeklyAndMonthly() = runTest {
        coEvery { templateRepository.getActiveTemplatesOnce() } returns listOf(template())
        coEvery { templateRepository.getTasksByTemplateOnce(1L) } returns emptyList()
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())

        advanceUntilIdle()

        // 有模板但无任务/记录 → 对比存在且为 0
        assertTrue(viewModel.weeklyComparison.value != null)
        assertTrue(viewModel.monthlyComparison.value != null)
        assertEquals(0f, viewModel.weeklyComparison.value!!.currentRate, 0.001f)
    }

    @Test
    fun heatmap_fillsRecentDaysCompletion() = runTest {
        val today = LocalDate.now()
        // 今天对应星期的任务（周一=1 等）
        val dow = today.dayOfWeek.value
        val t = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = dow, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        coEvery { templateRepository.getActiveTemplatesOnce() } returns listOf(template())
        coEvery { templateRepository.getTasksByTemplateOnce(1L) } returns listOf(t)
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())

        advanceUntilIdle()

        // 84 天热力图
        assertEquals(84, viewModel.heatmapDays.value.size)
        assertEquals(today, viewModel.heatmapDays.value.last().date)
        assertTrue(viewModel.heatmapDays.value.any { it.isTrainingDay })
    }

    @Test
    fun multiTemplate_statisticsCoverAllActiveTemplates() = runTest {
        val templateB = PlanTemplate(
            id = 2L, name = "B", description = "", markdownContent = "# B",
            createdAt = 2L, isActive = true
        )
        val taskB = DailyTask(
            id = 2L, templateId = 2L, dayOfWeek = 1, taskName = "B任务",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        coEvery { templateRepository.getActiveTemplatesOnce() } returns listOf(template(), templateB)
        coEvery { templateRepository.getTasksByTemplateOnce(1L) } returns listOf(mondayTask())
        coEvery { templateRepository.getTasksByTemplateOnce(2L) } returns listOf(taskB)
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())

        advanceUntilIdle()

        // 两个模板的任务都进入统计（本周一 2 个任务，0 完成）
        assertEquals(1, viewModel.getDailyCompletionData().size)
        assertEquals(0f, viewModel.weeklyCompletionRate.value, 0.001f)
    }

    @Test
    fun bumpAfterImport_reflectsNewRepositoryState() = runTest {
        val today = LocalDate.now()
        // This week's Monday: the day the CHECKBOX task runs.
        val monday = today.minusDays(today.dayOfWeek.value - 1L)
        coEvery { templateRepository.getActiveTemplatesOnce() } returns listOf(template())
        coEvery { templateRepository.getTasksByTemplateOnce(1L) } returns listOf(mondayTask())
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())
        advanceUntilIdle()
        assertEquals(0f, viewModel.weeklyCompletionRate.value, 0.001f)

        // Import brought a completed record for the Monday task.
        val record = CheckInRecord(
            id = 9L, taskId = 1L, date = monday.toString(), value = null,
            note = null, completedAt = 1L, isCompleted = true
        )
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(listOf(record))
        dataGenerationSignal.notifyDataChanged()
        advanceUntilIdle()

        assertEquals(1f, viewModel.weeklyCompletionRate.value, 0.001f)
        assertEquals(1, viewModel.getDailyCompletionData().size)
        assertEquals(1, viewModel.streakDays.value)
    }
}
