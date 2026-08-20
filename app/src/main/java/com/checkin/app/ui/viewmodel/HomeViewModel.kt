package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.prefs.CycleRepository
import com.checkin.app.data.prefs.RotationRepository
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.batch.BatchCheckInPlanner
import com.checkin.app.domain.checkin.CheckInLogic
import com.checkin.app.domain.insight.TrainingInsights
import com.checkin.app.domain.plan.CycleProgress
import com.checkin.app.domain.plan.DayRotationCalculator
import com.checkin.app.domain.plan.TrainingCycleCalculator
import com.checkin.app.domain.signal.DataGenerationSignal
import com.checkin.app.domain.stats.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** 首页视图模型，管理当前计划的今日任务与打卡状态。 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val templateRepository: TemplateRepository,
    private val recordRepository: RecordRepository,
    private val dataGenerationSignal: DataGenerationSignal,
    private val cycleRepository: CycleRepository,
    private val rotationRepository: RotationRepository,
    private val clock: Clock
) : ViewModel() {

    private val _todayTasks = MutableStateFlow<List<DailyTask>>(emptyList())
    val todayTasks: StateFlow<List<DailyTask>> = _todayTasks.asStateFlow()

    private val _todayRecords = MutableStateFlow<Map<Long, CheckInRecord>>(emptyMap())
    val todayRecords: StateFlow<Map<Long, CheckInRecord>> = _todayRecords.asStateFlow()

    private val _completionRate = MutableStateFlow(0f)
    val completionRate: StateFlow<Float> = _completionRate.asStateFlow()

    private val _greeting = MutableStateFlow("")
    val greeting: StateFlow<String> = _greeting.asStateFlow()

    /** 补卡：所选日期的任务列表（按当天星期从当前模板取）。 */
    private val _makeUpTasks = MutableStateFlow<List<DailyTask>>(emptyList())
    val makeUpTasks: StateFlow<List<DailyTask>> = _makeUpTasks.asStateFlow()

    /** 补卡：所选日期的已有打卡记录（按 taskId）。 */
    private val _makeUpRecords = MutableStateFlow<Map<Long, CheckInRecord>>(emptyMap())
    val makeUpRecords: StateFlow<Map<Long, CheckInRecord>> = _makeUpRecords.asStateFlow()

    /** 训练周期进度（未配置时为 null）。 */
    private val _cycleProgress = MutableStateFlow<CycleProgress?>(null)
    val cycleProgress: StateFlow<CycleProgress?> = _cycleProgress.asStateFlow()

    /** 本地训练建议（v3.0 智能）。 */
    private val _insights = MutableStateFlow<List<TrainingInsights.TrainingInsight>>(emptyList())
    val insights: StateFlow<List<TrainingInsights.TrainingInsight>> = _insights.asStateFlow()

    /** 最近一次批量补打的任务数（0 = 无操作），供补卡对话框展示结果。 */
    private val _lastBatchCount = MutableStateFlow(0)
    val lastBatchCount: StateFlow<Int> = _lastBatchCount.asStateFlow()

    /** 补卡对话框最后加载的日期，批量补打完成后用于刷新展示。 */
    private var lastLoadedMakeUpDate: LocalDate? = null

    init {
        loadTodayData()
        loadCycleProgress()
    }

    /** 重新加载训练周期进度（周期配置变更后调用）。 */
    fun refreshCycleProgress() {
        loadCycleProgress()
    }

    private fun loadCycleProgress() {
        viewModelScope.launch {
            val configText = cycleRepository.config.first()
            val startText = cycleRepository.startDate.first()
            val phases = TrainingCycleCalculator.parseConfig(configText)
            val start = startText?.let { text ->
                runCatching { java.time.LocalDate.parse(text) }.getOrNull()
            }
            _cycleProgress.value = if (phases.isEmpty() || start == null) {
                null
            } else {
                TrainingCycleCalculator.progress(phases, start, todayDate())
            }
        }
    }

    private fun todayDate(): LocalDate = LocalDate.now(clock)

    private fun todayString(): String =
        todayDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

    private fun loadTodayData() {
        val today = todayDate()
        val dayOfWeek = today.dayOfWeek.value
        val dateString = todayString()
        _greeting.value = generateGreeting(today, LocalTime.now(clock))

        viewModelScope.launch {
            // Re-subscribe the whole Room flow chain on every data-generation
            // bump (incl. the initial emission), forcing a fresh read after
            // backup imports instead of relying on flow invalidation alone.
            dataGenerationSignal.version
                .flatMapLatest {
                    // 多模板并行 + 循环计划：今日任务 = 启用模板中“今天生效”的任务合并
                    combine(
                        templateRepository.getActiveTemplates(),
                        rotationRepository.config
                    ) { templates, configText ->
                        val rotation = DayRotationCalculator.parseConfig(configText)
                        val activeIds = DayRotationCalculator.templatesForDay(
                            templates.map { template ->
                                template.id to rotation[template.id]
                            },
                            dayOfWeek
                        ).toSet()
                        templates.filter { it.id in activeIds }
                    }
                        .flatMapLatest { templates ->
                            val tasksFlow: Flow<List<DailyTask>> = if (templates.isEmpty()) {
                                flowOf(emptyList())
                            } else {
                                combine(
                                    templates.map { template ->
                                        templateRepository.getTasksByTemplateAndDay(template.id, dayOfWeek)
                                    }
                                ) { taskLists ->
                                    taskLists.flatMap { it.toList() }
                                }
                            }
                            combine(
                                tasksFlow,
                                recordRepository.getRecordsByDate(dateString)
                            ) { tasks, records -> tasks to records }
                        }
                }
                .collectLatest { (tasks, records) ->
                    _todayTasks.value = tasks
                    _todayRecords.value = records.associateBy { it.taskId }
                    updateCompletionRate()
                    updateInsights()
                }
        }
    }

    internal fun generateGreeting(today: LocalDate, time: LocalTime): String {
        val hour = time.hour
        val timeGreeting = when {
            hour < 6 -> "夜深了"
            hour < 9 -> "早上好"
            hour < 12 -> "上午好"
            hour < 14 -> "中午好"
            hour < 18 -> "下午好"
            hour < 22 -> "晚上好"
            else -> "夜深了"
        }
        val isTrainingDay = today.dayOfWeek != DayOfWeek.SUNDAY
        val trainingMessage = if (isTrainingDay) "今天是训练日 💪" else "今天是休息日 😴"
        return "$timeGreeting，$trainingMessage"
    }

    private fun updateCompletionRate() {
        val completed = _todayTasks.value.count { task ->
            StatsCalculator.isTaskCompleted(task, _todayRecords.value[task.id])
        }
        _completionRate.value = if (_todayTasks.value.isEmpty()) {
            0f
        } else {
            completed.toFloat() / _todayTasks.value.size
        }
    }

    private suspend fun updateInsights() {
        val today = todayDate()
        val total = _todayTasks.value.size
        val completed = _todayTasks.value.count { task ->
            StatsCalculator.isTaskCompleted(task, _todayRecords.value[task.id])
        }
        val tasksByDay = loadInsightTasksByDay()
        val historyStart = today.minusDays(364)
        val records = recordRepository
            .getRecordsByDateRange(historyStart.toString(), today.toString())
            .first()
        val weekStart = today.minusDays(today.dayOfWeek.value.toLong() - 1)
        val currentWeekRate = StatsCalculator.summarize(
            StatsCalculator.calculateRange(weekStart, today, tasksByDay, records)
        ).completionRate
        val previousWeekRate = StatsCalculator.summarize(
            StatsCalculator.calculateRange(
                weekStart.minusDays(7),
                weekStart.minusDays(1),
                tasksByDay,
                records
            )
        ).completionRate
        val streak = StatsCalculator.calculateStreak(today, tasksByDay, records)
        val bestStreak = StatsCalculator.calculateBestStreak(today, tasksByDay, records)
        _insights.value = TrainingInsights.generate(
            weeklyRate = currentWeekRate,
            lastWeekRate = previousWeekRate,
            streakDays = streak,
            bestStreakDays = bestStreak,
            completedToday = completed,
            totalTasksToday = total
        )
    }

    private suspend fun loadInsightTasksByDay(): Map<Int, List<DailyTask>> {
        val templates = templateRepository.getActiveTemplates().first()
        if (templates.isEmpty()) return emptyMap()
        val rotation = DayRotationCalculator.parseConfig(rotationRepository.config.first())
        return templates.flatMap { template ->
            val activeDays = rotation[template.id]
            templateRepository.getTasksByTemplate(template.id).first()
                .filter { task -> activeDays == null || task.dayOfWeek in activeDays }
        }.groupBy { it.dayOfWeek }
    }

    /**
     * Seed today's tasks/records for tests without reflection.
     */
    internal fun seedTodayState(
        tasks: List<DailyTask>,
        records: Map<Long, CheckInRecord>
    ) {
        _todayTasks.value = tasks
        _todayRecords.value = records
        updateCompletionRate()
    }

    /** 打卡或取消打卡。数字任务的完成状态由目标值统一计算。 */
    fun checkIn(taskId: Long, value: Int? = null, isCompleted: Boolean? = null) {
        viewModelScope.launch {
            val task = _todayTasks.value.firstOrNull { it.id == taskId }
            persistRecord(task, taskId, todayString(), value, isCompleted)
        }
    }

    /** 补卡：对指定历史日期打卡/取消打卡，任务来自 [makeUpTasks]。 */
    fun checkInForDate(
        taskId: Long,
        date: LocalDate,
        value: Int? = null,
        isCompleted: Boolean? = null
    ) {
        viewModelScope.launch {
            val task = _makeUpTasks.value.firstOrNull { it.id == taskId }
            val dateString = date.toString()
            val record = persistRecord(task, taskId, dateString, value, isCompleted)
            // 乐观更新补卡列表，让对话框立即反映勾选状态
            _makeUpRecords.value = _makeUpRecords.value + (taskId to record)
        }
    }

    /** 加载指定日期的任务与已有记录（补卡对话框使用）。 */
    fun loadMakeUpDay(date: LocalDate) {
        lastLoadedMakeUpDate = date
        viewModelScope.launch {
            loadMakeUpDayInternal(date)
        }
    }

    private suspend fun loadMakeUpDayInternal(date: LocalDate) {
        val templates = templateRepository.getActiveTemplates().first()
        val tasks = mutableListOf<DailyTask>()
        for (template in templates) {
            tasks += templateRepository.getTasksByTemplateAndDay(template.id, date.dayOfWeek.value).first()
        }
        val records = recordRepository.getRecordsByDate(date.toString()).first()
        _makeUpTasks.value = tasks
        _makeUpRecords.value = records.associateBy { it.taskId }
    }

    /**
     * 一键完成今日全部未完成任务（CHECKBOX 勾选、NUMBER/TIMER 填目标值）。
     * 不覆盖已有完成记录；完成后乐观更新今日状态。
     */
    fun completeAllToday() {
        viewModelScope.launch {
            val existingByTask = _todayRecords.value
            val plans = BatchCheckInPlanner.planCompletion(
                tasks = _todayTasks.value,
                existingRecords = existingByTask,
                date = todayString(),
                nowMillis = clock.millis()
            )
            for (record in plans) {
                if (existingByTask.containsKey(record.taskId)) {
                    recordRepository.updateRecord(record)
                } else {
                    recordRepository.insertRecord(record)
                }
            }
            if (plans.isNotEmpty()) {
                val updated = existingByTask.toMutableMap()
                plans.forEach { updated[it.taskId] = it }
                _todayRecords.value = updated
                updateCompletionRate()
            }
        }
    }

    /**
     * 连续补打：把最近 [days] 天（含今天）未完成的任务一键补全。
     * 与 [completeAllToday] 共用 [BatchCheckInPlanner] 规划；完成后刷新补卡对话框并记录补打数量。
     */
    fun batchMakeUpForRange(days: Int) {
        viewModelScope.launch {
            val templates = templateRepository.getActiveTemplates().first()
            if (templates.isEmpty()) return@launch
            val today = todayDate()
            var total = 0
            for (offset in 0 until days) {
                val date = today.minusDays(offset.toLong())
                val tasks = mutableListOf<DailyTask>()
                for (template in templates) {
                    tasks += templateRepository
                        .getTasksByTemplateAndDay(template.id, date.dayOfWeek.value)
                        .first()
                }
                if (tasks.isEmpty()) continue
                val existingByTask = recordRepository
                    .getRecordsByDate(date.toString())
                    .first()
                    .associateBy { it.taskId }
                val plans = BatchCheckInPlanner.planCompletion(
                    tasks = tasks,
                    existingRecords = existingByTask,
                    date = date.toString(),
                    nowMillis = clock.millis()
                )
                for (record in plans) {
                    if (existingByTask.containsKey(record.taskId)) {
                        recordRepository.updateRecord(record)
                    } else {
                        recordRepository.insertRecord(record)
                    }
                }
                total += plans.size
            }
            _lastBatchCount.value = total
            // 刷新补卡对话框当前日期，立即反映批量补打结果
            lastLoadedMakeUpDate?.let { loadMakeUpDayInternal(it) }
        }
    }

    /** 关闭补卡对话框时清理状态。 */
    fun clearMakeUpState() {
        _makeUpTasks.value = emptyList()
        _makeUpRecords.value = emptyMap()
    }

    /** 更新今日任务的备注；无记录时创建一条未完成记录承载备注。 */
    fun updateRecordNote(taskId: Long, note: String?) {
        viewModelScope.launch {
            updateRecordField(taskId) { it.copy(note = note) }
        }
    }

    /** 更新今日任务的打卡照片路径。 */
    fun updateRecordPhoto(taskId: Long, photoPath: String?) {
        viewModelScope.launch {
            updateRecordField(taskId) { it.copy(photoPath = photoPath) }
        }
    }

    private suspend fun updateRecordField(
        taskId: Long,
        transform: (CheckInRecord) -> CheckInRecord
    ) {
        val date = todayString()
        val existing = recordRepository.getRecordByTaskAndDate(taskId, date)
        val updated = transform(
            existing ?: CheckInRecord(
                taskId = taskId,
                date = date,
                value = null,
                note = null,
                photoPath = null,
                completedAt = 0L,
                isCompleted = false
            )
        )
        if (existing == null) {
            recordRepository.insertRecord(updated)
        } else {
            recordRepository.updateRecord(updated)
        }
    }

    private suspend fun persistRecord(
        task: DailyTask?,
        taskId: Long,
        date: String,
        value: Int?,
        isCompleted: Boolean?
    ): CheckInRecord {
        val existingRecord = recordRepository.getRecordByTaskAndDate(taskId, date)
        val record = CheckInLogic.buildRecord(
            task = task,
            taskId = taskId,
            date = date,
            existingRecord = existingRecord,
            value = value,
            isCompleted = isCompleted,
            nowMillis = clock.millis()
        )
        if (existingRecord == null) {
            recordRepository.insertRecord(record)
        } else {
            recordRepository.updateRecord(record)
        }
        return record
    }

    fun calculateStrengthProgress(): Float = calculateCategoryProgress(TaskCategory.STRENGTH)

    fun calculateRunProgress(): Float = calculateCategoryProgress(TaskCategory.RUNNING)

    fun calculateAbsProgress(): Float = calculateCategoryProgress(TaskCategory.CORE)

    private fun calculateCategoryProgress(category: TaskCategory): Float {
        val tasks = _todayTasks.value.filter { it.category == category }
        if (tasks.isEmpty()) return 0f
        val completed = tasks.count { task ->
            StatsCalculator.isTaskCompleted(task, _todayRecords.value[task.id])
        }
        return completed.toFloat() / tasks.size
    }
}
