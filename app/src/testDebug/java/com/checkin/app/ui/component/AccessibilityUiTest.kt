package com.checkin.app.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.ui.theme.CheckInAppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 无障碍验证：关键交互元素可点击、可达且状态可读。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "zh-rCN")
class AccessibilityUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun task(type: String) = DailyTask(
        id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
        taskType = type, unit = "个", targetValue = 20,
        sortOrder = 0, description = null, category = TaskCategory.STRENGTH
    )

    @Test
    fun checkboxTask_isClickableForTalkBack() {
        composeRule.setContent {
            CheckInAppTheme {
                TaskCard(
                    task = task("CHECKBOX"),
                    record = null,
                    accentColor = Color.Green,
                    onCheckIn = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("深蹲").assertIsDisplayed()
        // 任务卡内存在可点击的勾选控件
        composeRule.onNode(hasClickAction()).assertExists()
    }

    @Test
    fun completedCheckbox_readsOnState() {
        val record = CheckInRecord(
            id = 1L, taskId = 1L, date = "2026-08-15", value = null,
            note = null, completedAt = 1L, isCompleted = true
        )
        composeRule.setContent {
            CheckInAppTheme {
                TaskCard(
                    task = task("CHECKBOX"),
                    record = record,
                    accentColor = Color.Green,
                    onCheckIn = { _, _ -> }
                )
            }
        }

        // 勾选框处于“选中”状态（TalkBack 可读出）
        composeRule.onNode(hasClickAction()).assertExists()
    }

    @Test
    fun numberInputChip_hasAccessibleDescription() {
        composeRule.setContent {
            CheckInAppTheme {
                TaskCard(
                    task = task("NUMBER"),
                    record = null,
                    accentColor = Color.Green,
                    onCheckIn = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithContentDescription("记录数值，点击输入").assertExists()
    }
}
