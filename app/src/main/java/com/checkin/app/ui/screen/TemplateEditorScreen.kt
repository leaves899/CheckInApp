package com.checkin.app.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.checkin.app.data.model.DailyTask
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.TemplateViewModel

/**
 * 模板编辑器页面
 * 支持创建新模板和编辑现有模板；未保存修改时确认退出
 */
@Composable
fun TemplateEditorScreen(
    templateId: Long? = null,
    onNavigateBack: () -> Unit,
    viewModel: TemplateViewModel = hiltViewModel()
) {
    val editorName by viewModel.editorName.collectAsState()
    val editorDescription by viewModel.editorDescription.collectAsState()
    val editorMarkdown by viewModel.editorMarkdown.collectAsState()
    val parsedTasks by viewModel.parsedTasks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isPreviewLoading by viewModel.isPreviewLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val saveSuccess by viewModel.saveSuccess.collectAsState()
    val isEditing by viewModel.isEditing.collectAsState()
    val canSave by viewModel.canSave.collectAsState()
    val isDirty by viewModel.isDirty.collectAsState()
    val validationMessage by viewModel.validationMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showDiscardDialog by remember { mutableStateOf(false) }

    fun requestBack() {
        if (isDirty) {
            showDiscardDialog = true
        } else {
            onNavigateBack()
        }
    }

    BackHandler(enabled = true) {
        requestBack()
    }

    LaunchedEffect(templateId) {
        if (templateId != null) {
            viewModel.loadAndInitEditTemplate(templateId)
        } else {
            viewModel.initNewTemplate()
        }
    }

    LaunchedEffect(saveSuccess) {
        if (saveSuccess) {
            viewModel.resetSaveSuccess()
            onNavigateBack()
        }
    }

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
            TopEditorBar(
                isEditing = isEditing,
                onBack = { requestBack() },
                onSave = { viewModel.saveFromEditor() },
                isLoading = isLoading,
                canSave = canSave
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "模板名称",
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    EditorTextField(
                        value = editorName,
                        onValueChange = { viewModel.updateEditorName(it) },
                        placeholder = "例如：减脂增肌计划"
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "模板描述",
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    EditorTextField(
                        value = editorDescription,
                        onValueChange = { viewModel.updateEditorDescription(it) },
                        placeholder = "简短描述这个模板的用途"
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Markdown内容",
                            style = MaterialTheme.typography.titleSmall,
                            color = AppColors.TextSecondary
                        )
                        IconButton(
                            onClick = { viewModel.previewCurrentMarkdown() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "预览",
                                tint = AppColors.RingPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    EditorTextField(
                        value = editorMarkdown,
                        onValueChange = { viewModel.updateEditorMarkdown(it) },
                        placeholder = """| 星期 | 训练内容 | 完成 | 备注/成绩 |
|------|----------|------|-----------|
| 周一 | [力量] 俯卧撑 | ___个 | 目标：20 |
| 周二 | [跑步] 跑步 | ___km | 目标：5 |""",
                        minLines = 10
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "分类使用 [力量]、[跑步]、[核心] 或 [其他]；数字任务必须填写目标：N。",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (canSave) "✓ $validationMessage" else "⚠ $validationMessage",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (canSave) AppColors.RingPrimary else AppColors.RingTertiary
                    )
                    if (isDirty) {
                        Text(
                            text = "有未保存的修改",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary
                        )
                    }
                }

                if (parsedTasks.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "预览任务",
                            style = MaterialTheme.typography.titleSmall,
                            color = AppColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    val dayNames = mapOf(
                        1 to "周一", 2 to "周二", 3 to "周三",
                        4 to "周四", 5 to "周五", 6 to "周六", 7 to "周日"
                    )
                    val sortedDays = parsedTasks.keys.sorted()
                    items(sortedDays) { day ->
                        PreviewDaySection(
                            dayName = dayNames[day] ?: "未知",
                            tasks = parsedTasks[day] ?: emptyList()
                        )
                    }
                }

                if (isPreviewLoading) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        CircularProgressIndicator(color = AppColors.RingPrimary)
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppColors.RingPrimary)
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("放弃未保存的修改？") },
            text = { Text("当前模板有未保存的更改，离开将丢失这些修改。") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onNavigateBack()
                }) { Text("放弃并离开") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("继续编辑") }
            }
        )
    }
}

@Composable
private fun TopEditorBar(
    isEditing: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    isLoading: Boolean,
    canSave: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = AppColors.TextPrimary
            )
        }

        Text(
            text = if (isEditing) "编辑模板" else "新建模板",
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )

        Button(
            onClick = onSave,
            enabled = !isLoading && canSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.RingPrimary,
                disabledContainerColor = AppColors.CardBorder
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Save,
                contentDescription = null,
                tint = AppColors.TextPrimary
            )
            Text(
                text = "保存",
                color = AppColors.TextPrimary,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun EditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                color = AppColors.TextSecondary.copy(alpha = 0.5f)
            )
        },
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AppColors.RingPrimary,
            unfocusedBorderColor = AppColors.CardBorder,
            focusedContainerColor = AppColors.CardBackground,
            unfocusedContainerColor = AppColors.CardBackground,
            focusedTextColor = AppColors.TextPrimary,
            unfocusedTextColor = AppColors.TextPrimary,
            cursorColor = AppColors.RingPrimary
        )
    )
}

@Composable
private fun PreviewDaySection(
    dayName: String,
    tasks: List<DailyTask>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.CardBackground
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.CardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = dayName,
                style = MaterialTheme.typography.titleSmall,
                color = AppColors.TextAccent,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            tasks.forEach { task ->
                Text(
                    text = "  - ${task.taskName}" + when {
                        task.targetValue != null -> " (${task.targetValue}${task.unit.orEmpty()})"
                        task.unit != null -> " (${task.unit})"
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextPrimary
                )
            }
        }
    }
}
