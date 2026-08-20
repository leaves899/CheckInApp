package com.checkin.app.ui.viewmodel

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.prefs.CycleRepository
import com.checkin.app.data.prefs.RotationRepository
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.signal.DataGenerationSignal
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
    private lateinit var cycleRepository: CycleRepository
    private lateinit var rotationRepository: RotationRepository
    private lateinit var dataGenerationSignal: DataGenerationSignal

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
        cycleRepository = mockk(relaxed = true)
        rotationRepository = mockk(relaxed = true)
        dataGenerationSignal = DataGenerationSignal()
        every { recordRepository.getRecordsByDate(any()) } returns flowOf(emptyList())
        every { recordRepository.getRecordsByDateRange(any(), any()) } returns flowOf(emptyList())
        every { templateRepository.getActiveTemplates() } returns flowOf(emptyList())
        every { templateRepository.getTasksByTemplate(any()) } returns flowOf(emptyList())
        every { cycleRepository.config } returns flowOf("")
        every { cycleRepository.startDate } returns flowOf(null)
        every { rotationRepository.config } returns flowOf("")
        viewModel = HomeViewModel(templateRepository, recordRepository, dataGenerationSignal, cycleRepository, rotationRepository, clock)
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

    @Test
    fun dataGenerationBump_reloadsTodayDataFromRepository() = runTest {
        val template = PlanTemplate(
            id = 1L, name = "T", description = "", markdownContent = "# T",
            createdAt = 1L, isActive = true
        )
        val taskA = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        val taskB = taskA.copy(id = 2L, taskName = "导入后任务")

        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(template))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(taskA))
        advanceUntilIdle()
        assertEquals(listOf("深蹲"), viewModel.todayTasks.value.map { it.taskName })

        // Simulate an import that replaced the backing data: the repository now
        // returns different rows, but the already-running flow collection still
        // holds the old snapshot until the signal forces a re-read.
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(taskB))
        assertEquals(listOf("深蹲"), viewModel.todayTasks.value.map { it.taskName })

        dataGenerationSignal.notifyDataChanged()
        advanceUntilIdle()

        assertEquals(listOf("导入后任务"), viewModel.todayTasks.value.map { it.taskName })
    }

    @Test
    fun dataGenerationBump_reSubscribesRepositoryFlows() = runTest {
        val template = PlanTemplate(
            id = 1L, name = "T", description = "", markdownContent = "# T",
            createdAt = 1L, isActive = true
        )
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(template))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(emptyList())
        advanceUntilIdle()

        dataGenerationSignal.notifyDataChanged()
        advanceUntilIdle()
        dataGenerationSignal.notifyDataChanged()
        advanceUntilIdle()

        // The home flow is subscribed once initially and once per bump. Insight
        // refreshes also read the active templates, so only the lower bound is
        // stable for this repository call.
        verify(atLeast = 3) { templateRepository.getActiveTemplates() }
        verify(exactly = 3) { templateRepository.getTasksByTemplateAndDay(1L, 1) }
    }

    @Test
    fun loadMakeUpDay_fillsTasksAndRecordsForSelectedDate() = runTest {
        val past = LocalDate.of(2024, 5, 27) // 周一
        val template = PlanTemplate(
            id = 1L, name = "T", description = "", markdownContent = "# T",
            createdAt = 1L, isActive = true
        )
        val task = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        val existing = CheckInRecord(
            id = 5L, taskId = 1L, date = past.toString(), value = null,
            note = null, completedAt = 1L, isCompleted = true
        )
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(template))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(task))
        every { recordRepository.getRecordsByDate(past.toString()) } returns flowOf(listOf(existing))

        viewModel.loadMakeUpDay(past)
        advanceUntilIdle()

        assertEquals(listOf(task), viewModel.makeUpTasks.value)
        assertEquals(existing, viewModel.makeUpRecords.value[1L])
    }

    @Test
    fun checkInForDate_insertsRecordForPastDate() = runTest {
        val past = LocalDate.of(2024, 5, 27) // 周一
        val template = PlanTemplate(
            id = 1L, name = "T", description = "", markdownContent = "# T",
            createdAt = 1L, isActive = true
        )
        val task = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(template))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(task))
        every { recordRepository.getRecordsByDate(past.toString()) } returns flowOf(emptyList())
        coEvery { recordRepository.getRecordByTaskAndDate(1L, past.toString()) } returns null
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        viewModel.loadMakeUpDay(past)
        advanceUntilIdle()
        viewModel.checkInForDate(1L, past, isCompleted = true)
        advanceUntilIdle()

        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 1L && it.isCompleted && it.date == past.toString()
            })
        }
        // 乐观更新：对话框立即反映勾选状态
        assertTrue(viewModel.makeUpRecords.value[1L]?.isCompleted == true)
    }

    @Test
    fun checkInForDate_updatesExistingRecordForPastDate() = runTest {
        val past = LocalDate.of(2024, 5, 27)
        val template = PlanTemplate(
            id = 1L, name = "T", description = "", markdownContent = "# T",
            createdAt = 1L, isActive = true
        )
        val task = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(template))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(task))
        every { recordRepository.getRecordsByDate(past.toString()) } returns flowOf(emptyList())
        val existing = CheckInRecord(
            id = 9L, taskId = 1L, date = past.toString(), value = null,
            note = null, completedAt = 1L, isCompleted = true
        )
        coEvery { recordRepository.getRecordByTaskAndDate(1L, past.toString()) } returns existing
        coEvery { recordRepository.updateRecord(any()) } returns Unit

        viewModel.loadMakeUpDay(past)
        advanceUntilIdle()
        viewModel.checkInForDate(1L, past)
        advanceUntilIdle()

        coVerify {
            recordRepository.updateRecord(match {
                it.id == 9L && !it.isCompleted
            })
        }
    }

    @Test
    fun clearMakeUpState_resetsMakeUpData() = runTest {
        val past = LocalDate.of(2024, 5, 27)
        every { templateRepository.getActiveTemplates() } returns flowOf(emptyList())
        every { recordRepository.getRecordsByDate(any()) } returns flowOf(emptyList())

        viewModel.loadMakeUpDay(past)
        advanceUntilIdle()
        viewModel.clearMakeUpState()

        assertTrue(viewModel.makeUpTasks.value.isEmpty())
        assertTrue(viewModel.makeUpRecords.value.isEmpty())
    }

    @Test
    fun updateRecordNote_createsRecordWhenNoRecordExists() = runTest {
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns null
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        viewModel.updateRecordNote(1L, "今天状态不错")
        advanceUntilIdle()

        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 1L && it.note == "今天状态不错" && !it.isCompleted && it.date == today
            })
        }
    }

    @Test
    fun updateRecordNote_updatesExistingRecord() = runTest {
        val existing = CheckInRecord(
            id = 9L, taskId = 1L, date = today, value = null,
            note = "旧备注", completedAt = 1L, isCompleted = true
        )
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns existing
        coEvery { recordRepository.updateRecord(any()) } returns Unit

        viewModel.updateRecordNote(1L, "新备注")
        advanceUntilIdle()

        coVerify {
            recordRepository.updateRecord(match {
                it.id == 9L && it.note == "新备注"
            })
        }
    }


    @Test
    fun completeAllToday_insertsRecordsForAllUnfinishedTasks() = runTest {
        val tasks = listOf(
            DailyTask(
                id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
                taskType = "CHECKBOX", unit = null, targetValue = null,
                sortOrder = 0, description = null
            ),
            DailyTask(
                id = 2L, templateId = 1L, dayOfWeek = 1, taskName = "俯卧撑",
                taskType = "NUMBER", unit = "个", targetValue = 20,
                sortOrder = 1, description = null
            )
        )
        // 先让 init 的 flow 收集链跑完，避免后续 mock 空数据覆盖状态
        advanceUntilIdle()
        viewModel.seedTodayState(tasks, emptyMap())
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        viewModel.completeAllToday()
        advanceUntilIdle()

        coVerify(exactly = 2) { recordRepository.insertRecord(any()) }
        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 1L && it.isCompleted && it.date == today
            })
        }
        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 2L && it.value == 20 && it.isCompleted
            })
        }
        // 乐观更新完成率
        assertEquals(1f, viewModel.completionRate.value, 0.001f)
    }

    @Test
    fun completeAllToday_skipsAlreadyCompletedTasks() = runTest {
        val task = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        val completed = CheckInRecord(
            id = 5L, taskId = 1L, date = today, value = null,
            note = null, completedAt = 1L, isCompleted = true
        )
        advanceUntilIdle()
        viewModel.seedTodayState(listOf(task), mapOf(1L to completed))

        viewModel.completeAllToday()
        advanceUntilIdle()

        coVerify(exactly = 0) { recordRepository.insertRecord(any()) }
        coVerify(exactly = 0) { recordRepository.updateRecord(any()) }
        assertEquals(1f, viewModel.completionRate.value, 0.001f)
    }

    @Test
    fun completeAllToday_updatesExistingIncompleteNumericRecord() = runTest {
        val task = DailyTask(
            id = 2L, templateId = 1L, dayOfWeek = 1, taskName = "俯卧撑",
            taskType = "NUMBER", unit = "个", targetValue = 20,
            sortOrder = 0, description = null
        )
        val existing = CheckInRecord(
            id = 9L, taskId = 2L, date = today, value = 5,
            note = null, completedAt = 0L, isCompleted = false
        )
        advanceUntilIdle()
        viewModel.seedTodayState(listOf(task), mapOf(2L to existing))

        viewModel.completeAllToday()
        advanceUntilIdle()

        coVerify {
            recordRepository.updateRecord(match {
                it.id == 9L && it.value == 20 && it.isCompleted
            })
        }
        coVerify(exactly = 0) { recordRepository.insertRecord(any()) }
    }

    @Test
    fun batchMakeUpForRange_completesTasksAcrossDays() = runTest {
        val template = PlanTemplate(
            id = 1L, name = "T", description = "", markdownContent = "# T",
            createdAt = 1L, isActive = true
        )
        val mondayTask = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "周一深蹲",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        val saturdayTask = DailyTask(
            id = 2L, templateId = 1L, dayOfWeek = 6, taskName = "周六跑步",
            taskType = "NUMBER", unit = "km", targetValue = 5,
            sortOrder = 0, description = null
        )
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(template))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(mondayTask))
        // 周日（6/2，dayOfWeek=7）无任务 → 跳过
        every { templateRepository.getTasksByTemplateAndDay(1L, 7) } returns flowOf(emptyList())
        every { templateRepository.getTasksByTemplateAndDay(1L, 6) } returns flowOf(listOf(saturdayTask))
        every { recordRepository.getRecordsByDate(any()) } returns flowOf(emptyList())
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        viewModel.batchMakeUpForRange(3) // 6/3 周一、6/2 周日、6/1 周六
        advanceUntilIdle()

        coVerify(exactly = 2) { recordRepository.insertRecord(any()) }
        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 1L && it.date == "2024-06-03" && it.isCompleted
            })
        }
        coVerify {
            recordRepository.insertRecord(match {
                it.taskId == 2L && it.date == "2024-06-01" && it.value == 5 && it.isCompleted
            })
        }
        assertEquals(2, viewModel.lastBatchCount.value)
    }


    @Test
    fun multiTemplate_todayTasksMergedAcrossActiveTemplates() = runTest {
        val templateA = PlanTemplate(
            id = 1L, name = "A", description = "", markdownContent = "# A",
            createdAt = 1L, isActive = true
        )
        val templateB = PlanTemplate(
            id = 2L, name = "B", description = "", markdownContent = "# B",
            createdAt = 2L, isActive = true
        )
        val taskA = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "A任务",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        val taskB = DailyTask(
            id = 2L, templateId = 2L, dayOfWeek = 1, taskName = "B任务",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(templateA, templateB))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(taskA))
        every { templateRepository.getTasksByTemplateAndDay(2L, 1) } returns flowOf(listOf(taskB))

        advanceUntilIdle()

        assertEquals(listOf("A任务", "B任务"), viewModel.todayTasks.value.map { it.taskName })
    }

    @Test
    fun multiTemplate_makeUpTasksMergedAcrossActiveTemplates() = runTest {
        val past = LocalDate.of(2024, 5, 27) // 周一
        val templateA = PlanTemplate(
            id = 1L, name = "A", description = "", markdownContent = "# A",
            createdAt = 1L, isActive = true
        )
        val templateB = PlanTemplate(
            id = 2L, name = "B", description = "", markdownContent = "# B",
            createdAt = 2L, isActive = true
        )
        val taskA = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "A任务",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        val taskB = DailyTask(
            id = 2L, templateId = 2L, dayOfWeek = 1, taskName = "B任务",
            taskType = "NUMBER", unit = "km", targetValue = 5,
            sortOrder = 0, description = null
        )
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(templateA, templateB))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(taskA))
        every { templateRepository.getTasksByTemplateAndDay(2L, 1) } returns flowOf(listOf(taskB))
        every { recordRepository.getRecordsByDate(any()) } returns flowOf(emptyList())

        viewModel.loadMakeUpDay(past)
        advanceUntilIdle()

        assertEquals(2, viewModel.makeUpTasks.value.size)
        assertEquals(listOf("A任务", "B任务"), viewModel.makeUpTasks.value.map { it.taskName })
    }

    @Test
    fun multiTemplate_completeAllCoversMergedTasks() = runTest {
        val templateA = PlanTemplate(
            id = 1L, name = "A", description = "", markdownContent = "# A",
            createdAt = 1L, isActive = true
        )
        val templateB = PlanTemplate(
            id = 2L, name = "B", description = "", markdownContent = "# B",
            createdAt = 2L, isActive = true
        )
        val taskA = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "A任务",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        val taskB = DailyTask(
            id = 2L, templateId = 2L, dayOfWeek = 1, taskName = "B任务",
            taskType = "NUMBER", unit = "个", targetValue = 20,
            sortOrder = 0, description = null
        )
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(templateA, templateB))
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(taskA))
        every { templateRepository.getTasksByTemplateAndDay(2L, 1) } returns flowOf(listOf(taskB))
        advanceUntilIdle()
        // init 链跑完后 seed 合并结果，再一键全勾
        viewModel.seedTodayState(listOf(taskA, taskB), emptyMap())
        coEvery { recordRepository.insertRecord(any()) } returns 1L

        viewModel.completeAllToday()
        advanceUntilIdle()

        coVerify(exactly = 2) { recordRepository.insertRecord(any()) }
    }


    @Test
    fun cycleProgress_isNullWhenNotConfigured() = runTest {
        every { cycleRepository.config } returns flowOf("")
        every { cycleRepository.startDate } returns flowOf(null)

        advanceUntilIdle()

        assertTrue(viewModel.cycleProgress.value == null)
    }

    @Test
    fun cycleProgress_showsCurrentPhaseAndWeek() = runTest {
        every { cycleRepository.config } returns flowOf("增肌期:4,减脂期:4")
        every { cycleRepository.startDate } returns flowOf("2024-06-03")

        viewModel.refreshCycleProgress()
        advanceUntilIdle()

        val progress = viewModel.cycleProgress.value
        assertTrue(progress != null)
        assertEquals("增肌期", progress!!.currentPhase!!.name)
        assertEquals(1, progress.weekInCycle)
        assertEquals(8, progress.totalWeeks)
    }

    @Test
    fun cycleProgress_invalidStartFallsBackToNull() = runTest {
        every { cycleRepository.config } returns flowOf("增肌期:4")
        every { cycleRepository.startDate } returns flowOf("not-a-date")

        advanceUntilIdle()

        assertTrue(viewModel.cycleProgress.value == null)
    }


    @Test
    fun rotationFiltersTemplatesByWeekday() = runTest {
        val templateA = PlanTemplate(
            id = 1L, name = "A", description = "", markdownContent = "# A",
            createdAt = 1L, isActive = true
        )
        val templateB = PlanTemplate(
            id = 2L, name = "B", description = "", markdownContent = "# B",
            createdAt = 2L, isActive = true
        )
        val taskA = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "A任务",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        val taskB = DailyTask(
            id = 2L, templateId = 2L, dayOfWeek = 1, taskName = "B任务",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        // A 仅在周一生效；B 不限制（null 未配置 → 每天）
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(templateA, templateB))
        every { rotationRepository.config } returns flowOf("1:1")
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(taskA))
        every { templateRepository.getTasksByTemplateAndDay(2L, 1) } returns flowOf(listOf(taskB))

        advanceUntilIdle()

        // 周一：A + B
        assertEquals(setOf("A任务", "B任务"), viewModel.todayTasks.value.map { it.taskName }.toSet())
    }

    @Test
    fun rotationExcludesTemplateNotActiveToday() = runTest {
        val templateA = PlanTemplate(
            id = 1L, name = "A", description = "", markdownContent = "# A",
            createdAt = 1L, isActive = true
        )
        val taskA = DailyTask(
            id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "A任务",
            taskType = "CHECKBOX", unit = null, targetValue = null,
            sortOrder = 0, description = null
        )
        // A 仅在周二生效；今天是周一（2024-06-03）
        every { templateRepository.getActiveTemplates() } returns flowOf(listOf(templateA))
        every { rotationRepository.config } returns flowOf("1:2")
        every { templateRepository.getTasksByTemplateAndDay(1L, 1) } returns flowOf(listOf(taskA))

        advanceUntilIdle()

        assertTrue(viewModel.todayTasks.value.isEmpty())
    }

    @Test
    fun updateRecordPhoto_updatesExistingRecord() = runTest {
        val existing = CheckInRecord(
            id = 9L, taskId = 1L, date = today, value = null,
            note = null, completedAt = 1L, isCompleted = true
        )
        coEvery { recordRepository.getRecordByTaskAndDate(1L, today) } returns existing
        coEvery { recordRepository.updateRecord(any()) } returns Unit

        viewModel.updateRecordPhoto(1L, "/data/checkin_photos/a.jpg")
        advanceUntilIdle()

        coVerify {
            recordRepository.updateRecord(match {
                it.id == 9L && it.photoPath == "/data/checkin_photos/a.jpg"
            })
        }
    }
}
