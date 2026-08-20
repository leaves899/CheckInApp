package com.checkin.app.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.checkin.app.R
import com.checkin.app.ui.theme.AppColors

/**
 * 底部导航栏组件
 *
 * @param currentRoute 当前路由
 * @param onNavigate 导航回调
 */
@Composable
fun BottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        containerColor = AppColors.BackgroundEnd,
        tonalElevation = 0.dp
    ) {
        // 今日
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_home)) },
            selected = currentRoute == "home",
            onClick = { onNavigate("home") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AppColors.RingPrimary,
                selectedTextColor = AppColors.RingPrimary,
                unselectedIconColor = AppColors.TextSecondary,
                unselectedTextColor = AppColors.TextSecondary,
                indicatorColor = AppColors.RingPrimary.copy(alpha = 0.1f)
            )
        )

        // 统计
        NavigationBarItem(
            icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_stats)) },
            selected = currentRoute == "stats",
            onClick = { onNavigate("stats") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AppColors.RingSecondary,
                selectedTextColor = AppColors.RingSecondary,
                unselectedIconColor = AppColors.TextSecondary,
                unselectedTextColor = AppColors.TextSecondary,
                indicatorColor = AppColors.RingSecondary.copy(alpha = 0.1f)
            )
        )

        // 模板
        NavigationBarItem(
            icon = { Icon(Icons.Default.Description, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_templates)) },
            selected = currentRoute == "templates",
            onClick = { onNavigate("templates") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AppColors.RingTertiary,
                selectedTextColor = AppColors.RingTertiary,
                unselectedIconColor = AppColors.TextSecondary,
                unselectedTextColor = AppColors.TextSecondary,
                indicatorColor = AppColors.RingTertiary.copy(alpha = 0.1f)
            )
        )

        // 设置
        NavigationBarItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_settings)) },
            selected = currentRoute == "settings",
            onClick = { onNavigate("settings") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AppColors.TextPrimary,
                selectedTextColor = AppColors.TextPrimary,
                unselectedIconColor = AppColors.TextSecondary,
                unselectedTextColor = AppColors.TextSecondary,
                indicatorColor = AppColors.TextPrimary.copy(alpha = 0.1f)
            )
        )
    }
}
