package com.checkin.app.domain.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePalettesTest {

    @Test
    fun `default palette is teal`() {
        assertEquals("default", ThemePalettes.DEFAULT.id)
        assertEquals("青绿", ThemePalettes.DEFAULT.name)
        assertEquals(0xFF00D4AA, ThemePalettes.DEFAULT.accentArgb)
    }

    @Test
    fun `all palettes have unique ids and positive colors`() {
        val ids = ThemePalettes.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ThemePalettes.ALL.all { it.accentArgb != 0L })
    }

    @Test
    fun `byId finds known palette`() {
        assertEquals(ThemePalettes.BLUE, ThemePalettes.byId("blue"))
        assertNotNull(ThemePalettes.byId("purple"))
        assertNotNull(ThemePalettes.byId("orange"))
    }

    @Test
    fun `byId returns null for unknown`() {
        assertNull(ThemePalettes.byId("neon"))
    }

    @Test
    fun `isValid checks membership`() {
        assertTrue(ThemePalettes.isValid("default"))
        assertTrue(ThemePalettes.isValid("blue"))
        assertTrue(!ThemePalettes.isValid("unknown"))
    }
}
