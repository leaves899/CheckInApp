package com.checkin.app.domain.task

import com.checkin.app.data.model.DailyTask

/**
 * Pure history-preserving task merge used by template replace.
 * Matched tasks keep id/stableKey so check-in records remain linked.
 */
object TaskHistoryMerge {

    data class Result(
        val toUpdate: List<DailyTask>,
        val toInsert: List<DailyTask>,
        val toArchive: List<DailyTask>
    )

    fun merge(
        templateId: Long,
        existingTasks: List<DailyTask>,
        newTasks: List<DailyTask>
    ): Result {
        val usedIds = mutableSetOf<Long>()
        val toUpdate = mutableListOf<DailyTask>()
        val toInsert = mutableListOf<DailyTask>()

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
                toUpdate += newTask.copy(
                    id = match.id,
                    templateId = templateId,
                    stableKey = match.stableKey,
                    isArchived = false
                )
            } else {
                toInsert += newTask.copy(
                    id = 0,
                    templateId = templateId,
                    isArchived = false
                )
            }
        }

        val toArchive = existingTasks
            .filter { !it.isArchived && it.id !in usedIds }
            .map { it.copy(isArchived = true) }

        return Result(toUpdate = toUpdate, toInsert = toInsert, toArchive = toArchive)
    }
}
