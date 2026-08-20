package com.checkin.app.domain.template

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateFileNamingTest {

    @Test
    fun `baseName keeps plain name`() {
        assertEquals("减脂增肌跑步版", TemplateFileNaming.baseName("减脂增肌跑步版"))
    }

    @Test
    fun `baseName replaces illegal characters`() {
        assertEquals("A_B_C", TemplateFileNaming.baseName("A/B\\C"))
    }

    @Test
    fun `baseName trims long names`() {
        val long = "x".repeat(TemplateFileNaming.MAX_NAME_LENGTH + 50)

        assertTrue(TemplateFileNaming.baseName(long).length <= TemplateFileNaming.MAX_NAME_LENGTH)
    }

    @Test
    fun `baseName falls back for blank`() {
        assertEquals("template", TemplateFileNaming.baseName(""))
        assertEquals("template", TemplateFileNaming.baseName("   "))
    }

    @Test
    fun `fileName appends md extension`() {
        assertEquals("我的计划.md", TemplateFileNaming.fileName("我的计划"))
    }
}
