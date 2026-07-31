package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** 首页视图模型，管理当前计划的今日任务与打卡状态。 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val templateRepository: TemplateRepository,
    private val recordRepository: RecordRepository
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

    private fun loadTodayData() {
        val today = LocalDate.now()
        val dayOfWeek = today.dayOfWeek.value
        val todayString = today.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        _greeting.value = generateGreeting(today)

        viewModelScope.launch {
            templateRepository.getCurrentTemplate()
                .flatMapLatest { template ->
                    if (template == null) {
                        flowOf(emptyList<DailyTask>() to emptyList<CheckInRecord>())
                    } else {
                        combine(
                            templateRepository.getTasksByTemplateAndDay(template.id, dayOfWeek),
                            recordRepository.getRecordsByDate(todayString)
                        ) { tasks, records -> tasks to records }
                    }
                }
                .collect { (tasks, records) ->
                    _todayTasks.value = tasks
                    _todayRecords.value = records.associateBy { it.taskId }
                    updateCompletionRate()
                }
        }
    }

    private fun generateGreeting(today: LocalDate): String {
        val hour = java.time.LocalTime.now().hour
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

    /** 打卡或取消打卡。数字任务的完成状态由目标值统一计算。 */
    fun checkIn(taskId: Long, value: Int? = null, isCompleted: Boolean? = null) {
        viewModelScope.launch {
            val task = _todayTasks.value.firstOrNull { it.id == taskId }
            val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            val now = System.currentTimeMillis()
            val existingRecord = recordRepository.getRecordByTaskAndDate(taskId, today)

            val newValue = when (task?.taskType) {
                "NUMBER" -> value
                "CHECKBOX" -> existingRecord?.value
                else -> value ?: existingRecord?.value
            }
            val newCompletedState = if (task?.taskType == "NUMBER") {
                val candidate = CheckInRecord(
                    id = existingRecord?.id ?: 0,
                    taskId = taskId,
                    date = today,
                    value = newValue,
                    note = existingRecord?.note,
                    completedAt = now,
                    isCompleted = false
                )
                StatsCalculator.isTaskCompleted(task, candidate)
            } else {
                isCompleted ?: !(existingRecord?.isCompleted ?: false)
            }

            val record = CheckInRecord(
                id = existingRecord?.id ?: 0,
                taskId = taskId,
                date = today,
                value = newValue,
                note = existingRecord?.note,
                completedAt = if (newCompletedState) now else 0L,
                isCompleted = newCompletedState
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
