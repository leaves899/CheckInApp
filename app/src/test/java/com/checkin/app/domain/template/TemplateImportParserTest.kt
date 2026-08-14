package com.checkin.app.domain.template

import com.checkin.app.domain.parser.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateImportParserTest {

    private val parser = MarkdownParser()

    @Test
    fun `valid markdown extracts title description and task count`() {
        val markdown = """
            # 减脂训练计划

            > 低体脂、紧实线条

            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | [力量] 深蹲 | ___个 | 目标：20 |
            | 周二 | [跑步] 跑步 | ___km | 目标：5 |
        """.trimIndent()

        val result = TemplateImportParser.parse(markdown, parser)

        assertNotNull(result)
        assertEquals("减脂训练计划", result!!.name)
        assertTrue(result.description.isNotEmpty())
        assertEquals(2, result.taskCount)
        assertEquals(markdown, result.markdown)
    }

    @Test
    fun `markdown without heading falls back to default name`() {
        val markdown = """
            | 星期 | 训练内容 | 完成 |
            |------|----------|------|
            | 周一 | 深蹲 | □ |
        """.trimIndent()

        val result = TemplateImportParser.parse(markdown, parser)

        assertNotNull(result)
        assertEquals("导入模板", result!!.name)
        assertEquals(1, result.taskCount)
    }

    @Test
    fun `blank text is rejected`() {
        assertNull(TemplateImportParser.parse("   ", parser))
        assertNull(TemplateImportParser.parse("", parser))
    }

    @Test
    fun `text without recognizable tasks is rejected`() {
        val text = "# 无任务\n\n这是一段普通文字"

        assertNull(TemplateImportParser.parse(text, parser))
    }
}
