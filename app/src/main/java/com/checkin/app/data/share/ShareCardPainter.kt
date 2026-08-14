package com.checkin.app.data.share

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.checkin.app.domain.share.ShareCardLayout

/**
 * 图片分享卡片绘制器（android.graphics，Robolectric 可测）。
 *
 * 按 [ShareCardLayout] 的行数据把打卡成果绘制到 Bitmap。
 */
object ShareCardPainter {

    /**
     * 绘制分享卡片 Bitmap。
     * @return 绘制完成的 Bitmap（与传入尺寸一致）
     */
    fun draw(
        width: Int = ShareCardLayout.WIDTH.toInt(),
        height: Int = ShareCardLayout.HEIGHT.toInt(),
        dateLabel: String,
        weeklyRate: Float,
        streakDays: Int,
        totalCheckIns: Int,
        unlockedBadges: Int,
        totalBadges: Int,
        achievedGoals: Int,
        accentColor: Int = Color.rgb(0, 212, 170)
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // 背景渐变
        val background = Paint().apply { shader = createGradient(width, height) }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)
        // 顶部强调条
        canvas.drawRect(0f, 0f, width.toFloat(), height * 0.04f, Paint().apply { color = accentColor })

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = width * 0.07f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(ShareCardLayout.TITLE, width / 2f, height * 0.22f, titlePaint)

        val linePaint = Paint().apply {
            color = Color.WHITE
            textSize = width * 0.055f
            textAlign = Paint.Align.CENTER
        }
        val footerPaint = Paint().apply {
            color = Color.rgb(139, 148, 158)
            textSize = width * 0.035f
            textAlign = Paint.Align.CENTER
        }

        val lines = ShareCardLayout.buildLines(
            dateLabel, weeklyRate, streakDays, totalCheckIns,
            unlockedBadges, totalBadges, achievedGoals
        )
        var y = height * 0.36f
        for (line in lines) {
            canvas.drawText(line.text, width / 2f, y, linePaint)
            y += height * 0.08f
        }
        canvas.drawText(ShareCardLayout.FOOTER, width / 2f, height * 0.94f, footerPaint)
        return bitmap
    }

    private fun createGradient(width: Int, height: Int): android.graphics.Shader {
        return android.graphics.LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(Color.rgb(13, 17, 23), Color.rgb(22, 27, 34)),
            null,
            android.graphics.Shader.TileMode.CLAMP
        )
    }
}
