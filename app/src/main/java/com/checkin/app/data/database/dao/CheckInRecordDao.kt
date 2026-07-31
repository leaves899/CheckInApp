package com.checkin.app.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.checkin.app.data.model.CheckInRecord
import kotlinx.coroutines.flow.Flow

/**
 * 打卡记录数据访问对象
 */
@Dao
interface CheckInRecordDao {

    @Query("SELECT * FROM check_in_records WHERE date = :date ORDER BY completedAt DESC")
    fun getRecordsByDate(date: String): Flow<List<CheckInRecord>>

    @Query("SELECT * FROM check_in_records WHERE taskId = :taskId AND date = :date")
    suspend fun getRecordByTaskAndDate(taskId: Long, date: String): CheckInRecord?

    @Query("SELECT * FROM check_in_records WHERE date BETWEEN :startDate AND :endDate ORDER BY date")
    fun getRecordsByDateRange(startDate: String, endDate: String): Flow<List<CheckInRecord>>

    @Query("SELECT * FROM check_in_records WHERE taskId = :taskId ORDER BY date DESC")
    fun getRecordsByTask(taskId: Long): Flow<List<CheckInRecord>>

    @Insert
    suspend fun insert(record: CheckInRecord): Long

    @Insert
    suspend fun insertAll(records: List<CheckInRecord>)

    @Update
    suspend fun update(record: CheckInRecord)

    @Delete
    suspend fun delete(record: CheckInRecord)

    @Query("SELECT * FROM check_in_records ORDER BY date, taskId")
    suspend fun getAllRecordsOnce(): List<CheckInRecord>

    @Query("DELETE FROM check_in_records")
    suspend fun deleteAll()
}
