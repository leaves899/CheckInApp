package com.checkin.app.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDateTime

class AutoBackupPolicyTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun `fileName contains timestamp suffix`() {
        val name = AutoBackupPolicy.fileName(LocalDateTime.of(2026, 8, 15, 10, 30))

        assertTrue(name.startsWith("auto-backup-"))
        assertTrue(name.endsWith(".json"))
        assertTrue(name.contains("20260815-103000"))
    }

    @Test
    fun `filesToDelete keeps newest files`() {
        val files = (1..5).map { index ->
            tmpFolder.newFile("auto-backup-$index.json").apply {
                setLastModified(index.toLong() * 1000)
            }
        }

        val toDelete = AutoBackupPolicy.filesToDelete(files, keepCount = 3)

        assertEquals(2, toDelete.size)
        // 删除的是修改时间最早的两个
        assertTrue(toDelete.contains(files[0]))
        assertTrue(toDelete.contains(files[1]))
        assertTrue(!toDelete.contains(files[4]))
    }

    @Test
    fun `filesToDelete returns empty when within limit`() {
        val files = (1..3).map { tmpFolder.newFile("auto-backup-$it.json") }

        assertTrue(AutoBackupPolicy.filesToDelete(files, keepCount = 3).isEmpty())
        assertTrue(AutoBackupPolicy.filesToDelete(files, keepCount = 10).isEmpty())
    }

    @Test
    fun `filesToDelete handles empty list`() {
        assertTrue(AutoBackupPolicy.filesToDelete(emptyList(), keepCount = 3).isEmpty())
    }
}
