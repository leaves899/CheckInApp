package com.checkin.app.ui.component

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.checkin.app.ui.theme.CheckInAppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "zh-rCN")
class BottomNavBarUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersAllFourTabs() {
        composeRule.setContent {
            CheckInAppTheme {
                BottomNavBar(currentRoute = "home", onNavigate = {})
            }
        }

        composeRule.onNodeWithText("今日").assertIsDisplayed()
        composeRule.onNodeWithText("统计").assertIsDisplayed()
        composeRule.onNodeWithText("模板").assertIsDisplayed()
        composeRule.onNodeWithText("设置").assertIsDisplayed()
    }
}
