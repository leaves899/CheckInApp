package com.checkin.app.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.checkin.app.domain.stats.HeatmapDataMapper
import com.checkin.app.domain.stats.HeatmapDay
import com.checkin.app.ui.theme.AppColors

/**
 * 日历热力图：GitHub 贡献图风格，列 = 周、行 = 星期（周一在顶部）。
 * 格子颜色随每日完成率分 5 档（0 灰 → 4 深青绿）。
 */
@Composable
fun CalendarHeatmap(
    days: List<HeatmapDay>,
    modifier: Modifier = Modifier
) {
    val weeks = HeatmapDataMapper.groupByWeeks(days)

    Column(modifier = modifier.fillMaxWidth()) {
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colorFor(day))
                    )
                }
            }
        }
    }
}

private fun colorFor(day: HeatmapDay?): Color {
    if (day == null || !day.isTrainingDay) return AppColors.CardBackground
    val alpha = when (HeatmapDataMapper.colorLevel(day.completionRate)) {
        0 -> 0.10f
        1 -> 0.25f
        2 -> 0.45f
        3 -> 0.70f
        else -> 1f
    }
    return AppColors.RingPrimary.copy(alpha = alpha)
}
