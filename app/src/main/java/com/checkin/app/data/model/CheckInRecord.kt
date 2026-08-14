package com.checkin.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 打卡记录实体
 * 存储每日打卡记录
 */
@Entity(
    tableName = "check_in_records",
    foreignKeys = [ForeignKey(
        entity = DailyTask::class,
        parentColumns = ["id"],
        childColumns = ["taskId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["taskId"])]
)
data class CheckInRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val date: String,                    // "2026-06-08"
    val value: Int?,                     // 填写的数字
    val note: String?,                   // 备注
    val photoPath: String? = null,       // 打卡照片本地路径（filesDir/checkin_photos/ 下）
    val completedAt: Long,               // 完成时间戳
    val isCompleted: Boolean = false
)
