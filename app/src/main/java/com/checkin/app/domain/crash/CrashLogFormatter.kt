package com.checkin.app.domain.crash

import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 崩溃日志格式化（纯逻辑，无 Android 依赖）。
 */
object CrashLogFormatter {

    /** 默认保留的崩溃日志份数。 */
    const val DEFAULT_KEEP_COUNT = 10

    private val formatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    /** 崩溃日志文件名：crash-20260815-103000.log */
    fun fileName(now: LocalDateTime): String =
        "crash-" + now.format(formatter) + ".log"

    /**
     * 格式化崩溃日志文本。
     */
    fun format(timestampMillis: Long, threadName: String, throwable: Throwable): String {
        val sb = StringBuilder()
        sb.append("=== CheckInApp Crash Report ===\n")
        sb.append("时间: ").append(java.time.Instant.ofEpochMilli(timestampMillis)).append('\n')
        sb.append("线程: ").append(threadName).append('\n')
        sb.append("异常: ").append(throwable.javaClass.name).append(": ").append(throwable.message).append('\n')
        sb.append("堆栈:\n").append(stackTrace(throwable))
        return sb.toString()
    }

    /** 异常堆栈（截断到 [maxLines] 行）。 */
    fun stackTrace(throwable: Throwable, maxLines: Int = 200): String {
        val writer = StringWriter()
        throwable.printStackTrace(PrintWriter(writer))
        return writer.toString()
            .lineSequence()
            .take(maxLines)
            .joinToString("\n")
    }

    /** 保留最近 [keepCount] 份，返回应删除的旧日志。 */
    fun filesToDelete(files: List<File>, keepCount: Int): List<File> {
        if (files.size <= keepCount) return emptyList()
        return files
            .sortedBy { it.lastModified() }
            .take(files.size - keepCount)
    }
}
