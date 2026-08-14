package com.checkin.app.data.crash

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CrashLogRecorderTest {

    @Test
    fun `recordCrash writes crash file`() {
        val context = RuntimeEnvironment.getApplication()
        val recorder = CrashLogRecorder(context)

        recorder.recordCrash("main", IllegalStateException("test crash"))

        val files = recorder.crashLogFiles()
        assertEquals(1, files.size)
        val content = files.first().readText()
        assertTrue(content.contains("IllegalStateException: test crash"))
        assertTrue(content.contains("线程: main"))
    }

    @Test
    fun `recordCrash keeps only newest logs`() {
        val context = RuntimeEnvironment.getApplication()
        val recorder = CrashLogRecorder(context)

        // 写 12 份 → 保留 10
        repeat(12) {
            recorder.recordCrash("main", RuntimeException("crash"))
        }

        assertTrue(recorder.crashLogFiles().size <= 10)
    }

    @Test
    fun `clear removes all logs`() {
        val context = RuntimeEnvironment.getApplication()
        val recorder = CrashLogRecorder(context)

        recorder.recordCrash("main", RuntimeException("x"))
        recorder.clear()

        assertTrue(recorder.crashLogFiles().isEmpty())
    }
}
