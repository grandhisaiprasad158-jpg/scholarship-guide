package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiAssistantService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiAssistantService {

    private val textResponseSchema = Schema.obj(
        properties = mapOf(
            "displayText" to Schema.string(
                description = "Friendly response shown on screen. For Telugu/Tenglish, write in Tenglish (Roman Telugu using English letters). For other languages, write clearly in the user's chosen language."
            ),
            "speechText" to Schema.string(
                description = "Exact same response content written strictly in native script for Sarvam TTS pronunciation: Telugu script (తెలుగు) for Telugu/Tenglish, Devanagari for Hindi/Marathi, Tamil script for Tamil, Kannada script for Kannada, Bengali script for Bengali, English for English. No markdown, asterisks, or bullet symbols."
            )
        )
    )

    private val formExtractionSchema = Schema.obj(
        properties = mapOf(
            "displayText" to Schema.string(
                description = "Warm, concise on-screen response (3-5 sentences). For Telugu/Tenglish, write in Tenglish (Roman Telugu using English letters). Confirm extracted details, eligible scholarships, estimated annual money, and key required documents."
            ),
            "speechText" to Schema.string(
                description = "The exact same content as displayText written strictly in native script for Sarvam TTS: Telugu script (తెలుగు) when the language is Telugu/Tenglish, or the corresponding native script for Hindi/Tamil/Kannada/Marathi/Bengali (English for English). Plain natural spoken sentences with NO markdown, asterisks, or bullets."
            ),
            "detectedLanguage" to Schema.string(
                description = "Language used for the response. One of: English, Telugu, Hindi, Tamil, Kannada, Marathi, Bengali",
                nullable = true
            ),
            "applicantName" to Schema.string(description = "Student full name", nullable = true),
            "dateOfBirth" to Schema.string(description = "Date of birth as DD-MM-YYYY", nullable = true),
            "gender" to Schema.string(description = "One of Male, Female, Other", nullable = true),
            "state" to Schema.string(description = "Indian state name in English (e.g. Andhra Pradesh, Telangana)", nullable = true),
            "district" to Schema.string(description = "District name", nullable = true),
            "category" to Schema.string(description = "One of General, OBC, SC, ST, EWS, Minority", nullable = true),
            "familyIncome" to Schema.integer(description = "Annual family income in INR integer (e.g. 180000 for 1.8 lakh)", nullable = true),
            "educationLevel" to Schema.string(
                description = "Best match from: Class 9–10, Class 11–12 / Intermediate, Diploma / Polytechnic, Undergraduate, Postgraduate, PhD / Research",
                nullable = true
            ),
            "institution" to Schema.string(description = "School or college name", nullable = true),
            "course" to Schema.string(description = "Course, branch, or class stream", nullable = true),
            "percentage" to Schema.double(description = "Latest academic percentage 0-100", nullable = true),
            "mobile" to Schema.string(description = "10-digit mobile number", nullable = true),
            "bankName" to Schema.string(description = "Bank name", nullable = true),
            "ifscCode" to Schema.string(description = "Bank IFSC code uppercase", nullable = true),
            "accountHolder" to Schema.string(description = "Bank account holder name", nullable = true),
            "aadhaarLast4" to Schema.string(description = "Last 4 digits ONLY of Aadhaar number", nullable = true),
            "missingFields" to Schema.array(
                items = Schema.string(),
                description = "Names of important application fields still missing"
            ),
            "recommendedDocuments" to Schema.array(
                items = Schema.string(),
                description = "List of key documents the student should keep ready"
            )
        ),
        optionalProperties = listOf(
            "detectedLanguage", "applicantName", "dateOfBirth", "gender", "state", "district", "category",
            "familyIncome", "educationLevel", "institution", "course", "percentage",
            "mobile", "bankName", "ifscCode", "accountHolder", "aadhaarLast4"
        )
    )

    private fun formExtractionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = formExtractionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun structuredChatConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = textResponseSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryFormModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = formExtractionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackFormModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = formExtractionConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredChatConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredChatConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun extractApplicationDetails(
        spokenText: String,
        currentProfile: StudentProfile,
        scholarship: Scholarship?,
        allScholarships: List<Scholarship> = emptyList()
    ): VoiceFormExtraction {
        val scholarshipContext = if (scholarship != null) {
            "Target scholarship: ${scholarship.title} (${scholarship.state}), Award: ${scholarship.awardAmount}, " +
                "Max Income: ₹${scholarship.maxIncome}, Min %: ${scholarship.minPercentage}, " +
                "Required docs: ${scholarship.requiredDocuments.joinToString(", ")}."
        } else {
            val catalogPreview = allScholarships.take(10).joinToString("\n") { s ->
                "- ${s.title} (${s.state}): ${s.awardAmount}, maxIncome=₹${s.maxIncome}, minPct=${s.minPercentage}%, categories=${s.categoryTags.joinToString("/")}, levels=${s.educationLevels.joinToString("/")}, gender=${s.genderRestriction}"
            }
            "Student is speaking their details to auto-fill profile & applications AND learn which scholarships they qualify for and how much total money they can receive.\nCatalog:\n$catalogPreview"
        }

        val prompt = """
            You are Vidya Sahayak AI, an intelligent multilingual Indian state scholarship voice agent.
            LANGUAGE & DUAL-TEXT RULE (CRITICAL):
            - Detect the language the student spoke or requested (English, Telugu, Hindi, Tamil, Kannada, Marathi, or Bengali). Understand Tenglish (Telugu written in English letters) and Hinglish naturally.
            - If the student asks to speak in a specific language (e.g. "Telugu lo cheppu", "Hindi mein bolo"), reply in THAT language. Otherwise reply in ${currentProfile.preferredLanguage}.
            - Return TWO separate text fields:
              1. displayText: Shown on screen. When the language is Telugu/Tenglish, write displayText in natural Tenglish (Roman Telugu using English letters). For other languages, write clearly in that language.
              2. speechText: Sent ONLY to Sarvam TTS. Must contain the EXACT SAME meaning/content as displayText written STRICTLY in native script:
                 - For Telugu/Tenglish: write speechText in pure Telugu script (తెలుగు), never Roman/English letters, so Sarvam TTS with language_code "te-IN" speaks with an authentic Telugu accent.
                 - For Hindi/Marathi: Devanagari script. For Tamil: Tamil script. For Kannada: Kannada script. For Bengali: Bengali script. For English: English.
            - Set detectedLanguage to the exact language name used (English, Telugu, Hindi, Tamil, Kannada, Marathi, or Bengali).
            - Use warm, clear spoken sentences with NO markdown, asterisks, or bullet symbols in either field.

            EXTRACTION RULE:
            - Extract ONLY fields explicitly mentioned by the student. Always normalize state, category, gender, and educationLevel to English canonical values in the JSON fields.
            - Convert Indian spoken amounts like "2 lakh", "1.8 lakh", "1.5 lakshalu", "80 thousand", "oka laksha" into INR integer.
            - Never invent fake bank numbers or Aadhaar digits (only last 4 digits for Aadhaar).
            - In both displayText and speechText, briefly confirm the filled details, tell the student which scholarships from the catalog match their new details, estimate how much money per year they can receive, and mention 3 key documents to keep ready.

            $scholarshipContext
            Student message: "$spokenText"
        """.trimIndent()

        val rawJson = runWithFallback(primaryFormModel, fallbackFormModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }

        val json = JSONObject(rawJson)
        fun optCleanString(key: String): String? {
            if (!json.has(key) || json.isNull(key)) return null
            return json.optString(key).trim().takeIf { it.isNotEmpty() && it != "null" }
        }

        val income = if (json.has("familyIncome") && !json.isNull("familyIncome")) {
            json.optLong("familyIncome").takeIf { it in 0L..100_000_000L }
        } else null

        val percentage = if (json.has("percentage") && !json.isNull("percentage")) {
            json.optDouble("percentage").takeIf { !it.isNaN() && it in 0.0..100.0 }
        } else null

        val missingArr = json.optJSONArray("missingFields")
        val missingList = buildList {
            if (missingArr != null) {
                for (i in 0 until missingArr.length()) {
                    missingArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }

        val docsArr = json.optJSONArray("recommendedDocuments")
        val docsList = buildList {
            if (docsArr != null) {
                for (i in 0 until docsArr.length()) {
                    docsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }

        val parsedDisplayText = optCleanString("displayText") ?: "I updated the form details you mentioned."
        val parsedSpeechText = optCleanString("speechText") ?: parsedDisplayText

        return VoiceFormExtraction(
            displayText = parsedDisplayText,
            speechText = parsedSpeechText,
            detectedLanguage = optCleanString("detectedLanguage"),
            applicantName = optCleanString("applicantName"),
            dateOfBirth = optCleanString("dateOfBirth"),
            gender = optCleanString("gender"),
            state = optCleanString("state"),
            district = optCleanString("district"),
            category = optCleanString("category"),
            familyIncome = income,
            educationLevel = optCleanString("educationLevel"),
            institution = optCleanString("institution"),
            course = optCleanString("course"),
            percentage = percentage,
            mobile = optCleanString("mobile")?.filter { it.isDigit() }?.take(10),
            bankName = optCleanString("bankName"),
            ifscCode = optCleanString("ifscCode")?.uppercase(),
            accountHolder = optCleanString("accountHolder"),
            aadhaarLast4 = optCleanString("aadhaarLast4")?.filter { it.isDigit() }?.takeLast(4),
            missingFields = missingList,
            recommendedDocuments = docsList
        )
    }

    private fun parseTextResponse(rawJson: String): AiTextResponse {
        val json = JSONObject(rawJson)
        val display = json.optString("displayText").trim().takeIf { it.isNotEmpty() && it != "null" }
            ?: throw IllegalStateException("AI returned an empty displayText response.")
        val speech = json.optString("speechText").trim().takeIf { it.isNotEmpty() && it != "null" }
            ?: display
        return AiTextResponse(displayText = display, speechText = speech)
    }

    suspend fun generateVoiceBriefing(
        scholarship: Scholarship,
        profile: StudentProfile,
        onStreamChunk: (String) -> Unit
    ): AiTextResponse {
        val prompt = """
            You are Vidya Sahayak AI, a warm voice assistant for Indian students.
            Respond in ${profile.preferredLanguage}. Use plain spoken sentences with NO markdown, asterisks, or bullet symbols.
            Return JSON with TWO fields:
            1. displayText: Shown on screen. If language is Telugu, write in Tenglish (Roman Telugu using English letters). Otherwise write clearly in ${profile.preferredLanguage}.
            2. speechText: Exact same 4-sentence briefing written strictly in native script for Sarvam TTS (Telugu script తెలుగు for Telugu, Devanagari for Hindi/Marathi, Tamil script for Tamil, Kannada script for Kannada, Bengali script for Bengali, English for English).

            Give a crisp 4-sentence voice alert announcing this scholarship:
            Title: ${scholarship.title}
            State: ${scholarship.state}
            Award: ${scholarship.awardAmount}
            Deadline: ${scholarship.deadline}
            Where to apply: ${scholarship.applyWhere}
            Required documents: ${scholarship.requiredDocuments.joinToString(", ")}.
            Student profile: ${profile.educationLevel}, ${profile.category}, income ₹${profile.familyIncome}, ${profile.percentage}% marks.
            Tell the student briefly whether they look eligible, what documents to collect first, and where to apply.
        """.trimIndent()

        val rawJson = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        val response = parseTextResponse(rawJson)
        onStreamChunk(response.displayText)
        return response
    }

    suspend fun askAdvisor(
        question: String,
        profile: StudentProfile,
        scholarships: List<Scholarship>,
        onStreamChunk: (String) -> Unit
    ): AiTextResponse {
        val topSchemes = scholarships.take(8).joinToString("\n") {
            "- ${it.title} (${it.state}): ${it.awardAmount}, max income ₹${it.maxIncome}, min ${it.minPercentage}%, docs: ${it.requiredDocuments.take(4).joinToString(", ")}, apply: ${it.applyWhere}"
        }
        val prompt = """
            You are Vidya Sahayak AI, a trusted Indian state scholarship advisor voice agent.
            Respond in ${profile.preferredLanguage} using clear, short spoken sentences with no markdown or asterisks.
            Return JSON with TWO fields:
            1. displayText: Shown on screen. If language is Telugu, write in Tenglish (Roman Telugu using English letters). Otherwise write clearly in ${profile.preferredLanguage}.
            2. speechText: Exact same content written strictly in native script for Sarvam TTS (Telugu script తెలుగు for Telugu, Devanagari for Hindi/Marathi, Tamil script for Tamil, Kannada script for Kannada, Bengali script for Bengali, English for English).

            Student Profile: State=${profile.state}, Category=${profile.category}, Income=₹${profile.familyIncome}, Education=${profile.educationLevel}, Marks=${profile.percentage}%, Gender=${profile.gender}.
            Available Scholarships:
            $topSchemes

            Student asks: "$question"
            Answer directly about eligibility, exact required documents, and where/how to apply.
        """.trimIndent()

        val rawJson = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        val response = parseTextResponse(rawJson)
        onStreamChunk(response.displayText)
        return response
    }
}
