package com.example.data.model

import android.graphics.drawable.Drawable

enum class YesminStatus(val label: String) {
    READY("READY"),
    LISTENING("LISTENING"),
    THINKING("THINKING"),
    SPEAKING("SPEAKING"),
    EXECUTING("EXECUTING")
}

enum class AiProviderType(val displayName: String, val description: String) {
    GOOGLE_GEMINI("Google Gemini", "Primary AI Brain using your Gemini API key"),
    CUSTOM_PLUGIN_SLOT("Future Provider Slot", "Modular interface ready for OpenAI / Local LLM")
}

enum class LanguageMode(val displayName: String, val localeTag: String) {
    HINGLISH("Hinglish (Hindi + English)", "hi-IN"),
    HINDI("Pure Hindi", "hi-IN"),
    ENGLISH("English (India)", "en-IN")
}

enum class PersonalityTone(val displayName: String, val subtitle: String) {
    CARING_COMPANION("Loving & Caring", "Sweet, affectionate, emotionally supportive"),
    PLAYFUL_BESTIE("Playful & Funny", "Witty, teasing, cheerful friend vibe"),
    SMART_JARVIS("Smart & Focused", "Sharp futuristic JARVIS efficiency with warmth")
}

data class AiBrainConfig(
    val provider: AiProviderType = AiProviderType.GOOGLE_GEMINI,
    val selectedModel: String = "gemini-2.5-flash",
    val customModelOverride: String = "",
    val temperature: Float = 0.8f,
    val maxOutputTokens: Int = 1024,
    val languageMode: LanguageMode = LanguageMode.HINGLISH,
    val personalityTone: PersonalityTone = PersonalityTone.CARING_COMPANION,
    val autoSpeakResponses: Boolean = true,
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.08f,
    val memoryEnabled: Boolean = true,
    val wakeWordEnabled: Boolean = false,
    val preferredUserName: String = "Jaan"
) {
    val activeModelId: String
        get() = customModelOverride.trim().ifEmpty { selectedModel }
}

data class InstalledAppInfo(
    val appName: String,
    val packageName: String,
    val icon: Drawable? = null,
    val isFavorite: Boolean = false,
    val lastOpenedAt: Long = 0L
)

enum class SensitiveActionType {
    MAKE_CALL_DIAL,
    SEND_SMS_DRAFT,
    CLEAR_ALL_MEMORY,
    CLEAR_CHAT_HISTORY
}

data class PendingActionConfirmation(
    val type: SensitiveActionType,
    val title: String,
    val descriptionHindi: String,
    val payload: String = ""
)

data class ScreenNodeInfo(
    val text: String,
    val contentDescription: String,
    val className: String,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val boundsCenterX: Int,
    val boundsCenterY: Int
)

data class CodingProjectFile(
    val id: Long = 0L,
    val title: String,
    val language: String,
    val code: String,
    val explanation: String,
    val updatedAt: Long
)

data class WeatherReport(
    val cityName: String,
    val temperatureC: Double,
    val apparentTempC: Double,
    val windKmh: Double,
    val conditionHindi: String
)

data class FutureFeatureModule(
    val id: String,
    val title: String,
    val descriptionHindi: String,
    val architectureInterface: String
)

object SupportedGeminiModels {
    val models = listOf(
        "gemini-2.5-flash" to "Gemini 2.5 Flash (Fast & Balanced)",
        "gemini-2.5-pro" to "Gemini 2.5 Pro (Deep Coding & Reasoning)",
        "gemini-2.5-flash-lite" to "Gemini 2.5 Flash Lite (Ultra Fast)",
        "gemini-2.0-flash" to "Gemini 2.0 Flash (Legacy Fallback)"
    )
}
