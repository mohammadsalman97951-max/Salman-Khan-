package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.LanguageMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class VoiceController(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var lastSpokenText: String = ""

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceDiagnostics = MutableStateFlow("Checking device TTS voices...")
    val voiceDiagnostics: StateFlow<String> = _voiceDiagnostics.asStateFlow()

    private val _hasHindiFemaleVoice = MutableStateFlow(false)
    val hasHindiFemaleVoice: StateFlow<Boolean> = _hasHindiFemaleVoice.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                selectBestFemaleVoice(LanguageMode.HINGLISH)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
            } else {
                ttsReady = false
                _voiceDiagnostics.value = "Device TTS engine available nahi hai. Android Text-to-Speech settings check karein."
            }
        }
    }

    fun selectBestFemaleVoice(languageMode: LanguageMode) {
        val engine = tts ?: return
        if (!ttsReady) return

        val desiredLocale = when (languageMode) {
            LanguageMode.HINGLISH, LanguageMode.HINDI -> Locale("hi", "IN")
            LanguageMode.ENGLISH -> Locale("en", "IN")
        }

        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val hiVoices = voices.filter {
            it.locale.language.equals("hi", ignoreCase = true)
        }
        val enInVoices = voices.filter {
            it.locale.language.equals("en", ignoreCase = true) &&
                it.locale.country.equals("IN", ignoreCase = true)
        }

        val femaleHintKeywords = listOf("female", "hiya", "lekha", "aditi", "hi-in-x-hia", "hi-in-x-hid", "en-in-x-enc", "en-in-x-end", "f00", "woman")
        val chosenHindiFemale = hiVoices.firstOrNull { v ->
            val n = v.name.lowercase()
            femaleHintKeywords.any { n.contains(it) } || !n.contains("male")
        }

        val chosenVoice = when (languageMode) {
            LanguageMode.HINGLISH, LanguageMode.HINDI ->
                chosenHindiFemale ?: hiVoices.firstOrNull() ?: enInVoices.firstOrNull()
            LanguageMode.ENGLISH ->
                enInVoices.firstOrNull { v -> femaleHintKeywords.any { v.name.lowercase().contains(it) } }
                    ?: enInVoices.firstOrNull()
                    ?: chosenHindiFemale
        }

        if (chosenVoice != null) {
            engine.voice = chosenVoice
            val isHiFemale = chosenVoice.locale.language.equals("hi", true)
            _hasHindiFemaleVoice.value = isHiFemale
            _voiceDiagnostics.value = if (isHiFemale) {
                "Active Hindi voice: ${chosenVoice.name}"
            } else {
                "Hindi female voice nahi mili; fallback voice (${chosenVoice.locale.displayName}) active hai. Android TTS settings se Hindi voice download kar sakte ho."
            }
        } else {
            val langResult = engine.setLanguage(desiredLocale)
            val supported = langResult != TextToSpeech.LANG_MISSING_DATA && langResult != TextToSpeech.LANG_NOT_SUPPORTED
            _hasHindiFemaleVoice.value = supported
            _voiceDiagnostics.value = if (supported) {
                "Using default ${desiredLocale.displayName} voice."
            } else {
                engine.setLanguage(Locale.US)
                "Hindi voice pack missing hai; English fallback active hai."
            }
        }
    }

    fun speak(
        text: String,
        languageMode: LanguageMode = LanguageMode.HINGLISH,
        speed: Float = 1.0f,
        pitch: Float = 1.08f
    ) {
        val cleanText = text
            .replace("*", "")
            .replace("`", "")
            .trim()
        if (cleanText.isEmpty() || !ttsReady) return

        lastSpokenText = cleanText
        selectBestFemaleVoice(languageMode)
        tts?.setSpeechRate(speed.coerceIn(0.6f, 1.6f))
        tts?.setPitch(pitch.coerceIn(0.75f, 1.45f))
        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun repeatLast(languageMode: LanguageMode, speed: Float, pitch: Float): Boolean {
        if (lastSpokenText.isBlank()) return false
        speak(lastSpokenText, languageMode, speed, pitch)
        return true
    }

    fun startListening(
        languageMode: LanguageMode,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            // Interrupt Yesmin automatically if she was speaking
            if (_isSpeaking.value) {
                stopSpeaking()
            }

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onError("Is phone par Speech Recognition service available nahi hai. Google app / Voice typing enable karein.")
                return@post
            }

            destroyRecognizerOnly()

            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _partialTranscript.value = ""
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        _partialTranscript.value = ""
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission chahiye."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice recognition ke liye network issue aaya."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Mujhe clear sunai nahi diya, ek baar phir bolo na?"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Koi awaaz nahi aayi."
                            else -> "Speech recognition error ($error)."
                        }
                        onError(message)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull()?.trim().orEmpty()
                        _partialTranscript.value = ""
                        if (best.isNotEmpty()) {
                            onResult(best)
                        } else {
                            onError("Awaaz samajh nahi aayi, phir se try karein.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageMode.localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            runCatching {
                speechRecognizer?.startListening(intent)
            }.onFailure { e ->
                Log.e(TAG, "Failed to start listening", e)
                _isListening.value = false
                onError("Mic start nahi ho paya: ${e.localizedMessage}")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            _isListening.value = false
            _rmsLevel.value = 0f
            runCatching { speechRecognizer?.stopListening() }
        }
    }

    private fun destroyRecognizerOnly() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun release() {
        mainHandler.post {
            destroyRecognizerOnly()
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    companion object {
        private const val TAG = "VoiceController"
    }
}
