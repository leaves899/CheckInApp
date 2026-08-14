package com.checkin.app.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.checkin.app.MainActivity
import com.checkin.app.R
import com.checkin.app.data.database.dao.CheckInRecordDao
import com.checkin.app.data.database.dao.DailyTaskDao
import com.checkin.app.data.database.dao.PlanTemplateDao
import com.checkin.app.domain.widget.CheckInWidgetData
import com.checkin.app.domain.widget.CheckInWidgetDataCalculator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * 桌面小部件：展示今日完成率、任务进度与连续打卡。
 *
 * 点击小部件打开应用；数据在 [onUpdate] 中异步查询（goAsync + IO 协程）。
 */
@AndroidEntryPoint
class CheckInWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var templateDao: PlanTemplateDao

    @Inject
    lateinit var taskDao: DailyTaskDao

    @Inject
    lateinit var recordDao: CheckInRecordDao

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        widgetScope.launch {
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
                val data = CheckInWidgetDataCalculator.build(tasks, records, today)

                appWidgetIds.forEach { appWidgetId ->
                    appWidgetManager.updateAppWidget(
                        appWidgetId,
                        buildRemoteViews(context, data)
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildRemoteViews(context: Context, data: CheckInWidgetData): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_check_in)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pending)

        val percent = (data.completionRate * 100).toInt()
        views.setTextViewText(
            R.id.widget_rate,
            "今日完成 " + percent + "% (" + percent + "/100)"
        )
        views.setTextViewText(
            R.id.widget_progress_text,
            if (data.isTrainingDay) {
                "任务 " + data.completedCount + "/" + data.totalCount
            } else {
                "今天是休息日 😴"
            }
        )
        views.setProgressBar(
            R.id.widget_progress,
            if (data.totalCount > 0) data.totalCount else 100,
            if (data.totalCount > 0) data.completedCount else 0,
            false
        )
        views.setTextViewText(
            R.id.widget_streak,
            "🔥 连续打卡 " + data.streakDays + " 天"
        )
        return views
    }
}
