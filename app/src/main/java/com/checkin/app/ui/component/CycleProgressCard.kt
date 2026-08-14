package com.checkin.app.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkin.app.domain.plan.CycleProgress
import com.checkin.app.ui.theme.AppColors

/**
 * 训练周期进度卡片：当前阶段、周期内周数与进度条。
 */
@Composable
fun CycleProgressCard(
    progress: CycleProgress,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "🔄 " + (progress.currentPhase?.name ?: "训练周期"),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "第 " + progress.weekInCycle + "/" + progress.totalWeeks + " 周",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.RingPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress.progress },
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.RingPrimary,
                trackColor = AppColors.CardBorder
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (progress.isComplete) {
                    "🎉 周期已完成"
                } else {
                    "本阶段第 " + progress.weekInPhase + " 周 · 剩余 " + progress.daysLeft + " 天"
                },
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary
            )
        }
    }
}
