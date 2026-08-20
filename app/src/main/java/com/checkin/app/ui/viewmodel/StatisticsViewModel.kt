package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.repository.BodyMetricRepository
import com.checkin.app.data.repository.GoalRepository
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.achievement.AchievementCalculator
import com.checkin.app.domain.goal.GoalProgressCalculator
import com.checkin.app.domain.report.ReviewGenerator
import com.checkin.app.domain.report.ReviewSummary
import com.checkin.app.domain.report.ShareCardGenerator
import com.checkin.app.domain.health.HealthAggregator
import com.checkin.app.domain.signal.DataGenerationSignal
import com.checkin.app.domain.share.ShareMetrics
import com.checkin.app.domain.stats.HeatmapDataMapper
import com.checkin.app.domain.stats.HeatmapDay
import com.checkin.app.domain.stats.PeriodComparison
import com.checkin.app.domain.stats.PeriodComparisonCalculator
import com.checkin.app.domain.stats.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** 统计视图模型，所有完成率均基于当前计划的应执行任务计算。 */
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val recordRepository: RecordRepository,
    private val templateRepository: TemplateRepository,
    private val goalRepository: GoalRepository,
    private val bodyMetricRepository: BodyMetricRepository,
    private val dataGenerationSignal: DataGenerationSignal
) : ViewModel() {

    private val _weeklyRecords = MutableStateFlow<List<CheckInRecord>>(emptyList())
    val weeklyRecords: StateFlow<List<CheckInRecord>> = _weeklyRecords.asStateFlow()

    private val _monthlyRecords = MutableStateFlow<List<CheckInRecord>>(emptyList())
    val monthlyRecords: StateFlow<List<CheckInRecord>> = _monthlyRecords.asStateFlow()

    private val _weeklyCompletionRate = MutableStateFlow(0f)
    val weeklyCompletionRate: StateFlow<Float> = _weeklyCompletionRate.asStateFlow()

    private val _monthlyCompletionRate = MutableStateFlow(0f)
    val monthlyCompletionRate: StateFlow<Float> = _monthlyCompletionRate.asStateFlow()

    private val _streakDays = MutableStateFlow(0)
    val streakDays: StateFlow<Int> = _streakDays.asStateFlow()

    private val _dailyCompletionRates = MutableStateFlow<List<Pair<String, Float>>>(emptyList())
    val dailyCompletionRates: StateFlow<List<Pair<String, Float>>> = _dailyCompletionRates.asStateFlow()

    private val _projectProgressData = MutableStateFlow<List<Pair<String, Int>>>(emptyList())
    val projectProgressData: StateFlow<List<Pair<String, Int>>> = _projectProgressData.asStateFlow()

    /** 日历热力图：最近 12 周每日完成率。 */
    private val _heatmapDays = MutableStateFlow<List<HeatmapDay>>(emptyList())
    val heatmapDays: StateFlow<List<HeatmapDay>> = _heatmapDays.asStateFlow()

    /** 本周 vs 上周对比。 */
    private val _weeklyComparison = MutableStateFlow<PeriodComparison?>(null)
    val weeklyComparison: StateFlow<PeriodComparison?> = _weeklyComparison.asStateFlow()

    /** 本月 vs 上月对比。 */
    private val _monthlyComparison = MutableStateFlow<PeriodComparison?>(null)
    val monthlyComparison: StateFlow<PeriodComparison?> = _monthlyComparison.asStateFlow()

    /** 本月回顾。 */
    private val _monthlyReview = MutableStateFlow<ReviewSummary?>(null)
    val monthlyReview: StateFlow<ReviewSummary?> = _monthlyReview.asStateFlow()

    /** 今年回顾。 */
    private val _yearlyReview = MutableStateFlow<ReviewSummary?>(null)
    val yearlyReview: StateFlow<ReviewSummary?> = _yearlyReview.asStateFlow()

    /** 成果分享卡片文本。 */
    private val _shareCardText = MutableStateFlow<String?>(null)
    val shareCardText: StateFlow<String?> = _shareCardText.asStateFlow()

    /** 图片分享卡片指标（v2.3）。 */
    private val _shareMetrics = MutableStateFlow(ShareMetrics())
    val shareMetrics: StateFlow<ShareMetrics> = _shareMetrics.asStateFlow()

    /** 健康聚合概览（v3.0）。 */
    private val _healthAggregate = MutableStateFlow<HealthAggregator.HealthAggregate?>(null)
    val healthAggregate: StateFlow<HealthAggregator.HealthAggregate?> = _healthAggregate.asStateFlow()

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    init {
        // Reload on every data-generation bump (incl. the initial emission),
        // so backup imports refresh statistics without re-entering the screen.
        viewModelScope.launch {
            dataGenerationSignal.version.collect {
                loadStatistics()
            }
        }
    }

    fun refresh() {
        loadStatistics()
    }

    private fun loadStatistics() {
        viewModelScope.launch {
            val today = LocalDate.now()
            // 多模板并行：统计覆盖所有启用模板的任务
            val templates = templateRepository.getActiveTemplatesOnce()
            if (templates.isEmpty()) {
                clearStatistics()
                return@launch
            }

            val tasks = mutableListOf<DailyTask>()
            for (template in templates) {
                tasks += templateRepository.getTasksByTemplateOnce(template.id)
            }
            val tasksByDay = tasks.groupBy { it.dayOfWeek }

            val weekStart = today.minusDays(today.dayOfWeek.value.toLong() - 1)
            val weekEnd = weekStart.plusDays(6)
            val monthStart = today.withDayOfMonth(1)
            val monthEnd = today.withDayOfMonth(today.lengthOfMonth())
            val weekStatsEnd = minOf(weekEnd, today)
            val monthStatsEnd = minOf(monthEnd, today)
            val historyStart = today.minusDays(364)

            val weeklyRecords = recordsBetween(weekStart, weekStatsEnd)
            val monthlyRecords = recordsBetween(monthStart, monthStatsEnd)
            val historyRecords = recordsBetween(historyStart, today)

            _weeklyRecords.value = weeklyRecords
            _monthlyRecords.value = monthlyRecords

            val weeklyStats = StatsCalculator.calculateRange(
                weekStart, weekStatsEnd, tasksByDay, weeklyRecords
            )
            val monthlyStats = StatsCalculator.calculateRange(
                monthStart, monthStatsEnd, tasksByDay, monthlyRecords
            )

            _weeklyCompletionRate.value = StatsCalculator.summarize(weeklyStats).completionRate
            _monthlyCompletionRate.value = StatsCalculator.summarize(monthlyStats).completionRate
            _dailyCompletionRates.value = weeklyStats
                .filter { it.isTrainingDay }
                .map { it.date.dayLabel() to it.completionRate }
            _streakDays.value = StatsCalculator.calculateStreak(
                today = today,
                tasksByDay = tasksByDay,
                records = historyRecords
            )
            _projectProgressData.value = calculateProjectProgress(tasks, monthlyRecords)
            _heatmapDays.value = HeatmapDataMapper.buildDailyCells(
                startDate = today.minusDays(83),
                endDate = today,
                tasksByDay = tasksByDay,
                records = historyRecords
            )
            _weeklyComparison.value = PeriodComparisonCalculator.compareWeeks(
                today, tasksByDay, historyRecords
            )
            _monthlyComparison.value = PeriodComparisonCalculator.compareMonths(
                today, tasksByDay, historyRecords
            )
            val goals = goalRepository.getAllGoalsOnce()
            _monthlyReview.value = ReviewGenerator.generateMonthly(
                today, tasksByDay, historyRecords, goals, tasks
            )
            _yearlyReview.value = ReviewGenerator.generateYearly(
                today, tasksByDay, historyRecords, goals, tasks
            )
            val achievements = AchievementCalculator.calculate(
                tasks, tasksByDay, historyRecords, goals, today
            )
            _shareCardText.value = ShareCardGenerator.generate(
                dateLabel = today.toString(),
                weeklyRate = _weeklyCompletionRate.value,
                streakDays = _streakDays.value,
                totalCheckIns = historyRecords.count { it.isCompleted },
                unlockedBadges = achievements.count { it.unlocked },
                totalBadges = achievements.size,
                achievedGoals = achievedGoalCount(goals, tasks, historyRecords)
            )
            _shareMetrics.value = com.checkin.app.domain.share.ShareMetrics(
                totalCheckIns = historyRecords.count { it.isCompleted },
                unlockedBadges = achievements.count { it.unlocked },
                totalBadges = achievements.size,
                achievedGoals = achievedGoalCount(goals, tasks, historyRecords)
            )
            _healthAggregate.value = HealthAggregator.aggregate(
                metrics = bodyMetricRepository.getAllMetricsOnce(),
                weeklyRate = _weeklyCompletionRate.value
            )
        }
    }

    private fun achievedGoalCount(
        goals: List<com.checkin.app.data.model.TrainingGoal>,
        tasks: List<DailyTask>,
        records: List<CheckInRecord>
    ): Int = goals.count { goal ->
        goal.isAchieved || GoalProgressCalculator.isAchieved(
            GoalProgressCalculator.currentValue(goal, tasks, records),
            goal.targetValue
        )
    }

    private suspend fun recordsBetween(start: LocalDate, end: LocalDate): List<CheckInRecord> {
        return recordRepository.getRecordsByDateRange(
            start.format(formatter),
            end.format(formatter)
        ).first()
    }

    private fun calculateProjectProgress(
        tasks: List<DailyTask>,
        records: List<CheckInRecord>
    ): List<Pair<String, Int>> {
        val taskNameById = tasks.associate { it.id to it.taskName }
        return records
            .filter { it.value != null && taskNameById.containsKey(it.taskId) }
            .groupBy { taskNameById[it.taskId].orEmpty() }
            .map { (name, taskRecords) -> name to taskRecords.sumOf { it.value ?: 0 } }
            .sortedByDescending { it.second }
    }

    fun getDailyCompletionData(): List<Pair<String, Float>> = dailyCompletionRates.value

    fun getProjectProgressData(): List<Pair<String, Int>> = projectProgressData.value

    private fun clearStatistics() {
        _weeklyRecords.value = emptyList()
        _monthlyRecords.value = emptyList()
        _weeklyCompletionRate.value = 0f
        _monthlyCompletionRate.value = 0f
        _streakDays.value = 0
        _dailyCompletionRates.value = emptyList()
        _projectProgressData.value = emptyList()
        _heatmapDays.value = emptyList()
        _weeklyComparison.value = null
        _monthlyComparison.value = null
        _monthlyReview.value = null
        _yearlyReview.value = null
        _shareCardText.value = null
        _healthAggregate.value = null
    }

    private fun LocalDate.dayLabel(): String = when (dayOfWeek.value) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }
}
