package com.checkin.app.data.backup

import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 自动备份策略（纯逻辑，无 Android 依赖）。
 *
 * 定义备份文件名格式与保留策略：按时保留最近 [DEFAULT_KEEP_COUNT] 份，
 * 超出部分按修改时间删除最旧的。
 */
object AutoBackupPolicy {

    /** 默认保留的备份份数。 */
    const val DEFAULT_KEEP_COUNT = 7

    private val formatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    /** 备份文件名：auto-backup-20260815-103000.json */
    fun fileName(now: LocalDateTime): String =
        "auto-backup-" + now.format(formatter) + ".json"

    /**
     * 计算应删除的旧备份（按最后修改时间升序，保留最新 [keepCount] 份）。
     * @return 需要删除的文件列表
     */
    fun filesToDelete(files: List<File>, keepCount: Int): List<File> {
        if (files.size <= keepCount) return emptyList()
        return files
            .sortedBy { it.lastModified() }
            .take(files.size - keepCount)
    }
}
