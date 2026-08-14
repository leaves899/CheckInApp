package com.checkin.app.domain.template

import com.checkin.app.data.model.PlanTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateShareFormatterTest {

    private fun template(
        name: String = "减脂增肌跑步版",
        description: String = "低体脂、紧实线条",
        markdown: String = "| 周一 | 深蹲 | □ |"
    ) = PlanTemplate(
        id = 1L,
        name = name,
        description = description,
        markdownContent = markdown,
        createdAt = 1L,
        isActive = true
    )

    @Test
    fun format_prependsTitleWhenContentHasNoHeading() {
        val text = TemplateShareFormatter.format(template())

        assertTrue(text.startsWith("# 减脂增肌跑步版"))
        assertTrue(text.contains("| 周一 | 深蹲 | □ |"))
    }

    @Test
    fun format_keepsExistingHeadingWithoutDuplicatingTitle() {
        val t = template(markdown = "# 我的计划\n\n| 周一 | 深蹲 | □ |")
        val text = TemplateShareFormatter.format(t)

        assertTrue(text.startsWith("# 我的计划"))
        // 不重复拼接模板名标题
        assertTrue(!text.contains("# 减脂增肌跑步版"))
        assertTrue(text.contains("| 周一 | 深蹲 | □ |"))
    }

    @Test
    fun format_includesDescriptionAsBlockquote() {
        val text = TemplateShareFormatter.format(template())

        assertTrue(text.contains("> 低体脂、紧实线条"))
    }

    @Test
    fun format_omitsEmptyDescription() {
        val text = TemplateShareFormatter.format(template(description = "   "))

        assertTrue(!text.contains(">"))
        assertTrue(!text.contains("低体脂"))
    }

    @Test
    fun format_preservesFullMarkdownContent() {
        val markdown = """
            | 星期 | 训练内容 | 完成 |
            |------|----------|------|
            | 周一 | 深蹲 | ___个 |
            | 周二 | 跑步 | ___km |
        """.trimIndent()
        val text = TemplateShareFormatter.format(template(markdown = markdown))

        assertTrue(text.contains("| 周二 | 跑步 | ___km |"))
    }

    @Test
    fun format_joinsSectionsWithBlankLine() {
        val text = TemplateShareFormatter.format(template())

        val lines = text.split("\n")
        // 标题、内容、描述三节之间有空行
        assertEquals("# 减脂增肌跑步版", lines[0])
        assertEquals("", lines[1])
        assertEquals("| 周一 | 深蹲 | □ |", lines[2])
        assertEquals("", lines[3])
        assertEquals("> 低体脂、紧实线条", lines[4])
    }
}
