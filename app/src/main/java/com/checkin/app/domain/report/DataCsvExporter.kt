package com.checkin.app.domain.report

import com.checkin.app.data.model.BodyMetric
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TrainingGoal

/**
 * 数据导出器（纯逻辑，RFC 4180 CSV，无 Android 依赖）。
 *
 * 提供打卡记录/身体指标/训练目标三种 CSV 导出。
 */
object DataCsvExporter {

    /** 转义 CSV 字段（含逗号/引号/换行时加引号）。 */
    fun escape(field: String): String =
        if (field.contains(',') || field.contains('"') || field.contains('\n')) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else {
            field
        }

    /**
     * 打卡记录全量 CSV。
     * 列：日期,任务,类型,数值,完成,备注
     */
    fun recordsCsv(
        records: List<CheckInRecord>,
        tasksById: Map<Long, DailyTask>
    ): String {
        val sb = StringBuilder()
        sb.append("日期,任务,类型,数值,完成,备注\n")
        records.sortedBy { it.date }.forEach { record ->
            val task = tasksById[record.taskId]
            sb.append(escape(record.date)).append(',')
                .append(escape(task?.taskName ?: "已删除任务#" + record.taskId)).append(',')
                .append(escape(task?.taskType ?: "")).append(',')
                .append(record.value ?: "").append(',')
                .append(if (record.isCompleted) "是" else "否").append(',')
                .append(escape(record.note ?: "")).append('\n')
        }
        return sb.toString()
    }

    /** 身体指标 CSV。列：日期,体重(kg),体脂(%). */
    fun bodyMetricsCsv(metrics: List<BodyMetric>): String {
        val sb = StringBuilder()
        sb.append("日期,体重(kg),体脂(%)\n")
        metrics.sortedBy { it.date }.forEach { metric ->
            sb.append(escape(metric.date)).append(',')
                .append(metric.weightKg ?: "").append(',')
                .append(metric.bodyFatPercent ?: "").append('\n')
        }
        return sb.toString()
    }

    /** 训练目标 CSV。列：标题,分类,目标值,单位,开始日期,截止日期,已达成. */
    fun goalsCsv(goals: List<TrainingGoal>): String {
        val sb = StringBuilder()
        sb.append("标题,分类,目标值,单位,开始日期,截止日期,已达成\n")
        goals.forEach { goal ->
            sb.append(escape(goal.title)).append(',')
                .append(goal.category.name).append(',')
                .append(goal.targetValue).append(',')
                .append(escape(goal.unit ?: "")).append(',')
                .append(goal.startDate).append(',')
                .append(goal.deadline ?: "").append(',')
                .append(if (goal.isAchieved) "是" else "否").append('\n')
        }
        return sb.toString()
    }
}
