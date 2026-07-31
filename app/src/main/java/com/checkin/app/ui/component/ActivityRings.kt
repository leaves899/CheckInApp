package com.checkin.app.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.checkin.app.ui.theme.AppColors

/**
 * 活动圆环组件
 * 展示每日任务完成进度，类似小米运动健康的三环设计
 *
 * @param strengthProgress 力量训练进度（0.0~1.0）
 * @param runProgress 跑步进度（0.0~1.0）
 * @param absProgress 腹肌训练进度（0.0~1.0）
 * @param overallProgress 整体完成率（0.0~1.0），用于中间数字显示
 * @param modifier 修饰符
 */
@Composable
fun ActivityRings(
    strengthProgress: Float,
    runProgress: Float,
    absProgress: Float,
    overallProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    // 动画效果
    var animationStarted by remember { mutableStateOf(false) }

    LaunchedEffect(strengthProgress, runProgress, absProgress, overallProgress) {
        animationStarted = true
    }

    val animatedStrength by animateFloatAsState(
        targetValue = if (animationStarted) strengthProgress else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing
        ),
        label = "strength_animation"
    )

    val animatedRun by animateFloatAsState(
        targetValue = if (animationStarted) runProgress else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing
        ),
        label = "run_animation"
    )

    val animatedAbs by animateFloatAsState(
        targetValue = if (animationStarted) absProgress else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing
        ),
        label = "abs_animation"
    )

    val animatedOverall by animateFloatAsState(
        targetValue = if (animationStarted) overallProgress else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing
        ),
        label = "overall_animation"
    )

    Box(
        modifier = modifier.size(200.dp),
        contentAlignment = Alignment.Center
    ) {
        // 外环 - 力量训练（青绿色）
        CircularProgressIndicator(
            progress = { animatedStrength },
            modifier = Modifier.size(180.dp),
            strokeWidth = 12.dp,
            color = AppColors.RingPrimary,
            trackColor = AppColors.RingBackground
        )

        // 中环 - 跑步（蓝色）
        CircularProgressIndicator(
            progress = { animatedRun },
            modifier = Modifier.size(140.dp),
            strokeWidth = 12.dp,
            color = AppColors.RingSecondary,
            trackColor = AppColors.RingBackground
        )

        // 内环 - 腹肌（红色）
        CircularProgressIndicator(
            progress = { animatedAbs },
            modifier = Modifier.size(100.dp),
            strokeWidth = 12.dp,
            color = AppColors.RingTertiary,
            trackColor = AppColors.RingBackground
        )

        // 中心数字 - 今日完成百分比（使用整体完成率）
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(animatedOverall * 100).toInt()}%",
                style = androidx.compose.material3.MaterialTheme.typography.headlineLarge,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "今日完成",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary
            )
        }
    }
}
