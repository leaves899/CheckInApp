package com.checkin.app.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.domain.stats.StatsCalculator
import com.checkin.app.ui.theme.AppColors

/**
 * 任务卡片组件
 * 毛玻璃效果，带左侧彩色条纹
 *
 * @param task 每日任务
 * @param record 打卡记录
 * @param accentColor 强调色
 * @param onCheckIn 打卡回调，参数为(value, isCompleted)
 */
@Composable
fun TaskCard(
    task: DailyTask,
    record: CheckInRecord?,
    accentColor: androidx.compose.ui.graphics.Color,
    onCheckIn: (Int?, Boolean?) -> Unit
) {
    val isCompleted = StatsCalculator.isTaskCompleted(task, record)

    // 动画效果
    val scale by animateFloatAsState(
        targetValue = if (isCompleted) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    val cardBackgroundColor by animateColorAsState(
        targetValue = if (isCompleted) {
            accentColor.copy(alpha = 0.1f)
        } else {
            AppColors.CardBackground
        },
        label = "cardBg"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .scale(scale),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBackgroundColor
        ),
        border = BorderStroke(
            1.dp,
            if (isCompleted) accentColor.copy(alpha = 0.5f) else AppColors.CardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧彩色条纹（带动画）
            val stripeAlpha by animateFloatAsState(
                targetValue = if (isCompleted) 1f else 0.6f,
                label = "stripe"
            )

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .background(
                        accentColor.copy(alpha = stripeAlpha),
                        RoundedCornerShape(2.dp)
                    )
            )

            Spacer(modifier = Modifier.width(12.dp))

            // 任务信息
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.taskName,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCompleted) accentColor else AppColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                if (task.taskType == "NUMBER" && task.targetValue != null) {
                    Text(
                        text = "目标：${task.targetValue}${task.unit.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.TextSecondary
                    )
                }
                task.description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                }
            }

            // 右侧操作区
            when (task.taskType) {
                "CHECKBOX" -> {
                    Checkbox(
                        checked = isCompleted,
                        onCheckedChange = { isChecked ->
                            // 传递新的完成状态
                            onCheckIn(null, isChecked)
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = accentColor,
                            uncheckedColor = AppColors.TextSecondary
                        )
                    )
                }
                "NUMBER" -> {
                    NumberInputChip(
                        value = record?.value,
                        unit = task.unit,
                        targetValue = task.targetValue,
                        accentColor = accentColor,
                        onValueChange = { value, isCompleted ->
                            onCheckIn(value, isCompleted)
                        }
                    )
                }
            }
        }
    }
}
