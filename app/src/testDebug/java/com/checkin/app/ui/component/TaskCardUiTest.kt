package com.checkin.app.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.checkin.app.data.model.CheckInRecord
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.TaskCategory
import com.checkin.app.ui.theme.CheckInAppTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class TaskCardUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun task(type: String) = DailyTask(
        id = 1L, templateId = 1L, dayOfWeek = 1, taskName = "深蹲",
        taskType = type, unit = null, targetValue = null,
        sortOrder = 0, description = null, category = TaskCategory.STRENGTH
    )

    @Test
    fun checkboxTask_displaysNameAndClickableCheckbox() {
        var clicked = false
        composeRule.setContent {
            CheckInAppTheme {
                TaskCard(
                    task = task("CHECKBOX"),
                    record = null,
                    accentColor = Color.Green,
                    onCheckIn = { _, isCompleted ->
                        if (isCompleted == true) clicked = true
                    }
                )
            }
        }

        composeRule.onNodeWithText("深蹲").assertIsDisplayed()
        composeRule.onNode(hasClickAction()).performClick()
        composeRule.waitForIdle()
        assertTrue(clicked)
    }

    @Test
    fun completedTask_showsCompletedRecord() {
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

        composeRule.onNodeWithText("深蹲").assertIsDisplayed()
    }
}
