package com.checkin.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect

/**
 * 打卡助手主题
 * 根据系统设置自动切换深色/浅色主题
 *
 * @param darkTheme 是否使用深色主题，默认跟随系统设置
 * @param content 内容
 */
@Composable
fun CheckInAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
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
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
