package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.DailyTaskDao
import com.checkin.app.data.model.DailyTask
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 任务仓库
 * 管理每日任务的数据操作
 */
@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: DailyTaskDao
) {

    /**
     * 获取任务
     */
    suspend fun getTaskById(id: Long): DailyTask? {
        return taskDao.getTaskById(id)
    }

    /**
     * 批量获取任务（避免 N+1 查询）
     */
    suspend fun getTasksByIds(ids: List<Long>): List<DailyTask> {
        return taskDao.getTasksByIds(ids)
    }

    /**
     * 获取模板的所有任务
     */
    fun getTasksByTemplate(templateId: Long): Flow<List<DailyTask>> {
        return taskDao.getTasksByTemplate(templateId)
    }

    /**
     * 获取模板特定星期的任务
     */
    fun getTasksByTemplateAndDay(templateId: Long, dayOfWeek: Int): Flow<List<DailyTask>> {
        return taskDao.getTasksByTemplateAndDay(templateId, dayOfWeek)
    }

    suspend fun getAllTasksOnce(): List<DailyTask> = taskDao.getAllTasksOnce()

    /**
     * 插入任务
     */
    suspend fun insertTask(task: DailyTask): Long {
        return taskDao.insert(task)
    }

    /**
     * 批量插入任务
     */
    suspend fun insertAllTasks(tasks: List<DailyTask>) {
        taskDao.insertAll(tasks)
    }

    /**
     * 更新任务
     */
    suspend fun updateTask(task: DailyTask) {
        taskDao.update(task)
    }

    /**
     * 删除任务
     */
    suspend fun deleteTask(task: DailyTask) {
        taskDao.delete(task)
    }

    /**
     * 删除模板的所有任务
     */
    suspend fun deleteByTemplate(templateId: Long) {
        taskDao.deleteByTemplate(templateId)
    }
}
