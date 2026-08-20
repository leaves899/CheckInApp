package com.checkin.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.checkin.app.ui.component.ActivityRings
import com.checkin.app.ui.component.CycleProgressCard
import com.checkin.app.ui.component.MakeUpDialog
import com.checkin.app.ui.component.TaskCard
import com.checkin.app.ui.component.TopDateBar
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.HomeViewModel
import com.checkin.app.data.model.TaskCategory
import java.time.LocalDate

/**
 * 主页界面
 * 显示今日任务和打卡进度，并提供补卡入口（最近 7 天）。
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val todayTasks by viewModel.todayTasks.collectAsState()
    val todayRecords by viewModel.todayRecords.collectAsState()
    val completionRate by viewModel.completionRate.collectAsState()
    val greeting by viewModel.greeting.collectAsState()
    val cycleProgress by viewModel.cycleProgress.collectAsState()
    val insights by viewModel.insights.collectAsState()

    var showMakeUpDialog by remember { mutableStateOf(false) }
    var makeUpDate by remember { mutableStateOf(LocalDate.now().minusDays(1)) }

    LaunchedEffect(showMakeUpDialog, makeUpDate) {
        if (showMakeUpDialog) {
            viewModel.loadMakeUpDay(makeUpDate)
        }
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
    ) {
        // 顶部日期栏
        TopDateBar(
            date = LocalDate.now(),
            greeting = greeting
        )

        // 训练周期进度（v2.0）
        cycleProgress?.let { progress ->
            CycleProgressCard(progress = progress)
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 训练建议（v3.0 智能）
        if (insights.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = AppColors.CardBackground
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "💡 训练建议",
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    insights.forEach { insight ->
                        Text(
                            text = insight.emoji + " " + insight.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            }
        }

        // 批量操作入口：一键全勾 + 补卡
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End
        ) {
            if (todayTasks.isNotEmpty() && completionRate < 1f) {
                TextButton(onClick = { viewModel.completeAllToday() }) {
                    Text("✅ 全部完成", style = MaterialTheme.typography.bodyMedium)
                }
            }
            TextButton(onClick = {
                makeUpDate = LocalDate.now().minusDays(1)
                showMakeUpDialog = true
            }) {
                Text("⏪ 补卡", style = MaterialTheme.typography.bodyMedium)
            }
        }

        // 活动圆环
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            ActivityRings(
                strengthProgress = viewModel.calculateStrengthProgress(),
                runProgress = viewModel.calculateRunProgress(),
                absProgress = viewModel.calculateAbsProgress(),
                overallProgress = completionRate
            )
        }

        // 任务列表
        if (todayTasks.isEmpty()) {
            // 空状态
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "📋",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "今日暂无任务",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextSecondary
                    )
                    Text(
                        text = "请先创建训练模板",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                items(todayTasks, key = { it.id }) { task ->
                    val record = todayRecords[task.id]
                    val accentColor = when (task.category) {
                        TaskCategory.STRENGTH -> AppColors.RingPrimary
                        TaskCategory.RUNNING -> AppColors.RingSecondary
                        TaskCategory.CORE -> AppColors.RingTertiary
                        TaskCategory.OTHER -> AppColors.TextSecondary
                    }

                    TaskCard(
                        task = task,
                        record = record,
                        accentColor = accentColor,
                        onCheckIn = { value, isCompleted ->
                            viewModel.checkIn(task.id, value, isCompleted)
                        },
                        onEditNote = { note ->
                            viewModel.updateRecordNote(task.id, note)
                        },
                        onEditPhoto = { path ->
                            viewModel.updateRecordPhoto(task.id, path)
                        }
                    )
                }
            }
        }

        // 底部完成率
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(0.1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "今日完成 ${(completionRate * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary
            )
        }
    }

    if (showMakeUpDialog) {
        MakeUpDialog(
            viewModel = viewModel,
            selectedDate = makeUpDate,
            onDateSelected = { makeUpDate = it },
            onDismiss = {
                showMakeUpDialog = false
                viewModel.clearMakeUpState()
            }
        )
    }
}
