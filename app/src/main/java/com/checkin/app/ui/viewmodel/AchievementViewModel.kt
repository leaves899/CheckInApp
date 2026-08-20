package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.repository.GoalRepository
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.achievement.AchievementCalculator
import com.checkin.app.domain.signal.DataGenerationSignal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * 成就视图模型：组合任务/打卡/目标数据，计算徽章解锁状态。
 * 徽章全部由现有数据派生（见 [AchievementCalculator]），无需持久化。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AchievementViewModel @Inject constructor(
    private val templateRepository: TemplateRepository,
    private val recordRepository: RecordRepository,
    private val goalRepository: GoalRepository,
    private val dataGenerationSignal: DataGenerationSignal,
    private val clock: Clock
) : ViewModel() {

    private val _achievements = MutableStateFlow<List<AchievementCalculator.Achievement>>(emptyList())
    val achievements: StateFlow<List<AchievementCalculator.Achievement>> = _achievements.asStateFlow()

    private val _unlockedCount = MutableStateFlow(0)
    val unlockedCount: StateFlow<Int> = _unlockedCount.asStateFlow()

    init {
        viewModelScope.launch {
            dataGenerationSignal.version
                .flatMapLatest { load() }
                .collect { list ->
                    _achievements.value = list
                    _unlockedCount.value = list.count { it.unlocked }
                }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _achievements.value = loadOnce()
            _unlockedCount.value = _achievements.value.count { it.unlocked }
        }
    }

    private fun load(): Flow<List<AchievementCalculator.Achievement>> = flow {
        emit(loadOnce())
    }

    private suspend fun loadOnce(): List<AchievementCalculator.Achievement> {
        val tasks = templateRepository.getAllTasksOnce()
        val records = recordRepository.getAllRecordsOnce()
        val goals = goalRepository.getAllGoalsOnce()
        return AchievementCalculator.calculate(
            tasks = tasks,
            tasksByDay = tasks.groupBy { it.dayOfWeek },
            records = records,
            goals = goals,
            today = LocalDate.now(clock)
        )
    }
}
