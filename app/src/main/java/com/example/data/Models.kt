package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

val INDIAN_STATES = listOf(
    "All States",
    "Andhra Pradesh",
    "Telangana",
    "Maharashtra",
    "Karnataka",
    "Tamil Nadu",
    "Kerala",
    "Uttar Pradesh",
    "West Bengal",
    "Rajasthan",
    "Gujarat",
    "Bihar",
    "Madhya Pradesh",
    "Odisha",
    "Punjab"
)

val RESERVATION_CATEGORIES = listOf(
    "General", "OBC", "SC", "ST", "EWS", "Minority"
)

val EDUCATION_LEVELS = listOf(
    "Class 9–10",
    "Class 11–12 / Intermediate",
    "Diploma / Polytechnic",
    "Undergraduate",
    "Postgraduate",
    "PhD / Research"
)

val GENDERS = listOf("All", "Male", "Female", "Other")

val ASSISTANT_LANGUAGES = listOf(
    "English", "Telugu", "Hindi", "Tamil", "Kannada", "Marathi", "Bengali"
)

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "All",
    val state: String = "Andhra Pradesh",
    val district: String = "",
    val category: String = "General",
    val familyIncome: Long = 200000L,
    val educationLevel: String = "Undergraduate",
    val institution: String = "",
    val course: String = "",
    val percentage: Double = 75.0,
    val mobile: String = "",
    val bankName: String = "",
    val ifscCode: String = "",
    val accountHolder: String = "",
    val aadhaarLast4: String = "",
    val preferredLanguage: String = "English",
    val voiceAlertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScholarshipApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val scholarshipId: String = "",
    val scholarshipTitle: String = "",
    val state: String = "",
    val awardAmount: String = "",
    val status: String = "DRAFT",
    val referenceCode: String = "",
    val applicantName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val district: String = "",
    val category: String = "",
    val familyIncome: Long = 0L,
    val educationLevel: String = "",
    val institution: String = "",
    val course: String = "",
    val percentage: Double = 0.0,
    val mobile: String = "",
    val bankName: String = "",
    val ifscCode: String = "",
    val accountHolder: String = "",
    val aadhaarLast4: String = "",
    val completedDocuments: List<String> = emptyList(),
    val voiceAutoFilled: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScholarshipAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val scholarshipId: String = "",
    val title: String = "",
    val state: String = "",
    val provider: String = "",
    val awardSummary: String = "",
    val deadline: String = "",
    val requiredDocuments: List<String> = emptyList(),
    val applyWhere: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomScholarship(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val provider: String = "",
    val state: String = "",
    val categoryTags: List<String> = emptyList(),
    val educationLevels: List<String> = emptyList(),
    val maxIncome: Long = 250000L,
    val minPercentage: Double = 50.0,
    val awardAmount: String = "",
    val deadline: String = "",
    val applyUrl: String = "",
    val applySteps: List<String> = emptyList(),
    val requiredDocuments: List<String> = emptyList(),
    val genderRestriction: String = "All",
    val summary: String = "",
    val newlyAdded: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/** Unified domain model used across Discover, Detail, Eligibility, and Application screens. */
data class Scholarship(
    val id: String,
    val title: String,
    val provider: String,
    val state: String,
    val categoryTags: List<String>,
    val educationLevels: List<String>,
    val maxIncome: Long,
    val minPercentage: Double,
    val awardAmount: String,
    val deadline: String,
    val applyUrl: String,
    val applyWhere: String,
    val applySteps: List<String>,
    val requiredDocuments: List<String>,
    val genderRestriction: String = "All",
    val summary: String,
    val isNational: Boolean = false,
    val newlyAdded: Boolean = false
)

enum class EligibilityStatus(val label: String) {
    ELIGIBLE("Eligible"),
    PARTIAL("Check Criteria"),
    NOT_ELIGIBLE("Not Eligible")
}

data class EligibilityResult(
    val status: EligibilityStatus,
    val matchedPoints: List<String>,
    val missingPoints: List<String>,
    val scorePercent: Int
)

data class EligibilitySummary(
    val eligibleMatches: List<Pair<Scholarship, EligibilityResult>>,
    val totalAnnualInr: Long,
    val hasFullTuitionWaiver: Boolean,
    val headlineAmountText: String
)

data class AiTextResponse(
    val displayText: String,
    val speechText: String
)

data class VoiceFormExtraction(
    val displayText: String,
    val speechText: String,
    val detectedLanguage: String? = null,
    val applicantName: String? = null,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val state: String? = null,
    val district: String? = null,
    val category: String? = null,
    val familyIncome: Long? = null,
    val educationLevel: String? = null,
    val institution: String? = null,
    val course: String? = null,
    val percentage: Double? = null,
    val mobile: String? = null,
    val bankName: String? = null,
    val ifscCode: String? = null,
    val accountHolder: String? = null,
    val aadhaarLast4: String? = null,
    val missingFields: List<String> = emptyList(),
    val recommendedDocuments: List<String> = emptyList()
)

data class VoiceChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val filledFieldLabels: List<String> = emptyList(),
    val isError: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
