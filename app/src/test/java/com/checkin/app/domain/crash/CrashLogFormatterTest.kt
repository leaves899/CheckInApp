package com.checkin.app.domain.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDateTime

class CrashLogFormatterTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun `fileName contains timestamp`() {
        val name = CrashLogFormatter.fileName(LocalDateTime.of(2026, 8, 15, 10, 30))

        assertTrue(name.startsWith("crash-"))
        assertTrue(name.endsWith(".log"))
        assertTrue(name.contains("20260815-103000"))
    }

    @Test
    fun `format includes time thread and exception`() {
        val text = CrashLogFormatter.format(
            1_752_000_000_000L, "main",
            IllegalStateException("boom")
        )

        assertTrue(text.contains("=== CheckInApp Crash Report ==="))
        assertTrue(text.contains("线程: main"))
        assertTrue(text.contains("IllegalStateException: boom"))
        assertTrue(text.contains("堆栈:"))
    }

    @Test
    fun `stackTrace truncates to max lines`() {
        val text = CrashLogFormatter.stackTrace(RuntimeException("x"), maxLines = 3)

        assertTrue(text.lineSequence().count() <= 3)
    }

    @Test
    fun `filesToDelete keeps newest`() {
        val files = (1..5).map { index ->
            tmpFolder.newFile("crash-$index.log").apply { setLastModified(index * 1000L) }
        }

        val toDelete = CrashLogFormatter.filesToDelete(files, keepCount = 3)

        assertEquals(2, toDelete.size)
        assertTrue(toDelete.contains(files[0]))
        assertTrue(!toDelete.contains(files[4]))
    }

    @Test
    fun `filesToDelete empty within limit`() {
        val files = (1..2).map { tmpFolder.newFile("crash-$it.log") }

        assertTrue(CrashLogFormatter.filesToDelete(files, keepCount = 5).isEmpty())
    }
}
