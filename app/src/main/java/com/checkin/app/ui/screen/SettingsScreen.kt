package com.checkin.app.ui.screen

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.checkin.app.R
import com.checkin.app.data.prefs.LanguageCode
import com.checkin.app.domain.changelog.Changelog
import com.checkin.app.domain.theme.ThemePalettes
import com.checkin.app.ui.theme.AppColors
import com.checkin.app.ui.viewmodel.BodyMetricViewModel
import com.checkin.app.ui.viewmodel.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 设置界面。 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    bodyMetricViewModel: BodyMetricViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val morningEnabled by viewModel.morningReminderEnabled.collectAsState()
    val eveningEnabled by viewModel.eveningReminderEnabled.collectAsState()
    val morningTime by viewModel.morningTime.collectAsState()
    val eveningTime by viewModel.eveningTime.collectAsState()
    val darkModeEnabled by viewModel.darkModeEnabled.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportBackup(it, resolver) }
    }
    val reportExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.exportWeeklyReport(it, resolver) }
    }
    val recordsExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.exportRecordsCsv(it, resolver) }
    }
    val metricsExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.exportBodyMetricsCsv(it, resolver) }
    }
    val goalsExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.exportGoalsCsv(it, resolver) }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> pendingImportUri = uri }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun setReminderEnabled(enabled: Boolean, update: (Boolean) -> Unit) {
        update(enabled)
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(AppColors.BackgroundStart, AppColors.BackgroundEnd)
                    )
                )
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "⚙️ 设置",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(24.dp))
            Text("提醒设置", style = MaterialTheme.typography.titleMedium, color = AppColors.TextSecondary)
            Spacer(modifier = Modifier.height(12.dp))

            SettingsSwitchItem(
                title = "🌅 早上提醒",
                subtitle = "每天 $morningTime 提醒今日训练",
                checked = morningEnabled,
                onCheckedChange = { setReminderEnabled(it, viewModel::toggleMorningReminder) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsButtonItem(
                title = "早上提醒时间",
                subtitle = morningTime,
                onClick = { showTimePicker(context, morningTime, viewModel::setMorningTime) }
            )

            Spacer(modifier = Modifier.height(8.dp))
            SettingsSwitchItem(
                title = "🌙 晚上提醒",
                subtitle = "每天 $eveningTime 检查完成情况",
                checked = eveningEnabled,
                onCheckedChange = { setReminderEnabled(it, viewModel::toggleEveningReminder) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsButtonItem(
                title = "晚上提醒时间",
                subtitle = eveningTime,
                onClick = { showTimePicker(context, eveningTime, viewModel::setEveningTime) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            // 测试提醒（v2.1 提醒增强）
            SettingsButtonItem(
                title = "📣 测试提醒",
                subtitle = "立即发送一条提醒通知，验证通知是否正常",
                onClick = {
                    val intent = Intent(context, com.checkin.app.domain.reminder.ReminderReceiver::class.java)
                        .putExtra("type", "test")
                    context.sendBroadcast(intent)
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
            Text("外观设置", style = MaterialTheme.typography.titleMedium, color = AppColors.TextSecondary)
            Spacer(modifier = Modifier.height(12.dp))
            SettingsSwitchItem(
                title = "🌌 深色模式",
                subtitle = "使用深色主题",
                checked = darkModeEnabled,
                onCheckedChange = viewModel::toggleDarkMode
            )

            Spacer(modifier = Modifier.height(12.dp))
            // 生物识别锁（v2.1 安全）
            val biometricLockEnabled by viewModel.biometricLockEnabled.collectAsState()
            SettingsSwitchItem(
                title = "🔒 生物识别锁",
                subtitle = "启动或从后台返回时验证指纹/面容解锁",
                checked = biometricLockEnabled,
                onCheckedChange = viewModel::toggleBiometricLock
            )

            Spacer(modifier = Modifier.height(12.dp))
            // 主题色（v2.1 个性化）
            val themeId by viewModel.themeId.collectAsState()
            ThemeColorItem(current = themeId, onSelect = viewModel::setTheme)

            Spacer(modifier = Modifier.height(12.dp))
            // 自动备份（v2.0 数据安全）
            val autoBackupEnabled by viewModel.autoBackupEnabled.collectAsState()
            SettingsSwitchItem(
                title = "💾 自动备份",
                subtitle = "每天凌晨自动备份到应用目录（保留最近 7 份）",
                checked = autoBackupEnabled,
                onCheckedChange = viewModel::toggleAutoBackup
            )

            Spacer(modifier = Modifier.height(8.dp))
            // 加密备份（v2.1）
            val backupPassword by viewModel.backupPassword.collectAsState()
            var showPasswordDialog by remember { mutableStateOf(false) }
            SettingsButtonItem(
                title = "🔐 加密备份" + (if (backupPassword.isBlank()) "（未开启）" else "（已开启）"),
                subtitle = if (backupPassword.isBlank()) "设置密码后自动备份将加密保存" else "自动备份将以 AES 加密保存",
                onClick = { showPasswordDialog = true }
            )
            if (showPasswordDialog) {
                BackupPasswordDialog(
                    current = backupPassword,
                    onSave = { password ->
                        viewModel.setBackupPassword(password)
                        showPasswordDialog = false
                    },
                    onDismiss = { showPasswordDialog = false }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            // 导入加密备份（v2.1）
            var pendingEncryptedUri by remember { mutableStateOf<android.net.Uri?>(null) }
            val encryptedImportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.GetContent()
            ) { uri ->
                if (uri != null) pendingEncryptedUri = uri
            }
            SettingsButtonItem(
                title = "📂 导入加密备份",
                subtitle = "选择加密备份文件并输入密码恢复数据",
                onClick = { encryptedImportLauncher.launch("*/*") }
            )
            pendingEncryptedUri?.let { uri ->
                EncryptedImportDialog(
                    onConfirm = { password ->
                        viewModel.importEncryptedBackup(uri, resolver, password)
                        pendingEncryptedUri = null
                    },
                    onDismiss = { pendingEncryptedUri = null }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            // 语言选择（v2.0 多语言）
            val languageCode by viewModel.languageCode.collectAsState()
            SettingsLanguageItem(
                current = languageCode,
                onSelect = viewModel::setLanguage
            )

            Spacer(modifier = Modifier.height(12.dp))
            // 训练周期（v2.0）
            val cycleConfig by viewModel.cycleConfig.collectAsState()
            var showCycleDialog by remember { mutableStateOf(false) }
            SettingsButtonItem(
                title = "📅 训练周期",
                subtitle = cycleConfig.ifBlank { "未设置（如：增肌期:4,减脂期:4）" },
                onClick = { showCycleDialog = true }
            )
            if (showCycleDialog) {
                CycleConfigDialog(
                    current = cycleConfig,
                    onSave = { text ->
                        viewModel.saveCycle(text)
                        showCycleDialog = false
                    },
                    onClear = {
                        viewModel.clearCycle()
                        showCycleDialog = false
                    },
                    onDismiss = { showCycleDialog = false }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            // 体重体脂（v2.1 健康数据）
            var showBodyMetricDialog by remember { mutableStateOf(false) }
            SettingsButtonItem(
                title = "⚖️ 体重体脂",
                subtitle = "记录每日体重与体脂率",
                onClick = { showBodyMetricDialog = true }
            )
            if (showBodyMetricDialog) {
                BodyMetricDialog(
                    viewModel = bodyMetricViewModel,
                    onDismiss = { showBodyMetricDialog = false }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("数据管理", style = MaterialTheme.typography.titleMedium, color = AppColors.TextSecondary)
            Spacer(modifier = Modifier.height(12.dp))
            SettingsButtonItem(
                title = "💾 数据备份",
                subtitle = "导出模板、任务、打卡记录和设置",
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                    exportLauncher.launch("checkin-backup-$stamp.json")
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsButtonItem(
                title = "📤 导出周报",
                subtitle = "导出本周完成率与打卡明细 (CSV)",
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    reportExportLauncher.launch("checkin-weekly-$stamp.csv")
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            // 数据导出增强（v2.3）
            SettingsButtonItem(
                title = "📊 导出打卡记录",
                subtitle = "导出全部打卡记录 (CSV)",
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    recordsExportLauncher.launch("checkin-records-$stamp.csv")
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsButtonItem(
                title = "⚖️ 导出身体指标",
                subtitle = "导出体重/体脂记录 (CSV)",
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    metricsExportLauncher.launch("checkin-metrics-$stamp.csv")
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsButtonItem(
                title = "🎯 导出训练目标",
                subtitle = "导出全部训练目标 (CSV)",
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    goalsExportLauncher.launch("checkin-goals-$stamp.csv")
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsButtonItem(
                title = "📂 数据恢复",
                subtitle = "校验后整体替换当前本地数据",
                onClick = { importLauncher.launch(arrayOf("application/json", "text/json")) }
            )

            Spacer(modifier = Modifier.height(8.dp))
            // 本地崩溃日志（v2.2）
            val crashLogCount by viewModel.crashLogCount.collectAsState()
            var showCrashLogs by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { viewModel.refreshCrashLogs() }
            SettingsButtonItem(
                title = "🛠️ 崩溃日志",
                subtitle = if (crashLogCount > 0) "共 $crashLogCount 条本地崩溃记录" else "暂无崩溃记录",
                onClick = { showCrashLogs = true }
            )
            if (showCrashLogs) {
                CrashLogDialog(
                    contents = viewModel.crashLogContents(),
                    count = crashLogCount,
                    onClear = {
                        viewModel.clearCrashLogs()
                        showCrashLogs = false
                    },
                    onDismiss = { showCrashLogs = false }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("关于", style = MaterialTheme.typography.titleMedium, color = AppColors.TextSecondary)
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("打卡助手", style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                    Text("版本 3.0.0", style = MaterialTheme.typography.bodySmall, color = AppColors.TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    // 更新日志（v3.0）
                    var showChangelog by remember { mutableStateOf(false) }
                    TextButton(onClick = { showChangelog = true }) {
                        Text("📜 更新日志", color = AppColors.RingPrimary)
                    }
                    if (showChangelog) {
                        ChangelogDialog(onDismiss = { showChangelog = false })
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("确认恢复数据") },
            text = {
                Text(
                    "恢复会整体替换当前本地数据。导入前会自动写入恢复快照；" +
                        "校验失败不会改动现有数据。建议仍先手动导出一份备份。确定继续吗？"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImportUri = null
                    viewModel.importBackup(uri, resolver)
                }) { Text("确认恢复") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) { Text("取消") }
            }
        )
    }
}

private fun showTimePicker(
    context: android.content.Context,
    currentTime: String,
    onSelected: (String) -> Unit
) {
    val parts = currentTime.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    TimePickerDialog(
        context,
        { _, selectedHour, selectedMinute ->
            onSelected("%02d:%02d".format(Locale.US, selectedHour, selectedMinute))
        },
        hour,
        minute,
        true
    ).show()
}

@Composable
fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AppColors.TextSecondary)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AppColors.RingPrimary,
                    checkedTrackColor = AppColors.RingPrimary.copy(alpha = 0.3f)
                )
            )
        }
    }
}

@Composable
fun SettingsButtonItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AppColors.TextSecondary)
        }
    }
}

/** 训练周期配置对话框：阶段列表（如 增肌期:4,减脂期:4）+ 保存/清除。 */
@Composable
private fun CycleConfigDialog(
    current: String,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("训练周期设置") },
        text = {
            Column {
                Text(
                    text = "按顺序输入阶段，格式：名称:周数，用逗号分隔（如 增肌期:4,减脂期:4）。保存后从今天开始计算。",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("增肌期:4,减脂期:4") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) { Text("保存") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onClear) { Text("清除", color = AppColors.Error) }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

/** 语言选择项：跟随系统 / 中文 / English。 */
@Composable
private fun SettingsLanguageItem(
    current: String,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = "🌐 " + stringResource(R.string.settings_language),
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = current == LanguageCode.SYSTEM,
                onClick = { onSelect(LanguageCode.SYSTEM) },
                label = { Text(stringResource(R.string.settings_language_system), fontSize = 12.sp) }
            )
            FilterChip(
                selected = current == LanguageCode.ZH,
                onClick = { onSelect(LanguageCode.ZH) },
                label = { Text(stringResource(R.string.settings_language_zh), fontSize = 12.sp) }
            )
            FilterChip(
                selected = current == LanguageCode.EN,
                onClick = { onSelect(LanguageCode.EN) },
                label = { Text(stringResource(R.string.settings_language_en), fontSize = 12.sp) }
            )
        }
    }
}



/** 加密备份密码设置对话框。 */
@Composable
private fun BackupPasswordDialog(
    current: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🔐 加密备份") },
        text = {
            Column {
                Text(
                    text = "设置密码后，自动备份内容将以 AES-256 加密保存（密码仅存于本机）。清空密码可关闭加密。",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("加密密码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(password) }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

/** 导入加密备份：输入密码。 */
@Composable
private fun EncryptedImportDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("📂 导入加密备份") },
        text = {
            Column {
                Text(
                    text = "请输入创建备份时设置的密码：",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }) { Text("恢复") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

/** 崩溃日志查看对话框。 */
@Composable
private fun CrashLogDialog(
    contents: String,
    count: Int,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🛠️ 崩溃日志（$count 条）") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
            ) {
                if (contents.isBlank()) {
                    Text("暂无崩溃记录", style = MaterialTheme.typography.bodyMedium, color = AppColors.TextSecondary)
                } else {
                    Text(
                        text = contents,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextPrimary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
        dismissButton = {
            TextButton(onClick = onClear) { Text("清除", color = AppColors.Error) }
        }
    )
}

/** 更新日志对话框（v3.0）。 */
@Composable
private fun ChangelogDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("📜 更新日志") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Changelog.entries.forEach { entry ->
                    Text(
                        text = "v" + entry.version + " · " + entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    entry.highlights.forEach { highlight ->
                        Text(
                            text = "· " + highlight,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
/** 主题色选择项：预设色板 chips。 */
@Composable
private fun ThemeColorItem(
    current: String,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = "🎨 主题色",
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemePalettes.ALL.forEach { palette ->
                FilterChip(
                    selected = current == palette.id,
                    onClick = { onSelect(palette.id) },
                    label = { Text(palette.name, fontSize = 12.sp) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(
                                    Color(palette.accentArgb),
                                    RoundedCornerShape(6.dp)
                                )
                        )
                    }
                )
            }
        }
    }
}
/** 体重体脂对话框：最近记录列表 + 新增/更新。 */
@Composable
private fun BodyMetricDialog(
    viewModel: BodyMetricViewModel,
    onDismiss: () -> Unit
) {
    val metrics by viewModel.metrics.collectAsState()
    var weightText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("⚖️ 体重体脂") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("体重 kg") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("体脂 %") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (metrics.isEmpty()) {
                    Text(
                        text = "还没有记录，输入今日体重/体脂后保存",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextSecondary
                    )
                } else {
                    metrics.take(10).forEach { metric ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = metric.date,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = (metric.weightKg?.let { it.toString() + " kg" } ?: "-")
                                    + " / " + (metric.bodyFatPercent?.let { it.toString() + "%" } ?: "-"),
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.TextSecondary
                            )
                            TextButton(onClick = { viewModel.delete(metric) }) {
                                Text("删", fontSize = 12.sp, color = AppColors.Error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val weight = weightText.toFloatOrNull()
                    val fat = fatText.toFloatOrNull()
                    val ok = viewModel.addOrUpdate(
                        date = java.time.LocalDate.now().toString(),
                        weightKg = weight,
                        bodyFatPercent = fat
                    )
                    if (ok) {
                        weightText = ""
                        fatText = ""
                    }
                }
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
