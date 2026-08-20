package com.checkin.app.domain.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.checkin.app.MainActivity
import com.checkin.app.data.database.dao.CheckInRecordDao
import com.checkin.app.data.database.dao.DailyTaskDao
import com.checkin.app.data.database.dao.PlanTemplateDao
import com.checkin.app.domain.stats.StatsCalculator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * 提醒接收器
 * 接收定时提醒并显示通知；内容包含今日任务进度（v2.1 提醒增强）。
 */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var templateDao: PlanTemplateDao

    @Inject
    lateinit var taskDao: DailyTaskDao

    @Inject
    lateinit var recordDao: CheckInRecordDao

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        private const val CHANNEL_ID = "checkin_reminder"
        private const val CHANNEL_NAME = "打卡提醒"
        private const val NOTIFICATION_ID = 1001
    }

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("type") ?: "default"
        val pendingResult = goAsync()
        scope.launch {
            try {
                val today = LocalDate.now()
                val templates = templateDao.getActiveTemplates().first()
                val tasks = mutableListOf<com.checkin.app.data.model.DailyTask>()
                for (template in templates) {
                    tasks += taskDao.getTasksByTemplateAndDay(
                        template.id, today.dayOfWeek.value
                    ).first()
                }
                val records = recordDao.getRecordsByDate(today.toString()).first()
                val stats = StatsCalculator.calculateDailyStats(
                    today, tasks.groupBy { it.dayOfWeek }, records
                )
                showNotification(context, type, stats.completedTasks, stats.totalTasks)
            } catch (e: Exception) {
                showNotification(context, type, 0, 0)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(
        context: Context,
        type: String,
        completed: Int,
        total: Int
    ) {
        createNotificationChannel(context)

        val title: String
        val text: String
        when (type) {
            "morning" -> {
                title = ReminderMessageBuilder.morningTitle()
                text = ReminderMessageBuilder.morningMessage(completed, total)
            }
            "evening" -> {
                title = ReminderMessageBuilder.eveningTitle()
                text = ReminderMessageBuilder.eveningMessage(completed, total)
            }
            "test" -> {
                title = ReminderMessageBuilder.testTitle()
                text = ReminderMessageBuilder.testMessage()
            }
            else -> {
                title = "打卡提醒"
                text = ReminderMessageBuilder.defaultMessage()
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(createPendingIntent(context))
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "每日打卡提醒"
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    private fun createPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
