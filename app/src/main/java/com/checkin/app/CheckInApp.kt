package com.checkin.app

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.checkin.app.data.initializer.DefaultTemplateInitializer
import com.checkin.app.data.backup.AutoBackupScheduler
import com.checkin.app.data.crash.CrashLogRecorder
import com.checkin.app.data.database.dao.ReminderSettingDao
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.prefs.LanguageRepository
import com.checkin.app.domain.reminder.ReminderScheduler
import com.checkin.app.viewmodel.AUTO_BACKUP_KEY
import com.checkin.app.viewmodel.settingsDataStore
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.first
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

    @Inject
    lateinit var autoBackupScheduler: AutoBackupScheduler

    @Inject
    lateinit var crashLogRecorder: CrashLogRecorder

    override fun onCreate() {
        super.onCreate()
        defaultTemplateInitializer.initializeIfNeeded()
        crashLogRecorder.install()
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
        // 自动备份（若用户开启）：恢复/变更后重新调度每日备份
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            val enabled = settingsDataStore.data.first()[AUTO_BACKUP_KEY] ?: false
            if (enabled) autoBackupScheduler.schedule() else autoBackupScheduler.cancel()
        }
    }
}
