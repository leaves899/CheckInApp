package com.checkin.app.domain.template

import com.checkin.app.domain.parser.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateEditorValidatorTest {

    private val parser = MarkdownParser()

    private val validMarkdown = """
        | 星期 | 训练内容 | 完成 | 备注 |
        |------|----------|------|------|
        | 周一 | [力量] 深蹲 | □ | |
        | 周二 | [跑步] 跑步 | ___km | 目标：5 |
    """.trimIndent()

    @Test
    fun emptyName_invalid() {
        val result = TemplateEditorValidator.validate("", validMarkdown, parser)
        assertFalse(result.isValid)
        assertEquals("请输入模板名称", result.message)
    }

    @Test
    fun emptyMarkdown_invalid() {
        val result = TemplateEditorValidator.validate("计划", "", parser)
        assertFalse(result.isValid)
    }

    @Test
    fun emptyTable_invalid() {
        val markdown = """
            | 星期 | 训练内容 | 完成 |
            |------|----------|------|
        """.trimIndent()
        val result = TemplateEditorValidator.validate("计划", markdown, parser)
        assertFalse(result.isValid)
        assertTrue(result.message.contains("没有可识别"))
    }

    @Test
    fun numberWithoutTarget_invalid() {
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | 俯卧撑 | ___个 | |
        """.trimIndent()
        val result = TemplateEditorValidator.validate("计划", markdown, parser)
        assertFalse(result.isValid)
        assertTrue(result.message.contains("目标"))
    }

    @Test
    fun timerWithoutTarget_invalid() {
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | 平板支撑 | ___秒 | |
        """.trimIndent()
        val result = TemplateEditorValidator.validate("计划", markdown, parser)
        assertFalse(result.isValid)
        assertTrue(result.message.contains("目标"))
    }

    @Test
    fun timerWithTarget_valid() {
        val markdown = """
            | 星期 | 训练内容 | 完成 | 备注 |
            |------|----------|------|------|
            | 周一 | 平板支撑 | ___秒 | 目标：60 |
        """.trimIndent()
        val result = TemplateEditorValidator.validate("计划", markdown, parser)
        assertTrue(result.isValid)
        assertTrue(result.taskCount >= 1)
    }

    @Test
    fun validPlan_canSave() {
        val result = TemplateEditorValidator.validate("减脂计划", validMarkdown, parser)
        assertTrue(result.isValid)
        assertTrue(result.taskCount >= 2)
        assertTrue(result.message.contains("可保存"))
    }

    @Test
    fun dirtyDetection() {
        assertFalse(
            TemplateEditorValidator.isDirty("a", "b", "c", "a", "b", "c")
        )
        assertTrue(
            TemplateEditorValidator.isDirty("a", "b", "c", "a", "b", "c-changed")
        )
    }
}
