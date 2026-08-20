package com.checkin.app.domain.plan

/**
 * 循环计划（按星期轮换模板）纯逻辑，无 Android 依赖。
 *
 * 每个模板可绑定“生效星期”（如 周一/三/五），
 * 首页按当天星期只取启用模板中当天生效的任务。
 */
object DayRotationCalculator {

    /** 星期 1=周一 .. 7=周日。 */
    val ALL_DAYS = (1..7).toSet()

    /**
     * 解析星期文本："1,3,5" → Set(1,3,5)；空白返回 null（表示不限制）。
     * 非法项忽略；全部非法或空段返回空集。
     */
    fun parseDays(raw: String?): Set<Int>? {
        if (raw.isNullOrBlank()) return null
        val days = raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
        return days.ifEmpty { null }
    }

    /**
     * 解析轮换配置文本："1:1,3,5;2:2,4" → Map(1 to Set(1,3,5), 2 to Set(2,4))。
     * 无生效星期限制的模板以空集表示（null 在 [templatesForDay] 中视为不限制）。
     */
    fun parseConfig(raw: String): Map<Long, Set<Int>?> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<Long, Set<Int>?>()
        raw.split(";").forEach { segment ->
            val parts = segment.trim().split(":")
            if (parts.size != 2) return@forEach
            val templateId = parts[0].trim().toLongOrNull() ?: return@forEach
            result[templateId] = parseDays(parts[1])
        }
        return result
    }

    /** 格式化轮换配置为文本。 */
    fun formatConfig(map: Map<Long, Set<Int>?>): String =
        map.entries.joinToString(";") { (id, days) ->
            id.toString() + ":" + (days?.sorted()?.joinToString(",") ?: "")
        }

    /**
     * 过滤给定星期启用的模板。
     * @param templates 模板 id 与生效星期（null = 不限制，每天都启用）
     * @param dayOfWeek 星期（1-7）
     * @return 启用的模板 id 列表（保持输入顺序）
     */
    fun templatesForDay(
        templates: List<Pair<Long, Set<Int>?>>,
        dayOfWeek: Int
    ): List<Long> = templates
        .filter { (_, days) -> days == null || dayOfWeek in days }
        .map { (id, _) -> id }
}
