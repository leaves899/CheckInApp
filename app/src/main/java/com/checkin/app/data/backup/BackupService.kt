package com.checkin.app.data.backup

import androidx.room.withTransaction
import com.checkin.app.data.database.AppDatabase
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.WeeklySummary
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupService @Inject constructor(
    private val database: AppDatabase
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }

    suspend fun exportJson(): String {
        val payload = database.withTransaction {
            BackupPayload(
                schemaVersion = CURRENT_SCHEMA_VERSION,
                exportedAt = System.currentTimeMillis(),
                templates = database.planTemplateDao().getAllTemplatesOnce(),
                tasks = database.dailyTaskDao().getAllTasksOnce(),
                records = database.checkInRecordDao().getAllRecordsOnce(),
                weeklySummaries = database.weeklySummaryDao().getAllSummariesOnce(),
                reminderSetting = database.reminderSettingDao().getReminderSettingOnce()
            )
        }
        return payload.toJson().toString(2)
    }

    suspend fun importJson(json: String) {
        val payload = parseAndValidate(json)
        database.withTransaction {
            val templateDao = database.planTemplateDao()
            val taskDao = database.dailyTaskDao()
            val recordDao = database.checkInRecordDao()
            val summaryDao = database.weeklySummaryDao()
            val reminderDao = database.reminderSettingDao()

            recordDao.deleteAll()
            taskDao.deleteAll()
            templateDao.deleteAll()
            summaryDao.deleteAll()
            reminderDao.deleteAll()

            if (payload.templates.isNotEmpty()) templateDao.insertAll(payload.templates)
            if (payload.tasks.isNotEmpty()) taskDao.insertAll(payload.tasks)
            if (payload.records.isNotEmpty()) recordDao.insertAll(payload.records)
            if (payload.weeklySummaries.isNotEmpty()) summaryDao.insertAll(payload.weeklySummaries)
            payload.reminderSetting?.let { reminderDao.insert(it) }

            val activeTemplate = payload.templates
                .filter { it.isActive }
                .maxByOrNull { it.createdAt }
                ?: payload.templates.maxByOrNull { it.createdAt }
            if (activeTemplate != null) {
                templateDao.deactivateAll()
                templateDao.activate(activeTemplate.id)
            }
        }
    }

    private fun parseAndValidate(json: String): BackupPayload {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("备份文件不是有效的JSON", e)
        }

        val schemaVersion = root.optInt("schemaVersion", -1)
        require(schemaVersion in 1..CURRENT_SCHEMA_VERSION) { "不支持的备份版本：$schemaVersion" }

        val templates = root.getJSONArray("templates").toList { parseTemplate(it) }
        val tasks = root.getJSONArray("tasks").toList { parseTask(it) }
        val records = root.getJSONArray("records").toList { parseRecord(it) }
        val summaries = root.optJSONArray("weeklySummaries")?.toList { parseSummary(it) }.orEmpty()
        val reminder = root.optJSONObject("reminderSetting")?.let { parseReminder(it) }

        val templateIds = templates.map { it.id }.toSet()
        val taskIds = tasks.map { it.id }.toSet()
        require(templates.size == templateIds.size) { "备份中存在重复模板ID" }
        require(tasks.size == taskIds.size) { "备份中存在重复任务ID" }
        require(tasks.all { it.templateId in templateIds }) { "备份任务关联的模板不存在" }
        require(records.all { it.taskId in taskIds }) { "备份记录关联的任务不存在" }
        require(tasks.all { it.stableKey.isNotBlank() }) { "备份任务缺少稳定标识" }
        require(tasks.map { it.stableKey }.toSet().size == tasks.size) { "备份中存在重复任务标识" }

        return BackupPayload(
            schemaVersion = schemaVersion,
            exportedAt = root.optLong("exportedAt", 0L),
            templates = templates,
            tasks = tasks,
            records = records,
            weeklySummaries = summaries,
            reminderSetting = reminder
        )
    }

    private fun parseTemplate(json: JSONObject): PlanTemplate = PlanTemplate(
        id = json.getLong("id"),
        name = json.getString("name"),
        description = json.optString("description"),
        markdownContent = json.getString("markdownContent"),
        createdAt = json.getLong("createdAt"),
        isActive = json.optBoolean("isActive", false)
    )

    private fun parseTask(json: JSONObject): DailyTask = DailyTask(
        id = json.getLong("id"),
        templateId = json.getLong("templateId"),
        dayOfWeek = json.getInt("dayOfWeek").also { require(it in 1..7) },
        taskName = json.getString("taskName"),
        taskType = json.getString("taskType"),
        unit = json.nullableString("unit"),
        targetValue = if (json.isNull("targetValue")) null else json.getInt("targetValue"),
        sortOrder = json.getInt("sortOrder"),
        description = json.nullableString("description"),
        category = TaskCategory.fromToken(json.optString("category", "OTHER")),
        stableKey = json.getString("stableKey"),
        isArchived = json.optBoolean("isArchived", false)
    ).also {
        require(it.taskName.isNotBlank()) { "备份中存在空任务名称" }
        require(it.targetValue == null || it.targetValue > 0) { "任务目标必须大于0" }
    }

    private fun parseRecord(json: JSONObject): CheckInRecord = CheckInRecord(
        id = json.getLong("id"),
        taskId = json.getLong("taskId"),
        date = json.getString("date").also { LocalDate.parse(it) },
        value = if (json.isNull("value")) null else json.getInt("value"),
        note = json.nullableString("note"),
        completedAt = json.getLong("completedAt"),
        isCompleted = json.optBoolean("isCompleted", false)
    )

    private fun parseSummary(json: JSONObject): WeeklySummary = WeeklySummary(
        id = json.getLong("id"),
        weekNumber = json.getInt("weekNumber"),
        year = json.getInt("year"),
        waistCm = json.nullableDouble("waistCm"),
        weightKg = json.nullableDouble("weightKg"),
        bestPushUp = json.nullableInt("bestPushUp"),
        bestPlank = json.nullableInt("bestPlank"),
        totalRunKm = json.nullableDouble("totalRunKm"),
        completionRate = json.getDouble("completionRate").toFloat(),
        note = json.nullableString("note")
    )

    private fun parseReminder(json: JSONObject): ReminderSetting {
        val legacyEnabled = json.optBoolean("isEnabled", true)
        return ReminderSetting(
            id = json.optLong("id", 1L),
            morningTime = json.optString("morningTime", "08:00"),
            eveningTime = json.optString("eveningTime", "21:00"),
            isEnabled = legacyEnabled,
            morningEnabled = json.optBoolean("morningEnabled", legacyEnabled),
            eveningEnabled = json.optBoolean("eveningEnabled", legacyEnabled)
        )
    }

    private fun BackupPayload.toJson(): JSONObject = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("exportedAt", exportedAt)
        put("templates", JSONArray().apply { templates.forEach { put(it.toJson()) } })
        put("tasks", JSONArray().apply { tasks.forEach { put(it.toJson()) } })
        put("records", JSONArray().apply { records.forEach { put(it.toJson()) } })
        put("weeklySummaries", JSONArray().apply { weeklySummaries.forEach { put(it.toJson()) } })
        reminderSetting?.let { put("reminderSetting", it.toJson()) } ?: put("reminderSetting", JSONObject.NULL)
    }

    private fun PlanTemplate.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("description", description)
        put("markdownContent", markdownContent)
        put("createdAt", createdAt)
        put("isActive", isActive)
    }

    private fun DailyTask.toJson() = JSONObject().apply {
        put("id", id)
        put("templateId", templateId)
        put("dayOfWeek", dayOfWeek)
        put("taskName", taskName)
        put("taskType", taskType)
        put("unit", unit ?: JSONObject.NULL)
        put("targetValue", targetValue ?: JSONObject.NULL)
        put("sortOrder", sortOrder)
        put("description", description ?: JSONObject.NULL)
        put("category", category.name)
        put("stableKey", stableKey)
        put("isArchived", isArchived)
    }

    private fun CheckInRecord.toJson() = JSONObject().apply {
        put("id", id)
        put("taskId", taskId)
        put("date", date)
        put("value", value ?: JSONObject.NULL)
        put("note", note ?: JSONObject.NULL)
        put("completedAt", completedAt)
        put("isCompleted", isCompleted)
    }

    private fun WeeklySummary.toJson() = JSONObject().apply {
        put("id", id)
        put("weekNumber", weekNumber)
        put("year", year)
        put("waistCm", waistCm ?: JSONObject.NULL)
        put("weightKg", weightKg ?: JSONObject.NULL)
        put("bestPushUp", bestPushUp ?: JSONObject.NULL)
        put("bestPlank", bestPlank ?: JSONObject.NULL)
        put("totalRunKm", totalRunKm ?: JSONObject.NULL)
        put("completionRate", completionRate)
        put("note", note ?: JSONObject.NULL)
    }

    private fun ReminderSetting.toJson() = JSONObject().apply {
        put("id", id)
        put("morningTime", morningTime)
        put("eveningTime", eveningTime)
        put("isEnabled", isEnabled)
        put("morningEnabled", morningEnabled)
        put("eveningEnabled", eveningEnabled)
    }

    private fun JSONObject.nullableString(key: String): String? =
        if (isNull(key)) null else optString(key)

    private fun JSONObject.nullableInt(key: String): Int? =
        if (isNull(key)) null else getInt(key)

    private fun JSONObject.nullableDouble(key: String): Float? =
        if (isNull(key)) null else getDouble(key).toFloat()

    private inline fun <T> JSONArray.toList(transform: (JSONObject) -> T): List<T> {
        return buildList(length()) {
            for (index in 0 until length()) {
                add(transform(getJSONObject(index)))
            }
        }
    }
}
