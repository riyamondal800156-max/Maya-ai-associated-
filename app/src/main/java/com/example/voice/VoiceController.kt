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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceController"

enum class VoicePhase {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}

enum class VoiceInputMode(val id: String, val label: String) {
    COMMAND("command", "Command"),
    LIVE_TYPE("live_type", "Live Type"),
    HANDS_FREE("hands_free", "Hands-Free");

    companion object {
        fun fromId(id: String?): VoiceInputMode =
            entries.firstOrNull { it.id == id } ?: COMMAND
    }
}

class VoiceController(
    context: Context,
    private val onFinalTranscript: (String, VoiceInputMode) -> Unit,
    private val onVoiceError: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var preferOffline = true
    private var handsFreeLoop = false
    private var voiceMode = VoiceInputMode.COMMAND
    private var manuallyStopped = true
    private var activeRestartRunnable: Runnable? = null

    private val _phase = MutableStateFlow(VoicePhase.IDLE)
    val phase: StateFlow<VoicePhase> = _phase.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private fun checkSpeechAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(appContext)
    } catch (e: Exception) {
        Log.w(TAG, "SpeechRecognizer availability check failed", e)
        false
    }

    private val _isSpeechAvailable = MutableStateFlow(checkSpeechAvailable())
    val isSpeechAvailable: StateFlow<Boolean> = _isSpeechAvailable.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale.getDefault())
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setSpeechRate(1.03f)
                    tts?.setPitch(1.0f)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { _phase.value = VoicePhase.SPEAKING }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                if (_phase.value == VoicePhase.SPEAKING) {
                                    _phase.value = VoicePhase.IDLE
                                }
                                if (handsFreeLoop && voiceMode == VoiceInputMode.HANDS_FREE && !manuallyStopped) {
                                    scheduleRestart(550L)
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                if (_phase.value == VoicePhase.SPEAKING) {
                                    _phase.value = VoicePhase.IDLE
                                }
                            }
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech init returned status $status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    fun updateConfig(preferOfflineSpeech: Boolean, handsFreeContinuous: Boolean, mode: VoiceInputMode) {
        this.preferOffline = preferOfflineSpeech
        this.voiceMode = mode
        this.handsFreeLoop = handsFreeContinuous || mode == VoiceInputMode.HANDS_FREE
        if (!this.handsFreeLoop && mode != VoiceInputMode.LIVE_TYPE) {
            cancelScheduledRestart()
        }
    }

    fun setProcessing(active: Boolean) {
        mainHandler.post {
            if (active && _phase.value != VoicePhase.SPEAKING) {
                _phase.value = VoicePhase.PROCESSING
                _rmsLevel.value = 0f
            } else if (!active && _phase.value == VoicePhase.PROCESSING) {
                _phase.value = VoicePhase.IDLE
            }
        }
    }

    fun startListening() {
        mainHandler.post {
            cancelScheduledRestart()
            stopSpeakingInternal()
            manuallyStopped = false
            _isSpeechAvailable.value = checkSpeechAvailable()
            if (!_isSpeechAvailable.value) {
                _phase.value = VoicePhase.IDLE
                onVoiceError("On-device speech recognition is unavailable on this device. You can still type commands.")
                return@post
            }
            try {
                if (recognizer == null) {
                    recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                        setRecognitionListener(buildListener())
                    }
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
                }
                _partialText.value = ""
                _rmsLevel.value = 0.08f
                _phase.value = VoicePhase.LISTENING
                recognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Error starting SpeechRecognizer", e)
                _phase.value = VoicePhase.IDLE
                _rmsLevel.value = 0f
                onVoiceError("Could not start microphone listener: ${e.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            manuallyStopped = true
            cancelScheduledRestart()
            try {
                recognizer?.stopListening()
                recognizer?.cancel()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping SpeechRecognizer", e)
            }
            _partialText.value = ""
            _rmsLevel.value = 0f
            if (_phase.value == VoicePhase.LISTENING) {
                _phase.value = VoicePhase.IDLE
            }
        }
    }

    fun speak(text: String) {
        mainHandler.post {
            if (!ttsReady || text.isBlank()) return@post
            try {
                val clean = text.replace("•", "").replace("\n", ". ").take(600)
                tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
            } catch (e: Exception) {
                Log.e(TAG, "TTS speak failed", e)
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            stopSpeakingInternal()
            if (_phase.value == VoicePhase.SPEAKING) {
                _phase.value = VoicePhase.IDLE
            }
        }
    }

    private fun stopSpeakingInternal() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "TTS stop failed", e)
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        cancelScheduledRestart()
        val runnable = Runnable {
            val shouldLoop = handsFreeLoop || voiceMode == VoiceInputMode.LIVE_TYPE
            if (shouldLoop && !manuallyStopped && _phase.value == VoicePhase.IDLE) {
                startListening()
            }
        }
        activeRestartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelScheduledRestart() {
        activeRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        activeRestartRunnable = null
    }

    private fun buildListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _phase.value = VoicePhase.LISTENING
        }

        override fun onBeginningOfSpeech() {
            _phase.value = VoicePhase.LISTENING
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
            _rmsLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _rmsLevel.value = 0f
        }

        override fun onError(error: Int) {
            _rmsLevel.value = 0f
            _partialText.value = ""
            if (manuallyStopped) {
                _phase.value = VoicePhase.IDLE
                return
            }
            val shouldLoop = handsFreeLoop || voiceMode == VoiceInputMode.LIVE_TYPE
            val shouldQuietlyRestart = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            if (shouldLoop && shouldQuietlyRestart) {
                _phase.value = VoicePhase.IDLE
                scheduleRestart(350L)
                return
            }
            _phase.value = VoicePhase.IDLE
            val msg = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Speech network unavailable. Enable offline voice packs in Android settings."
                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the orb to try again."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy — try again in a moment."
                else -> "Voice recognition stopped (code $error)."
            }
            if (!shouldQuietlyRestart) {
                onVoiceError(msg)
            }
        }

        override fun onResults(results: Bundle?) {
            _rmsLevel.value = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val transcript = matches?.firstOrNull().orEmpty().trim()
            _partialText.value = ""
            val currentMode = voiceMode
            if (transcript.isNotBlank()) {
                if (currentMode == VoiceInputMode.LIVE_TYPE) {
                    _phase.value = VoicePhase.IDLE
                    onFinalTranscript(transcript, currentMode)
                    if (!manuallyStopped) {
                        scheduleRestart(280L)
                    }
                } else {
                    _phase.value = VoicePhase.PROCESSING
                    onFinalTranscript(transcript, currentMode)
                }
            } else {
                _phase.value = VoicePhase.IDLE
                val shouldLoop = handsFreeLoop || currentMode == VoiceInputMode.LIVE_TYPE
                if (shouldLoop && !manuallyStopped) {
                    scheduleRestart(350L)
                }
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull().orEmpty()
            if (partial.isNotBlank()) {
                _partialText.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun release() {
        mainHandler.post {
            manuallyStopped = true
            cancelScheduledRestart()
            try {
                recognizer?.destroy()
                recognizer = null
            } catch (e: Exception) {
                Log.w(TAG, "Error destroying SpeechRecognizer", e)
            }
            try {
                tts?.stop()
                tts?.shutdown()
                tts = null
            } catch (e: Exception) {
                Log.w(TAG, "Error shutting down TTS", e)
            }
        }
    }
}
