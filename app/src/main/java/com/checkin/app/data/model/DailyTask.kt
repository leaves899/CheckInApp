package com.checkin.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import java.util.UUID

/**
 * 每日任务实体
 * 存储每天的训练任务
 */
@Entity(
    tableName = "daily_tasks",
    foreignKeys = [ForeignKey(
        entity = PlanTemplate::class,
        parentColumns = ["id"],
        childColumns = ["templateId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index(value = ["templateId"]),
        Index(value = ["stableKey"], unique = true)
    ]
)
data class DailyTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val dayOfWeek: Int,                  // 1-7（周一到周日）
    val taskName: String,                // "俯卧撑"
    val taskType: String,                // CHECKBOX / NUMBER / TIMER
    val unit: String?,                   // "个"、"km"、"秒"
    val targetValue: Int?,               // 目标值
    val sortOrder: Int,                  // 排序顺序
    val description: String?,            // 动作说明
    @ColumnInfo(defaultValue = "OTHER")
    val category: TaskCategory = TaskCategory.OTHER,
    @ColumnInfo(defaultValue = "")
    val stableKey: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "0")
    val isArchived: Boolean = false
)
