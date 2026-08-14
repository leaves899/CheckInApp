package com.checkin.app.di

import android.content.Context
import androidx.room.Room
import com.checkin.app.data.database.AppDatabase
import com.checkin.app.data.database.dao.BodyMetricDao
import com.checkin.app.data.database.dao.CheckInRecordDao
import com.checkin.app.data.database.dao.DailyTaskDao
import com.checkin.app.data.database.dao.PlanTemplateDao
import com.checkin.app.data.database.dao.ReminderSettingDao
import com.checkin.app.data.database.dao.TrainingGoalDao
import com.checkin.app.data.database.dao.WeeklySummaryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * 数据库依赖注入模块
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "checkin_database"
        ).addMigrations(
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6
        ).build()
    }

    @Provides
    fun providePlanTemplateDao(database: AppDatabase): PlanTemplateDao {
        return database.planTemplateDao()
    }

    @Provides
    fun provideDailyTaskDao(database: AppDatabase): DailyTaskDao {
        return database.dailyTaskDao()
    }

    @Provides
    fun provideCheckInRecordDao(database: AppDatabase): CheckInRecordDao {
        return database.checkInRecordDao()
    }

    @Provides
    fun provideWeeklySummaryDao(database: AppDatabase): WeeklySummaryDao {
        return database.weeklySummaryDao()
    }

    @Provides
    fun provideReminderSettingDao(database: AppDatabase): ReminderSettingDao {
        return database.reminderSettingDao()
    }

    @Provides
    fun provideTrainingGoalDao(database: AppDatabase): TrainingGoalDao {
        return database.trainingGoalDao()
    }

    @Provides
    fun provideBodyMetricDao(database: AppDatabase): BodyMetricDao {
        return database.bodyMetricDao()
    }
}
