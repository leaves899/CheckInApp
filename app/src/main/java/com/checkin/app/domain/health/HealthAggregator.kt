package com.checkin.app.domain.health

import com.checkin.app.data.model.BodyMetric

/**
 * 健康聚合器（纯逻辑，无 Android 依赖）。
 *
 * 聚合每日体重/体脂记录，计算变化趋势并生成健康概览摘要。
 */
object HealthAggregator {

    /** 健康聚合结果。 */
    data class HealthAggregate(
        val latestWeightKg: Float?,
        val weightChange: Float?,
        val latestBodyFat: Float?,
        val bodyFatChange: Float?,
        val hasTrendData: Boolean,
        val summary: String
    )

    /**
     * 聚合健康数据。
     * @param metrics 身体指标（按日期任意顺序）
     * @param weeklyRate 当前训练完成率（0..1，用于摘要点评）
     */
    fun aggregate(metrics: List<BodyMetric>, weeklyRate: Float): HealthAggregate {
        if (metrics.isEmpty()) {
            return HealthAggregate(
                latestWeightKg = null,
                weightChange = null,
                latestBodyFat = null,
                bodyFatChange = null,
                hasTrendData = false,
                summary = "暂无健康数据，在设置中记录体重/体脂后查看趋势"
            )
        }
        val sorted = metrics.sortedBy { it.date }
        val weights = sorted.mapNotNull { it.weightKg }
        val bodyFats = sorted.mapNotNull { it.bodyFatPercent }
        val latestWeight = weights.lastOrNull()
        val latestBodyFat = bodyFats.lastOrNull()
        val weightChange = if (weights.size >= 2) latestWeight!! - weights.first() else null
        val fatChange = if (bodyFats.size >= 2) latestBodyFat!! - bodyFats.first() else null

        val summary = buildSummary(
            latestWeightKg = latestWeight,
            weightChange = weightChange,
            latestBodyFat = latestBodyFat,
            bodyFatChange = fatChange,
            weeklyRate = weeklyRate,
            recordCount = metrics.size
        )
        return HealthAggregate(
            latestWeightKg = latestWeight,
            weightChange = weightChange,
            latestBodyFat = latestBodyFat,
            bodyFatChange = fatChange,
            hasTrendData = weights.size >= 2 || bodyFats.size >= 2,
            summary = summary
        )
    }

    private fun buildSummary(
        latestWeightKg: Float?,
        weightChange: Float?,
        latestBodyFat: Float?,
        bodyFatChange: Float?,
        weeklyRate: Float,
        recordCount: Int
    ): String {
        val sb = StringBuilder()
        sb.append("已记录 ").append(recordCount).append(" 条健康数据。")
        val metricSummaries = buildList {
            latestWeightKg?.let { weight ->
                add(
                    if (weightChange != null) {
                        "体重 ${formatChange(weightChange)}（现 ${formatFloat(weight)} kg）"
                    } else {
                        "当前体重 ${formatFloat(weight)} kg"
                    }
                )
            }
            latestBodyFat?.let { fat ->
                add(
                    if (bodyFatChange != null) {
                        "体脂 ${formatChange(bodyFatChange)}（现 ${formatFloat(fat)}%）"
                    } else {
                        "当前体脂 ${formatFloat(fat)}%"
                    }
                )
            }
        }
        if (metricSummaries.isNotEmpty()) sb.append(metricSummaries.joinToString("，"))
        sb.append(trainingNote(weeklyRate))
        return sb.toString()
    }

    private fun formatChange(change: Float): String =
        if (change >= 0) "+" + String.format("%.1f", change) else String.format("%.1f", change)

    private fun formatFloat(value: Float?): String = value?.let { String.format("%.1f", it) } ?: "-"

    private fun trainingNote(weeklyRate: Float): String = when {
        weeklyRate >= 0.8f -> "训练节奏良好，继续保持 💪"
        weeklyRate >= 0.5f -> "训练略有波动，稳住节奏"
        else -> "训练偏少，建议增加打卡频率"
    }
}
