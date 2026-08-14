package com.checkin.app.domain.checkin

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.domain.stats.StatsCalculator

/**
 * Pure check-in record construction for checkbox and numeric tasks.
 */
object CheckInLogic {

    fun buildRecord(
        task: DailyTask?,
        taskId: Long,
        date: String,
        existingRecord: CheckInRecord?,
        value: Int?,
        isCompleted: Boolean?,
        nowMillis: Long,
        photoPath: String? = null
    ): CheckInRecord {
        val newValue = when (task?.taskType) {
            "NUMBER", "TIMER" -> value
            "CHECKBOX" -> existingRecord?.value
            else -> value ?: existingRecord?.value
        }
        val newCompletedState = if (task?.taskType == "NUMBER" || task?.taskType == "TIMER") {
            val candidate = CheckInRecord(
                id = existingRecord?.id ?: 0,
                taskId = taskId,
                date = date,
                value = newValue,
                note = existingRecord?.note,
                photoPath = photoPath ?: existingRecord?.photoPath,
                completedAt = nowMillis,
                isCompleted = false
            )
            StatsCalculator.isTaskCompleted(task, candidate)
        } else {
            isCompleted ?: !(existingRecord?.isCompleted ?: false)
        }

        return CheckInRecord(
            id = existingRecord?.id ?: 0,
            taskId = taskId,
            date = date,
            value = newValue,
            note = existingRecord?.note,
            photoPath = photoPath ?: existingRecord?.photoPath,
            completedAt = if (newCompletedState) nowMillis else 0L,
            isCompleted = newCompletedState
        )
    }
}
