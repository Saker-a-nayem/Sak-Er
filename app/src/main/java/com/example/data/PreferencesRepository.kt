package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_prefs")

class PreferencesRepository(private val context: Context) {
    private val languageKey = stringPreferencesKey("app_language")
    private val voiceKey = stringPreferencesKey("tts_voice")
    private val autoSpeakKey = booleanPreferencesKey("auto_speak")

    val languageFlow: Flow<AppLanguage> = context.jarvisDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[languageKey])
    }

    val voiceNameFlow: Flow<String> = context.jarvisDataStore.data.map { prefs ->
        prefs[voiceKey] ?: "Kore"
    }

    val autoSpeakFlow: Flow<Boolean> = context.jarvisDataStore.data.map { prefs ->
        prefs[autoSpeakKey] ?: true
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.jarvisDataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }

    suspend fun setVoiceName(voiceName: String) {
        context.jarvisDataStore.edit { prefs ->
            prefs[voiceKey] = voiceName
        }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { prefs ->
            prefs[autoSpeakKey] = enabled
        }
    }
}
