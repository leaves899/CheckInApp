package com.checkin.app.data.backup

import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.model.TaskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Drives shipped [BackupCodec] validation and round-trip serialization.
 */
class BackupCodecTest {

    private fun samplePayload(): BackupPayload {
        val template = PlanTemplate(
            id = 1L,
            name = "计划A",
            description = "desc",
            markdownContent = "| 周一 | 深蹲 | □ |",
            createdAt = 100L,
            isActive = true
        )
        val task = DailyTask(
            id = 10L,
            templateId = 1L,
            dayOfWeek = 1,
            taskName = "深蹲",
            taskType = "CHECKBOX",
            unit = null,
            targetValue = null,
            sortOrder = 0,
            description = null,
            category = TaskCategory.STRENGTH,
            stableKey = "stable-squat"
        )
        val record = CheckInRecord(
            id = 100L,
            taskId = 10L,
            date = "2024-06-03",
            value = null,
            note = "状态不错",
            photoPath = "/data/checkin_photos/photo.jpg",
            completedAt = 1L,
            isCompleted = true
        )
        val reminder = ReminderSetting(
            id = 1L,
            morningTime = "08:00",
            eveningTime = "21:00",
            isEnabled = true,
            morningEnabled = true,
            eveningEnabled = false
        )
        return BackupPayload(
            schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
            exportedAt = 12345L,
            templates = listOf(template),
            tasks = listOf(task),
            records = listOf(record),
            weeklySummaries = emptyList(),
            reminderSetting = reminder
        )
    }

    @Test
    fun roundTrip_preservesEntities() {
        val original = samplePayload()
        val json = BackupCodec.toJson(original)
        val restored = BackupCodec.parseAndValidate(json)

        assertEquals(original.schemaVersion, restored.schemaVersion)
        assertEquals(original.templates, restored.templates)
        assertEquals(original.tasks, restored.tasks)
        assertEquals(original.records, restored.records)
        assertEquals(original.reminderSetting, restored.reminderSetting)
    }

    @Test
    fun roundTrip_preservesTimerTask() {
        val timerTask = DailyTask(
            id = 11L,
            templateId = 1L,
            dayOfWeek = 3,
            taskName = "平板支撑",
            taskType = "TIMER",
            unit = "秒",
            targetValue = 60,
            sortOrder = 0,
            description = null,
            category = TaskCategory.OTHER,
            stableKey = "stable-plank"
        )
        val payload = samplePayload().copy(
            tasks = listOf(timerTask),
            records = listOf(
                CheckInRecord(
                    id = 101L,
                    taskId = 11L,
                    date = "2024-06-05",
                    value = 45,
                    note = null,
                    photoPath = null,
                    completedAt = 0L,
                    isCompleted = false
                )
            )
        )
        val restored = BackupCodec.parseAndValidate(BackupCodec.toJson(payload))

        val task = restored.tasks.single()
        assertEquals("TIMER", task.taskType)
        assertEquals("秒", task.unit)
        assertEquals(60, task.targetValue)
        assertEquals(45, restored.records.single().value)
    }

    @Test
    fun parse_rejectsUnsupportedTaskType() {
        val base = samplePayload()
        val bad = base.copy(
            tasks = listOf(
                base.tasks.first().copy(taskType = "UNKNOWN")
            ),
            records = emptyList()
        )
        try {
            BackupCodec.parseAndValidate(BackupCodec.toJson(bad))
            throw AssertionError("expected failure")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("任务类型"))
        }
    }

    @Test
    fun roundTrip_preservesRecordNoteAndPhotoPath() {
        val original = samplePayload()
        val json = BackupCodec.toJson(original)
        val restored = BackupCodec.parseAndValidate(json)

        val record = restored.records.single()
        assertEquals("状态不错", record.note)
        assertEquals("/data/checkin_photos/photo.jpg", record.photoPath)
    }

    @Test
    fun parse_legacyRecordWithoutPhotoPath_defaultsToNull() {
        val payload = samplePayload()
        val json = BackupCodec.toJson(payload)
        val root = org.json.JSONObject(json)
        root.getJSONArray("records").getJSONObject(0).remove("photoPath")

        val restored = BackupCodec.parseAndValidate(root.toString())

        assertTrue(restored.records.single().photoPath == null)
    }

    @Test(expected = IllegalArgumentException::class)
    fun corruptJson_throws() {
        BackupCodec.parseAndValidate("{not-json")
    }

    @Test(expected = IllegalArgumentException::class)
    fun unsupportedVersion_throws() {
        val json = """
            {
              "schemaVersion": 99,
              "templates": [],
              "tasks": [],
              "records": []
            }
        """.trimIndent()
        BackupCodec.parseAndValidate(json)
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateTemplateIds_throws() {
        val base = samplePayload()
        val dup = base.copy(
            templates = listOf(
                base.templates.first(),
                base.templates.first().copy(name = "B")
            )
        )
        BackupCodec.parseAndValidate(BackupCodec.toJson(dup))
    }

    @Test(expected = IllegalArgumentException::class)
    fun missingTemplateRelation_throws() {
        val base = samplePayload()
        val orphanTask = base.tasks.first().copy(templateId = 999L)
        val bad = base.copy(tasks = listOf(orphanTask), records = emptyList())
        BackupCodec.parseAndValidate(BackupCodec.toJson(bad))
    }

    @Test(expected = IllegalArgumentException::class)
    fun missingRecordTaskRelation_throws() {
        val base = samplePayload()
        val orphanRecord = base.records.first().copy(taskId = 999L)
        val bad = base.copy(records = listOf(orphanRecord))
        BackupCodec.parseAndValidate(BackupCodec.toJson(bad))
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateStableKey_throws() {
        val base = samplePayload()
        val t2 = base.tasks.first().copy(id = 11L, taskName = "其他")
        val bad = base.copy(tasks = listOf(base.tasks.first(), t2), records = emptyList())
        BackupCodec.parseAndValidate(BackupCodec.toJson(bad))
    }


    @Test
    fun roundTrip_preservesGoals() {
        val goal = com.checkin.app.data.model.TrainingGoal(
            id = 1L,
            title = "跑步累计 100 公里",
            category = com.checkin.app.data.model.TaskCategory.RUNNING,
            targetValue = 100,
            unit = "km",
            startDate = "2024-01-01",
            deadline = "2024-12-31",
            createdAt = 100L,
            isAchieved = false
        )
        val payload = samplePayload().copy(goals = listOf(goal))

        val restored = BackupCodec.parseAndValidate(BackupCodec.toJson(payload))

        assertEquals(1, restored.goals.size)
        val g = restored.goals.single()
        assertEquals("跑步累计 100 公里", g.title)
        assertEquals(com.checkin.app.data.model.TaskCategory.RUNNING, g.category)
        assertEquals(100, g.targetValue)
        assertEquals("km", g.unit)
        assertEquals("2024-01-01", g.startDate)
        assertEquals("2024-12-31", g.deadline)
    }

    @Test
    fun parse_legacyJsonWithoutGoals_defaultsToEmpty() {
        val payload = samplePayload()
        val json = BackupCodec.toJson(payload)
        val root = org.json.JSONObject(json)
        root.remove("goals")

        val restored = BackupCodec.parseAndValidate(root.toString())

        assertTrue(restored.goals.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateGoalIds_throws() {
        val goal = com.checkin.app.data.model.TrainingGoal(
            id = 1L, title = "A",
            category = com.checkin.app.data.model.TaskCategory.OTHER,
            targetValue = 10, unit = null,
            startDate = "2024-01-01", deadline = null,
            createdAt = 1L
        )
        val dup = goal.copy(title = "B")
        val bad = samplePayload().copy(
            goals = listOf(goal, dup),
            templates = emptyList(),
            tasks = emptyList(),
            records = emptyList()
        )
        BackupCodec.parseAndValidate(BackupCodec.toJson(bad))
    }


    @Test
    fun roundTrip_preservesBodyMetrics() {
        val metric = com.checkin.app.data.model.BodyMetric(
            id = 1L, date = "2026-08-15", weightKg = 70.5f, bodyFatPercent = 18.0f
        )
        val payload = samplePayload().copy(bodyMetrics = listOf(metric))

        val restored = BackupCodec.parseAndValidate(BackupCodec.toJson(payload))

        assertEquals(1, restored.bodyMetrics.size)
        val m = restored.bodyMetrics.single()
        assertEquals("2026-08-15", m.date)
        assertEquals(70.5f, m.weightKg!!, 0.01f)
        assertEquals(18.0f, m.bodyFatPercent!!, 0.01f)
    }

    @Test
    fun parse_legacyJsonWithoutBodyMetrics_defaultsToEmpty() {
        val payload = samplePayload()
        val json = BackupCodec.toJson(payload)
        val root = org.json.JSONObject(json)
        root.remove("bodyMetrics")

        val restored = BackupCodec.parseAndValidate(root.toString())

        assertTrue(restored.bodyMetrics.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateBodyMetricDates_throws() {
        val metric = com.checkin.app.data.model.BodyMetric(
            id = 1L, date = "2026-08-15", weightKg = 70f, bodyFatPercent = null
        )
        val dup = metric.copy(id = 2L)
        val bad = samplePayload().copy(
            bodyMetrics = listOf(metric, dup),
            templates = emptyList(),
            tasks = emptyList(),
            records = emptyList()
        )
        BackupCodec.parseAndValidate(BackupCodec.toJson(bad))
    }

    @Test
    fun validationFailureDoesNotRequireDb() {
        // Ensures the public entry used by BackupService fails before any DB work.
        try {
            BackupCodec.parseAndValidate("[]")
            throw AssertionError("expected failure")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message != null)
        }
    }
}
