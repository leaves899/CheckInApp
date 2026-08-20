package com.checkin.app.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.checkin.app.data.model.PlanTemplate
import kotlinx.coroutines.flow.Flow

/**
 * 计划模板数据访问对象
 */
@Dao
interface PlanTemplateDao {

    @Query("SELECT * FROM plan_templates WHERE isActive = 1 ORDER BY createdAt DESC")
    fun getActiveTemplates(): Flow<List<PlanTemplate>>

    @Query("SELECT * FROM plan_templates WHERE isActive = 1 ORDER BY createdAt DESC LIMIT 1")
    fun getCurrentTemplate(): Flow<PlanTemplate?>

    @Query("SELECT * FROM plan_templates WHERE isActive = 1 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getCurrentTemplateOnce(): PlanTemplate?

    @Query("SELECT * FROM plan_templates ORDER BY createdAt DESC")
    fun getAllTemplates(): Flow<List<PlanTemplate>>

    @Query("SELECT * FROM plan_templates ORDER BY createdAt DESC")
    suspend fun getAllTemplatesOnce(): List<PlanTemplate>

    @Query("SELECT * FROM plan_templates WHERE id = :id")
    suspend fun getTemplateById(id: Long): PlanTemplate?

    @Insert
    suspend fun insert(template: PlanTemplate): Long

    @Insert
    suspend fun insertAll(templates: List<PlanTemplate>)

    @Update
    suspend fun update(template: PlanTemplate)

    @Delete
    suspend fun delete(template: PlanTemplate)

    @Query("DELETE FROM plan_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE plan_templates SET isActive = 0")
    suspend fun deactivateAll()

    @Query("UPDATE plan_templates SET isActive = 1 WHERE id = :id")
    suspend fun activate(id: Long)

    @Query("UPDATE plan_templates SET isActive = 0 WHERE id = :id")
    suspend fun deactivate(id: Long)

    @Query("DELETE FROM plan_templates")
    suspend fun deleteAll()
}
