package com.checkin.app.domain.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.checkin.app.MainActivity

/**
 * 提醒接收器
 * 接收定时提醒并显示通知
 */
class ReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val CHANNEL_ID = "checkin_reminder"
        private const val CHANNEL_NAME = "打卡提醒"
        private const val NOTIFICATION_ID = 1001
    }

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("type") ?: "default"

        // 创建通知渠道
        createNotificationChannel(context)

        // 构建通知
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(getTitle(type))
            .setContentText(getContentText(type))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(createPendingIntent(context))
            .build()

        // 显示通知
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * 创建通知渠道
     */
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

    /**
     * 获取通知标题
     */
    private fun getTitle(type: String): String {
        return when (type) {
            "morning" -> "🌅 早安！今日训练计划"
            "evening" -> "🌙 晚安！检查今日完成情况"
            else -> "打卡提醒"
        }
    }

    /**
     * 获取通知内容
     */
    private fun getContentText(type: String): String {
        return when (type) {
            "morning" -> "新的一天开始了，准备好完成今日训练目标了吗？"
            "evening" -> "今天还有未完成的任务，赶紧去打卡吧！"
            else -> "别忘了完成今日的训练任务"
        }
    }

    /**
     * 创建点击通知后的跳转意图
     */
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
