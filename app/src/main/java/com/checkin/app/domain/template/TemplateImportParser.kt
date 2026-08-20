package com.checkin.app.domain.template

import com.checkin.app.domain.parser.MarkdownParser

/**
 * 模板导入解析器（纯逻辑）。
 *
 * 从外部 Markdown 文本识别模板：提取标题/描述、解析任务，
 * 无可识别任务时返回 null（拒绝导入）。
 */
object TemplateImportParser {

    data class ImportResult(
        val name: String,
        val description: String,
        val markdown: String,
        val taskCount: Int
    )

    /**
     * 解析导入文本；无法识别任何任务时返回 null。
     */
    fun parse(text: String, parser: MarkdownParser): ImportResult? {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return null

        val tasks = parser.parse(trimmed)
        val count = tasks.values.sumOf { it.size }
        if (count == 0) return null

        val title = parser.extractTitle(trimmed) ?: "导入模板"
        val description = parser.extractDescription(trimmed) ?: ""
        return ImportResult(
            name = title,
            description = description,
            markdown = trimmed,
            taskCount = count
        )
    }
}
