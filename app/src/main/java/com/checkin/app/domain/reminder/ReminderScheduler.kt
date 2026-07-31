package com.checkin.app.domain.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/** 管理早晚独立的每日提醒。 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val MORNING_REMINDER_ID = 0
        private const val EVENING_REMINDER_ID = 1
    }

    fun scheduleDailyReminders(
        morningEnabled: Boolean,
        morningTime: String,
        eveningEnabled: Boolean,
        eveningTime: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (morningEnabled) {
            scheduleReminder(alarmManager, morningTime, "morning", MORNING_REMINDER_ID)
        } else {
            cancelReminder(alarmManager, "morning", MORNING_REMINDER_ID)
        }

        if (eveningEnabled) {
            scheduleReminder(alarmManager, eveningTime, "evening", EVENING_REMINDER_ID)
        } else {
            cancelReminder(alarmManager, "evening", EVENING_REMINDER_ID)
        }
    }

    /** 兼容旧调用：默认开启早晚提醒。 */
    fun scheduleDailyReminders(
        morningTime: String = "08:00",
        eveningTime: String = "21:00"
    ) {
        scheduleDailyReminders(
            morningEnabled = true,
            morningTime = morningTime,
            eveningEnabled = true,
            eveningTime = eveningTime
        )
    }

    fun cancelAllReminders() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelReminder(alarmManager, "morning", MORNING_REMINDER_ID)
        cancelReminder(alarmManager, "evening", EVENING_REMINDER_ID)
    }

    private fun scheduleReminder(
        alarmManager: AlarmManager,
        time: String,
        type: String,
        requestCode: Int
    ) {
        val (hour, minute) = parseTime(time)
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(Calendar.getInstance())) add(Calendar.DAY_OF_MONTH, 1)
        }

        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent(type, requestCode)
        )
    }

    private fun cancelReminder(alarmManager: AlarmManager, type: String, requestCode: Int) {
        alarmManager.cancel(pendingIntent(type, requestCode))
    }

    private fun pendingIntent(type: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("type", type)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun parseTime(time: String): Pair<Int, Int> {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return hour to minute
    }
}
