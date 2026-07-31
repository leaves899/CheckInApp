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
        val usedIds = mutableSetOf<Long>()
        val tasksToInsert = mutableListOf<DailyTask>()

        newTasks.forEach { newTask ->
            val match = existingTasks.firstOrNull { oldTask ->
                !oldTask.isArchived &&
                    oldTask.id !in usedIds &&
                    oldTask.dayOfWeek == newTask.dayOfWeek &&
                    oldTask.taskType == newTask.taskType &&
                    oldTask.unit == newTask.unit &&
                    oldTask.taskName.trim().equals(newTask.taskName.trim(), ignoreCase = true)
            }

            if (match != null) {
                usedIds += match.id
                update(
                    newTask.copy(
                        id = match.id,
                        templateId = templateId,
                        stableKey = match.stableKey,
                        isArchived = false
                    )
                )
            } else {
                tasksToInsert += newTask.copy(
                    id = 0,
                    templateId = templateId,
                    isArchived = false
                )
            }
        }

        existingTasks
            .filter { !it.isArchived && it.id !in usedIds }
            .forEach { update(it.copy(isArchived = true)) }

        if (tasksToInsert.isNotEmpty()) {
            insertAll(tasksToInsert)
        }
    }
}
