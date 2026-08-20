package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.CheckInRecordDao
import com.checkin.app.data.model.CheckInRecord
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 记录仓库
 * 管理打卡记录的数据操作
 */
@Singleton
class RecordRepository @Inject constructor(
    private val recordDao: CheckInRecordDao
) {

    /**
     * 获取指定日期的所有记录
     */
    fun getRecordsByDate(date: String): Flow<List<CheckInRecord>> {
        return recordDao.getRecordsByDate(date)
    }

    /**
     * 获取今日记录
     */
    fun getTodayRecords(): Flow<List<CheckInRecord>> {
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        return recordDao.getRecordsByDate(today)
    }

    /**
     * 获取任务在指定日期的记录
     */
    suspend fun getRecordByTaskAndDate(taskId: Long, date: String): CheckInRecord? {
        return recordDao.getRecordByTaskAndDate(taskId, date)
    }

    /**
     * 获取日期范围内的记录
     */
    fun getRecordsByDateRange(startDate: String, endDate: String): Flow<List<CheckInRecord>> {
        return recordDao.getRecordsByDateRange(startDate, endDate)
    }

    /**
     * 获取任务的所有记录
     */
    fun getRecordsByTask(taskId: Long): Flow<List<CheckInRecord>> {
        return recordDao.getRecordsByTask(taskId)
    }

    /** 一次性获取全部记录（成就/统计聚合使用）。 */
    suspend fun getAllRecordsOnce(): List<CheckInRecord> = recordDao.getAllRecordsOnce()

    /**
     * 插入打卡记录
     */
    suspend fun insertRecord(record: CheckInRecord): Long {
        return recordDao.insert(record)
    }

    /**
     * 更新打卡记录
     */
    suspend fun updateRecord(record: CheckInRecord) {
        recordDao.update(record)
    }

    /**
     * 删除打卡记录
     */
    suspend fun deleteRecord(record: CheckInRecord) {
        recordDao.delete(record)
    }

}
