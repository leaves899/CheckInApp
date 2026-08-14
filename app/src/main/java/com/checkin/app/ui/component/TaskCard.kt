package com.checkin.app.ui.component

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.domain.stats.StatsCalculator
import com.checkin.app.ui.theme.AppColors
import java.io.File

/**
 * 任务卡片组件
 * 毛玻璃效果，带左侧彩色条纹
 *
 * @param task 每日任务
 * @param record 打卡记录
 * @param accentColor 强调色
 * @param onCheckIn 打卡回调，参数为(value, isCompleted)
 * @param onEditNote 备注编辑回调（null 时隐藏备注入口）
 * @param onEditPhoto 照片回调，参数为保存后的本地路径（null 时隐藏照片入口）
 */
@Composable
fun TaskCard(
    task: DailyTask,
    record: CheckInRecord?,
    accentColor: androidx.compose.ui.graphics.Color,
    onCheckIn: (Int?, Boolean?) -> Unit,
    onEditNote: ((String) -> Unit)? = null,
    onEditPhoto: ((String) -> Unit)? = null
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
                if ((task.taskType == "NUMBER" || task.taskType == "TIMER") && task.targetValue != null) {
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
                "NUMBER", "TIMER" -> {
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

        // 备注 / 照片操作行（仅在提供回调时显示）
        if (onEditNote != null || onEditPhoto != null) {
            var noteDraft by remember { mutableStateOf("") }
            var showNoteDialog by remember { mutableStateOf(false) }
            val context = LocalContext.current
            val photoLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.GetContent()
            ) { uri ->
                if (uri != null && onEditPhoto != null) {
                    try {
                        val dir = File(context.filesDir, "checkin_photos").apply { mkdirs() }
                        val dest = File(
                            dir,
                            "photo_${task.id}_${System.currentTimeMillis()}.jpg"
                        )
                        val input = context.contentResolver.openInputStream(uri)
                        if (input != null) {
                            input.use { i ->
                                dest.outputStream().use { output -> i.copyTo(output) }
                            }
                            if (dest.exists() && dest.length() > 0L) {
                                onEditPhoto(dest.absolutePath)
                            }
                        }
                    } catch (e: Exception) {
                        // 图片保存失败时静默忽略，保留原记录
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onEditNote != null) {
                    TextButton(
                        onClick = {
                            noteDraft = record?.note.orEmpty()
                            showNoteDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (record?.note.isNullOrBlank()) "📝 备注" else "📝 ${record!!.note}",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = AppColors.TextSecondary
                        )
                    }
                }
                if (onEditPhoto != null) {
                    TextButton(
                        onClick = { photoLauncher.launch("image/*") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (record?.photoPath != null) "📷 已添加" else "📷 照片",
                            fontSize = 12.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            }

            if (showNoteDialog) {
                AlertDialog(
                    onDismissRequest = { showNoteDialog = false },
                    title = { Text("打卡备注") },
                    text = {
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            placeholder = { Text("写点什么…") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showNoteDialog = false
                            onEditNote?.invoke(noteDraft)
                        }) { Text("保存") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNoteDialog = false }) { Text("取消") }
                    }
                )
            }
        }
    }
}
