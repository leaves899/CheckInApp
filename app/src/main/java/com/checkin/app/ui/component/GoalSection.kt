package com.checkin.app.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.GoalViewModel
import com.checkin.app.ui.viewmodel.GoalWithProgress

/**
 * 目标区块：目标列表 + 进度条 + 新建/删除/达成标记。
 * 供统计页展示训练目标与自动累计进度。
 */
@Composable
fun GoalSection(viewModel: GoalViewModel) {
    val goals by viewModel.goals.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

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
                    text = "🎯 目标",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { showAddDialog = true }) {
                    Text("+ 新建", color = AppColors.RingPrimary)
                }
            }

            if (goals.isEmpty()) {
                Text(
                    text = "还没有目标，点击右上角新建（如：跑步累计 100 公里）",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
            } else {
                goals.forEach { item ->
                    GoalProgressCard(item, viewModel)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    if (showAddDialog) {
        AddGoalDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, category, target, unit, deadline ->
                val ok = viewModel.addGoal(title, category, target, unit, deadline)
                if (ok) showAddDialog = false
            }
        )
    }
}

@Composable
private fun GoalProgressCard(item: GoalWithProgress, viewModel: GoalViewModel) {
    val goal = item.goal
    val achieved = item.achieved || goal.isAchieved
    val percent = (item.progress * 100).toInt()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (achieved) "🏆 " + goal.title else goal.title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (achieved) AppColors.RingPrimary else AppColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = item.currentValue.toString() + " / " + goal.targetValue + (goal.unit?.let { " " + it } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { item.progress },
            modifier = Modifier.fillMaxWidth(),
            color = AppColors.RingPrimary,
            trackColor = AppColors.CardBorder
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = percent.toString() + "%",
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextSecondary
            )
            Row {
                TextButton(onClick = { viewModel.toggleAchieved(goal) }) {
                    Text(if (achieved) "取消达成" else "标记达成", fontSize = 12.sp)
                }
                TextButton(onClick = { viewModel.deleteGoal(goal) }) {
                    Text("删除", fontSize = 12.sp, color = AppColors.Error)
                }
            }
        }
    }
}

@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, TaskCategory, Int, String?, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TaskCategory.RUNNING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建目标") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("目标名称") },
                    placeholder = { Text("如：跑步累计 100 公里") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskCategory.entries.filter { it != TaskCategory.OTHER }.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.displayName, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it.filter { ch -> ch.isDigit() } },
                        label = { Text("目标值") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("单位(可选)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("截止日期 yyyy-MM-dd(可选)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(title, category, target.toIntOrNull() ?: 0, unit, deadline)
                }
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

private val TaskCategory.displayName: String
    get() = when (this) {
        TaskCategory.STRENGTH -> "力量"
        TaskCategory.RUNNING -> "跑步"
        TaskCategory.CORE -> "核心"
        TaskCategory.OTHER -> "其他"
    }
