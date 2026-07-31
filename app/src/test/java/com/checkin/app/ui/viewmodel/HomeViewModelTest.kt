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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible

/**
 * HomeViewModel 单元测试
 * 测试主页打卡逻辑
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private lateinit var viewModel: HomeViewModel
    private lateinit var templateRepository: TemplateRepository
    private lateinit var recordRepository: RecordRepository

    private val testDispatcher = StandardTestDispatcher()

    private val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

    private val sampleTasks = listOf(
        DailyTask(
            id = 1L,
            templateId = 1L,
            dayOfWeek = 1,
            taskName = "深蹲",
            taskType = "CHECKBOX",
            unit = null,
            targetValue = null,
            sortOrder = 0,
            description = null
        ),
        DailyTask(
            id = 2L,
            templateId = 1L,
            dayOfWeek = 1,
            taskName = "俯卧撑",
            taskType = "NUMBER",
            unit = "个",
            targetValue = null,
            sortOrder = 1,
            description = null
        )
    )

    private val sampleRecords = listOf(
        CheckInRecord(
            id = 1L,
            taskId = 1L,
            date = today,
            value = null,
            note = null,
            completedAt = System.currentTimeMillis(),
            isCompleted = true
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        templateRepository = mockk(relaxed = true)
        recordRepository = mockk(relaxed = true)

        // Mock 默认返回空数据
        every { recordRepository.getRecordsByDate(any()) } returns flowOf(emptyList())

        viewModel = HomeViewModel(templateRepository, recordRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * 通过反射设置 ViewModel 的私有 _todayTasks 字段
     * 用于测试进度计算方法时注入测试数据
     */
    @Suppress("UNCHECKED_CAST")
    private fun setTodayTasks(tasks: List<DailyTask>) {
        val field = HomeViewModel::class.memberProperties.first { it.name == "_todayTasks" }
        field.isAccessible = true
        val stateFlow = field.get(viewModel) as MutableStateFlow<List<DailyTask>>
        stateFlow.value = tasks
    }

    /**
     * 通过反射设置 ViewModel 的私有 _todayRecords 字段
     * 用于测试进度计算方法时注入测试数据
     */
    @Suppress("UNCHECKED_CAST")
    private fun setTodayRecords(records: Map<Long, CheckInRecord>) {
        val field = HomeViewModel::class.memberProperties.first { it.name == "_todayRecords" }
        field.isAccessible = true
        val stateFlow = field.get(viewModel) as MutableStateFlow<Map<Long, CheckInRecord>>
        stateFlow.value = records
    }

    // ==================== 初始化测试 ====================

    @Test
    fun `init should load today data`() = runTest {
        // Given - setUp 中已经初始化

        // When
        advanceUntilIdle()

        // Then
        assertNotNull(viewModel.greeting.value)
        assertNotNull(viewModel.todayTasks.value)
        assertNotNull(viewModel.todayRecords.value)
    }

    @Test
    fun `init should generate greeting`() = runTest {
        // When
        advanceUntilIdle()

        // Then
        val greeting = viewModel.greeting.value
        assertNotNull(greeting)
        assertTrue(greeting.isNotEmpty())
    }

    // ==================== greeting 测试 ====================

    @Test
    fun `greeting should contain time-based greeting`() = runTest {
        // When
        advanceUntilIdle()

        // Then
        val greeting = viewModel.greeting.value
        val validGreetings = listOf("夜深了", "早上好", "上午好", "中午好", "下午好", "晚上好")
        assertTrue(validGreetings.any { greeting.contains(it) })
    }

    @Test
    fun `greeting should contain training day info`() = runTest {
        // When
        advanceUntilIdle()

        // Then
        val greeting = viewModel.greeting.value
        val dayOfWeek = LocalDate.now().dayOfWeek
        if (dayOfWeek != java.time.DayOfWeek.SUNDAY) {
            assertTrue(greeting.contains("训练日"))
        } else {
            assertTrue(greeting.contains("休息日"))
        }
    }

    // ==================== completionRate 测试 ====================

    @Test
    fun `completion rate should be zero when no tasks`() = runTest {
        // Given - 默认空任务列表

        // When
        advanceUntilIdle()

        // Then
        assertEquals(0f, viewModel.completionRate.value)
    }

    // ==================== checkIn 测试 ====================

    @Test
    fun `checkIn should create new record when no existing record`() = runTest {
        // Given - 使用具体值而非 any()，与 verify 块保持一致
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns null
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        // When
        viewModel.checkIn(1L, 10)
        advanceUntilIdle()

        // Then
        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 1L && it.value == 10 && it.isCompleted && it.date == today
            })
        }
    }

    @Test
    fun `checkIn should update existing record`() = runTest {
        // Given
        val existingRecord = CheckInRecord(
            id = 1L,
            taskId = 1L,
            date = today,
            value = 5,
            note = null,
            completedAt = System.currentTimeMillis() - 1000,
            isCompleted = true
        )
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns existingRecord
        coEvery { recordRepository.updateRecord(any()) } returns Unit

        // When - 不传 isCompleted，会 toggle 状态（true → false）
        viewModel.checkIn(1L, 10)
        advanceUntilIdle()

        // Then - toggle 后 isCompleted 应为 false
        coVerify {
            recordRepository.updateRecord(match {
                it.taskId == 1L && it.value == 10 && !it.isCompleted
            })
        }
    }

    @Test
    fun `checkIn should preserve existing value when no new value provided`() = runTest {
        // Given
        val existingRecord = CheckInRecord(
            id = 1L,
            taskId = 1L,
            date = today,
            value = 5,
            note = null,
            completedAt = System.currentTimeMillis() - 1000,
            isCompleted = true
        )
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns existingRecord
        coEvery { recordRepository.updateRecord(any()) } returns Unit

        // When
        viewModel.checkIn(1L)
        advanceUntilIdle()

        // Then
        coVerify {
            recordRepository.updateRecord(match {
                it.value == 5 // 保持原值
            })
        }
    }

    @Test
    fun `checkIn should set isCompleted to true`() = runTest {
        // Given - 使用具体值而非 any()，与 verify 块保持一致
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns null
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        // When
        viewModel.checkIn(1L)
        advanceUntilIdle()

        // Then
        coVerify {
            recordRepository.insertRecord(match { it.isCompleted })
        }
    }

    // ==================== calculateStrengthProgress 测试 ====================

    @Test
    fun `calculateStrengthProgress should return zero when no strength tasks`() = runTest {
        // Given - 默认空任务列表

        // When
        advanceUntilIdle()
        val progress = viewModel.calculateStrengthProgress()

        // Then
        assertEquals(0f, progress)
    }

    @Test
    fun `calculateStrengthProgress should return correct rate when partially completed`() = runTest {
        // Given - 设置力量训练任务和部分完成记录
        val strengthTasks = listOf(
            DailyTask(id = 10L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
                taskType = "CHECKBOX", unit = null, targetValue = null, sortOrder = 0, description = null,
                category = TaskCategory.STRENGTH),
            DailyTask(id = 11L, templateId = 1L, dayOfWeek = 1, taskName = "俯卧撑",
                taskType = "CHECKBOX", unit = null, targetValue = null, sortOrder = 1, description = null,
                category = TaskCategory.STRENGTH),
            DailyTask(id = 12L, templateId = 1L, dayOfWeek = 1, taskName = "腿部训练",
                taskType = "CHECKBOX", unit = null, targetValue = null, sortOrder = 2, description = null,
                category = TaskCategory.STRENGTH)
        )
        // 只完成 2/3 个任务
        val records = mapOf(
            10L to CheckInRecord(id = 1L, taskId = 10L, date = today, value = null,
                note = null, completedAt = System.currentTimeMillis(), isCompleted = true),
            11L to CheckInRecord(id = 2L, taskId = 11L, date = today, value = null,
                note = null, completedAt = System.currentTimeMillis(), isCompleted = true)
        )
        setTodayTasks(strengthTasks)
        setTodayRecords(records)

        // When
        advanceUntilIdle()
        val progress = viewModel.calculateStrengthProgress()

        // Then - 2/3 完成
        assertEquals(2f / 3f, progress, 0.001f)
    }

    @Test
    fun `calculateStrengthProgress should return one when all completed`() = runTest {
        // Given - 所有力量任务全部完成
        val strengthTasks = listOf(
            DailyTask(id = 20L, templateId = 1L, dayOfWeek = 1, taskName = "力量训练",
                taskType = "CHECKBOX", unit = null, targetValue = null, sortOrder = 0, description = null,
                category = TaskCategory.STRENGTH)
        )
        val records = mapOf(
            20L to CheckInRecord(id = 1L, taskId = 20L, date = today, value = null,
                note = null, completedAt = System.currentTimeMillis(), isCompleted = true)
        )
        setTodayTasks(strengthTasks)
        setTodayRecords(records)

        // When
        advanceUntilIdle()
        val progress = viewModel.calculateStrengthProgress()

        // Then - 全部完成
        assertEquals(1f, progress)
    }

    // ==================== calculateRunProgress 测试 ====================

    @Test
    fun `calculateRunProgress should return zero when no run tasks`() = runTest {
        // Given - 默认空任务列表

        // When
        advanceUntilIdle()
        val progress = viewModel.calculateRunProgress()

        // Then
        assertEquals(0f, progress)
    }

    @Test
    fun `calculateRunProgress should return correct rate when partially completed`() = runTest {
        // Given - 设置跑步任务和部分完成记录
        val runTasks = listOf(
            DailyTask(id = 30L, templateId = 1L, dayOfWeek = 1, taskName = "跑步5公里",
                taskType = "NUMBER", unit = "公里", targetValue = 5, sortOrder = 0, description = null,
                category = TaskCategory.RUNNING),
            DailyTask(id = 31L, templateId = 1L, dayOfWeek = 1, taskName = "慢跑热身",
                taskType = "CHECKBOX", unit = null, targetValue = null, sortOrder = 1, description = null,
                category = TaskCategory.RUNNING)
        )
        // 只完成 1/2 个任务
        val records = mapOf(
            30L to CheckInRecord(id = 1L, taskId = 30L, date = today, value = 5,
                note = null, completedAt = System.currentTimeMillis(), isCompleted = true)
        )
        setTodayTasks(runTasks)
        setTodayRecords(records)

        // When
        advanceUntilIdle()
        val progress = viewModel.calculateRunProgress()

        // Then - 1/2 完成
        assertEquals(0.5f, progress, 0.001f)
    }

    // ==================== calculateAbsProgress 测试 ====================

    @Test
    fun `calculateAbsProgress should return zero when no abs tasks`() = runTest {
        // Given - 默认空任务列表

        // When
        advanceUntilIdle()
        val progress = viewModel.calculateAbsProgress()

        // Then
        assertEquals(0f, progress)
    }

    @Test
    fun `calculateAbsProgress should return correct rate when partially completed`() = runTest {
        // Given - 设置腹肌训练任务和部分完成记录
        val absTasks = listOf(
            DailyTask(id = 40L, templateId = 1L, dayOfWeek = 1, taskName = "腹肌撕裂",
                taskType = "CHECKBOX", unit = null, targetValue = null, sortOrder = 0, description = null,
                category = TaskCategory.CORE),
            DailyTask(id = 41L, templateId = 1L, dayOfWeek = 1, taskName = "核心训练",
                taskType = "CHECKBOX", unit = null, targetValue = null, sortOrder = 1, description = null,
                category = TaskCategory.CORE),
            DailyTask(id = 42L, templateId = 1L, dayOfWeek = 1, taskName = "平板支撑",
                taskType = "NUMBER", unit = "秒", targetValue = 60, sortOrder = 2, description = null,
                category = TaskCategory.CORE)
        )
        // 只完成 1/3 个任务
        val records = mapOf(
            40L to CheckInRecord(id = 1L, taskId = 40L, date = today, value = null,
                note = null, completedAt = System.currentTimeMillis(), isCompleted = true)
        )
        setTodayTasks(absTasks)
        setTodayRecords(records)

        // When
        advanceUntilIdle()
        val progress = viewModel.calculateAbsProgress()

        // Then - 1/3 完成
        assertEquals(1f / 3f, progress, 0.001f)
    }
}
