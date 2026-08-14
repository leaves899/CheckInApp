package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.TrainingGoal
import com.checkin.app.data.repository.GoalRepository
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.goal.GoalProgressCalculator
import com.checkin.app.domain.signal.DataGenerationSignal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** 目标 + 实时进度。 */
data class GoalWithProgress(
    val goal: TrainingGoal,
    val currentValue: Int,
    val progress: Float,
    val achieved: Boolean
)

/**
 * 目标视图模型：管理训练目标的增删、达成状态与自动进度计算。
 * 进度 = 同分类任务在目标日期范围内打卡数值之和（纯逻辑见 [GoalProgressCalculator]）。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GoalViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val recordRepository: RecordRepository,
    private val templateRepository: TemplateRepository,
    private val dataGenerationSignal: DataGenerationSignal,
    private val clock: Clock
) : ViewModel() {

    private val _goals = MutableStateFlow<List<GoalWithProgress>>(emptyList())
    val goals: StateFlow<List<GoalWithProgress>> = _goals.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** 目标增删后触发重载（不依赖全局导入信号）。 */
    private val refreshSignal = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            combine(dataGenerationSignal.version, refreshSignal) { a, b -> a + b }
                .flatMapLatest { loadGoalsWithProgress() }
                .collect { _goals.value = it }
        }
    }

    /** 手动刷新（目标增删/达成切换后由内部调用）。 */
    fun refresh() {
        refreshSignal.value += 1
    }

    private fun loadGoalsWithProgress(): Flow<List<GoalWithProgress>> = flow {
        val goalList = goalRepository.getAllGoalsOnce()
        if (goalList.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        // 目标进度基于全部模板任务（含已停用模板的历史任务）
        val tasks = templateRepository.getAllTasksOnce()
        val earliestStart = goalList.minOf { LocalDate.parse(it.startDate) }
        val today = LocalDate.now(clock).toString()
        val records = recordRepository
            .getRecordsByDateRange(earliestStart.toString(), today)
            .first()
        emit(
            goalList.map { goal ->
                val current = GoalProgressCalculator.currentValue(goal, tasks, records)
                GoalWithProgress(
                    goal = goal,
                    currentValue = current,
                    progress = GoalProgressCalculator.progress(current, goal.targetValue),
                    achieved = GoalProgressCalculator.isAchieved(current, goal.targetValue)
                )
            }
        )
    }

    /** 新建目标；标题/目标值非法时记录错误并返回 false。 */
    fun addGoal(
        title: String,
        category: TaskCategory,
        targetValue: Int,
        unit: String?,
        deadline: String?
    ): Boolean {
        if (title.isBlank()) {
            _error.value = "请输入目标名称"
            return false
        }
        if (targetValue <= 0) {
            _error.value = "目标值必须大于0"
            return false
        }
        viewModelScope.launch {
            goalRepository.insertGoal(
                TrainingGoal(
                    title = title.trim(),
                    category = category,
                    targetValue = targetValue,
                    unit = unit?.trim()?.takeIf { it.isNotBlank() },
                    startDate = LocalDate.now(clock).toString(),
                    deadline = deadline?.takeIf { it.isNotBlank() },
                    createdAt = clock.millis()
                )
            )
            refresh()
        }
        return true
    }

    /** 删除目标。 */
    fun deleteGoal(goal: TrainingGoal) {
        viewModelScope.launch {
            goalRepository.deleteGoal(goal)
            refresh()
        }
    }

    /** 切换手动达成标记。 */
    fun toggleAchieved(goal: TrainingGoal) {
        viewModelScope.launch {
            goalRepository.updateGoal(goal.copy(isAchieved = !goal.isAchieved))
            refresh()
        }
    }
}
