package com.checkin.app.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.checkin.app.data.model.BodyMetric
import kotlinx.coroutines.flow.Flow

/**
 * 身体指标数据访问对象。
 */
@Dao
interface BodyMetricDao {

    @Query("SELECT * FROM body_metrics ORDER BY date DESC")
    fun getAllMetrics(): Flow<List<BodyMetric>>

    @Query("SELECT * FROM body_metrics ORDER BY date DESC")
    suspend fun getAllMetricsOnce(): List<BodyMetric>

    @Query("SELECT * FROM body_metrics WHERE date = :date")
    suspend fun getByDate(date: String): BodyMetric?

    @Insert
    suspend fun insert(metric: BodyMetric): Long

    @Insert
    suspend fun insertAll(metrics: List<BodyMetric>)

    @Update
    suspend fun update(metric: BodyMetric)

    @Delete
    suspend fun delete(metric: BodyMetric)

    @Query("DELETE FROM body_metrics")
    suspend fun deleteAll()
}
