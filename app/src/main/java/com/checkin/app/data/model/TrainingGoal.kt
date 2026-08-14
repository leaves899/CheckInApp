package com.checkin.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 训练目标实体（v1.3 目标与成就）。
 *
 * 目标按任务分类聚合打卡数值自动累计进度（如“跑步累计100公里”），
 * 可设截止日期；达成状态可自动判定，也允许手动标记。
 */
@Entity(tableName = "training_goals")
data class TrainingGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,                    // 目标名称
    val category: TaskCategory,           // 关联分类（力量/跑步/核心/其他）
    val targetValue: Int,                 // 目标值
    val unit: String?,                    // 单位（km/个/次/天 等）
    val startDate: String,                // 开始日期 yyyy-MM-dd
    val deadline: String?,                // 截止日期（可空）
    val createdAt: Long,                  // 创建时间戳
    val isAchieved: Boolean = false       // 是否已达成
)
