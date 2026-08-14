package com.checkin.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import com.checkin.app.domain.theme.ThemePalette
import com.checkin.app.domain.theme.ThemePalettes

/**
 * 打卡助手主题
 * 根据系统设置自动切换深色/浅色主题，并应用自定义强调色。
 *
 * @param darkTheme 是否使用深色主题，默认跟随系统设置
 * @param accent 自定义主题强调色，默认青绿
 * @param content 内容
 */
@Composable
fun CheckInAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: ThemePalette = ThemePalettes.DEFAULT,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    // 同步更新 AppColors
    SideEffect {
        if (darkTheme) {
            AppColors.applyDarkTheme()
        } else {
            AppColors.applyLightTheme()
        }
        AppColors.applyAccent(Color(accent.accentArgb))
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
