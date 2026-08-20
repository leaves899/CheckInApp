package com.checkin.app.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.checkin.app.data.database.AppDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class ImportResult(
    val recoveryFilePath: String?
)

/**
 * Local backup export/import. Import always fully validates via [BackupCodec]
 * before any destructive write; a recovery snapshot is written first.
 */
@Singleton
class BackupService @Inject constructor(
    private val database: AppDatabase,
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = BackupCodec.CURRENT_SCHEMA_VERSION
        const val RECOVERY_DIR = "backup-recovery"
    }

    suspend fun exportJson(): String {
        val payload = database.withTransaction {
            BackupPayload(
                schemaVersion = CURRENT_SCHEMA_VERSION,
                exportedAt = System.currentTimeMillis(),
                templates = database.planTemplateDao().getAllTemplatesOnce(),
                tasks = database.dailyTaskDao().getAllTasksOnce(),
                records = database.checkInRecordDao().getAllRecordsOnce(),
                weeklySummaries = database.weeklySummaryDao().getAllSummariesOnce(),
                reminderSetting = database.reminderSettingDao().getReminderSettingOnce(),
                goals = database.trainingGoalDao().getAllGoalsOnce(),
                bodyMetrics = database.bodyMetricDao().getAllMetricsOnce()
            )
        }
        return BackupCodec.toJson(payload)
    }

    /**
     * Validate [json], write a recovery snapshot of current data, then replace DB.
     * Validation failures never touch the database. Room transactions roll back on apply errors.
     */
    suspend fun importJson(json: String): ImportResult {
        // Fail fast with no DB mutation.
        val payload = BackupCodec.parseAndValidate(json)

        val recoveryJson = exportJson()
        val recoveryPath = writeRecoverySnapshot(recoveryJson)

        database.withTransaction {
            applyPayload(payload)
        }
        return ImportResult(recoveryFilePath = recoveryPath)
    }

    /**
     * Apply a pre-validated payload. Package-visible for tests with fakes.
     */
    internal suspend fun applyPayload(payload: BackupPayload) {
        val templateDao = database.planTemplateDao()
        val taskDao = database.dailyTaskDao()
        val recordDao = database.checkInRecordDao()
        val summaryDao = database.weeklySummaryDao()
        val reminderDao = database.reminderSettingDao()
        val goalDao = database.trainingGoalDao()
        val bodyMetricDao = database.bodyMetricDao()

        recordDao.deleteAll()
        taskDao.deleteAll()
        templateDao.deleteAll()
        summaryDao.deleteAll()
        reminderDao.deleteAll()
        goalDao.deleteAll()
        bodyMetricDao.deleteAll()

        if (payload.templates.isNotEmpty()) templateDao.insertAll(payload.templates)
        if (payload.tasks.isNotEmpty()) taskDao.insertAll(payload.tasks)
        if (payload.records.isNotEmpty()) recordDao.insertAll(payload.records)
        if (payload.weeklySummaries.isNotEmpty()) summaryDao.insertAll(payload.weeklySummaries)
        payload.reminderSetting?.let { reminderDao.insert(it) }
        if (payload.goals.isNotEmpty()) goalDao.insertAll(payload.goals)
        if (payload.bodyMetrics.isNotEmpty()) bodyMetricDao.insertAll(payload.bodyMetrics)
        // 多模板并行：原样保留备份中的 isActive 状态，不再强制单 active
    }

    private fun writeRecoverySnapshot(json: String): String {
        val dir = File(context.filesDir, RECOVERY_DIR).apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val file = File(dir, "pre-import-recovery-$stamp.json")
        file.writeText(json, Charsets.UTF_8)
        return file.absolutePath
    }
}
