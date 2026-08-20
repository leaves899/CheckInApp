package com.checkin.app.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 每日身体指标实体（v2.1 健康数据）。
 *
 * 每日一条：体重（kg）与体脂率（%），日期唯一。
 */
@Entity(
    tableName = "body_metrics",
    indices = [Index(value = ["date"], unique = true)]
)
data class BodyMetric(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,            // yyyy-MM-dd（唯一）
    val weightKg: Float?,        // 体重
    val bodyFatPercent: Float?   // 体脂率
)
