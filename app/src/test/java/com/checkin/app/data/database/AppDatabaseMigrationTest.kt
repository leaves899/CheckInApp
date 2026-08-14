package com.checkin.app.data.database

import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class AppDatabaseMigrationTest {
    @Test
    fun `v2 to v3 migration adds task and reminder columns`() {
        val database = mockk<SupportSQLiteDatabase>(relaxed = true)

        AppDatabase.MIGRATION_2_3.migrate(database)

        verify { database.execSQL("ALTER TABLE daily_tasks ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'") }
        verify { database.execSQL("ALTER TABLE daily_tasks ADD COLUMN stableKey TEXT NOT NULL DEFAULT ''") }
        verify { database.execSQL("ALTER TABLE daily_tasks ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0") }
        verify { database.execSQL("ALTER TABLE reminder_settings ADD COLUMN morningEnabled INTEGER NOT NULL DEFAULT 1") }
        verify { database.execSQL("ALTER TABLE reminder_settings ADD COLUMN eveningEnabled INTEGER NOT NULL DEFAULT 1") }
    }

    @Test
    fun `v3 to v4 migration adds photoPath column to check_in_records`() {
        val database = mockk<SupportSQLiteDatabase>(relaxed = true)

        AppDatabase.MIGRATION_3_4.migrate(database)

        verify { database.execSQL("ALTER TABLE check_in_records ADD COLUMN photoPath TEXT") }
    }
}
