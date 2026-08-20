package com.checkin.app.domain.parser

import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import javax.inject.Inject

/**
 * Markdown解析器
 * 负责将用户输入的Markdown文本解析为任务列表
 *
 * 支持两层结构：
 * 1. 周打卡总表：每天的大标题（如"薄肌全身力量A + 腹肌8分钟"）
 * 2. 每日详细动作：具体要打卡的任务（如深蹲、俯卧撑等）
 */
class MarkdownParser @Inject constructor() {

    // 每日详细动作的标题关键词 → 对应的星期
    private val sectionKeywords = mapOf(
        "力量A" to listOf(1, 6),    // 周一、周六
        "力量B" to listOf(3),       // 周三
        "腹肌" to listOf(4),        // 周四
        "跑步" to listOf(2, 5),     // 周二、周五
        "拉伸" to listOf(7),        // 周日
        "散步" to listOf(7)         // 周日
    )

    /**
     * 解析Markdown内容
     * @param markdown 原始Markdown文本
     * @return 解析后的任务列表，按星期分组（1=周一，7=周日）
     */
    fun parse(markdown: String): Map<Int, List<DailyTask>> {
        if (markdown.isBlank()) {
            return emptyMap()
        }

        val result = mutableMapOf<Int, MutableList<DailyTask>>()

        // 第一步：解析周打卡总表，获取每天的标题
        val dailySummaries = parseWeeklySummaryTable(markdown)

        // 第二步：解析每日详细动作部分
        parseDetailedSections(markdown, result)

        // 第三步：对于没有详细动作的天，使用周打卡总表中的标题作为任务
        for ((dayOfWeek, summary) in dailySummaries) {
            if (!result.containsKey(dayOfWeek) || result[dayOfWeek].isNullOrEmpty()) {
                // 从标题中提取任务
                val tasks = parseTasksFromSummary(summary, dayOfWeek)
                if (tasks.isNotEmpty()) {
                    result[dayOfWeek] = tasks.toMutableList()
                }
            }
        }

        // 第四步：如果两层结构未产生结果，尝试解析简单扁平表格
        if (result.isEmpty()) {
            parseFlatTable(markdown, result)
        }

        return result.mapValues { (_, tasks) ->
            tasks.mapIndexed { index, task -> task.copy(sortOrder = index) }
        }
    }

    /**
     * 解析周打卡总表
     * @param markdown Markdown内容
     * @return 每天的标题，key为星期数（1-7）
     */
    private fun parseWeeklySummaryTable(markdown: String): Map<Int, String> {
        val summaries = mutableMapOf<Int, String>()
        val lines = markdown.lines()

        var inSummaryTable = false
        for (line in lines) {
            val trimmedLine = line.trim()

            // 检测周打卡总表的开始
            if (trimmedLine.contains("周打卡总表") || trimmedLine.contains("周打卡")) {
                inSummaryTable = true
                continue
            }

            // 检测表格分隔符
            if (inSummaryTable && trimmedLine.startsWith("|--")) {
                continue
            }

            // 解析表格行
            if (inSummaryTable && trimmedLine.startsWith("|")) {
                val cells = trimmedLine.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                if (cells.size >= 2) {
                    val dayOfWeek = parseDayOfWeek(cells[0])
                    if (dayOfWeek != null) {
                        summaries[dayOfWeek] = cells[1] // 训练内容列
                    }
                }
            }

            // 检测表格结束（遇到非表格行）
            if (inSummaryTable && !trimmedLine.startsWith("|") && trimmedLine.isNotEmpty()) {
                inSummaryTable = false
            }
        }

        return summaries
    }

    /**
     * 解析每日详细动作部分
     * @param markdown Markdown内容
     * @param result 结果Map
     */
    private fun parseDetailedSections(markdown: String, result: MutableMap<Int, MutableList<DailyTask>>) {
        val lines = markdown.lines()
        var inDetailTable = false
        var currentDaysOfWeek = emptyList<Int>()

        for (line in lines) {
            val trimmedLine = line.trim()

            // 检测详细动作部分的标题（### 开头）
            if (trimmedLine.startsWith("### ")) {
                val currentSectionTitle = trimmedLine.removePrefix("### ").trim()
                inDetailTable = false

                // 根据标题关键词确定对应的星期（可能匹配多个）
                currentDaysOfWeek = matchSectionToDays(currentSectionTitle)
                continue
            }

            // 检测详细动作表格的开始
            if (trimmedLine.startsWith("| 动作") || trimmedLine.startsWith("|动作")) {
                inDetailTable = true
                continue
            }

            // 检测表格分隔符
            if (inDetailTable && trimmedLine.startsWith("|--")) {
                continue
            }

            // 解析详细动作表格行
            if (inDetailTable && trimmedLine.startsWith("|") && currentDaysOfWeek.isNotEmpty()) {
                val cells = trimmedLine.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                if (cells.isNotEmpty() && !cells[0].startsWith("动作")) {
                    // 为每个匹配的星期添加任务副本
                    for (dayOfWeek in currentDaysOfWeek) {
                        val task = parseDetailedTask(cells, dayOfWeek)
                        if (task != null) {
                            result.getOrPut(dayOfWeek) { mutableListOf() }.add(task)
                        }
                    }
                }
            }

            // 检测表格结束
            if (inDetailTable && !trimmedLine.startsWith("|") && trimmedLine.isNotEmpty()) {
                inDetailTable = false
            }
        }
    }

    /**
     * 根据标题匹配对应的星期
     * @param title 标题文本
     * @return 匹配的星期数列表（1-7），无法匹配返回空列表
     */
    private fun matchSectionToDays(title: String): List<Int> {
        for ((keyword, days) in sectionKeywords) {
            if (title.contains(keyword)) {
                return days
            }
        }
        return emptyList()
    }

    /**
     * 解析详细动作表格中的任务
     * @param cells 表格单元格
     * @param dayOfWeek 星期数
     * @return 任务，无法解析返回null
     */
    private fun parseDetailedTask(cells: List<String>, dayOfWeek: Int): DailyTask? {
        if (cells.isEmpty()) return null

        // 获取动作名称（第一列）
        var taskName = cells[0]
        // 去掉序号前缀（如 "1. "）
        taskName = taskName.replace(Regex("^\\d+\\.\\s*"), "").trim()

        if (taskName.isEmpty()) return null

        // 解析任务类型和备注
        val note = if (cells.size > 1) cells[1] else ""
        val tip = if (cells.size > 2) cells.last() else ""

        val metadata = parseTaskMetadata(taskName, "$note $tip")
        taskName = metadata.taskName
        val taskType = metadata.taskType
        val unit = metadata.unit
        val targetValue = metadata.targetValue
        val category = metadata.category
        val description = if (tip.isNotEmpty() && tip != "□" && !tip.contains("完成")) tip else null

        return DailyTask(
            templateId = 0,
            dayOfWeek = dayOfWeek,
            taskName = taskName,
            taskType = taskType,
            unit = unit,
            targetValue = targetValue,
            sortOrder = 0,
            description = description,
            category = category
        )
    }

    /**
     * 从周打卡总表的标题中解析任务（用于没有详细动作的天）
     * @param summary 标题文本
     * @param dayOfWeek 星期数
     * @return 任务列表
     */
    private fun parseTasksFromSummary(summary: String, dayOfWeek: Int): List<DailyTask> {
        val tasks = mutableListOf<DailyTask>()

        // 拆分复合标题（使用 + 分隔）
        val parts = summary.split(Regex("[+，,]")).filter { it.isNotBlank() }

        for ((index, part) in parts.withIndex()) {
            val trimmedPart = part.trim()
            if (trimmedPart.isEmpty()) continue

            val metadata = parseTaskMetadata(trimmedPart, "□")

            tasks.add(
                DailyTask(
                    templateId = 0,
                    dayOfWeek = dayOfWeek,
                    taskName = metadata.taskName,
                    taskType = metadata.taskType,
                    unit = metadata.unit,
                    targetValue = metadata.targetValue,
                    sortOrder = index,
                    description = null,
                    category = metadata.category
                )
            )
        }

        return tasks
    }

    /**
     * 解析星期字段
     * @param dayText 星期文本（如"周一"、"周二"）
     * @return 对应的星期数（1-7），无效返回null
     */
    private fun parseDayOfWeek(dayText: String): Int? {
        return when (dayText) {
            "周一" -> 1
            "周二" -> 2
            "周三" -> 3
            "周四" -> 4
            "周五" -> 5
            "周六" -> 6
            "周日" -> 7
            else -> null
        }
    }

    private data class TaskMetadata(
        val taskName: String,
        val taskType: String,
        val unit: String?,
        val targetValue: Int?,
        val category: TaskCategory
    )

    /**
     * 解析任务名称前缀、任务类型、单位和目标值。
     * 推荐格式：`[力量] 俯卧撑 | ___个 | 目标：20`。
     */
    private fun parseTaskMetadata(taskName: String, note: String): TaskMetadata {
        val categoryMatch = Regex("^\\[([^]]+)]\\s*").find(taskName.trim())
        val category = TaskCategory.fromToken(categoryMatch?.groupValues?.getOrNull(1))
        val cleanName = taskName.trim().replace(Regex("^\\[[^]]+]\\s*"), "").trim()
        val taskType = parseTaskType(note)
        val unit = parseUnit(note)
        val targetValue = parseTargetValue(note)

        return TaskMetadata(
            taskName = cleanName,
            taskType = taskType,
            unit = unit,
            targetValue = if (taskType == "NUMBER" || taskType == "TIMER") targetValue else null,
            category = category
        )
    }

    private fun parseTargetValue(note: String): Int? {
        val match = Regex("(?:目标|target)\\s*[:：=]?\\s*(\\d+)", RegexOption.IGNORE_CASE)
            .find(note)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }
    }

    private val timeUnitPattern = Regex("___\\s*(?:秒|分钟|分|小时|时|min|hour)")

    /**
     * 解析任务类型
     * @param note 备注内容
     * @return 任务类型（CHECKBOX/NUMBER/TIMER）
     * 时间单位（秒/分钟/小时等）的数值输入解析为 TIMER 计时任务，
     * 其余数值输入（含自定义单位）解析为 NUMBER。
     */
    private fun parseTaskType(note: String): String {
        return when {
            note.contains("□") -> "CHECKBOX"
            note.contains("___") && timeUnitPattern.containsMatchIn(note) -> "TIMER"
            note.contains("___") -> "NUMBER"
            note.contains("完成") -> "NUMBER"
            else -> "CHECKBOX"
        }
    }

    /**
     * 解析单位
     * @param note 备注内容
     * @return 单位（个/km/秒/分钟/自定义等），无单位返回null
     */
    private fun parseUnit(note: String): String? {
        val patterns = listOf(
            "___个" to "个",
            "___km" to "km",
            "___公里" to "公里",
            "___秒" to "秒",
            "___分钟" to "分钟",
            "完成___个" to "个"
        )

        for ((pattern, unit) in patterns) {
            if (note.contains(pattern)) {
                return unit
            }
        }

        // 自定义单位：___ 后跟中文字符或字母（如 ___组、___圈）
        val customMatch = Regex("___([\\u4e00-\\u9fa5A-Za-z]+)").find(note)
        if (customMatch != null) {
            return customMatch.groupValues[1]
        }

        return null
    }

    /**
     * 从Markdown内容中提取标题
     * @param markdown 原始Markdown文本
     * @return 标题文本，如果没有找到标题返回null
     */
    fun extractTitle(markdown: String): String? {
        if (markdown.isBlank()) return null

        for (line in markdown.lines()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("#")) {
                val title = trimmed.removePrefix("#").trim()
                return title.replace(Regex("[📅🏃💪🔥⭐️🎯]"), "").trim()
                    .ifEmpty { null }
            }
        }

        return null
    }

    /**
     * 解析简单扁平表格（单层结构）
     * 支持格式：| 周一 | 任务名 | □/完成___个 | 备注 |
     * 每行直接对应一个任务，同一星期可有多行
     */
    private fun parseFlatTable(markdown: String, result: MutableMap<Int, MutableList<DailyTask>>) {
        val lines = markdown.lines()
        var inTable = false

        for (line in lines) {
            val trimmedLine = line.trim()

            // 检测表格开始（表头行：包含"星期"或"周"且包含"训练"/"动作"/"内容"等关键词）
            if (trimmedLine.startsWith("|") && !inTable) {
                val cells = trimmedLine.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                val isHeader = cells.any { it.contains("星期") } ||
                    (cells.any { it.contains("周") } && cells.any { it.contains("训练") || it.contains("动作") || it.contains("内容") })
                if (isHeader) {
                    inTable = true
                    continue
                }
            }

            // 跳过分隔符行
            if (inTable && trimmedLine.startsWith("|--")) {
                continue
            }

            // 解析表格数据行
            if (inTable && trimmedLine.startsWith("|")) {
                val cells = trimmedLine.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                if (cells.size >= 2) {
                    val dayOfWeek = parseDayOfWeek(cells[0])
                    if (dayOfWeek != null) {
                        // 第二列为任务名称
                        val taskName = cells[1]
                        if (taskName.isEmpty()) continue

                        // 第三列为完成状态/类型标识
                        val note = if (cells.size > 2) cells[2] else ""
                        // 第四列为备注/成绩
                        val tip = if (cells.size > 3) cells[3] else ""

                        val fullNote = "$note $tip".trim()
                        val metadata = parseTaskMetadata(taskName, fullNote)
                        val description = tip.ifEmpty { null }

                        val task = DailyTask(
                            templateId = 0,
                            dayOfWeek = dayOfWeek,
                            taskName = metadata.taskName,
                            taskType = metadata.taskType,
                            unit = metadata.unit,
                            targetValue = metadata.targetValue,
                            sortOrder = result[dayOfWeek]?.size ?: 0,
                            description = description,
                            category = metadata.category
                        )
                        result.getOrPut(dayOfWeek) { mutableListOf() }.add(task)
                    }
                }
                continue
            }

            // 遇到非表格行，结束表格解析
            if (inTable && trimmedLine.isNotEmpty() && !trimmedLine.startsWith("|")) {
                inTable = false
            }
        }
    }

    /**
     * 从Markdown内容中提取描述
     * @param markdown 原始Markdown文本
     * @return 描述文本，如果没有找到描述返回null
     */
    fun extractDescription(markdown: String): String? {
        if (markdown.isBlank()) return null

        var foundTitle = false
        for (line in markdown.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("#")) {
                foundTitle = true
                continue
            }
            if (trimmed.startsWith("|") || trimmed.startsWith("---")) continue
            if (foundTitle && !trimmed.startsWith("|")) {
                return trimmed.ifEmpty { null }
            }
        }

        return null
    }
}
