package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

private const val TAG = "SarvamTtsClient"
private const val SARVAM_TTS_ENDPOINT = "https://api.sarvam.ai/text-to-speech"
private const val SARVAM_MODEL = "bulbul:v3"
private const val SARVAM_SPEAKER = "kavitha"
private const val PLACEHOLDER_KEY = "MY_SARVAM_API_KEY"
private const val MAX_SARVAM_CHARS = 2400

class SarvamTtsClient(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var activeCall: Call? = null

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    private var activeAudioFile: File? = null

    fun isConfigured(): Boolean {
        val key = BuildConfig.SARVAM_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    private fun speakerForLanguage(languageCode: String): String =
        when (languageCode.lowercase().trim()) {
            "te-in" -> "kavitha"
            "hi-in" -> "ritu"
            "ta-in" -> "kavitha"
            "kn-in" -> "kavitha"
            "mr-in" -> "ritu"
            "bn-in" -> "ritu"
            "en-in" -> "shubh"
            else -> SARVAM_SPEAKER
        }

    /**
     * Synthesizes [speechText] via Sarvam AI TTS using [languageCode] (e.g. "te-IN")
     * and plays the returned audio via MediaPlayer.
     *
     * Returns true if playback started successfully, false if unconfigured or failed
     * so callers can fall back to on-device TextToSpeech.
     */
    suspend fun synthesizeAndPlay(
        speechText: String,
        languageCode: String,
        onStart: () -> Unit,
        onComplete: () -> Unit
    ): Boolean {
        val apiKey = BuildConfig.SARVAM_API_KEY.trim()
        if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
            Log.w(TAG, "SARVAM_API_KEY is not configured; falling back to device TTS.")
            return false
        }

        val cleanedText = speechText
            .replace("*", "")
            .replace("#", "")
            .replace("•", ",")
            .trim()
            .take(MAX_SARVAM_CHARS)
        if (cleanedText.isEmpty()) return false

        stop()

        val payload = JSONObject().apply {
            put("text", cleanedText)
            put("language_code", languageCode)
            put("model", SARVAM_MODEL)
            put("speaker", speakerForLanguage(languageCode))
            put("pace", 1.0)
        }

        val audioBytes = try {
            withContext(Dispatchers.IO) {
                val request = Request.Builder()
                    .url(SARVAM_TTS_ENDPOINT)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("api-subscription-key", apiKey)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                val call = client.newCall(request)
                activeCall = call
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            Log.w(TAG, "Sarvam TTS HTTP ${response.code}: ${response.body?.string()?.take(200)}")
                            return@withContext null
                        }
                        val bodyStr = response.body?.string().orEmpty()
                        if (bodyStr.isBlank()) return@withContext null
                        val json = JSONObject(bodyStr)
                        val audios = json.optJSONArray("audios") ?: return@withContext null
                        val base64Audio = audios.optString(0).orEmpty()
                        if (base64Audio.isBlank()) return@withContext null
                        Base64.decode(base64Audio, Base64.DEFAULT)
                    }
                } finally {
                    if (activeCall === call) {
                        activeCall = null
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sarvam TTS request failed: ${e.message}")
            return false
        } ?: return false

        return try {
            val tempFile = withContext(Dispatchers.IO) {
                File.createTempFile("sarvam_tts_", ".wav", context.cacheDir).apply {
                    writeBytes(audioBytes)
                }
            }
            activeAudioFile = tempFile

            withContext(Dispatchers.Main) {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .build()
                    )
                    setDataSource(tempFile.absolutePath)
                    setOnPreparedListener { mp ->
                        onStart()
                        mp.start()
                    }
                    setOnCompletionListener {
                        cleanupPlayer()
                        onComplete()
                    }
                    setOnErrorListener { _, what, extra ->
                        Log.w(TAG, "MediaPlayer error what=$what extra=$extra")
                        cleanupPlayer()
                        onComplete()
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = player
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play Sarvam audio: ${e.message}")
            cleanupPlayer()
            false
        }
    }

    fun stop() {
        try {
            activeCall?.cancel()
            activeCall = null
        } catch (_: Exception) {
        }
        cleanupPlayer()
    }

    fun release() {
        stop()
    }

    private fun cleanupPlayer() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        try {
            activeAudioFile?.delete()
        } catch (_: Exception) {
        } finally {
            activeAudioFile = null
        }
    }
}
