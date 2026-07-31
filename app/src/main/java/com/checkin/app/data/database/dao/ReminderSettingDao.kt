package com.checkin.app.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.checkin.app.data.model.ReminderSetting
import kotlinx.coroutines.flow.Flow

/**
 * 提醒设置数据访问对象
 */
@Dao
interface ReminderSettingDao {

    @Query("SELECT * FROM reminder_settings WHERE id = 1")
    fun getReminderSetting(): Flow<ReminderSetting?>

    @Query("SELECT * FROM reminder_settings WHERE id = 1")
    suspend fun getReminderSettingOnce(): ReminderSetting?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(setting: ReminderSetting)

    @Update
    suspend fun update(setting: ReminderSetting)

    @Query("DELETE FROM reminder_settings")
    suspend fun deleteAll()
}
