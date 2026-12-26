package com.example.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TtsState(
    val isInitialized: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val speechRate: Float = 1.0f,
    val currentChunkIndex: Int = 0,
    val totalChunks: Int = 0,
    val statusMessage: String = "Ready (Device TTS)"
)

class StudioTtsManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var chunks: List<String> = emptyList()
    private var currentIndex = 0
    private var stopRequested = false

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    private fun ensureInit(onReady: () -> Unit) {
        if (tts != null && _state.value.isInitialized) {
            onReady()
            return
        }
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setSpeechRate(_state.value.speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            isSpeaking = true,
                            isPaused = false,
                            currentChunkIndex = currentIndex,
                            statusMessage = "Reading ${currentIndex + 1} / ${chunks.size}"
                        )
                    }

                    override fun onDone(utteranceId: String?) {
                        if (stopRequested) return
                        currentIndex++
                        if (currentIndex < chunks.size) {
                            speakCurrentChunk()
                        } else {
                            _state.value = _state.value.copy(
                                isSpeaking = false,
                                isPaused = false,
                                currentChunkIndex = 0,
                                statusMessage = "Finished reading"
                            )
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            isSpeaking = false,
                            statusMessage = "TTS playback error"
                        )
                    }
                })
                _state.value = _state.value.copy(isInitialized = true, statusMessage = "Ready")
                onReady()
            } else {
                _state.value = _state.value.copy(
                    isInitialized = false,
                    statusMessage = "Device TTS unavailable"
                )
            }
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            _state.value = _state.value.copy(statusMessage = "No text to read")
            return
        }
        chunks = splitIntoChunks(clean)
        currentIndex = 0
        stopRequested = false
        _state.value = _state.value.copy(totalChunks = chunks.size, currentChunkIndex = 0)
        ensureInit { speakCurrentChunk() }
    }

    fun pause() {
        stopRequested = true
        tts?.stop()
        _state.value = _state.value.copy(
            isSpeaking = false,
            isPaused = chunks.isNotEmpty() && currentIndex < chunks.size,
            statusMessage = "Paused at ${currentIndex + 1} / ${maxOf(1, chunks.size)}"
        )
    }

    fun resume() {
        if (chunks.isEmpty() || currentIndex >= chunks.size) return
        stopRequested = false
        ensureInit { speakCurrentChunk() }
    }

    fun stop() {
        stopRequested = true
        tts?.stop()
        currentIndex = 0
        _state.value = _state.value.copy(
            isSpeaking = false,
            isPaused = false,
            currentChunkIndex = 0,
            statusMessage = "Stopped"
        )
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 2.0f)
        tts?.setSpeechRate(clamped)
        _state.value = _state.value.copy(speechRate = clamped)
    }

    fun shutdown() {
        stopRequested = true
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun speakCurrentChunk() {
        if (currentIndex >= chunks.size) return
        tts?.speak(chunks[currentIndex], TextToSpeech.QUEUE_FLUSH, null, "chunk_$currentIndex")
    }

    private fun splitIntoChunks(text: String): List<String> {
        val sentences = text.split(Regex("(?<=[.!?…\\n])\\s+")).map { it.trim() }.filter { it.isNotBlank() }
        val result = mutableListOf<String>()
        val current = StringBuilder()
        for (s in sentences) {
            if (current.length + s.length > 360 && current.isNotEmpty()) {
                result.add(current.toString().trim())
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(s)
        }
        if (current.isNotEmpty()) result.add(current.toString().trim())
        return if (result.isEmpty()) listOf(text.take(360)) else result
    }
}
