package com.checkin.app.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.checkin.app.data.model.WeeklySummary
import kotlinx.coroutines.flow.Flow

/**
 * 每周总结数据访问对象
 */
@Dao
interface WeeklySummaryDao {

    @Query("SELECT * FROM weekly_summaries WHERE year = :year ORDER BY weekNumber DESC")
    fun getSummariesByYear(year: Int): Flow<List<WeeklySummary>>

    @Query("SELECT * FROM weekly_summaries WHERE year = :year AND weekNumber = :weekNumber")
    suspend fun getSummaryByWeek(year: Int, weekNumber: Int): WeeklySummary?

    @Query("SELECT * FROM weekly_summaries ORDER BY year DESC, weekNumber DESC LIMIT 1")
    suspend fun getLatestSummary(): WeeklySummary?

    @Query("SELECT * FROM weekly_summaries ORDER BY year, weekNumber")
    suspend fun getAllSummariesOnce(): List<WeeklySummary>

    @Insert
    suspend fun insert(summary: WeeklySummary): Long

    @Insert
    suspend fun insertAll(summaries: List<WeeklySummary>)

    @Update
    suspend fun update(summary: WeeklySummary)

    @Delete
    suspend fun delete(summary: WeeklySummary)

    @Query("DELETE FROM weekly_summaries")
    suspend fun deleteAll()
}
