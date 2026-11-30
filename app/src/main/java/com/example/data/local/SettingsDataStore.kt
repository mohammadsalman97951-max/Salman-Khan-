package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiBrainConfig
import com.example.data.model.AiProviderType
import com.example.data.model.LanguageMode
import com.example.data.model.PersonalityTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.yesminDataStore: DataStore<Preferences> by preferencesDataStore(name = "yesmin_settings")

class SettingsDataStore(private val context: Context) {

    val configFlow: Flow<AiBrainConfig> = context.yesminDataStore.data.map { prefs ->
        AiBrainConfig(
            provider = runCatching {
                AiProviderType.valueOf(prefs[KEY_PROVIDER] ?: AiProviderType.GOOGLE_GEMINI.name)
            }.getOrDefault(AiProviderType.GOOGLE_GEMINI),
            selectedModel = prefs[KEY_MODEL] ?: "gemini-2.5-flash",
            customModelOverride = prefs[KEY_CUSTOM_MODEL] ?: "",
            temperature = prefs[KEY_TEMPERATURE] ?: 0.8f,
            maxOutputTokens = prefs[KEY_MAX_TOKENS] ?: 1024,
            languageMode = runCatching {
                LanguageMode.valueOf(prefs[KEY_LANGUAGE] ?: LanguageMode.HINGLISH.name)
            }.getOrDefault(LanguageMode.HINGLISH),
            personalityTone = runCatching {
                PersonalityTone.valueOf(prefs[KEY_PERSONALITY] ?: PersonalityTone.CARING_COMPANION.name)
            }.getOrDefault(PersonalityTone.CARING_COMPANION),
            autoSpeakResponses = prefs[KEY_AUTO_SPEAK] ?: true,
            voiceSpeed = prefs[KEY_VOICE_SPEED] ?: 1.0f,
            voicePitch = prefs[KEY_VOICE_PITCH] ?: 1.08f,
            memoryEnabled = prefs[KEY_MEMORY_ENABLED] ?: true,
            wakeWordEnabled = prefs[KEY_WAKE_WORD] ?: false,
            preferredUserName = prefs[KEY_USER_NAME] ?: "Jaan"
        )
    }

    suspend fun updateConfig(transform: (AiBrainConfig) -> AiBrainConfig) {
        context.yesminDataStore.edit { prefs ->
            val current = AiBrainConfig(
                provider = runCatching {
                    AiProviderType.valueOf(prefs[KEY_PROVIDER] ?: AiProviderType.GOOGLE_GEMINI.name)
                }.getOrDefault(AiProviderType.GOOGLE_GEMINI),
                selectedModel = prefs[KEY_MODEL] ?: "gemini-2.5-flash",
                customModelOverride = prefs[KEY_CUSTOM_MODEL] ?: "",
                temperature = prefs[KEY_TEMPERATURE] ?: 0.8f,
                maxOutputTokens = prefs[KEY_MAX_TOKENS] ?: 1024,
                languageMode = runCatching {
                    LanguageMode.valueOf(prefs[KEY_LANGUAGE] ?: LanguageMode.HINGLISH.name)
                }.getOrDefault(LanguageMode.HINGLISH),
                personalityTone = runCatching {
                    PersonalityTone.valueOf(prefs[KEY_PERSONALITY] ?: PersonalityTone.CARING_COMPANION.name)
                }.getOrDefault(PersonalityTone.CARING_COMPANION),
                autoSpeakResponses = prefs[KEY_AUTO_SPEAK] ?: true,
                voiceSpeed = prefs[KEY_VOICE_SPEED] ?: 1.0f,
                voicePitch = prefs[KEY_VOICE_PITCH] ?: 1.08f,
                memoryEnabled = prefs[KEY_MEMORY_ENABLED] ?: true,
                wakeWordEnabled = prefs[KEY_WAKE_WORD] ?: false,
                preferredUserName = prefs[KEY_USER_NAME] ?: "Jaan"
            )
            val updated = transform(current)
            prefs[KEY_PROVIDER] = updated.provider.name
            prefs[KEY_MODEL] = updated.selectedModel
            prefs[KEY_CUSTOM_MODEL] = updated.customModelOverride
            prefs[KEY_TEMPERATURE] = updated.temperature
            prefs[KEY_MAX_TOKENS] = updated.maxOutputTokens
            prefs[KEY_LANGUAGE] = updated.languageMode.name
            prefs[KEY_PERSONALITY] = updated.personalityTone.name
            prefs[KEY_AUTO_SPEAK] = updated.autoSpeakResponses
            prefs[KEY_VOICE_SPEED] = updated.voiceSpeed
            prefs[KEY_VOICE_PITCH] = updated.voicePitch
            prefs[KEY_MEMORY_ENABLED] = updated.memoryEnabled
            prefs[KEY_WAKE_WORD] = updated.wakeWordEnabled
            prefs[KEY_USER_NAME] = updated.preferredUserName
        }
    }

    companion object {
        private val KEY_PROVIDER = stringPreferencesKey("provider")
        private val KEY_MODEL = stringPreferencesKey("selected_model")
        private val KEY_CUSTOM_MODEL = stringPreferencesKey("custom_model")
        private val KEY_TEMPERATURE = floatPreferencesKey("temperature")
        private val KEY_MAX_TOKENS = intPreferencesKey("max_tokens")
        private val KEY_LANGUAGE = stringPreferencesKey("language_mode")
        private val KEY_PERSONALITY = stringPreferencesKey("personality_tone")
        private val KEY_AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        private val KEY_VOICE_SPEED = floatPreferencesKey("voice_speed")
        private val KEY_VOICE_PITCH = floatPreferencesKey("voice_pitch")
        private val KEY_MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        private val KEY_WAKE_WORD = booleanPreferencesKey("wake_word_enabled")
        private val KEY_USER_NAME = stringPreferencesKey("preferred_user_name")
    }
}
