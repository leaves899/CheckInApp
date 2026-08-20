package com.checkin.app.data.backup

import android.content.Context
import androidx.room.Room
import com.checkin.app.data.database.AppDatabase
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.model.ReminderSetting
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.data.model.WeeklySummary
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * End-to-end [BackupService.importJson] tests against a real in-memory Room
 * database (Robolectric provides the Android framework + SQLite on the JVM).
 * Covers the guarantees the app relies on: validation failures never touch
 * data, mid-apply failures roll back the whole transaction, and successful
 * imports replace every table and re-activate the newest active template.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupServiceTest {

    private lateinit var database: AppDatabase
    private lateinit var service: BackupService
    private lateinit var context: Context
    private lateinit var filesDir: File

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        filesDir = context.filesDir
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        service = BackupService(database, context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun template(id: Long, name: String, createdAt: Long, isActive: Boolean) = PlanTemplate(
        id = id,
        name = name,
        description = "desc-$name",
        markdownContent = "# $name\n| 周一 | 深蹲 | □ |",
        createdAt = createdAt,
        isActive = isActive
    )

    private fun task(id: Long, templateId: Long, name: String, stableKey: String) = DailyTask(
        id = id,
        templateId = templateId,
        dayOfWeek = 1,
        taskName = name,
        taskType = "CHECKBOX",
        unit = null,
        targetValue = null,
        sortOrder = 0,
        description = null,
        category = TaskCategory.STRENGTH,
        stableKey = stableKey
    )

    private fun record(id: Long, taskId: Long, date: String) = CheckInRecord(
        id = id,
        taskId = taskId,
        date = date,
        value = null,
        note = null,
        completedAt = id,
        isCompleted = true
    )

    private fun summary(id: Long, week: Int) = WeeklySummary(
        id = id,
        weekNumber = week,
        year = 2026,
        waistCm = null,
        weightKg = 70f,
        bestPushUp = 50,
        bestPlank = null,
        totalRunKm = null,
        completionRate = 1f,
        note = null
    )

    private val reminder = ReminderSetting(
        id = 1L,
        morningTime = "07:30",
        eveningTime = "22:00",
        isEnabled = true,
        morningEnabled = true,
        eveningEnabled = true
    )

    /** Seed one template with one task, one record and a reminder. */
    private suspend fun seedDatabase() {
        val templateId = database.planTemplateDao().insert(template(1L, "旧计划", 1L, true))
        val taskId = database.dailyTaskDao().insert(task(1L, templateId, "深蹲", "squat"))
        database.checkInRecordDao().insert(record(1L, taskId, "2026-01-05"))
        database.reminderSettingDao().insert(reminder)
    }

    private fun payload(
        templates: List<PlanTemplate>,
        tasks: List<DailyTask>,
        records: List<CheckInRecord>,
        summaries: List<WeeklySummary> = emptyList(),
        reminder: ReminderSetting? = null
    ) = BackupPayload(
        schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
        exportedAt = 5L,
        templates = templates,
        tasks = tasks,
        records = records,
        weeklySummaries = summaries,
        reminderSetting = reminder
    )

    @Test
    fun invalidJson_leavesDatabaseUntouched() = runTest {
        seedDatabase()

        try {
            service.importJson("{not-json")
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            // validation gate
        }

        assertEquals(listOf("旧计划"), database.planTemplateDao().getAllTemplatesOnce().map { it.name })
        assertEquals(1, database.dailyTaskDao().getAllTasksOnce().size)
        assertEquals(1, database.checkInRecordDao().getAllRecordsOnce().size)
        // No recovery snapshot is written before validation passes.
        assertEquals(0, filesDir.listFiles()?.size ?: 0)
    }

    @Test
    fun validationRejection_leavesDatabaseUntouched() = runTest {
        seedDatabase()

        // Valid JSON shape but a record references a missing task: rejected by
        // BackupCodec before any DB mutation.
        val bad = payload(
            templates = listOf(template(1L, "新计划", 2L, true)),
            tasks = emptyList(),
            records = listOf(record(1L, 999L, "2026-02-01"))
        )

        try {
            service.importJson(BackupCodec.toJson(bad))
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            // validation gate
        }

        assertEquals(listOf("旧计划"), database.planTemplateDao().getAllTemplatesOnce().map { it.name })
        assertEquals(0, filesDir.listFiles()?.size ?: 0)
    }

    @Test
    fun applyFailure_rollsBackAndKeepsOriginalData() = runTest {
        seedDatabase()

        // Passes BackupCodec validation but cannot be applied: template id 0 is
        // auto-generated by SQLite (nullif(?, 0)), so the task still referencing
        // templateId 0 violates the foreign key inside the transaction.
        val unappliable = payload(
            templates = listOf(template(0L, "新计划", 2L, true)),
            tasks = listOf(task(2L, 0L, "跑步", "run")),
            records = emptyList()
        )
        BackupCodec.parseAndValidate(BackupCodec.toJson(unappliable))

        try {
            service.importJson(BackupCodec.toJson(unappliable))
            fail("expected rollback-triggering failure")
        } catch (expected: Exception) {
            // SQLiteConstraintException surfaced by the bundled driver
        }

        // Original data survives the rolled-back transaction.
        assertEquals(listOf("旧计划"), database.planTemplateDao().getAllTemplatesOnce().map { it.name })
        assertEquals(1, database.dailyTaskDao().getAllTasksOnce().size)
        assertEquals(1, database.checkInRecordDao().getAllRecordsOnce().size)
    }

    @Test
    fun successfulImport_replacesAllTablesAndActivatesNewestTemplate() = runTest {
        seedDatabase()

        val older = template(2L, "新计划A", 300L, isActive = false)
        val newer = template(3L, "新计划B", 400L, isActive = true)
        val taskA = task(20L, 2L, "硬拉", "deadlift")
        val taskB = task(21L, 3L, "跑步", "run")
        val recA = record(30L, 20L, "2026-02-01")
        val recB = record(31L, 21L, "2026-02-02")
        val newReminder = reminder.copy(morningTime = "06:00")

        val result = service.importJson(
            BackupCodec.toJson(
                payload(
                    templates = listOf(older, newer),
                    tasks = listOf(taskA, taskB),
                    records = listOf(recA, recB),
                    summaries = listOf(summary(10L, 6)),
                    reminder = newReminder
                )
            )
        )

        // Recovery snapshot written before the import, containing the old state.
        assertTrue(result.recoveryFilePath != null)
        val recoveryFile = File(result.recoveryFilePath!!)
        assertTrue("recovery snapshot missing: ${result.recoveryFilePath}", recoveryFile.exists())
        val recovered = BackupCodec.parseAndValidate(recoveryFile.readText())
        assertEquals(listOf("旧计划"), recovered.templates.map { it.name })
        assertEquals(1, recovered.records.size)

        // Every table replaced; only the newest active template stays active.
        val templates = database.planTemplateDao().getAllTemplatesOnce()
        assertEquals(listOf("新计划B", "新计划A"), templates.map { it.name })
        assertEquals(listOf(true, false), templates.map { it.isActive })
        assertEquals(
            setOf("deadlift", "run"),
            database.dailyTaskDao().getAllTasksOnce().map { it.stableKey }.toSet()
        )
        assertEquals(
            setOf("2026-02-01", "2026-02-02"),
            database.checkInRecordDao().getAllRecordsOnce().map { it.date }.toSet()
        )
        assertEquals(listOf(6), database.weeklySummaryDao().getAllSummariesOnce().map { it.weekNumber })
        assertEquals("06:00", database.reminderSettingDao().getReminderSettingOnce()?.morningTime)
    }

    @Test
    fun emptyImport_clearsAllTablesAndLeavesNoActiveTemplate() = runTest {
        seedDatabase()

        val result = service.importJson(
            BackupCodec.toJson(payload(templates = emptyList(), tasks = emptyList(), records = emptyList()))
        )

        assertTrue(result.recoveryFilePath != null)
        assertTrue(database.planTemplateDao().getAllTemplatesOnce().isEmpty())
        assertTrue(database.dailyTaskDao().getAllTasksOnce().isEmpty())
        assertTrue(database.checkInRecordDao().getAllRecordsOnce().isEmpty())
        assertTrue(database.weeklySummaryDao().getAllSummariesOnce().isEmpty())
    }
}
