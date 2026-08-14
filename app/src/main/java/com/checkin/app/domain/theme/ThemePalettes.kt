package com.checkin.app.domain.theme

/**
 * 主题色板（纯逻辑，无 Android 依赖）。
 *
 * 预设强调色（ARGB）供自定义主题使用；应用层负责转换为 Compose Color。
 */
data class ThemePalette(
    val id: String,
    val name: String,
    val accentArgb: Long
)

object ThemePalettes {

    /** 默认：青绿。 */
    val DEFAULT = ThemePalette("default", "青绿", 0xFF00D4AA)

    /** 蓝色。 */
    val BLUE = ThemePalette("blue", "蓝色", 0xFF5B8DEF)

    /** 紫色。 */
    val PURPLE = ThemePalette("purple", "紫色", 0xFF9B7BFF)

    /** 橙色。 */
    val ORANGE = ThemePalette("orange", "橙色", 0xFFFF9A3C)

    /** 全部可选色板。 */
    val ALL = listOf(DEFAULT, BLUE, PURPLE, ORANGE)

    /** 按 id 查找；未知 id 返回 null。 */
    fun byId(id: String): ThemePalette? = ALL.firstOrNull { it.id == id }

    /** id 是否合法。 */
    fun isValid(id: String): Boolean = byId(id) != null
}
