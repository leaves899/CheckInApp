package com.checkin.app.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.StatisticsViewModel

/**
 * 统计界面
 * 显示周/月统计数据
 */
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("本周", "本月")

    val weeklyCompletionRate by viewModel.weeklyCompletionRate.collectAsState()
    val monthlyCompletionRate by viewModel.monthlyCompletionRate.collectAsState()
    val streakDays by viewModel.streakDays.collectAsState()
    val dailyCompletionRates by viewModel.dailyCompletionRates.collectAsState()
    val projectProgressData by viewModel.projectProgressData.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        AppColors.BackgroundStart,
                        AppColors.BackgroundEnd
                    )
                )
            )
            .padding(20.dp)
    ) {
        Text(
            text = "📊 统计",
            style = MaterialTheme.typography.headlineMedium,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 连续打卡天数
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.CardBackground
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🔥 连续打卡",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextSecondary
                )
                Text(
                    text = "$streakDays 天",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.RingPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 周/月切换标签
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = AppColors.BackgroundEnd,
            contentColor = AppColors.TextPrimary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = AppColors.RingPrimary
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTab == index) AppColors.RingPrimary
                            else AppColors.TextSecondary
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 统计内容
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            when (selectedTab) {
                0 -> WeeklyStatsContent(
                    completionRate = weeklyCompletionRate,
                    dailyCompletionRates = dailyCompletionRates,
                    viewModel = viewModel
                )
                1 -> MonthlyStatsContent(
                    completionRate = monthlyCompletionRate,
                    projectProgressData = projectProgressData,
                    viewModel = viewModel
                )
            }
        }
    }
}

/**
 * 本周统计内容
 */
@Composable
fun WeeklyStatsContent(
    completionRate: Float,
    dailyCompletionRates: List<Pair<String, Float>>,
    viewModel: StatisticsViewModel
) {
    Column {
        // 完成率卡片
        StatsCard(
            title = "本周完成率",
            value = "${(completionRate * 100).toInt()}%",
            color = AppColors.RingPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 完成率趋势折线图
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.CardBackground
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "📈 完成率趋势",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                // 使用Vico折线图
                CompletionRateLineChart(
                    dailyRates = dailyCompletionRates,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }
        }
    }
}

/**
 * 本月统计内容
 */
@Composable
fun MonthlyStatsContent(
    completionRate: Float,
    projectProgressData: List<Pair<String, Int>>,
    viewModel: StatisticsViewModel
) {
    Column {
        // 完成率卡片
        StatsCard(
            title = "本月完成率",
            value = "${(completionRate * 100).toInt()}%",
            color = AppColors.RingSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 项目进步柱状图
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.CardBackground
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "📊 项目进步",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                // 使用Vico柱状图
                ProjectProgressBarChart(
                    projectData = projectProgressData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }
        }
    }
}

/**
 * 统计卡片
 */
@Composable
fun StatsCard(
    title: String,
    value: String,
    color: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.CardBackground
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * 完成率折线图
 * 显示每天的完成率趋势
 */
@Composable
fun CompletionRateLineChart(
    dailyRates: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    if (dailyRates.isEmpty()) {
        // 无数据时显示提示
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "暂无数据",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary
            )
        }
        return
    }

    // 动画进度
    var animationProgress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(
        targetValue = animationProgress,
        animationSpec = tween(durationMillis = 1000),
        label = "chartAnimation"
    )

    // 启动动画
    LaunchedEffect(dailyRates) {
        animationProgress = 0f
        animationProgress = 1f
    }

    // 折线图绘制
    Canvas(
        modifier = modifier
            .background(AppColors.CardBackground)
            .padding(16.dp)
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val padding = 40f

        // 计算数据范围
        val maxValue = dailyRates.maxOf { it.second }.coerceAtLeast(1f)
        val minValue = 0f
        val valueRange = maxValue - minValue

        // 绘制坐标轴
        drawLine(
            color = Color.Gray,
            start = Offset(padding, 0f),
            end = Offset(padding, canvasHeight - padding),
            strokeWidth = 1f
        )
        drawLine(
            color = Color.Gray,
            start = Offset(padding, canvasHeight - padding),
            end = Offset(canvasWidth, canvasHeight - padding),
            strokeWidth = 1f
        )

        // 绘制网格线
        val gridLines = 5
        for (i in 0..gridLines) {
            val y = canvasHeight - padding - (i.toFloat() / gridLines) * (canvasHeight - padding)
            drawLine(
                color = Color.Gray.copy(alpha = 0.3f),
                start = Offset(padding, y),
                end = Offset(canvasWidth, y),
                strokeWidth = 0.5f
            )
        }

        // 绘制折线
        if (dailyRates.size > 1) {
            val path = Path()
            val pointSpacing = (canvasWidth - padding * 2) / (dailyRates.size - 1)

            dailyRates.forEachIndexed { index, (_, rate) ->
                val x = padding + index * pointSpacing
                val normalizedValue = (rate - minValue) / valueRange
                val y = canvasHeight - padding - normalizedValue * (canvasHeight - padding) * animatedProgress

                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }

                // 绘制数据点
                drawCircle(
                    color = AppColors.RingPrimary,
                    radius = 4f,
                    center = Offset(x, y)
                )
            }

            // 绘制折线
            drawPath(
                path = path,
                color = AppColors.RingPrimary,
                style = Stroke(width = 2f)
            )
        }

        // 绘制X轴标签
        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.GRAY
            textSize = 10.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
        }

        dailyRates.forEachIndexed { index, (label, _) ->
            val x = padding + index * ((canvasWidth - padding * 2) / (dailyRates.size - 1).coerceAtLeast(1))
            drawContext.canvas.nativeCanvas.drawText(
                label,
                x,
                canvasHeight - 5f,
                textPaint
            )
        }

        // 绘制Y轴标签
        val yTextPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.GRAY
            textSize = 10.sp.toPx()
            textAlign = android.graphics.Paint.Align.RIGHT
        }

        for (i in 0..gridLines) {
            val value = minValue + (i.toFloat() / gridLines) * valueRange
            val y = canvasHeight - padding - (i.toFloat() / gridLines) * (canvasHeight - padding)
            drawContext.canvas.nativeCanvas.drawText(
                "${(value * 100).toInt()}%",
                padding - 5f,
                y + 4f,
                yTextPaint
            )
        }
    }
}

/**
 * 项目进步柱状图
 * 显示每个项目的累计数值
 */
@Composable
fun ProjectProgressBarChart(
    projectData: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    if (projectData.isEmpty()) {
        // 无数据时显示提示
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "暂无数据",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary
            )
        }
        return
    }

    // 动画进度
    var animationProgress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(
        targetValue = animationProgress,
        animationSpec = tween(durationMillis = 1000),
        label = "chartAnimation"
    )

    // 启动动画
    LaunchedEffect(projectData) {
        animationProgress = 0f
        animationProgress = 1f
    }

    // 柱状图绘制
    Canvas(
        modifier = modifier
            .background(AppColors.CardBackground)
            .padding(16.dp)
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val padding = 40f

        // 计算数据范围
        val maxValue = projectData.maxOf { it.second }.coerceAtLeast(1)
        val valueRange = maxValue.toFloat()

        // 绘制坐标轴
        drawLine(
            color = Color.Gray,
            start = Offset(padding, 0f),
            end = Offset(padding, canvasHeight - padding),
            strokeWidth = 1f
        )
        drawLine(
            color = Color.Gray,
            start = Offset(padding, canvasHeight - padding),
            end = Offset(canvasWidth, canvasHeight - padding),
            strokeWidth = 1f
        )

        // 绘制网格线
        val gridLines = 5
        for (i in 0..gridLines) {
            val y = canvasHeight - padding - (i.toFloat() / gridLines) * (canvasHeight - padding)
            drawLine(
                color = Color.Gray.copy(alpha = 0.3f),
                start = Offset(padding, y),
                end = Offset(canvasWidth, y),
                strokeWidth = 0.5f
            )
        }

        // 绘制柱状图
        val barWidth = (canvasWidth - padding * 2) / projectData.size * 0.6f
        val barSpacing = (canvasWidth - padding * 2) / projectData.size * 0.4f

        projectData.forEachIndexed { index, (_, value) ->
            val x = padding + index * (barWidth + barSpacing) + barSpacing / 2
            val normalizedValue = value.toFloat() / valueRange
            val barHeight = normalizedValue * (canvasHeight - padding) * animatedProgress
            val y = canvasHeight - padding - barHeight

            // 绘制柱子
            drawRect(
                color = AppColors.RingSecondary,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight)
            )
        }

        // 绘制X轴标签
        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.GRAY
            textSize = 10.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
        }

        projectData.forEachIndexed { index, (label, _) ->
            val x = padding + index * (barWidth + barSpacing) + barSpacing / 2 + barWidth / 2
            drawContext.canvas.nativeCanvas.drawText(
                label,
                x,
                canvasHeight - 5f,
                textPaint
            )
        }

        // 绘制Y轴标签
        val yTextPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.GRAY
            textSize = 10.sp.toPx()
            textAlign = android.graphics.Paint.Align.RIGHT
        }

        for (i in 0..gridLines) {
            val value = (i.toFloat() / gridLines) * valueRange
            val y = canvasHeight - padding - (i.toFloat() / gridLines) * (canvasHeight - padding)
            drawContext.canvas.nativeCanvas.drawText(
                "${value.toInt()}",
                padding - 5f,
                y + 4f,
                yTextPaint
            )
        }
    }
}
