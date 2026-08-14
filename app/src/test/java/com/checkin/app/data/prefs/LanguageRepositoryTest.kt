package com.checkin.app.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageRepositoryTest {

    private fun prefsWith(vararg pairs: Pair<String, String>): Preferences {
        val prefs = mutablePreferencesOf()
        pairs.forEach { (k, v) -> prefs[stringPreferencesKey(k)] = v }
        return prefs
    }

    @Test
    fun `mapLanguageCode reads persisted value`() {
        val prefs = prefsWith("language_code" to LanguageCode.ZH)

        assertEquals(LanguageCode.ZH, mapLanguageCode(prefs))
    }

    @Test
    fun `mapLanguageCode defaults to system when missing`() {
        assertEquals(LanguageCode.SYSTEM, mapLanguageCode(mutablePreferencesOf()))
    }

    @Test
    fun `mapLanguageCode falls back to system for invalid value`() {
        val prefs = prefsWith("language_code" to "fr")

        assertEquals(LanguageCode.SYSTEM, mapLanguageCode(prefs))
    }

    @Test
    fun `setLanguage writes via updateData`() = runTest {
        val dataStore = mockk<DataStore<Preferences>>(relaxed = true)
        coEvery { dataStore.updateData(any()) } returns mutablePreferencesOf()
        val repo = LanguageRepository(dataStore)

        repo.setLanguage(LanguageCode.EN)

        coVerify(exactly = 1) { dataStore.updateData(any()) }
    }

    @Test
    fun `invalid language is rejected without touching store`() = runTest {
        val dataStore = mockk<DataStore<Preferences>>(relaxed = true)
        val repo = LanguageRepository(dataStore)

        repo.setLanguage("fr")

        coVerify(exactly = 0) { dataStore.updateData(any()) }
    }

    @Test
    fun `isValid accepts supported codes only`() {
        assertTrue(LanguageCode.isValid(LanguageCode.SYSTEM))
        assertTrue(LanguageCode.isValid(LanguageCode.ZH))
        assertTrue(LanguageCode.isValid(LanguageCode.EN))
        assertTrue(!LanguageCode.isValid("fr"))
        assertTrue(!LanguageCode.isValid(""))
    }

    @Test
    fun `toLocale maps codes`() {
        assertEquals(java.util.Locale.SIMPLIFIED_CHINESE, LanguageCode.toLocale(LanguageCode.ZH))
        assertEquals(java.util.Locale.ENGLISH, LanguageCode.toLocale(LanguageCode.EN))
        assertNull(LanguageCode.toLocale(LanguageCode.SYSTEM))
    }
}
