package com.checkin.app.data.qr

import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter

/**
 * 二维码生成器（ZXing）。
 *
 * 把文本编码为方形像素数组（ARGB），供 UI 显示/分享。
 */
object QrCodeGenerator {

    /** 默认像素尺寸（宽=高）。 */
    const val DEFAULT_SIZE = 512

    /**
     * 生成二维码像素（ARGB，白底黑点）。
     * @return 尺寸×尺寸 的 ARGB 像素数组；内容超长/编码失败返回 null
     */
    fun generatePixels(text: String, size: Int = DEFAULT_SIZE): IntArray? {
        if (text.isBlank()) return null
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
            val pixels = IntArray(size * size)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    pixels[y * size + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            pixels
        } catch (e: WriterException) {
            null
        }
    }
}
