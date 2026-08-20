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

/** 语言偏好：跟随系统 / 中文 / English。 */
object LanguageCode {
    const val SYSTEM = "system"
    const val ZH = "zh"
    const val EN = "en"

    val SUPPORTED = setOf(SYSTEM, ZH, EN)

    fun isValid(code: String): Boolean = code in SUPPORTED

    /** 语言代码 → Locale；跟随系统返回 null。 */
    fun toLocale(code: String): java.util.Locale? = when (code) {
        ZH -> java.util.Locale.SIMPLIFIED_CHINESE
        EN -> java.util.Locale.ENGLISH
        else -> null
    }
}

private val LANGUAGE_KEY = stringPreferencesKey("language_code")

/** Preferences → 语言代码（非法或缺失回退跟随系统）。 */
internal fun mapLanguageCode(prefs: Preferences): String =
    prefs[LANGUAGE_KEY]?.takeIf { LanguageCode.isValid(it) } ?: LanguageCode.SYSTEM

/**
 * 语言偏好仓库（DataStore）。
 */
@Singleton
class LanguageRepository @Inject constructor(
    @Named("language") private val dataStore: DataStore<Preferences>
) {

    /** 当前语言代码（默认跟随系统）。 */
    val languageCode: Flow<String> = dataStore.data.map(::mapLanguageCode)

    /** 设置语言代码；非法值忽略。 */
    suspend fun setLanguage(code: String) {
        if (!LanguageCode.isValid(code)) return
        dataStore.edit { it[LANGUAGE_KEY] = code }
    }
}
