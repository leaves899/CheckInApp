package com.checkin.app.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

private val CYCLE_CONFIG_KEY = stringPreferencesKey("cycle_config")
private val CYCLE_START_KEY = stringPreferencesKey("cycle_start")

/**
 * 训练周期偏好仓库（DataStore）。
 *
 * 保存阶段配置文本（如 “增肌期:4,减脂期:4”）与周期开始日期。
 */
@Singleton
class CycleRepository @Inject constructor(
    @Named("cycle") private val dataStore: DataStore<Preferences>
) {

    /** 阶段配置文本（可能为空）。 */
    val config: Flow<String> = dataStore.data.map { it[CYCLE_CONFIG_KEY] ?: "" }

    /** 周期开始日期（yyyy-MM-dd，可能为空）。 */
    val startDate: Flow<String?> = dataStore.data.map { it[CYCLE_START_KEY] }

    /** 保存周期配置与开始日期。 */
    suspend fun saveCycle(configText: String, startDateText: String) {
        dataStore.edit { prefs ->
            prefs[CYCLE_CONFIG_KEY] = configText.trim()
            prefs[CYCLE_START_KEY] = startDateText
        }
    }

    /** 清除周期配置。 */
    suspend fun clearCycle() {
        dataStore.edit { prefs ->
            prefs.remove(CYCLE_CONFIG_KEY)
            prefs.remove(CYCLE_START_KEY)
        }
    }
}
