package com.checkin.app.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkin.app.domain.achievement.AchievementCalculator
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.AchievementViewModel

/**
 * 成就区块：徽章网格（已解锁高亮、未解锁上锁），供统计页展示。
 */
@Composable
fun AchievementSection(viewModel: AchievementViewModel) {
    val achievements by viewModel.achievements.collectAsState()
    val unlockedCount by viewModel.unlockedCount.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🏆 成就",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${unlockedCount}/${achievements.size} 已解锁",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.RingPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (achievements.isEmpty()) {
                Text(
                    text = "打卡后自动解锁徽章",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
            } else {
                achievements.chunked(2).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { achievement ->
                            AchievementBadge(
                                achievement = achievement,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun AchievementBadge(
    achievement: AchievementCalculator.Achievement,
    modifier: Modifier
) {
    Card(
        modifier = modifier.padding(horizontal = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (achievement.unlocked) {
                AppColors.RingPrimary.copy(alpha = 0.12f)
            } else {
                AppColors.CardBackground
            }
        ),
        border = if (achievement.unlocked) {
            BorderStroke(1.dp, AppColors.RingPrimary.copy(alpha = 0.5f))
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (achievement.unlocked) achievement.emoji else "🔒",
                fontSize = 28.sp
            )
            Text(
                text = achievement.title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (achievement.unlocked) AppColors.TextPrimary else AppColors.TextSecondary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = achievement.description,
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${achievement.current}/${achievement.target}",
                style = MaterialTheme.typography.labelSmall,
                color = if (achievement.unlocked) AppColors.RingPrimary else AppColors.TextSecondary
            )
        }
    }
}
