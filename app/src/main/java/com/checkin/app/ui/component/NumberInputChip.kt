package com.checkin.app.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.checkin.app.ui.theme.AppColors

/**
 * 数字输入芯片组件
 * 点击弹出底部弹窗输入数字
 *
 * @param value 当前值
 * @param unit 单位
 * @param accentColor 强调色
 * @param onValueChange 值变化回调，参数为(value, isCompleted)
 */
@Composable
fun NumberInputChip(
    value: Int?,
    unit: String?,
    accentColor: androidx.compose.ui.graphics.Color,
    onValueChange: (Int?, Boolean?) -> Unit,
    targetValue: Int? = null
) {
    var showDialog by remember { mutableStateOf(false) }

    // 判断是否已完成：有值且大于0
    val isCompleted = value != null && if (targetValue != null) {
        value >= targetValue
    } else {
        value > 0
    }

    // 显示当前值或占位符
    Surface(
        onClick = { showDialog = true },
        shape = RoundedCornerShape(20.dp),
        color = if (isCompleted) accentColor.copy(alpha = 0.2f)
        else AppColors.CardBackground,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
        modifier = Modifier.semantics { contentDescription = "记录数值，点击输入" }
    ) {
        Text(
            text = when {
                value == null -> "记录"
                targetValue != null -> "$value/$targetValue${unit ?: ""}"
                else -> "$value${unit ?: ""}"
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = if (isCompleted) accentColor else AppColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }

    // 底部数字输入弹窗
    if (showDialog) {
        NumberInputDialog(
            currentValue = value,
            unit = unit,
            targetValue = targetValue,
            accentColor = accentColor,
            onConfirm = { intValue, completed ->
                // 传递值和完成状态
                onValueChange(intValue, completed)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

/**
 * 底部数字输入弹窗
 *
 * @param currentValue 当前值
 * @param unit 单位
 * @param accentColor 强调色
 * @param onConfirm 确认回调，参数为(Int?, Boolean?)，当输入0或空时传递null
 * @param onDismiss 关闭回调
 */
@Composable
fun NumberInputDialog(
    currentValue: Int?,
    unit: String?,
    accentColor: androidx.compose.ui.graphics.Color,
    onConfirm: (Int?, Boolean?) -> Unit,
    onDismiss: () -> Unit,
    targetValue: Int? = null
) {
    var text by remember { mutableStateOf(currentValue?.toString() ?: "") }

    @OptIn(ExperimentalMaterial3Api::class)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BackgroundEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 标题
            Text(
                text = if (targetValue != null) "输入数值（目标：$targetValue${unit ?: ""}）" else "输入数值",
                style = MaterialTheme.typography.titleLarge,
                color = AppColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 数字输入框
            OutlinedTextField(
                value = text,
                onValueChange = { newValue ->
                    text = newValue.filter { c -> c.isDigit() }
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    textAlign = TextAlign.Center
                ),
                suffix = { unit?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    cursorColor = accentColor
                ),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 确认按钮
            Button(
                onClick = {
                    val intValue = text.toIntOrNull()
                    // 如果输入0或空，传递null表示取消打卡
                    if (intValue == null || intValue == 0) {
                        onConfirm(null, false)
                    } else {
                        onConfirm(intValue, true)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "确认",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
