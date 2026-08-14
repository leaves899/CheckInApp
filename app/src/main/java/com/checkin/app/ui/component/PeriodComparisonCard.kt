package com.checkin.app.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkin.app.domain.stats.PeriodComparison
import com.checkin.app.ui.theme.AppColors
import java.util.Locale

/**
 * 周期对比卡片：本期 vs 上一周期（周/月）的完成率与完成次数。
 */
@Composable
fun PeriodComparisonCard(
    title: String,
    comparison: PeriodComparison?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "📈 $title",
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (comparison == null) {
                Text(
                    text = "暂无对比数据",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
                return@Card
            }

            val deltaText = String.format(
                Locale.US,
                "%+.1f%%",
                comparison.deltaRate * 100
            )
            val deltaColor = if (comparison.improved) AppColors.RingPrimary else AppColors.Error

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "本期 ${(comparison.currentRate * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = "上期 ${(comparison.previousRate * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextSecondary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.titleMedium,
                        color = deltaColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "完成 ${comparison.currentCompleted} 次（上期 ${comparison.previousCompleted}）",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.TextSecondary
                    )
                }
            }
        }
    }
}
