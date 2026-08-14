package com.checkin.app.data.crash

import android.content.Context
import com.checkin.app.domain.crash.CrashLogFormatter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本地崩溃日志记录器。
 *
 * 安装为默认未捕获异常处理器：崩溃时把时间/线程/堆栈写入应用私有目录，
 * 保留最近 [CrashLogFormatter.DEFAULT_KEEP_COUNT] 份，随后交给原处理器终止进程。
 */
@Singleton
class CrashLogRecorder @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CRASH_DIR = "crash-logs"
    }

    private val dir = File(context.filesDir, CRASH_DIR)

    /** 安装崩溃处理器（幂等：已安装则跳过）。 */
    fun install() {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current is CrashHandler) return
        Thread.setDefaultUncaughtExceptionHandler(
            CrashHandler(originalHandler = current, recorder = this)
        )
    }

    /** 记录一次崩溃（写入文件 + 清理旧日志）。 */
    internal fun recordCrash(threadName: String, throwable: Throwable) {
        try {
            dir.mkdirs()
            val file = File(dir, CrashLogFormatter.fileName(LocalDateTime.now()))
            file.writeText(
                CrashLogFormatter.format(System.currentTimeMillis(), threadName, throwable),
                Charsets.UTF_8
            )
            val files = dir.listFiles()
                ?.filter { it.isFile && it.name.startsWith("crash-") }
                .orEmpty()
            CrashLogFormatter.filesToDelete(files, CrashLogFormatter.DEFAULT_KEEP_COUNT)
                .forEach { it.delete() }
        } catch (_: Exception) {
            // 崩溃日志写入失败不干扰崩溃处理
        }
    }

    /** 崩溃日志文件列表（最新在前）。 */
    fun crashLogFiles(): List<File> = dir.listFiles()
        ?.filter { it.isFile && it.name.startsWith("crash-") }
        ?.sortedByDescending { it.lastModified() }
        .orEmpty()

    /** 清除全部崩溃日志。 */
    fun clear() {
        crashLogFiles().forEach { it.delete() }
    }

    private class CrashHandler(
        private val originalHandler: Thread.UncaughtExceptionHandler?,
        private val recorder: CrashLogRecorder
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            recorder.recordCrash(thread.name, throwable)
            originalHandler?.uncaughtException(thread, throwable)
        }
    }
}
