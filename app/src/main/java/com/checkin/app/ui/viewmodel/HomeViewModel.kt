package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.checkin.CheckInLogic
import com.checkin.app.domain.signal.DataGenerationSignal
import com.checkin.app.domain.stats.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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

    init {
        loadTodayData()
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
                    templateRepository.getCurrentTemplate()
                        .flatMapLatest { template ->
                            if (template == null) {
                                flowOf(emptyList<DailyTask>() to emptyList<CheckInRecord>())
                            } else {
                                combine(
                                    templateRepository.getTasksByTemplateAndDay(template.id, dayOfWeek),
                                    recordRepository.getRecordsByDate(dateString)
                                ) { tasks, records -> tasks to records }
                            }
                        }
                }
                .collect { (tasks, records) ->
                    _todayTasks.value = tasks
                    _todayRecords.value = records.associateBy { it.taskId }
                    updateCompletionRate()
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
            val today = todayString()
            val now = clock.millis()
            val existingRecord = recordRepository.getRecordByTaskAndDate(taskId, today)

            val record = CheckInLogic.buildRecord(
                task = task,
                taskId = taskId,
                date = today,
                existingRecord = existingRecord,
                value = value,
                isCompleted = isCompleted,
                nowMillis = now
            )

            if (existingRecord == null) {
                recordRepository.insertRecord(record)
            } else {
                recordRepository.updateRecord(record)
            }
        }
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
