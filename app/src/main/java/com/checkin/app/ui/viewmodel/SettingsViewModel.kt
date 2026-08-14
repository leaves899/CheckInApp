package com.checkin.app.ui.viewmodel

import android.content.Context
import android.content.ContentResolver
import android.net.Uri
import android.content.res.Configuration
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.backup.AutoBackupScheduler
import com.checkin.app.data.backup.BackupService
import com.checkin.app.data.crash.CrashLogRecorder
import com.checkin.app.data.database.dao.ReminderSettingDao
import com.checkin.app.domain.backup.EncryptedBackupCodec
import com.checkin.app.data.prefs.CycleRepository
import com.checkin.app.data.prefs.LanguageCode
import com.checkin.app.data.prefs.LanguageRepository
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.repository.BodyMetricRepository
import com.checkin.app.data.repository.GoalRepository
import com.checkin.app.data.repository.RecordRepository
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.reminder.ReminderScheduler
import com.checkin.app.domain.report.CsvReportGenerator
import com.checkin.app.domain.report.DataCsvExporter
import com.checkin.app.domain.signal.DataGenerationSignal
import com.checkin.app.domain.theme.ThemePalettes
import com.checkin.app.viewmodel.AUTO_BACKUP_KEY
import com.checkin.app.viewmodel.BACKUP_PASSWORD_KEY
import com.checkin.app.viewmodel.BIOMETRIC_LOCK_KEY
import com.checkin.app.viewmodel.DARK_MODE_KEY
import com.checkin.app.viewmodel.THEME_KEY
import com.checkin.app.viewmodel.settingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

/** 设置视图模型，管理提醒、外观和本地数据操作状态。 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val reminderSettingDao: ReminderSettingDao,
    private val reminderScheduler: ReminderScheduler,
    private val backupService: BackupService,
    private val dataGenerationSignal: DataGenerationSignal,
    private val templateRepository: TemplateRepository,
    private val recordRepository: RecordRepository,
    private val languageRepository: LanguageRepository,
    private val cycleRepository: CycleRepository,
    private val autoBackupScheduler: AutoBackupScheduler,
    private val crashLogRecorder: CrashLogRecorder,
    private val bodyMetricRepository: BodyMetricRepository,
    private val goalRepository: GoalRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _morningReminderEnabled = MutableStateFlow(true)
    val morningReminderEnabled: StateFlow<Boolean> = _morningReminderEnabled.asStateFlow()

    private val _eveningReminderEnabled = MutableStateFlow(true)
    val eveningReminderEnabled: StateFlow<Boolean> = _eveningReminderEnabled.asStateFlow()

    private val _morningTime = MutableStateFlow("08:00")
    val morningTime: StateFlow<String> = _morningTime.asStateFlow()

    private val _eveningTime = MutableStateFlow("21:00")
    val eveningTime: StateFlow<String> = _eveningTime.asStateFlow()

    private val isSystemDark: Boolean = run {
        val nightModeFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        nightModeFlags == Configuration.UI_MODE_NIGHT_YES
    }

    private val _darkModeEnabled = MutableStateFlow(isSystemDark)
    val darkModeEnabled: StateFlow<Boolean> = _darkModeEnabled.asStateFlow()

    private val _languageCode = MutableStateFlow(LanguageCode.SYSTEM)
    val languageCode: StateFlow<String> = _languageCode.asStateFlow()

    private val _cycleConfig = MutableStateFlow("")
    val cycleConfig: StateFlow<String> = _cycleConfig.asStateFlow()

    private val _autoBackupEnabled = MutableStateFlow(false)
    val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    private val _themeId = MutableStateFlow("default")
    val themeId: StateFlow<String> = _themeId.asStateFlow()

    private val _backupPassword = MutableStateFlow("")
    val backupPassword: StateFlow<String> = _backupPassword.asStateFlow()

    private val _biometricLockEnabled = MutableStateFlow(false)
    val biometricLockEnabled: StateFlow<Boolean> = _biometricLockEnabled.asStateFlow()

    private val _crashLogCount = MutableStateFlow(0)
    val crashLogCount: StateFlow<Int> = _crashLogCount.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val setting = reminderSettingDao.getReminderSettingOnce()
            if (setting != null) {
                _morningReminderEnabled.value = setting.morningEnabled
                _eveningReminderEnabled.value = setting.eveningEnabled
                _morningTime.value = setting.morningTime
                _eveningTime.value = setting.eveningTime
                reminderScheduler.scheduleDailyReminders(
                    morningEnabled = setting.morningEnabled,
                    morningTime = setting.morningTime,
                    eveningEnabled = setting.eveningEnabled,
                    eveningTime = setting.eveningTime
                )
            }

            try {
                val prefs = context.settingsDataStore.data.first()
                _darkModeEnabled.value = prefs[DARK_MODE_KEY] ?: isSystemDark
                _autoBackupEnabled.value = prefs[AUTO_BACKUP_KEY] ?: false
                _themeId.value = prefs[THEME_KEY] ?: "default"
                _backupPassword.value = prefs[BACKUP_PASSWORD_KEY] ?: ""
                _biometricLockEnabled.value = prefs[BIOMETRIC_LOCK_KEY] ?: false
            } catch (_: Exception) {
                _darkModeEnabled.value = isSystemDark
            }

            _languageCode.value = languageRepository.languageCode.first()
            _cycleConfig.value = cycleRepository.config.first()
        }
    }

    /** 设置主题色 id（非法值忽略）。 */
    fun setTheme(themeId: String) {
        if (!ThemePalettes.isValid(themeId)) return
        viewModelScope.launch {
            context.settingsDataStore.edit { it[THEME_KEY] = themeId }
            _themeId.value = themeId
        }
    }

    /** 切换生物识别锁。 */
    fun toggleBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            context.settingsDataStore.edit { it[BIOMETRIC_LOCK_KEY] = enabled }
            _biometricLockEnabled.value = enabled
        }
    }

    /** 刷新崩溃日志数量。 */
    fun refreshCrashLogs() {
        _crashLogCount.value = crashLogRecorder.crashLogFiles().size
    }

    /** 崩溃日志合并内容（最新在前）。 */
    fun crashLogContents(): String = crashLogRecorder.crashLogFiles()
        .joinToString("\n---\n") { it.readText() }

    /** 清除崩溃日志。 */
    fun clearCrashLogs() {
        crashLogRecorder.clear()
        refreshCrashLogs()
    }

    /** 设置加密备份密码（空 = 关闭加密，自动备份写明文）。 */
    fun setBackupPassword(password: String) {
        viewModelScope.launch {
            context.settingsDataStore.edit { it[BACKUP_PASSWORD_KEY] = password }
            _backupPassword.value = password
        }
    }

    /** 导入加密备份：解密后复用 [importBackup] 校验/恢复流程。 */
    fun importEncryptedBackup(uri: Uri, resolver: ContentResolver, password: String) {
        viewModelScope.launch {
            try {
                val encrypted = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: error("无法打开备份文件")
                }
                val json = try {
                    EncryptedBackupCodec.decrypt(encrypted, password)
                } catch (e: Exception) {
                    _message.value = "解密失败：密码错误或文件已损坏"
                    return@launch
                }
                val result = withContext(Dispatchers.IO) { backupService.importJson(json) }
                refreshAfterImport()
                dataGenerationSignal.notifyDataChanged()
                val recoveryHint = result.recoveryFilePath?.let { "（已自动保存恢复快照）" }.orEmpty()
                _message.value = "加密备份恢复成功$recoveryHint"
            } catch (e: Exception) {
                _message.value = "加密备份恢复失败: " + e.message
            }
        }
    }

    /** 切换自动备份：开启时调度每日备份，关闭时取消。 */
    fun toggleAutoBackup(enabled: Boolean) {
        viewModelScope.launch {
            context.settingsDataStore.edit { it[AUTO_BACKUP_KEY] = enabled }
            _autoBackupEnabled.value = enabled
            if (enabled) {
                autoBackupScheduler.schedule()
            } else {
                autoBackupScheduler.cancel()
            }
        }
    }

    /** 设置语言（system/zh/en），随后由 MainActivity 重建应用新 locale。 */
    fun setLanguage(code: String) {
        viewModelScope.launch {
            languageRepository.setLanguage(code)
            _languageCode.value = code
        }
    }

    /** 保存训练周期（阶段配置 + 从今天开始）。 */
    fun saveCycle(configText: String) {
        viewModelScope.launch {
            cycleRepository.saveCycle(configText, LocalDate.now().toString())
            _cycleConfig.value = configText
            _message.value = "训练周期已保存"
        }
    }

    /** 清除训练周期配置。 */
    fun clearCycle() {
        viewModelScope.launch {
            cycleRepository.clearCycle()
            _cycleConfig.value = ""
            _message.value = "训练周期已清除"
        }
    }

    fun toggleMorningReminder(enabled: Boolean) {
        _morningReminderEnabled.value = enabled
        persistReminderSetting()
    }

    fun toggleEveningReminder(enabled: Boolean) {
        _eveningReminderEnabled.value = enabled
        persistReminderSetting()
    }

    fun setMorningTime(time: String) {
        _morningTime.value = time
        persistReminderSetting()
    }

    fun setEveningTime(time: String) {
        _eveningTime.value = time
        persistReminderSetting()
    }

    private fun persistReminderSetting() {
        viewModelScope.launch {
            try {
                val morningEnabled = _morningReminderEnabled.value
                val eveningEnabled = _eveningReminderEnabled.value
                reminderSettingDao.insert(
                    ReminderSetting(
                        morningTime = _morningTime.value,
                        eveningTime = _eveningTime.value,
                        isEnabled = morningEnabled || eveningEnabled,
                        morningEnabled = morningEnabled,
                        eveningEnabled = eveningEnabled
                    )
                )
                reminderScheduler.scheduleDailyReminders(
                    morningEnabled = morningEnabled,
                    morningTime = _morningTime.value,
                    eveningEnabled = eveningEnabled,
                    eveningTime = _eveningTime.value
                )
            } catch (e: Exception) {
                _message.value = "提醒设置保存失败: ${e.message}"
            }
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        _darkModeEnabled.value = enabled
        viewModelScope.launch {
            context.settingsDataStore.edit { prefs -> prefs[DARK_MODE_KEY] = enabled }
        }
    }

    fun showMessage(message: String) {
        _message.value = message
    }

    fun clearMessage() {
        _message.value = null
    }

    fun exportBackup(uri: Uri, resolver: ContentResolver) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) { backupService.exportJson() }
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri)?.use { output ->
                        output.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开备份文件")
                }
                _message.value = "数据备份已导出"
            } catch (e: Exception) {
                _message.value = "数据备份失败: ${e.message}"
            }
        }
    }

    /** 导出本周打卡周报（CSV）。 */
    fun exportWeeklyReport(uri: Uri, resolver: ContentResolver) {
        viewModelScope.launch {
            try {
                val csv = withContext(Dispatchers.IO) { buildWeeklyReportCsv() }
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri)?.use { output ->
                        output.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开导出文件")
                }
                _message.value = "周报已导出"
            } catch (e: Exception) {
                _message.value = "周报导出失败: ${e.message}"
            }
        }
    }

    /** 导出打卡记录全量 CSV。 */
    fun exportRecordsCsv(uri: Uri, resolver: ContentResolver) {
        viewModelScope.launch {
            try {
                val csv = withContext(Dispatchers.IO) {
                    val records = recordRepository.getAllRecordsOnce()
                    val tasks = templateRepository.getAllTasksOnce()
                    DataCsvExporter.recordsCsv(records, tasks.associateBy { it.id })
                }
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri)?.use { output ->
                        output.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开导出文件")
                }
                _message.value = "打卡记录已导出"
            } catch (e: Exception) {
                _message.value = "导出失败: " + e.message
            }
        }
    }

    /** 导出身体指标 CSV。 */
    fun exportBodyMetricsCsv(uri: Uri, resolver: ContentResolver) {
        viewModelScope.launch {
            try {
                val csv = withContext(Dispatchers.IO) {
                    DataCsvExporter.bodyMetricsCsv(bodyMetricRepository.getAllMetricsOnce())
                }
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri)?.use { output ->
                        output.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开导出文件")
                }
                _message.value = "身体指标已导出"
            } catch (e: Exception) {
                _message.value = "导出失败: " + e.message
            }
        }
    }

    /** 导出训练目标 CSV。 */
    fun exportGoalsCsv(uri: Uri, resolver: ContentResolver) {
        viewModelScope.launch {
            try {
                val csv = withContext(Dispatchers.IO) {
                    DataCsvExporter.goalsCsv(goalRepository.getAllGoalsOnce())
                }
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri)?.use { output ->
                        output.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开导出文件")
                }
                _message.value = "训练目标已导出"
            } catch (e: Exception) {
                _message.value = "导出失败: " + e.message
            }
        }
    }

    private suspend fun buildWeeklyReportCsv(): String {
        val today = LocalDate.now()
        val weekStart = today.minusDays(today.dayOfWeek.value - 1L)
        // 多模板并行：周报覆盖所有启用模板的任务
        val templates = templateRepository.getActiveTemplatesOnce()
        val tasks = templates.flatMap { template ->
            templateRepository.getTasksByTemplateOnce(template.id)
        }
        val tasksByDay = tasks.groupBy { it.dayOfWeek }
        val records = recordRepository
            .getRecordsByDateRange(weekStart.toString(), weekStart.plusDays(6).toString())
            .first()
        return CsvReportGenerator.generateWeeklyReport(weekStart, tasksByDay, records)
    }

    fun importBackup(uri: Uri, resolver: ContentResolver) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: error("无法打开备份文件")
                }
                // Validates fully before replace; writes recovery snapshot first.
                val result = withContext(Dispatchers.IO) { backupService.importJson(json) }
                refreshAfterImport()
                // Force Home/Statistics to re-read after the data replacement.
                dataGenerationSignal.notifyDataChanged()
                val recoveryHint = result.recoveryFilePath?.let {
                    "（已自动保存恢复快照）"
                }.orEmpty()
                _message.value = "数据恢复成功$recoveryHint，首页与提醒已刷新"
            } catch (e: Exception) {
                // Failed validation/import must not wipe existing data.
                _message.value = "数据恢复失败，现有数据未改动: ${e.message}"
            }
        }
    }

    /** Reload reminder UI state and reschedule alarms after a successful import. */
    private suspend fun refreshAfterImport() {
        val setting = reminderSettingDao.getReminderSettingOnce()
        if (setting != null) {
            _morningReminderEnabled.value = setting.morningEnabled
            _eveningReminderEnabled.value = setting.eveningEnabled
            _morningTime.value = setting.morningTime
            _eveningTime.value = setting.eveningTime
            reminderScheduler.scheduleDailyReminders(
                setting.morningEnabled,
                setting.morningTime,
                setting.eveningEnabled,
                setting.eveningTime
            )
        } else {
            _morningReminderEnabled.value = false
            _eveningReminderEnabled.value = false
            reminderScheduler.cancelAllReminders()
        }
    }
}
