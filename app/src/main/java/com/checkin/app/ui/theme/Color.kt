package com.checkin.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 小米运动健康风格配色方案
 * 深色主题（默认）
 */
object AppColors {
    // 主背景渐变
    var BackgroundStart = Color(0xFF0D1117)
    var BackgroundEnd = Color(0xFF161B22)

    // 卡片背景（半透明毛玻璃）
    var CardBackground = Color(0x1AFFFFFF)  // 10%白色透明
    var CardBorder = Color(0x33FFFFFF)      // 20%白色透明

    // 圆环颜色
    var RingPrimary = Color(0xFF00D4AA)     // 强调色（可随自定义主题变化）- 力量训练
    val RingSecondary = Color(0xFF5B8DEF)   // 蓝色 - 跑步
    val RingTertiary = Color(0xFFFF6B6B)    // 红色 - 腹肌
    var RingBackground = Color(0x1AFFFFFF)  // 圆环底色

    // 文字颜色
    var TextPrimary = Color(0xFFFFFFFF)     // 纯白
    var TextSecondary = Color(0xFF8B949E)   // 灰色
    var TextAccent = Color(0xFF00D4AA)      // 强调色（可随自定义主题变化）

    // 状态颜色
    var Success = Color(0xFF00D4AA)
    val Warning = Color(0xFFFFB347)
    val Error = Color(0xFFFF6B6B)

    // 渐变色（用于卡片装饰）
    var GradientGreen = listOf(Color(0xFF00D4AA), Color(0xFF00B894))
    val GradientBlue = listOf(Color(0xFF5B8DEF), Color(0xFF3B6FD4))
    val GradientRed = listOf(Color(0xFFFF6B6B), Color(0xFFEE5A5A))
    val GradientOrange = listOf(Color(0xFFFFB347), Color(0xFFFF9A3C))

    /**
     * 切换到深色主题
     */
    fun applyDarkTheme() {
        BackgroundStart = Color(0xFF0D1117)
        BackgroundEnd = Color(0xFF161B22)
        CardBackground = Color(0x1AFFFFFF)
        CardBorder = Color(0x33FFFFFF)
        RingBackground = Color(0x1AFFFFFF)
        TextPrimary = Color(0xFFFFFFFF)
        TextSecondary = Color(0xFF8B949E)
        TextAccent = Color(0xFF00D4AA)
    }

    /**
     * 切换到浅色主题
     */
    fun applyLightTheme() {
        BackgroundStart = Color(0xFFF8F9FA)
        BackgroundEnd = Color(0xFFE9ECEF)
        CardBackground = Color(0xFFFFFFFF)
        CardBorder = Color(0xFFDEE2E6)
        RingBackground = Color(0xFFE9ECEF)
        TextPrimary = Color(0xFF212529)
        TextSecondary = Color(0xFF6C757D)
        TextAccent = Color(0xFF00B894)
    }

    /**
     * 应用自定义主题强调色（不改变背景/文字基色）。
     */
    fun applyAccent(accent: Color) {
        RingPrimary = accent
        TextAccent = accent
        Success = accent
        GradientGreen = listOf(accent, Color(0xFF00B894))
    }
}

// 浅色主题
val LightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = Color(0xFF00B894),
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    onPrimary = Color(0xFFFFFFFF),
    onBackground = Color(0xFF212529),
    onSurface = Color(0xFF212529)
)

// 深色主题
val DarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = AppColors.RingPrimary,
    background = AppColors.BackgroundStart,
    surface = AppColors.BackgroundEnd,
    onPrimary = AppColors.TextPrimary,
    onBackground = AppColors.TextPrimary,
    onSurface = AppColors.TextPrimary
)
