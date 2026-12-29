package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

private const val TAG = "VoiceEngine"
private const val STT_SAMPLE_RATE = 16000
private const val STT_MAX_RECORD_MS = 25_000L
private const val STT_MIN_PCM_BYTES = STT_SAMPLE_RATE / 2 // ~0.25s of 16-bit mono PCM

class VoiceEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitStarted = false
    private var pendingSpeech: Pair<String, String>? = null
    private var released = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val deferredTtsInit = Runnable { initTtsIfNeeded() }
    private val sarvamTts = SarvamTtsClient(context.applicationContext)
    private val sarvamStt = SarvamSttClient()
    private val voiceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeSpeechJob: Job? = null
    private var activeRecordJob: Job? = null
    private val recordingActive = AtomicBoolean(false)
    private var activeAudioRecord: AudioRecord? = null
    private var recognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    val isSarvamConfigured: Boolean
        get() = sarvamTts.isConfigured()

    init {
        // Defer TTS engine IPC binding so cold launch first frame completes smoothly
        mainHandler.postDelayed(deferredTtsInit, 500L)
    }

    private fun initTtsIfNeeded() {
        if (ttsInitStarted || released) return
        ttsInitStarted = true
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (released) return@TextToSpeech
                if (status == TextToSpeech.SUCCESS) {
                    val indianLocale = Locale.forLanguageTag("en-IN")
                    val result = tts?.setLanguage(indianLocale)
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.language = Locale.US
                    }
                    tts?.setSpeechRate(0.95f)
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

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                    ttsReady = true
                    val queued = pendingSpeech
                    pendingSpeech = null
                    if (queued != null) {
                        speak(queued.first, queued.second)
                    }
                } else {
                    ttsInitStarted = false
                }
            }
        } catch (e: Exception) {
            ttsInitStarted = false
            Log.w(TAG, "TextToSpeech init failed: ${e.message}")
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }
    }

    fun startListening(
        languageTag: String = "en-IN",
        onFinalResult: (String) -> Unit
    ) {
        _voiceError.value = null
        _partialTranscript.value = ""

        val bcp47 = resolveLanguageCode(languageTag)
        if (sarvamStt.isConfigured()) {
            startSarvamRecording(bcp47, onFinalResult)
            return
        }

        startDeviceSpeechRecognizer(bcp47, onFinalResult)
    }

    @SuppressLint("MissingPermission")
    private fun startSarvamRecording(
        languageCode: String,
        onFinalResult: (String) -> Unit
    ) {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPerm) {
            _voiceError.value = "Microphone permission (RECORD_AUDIO) is not granted."
            return
        }

        stopSpeaking()
        stopSarvamRecordingOnly()

        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBufSize = AudioRecord.getMinBufferSize(STT_SAMPLE_RATE, channelConfig, audioFormat)
        if (minBufSize <= 0) {
            _voiceError.value = "Microphone AudioRecord unsupported (getMinBufferSize=$minBufSize)."
            return
        }
        val bufferSize = (minBufSize * 2).coerceAtLeast(4096)

        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                STT_SAMPLE_RATE,
                channelConfig,
                audioFormat,
                bufferSize
            )
        } catch (e: Exception) {
            _voiceError.value = "Failed to open microphone: ${e.javaClass.simpleName}: ${e.message}"
            return
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            try {
                record.release()
            } catch (_: Exception) {
            }
            _voiceError.value = "Microphone failed to initialize (AudioRecord state=${record.state})."
            return
        }

        activeAudioRecord = record
        recordingActive.set(true)
        _isListening.value = true
        _partialTranscript.value = "Recording ($languageCode)... tap mic again to finish & transcribe"

        activeRecordJob = voiceScope.launch {
            val pcmBytes = try {
                withContext(Dispatchers.IO) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(bufferSize)
                    val startedAt = System.currentTimeMillis()
                    try {
                        record.startRecording()
                        while (recordingActive.get() && (System.currentTimeMillis() - startedAt) < STT_MAX_RECORD_MS) {
                            val read = record.read(buf, 0, buf.size)
                            if (read > 0) {
                                out.write(buf, 0, read)
                                // Compute RMS volume for live orb pulse
                                var sumSq = 0.0
                                val sampleCount = read / 2
                                if (sampleCount > 0) {
                                    var i = 0
                                    while (i + 1 < read) {
                                        val sample = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xFF)).toShort()
                                        sumSq += sample.toDouble() * sample.toDouble()
                                        i += 2
                                    }
                                    val rms = sqrt(sumSq / sampleCount)
                                    _rmsLevel.value = (rms / 8000.0).toFloat().coerceIn(0f, 1f)
                                }
                            } else if (read < 0) {
                                Log.w(TAG, "AudioRecord.read returned error code $read")
                                break
                            }
                        }
                    } finally {
                        recordingActive.set(false)
                        try {
                            if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                                record.stop()
                            }
                        } catch (_: Exception) {
                        }
                        try {
                            record.release()
                        } catch (_: Exception) {
                        }
                        if (activeAudioRecord === record) {
                            activeAudioRecord = null
                        }
                    }
                    out.toByteArray()
                }
            } catch (e: CancellationException) {
                _isListening.value = false
                _rmsLevel.value = 0f
                throw e
            } catch (e: Exception) {
                _isListening.value = false
                _rmsLevel.value = 0f
                _voiceError.value = "Audio capture failed: ${e.javaClass.simpleName}: ${e.message}"
                return@launch
            }

            _isListening.value = false
            _rmsLevel.value = 0f

            if (pcmBytes.size < STT_MIN_PCM_BYTES) {
                _partialTranscript.value = ""
                _voiceError.value = "Recording too short (${pcmBytes.size} bytes). Speak for at least 1 second, then tap stop."
                return@launch
            }

            _partialTranscript.value = "Transcribing via Sarvam STT ($languageCode)..."
            val wavBytes = buildWavBytes(pcmBytes, sampleRate = STT_SAMPLE_RATE, channels = 1, bitsPerSample = 16)
            when (val result = sarvamStt.transcribeWav(wavBytes, languageCode)) {
                is SarvamSttResult.Success -> {
                    _partialTranscript.value = result.transcript
                    onFinalResult(result.transcript)
                }
                is SarvamSttResult.Failure -> {
                    _partialTranscript.value = ""
                    _voiceError.value = result.errorMessage
                }
            }
        }
    }

    private fun startDeviceSpeechRecognizer(
        languageTag: String,
        onFinalResult: (String) -> Unit
    ) {
        if (!isSpeechRecognitionAvailable()) {
            _voiceError.value = "Speech recognition service is unavailable on this device and SARVAM_API_KEY is not configured."
            return
        }

        try {
            stopSpeaking()
            recognizer?.destroy()
            val speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = speechRecognizer

            speechRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val label = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "ERROR_AUDIO"
                        SpeechRecognizer.ERROR_CLIENT -> "ERROR_CLIENT"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "ERROR_INSUFFICIENT_PERMISSIONS"
                        SpeechRecognizer.ERROR_NETWORK -> "ERROR_NETWORK"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ERROR_NETWORK_TIMEOUT"
                        SpeechRecognizer.ERROR_NO_MATCH -> "ERROR_NO_MATCH"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "ERROR_RECOGNIZER_BUSY"
                        SpeechRecognizer.ERROR_SERVER -> "ERROR_SERVER"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "ERROR_SPEECH_TIMEOUT"
                        else -> "ERROR_CODE_$error"
                    }
                    _voiceError.value = "Device SpeechRecognizer failed ($label). Configure SARVAM_API_KEY for Sarvam STT or type below."
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty().trim()
                    _partialTranscript.value = text
                    if (text.isNotEmpty()) {
                        onFinalResult(text)
                    } else {
                        _voiceError.value = "Device SpeechRecognizer returned an empty transcript."
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) {
                        _partialTranscript.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your scholarship details or ask a question")
            }
            speechRecognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start speech recognizer", e)
            _isListening.value = false
            _voiceError.value = "Unable to start microphone: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    private fun stopSarvamRecordingOnly() {
        // Flipping flag lets the recording coroutine exit, finalize WAV header, and upload to Sarvam STT
        recordingActive.set(false)
    }

    fun stopListening() {
        if (recordingActive.get()) {
            // Stop AudioRecord gracefully so captured audio is sent to Sarvam STT
            stopSarvamRecordingOnly()
            _isListening.value = false
            _rmsLevel.value = 0f
            return
        }
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    private fun buildWavBytes(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val totalAudioLen = pcmData.size
        val totalDataLen = totalAudioLen + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val header = ByteArray(44)

        fun writeIntLE(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = ((value shr 8) and 0xFF).toByte()
            header[offset + 2] = ((value shr 16) and 0xFF).toByte()
            header[offset + 3] = ((value shr 24) and 0xFF).toByte()
        }

        fun writeShortLE(offset: Int, value: Short) {
            header[offset] = (value.toInt() and 0xFF).toByte()
            header[offset + 1] = ((value.toInt() shr 8) and 0xFF).toByte()
        }

        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        writeIntLE(4, totalDataLen)
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        writeIntLE(16, 16) // PCM chunk size
        writeShortLE(20, 1) // AudioFormat = 1 (PCM)
        writeShortLE(22, channels.toShort())
        writeIntLE(24, sampleRate)
        writeIntLE(28, byteRate)
        writeShortLE(32, blockAlign)
        writeShortLE(34, bitsPerSample.toShort())
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        writeIntLE(40, totalAudioLen)

        return header + pcmData
    }

    private fun resolveLanguageCode(languageCode: String): String =
        when (languageCode.lowercase(Locale.ROOT).trim()) {
            "telugu", "te", "te-in" -> "te-IN"
            "hindi", "hi", "hi-in" -> "hi-IN"
            "tamil", "ta", "ta-in" -> "ta-IN"
            "kannada", "kn", "kn-in" -> "kn-IN"
            "marathi", "mr", "mr-in" -> "mr-IN"
            "bengali", "bn", "bn-in" -> "bn-IN"
            else -> "en-IN"
        }

    fun speak(speechText: String, languageCode: String = "English") {
        if (speechText.isBlank() || released) return
        val bcp47 = resolveLanguageCode(languageCode)

        stopSpeaking()
        if (sarvamTts.isConfigured()) {
            activeSpeechJob = voiceScope.launch {
                val played = sarvamTts.synthesizeAndPlay(
                    speechText = speechText,
                    languageCode = bcp47,
                    onStart = { _isSpeaking.value = true },
                    onComplete = { _isSpeaking.value = false }
                )
                if (!played && !released) {
                    speakWithDeviceTts(speechText, bcp47)
                }
            }
            return
        }

        speakWithDeviceTts(speechText, bcp47)
    }

    private fun speakWithDeviceTts(speechText: String, bcp47: String) {
        if (!ttsReady) {
            pendingSpeech = speechText to bcp47
            mainHandler.removeCallbacks(deferredTtsInit)
            initTtsIfNeeded()
            return
        }
        try {
            val locale = Locale.forLanguageTag(bcp47)
            val availability = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                tts?.language = locale
            } else {
                tts?.language = Locale.forLanguageTag("en-IN")
            }
            val cleanText = speechText.replace("*", "").replace("#", "").replace("•", ",")
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak error: ${e.message}")
        }
    }

    fun stopSpeaking() {
        try {
            activeSpeechJob?.cancel()
            activeSpeechJob = null
        } catch (_: Exception) {
        }
        sarvamTts.stop()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        released = true
        pendingSpeech = null
        mainHandler.removeCallbacks(deferredTtsInit)
        recordingActive.set(false)
        try {
            activeRecordJob?.cancel()
            activeRecordJob = null
        } catch (_: Exception) {
        }
        try {
            activeAudioRecord?.release()
            activeAudioRecord = null
        } catch (_: Exception) {
        }
        sarvamStt.cancel()
        stopListening()
        stopSpeaking()
        sarvamTts.release()
        voiceScope.cancel()
        try {
            recognizer?.destroy()
            recognizer = null
        } catch (_: Exception) {
        }
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
            ttsReady = false
        } catch (_: Exception) {
        }
    }
}
