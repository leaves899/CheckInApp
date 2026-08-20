package com.checkin.app.domain.reminder

/**
 * 提醒文案构建器（纯逻辑，无 Android 依赖）。
 *
 * 早晚提醒文案嵌入今日任务进度，并提供测试提醒文案。
 */
object ReminderMessageBuilder {

    fun morningTitle(): String = "🌅 早安！今日训练计划"

    fun morningMessage(completed: Int, total: Int): String = when {
        total <= 0 -> "今天没有训练任务，好好休息吧 😴"
        completed >= total -> "今日任务已全部完成，太棒了！🎉"
        else -> "新的一天开始了！今日 " + (total - completed) + "/" + total + " 项任务待完成 💪"
    }

    fun eveningTitle(): String = "🌙 晚安！检查今日完成情况"

    fun eveningMessage(completed: Int, total: Int): String = when {
        total <= 0 -> "今天没有训练任务，早点休息 🌙"
        completed >= total -> "今日全部完成（" + completed + "/" + total + "），明天继续！🎉"
        else -> {
            val percent = completed * 100 / total
            "今天完成了 " + completed + "/" + total + "（" + percent + "%），还有 " +
                (total - completed) + " 项未完成，去打卡吧！"
        }
    }

    fun testTitle(): String = "📣 打卡提醒测试"

    fun testMessage(): String = "通知设置正常，别忘了完成今日训练 💪"

    fun defaultMessage(): String = "别忘了完成今日的训练任务"
}
