package com.checkin.app.domain.plan

import java.time.LocalDate

/** 训练周期的一个阶段。 */
data class CyclePhase(
    val name: String,
    val weeks: Int
) {
    init {
        require(weeks > 0) { "阶段周数必须大于0" }
    }
}

/** 周期进度结果。 */
data class CycleProgress(
    val currentPhaseIndex: Int,
    val currentPhase: CyclePhase?,
    val weekInCycle: Int,
    val totalWeeks: Int,
    val weekInPhase: Int,
    val progress: Float,
    val daysLeft: Long
) {
    val hasPhase: Boolean get() = currentPhase != null
    val isComplete: Boolean get() = weekInCycle > totalWeeks
}

/**
 * 训练周期计算器（纯逻辑，无 Android 依赖）。
 *
 * 将训练计划划分为若干阶段（如“增肌期 4 周 → 减脂期 4 周”），
 * 根据开始日期与今天计算当前阶段、周期内周数与进度。
 */
object TrainingCycleCalculator {

    /** 解析配置文本："增肌期:4,减脂期:4" → 阶段列表；空/非法段忽略。 */
    fun parseConfig(raw: String): List<CyclePhase> {
        if (raw.isBlank()) return emptyList()
        return raw.split(",")
            .mapNotNull { segment ->
                val parts = segment.trim().split(":")
                if (parts.size != 2) return@mapNotNull null
                val weeks = parts[1].trim().toIntOrNull() ?: return@mapNotNull null
                val name = parts[0].trim()
                if (name.isEmpty() || weeks <= 0) null else CyclePhase(name, weeks)
            }
    }

    /** 阶段列表 → 配置文本。 */
    fun formatConfig(phases: List<CyclePhase>): String =
        phases.joinToString(",") { it.name + ":" + it.weeks }

    /**
     * 计算周期进度。
     * @param phases 阶段列表（空时返回空进度）
     * @param startDate 周期开始日期
     * @param today 今天
     */
    fun progress(
        phases: List<CyclePhase>,
        startDate: LocalDate,
        today: LocalDate
    ): CycleProgress {
        if (phases.isEmpty()) {
            return CycleProgress(
                currentPhaseIndex = 0,
                currentPhase = null,
                weekInCycle = 0,
                totalWeeks = 0,
                weekInPhase = 0,
                progress = 0f,
                daysLeft = 0L
            )
        }
        val totalWeeks = phases.sumOf { it.weeks }
        val daysSinceStart = today.toEpochDay() - startDate.toEpochDay()
        val weekInCycle = if (daysSinceStart < 0) 1 else (daysSinceStart / 7).toInt() + 1

        if (weekInCycle > totalWeeks) {
            return CycleProgress(
                currentPhaseIndex = phases.lastIndex,
                currentPhase = phases.last(),
                weekInCycle = weekInCycle,
                totalWeeks = totalWeeks,
                weekInPhase = phases.last().weeks,
                progress = 1f,
                daysLeft = 0L
            )
        }

        var accumulated = 0
        var index = 0
        for ((i, phase) in phases.withIndex()) {
            if (weekInCycle <= accumulated + phase.weeks) {
                index = i
                break
            }
            accumulated += phase.weeks
        }
        val phase = phases[index]
        val weekInPhase = weekInCycle - accumulated
        return CycleProgress(
            currentPhaseIndex = index,
            currentPhase = phase,
            weekInCycle = weekInCycle,
            totalWeeks = totalWeeks,
            weekInPhase = weekInPhase,
            progress = (weekInCycle.toFloat() / totalWeeks).coerceIn(0f, 1f),
            daysLeft = (totalWeeks * 7L - daysSinceStart).coerceAtLeast(0L)
        )
    }
}
