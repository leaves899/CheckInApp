package com.checkin.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 每周总结实体
 * 存储每周的训练总结数据
 */
@Entity(tableName = "weekly_summaries")
data class WeeklySummary(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekNumber: Int,                 // 第几周
    val year: Int,                       // 年份
    val waistCm: Float?,                 // 腰围
    val weightKg: Float?,                // 体重
    val bestPushUp: Int?,                // 俯卧撑最佳成绩
    val bestPlank: Int?,                 // 平板支撑最长时间
    val totalRunKm: Float?,              // 跑步累计距离
    val completionRate: Float,           // 完成率
    val note: String?                    // 改进点
)
