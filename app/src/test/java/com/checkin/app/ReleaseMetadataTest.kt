package com.checkin.app

import com.checkin.app.data.backup.AutoBackupPolicy
import com.checkin.app.data.backup.BackupCodec
import com.checkin.app.data.database.AppDatabase
import com.checkin.app.data.prefs.LanguageCode
import com.checkin.app.domain.crash.CrashLogFormatter
import com.checkin.app.domain.theme.ThemePalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 发布元数据契约：关键版本/保留策略常量在发布前必须与预期一致。
 */
class ReleaseMetadataTest {

    @Test
    fun `migrations cover schema up to v6`() {
        // 当前 schema：v6（training_goals 4→5、body_metrics 5→6）
        assertEquals(5, AppDatabase.MIGRATION_5_6.startVersion)
        assertEquals(6, AppDatabase.MIGRATION_5_6.endVersion)
        assertEquals(4, AppDatabase.MIGRATION_4_5.startVersion)
        assertEquals(5, AppDatabase.MIGRATION_4_5.endVersion)
    }

    @Test
    fun `backup schema version stays at 1`() {
        assertEquals(1, BackupCodec.CURRENT_SCHEMA_VERSION)
    }

    @Test
    fun `auto backup keeps seven copies`() {
        assertEquals(7, AutoBackupPolicy.DEFAULT_KEEP_COUNT)
    }

    @Test
    fun `crash logs keep ten entries`() {
        assertEquals(10, CrashLogFormatter.DEFAULT_KEEP_COUNT)
    }

    @Test
    fun `language codes cover system zh en`() {
        assertEquals(setOf("system", "zh", "en"), LanguageCode.SUPPORTED)
    }

    @Test
    fun `theme palettes ship with four options`() {
        assertEquals(4, ThemePalettes.ALL.size)
        assertTrue(ThemePalettes.ALL.map { it.id }.toSet().size == ThemePalettes.ALL.size)
    }
}
