package com.checkin.app.data.backup

import android.app.Application
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AutoBackupControllerTest {

    @Test
    fun `runAutoBackup writes json file`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val backupService = mockk<BackupService>(relaxed = true)
        coEvery { backupService.exportJson() } returns "{\"schemaVersion\":1}"
        val controller = AutoBackupController(context, backupService)

        val path = controller.runAutoBackup()

        assertNotNull(path)
        val file = File(path!!)
        assertTrue(file.exists())
        assertTrue(file.parentFile!!.name == AutoBackupController.BACKUP_DIR)
    }

    @Test
    fun `runAutoBackup with password writes encrypted file`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val backupService = mockk<BackupService>(relaxed = true)
        coEvery { backupService.exportJson() } returns "{\"schemaVersion\":1}"
        val controller = AutoBackupController(context, backupService)

        val path = controller.runAutoBackup(encryptionPassword = "secret")

        assertNotNull(path)
        val content = File(path!!).readText()
        assertTrue(com.checkin.app.domain.backup.EncryptedBackupCodec.isEncrypted(content))
        assertTrue(!content.contains("schemaVersion"))
    }

    @Test
    fun `runAutoBackup keeps only newest backups`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val backupService = mockk<BackupService>(relaxed = true)
        coEvery { backupService.exportJson() } returns "{}"
        val controller = AutoBackupController(context, backupService)

        val dir = File(context.filesDir, AutoBackupController.BACKUP_DIR)
        dir.mkdirs()
        (1..10).forEach { index ->
            File(dir, "auto-backup-2026010" + index + "-000000.json").writeText("old")
        }
        val path = controller.runAutoBackup()

        assertNotNull(path)
        val remaining = dir.listFiles()!!.filter { it.name.startsWith("auto-backup-") }
        assertTrue(remaining.size <= AutoBackupPolicy.DEFAULT_KEEP_COUNT)
    }
}
