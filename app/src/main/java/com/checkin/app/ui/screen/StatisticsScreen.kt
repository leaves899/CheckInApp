package com.checkin.app.ui.screen

import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
import java.io.File
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.checkin.app.ui.component.AchievementSection
import com.checkin.app.ui.component.CalendarHeatmap
import com.checkin.app.ui.component.GoalSection
import com.checkin.app.ui.component.PeriodComparisonCard
import com.checkin.app.ui.component.VicoCompletionRateLineChart
import com.checkin.app.ui.component.VicoProjectProgressBarChart
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.AchievementViewModel
import com.checkin.app.ui.viewmodel.GoalViewModel
import com.checkin.app.ui.viewmodel.StatisticsViewModel

/**
 * 统计界面
 * 显示周/月统计数据
 */
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel = hiltViewModel(),
    goalViewModel: GoalViewModel = hiltViewModel(),
    achievementViewModel: AchievementViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("本周", "本月")

    val weeklyCompletionRate by viewModel.weeklyCompletionRate.collectAsState()
    val monthlyCompletionRate by viewModel.monthlyCompletionRate.collectAsState()
    val streakDays by viewModel.streakDays.collectAsState()
    val dailyCompletionRates by viewModel.dailyCompletionRates.collectAsState()
    val projectProgressData by viewModel.projectProgressData.collectAsState()
    val heatmapDays by viewModel.heatmapDays.collectAsState()
    val weeklyComparison by viewModel.weeklyComparison.collectAsState()
    val monthlyComparison by viewModel.monthlyComparison.collectAsState()
    val healthAggregate by viewModel.healthAggregate.collectAsState()
    val monthlyReview by viewModel.monthlyReview.collectAsState()
    val yearlyReview by viewModel.yearlyReview.collectAsState()
    val shareCardText by viewModel.shareCardText.collectAsState()
    val context = LocalContext.current
    var showImageCard by remember { mutableStateOf(false) }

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

        // 周期对比（v1.3）：跟随周/月标签
        if (selectedTab == 0) {
            PeriodComparisonCard(
                title = "本周 vs 上周",
                comparison = weeklyComparison
            )
        } else {
            PeriodComparisonCard(
                title = "本月 vs 上月",
                comparison = monthlyComparison
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 月年回顾（v1.3）
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.CardBackground
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "📝 回顾",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = monthlyReview?.message ?: "暂无本月数据",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = yearlyReview?.message ?: "暂无今年数据",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                // 健康概览（v3.0）
                healthAggregate?.let { health ->
                    Text(
                        text = "🩺 " + health.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.RingPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        val text = shareCardText ?: return@TextButton
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "分享打卡成果"))
                    }
                ) {
                    Text("📤 分享成果", color = AppColors.RingPrimary)
                }
                TextButton(onClick = { showImageCard = true }) {
                    Text("🖼️ 图片卡片", color = AppColors.RingPrimary)
                }
                if (showImageCard && shareCardText != null) {
                    val metrics = viewModel.shareMetrics.collectAsState().value
                    ShareImageDialog(
                        dateLabel = java.time.LocalDate.now().toString(),
                        weeklyRate = weeklyComparison?.currentRate ?: 0f,
                        streakDays = streakDays,
                        totalCheckIns = metrics.totalCheckIns,
                        unlockedBadges = metrics.unlockedBadges,
                        totalBadges = metrics.totalBadges,
                        achievedGoals = metrics.achievedGoals,
                        onDismiss = { showImageCard = false }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 打卡热力图（v1.3）
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AppColors.CardBackground
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "📅 打卡热力图（近12周）",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (heatmapDays.isEmpty()) {
                    Text(
                        text = "暂无打卡数据",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                } else {
                    CalendarHeatmap(days = heatmapDays)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 训练目标（v1.3）
        GoalSection(goalViewModel)

        Spacer(modifier = Modifier.height(16.dp))

        // 成就徽章（v1.3）
        AchievementSection(achievementViewModel)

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
 * 完成率折线图（Vico 实现；旧 Canvas 手绘实现保留在 git 历史中作为回退）
 */
@Composable
fun CompletionRateLineChart(
    dailyRates: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    VicoCompletionRateLineChart(
        dailyRates = dailyRates,
        modifier = modifier
    )
}

/**
 * 项目进步柱状图（Vico 实现；旧 Canvas 手绘实现保留在 git 历史中作为回退）
 */
@Composable
fun ProjectProgressBarChart(
    projectData: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    VicoProjectProgressBarChart(
        projectData = projectData,
        modifier = modifier
    )
}

/** 图片分享卡片预览与分享对话框（v2.3）。 */
@Composable
private fun ShareImageDialog(
    dateLabel: String,
    weeklyRate: Float,
    streakDays: Int,
    totalCheckIns: Int,
    unlockedBadges: Int,
    totalBadges: Int,
    achievedGoals: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🖼️ 图片卡片") },
        text = {
            Text(
                text = "将生成包含今日打卡成果的图片，通过系统分享发送给好友。",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    try {
                        val bitmap = com.checkin.app.data.share.ShareCardPainter.draw(
                            dateLabel = dateLabel,
                            weeklyRate = weeklyRate,
                            streakDays = streakDays,
                            totalCheckIns = totalCheckIns,
                            unlockedBadges = unlockedBadges,
                            totalBadges = totalBadges,
                            achievedGoals = achievedGoals
                        )
                        val dir = File(context.cacheDir, "share_images").apply { mkdirs() }
                        val imageFile = File(dir, "share-card.png")
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, imageFile.outputStream())
                        val uri = FileProvider.getUriForFile(
                            context, context.packageName + ".fileprovider", imageFile
                        )
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "分享打卡图片"))
                    } catch (e: Exception) {
                        // 分享失败静默
                    }
                    onDismiss()
                }
            ) { Text("生成并分享") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
