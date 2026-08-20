package com.checkin.app.domain.template

import com.checkin.app.data.model.DailyTask
import com.checkin.app.domain.parser.MarkdownParser

/**
 * Pure template editor validation (name + Markdown → tasks).
 */
object TemplateEditorValidator {

    data class ValidationResult(
        val isValid: Boolean,
        val message: String,
        val taskCount: Int = 0,
        val parsedTasks: Map<Int, List<DailyTask>> = emptyMap()
    )

    fun validate(
        name: String,
        markdown: String,
        parser: MarkdownParser = MarkdownParser()
    ): ValidationResult {
        val trimmedName = name.trim()
        val trimmedMarkdown = markdown.trim()

        if (trimmedName.isEmpty()) {
            return ValidationResult(false, "请输入模板名称")
        }
        if (trimmedMarkdown.isEmpty()) {
            return ValidationResult(false, "请输入Markdown内容")
        }

        val tasksByDay = try {
            parser.parse(trimmedMarkdown)
        } catch (e: Exception) {
            return ValidationResult(false, "解析失败: ${e.message}")
        }

        val flat = tasksByDay.values.flatten()
        if (flat.isEmpty()) {
            return ValidationResult(false, "Markdown中没有可识别的任务", parsedTasks = tasksByDay)
        }
        if (flat.any { it.taskType in setOf("NUMBER", "TIMER") && it.targetValue == null }) {
            return ValidationResult(
                false,
                "数字任务必须填写目标，例如：目标：20",
                taskCount = flat.size,
                parsedTasks = tasksByDay
            )
        }
        if (flat.any { it.taskType in setOf("NUMBER", "TIMER") && (it.targetValue ?: 0) <= 0 }) {
            return ValidationResult(
                false,
                "数字任务目标必须大于0",
                taskCount = flat.size,
                parsedTasks = tasksByDay
            )
        }

        return ValidationResult(
            isValid = true,
            message = "已识别 ${flat.size} 个任务，可保存",
            taskCount = flat.size,
            parsedTasks = tasksByDay
        )
    }

    fun isDirty(
        baselineName: String,
        baselineDescription: String,
        baselineMarkdown: String,
        name: String,
        description: String,
        markdown: String
    ): Boolean {
        return name != baselineName ||
            description != baselineDescription ||
            markdown != baselineMarkdown
    }
}
