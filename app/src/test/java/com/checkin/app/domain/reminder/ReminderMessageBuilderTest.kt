package com.checkin.app.domain.reminder

import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderMessageBuilderTest {

    @Test
    fun `morning with pending tasks shows remaining count`() {
        val text = ReminderMessageBuilder.morningMessage(1, 5)

        assertTrue(text.contains("4/5"))
        assertTrue(text.contains("待完成"))
    }

    @Test
    fun `morning with all complete celebrates`() {
        val text = ReminderMessageBuilder.morningMessage(5, 5)

        assertTrue(text.contains("全部完成"))
    }

    @Test
    fun `morning without tasks suggests rest`() {
        val text = ReminderMessageBuilder.morningMessage(0, 0)

        assertTrue(text.contains("没有训练任务"))
    }

    @Test
    fun `evening with incomplete tasks shows percent`() {
        val text = ReminderMessageBuilder.eveningMessage(2, 5)

        assertTrue(text.contains("2/5"))
        assertTrue(text.contains("40%"))
        assertTrue(text.contains("3 项未完成"))
    }

    @Test
    fun `evening with all complete celebrates`() {
        val text = ReminderMessageBuilder.eveningMessage(3, 3)

        assertTrue(text.contains("全部完成"))
    }

    @Test
    fun `test message is stable`() {
        assertTrue(ReminderMessageBuilder.testMessage().contains("通知设置正常"))
    }
}
