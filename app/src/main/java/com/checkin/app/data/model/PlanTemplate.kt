package com.checkin.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 计划模板实体
 * 存储训练计划模板
 */
@Entity(tableName = "plan_templates")
data class PlanTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                    // "减脂增肌跑步版"
    val description: String,             // 模板描述
    val markdownContent: String,         // 完整Markdown内容
    val createdAt: Long,                 // 创建时间戳
    val isActive: Boolean = true         // 是否启用
)
