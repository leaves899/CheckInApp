package com.checkin.app.data.database

import androidx.room.TypeConverter
import com.checkin.app.data.model.TaskCategory

class TaskCategoryConverter {
    @TypeConverter
    fun fromCategory(category: TaskCategory): String = category.name

    @TypeConverter
    fun toCategory(value: String): TaskCategory = TaskCategory.fromToken(value)
}
