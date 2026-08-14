package com.checkin.app.data.backup

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.model.BodyMetric
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.model.TrainingGoal
import com.checkin.app.data.model.WeeklySummary

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val templates: List<PlanTemplate>,
    val tasks: List<DailyTask>,
    val records: List<CheckInRecord>,
    val weeklySummaries: List<WeeklySummary>,
    val reminderSetting: ReminderSetting?,
    val goals: List<TrainingGoal> = emptyList(),
    val bodyMetrics: List<BodyMetric> = emptyList()
)
