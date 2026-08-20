package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.BodyMetricDao
import com.checkin.app.data.model.BodyMetric
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 身体指标仓库。
 */
@Singleton
class BodyMetricRepository @Inject constructor(
    private val bodyMetricDao: BodyMetricDao
) {

    fun getAllMetrics(): Flow<List<BodyMetric>> = bodyMetricDao.getAllMetrics()

    suspend fun getAllMetricsOnce(): List<BodyMetric> = bodyMetricDao.getAllMetricsOnce()

    suspend fun getByDate(date: String): BodyMetric? = bodyMetricDao.getByDate(date)

    /** 新增或更新指定日期的指标。 */
    suspend fun upsert(metric: BodyMetric) {
        val existing = bodyMetricDao.getByDate(metric.date)
        if (existing == null) {
            bodyMetricDao.insert(metric)
        } else {
            bodyMetricDao.update(
                metric.copy(
                    id = existing.id,
                    weightKg = metric.weightKg ?: existing.weightKg,
                    bodyFatPercent = metric.bodyFatPercent ?: existing.bodyFatPercent
                )
            )
        }
    }

    suspend fun delete(metric: BodyMetric) {
        bodyMetricDao.delete(metric)
    }
}
