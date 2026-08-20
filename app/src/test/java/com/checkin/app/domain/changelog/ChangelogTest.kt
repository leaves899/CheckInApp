package com.checkin.app.domain.changelog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogTest {

    @Test
    fun `entries cover all major versions`() {
        val versions = Changelog.entries.map { it.version }

        assertTrue(versions.containsAll(listOf("1.1.0", "1.2.0", "1.3.0", "2.0.0", "2.1.0", "2.2.0", "2.3.0", "3.0.0")))
        assertEquals("3.0.0", versions.first())
        assertEquals("1.1.0", versions.last())
    }

    @Test
    fun `every entry has highlights`() {
        assertTrue(Changelog.entries.all { it.highlights.isNotEmpty() })
        assertTrue(Changelog.entries.all { it.title.isNotBlank() })
    }

    @Test
    fun `entryFor finds known version`() {
        val entry = Changelog.entryFor("2.1.0")

        assertNotNull(entry)
        assertEquals("健康数据与个性化", entry!!.title)
        assertTrue(entry.highlights.contains("自定义主题"))
    }

    @Test
    fun `entryFor returns null for unknown`() {
        assertNull(Changelog.entryFor("9.9.9"))
    }
}
