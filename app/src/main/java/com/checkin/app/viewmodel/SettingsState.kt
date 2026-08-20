package com.checkin.app.viewmodel

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 设置状态
 */
data class SettingsState(
    val isDarkMode: Boolean,
    val autoBackupEnabled: Boolean = false,
    val themeId: String = "default",
    val biometricLockEnabled: Boolean = false
)

/**
 * 深色模式设置的 Key
 */
val DARK_MODE_KEY = booleanPreferencesKey("dark_mode_enabled")

/**
 * 自动备份开关的 Key
 */
val AUTO_BACKUP_KEY = booleanPreferencesKey("auto_backup_enabled")

/**
 * 主题色 id 的 Key
 */
val THEME_KEY = stringPreferencesKey("theme_id")

/**
 * 加密备份密码的 Key
 */
val BACKUP_PASSWORD_KEY = stringPreferencesKey("backup_password")

/**
 * 生物识别锁开关的 Key
 */
val BIOMETRIC_LOCK_KEY = booleanPreferencesKey("biometric_lock_enabled")

/**
 * 获取设置状态的 Flow
 */
fun Context.getSettingsState(): Flow<SettingsState> {
    return settingsDataStore.data.map { preferences ->
        val nightModeFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isSystemDark = nightModeFlags == Configuration.UI_MODE_NIGHT_YES
        val isDarkMode = preferences[DARK_MODE_KEY] ?: isSystemDark
        val autoBackupEnabled = preferences[AUTO_BACKUP_KEY] ?: false
        val themeId = preferences[THEME_KEY] ?: "default"
        val biometricLockEnabled = preferences[BIOMETRIC_LOCK_KEY] ?: false

        SettingsState(
            isDarkMode = isDarkMode,
            autoBackupEnabled = autoBackupEnabled,
            themeId = themeId,
            biometricLockEnabled = biometricLockEnabled
        )
    }
}

/**
 * Composable 函数，用于在 Compose 中监听设置状态
 */
@Composable
fun settingsState(): SettingsState {
    val context = LocalContext.current
    val settingsFlow = remember { context.getSettingsState() }
    return settingsFlow.collectAsState(initial = SettingsState(isDarkMode = false)).value
}

/**
 * 应用级别的 DataStore 单例
 */
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
