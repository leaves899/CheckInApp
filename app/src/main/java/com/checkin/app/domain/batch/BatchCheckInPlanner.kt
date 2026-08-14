package com.checkin.app.domain.batch

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.domain.checkin.CheckInLogic
import com.checkin.app.domain.stats.StatsCalculator

/**
 * 批量打卡规划器（纯逻辑，无 Android 依赖）。
 *
 * 为一组任务生成“补全”记录：未完成任务按类型自动完成——
 * CHECKBOX 直接勾选；NUMBER/TIMER 填入目标值（值 ≥ 目标即完成）。
 * 已有记录且已完成的任务跳过（不覆盖用户已有打卡），
 * 数字/计时任务缺少目标值时无法自动完成，同样跳过。
 */
object BatchCheckInPlanner {

    /**
     * 规划批量补全记录。
     *
     * @param tasks 待处理的任务列表
     * @param existingRecords 按 taskId 索引的已有打卡记录
     * @param date 打卡日期（yyyy-MM-dd）
     * @param nowMillis 当前时间戳（写入 completedAt）
     * @return 需要写入数据库的记录列表；可能为空
     */
    fun planCompletion(
        tasks: List<DailyTask>,
        existingRecords: Map<Long, CheckInRecord>,
        date: String,
        nowMillis: Long
    ): List<CheckInRecord> = tasks.mapNotNull { task ->
        val existing = existingRecords[task.id]
        // 已完成的任务跳过，不覆盖已有打卡
        if (existing != null && StatsCalculator.isTaskCompleted(task, existing)) {
            return@mapNotNull null
        }
        // 数字/计时任务必须有目标值才能自动完成
        val isNumeric = task.taskType == "NUMBER" || task.taskType == "TIMER"
        if (isNumeric && task.targetValue == null) {
            return@mapNotNull null
        }
        CheckInLogic.buildRecord(
            task = task,
            taskId = task.id,
            date = date,
            existingRecord = existing,
            value = if (isNumeric) task.targetValue else null,
            isCompleted = true,
            nowMillis = nowMillis
        )
    }
}