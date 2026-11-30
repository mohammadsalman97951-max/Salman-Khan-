package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryItemEntity
import com.example.data.model.AiBrainConfig

sealed interface AiActionCommand {
    data class OpenApp(val appQuery: String) : AiActionCommand
    data class SearchYouTube(val query: String, val preferMusic: Boolean = false) : AiActionCommand
    data class MediaControl(val command: String) : AiActionCommand // pause, resume, next, previous
    data class PhoneControl(val command: String, val argument: String = "") : AiActionCommand
    data class ToggleFlashlight(val turnOn: Boolean) : AiActionCommand
    data class AdjustVolume(val direction: String) : AiActionCommand // up, down, mute
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : AiActionCommand
    data class AddNote(val title: String, val body: String) : AiActionCommand
    data class AddReminder(val title: String, val timeLabel: String) : AiActionCommand
    data class OpenDialer(val numberOrQuery: String) : AiActionCommand
    data class DraftSms(val number: String, val body: String) : AiActionCommand
    data class WebSearch(val query: String) : AiActionCommand
    data class NavigateMaps(val destination: String) : AiActionCommand
    data class CheckWeather(val city: String) : AiActionCommand
    data object CheckBattery : AiActionCommand
    data class OpenCodingStudio(val language: String, val code: String, val explanation: String) : AiActionCommand
}

data class AiCompanionResponse(
    val replyText: String,
    val action: AiActionCommand? = null,
    val memoryToSave: Pair<String, String>? = null
)

sealed interface ConnectionTestResult {
    data class Success(val message: String) : ConnectionTestResult
    data class Failure(val message: String) : ConnectionTestResult
}

/**
 * Modular AI Provider interface so additional backends (OpenAI, Claude, Local LLM)
 * can be plugged in cleanly without changing ViewModels or UI.
 */
interface AiProvider {
    val providerId: String
    val providerName: String

    suspend fun testConnection(apiKey: String, modelId: String): ConnectionTestResult

    suspend fun generateCompanionReply(
        apiKey: String,
        config: AiBrainConfig,
        userMessage: String,
        history: List<ChatMessageEntity>,
        memories: List<MemoryItemEntity>,
        installedAppNames: List<String>,
        attachedBitmap: Bitmap? = null
    ): Result<AiCompanionResponse>

    suspend fun generateCodingAssistance(
        apiKey: String,
        config: AiBrainConfig,
        language: String,
        taskPrompt: String,
        existingCode: String
    ): Result<Pair<String, String>> // Pair(code, hindiExplanation)
}
