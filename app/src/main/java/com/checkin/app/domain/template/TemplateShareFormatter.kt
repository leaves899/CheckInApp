package com.checkin.app.domain.template

import com.checkin.app.data.model.PlanTemplate

/**
 * 模板分享文本格式化（纯逻辑，无 Android 依赖）。
 *
 * 生成用于复制/系统分享的模板文本：
 * - Markdown 内容本身无标题时，补上 “# 模板名” 标题行；
 * - 有描述时以 blockquote（> 描述）附加；
 * - 原 Markdown 内容原样保留（trim 后）。
 */
object TemplateShareFormatter {

    /** 生成模板的分享/复制文本。 */
    fun format(template: PlanTemplate): String {
        val content = template.markdownContent.trim()
        val titleLine = if (content.startsWith("#")) {
            null
        } else {
            "# " + template.name.trim()
        }
        val description = template.description.trim()
            .takeIf { it.isNotBlank() }
            ?.let { "> " + it }
        // 标题（缺省时补）→ 内容 → 描述附注，保证分享文本始终以标题开头
        return listOfNotNull(titleLine, content, description).joinToString("\n\n")
    }
}
