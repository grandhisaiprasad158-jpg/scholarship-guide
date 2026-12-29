package com.example.core

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "SarvamSttClient"
private const val SARVAM_STT_ENDPOINT = "https://api.sarvam.ai/speech-to-text"
private const val SARVAM_STT_MODEL = "saaras:v4"
private const val PLACEHOLDER_KEY = "MY_SARVAM_API_KEY"

sealed interface SarvamSttResult {
    data class Success(val transcript: String, val languageCode: String?) : SarvamSttResult
    data class Failure(val errorMessage: String) : SarvamSttResult
}

/**
 * REST client for Sarvam AI Speech-to-Text (`https://api.sarvam.ai/speech-to-text`).
 * Sends multipart/form-data containing a 16kHz mono PCM WAV file (`audio/wav`),
 * `model=saaras:v4`, and BCP-47 `language_code` (e.g. "te-IN").
 */
class SarvamSttClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeCall: Call? = null

    fun isConfigured(): Boolean {
        val key = BuildConfig.SARVAM_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    suspend fun transcribeWav(
        wavBytes: ByteArray,
        languageCode: String
    ): SarvamSttResult {
        val apiKey = BuildConfig.SARVAM_API_KEY.trim()
        if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
            return SarvamSttResult.Failure("SARVAM_API_KEY is missing or still set to placeholder.")
        }
        if (wavBytes.size <= 44) {
            return SarvamSttResult.Failure("Recorded audio is empty (${wavBytes.size} bytes).")
        }

        val multipartBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", SARVAM_STT_MODEL)
            .addFormDataPart(
                "file",
                "recording.wav",
                wavBytes.toRequestBody("audio/wav".toMediaType())
            )

        val cleanLang = languageCode.trim()
        if (cleanLang.isNotEmpty()) {
            multipartBuilder.addFormDataPart("language_code", cleanLang)
        }

        val request = Request.Builder()
            .url(SARVAM_STT_ENDPOINT)
            .addHeader("api-subscription-key", apiKey)
            .post(multipartBuilder.build())
            .build()

        return try {
            withContext(Dispatchers.IO) {
                val call = client.newCall(request)
                activeCall = call
                try {
                    call.execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            val parsedErr = extractApiError(bodyStr)
                            val msg = "Sarvam STT HTTP ${response.code}: $parsedErr"
                            Log.e(TAG, "$msg | raw=${bodyStr.take(400)}")
                            return@withContext SarvamSttResult.Failure(msg)
                        }
                        if (bodyStr.isBlank()) {
                            return@withContext SarvamSttResult.Failure("Sarvam STT returned an empty response body.")
                        }
                        val json = JSONObject(bodyStr)
                        val transcript = json.optString("transcript").trim()
                        val detectedLang = json.optString("language_code")
                            .trim()
                            .takeIf { it.isNotEmpty() && it != "null" }
                        if (transcript.isEmpty()) {
                            SarvamSttResult.Failure(
                                "Sarvam STT returned empty transcript (lang=${detectedLang ?: cleanLang}). Speak clearly near the mic and retry."
                            )
                        } else {
                            SarvamSttResult.Success(transcript = transcript, languageCode = detectedLang)
                        }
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
            val detail = "${e.javaClass.simpleName}: ${e.message ?: "network/request error"}"
            Log.e(TAG, "Sarvam STT request exception: $detail", e)
            SarvamSttResult.Failure("Sarvam STT failed — $detail")
        }
    }

    fun cancel() {
        try {
            activeCall?.cancel()
            activeCall = null
        } catch (_: Exception) {
        }
    }

    private fun extractApiError(bodyStr: String): String {
        val trimmed = bodyStr.trim()
        if (trimmed.isEmpty()) return "No error details returned by server."
        return try {
            val json = JSONObject(trimmed)
            val errObj = json.optJSONObject("error")
            if (errObj != null) {
                val code = errObj.optString("code").takeIf { it.isNotBlank() }
                val message = errObj.optString("message").takeIf { it.isNotBlank() }
                listOfNotNull(code, message).joinToString(" — ").ifBlank { trimmed.take(220) }
            } else {
                json.optString("message").takeIf { it.isNotBlank() }
                    ?: json.optString("detail").takeIf { it.isNotBlank() }
                    ?: trimmed.take(220)
            }
        } catch (_: Exception) {
            trimmed.take(220)
        }
    }
}
