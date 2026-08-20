package com.checkin.app.domain.qr

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrContentTest {

    @Test
    fun `valid markdown is allowed`() {
        assertTrue(QrContent.isValidForQr("# 计划\n\n| 周一 | 深蹲 | □ |"))
    }

    @Test
    fun `blank content is rejected`() {
        assertFalse(QrContent.isValidForQr(""))
        assertFalse(QrContent.isValidForQr("   "))
    }

    @Test
    fun `overlong content is rejected`() {
        val long = "x".repeat(QrContent.MAX_LENGTH + 100)

        assertFalse(QrContent.isValidForQr(long))
    }
}
