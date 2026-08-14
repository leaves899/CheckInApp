package com.checkin.app.ui.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.HomeViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 补卡对话框
 * 选择最近一周内的日期，为该日期的任务补打/取消打卡。
 *
 * @param viewModel 首页视图模型（补卡状态与打卡入口）
 * @param selectedDate 当前选中的日期
 * @param onDateSelected 切换日期回调
 * @param onDismiss 关闭对话框回调
 */
@Composable
fun MakeUpDialog(
    viewModel: HomeViewModel,
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val makeUpTasks by viewModel.makeUpTasks.collectAsState()
    val makeUpRecords by viewModel.makeUpRecords.collectAsState()
    val lastBatchCount by viewModel.lastBatchCount.collectAsState()
    val today = LocalDate.now()
    val dateOptions = (0..6).map { today.minusDays(it.toLong()) } // 今天 .. 前 6 天

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("补卡", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dateOptions.forEach { date ->
                        FilterChip(
                            selected = date == selectedDate,
                            onClick = { onDateSelected(date) },
                            label = {
                                Text(
                                    text = if (date == today) "今天" else
                                        date.format(DateTimeFormatter.ofPattern("M/d", Locale.CHINESE)),
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 连续补打：最近 3 / 7 天未完成任务一键补全
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = { viewModel.batchMakeUpForRange(3) }) {
                        Text("补打最近3天", fontSize = 12.sp)
                    }
                    TextButton(onClick = { viewModel.batchMakeUpForRange(7) }) {
                        Text("补打最近7天", fontSize = 12.sp)
                    }
                }
                if (lastBatchCount > 0) {
                    Text(
                        text = "✅ 已补打 $lastBatchCount 项任务",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.RingPrimary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (makeUpTasks.isEmpty()) {
                    Text(
                        text = "该日暂无任务",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(makeUpTasks) { task ->
                            val record = makeUpRecords[task.id]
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
                                    viewModel.checkInForDate(task.id, selectedDate, value, isCompleted)
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        }
    )
}
