package com.checkin.app.ui.screen

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.domain.template.TemplateShareFormatter
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.TemplateViewModel

/**
 * 模板界面
 * 显示和管理训练计划模板
 *
 * @param onCreateNew 点击新建按钮的回调
 * @param onEditTemplate 点击模板卡片进行编辑的回调
 * @param viewModel 模板ViewModel
 */
@Composable
fun TemplateScreen(
    onCreateNew: () -> Unit = {},
    onEditTemplate: (Long) -> Unit = {},
    viewModel: TemplateViewModel = hiltViewModel()
) {
    // 初始化时加载模板列表
    LaunchedEffect(Unit) {
        viewModel.loadTemplates()
    }

    val templates by viewModel.templates.collectAsState()
    val rotationConfig by viewModel.rotationConfig.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var rotationTemplate by remember { mutableStateOf<PlanTemplate?>(null) }
    var qrTemplate by remember { mutableStateOf<PlanTemplate?>(null) }
    var exportTemplate by remember { mutableStateOf<PlanTemplate?>(null) }

    // 导出模板为 .md 文件（v2.3）
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null && exportTemplate != null) {
            try {
                val text = TemplateShareFormatter.format(exportTemplate!!)
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(text.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "模板已导出", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "导出失败", Toast.LENGTH_SHORT).show()
            }
        }
        exportTemplate = null
    }

    // 循环计划配置对话框
    rotationTemplate?.let { template ->
        RotationDialog(
            template = template,
            currentDays = rotationConfig[template.id],
            onSave = { days -> viewModel.setTemplateDays(template.id, days) },
            onDismiss = { rotationTemplate = null }
        )
    }

    // 模板二维码对话框（v2.3）
    qrTemplate?.let { template ->
        QrCodeDialog(
            content = TemplateShareFormatter.format(template),
            templateName = template.name,
            onDismiss = { qrTemplate = null }
        )
    }

    // 模板导入：从外部文件读取 Markdown 创建模板
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.readBytes().toString(Charsets.UTF_8)
                }
                if (text != null) {
                    val ok = viewModel.importTemplateFromText(text)
                    Toast.makeText(
                        context,
                        if (ok) "模板导入成功" else "导入失败：无法识别内容",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "读取文件失败", Toast.LENGTH_SHORT).show()
            }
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
            .padding(20.dp)
    ) {
        // 标题栏
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "📋 模板",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            // 导入模板按钮（从文件导入 Markdown）
            IconButton(onClick = { importLauncher.launch("*/*") }) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "导入模板",
                    tint = AppColors.RingSecondary
                )
            }

            // 新建按钮
            IconButton(onClick = onCreateNew) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "新建模板",
                    tint = AppColors.RingPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 模板列表
        if (templates.isEmpty()) {
            // 空状态
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "📝",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "暂无模板",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextSecondary
                    )
                    Text(
                        text = "点击右上角 + 创建新模板",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.restoreDefaultTemplates() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.RingPrimary
                        )
                    ) {
                        Text(text = "恢复默认模板")
                    }
                }
            }
        } else {
            LazyColumn {
                items(templates, key = { it.id }) { template ->
                    TemplateCard(
                        template = template,
                        onClick = { onEditTemplate(template.id) },
                        onActivate = {
                            // 多模板并行：启用/停用切换，互不影响
                            if (template.isActive) {
                                viewModel.deactivateTemplate(template)
                            } else {
                                viewModel.activateTemplate(template)
                            }
                        },
                        onDelete = { viewModel.deleteTemplate(template) },
                        onRotation = { rotationTemplate = template },
                        onQr = { qrTemplate = template },
                        onExport = {
                            exportTemplate = template
                            exportLauncher.launch(
                                com.checkin.app.domain.template.TemplateFileNaming.fileName(template.name)
                            )
                        },
                        onCopy = {
                            clipboard.setText(
                                AnnotatedString(TemplateShareFormatter.format(template))
                            )
                            Toast.makeText(context, "已复制模板 Markdown", Toast.LENGTH_SHORT).show()
                        },
                        onShare = {
                            val text = TemplateShareFormatter.format(template)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/markdown"
                                putExtra(Intent.EXTRA_SUBJECT, template.name)
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "分享模板"))
                        }
                    )
                }
            }
        }
    }
}

/**
 * 模板卡片
 */
@Composable
fun TemplateCard(
    template: PlanTemplate,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onActivate: () -> Unit = {},
    onCopy: () -> Unit = {},
    onShare: () -> Unit = {},
    onRotation: () -> Unit = {},
    onQr: () -> Unit = {},
    onExport: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.CardBackground
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 模板信息
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = template.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
                Text(
                    text = if (template.isActive) "已启用" else "点击启用（可多选）",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (template.isActive) AppColors.RingPrimary else AppColors.TextSecondary
                )
            }

            // 多模板并行：启用（CheckCircle）/ 停用（Close）切换
            if (template.isActive) {
                IconButton(onClick = onActivate) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "停用模板",
                        tint = AppColors.TextSecondary
                    )
                }
            } else {
                IconButton(onClick = onActivate) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "启用模板",
                        tint = AppColors.RingPrimary
                    )
                }
            }

            // 导出 .md（v2.3）
            IconButton(onClick = onExport) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = "导出模板为 Markdown",
                    tint = AppColors.TextSecondary
                )
            }

            // 模板二维码（v2.3）
            IconButton(onClick = onQr) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "生成模板二维码",
                    tint = AppColors.TextSecondary
                )
            }

            // 循环计划：配置生效星期
            IconButton(onClick = onRotation) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "配置循环星期",
                    tint = AppColors.TextSecondary
                )
            }

            // 复制模板 Markdown
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "复制模板 Markdown",
                    tint = AppColors.TextSecondary
                )
            }

            // 系统分享
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "分享模板",
                    tint = AppColors.TextSecondary
                )
            }

            // 删除按钮
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "删除模板",
                    tint = AppColors.Error
                )
            }
        }
    }
}


/** 模板二维码对话框（v2.3）：显示二维码 + 分享内容文本。 */
@Composable
private fun QrCodeDialog(
    content: String,
    templateName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val pixels = remember(content) { com.checkin.app.data.qr.QrCodeGenerator.generatePixels(content) }
    val valid = com.checkin.app.domain.qr.QrContent.isValidForQr(content) && pixels != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("📱 模板二维码：" + templateName) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (valid) {
                    val bitmap = android.graphics.Bitmap.createBitmap(
                        com.checkin.app.data.qr.QrCodeGenerator.DEFAULT_SIZE,
                        com.checkin.app.data.qr.QrCodeGenerator.DEFAULT_SIZE,
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    bitmap.setPixels(pixels!!, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "模板二维码",
                        modifier = Modifier.size(200.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "扫码或长按复制内容，导入方可用“导入模板”恢复",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                } else {
                    Text(
                        text = "模板内容过长，无法生成二维码（请用复制/分享功能）",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.Error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(content))
                    Toast.makeText(context, "模板内容已复制", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            ) { Text("复制内容") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
/** 循环计划配置对话框：选择模板生效星期（不选 = 每天生效）。 */
@Composable
private fun RotationDialog(
    template: com.checkin.app.data.model.PlanTemplate,
    currentDays: Set<Int>?,
    onSave: (Set<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(currentDays ?: emptySet()) }
    val dayLabels = listOf("一", "二", "三", "四", "五", "六", "日")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🔄 循环计划：" + template.name) },
        text = {
            Column {
                Text(
                    text = "选择该模板生效的星期；不选择则每天生效（多模板并行时合并显示）",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { day ->
                        FilterChip(
                            selected = day in selected,
                            onClick = {
                                selected = if (day in selected) selected - day else selected + day
                            },
                            label = { Text("周" + dayLabels[day - 1], fontSize = 12.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(selected)
                    onDismiss()
                }
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
