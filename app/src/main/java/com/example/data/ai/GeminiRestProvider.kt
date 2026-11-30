package com.example.data.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryItemEntity
import com.example.data.model.AiBrainConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class GeminiRestProvider : AiProvider {

    override val providerId: String = "google_gemini"
    override val providerName: String = "Google Gemini"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(50, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun testConnection(apiKey: String, modelId: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext ConnectionTestResult.Failure("API Key khali hai. Pehle apni Gemini API Key enter karein.")
            }
            val safeModel = modelId.trim().ifEmpty { "gemini-2.5-flash" }
            val url = "$BASE_URL/models/$safeModel:generateContent"

            val payload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", "Reply with just: YESMIN_ONLINE") })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("maxOutputTokens", 32)
                    put("temperature", 0.1)
                })
            }

            try {
                val request = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", cleanKey)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        ConnectionTestResult.Success("Connection successful! Model '$safeModel' ready hai.")
                    } else {
                        val apiMsg = parseGeminiErrorMessage(bodyStr, response.code)
                        ConnectionTestResult.Failure(apiMsg)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Connection test error", e)
                ConnectionTestResult.Failure("Network error: ${e.localizedMessage ?: "Internet connection check karein."}")
            }
        }

    override suspend fun generateCompanionReply(
        apiKey: String,
        config: AiBrainConfig,
        userMessage: String,
        history: List<ChatMessageEntity>,
        memories: List<MemoryItemEntity>,
        installedAppNames: List<String>,
        attachedBitmap: Bitmap?
    ): Result<AiCompanionResponse> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Gemini API key configured nahi hai."))
        }

        val modelId = config.activeModelId
        val url = "$BASE_URL/models/$modelId:generateContent"

        val systemInstruction = YesminPromptBuilder.buildCompanionSystemPrompt(
            config = config,
            memories = memories,
            installedAppNames = installedAppNames
        )

        val contentsArray = JSONArray()
        // Add recent chat turns for conversational continuity
        history.takeLast(12).forEach { msg ->
            contentsArray.put(JSONObject().apply {
                put("role", if (msg.isUser) "user" else "model")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", msg.text) })
                })
            })
        }

        // Current user message (+ optional image)
        val userParts = JSONArray()
        if (attachedBitmap != null) {
            val base64Img = encodeBitmapUnderLimit(attachedBitmap)
            userParts.put(JSONObject().apply {
                put("inline_data", JSONObject().apply {
                    put("mime_type", "image/jpeg")
                    put("data", base64Img)
                })
            })
        }
        userParts.put(JSONObject().apply {
            put("text", userMessage.ifBlank { "Is image ko dekho aur simple Hinglish mein samjhao." })
        })
        contentsArray.put(JSONObject().apply {
            put("role", "user")
            put("parts", userParts)
        })

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", systemInstruction) })
                })
            })
            put("contents", contentsArray)
            put("generationConfig", JSONObject().apply {
                put("temperature", config.temperature.toDouble())
                put("maxOutputTokens", config.maxOutputTokens)
                put("responseMimeType", "application/json")
            })
        }

        executePostWithJsonRetry(cleanKey, url, payload).map { rawText ->
            parseCompanionResponse(rawText)
        }
    }

    override suspend fun generateCodingAssistance(
        apiKey: String,
        config: AiBrainConfig,
        language: String,
        taskPrompt: String,
        existingCode: String
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Gemini API key configured nahi hai."))
        }

        val modelId = config.activeModelId
        val url = "$BASE_URL/models/$modelId:generateContent"

        val fullPrompt = buildString {
            append("Language: $language\n")
            append("Task: $taskPrompt\n")
            if (existingCode.isNotBlank()) {
                append("\nExisting Code:\n$existingCode")
            }
        }

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", YesminPromptBuilder.buildCodingSystemPrompt(language))
                    })
                })
            })
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", fullPrompt) })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.35)
                put("maxOutputTokens", config.maxOutputTokens.coerceAtLeast(1536))
                put("responseMimeType", "application/json")
            })
        }

        executePostWithJsonRetry(cleanKey, url, payload).map { rawText ->
            parseCodingResponse(rawText, existingCode)
        }
    }

    private fun executePostWithJsonRetry(
        apiKey: String,
        url: String,
        payload: JSONObject
    ): Result<String> {
        return try {
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    // If responseMimeType caused a 400 on an older/custom model, retry once without it
                    if (response.code == 400 && payload.optJSONObject("generationConfig")?.has("responseMimeType") == true) {
                        val fallbackPayload = JSONObject(payload.toString())
                        fallbackPayload.getJSONObject("generationConfig").remove("responseMimeType")
                        val retryReq = Request.Builder()
                            .url(url)
                            .addHeader("x-goog-api-key", apiKey)
                            .post(fallbackPayload.toString().toRequestBody(jsonMediaType))
                            .build()
                        client.newCall(retryReq).execute().use { retryRes ->
                            val retryBody = retryRes.body?.string().orEmpty()
                            if (retryRes.isSuccessful) {
                                return Result.success(extractCandidateText(retryBody))
                            }
                            return Result.failure(IllegalStateException(parseGeminiErrorMessage(retryBody, retryRes.code)))
                        }
                    }
                    return Result.failure(IllegalStateException(parseGeminiErrorMessage(bodyStr, response.code)))
                }
                Result.success(extractCandidateText(bodyStr))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API call failed", e)
            Result.failure(e)
        }
    }

    private fun extractCandidateText(responseJson: String): String {
        val root = JSONObject(responseJson)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val content = candidates.getJSONObject(0).optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val partText = parts.getJSONObject(i).optString("text", "")
            if (partText.isNotEmpty()) sb.append(partText)
        }
        return sb.toString().trim()
    }

    private fun parseCompanionResponse(rawText: String): AiCompanionResponse {
        val cleaned = unwrapPossibleCodeFence(rawText)
        return try {
            val obj = JSONObject(cleaned)
            val reply = obj.optString("reply").ifBlank { rawText }
            val actionType = obj.optString("actionType", "NONE").uppercase()
            val target = obj.optString("actionTarget", "").trim()
            val extra = obj.optString("actionExtra", "").trim()
            val memCat = obj.optString("memoryCategory", "").trim()
            val memFact = obj.optString("memoryFact", "").trim()

            val action = mapAction(actionType, target, extra)
            val memoryPair = if (memFact.isNotEmpty()) {
                (memCat.ifEmpty { "Personal" }) to memFact
            } else null

            AiCompanionResponse(
                replyText = reply,
                action = action,
                memoryToSave = memoryPair
            )
        } catch (_: Exception) {
            AiCompanionResponse(replyText = rawText.ifBlank { "Jaan, kuch response nahi aaya, ek baar phir bolo na." })
        }
    }

    private fun parseCodingResponse(rawText: String, fallbackCode: String): Pair<String, String> {
        val cleaned = unwrapPossibleCodeFence(rawText)
        return try {
            val obj = JSONObject(cleaned)
            val code = obj.optString("code", fallbackCode)
            val explanation = obj.optString("explanation", "Code ready hai!")
            code to explanation
        } catch (_: Exception) {
            fallbackCode to rawText
        }
    }

    private fun mapAction(actionType: String, target: String, extra: String): AiActionCommand? {
        return when (actionType) {
            "OPEN_APP" -> if (target.isNotEmpty()) AiActionCommand.OpenApp(target) else null
            "YOUTUBE_SEARCH" -> if (target.isNotEmpty()) AiActionCommand.SearchYouTube(target, false) else null
            "YOUTUBE_MUSIC_SEARCH" -> if (target.isNotEmpty()) AiActionCommand.SearchYouTube(target, true) else null
            "MEDIA_CONTROL" -> if (target.isNotEmpty()) AiActionCommand.MediaControl(target.lowercase()) else null
            "PHONE_CONTROL" -> if (target.isNotEmpty()) AiActionCommand.PhoneControl(target.lowercase(), extra) else null
            "FLASHLIGHT" -> AiActionCommand.ToggleFlashlight(target.equals("on", true) || target.equals("true", true))
            "VOLUME" -> if (target.isNotEmpty()) AiActionCommand.AdjustVolume(target.lowercase()) else null
            "SET_ALARM" -> {
                val parts = target.split(":")
                val h = parts.getOrNull(0)?.toIntOrNull() ?: 7
                val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                AiActionCommand.SetAlarm(h.coerceIn(0, 23), m.coerceIn(0, 59), extra.ifEmpty { "YESMIN Alarm" })
            }
            "ADD_NOTE" -> if (target.isNotEmpty() || extra.isNotEmpty()) AiActionCommand.AddNote(target.ifEmpty { "Note" }, extra.ifEmpty { target }) else null
            "ADD_REMINDER" -> if (target.isNotEmpty()) AiActionCommand.AddReminder(target, extra.ifEmpty { "Today" }) else null
            "DIAL_CALL" -> if (target.isNotEmpty()) AiActionCommand.OpenDialer(target) else null
            "DRAFT_SMS" -> if (target.isNotEmpty()) AiActionCommand.DraftSms(target, extra) else null
            "WEB_SEARCH" -> if (target.isNotEmpty()) AiActionCommand.WebSearch(target) else null
            "MAPS_NAVIGATE" -> if (target.isNotEmpty()) AiActionCommand.NavigateMaps(target) else null
            "WEATHER" -> AiActionCommand.CheckWeather(target.ifEmpty { "Delhi" })
            "BATTERY" -> AiActionCommand.CheckBattery
            "CODING_STUDIO" -> AiActionCommand.OpenCodingStudio(
                language = extra.ifEmpty { "Kotlin" },
                code = target,
                explanation = ""
            )
            else -> null
        }
    }

    private fun unwrapPossibleCodeFence(text: String): String {
        val trimmed = text.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val lastFence = trimmed.lastIndexOf("```")
        return if (firstNewline != -1 && lastFence > firstNewline) {
            trimmed.substring(firstNewline + 1, lastFence).trim()
        } else trimmed
    }

    private fun encodeBitmapUnderLimit(bitmap: Bitmap): String {
        val maxDim = 1024
        val scale = minOf(1f, maxDim.toFloat() / maxOf(bitmap.width, bitmap.height))
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun parseGeminiErrorMessage(body: String, code: Int): String {
        val apiMessage = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        return when (code) {
            400, 401, 403 -> "API Key invalid ya unauthorized hai ($code). ${apiMessage.ifBlank { "Settings mein apni Gemini API Key check karein." }}"
            404 -> "Model nahi mila ($code). Settings mein model name (jaise gemini-2.5-flash) check karein."
            429 -> "Rate limit / Quota exceeded ($code). Thodi der baad try karein."
            else -> "Gemini API error ($code): ${apiMessage.ifBlank { "Unknown error" }}"
        }
    }

    companion object {
        private const val TAG = "GeminiRestProvider"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    }
}
