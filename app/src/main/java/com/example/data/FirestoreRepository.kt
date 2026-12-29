package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to save and sync your scholarship records.")
    }

    fun observeProfile(): Flow<StudentProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(StudentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = findFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeApplications(): Flow<List<ScholarshipApplication>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/applications"
        emitAll(
            db.collection("users").document(uid).collection("applications")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ScholarshipApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = findFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAlerts(): Flow<List<ScholarshipAlert>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/alerts"
        emitAll(
            db.collection("users").document(uid).collection("alerts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ScholarshipAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = findFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomScholarships(): Flow<List<CustomScholarship>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/customScholarships"
        emitAll(
            db.collection("users").document(uid).collection("customScholarships")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CustomScholarship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = findFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(profile: StudentProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()

            val base = mutableMapOf<String, Any>(
                "fullName" to profile.fullName.trim().take(120),
                "dateOfBirth" to profile.dateOfBirth.trim().take(40),
                "gender" to profile.gender.trim().ifBlank { "All" }.take(40),
                "state" to profile.state.trim().ifBlank { "Andhra Pradesh" }.take(80),
                "district" to profile.district.trim().take(80),
                "category" to profile.category.trim().ifBlank { "General" }.take(40),
                "familyIncome" to profile.familyIncome.coerceIn(0L, 100_000_000L),
                "educationLevel" to profile.educationLevel.trim().ifBlank { "Undergraduate" }.take(80),
                "institution" to profile.institution.trim().take(180),
                "course" to profile.course.trim().take(120),
                "percentage" to profile.percentage.coerceIn(0.0, 100.0),
                "mobile" to profile.mobile.trim().take(20),
                "bankName" to profile.bankName.trim().take(120),
                "ifscCode" to profile.ifscCode.trim().uppercase().take(20),
                "accountHolder" to profile.accountHolder.trim().take(120),
                "aadhaarLast4" to profile.aadhaarLast4.filter { it.isDigit() }.takeLast(4),
                "preferredLanguage" to profile.preferredLanguage.trim().ifBlank { "English" }.take(40),
                "voiceAlertsEnabled" to profile.voiceAlertsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existing.exists()) {
                docRef.update(base).await()
            } else {
                base["userId"] = uid
                base["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(base).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveApplication(app: ScholarshipApplication): Result<ScholarshipApplication> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/applications"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("applications")
            val isUpdate = app.id.isNotBlank() && app.id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))
            val docRef = if (isUpdate) col.document(app.id) else col.document()
            docPath = docRef.path

            val safeStatus = if (app.status in listOf("DRAFT", "SUBMITTED", "UNDER_REVIEW")) app.status else "DRAFT"
            val refCode = app.referenceCode.ifBlank {
                "VS-2026-${abs(docRef.id.hashCode()).toString().take(6).padStart(6, '0')}"
            }

            val payload = mutableMapOf<String, Any>(
                "scholarshipTitle" to app.scholarshipTitle.trim().take(200),
                "state" to app.state.trim().ifBlank { "All States" }.take(80),
                "awardAmount" to app.awardAmount.trim().take(120),
                "status" to safeStatus,
                "referenceCode" to refCode.take(60),
                "applicantName" to app.applicantName.trim().take(120),
                "dateOfBirth" to app.dateOfBirth.trim().take(40),
                "gender" to app.gender.trim().take(40),
                "district" to app.district.trim().take(80),
                "category" to app.category.trim().take(40),
                "familyIncome" to app.familyIncome.coerceIn(0L, 100_000_000L),
                "educationLevel" to app.educationLevel.trim().take(80),
                "institution" to app.institution.trim().take(180),
                "course" to app.course.trim().take(120),
                "percentage" to app.percentage.coerceIn(0.0, 100.0),
                "mobile" to app.mobile.trim().take(20),
                "bankName" to app.bankName.trim().take(120),
                "ifscCode" to app.ifscCode.trim().uppercase().take(20),
                "accountHolder" to app.accountHolder.trim().take(120),
                "aadhaarLast4" to app.aadhaarLast4.filter { it.isDigit() }.takeLast(4),
                "completedDocuments" to app.completedDocuments.map { it.take(120) }.take(30),
                "voiceAutoFilled" to app.voiceAutoFilled,
                "notes" to app.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isUpdate) {
                val existing = docRef.get().await()
                if (existing.exists()) {
                    docRef.update(payload).await()
                } else {
                    payload["userId"] = uid
                    payload["scholarshipId"] = app.scholarshipId.take(128)
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(payload).await()
                }
            } else {
                payload["userId"] = uid
                payload["scholarshipId"] = app.scholarshipId.take(128)
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }

            Result.success(app.copy(id = docRef.id, userId = uid, referenceCode = refCode, status = safeStatus))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteApplication(applicationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/applications/$applicationId"
        return try {
            val uid = requireUserId()
            require(applicationId.isNotBlank()) { "Application ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("applications").document(applicationId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCustomScholarshipAndAlert(scholarship: Scholarship): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/customScholarships"
        return try {
            val uid = requireUserId()
            val schRef = db.collection("users").document(uid).collection("customScholarships").document()
            val alertRef = db.collection("users").document(uid).collection("alerts").document()
            docPath = schRef.path

            val schPayload = mapOf(
                "userId" to uid,
                "title" to scholarship.title.trim().take(200),
                "provider" to scholarship.provider.trim().take(160),
                "state" to scholarship.state.trim().ifBlank { "All States" }.take(80),
                "categoryTags" to scholarship.categoryTags.take(15),
                "educationLevels" to scholarship.educationLevels.take(15),
                "maxIncome" to scholarship.maxIncome.coerceIn(0L, 100_000_000L),
                "minPercentage" to scholarship.minPercentage.coerceIn(0.0, 100.0),
                "awardAmount" to scholarship.awardAmount.trim().take(120),
                "deadline" to scholarship.deadline.trim().take(80),
                "applyUrl" to scholarship.applyUrl.trim().take(300),
                "applySteps" to scholarship.applySteps.take(10),
                "requiredDocuments" to scholarship.requiredDocuments.take(20),
                "genderRestriction" to scholarship.genderRestriction.trim().ifBlank { "All" }.take(40),
                "summary" to scholarship.summary.trim().take(1000),
                "newlyAdded" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val alertPayload = mapOf(
                "userId" to uid,
                "scholarshipId" to schRef.id,
                "title" to scholarship.title.trim().take(200),
                "state" to scholarship.state.trim().ifBlank { "All States" }.take(80),
                "provider" to scholarship.provider.trim().take(160),
                "awardSummary" to scholarship.awardAmount.trim().take(200),
                "deadline" to scholarship.deadline.trim().take(80),
                "requiredDocuments" to scholarship.requiredDocuments.take(20),
                "applyWhere" to scholarship.applyWhere.trim().take(240),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(schRef, schPayload)
            batch.set(alertRef, alertPayload)
            batch.commit().await()
            Result.success(schRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAlertRead(alertId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alerts/$alertId"
        return try {
            val uid = requireUserId()
            require(alertId.isNotBlank()) { "Alert ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun findFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
