package com.checkin.app

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.checkin.app.data.initializer.DefaultTemplateInitializer
import com.checkin.app.data.database.dao.ReminderSettingDao
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.prefs.LanguageRepository
import com.checkin.app.domain.reminder.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 打卡助手应用类
 * 使用Hilt进行依赖注入
 */
@HiltAndroidApp
class CheckInApp : Application() {

    @Inject
    lateinit var defaultTemplateInitializer: DefaultTemplateInitializer

    @Inject
    lateinit var reminderSettingDao: ReminderSettingDao

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    @Inject
    lateinit var languageRepository: LanguageRepository

    override fun onCreate() {
        super.onCreate()
        defaultTemplateInitializer.initializeIfNeeded()
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            val setting = reminderSettingDao.getReminderSettingOnce() ?: ReminderSetting(
                morningTime = "08:00",
                eveningTime = "21:00",
                isEnabled = true,
                morningEnabled = true,
                eveningEnabled = true
            ).also { reminderSettingDao.insert(it) }
            reminderScheduler.scheduleDailyReminders(
                morningEnabled = setting.morningEnabled,
                morningTime = setting.morningTime,
                eveningEnabled = setting.eveningEnabled,
                eveningTime = setting.eveningTime
            )
        }
    }
}
