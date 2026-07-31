package com.checkin.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

/**
 * 提醒设置实体
 * 存储每日提醒时间设置
 */
@Entity(tableName = "reminder_settings")
data class ReminderSetting(
    @PrimaryKey val id: Long = 1,
    val morningTime: String,             // "08:00"
    val eveningTime: String,             // "21:00"
    val isEnabled: Boolean = true,       // 兼容旧版本的总开关
    @ColumnInfo(defaultValue = "1")
    val morningEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "1")
    val eveningEnabled: Boolean = true
)
