package com.checkin.app.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.checkin.app.data.database.dao.BodyMetricDao
import com.checkin.app.data.database.dao.CheckInRecordDao
import com.checkin.app.data.database.dao.DailyTaskDao
import com.checkin.app.data.database.dao.PlanTemplateDao
import com.checkin.app.data.database.dao.ReminderSettingDao
import com.checkin.app.data.database.dao.TrainingGoalDao
import com.checkin.app.data.database.dao.WeeklySummaryDao
import com.checkin.app.data.model.BodyMetric
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.model.TrainingGoal
import com.checkin.app.data.model.WeeklySummary

@Database(
    entities = [
        PlanTemplate::class,
        DailyTask::class,
        CheckInRecord::class,
        WeeklySummary::class,
        ReminderSetting::class,
        TrainingGoal::class,
        BodyMetric::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(TaskCategoryConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun planTemplateDao(): PlanTemplateDao
    abstract fun dailyTaskDao(): DailyTaskDao
    abstract fun checkInRecordDao(): CheckInRecordDao
    abstract fun weeklySummaryDao(): WeeklySummaryDao
    abstract fun reminderSettingDao(): ReminderSettingDao
    abstract fun trainingGoalDao(): TrainingGoalDao
    abstract fun bodyMetricDao(): BodyMetricDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_daily_tasks_templateId` " +
                        "ON `daily_tasks` (`templateId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_check_in_records_taskId` " +
                        "ON `check_in_records` (`taskId`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_tasks ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'")
                db.execSQL("ALTER TABLE daily_tasks ADD COLUMN stableKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE daily_tasks ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE daily_tasks SET stableKey = 'legacy-' || id WHERE stableKey = ''")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_tasks_stableKey` " +
                        "ON `daily_tasks` (`stableKey`)"
                )

                db.execSQL(
                    "ALTER TABLE reminder_settings " +
                        "ADD COLUMN morningEnabled INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE reminder_settings " +
                        "ADD COLUMN eveningEnabled INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "UPDATE reminder_settings SET morningEnabled = isEnabled, " +
                        "eveningEnabled = isEnabled"
                )

                // 旧版本可能存在多个活动模板，迁移后只保留最近创建的一个。
                db.execSQL(
                    "UPDATE plan_templates SET isActive = 0 WHERE id NOT IN " +
                        "(SELECT id FROM plan_templates WHERE isActive = 1 " +
                        "ORDER BY createdAt DESC LIMIT 1)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE check_in_records ADD COLUMN photoPath TEXT")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `training_goals` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL DEFAULT 'OTHER', " +
                        "`targetValue` INTEGER NOT NULL, " +
                        "`unit` TEXT, " +
                        "`startDate` TEXT NOT NULL, " +
                        "`deadline` TEXT, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`isAchieved` INTEGER NOT NULL DEFAULT 0)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `body_metrics` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`weightKg` REAL, " +
                        "`bodyFatPercent` REAL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_body_metrics_date` " +
                        "ON `body_metrics` (`date`)"
                )
            }
        }
    }
}
