package com.checkin.app.data.backup

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 执行自动备份：导出 JSON → 写入应用私有目录 → 按策略清理旧备份。
 */
@Singleton
class AutoBackupController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupService: BackupService
) {
    companion object {
        const val BACKUP_DIR = "auto-backup"
    }

    /** 执行一次自动备份，返回备份文件路径；失败返回 null（不影响现有数据）。 */
    suspend fun runAutoBackup(): String? {
        return try {
            val json = backupService.exportJson()
            val dir = File(context.filesDir, BACKUP_DIR).apply { mkdirs() }
            val file = File(
                dir,
                AutoBackupPolicy.fileName(java.time.LocalDateTime.now())
            )
            file.writeText(json, Charsets.UTF_8)
            cleanup(dir)
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    /** 保留最近 [AutoBackupPolicy.DEFAULT_KEEP_COUNT] 份，删除更旧的。 */
    private fun cleanup(dir: File) {
        val files = dir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("auto-backup-") }
            .orEmpty()
        AutoBackupPolicy.filesToDelete(files, AutoBackupPolicy.DEFAULT_KEEP_COUNT)
            .forEach { it.delete() }
    }
}
