package com.example.core

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class TtsLanguage(val label: String, val locale: Locale) {
    ENGLISH("English", Locale.forLanguageTag("en-IN")),
    TELUGU("తెలుగు", Locale.forLanguageTag("te-IN"))
}

data class TtsPlaybackState(
    val activeTitle: String? = null,
    val englishText: String = "",
    val teluguText: String = "",
    val language: TtsLanguage = TtsLanguage.ENGLISH,
    val speechRate: Float = 1.0f,
    val isSpeaking: Boolean = false,
    val isReady: Boolean = false,
    val currentChunk: Int = 0,
    val totalChunks: Int = 0,
    val statusNotice: String? = null
)

/**
 * Real on-device Android TextToSpeech controller for hands-free English & Telugu audio revision.
 */
class StudyTtsController(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null

    private val _state = MutableStateFlow(TtsPlaybackState())
    val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

    private var pendingSpeakAfterInit: (() -> Unit)? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("chunk_")?.toIntOrNull() ?: 0
                        _state.value = _state.value.copy(
                            isSpeaking = true,
                            currentChunk = idx + 1
                        )
                    }

                    override fun onDone(utteranceId: String?) {
                        val current = _state.value
                        val idx = utteranceId?.removePrefix("chunk_")?.toIntOrNull() ?: 0
                        if (idx + 1 >= current.totalChunks) {
                            _state.value = current.copy(isSpeaking = false)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            isSpeaking = false,
                            statusNotice = "Audio playback interrupted. Try switching language or replaying."
                        )
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _state.value = _state.value.copy(
                            isSpeaking = false,
                            statusNotice = "Audio playback failed (code $errorCode)."
                        )
                    }
                })
                _state.value = _state.value.copy(isReady = true)
                pendingSpeakAfterInit?.invoke()
                pendingSpeakAfterInit = null
            } else {
                _state.value = _state.value.copy(
                    isReady = false,
                    statusNotice = "Text-to-Speech engine unavailable on this device."
                )
            }
        }
    }

    fun speak(
        title: String,
        englishText: String,
        teluguText: String = "",
        preferredLanguage: TtsLanguage = _state.value.language
    ) {
        val effectiveLang = if (preferredLanguage == TtsLanguage.TELUGU && teluguText.isBlank()) {
            TtsLanguage.ENGLISH
        } else {
            preferredLanguage
        }
        _state.value = _state.value.copy(
            activeTitle = title,
            englishText = englishText.trim(),
            teluguText = teluguText.trim(),
            language = effectiveLang,
            statusNotice = null
        )
        startSpeakingCurrent()
    }

    fun togglePlayStop() {
        val current = _state.value
        if (current.isSpeaking) {
            tts?.stop()
            _state.value = current.copy(isSpeaking = false)
        } else if (current.activeTitle != null) {
            startSpeakingCurrent()
        }
    }

    fun setLanguage(language: TtsLanguage) {
        val current = _state.value
        if (language == TtsLanguage.TELUGU && current.teluguText.isBlank()) {
            _state.value = current.copy(statusNotice = "Telugu narration is not available for this item; playing English.")
            return
        }
        _state.value = current.copy(language = language, statusNotice = null)
        if (current.activeTitle != null) {
            startSpeakingCurrent()
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val current = _state.value
        val nextIndex = (speeds.indexOfFirst { kotlin.math.abs(it - current.speechRate) < 0.05f } + 1) % speeds.size
        val nextRate = speeds[nextIndex]
        _state.value = current.copy(speechRate = nextRate)
        if (current.isSpeaking) {
            startSpeakingCurrent()
        }
    }

    fun stopAndDismiss() {
        tts?.stop()
        _state.value = _state.value.copy(
            activeTitle = null,
            isSpeaking = false,
            currentChunk = 0,
            totalChunks = 0,
            statusNotice = null
        )
    }

    private fun startSpeakingCurrent() {
        val engine = tts ?: return
        if (!_state.value.isReady) {
            pendingSpeakAfterInit = { startSpeakingCurrent() }
            return
        }
        val current = _state.value
        val textToSpeak = when (current.language) {
            TtsLanguage.ENGLISH -> current.englishText.ifBlank { current.teluguText }
            TtsLanguage.TELUGU -> current.teluguText.ifBlank { current.englishText }
        }
        if (textToSpeak.isBlank()) return

        var notice: String? = null
        val langResult = engine.setLanguage(current.language.locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (current.language == TtsLanguage.TELUGU) {
                notice = "Telugu TTS voice pack not installed on device; install Telugu speech data in Android Settings."
                engine.setLanguage(Locale.US)
            } else {
                engine.setLanguage(Locale.US)
            }
        }

        engine.setSpeechRate(current.speechRate)
        engine.stop()

        val maxLen = (TextToSpeech.getMaxSpeechInputLength() - 120).coerceIn(400, 3200)
        val chunks = splitIntoChunks(textToSpeak, maxLen)

        _state.value = current.copy(
            isSpeaking = true,
            currentChunk = 1,
            totalChunks = chunks.size,
            statusNotice = notice
        )

        chunks.forEachIndexed { idx, chunk ->
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val params = Bundle()
            engine.speak(chunk, mode, params, "chunk_$idx")
        }
    }

    private fun splitIntoChunks(text: String, maxChunkSize: Int): List<String> {
        val clean = text.replace(Regex("[*#`]+"), " ").replace(Regex("\\s+"), " ").trim()
        if (clean.length <= maxChunkSize) return listOf(clean)
        val result = mutableListOf<String>()
        val sentences = clean.split(Regex("(?<=[.!?।\\n])\\s+"))
        val buffer = StringBuilder()
        for (sentence in sentences) {
            if (buffer.length + sentence.length + 1 <= maxChunkSize) {
                if (buffer.isNotEmpty()) buffer.append(" ")
                buffer.append(sentence)
            } else {
                if (buffer.isNotEmpty()) {
                    result.add(buffer.toString())
                    buffer.clear()
                }
                if (sentence.length <= maxChunkSize) {
                    buffer.append(sentence)
                } else {
                    var start = 0
                    while (start < sentence.length) {
                        val end = (start + maxChunkSize).coerceAtMost(sentence.length)
                        result.add(sentence.substring(start, end))
                        start = end
                    }
                }
            }
        }
        if (buffer.isNotEmpty()) result.add(buffer.toString())
        return result.ifEmpty { listOf(clean.take(maxChunkSize)) }
    }

    fun release() {
        pendingSpeakAfterInit = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
