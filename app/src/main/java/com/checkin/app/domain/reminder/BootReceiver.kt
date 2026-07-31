package com.checkin.app.domain.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.checkin.app.data.database.dao.ReminderSettingDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var reminderSettingDao: ReminderSettingDao
    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reminderSettingDao.getReminderSettingOnce()?.let { setting ->
                    reminderScheduler.scheduleDailyReminders(
                        morningEnabled = setting.morningEnabled,
                        morningTime = setting.morningTime,
                        eveningEnabled = setting.eveningEnabled,
                        eveningTime = setting.eveningTime
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
