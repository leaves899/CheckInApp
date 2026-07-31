package com.checkin.app.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.checkin.app.data.model.DailyTask
import kotlinx.coroutines.flow.Flow

/**
 * 每日任务数据访问对象
 */
@Dao
interface DailyTaskDao {

    @Query("SELECT * FROM daily_tasks WHERE templateId = :templateId AND dayOfWeek = :dayOfWeek AND isArchived = 0 ORDER BY sortOrder")
    fun getTasksByTemplateAndDay(templateId: Long, dayOfWeek: Int): Flow<List<DailyTask>>

    @Query("SELECT * FROM daily_tasks WHERE templateId = :templateId AND isArchived = 0 ORDER BY dayOfWeek, sortOrder")
    fun getTasksByTemplate(templateId: Long): Flow<List<DailyTask>>

    @Query("SELECT * FROM daily_tasks WHERE templateId = :templateId ORDER BY dayOfWeek, sortOrder")
    suspend fun getAllTasksByTemplateOnce(templateId: Long): List<DailyTask>

    @Query("SELECT * FROM daily_tasks WHERE templateId = :templateId AND isArchived = 0 ORDER BY dayOfWeek, sortOrder")
    suspend fun getTasksByTemplateOnce(templateId: Long): List<DailyTask>

    @Query("SELECT * FROM daily_tasks ORDER BY templateId, dayOfWeek, sortOrder")
    suspend fun getAllTasksOnce(): List<DailyTask>

    @Query("SELECT * FROM daily_tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): DailyTask?

    @Query("SELECT * FROM daily_tasks WHERE id IN (:ids)")
    suspend fun getTasksByIds(ids: List<Long>): List<DailyTask>

    @Insert
    suspend fun insert(task: DailyTask): Long

    @Insert
    suspend fun insertAll(tasks: List<DailyTask>)

    @Update
    suspend fun update(task: DailyTask)

    @Delete
    suspend fun delete(task: DailyTask)

    @Query("DELETE FROM daily_tasks WHERE templateId = :templateId")
    suspend fun deleteByTemplate(templateId: Long)

    @Query("DELETE FROM daily_tasks")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceTasksPreservingHistory(
        templateId: Long,
        existingTasks: List<DailyTask>,
        newTasks: List<DailyTask>
    ) {
        val merge = com.checkin.app.domain.task.TaskHistoryMerge.merge(
            templateId = templateId,
            existingTasks = existingTasks,
            newTasks = newTasks
        )
        merge.toUpdate.forEach { update(it) }
        merge.toArchive.forEach { update(it) }
        if (merge.toInsert.isNotEmpty()) {
            insertAll(merge.toInsert)
        }
    }
}
