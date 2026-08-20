package com.checkin.app.data.backup

import com.checkin.app.data.model.BodyMetric
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.TrainingGoal
import com.checkin.app.data.model.WeeklySummary
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Pure backup encode/decode + validation (no database side effects).
 * All validation must pass before [BackupService] replaces local data.
 */
object BackupCodec {
    const val CURRENT_SCHEMA_VERSION = 1

    fun parseAndValidate(json: String): BackupPayload {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("备份文件不是有效的JSON", e)
        }

        if (!root.has("schemaVersion")) {
            throw IllegalArgumentException("备份缺少 schemaVersion")
        }
        val schemaVersion = root.getInt("schemaVersion")
        require(schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
            "不支持的备份版本：$schemaVersion"
        }

        require(root.has("templates")) { "备份缺少 templates" }
        require(root.has("tasks")) { "备份缺少 tasks" }
        require(root.has("records")) { "备份缺少 records" }

        val templates = root.getJSONArray("templates").toList { parseTemplate(it) }
        val tasks = root.getJSONArray("tasks").toList { parseTask(it) }
        val records = root.getJSONArray("records").toList { parseRecord(it) }
        val summaries = root.optJSONArray("weeklySummaries")?.toList { parseSummary(it) }.orEmpty()
        val goals = root.optJSONArray("goals")?.toList { parseGoal(it) }.orEmpty()
        val bodyMetrics = root.optJSONArray("bodyMetrics")?.toList { parseBodyMetric(it) }.orEmpty()
        val reminder = if (root.isNull("reminderSetting")) {
            null
        } else {
            root.optJSONObject("reminderSetting")?.let { parseReminder(it) }
        }

        val templateIds = templates.map { it.id }
        val taskIds = tasks.map { it.id }
        val recordIds = records.map { it.id }

        require(templateIds.size == templateIds.toSet().size) { "备份中存在重复模板ID" }
        require(taskIds.size == taskIds.toSet().size) { "备份中存在重复任务ID" }
        require(recordIds.size == recordIds.toSet().size) { "备份中存在重复打卡记录ID" }
        require(tasks.all { it.templateId in templateIds.toSet() }) { "备份任务关联的模板不存在" }
        require(records.all { it.taskId in taskIds.toSet() }) { "备份记录关联的任务不存在" }
        require(tasks.all { it.stableKey.isNotBlank() }) { "备份任务缺少稳定标识" }
        require(tasks.map { it.stableKey }.toSet().size == tasks.size) { "备份中存在重复任务标识" }
        require(templates.all { it.name.isNotBlank() }) { "备份中存在空模板名称" }

        val goalIds = goals.map { it.id }
        require(goalIds.size == goalIds.toSet().size) { "备份中存在重复目标ID" }
        require(goals.all { it.title.isNotBlank() }) { "备份中存在空目标名称" }
        require(goals.all { it.targetValue > 0 }) { "备份目标值必须大于0" }

        val metricDates = bodyMetrics.map { it.date }
        require(metricDates.size == metricDates.toSet().size) { "备份中存在重复指标日期" }
        require(bodyMetrics.all { it.weightKg != null || it.bodyFatPercent != null }) {
            "备份指标缺少数值"
        }

        return BackupPayload(
            schemaVersion = schemaVersion,
            exportedAt = root.optLong("exportedAt", 0L),
            templates = templates,
            tasks = tasks,
            records = records,
            weeklySummaries = summaries,
            reminderSetting = reminder,
            goals = goals,
            bodyMetrics = bodyMetrics
        )
    }

    fun toJson(payload: BackupPayload): String =
        encode(payload).toString(2)

    fun toJsonObject(payload: BackupPayload): JSONObject = encode(payload)

    private fun encode(payload: BackupPayload): JSONObject = JSONObject().apply {
        put("schemaVersion", payload.schemaVersion)
        put("exportedAt", payload.exportedAt)
        put("templates", JSONArray().apply { payload.templates.forEach { put(it.toJson()) } })
        put("tasks", JSONArray().apply { payload.tasks.forEach { put(it.toJson()) } })
        put("records", JSONArray().apply { payload.records.forEach { put(it.toJson()) } })
        put(
            "weeklySummaries",
            JSONArray().apply { payload.weeklySummaries.forEach { put(it.toJson()) } }
        )
        put("goals", JSONArray().apply { payload.goals.forEach { put(it.toJson()) } })
        put("bodyMetrics", JSONArray().apply { payload.bodyMetrics.forEach { put(it.toJson()) } })
        if (payload.reminderSetting != null) {
            put("reminderSetting", payload.reminderSetting.toJson())
        } else {
            put("reminderSetting", JSONObject.NULL)
        }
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
        dayOfWeek = json.getInt("dayOfWeek").also { require(it in 1..7) { "任务星期无效: $it" } },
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
        require(it.taskType == "CHECKBOX" || it.taskType == "NUMBER" || it.taskType == "TIMER") {
            "不支持的任务类型: ${it.taskType}"
        }
        require(it.targetValue == null || it.targetValue > 0) { "任务目标必须大于0" }
    }

    private fun parseRecord(json: JSONObject): CheckInRecord = CheckInRecord(
        id = json.getLong("id"),
        taskId = json.getLong("taskId"),
        date = json.getString("date").also {
            try {
                LocalDate.parse(it)
            } catch (e: Exception) {
                throw IllegalArgumentException("打卡日期无效: $it", e)
            }
        },
        value = if (json.isNull("value")) null else json.getInt("value"),
        note = json.nullableString("note"),
        photoPath = json.nullableString("photoPath"),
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

    private fun parseBodyMetric(json: JSONObject): BodyMetric = BodyMetric(
        id = json.getLong("id"),
        date = json.getString("date").also {
            try {
                LocalDate.parse(it)
            } catch (e: Exception) {
                throw IllegalArgumentException("指标日期无效: $it", e)
            }
        },
        weightKg = json.nullableDouble("weightKg"),
        bodyFatPercent = json.nullableDouble("bodyFatPercent")
    )

    private fun parseGoal(json: JSONObject): TrainingGoal = TrainingGoal(
        id = json.getLong("id"),
        title = json.getString("title"),
        category = TaskCategory.fromToken(json.optString("category", "OTHER")),
        targetValue = json.getInt("targetValue"),
        unit = json.nullableString("unit"),
        startDate = json.getString("startDate").also {
            try {
                LocalDate.parse(it)
            } catch (e: Exception) {
                throw IllegalArgumentException("目标开始日期无效: $it", e)
            }
        },
        deadline = json.nullableString("deadline")?.also {
            try {
                LocalDate.parse(it)
            } catch (e: Exception) {
                throw IllegalArgumentException("目标截止日期无效: $it", e)
            }
        },
        createdAt = json.getLong("createdAt"),
        isAchieved = json.optBoolean("isAchieved", false)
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
        put("photoPath", photoPath ?: JSONObject.NULL)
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

    private fun BodyMetric.toJson() = JSONObject().apply {
        put("id", id)
        put("date", date)
        put("weightKg", weightKg ?: JSONObject.NULL)
        put("bodyFatPercent", bodyFatPercent ?: JSONObject.NULL)
    }

    private fun TrainingGoal.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("category", category.name)
        put("targetValue", targetValue)
        put("unit", unit ?: JSONObject.NULL)
        put("startDate", startDate)
        put("deadline", deadline ?: JSONObject.NULL)
        put("createdAt", createdAt)
        put("isAchieved", isAchieved)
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
