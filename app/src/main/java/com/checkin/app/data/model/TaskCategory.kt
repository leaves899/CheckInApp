package com.checkin.app.data.model

/** 训练任务所属的展示分类。 */
enum class TaskCategory {
    STRENGTH,
    RUNNING,
    CORE,
    OTHER;

    companion object {
        fun fromToken(token: String?): TaskCategory {
            return when (token?.trim()?.uppercase()) {
                "力量", "STRENGTH" -> STRENGTH
                "跑步", "RUNNING", "CARDIO" -> RUNNING
                "核心", "腹肌", "CORE", "ABS" -> CORE
                else -> OTHER
            }
        }
    }
}
