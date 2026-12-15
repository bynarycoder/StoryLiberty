package com.bynarycoder.storyliberty.feature.settings.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "storyliberty_settings")

/** User preferences: SmartSpectra API key + accessibility options. */
class SettingsRepository(private val context: Context) {

    companion object {
        val API_KEY = stringPreferencesKey("smartspectra_api_key")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val READ_ALOUD = booleanPreferencesKey("read_aloud")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val ADAPTIVE = booleanPreferencesKey("adaptive_storytelling")
    }

    val apiKey: Flow<String> = context.dataStore.data.map { it[API_KEY] ?: "" }
    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_DONE] ?: false }
    val largeText: Flow<Boolean> = context.dataStore.data.map { it[LARGE_TEXT] ?: false }
    val highContrast: Flow<Boolean> = context.dataStore.data.map { it[HIGH_CONTRAST] ?: false }
    val readAloud: Flow<Boolean> = context.dataStore.data.map { it[READ_ALOUD] ?: false }
    val reducedMotion: Flow<Boolean> = context.dataStore.data.map { it[REDUCED_MOTION] ?: false }
    val adaptive: Flow<Boolean> = context.dataStore.data.map { it[ADAPTIVE] ?: true }

    suspend fun setApiKey(value: String) {
        context.dataStore.edit { it[API_KEY] = value.trim() }
    }

    suspend fun setOnboardingDone(value: Boolean) {
        context.dataStore.edit { it[ONBOARDING_DONE] = value }
    }

    suspend fun setLargeText(value: Boolean) {
        context.dataStore.edit { it[LARGE_TEXT] = value }
    }

    suspend fun setHighContrast(value: Boolean) {
        context.dataStore.edit { it[HIGH_CONTRAST] = value }
    }

    suspend fun setReadAloud(value: Boolean) {
        context.dataStore.edit { it[READ_ALOUD] = value }
    }

    suspend fun setReducedMotion(value: Boolean) {
        context.dataStore.edit { it[REDUCED_MOTION] = value }
    }

    suspend fun setAdaptive(value: Boolean) {
        context.dataStore.edit { it[ADAPTIVE] = value }
    }
}
