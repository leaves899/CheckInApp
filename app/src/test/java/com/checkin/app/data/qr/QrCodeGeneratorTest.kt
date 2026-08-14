package com.checkin.app.data.qr

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class QrCodeGeneratorTest {

    @Test
    fun `generates pixels for valid content`() {
        val pixels = QrCodeGenerator.generatePixels("# 计划\n\n| 周一 | 深蹲 | □ |")

        assertNotNull(pixels)
        assertEquals(QrCodeGenerator.DEFAULT_SIZE * QrCodeGenerator.DEFAULT_SIZE, pixels!!.size)
        // 应同时含黑与白像素
        assertTrue(pixels.any { it == android.graphics.Color.BLACK })
        assertTrue(pixels.any { it == android.graphics.Color.WHITE })
    }

    @Test
    fun `blank content returns null`() {
        assertNull(QrCodeGenerator.generatePixels(""))
    }
}
