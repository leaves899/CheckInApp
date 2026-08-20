package com.checkin.app.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val ROTATION_KEY = stringPreferencesKey("day_rotation")

/**
 * 循环计划偏好仓库（DataStore）。
 *
 * 保存模板 → 生效星期映射文本："{templateId}:1,3,5;{templateId2}:2,4"。
 */
@Singleton
class RotationRepository @Inject constructor(
    @javax.inject.Named("cycle") private val dataStore: DataStore<Preferences>
) {

    /** 轮换配置文本（可能为空）。 */
    val config: Flow<String> = dataStore.data.map { it[ROTATION_KEY] ?: "" }

    /** 保存轮换配置。 */
    suspend fun saveConfig(configText: String) {
        dataStore.edit { it[ROTATION_KEY] = configText.trim() }
    }
}
