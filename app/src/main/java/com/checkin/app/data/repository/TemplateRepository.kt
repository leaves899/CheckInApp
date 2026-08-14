package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.DailyTaskDao
import com.checkin.app.data.database.dao.PlanTemplateDao
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 模板仓库
 * 管理计划模板和每日任务的数据操作
 */
@Singleton
class TemplateRepository @Inject constructor(
    private val templateDao: PlanTemplateDao,
    private val taskDao: DailyTaskDao
) {

    /**
     * 获取所有活跃模板
     */
    fun getActiveTemplates(): Flow<List<PlanTemplate>> {
        return templateDao.getActiveTemplates()
    }

    fun getCurrentTemplate(): Flow<PlanTemplate?> = templateDao.getCurrentTemplate()

    suspend fun getCurrentTemplateOnce(): PlanTemplate? = templateDao.getCurrentTemplateOnce()

    /** 一次性获取全部启用模板（多模板并行时使用）。 */
    suspend fun getActiveTemplatesOnce(): List<PlanTemplate> =
        templateDao.getActiveTemplates().first()

    /**
     * 获取所有模板
     */
    fun getAllTemplates(): Flow<List<PlanTemplate>> {
        return templateDao.getAllTemplates()
    }

    suspend fun getAllTemplatesOnce(): List<PlanTemplate> = templateDao.getAllTemplatesOnce()

    /**
     * 根据ID获取模板
     */
    suspend fun getTemplateById(id: Long): PlanTemplate? {
        return templateDao.getTemplateById(id)
    }

    /**
     * 插入模板
     */
    suspend fun insertTemplate(template: PlanTemplate): Long {
        return templateDao.insert(template)
    }

    /**
     * 更新模板
     */
    suspend fun updateTemplate(template: PlanTemplate) {
        templateDao.update(template)
    }

    /**
     * 启用模板（多模板并行：不清除其他已启用模板）。
     */
    suspend fun activateTemplate(templateId: Long) {
        templateDao.activate(templateId)
    }

    /** 停用单个模板。 */
    suspend fun deactivateTemplate(templateId: Long) {
        templateDao.deactivate(templateId)
    }

    /**
     * 删除模板
     */
    suspend fun deleteTemplate(template: PlanTemplate) {
        templateDao.delete(template)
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

    suspend fun replaceTasksPreservingHistory(templateId: Long, tasks: List<DailyTask>) {
        val existing = taskDao.getAllTasksByTemplateOnce(templateId)
        taskDao.replaceTasksPreservingHistory(templateId, existing, tasks)
    }

    suspend fun getAllTasksOnce(): List<DailyTask> = taskDao.getAllTasksOnce()

    suspend fun getTasksByTemplateOnce(templateId: Long): List<DailyTask> =
        taskDao.getTasksByTemplateOnce(templateId)
}
