package com.checkin.app.domain.template

/**
 * 模板导出文件名策略（纯逻辑，无 Android 依赖）。
 *
 * 把模板名转换为安全的 .md 文件名（替换非法字符、截断长度）。
 */
object TemplateFileNaming {

    /** 文件名最大长度（不含扩展名）。 */
    const val MAX_NAME_LENGTH = 50

    private val ILLEGAL = Regex("[\\\\/:*?\"<>|\\s]")

    /**
     * 生成模板导出文件名（不含扩展名）。
     * @return 安全文件名；空名回退 "template"
     */
    fun baseName(name: String): String {
        val cleaned = ILLEGAL.replace(name.trim(), "_")
            .take(MAX_NAME_LENGTH)
            .trim('_')
        return cleaned.ifEmpty { "template" }
    }

    /** 完整文件名（.md）。 */
    fun fileName(name: String): String = baseName(name) + ".md"
}
