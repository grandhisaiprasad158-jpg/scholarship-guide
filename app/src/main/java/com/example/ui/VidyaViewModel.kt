package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NotificationHelper
import com.example.core.VoiceEngine
import com.example.data.AiAssistantService
import com.example.data.CustomScholarship
import com.example.data.EligibilityEngine
import com.example.data.EligibilitySummary
import com.example.data.FirestoreRepository
import com.example.data.LanguageDemoPreset
import com.example.data.LanguageDemos
import com.example.data.Scholarship
import com.example.data.ScholarshipAlert
import com.example.data.ScholarshipApplication
import com.example.data.ScholarshipCatalog
import com.example.data.StudentProfile
import com.example.data.UiState
import com.example.data.VoiceChatMessage
import com.example.data.VoiceFormExtraction
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "VidyaViewModel"

class VidyaViewModel(
    private val repository: FirestoreRepository?,
    private val aiService: AiAssistantService,
    val voiceEngine: VoiceEngine,
    private val currentUserId: String,
    private val defaultDisplayName: String,
    val isDemoMode: Boolean = (repository == null)
) : ViewModel() {

    private val initialDemoProfile = StudentProfile(
        id = "demo_profile",
        userId = currentUserId,
        fullName = if (defaultDisplayName.isNotBlank()) defaultDisplayName else "Sai Kumar",
        dateOfBirth = "14-06-2005",
        gender = "Male",
        state = "Andhra Pradesh",
        district = "Guntur",
        category = "OBC",
        familyIncome = 180000L,
        educationLevel = "Undergraduate",
        institution = "JNTU Kakinada",
        course = "B.Tech CSE · 2nd Year",
        percentage = 84.0,
        mobile = "9876543210",
        bankName = "State Bank of India",
        ifscCode = "SBIN0001234",
        accountHolder = "Sai Kumar",
        aadhaarLast4 = "4821",
        preferredLanguage = "Telugu",
        voiceAlertsEnabled = true
    )

    private val _selectedStateFilter = MutableStateFlow("Andhra Pradesh")
    val selectedStateFilter: StateFlow<String> = _selectedStateFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _eligibleOnlyFilter = MutableStateFlow(false)
    val eligibleOnlyFilter: StateFlow<Boolean> = _eligibleOnlyFilter.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("All")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _preferredLanguageOverride = MutableStateFlow(if (isDemoMode) "Telugu" else "English")
    val activeLanguage: StateFlow<String> = _preferredLanguageOverride.asStateFlow()

    // In Demo Mode open directly on the populated Showcase Dashboard (no login or setup wall)
    private val _showVoiceSetup = MutableStateFlow(false)
    val showVoiceSetup: StateFlow<Boolean> = _showVoiceSetup.asStateFlow()

    private val _hasSpokenInSession = MutableStateFlow(isDemoMode)
    val hasSpokenInSession: StateFlow<Boolean> = _hasSpokenInSession.asStateFlow()

    private val initialPreset = LanguageDemos.forLanguage("Telugu")
    private val _lastFilledFields = MutableStateFlow(
        if (isDemoMode) listOf("Name", "State", "District", "Category", "Income", "Course", "Marks %", "Bank")
        else emptyList()
    )
    val lastFilledFields: StateFlow<List<String>> = _lastFilledFields.asStateFlow()

    private val _lastSpokenReply = MutableStateFlow(if (isDemoMode) initialPreset.displayText else "")
    val lastSpokenReply: StateFlow<String> = _lastSpokenReply.asStateFlow()

    // Native-script text sent exclusively to TTS (never displayed on screen)
    private val _lastSpeechText = MutableStateFlow(if (isDemoMode) initialPreset.speechText else "")

    private val _localProfileOverride = MutableStateFlow<StudentProfile?>(if (isDemoMode) initialDemoProfile else null)

    private val _demoApplications = MutableStateFlow(
        if (isDemoMode) listOf(
            ScholarshipApplication(
                id = "demo_app_1",
                userId = currentUserId,
                scholarshipId = "ap_vidya_deevena",
                scholarshipTitle = "Post-Matric Tuition Fee Reimbursement (Vidya Deevena)",
                state = "Andhra Pradesh",
                awardAmount = "100% Tuition Fee Reimbursement",
                status = "SUBMITTED",
                referenceCode = "VS-2026-481209",
                applicantName = "Sai Kumar",
                dateOfBirth = "14-06-2005",
                gender = "Male",
                district = "Guntur",
                category = "OBC",
                familyIncome = 180000L,
                educationLevel = "Undergraduate",
                institution = "JNTU Kakinada",
                course = "B.Tech CSE · 2nd Year",
                percentage = 84.0,
                mobile = "9876543210",
                bankName = "State Bank of India",
                ifscCode = "SBIN0001234",
                accountHolder = "Sai Kumar",
                aadhaarLast4 = "4821",
                completedDocuments = listOf(
                    "Income Certificate (latest Rice Card or MeeSeva)",
                    "Caste Certificate (Integrated)",
                    "Bonafide & Study Certificate",
                    "Previous Year Marks Memo",
                    "Mother's Bank Passbook (NPCI Aadhaar-seeded)",
                    "Student Aadhaar Card"
                ),
                voiceAutoFilled = true,
                notes = "Auto-filled by Voice AI in Telugu"
            ),
            ScholarshipApplication(
                id = "demo_app_2",
                userId = currentUserId,
                scholarshipId = "ap_vasathi_deevena",
                scholarshipTitle = "Hostel & Mess Support (Vasathi Deevena)",
                state = "Andhra Pradesh",
                awardAmount = "₹10,000 – ₹20,000 / year",
                status = "DRAFT",
                referenceCode = "VS-2026-592831",
                applicantName = "Sai Kumar",
                dateOfBirth = "14-06-2005",
                gender = "Male",
                district = "Guntur",
                category = "OBC",
                familyIncome = 180000L,
                educationLevel = "Undergraduate",
                institution = "JNTU Kakinada",
                course = "B.Tech CSE · 2nd Year",
                percentage = 84.0,
                mobile = "9876543210",
                bankName = "State Bank of India",
                ifscCode = "SBIN0001234",
                accountHolder = "Sai Kumar",
                aadhaarLast4 = "4821",
                completedDocuments = listOf(
                    "Income Certificate / Rice Card",
                    "Caste Certificate",
                    "Previous Exam Marks Memo"
                ),
                voiceAutoFilled = true,
                notes = "Upload Hostel Bonafide to submit"
            )
        ) else emptyList()
    )

    private val _demoAlerts = MutableStateFlow(
        if (isDemoMode) listOf(
            ScholarshipAlert(
                id = "demo_alert_1",
                userId = currentUserId,
                scholarshipId = "new_state_stem_2027",
                title = "Chief Minister Digital & AI Innovators Fellowship",
                state = "Andhra Pradesh",
                provider = "State Department of Higher Education",
                awardSummary = "₹36,000 / year + Laptop Grant",
                deadline = "30 Apr 2027",
                requiredDocuments = listOf("Income Certificate (under ₹6L)", "College Bonafide Certificate", "Latest Semester Marksheet (70%+)", "Bank Passbook (DBT Linked)"),
                applyWhere = "State Higher Education Portal & College Nodal Desk",
                read = false
            ),
            ScholarshipAlert(
                id = "demo_alert_2",
                userId = currentUserId,
                scholarshipId = "ap_vidya_deevena",
                title = "Post-Matric Tuition Fee Reimbursement (Vidya Deevena)",
                state = "Andhra Pradesh",
                provider = "AP Social Welfare Department",
                awardSummary = "100% Tuition Fee Reimbursement",
                deadline = "31 Jan 2027",
                requiredDocuments = listOf("Income Certificate", "Caste Certificate", "Bonafide Certificate", "Mother's Bank Passbook"),
                applyWhere = "JnanaBhumi Portal & Village/Ward Secretariat",
                read = false
            )
        ) else emptyList()
    )

    private val _demoCustomScholarships = MutableStateFlow(
        if (isDemoMode) {
            val s = ScholarshipCatalog.incomingNewSchemes.first()
            listOf(
                CustomScholarship(
                    id = s.id,
                    userId = currentUserId,
                    title = s.title,
                    provider = s.provider,
                    state = s.state,
                    categoryTags = s.categoryTags,
                    educationLevels = s.educationLevels,
                    maxIncome = s.maxIncome,
                    minPercentage = s.minPercentage,
                    awardAmount = s.awardAmount,
                    deadline = s.deadline,
                    applyUrl = s.applyUrl,
                    applySteps = s.applySteps,
                    requiredDocuments = s.requiredDocuments,
                    genderRestriction = s.genderRestriction,
                    summary = s.summary,
                    newlyAdded = true
                )
            )
        } else emptyList()
    )

    val profileState: StateFlow<StudentProfile> = combine(
        (repository?.observeProfile() ?: flowOf(null))
            .catch { error ->
                val fsErr = findFirestoreException(error)
                if (fsErr == null && error is CancellationException) throw error
                Log.e(TAG, "Profile stream error", fsErr ?: error)
                emit(null)
            },
        _localProfileOverride
    ) { loaded, localOverride ->
        localOverride ?: loaded ?: initialDemoProfile.copy(
            fullName = defaultDisplayName,
            state = _selectedStateFilter.value,
            preferredLanguage = _preferredLanguageOverride.value
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = if (isDemoMode) initialDemoProfile else StudentProfile(
            userId = currentUserId,
            fullName = defaultDisplayName,
            state = "Andhra Pradesh",
            category = "OBC",
            familyIncome = 200000L,
            educationLevel = "Undergraduate",
            percentage = 78.0,
            preferredLanguage = "English"
        )
    )

    val applicationsState: StateFlow<UiState<List<ScholarshipApplication>>> =
        if (isDemoMode || repository == null) {
            _demoApplications
                .map<List<ScholarshipApplication>, UiState<List<ScholarshipApplication>>> { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(_demoApplications.value)
                )
        } else {
            repository.observeApplications()
                .map<List<ScholarshipApplication>, UiState<List<ScholarshipApplication>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = findFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val root = fsErr ?: error
                    emit(UiState.Error(root.message ?: "Failed to load applications."))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        }

    val alertsState: StateFlow<UiState<List<ScholarshipAlert>>> =
        if (isDemoMode || repository == null) {
            _demoAlerts
                .map<List<ScholarshipAlert>, UiState<List<ScholarshipAlert>>> { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(_demoAlerts.value)
                )
        } else {
            repository.observeAlerts()
                .map<List<ScholarshipAlert>, UiState<List<ScholarshipAlert>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = findFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val root = fsErr ?: error
                    emit(UiState.Error(root.message ?: "Failed to load alerts."))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        }

    private val customScholarshipsFlow: StateFlow<List<CustomScholarship>> =
        if (isDemoMode || repository == null) {
            _demoCustomScholarships
        } else {
            repository.observeCustomScholarships()
                .catch { error ->
                    val fsErr = findFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Custom scholarships stream error", fsErr ?: error)
                    emit(emptyList())
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = emptyList()
                )
        }

    val allScholarships: StateFlow<List<Scholarship>> = customScholarshipsFlow
        .map { customList ->
            val mappedCustom = customList.map { c ->
                Scholarship(
                    id = c.id,
                    title = c.title,
                    provider = c.provider,
                    state = c.state,
                    categoryTags = c.categoryTags.ifEmpty { listOf("General", "OBC", "SC", "ST", "EWS", "Minority") },
                    educationLevels = c.educationLevels.ifEmpty { listOf("Undergraduate") },
                    maxIncome = c.maxIncome,
                    minPercentage = c.minPercentage,
                    awardAmount = c.awardAmount,
                    deadline = c.deadline.ifBlank { "Open" },
                    applyUrl = c.applyUrl.ifBlank { "https://scholarships.gov.in" },
                    applyWhere = c.provider.ifBlank { "Official State Portal" },
                    applySteps = c.applySteps.ifEmpty {
                        listOf(
                            "Verify eligibility and prepare required documents.",
                            "Auto-fill your application draft using Vidya Sahayak Voice AI.",
                            "Submit on the official portal and track status in My Apps."
                        )
                    },
                    requiredDocuments = c.requiredDocuments,
                    genderRestriction = c.genderRestriction.ifBlank { "All" },
                    summary = c.summary.ifBlank { "Newly added state scholarship alert." },
                    isNational = c.state.equals("All States", ignoreCase = true),
                    newlyAdded = c.newlyAdded
                )
            }
            mappedCustom + ScholarshipCatalog.builtInScholarships
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ScholarshipCatalog.builtInScholarships
        )

    val filteredScholarships: StateFlow<List<Pair<Scholarship, com.example.data.EligibilityResult>>> =
        combine(
            allScholarships,
            profileState,
            _selectedStateFilter,
            _searchQuery,
            combine(_eligibleOnlyFilter, _selectedCategoryFilter) { elig, cat -> elig to cat }
        ) { list, profile, stateFilter, query, (eligibleOnly, catFilter) ->
            list.filter { s ->
                val matchesState = stateFilter == "All States" ||
                    s.isNational ||
                    s.state.equals("All States", true) ||
                    s.state.equals(stateFilter, true)
                val matchesCat = catFilter == "All" ||
                    s.categoryTags.any { it.equals(catFilter, true) }
                val matchesQuery = query.isBlank() ||
                    s.title.contains(query, true) ||
                    s.provider.contains(query, true) ||
                    s.state.contains(query, true) ||
                    s.summary.contains(query, true) ||
                    s.requiredDocuments.any { it.contains(query, true) }
                matchesState && matchesCat && matchesQuery
            }.map { s ->
                s to EligibilityEngine.check(s, profile)
            }.filter { (_, result) ->
                !eligibleOnly || result.status == com.example.data.EligibilityStatus.ELIGIBLE
            }.sortedWith(
                compareByDescending<Pair<Scholarship, com.example.data.EligibilityResult>> { it.first.newlyAdded }
                    .thenByDescending { it.second.scorePercent }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val eligibilitySummary: StateFlow<EligibilitySummary> = combine(
        allScholarships,
        profileState
    ) { list, profile ->
        EligibilityEngine.summarize(list, profile)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = EligibilitySummary(
            eligibleMatches = emptyList(),
            totalAnnualInr = 0L,
            hasFullTuitionWaiver = false,
            headlineAmountText = "₹0"
        )
    )

    // Active Application Form state
    private val _activeDraft = MutableStateFlow(ScholarshipApplication(userId = currentUserId))
    val activeDraft: StateFlow<ScholarshipApplication> = _activeDraft.asStateFlow()

    private val _highlightedFields = MutableStateFlow<Set<String>>(emptySet())
    val highlightedFields: StateFlow<Set<String>> = _highlightedFields.asStateFlow()

    private val _formSaving = MutableStateFlow(false)
    val formSaving: StateFlow<Boolean> = _formSaving.asStateFlow()

    // Voice AI conversation state
    private val _voiceMessages = MutableStateFlow(
        listOf(
            VoiceChatMessage(
                id = "welcome",
                isUser = false,
                text = if (isDemoMode) {
                    "Namaste! Live Demo Mode is active — no login needed. Tap any of the 7 language demo buttons (Telugu, Hindi, Tamil, Kannada, Marathi, Bengali, English) to hear Sarvam AI TTS speak in native accent while showing readable text on screen!"
                } else {
                    "Namaste! I am Vidya Sahayak AI. Tap the mic and tell me your name, state, category, family income, course, marks, and bank details — I will auto-fill your scholarship form and tell you what documents to gather."
                }
            )
        )
    )
    val voiceMessages: StateFlow<List<VoiceChatMessage>> = _voiceMessages.asStateFlow()

    private val _isAiBusy = MutableStateFlow(false)
    val isAiBusy: StateFlow<Boolean> = _isAiBusy.asStateFlow()

    private val _aiStatusText = MutableStateFlow("")
    val aiStatusText: StateFlow<String> = _aiStatusText.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var demoSchemeIndex = 0

    fun setStateFilter(state: String) {
        _selectedStateFilter.value = state
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setEligibleOnly(only: Boolean) {
        _eligibleOnlyFilter.value = only
    }

    fun setCategoryFilter(category: String) {
        _selectedCategoryFilter.value = category
    }

    fun setPreferredLanguage(language: String) {
        _preferredLanguageOverride.value = language
        val updated = profileState.value.copy(preferredLanguage = language)
        _localProfileOverride.value = updated
    }

    fun openVoiceSetup() {
        _showVoiceSetup.value = true
    }

    fun dismissVoiceSetup() {
        _showVoiceSetup.value = false
    }

    fun replayLastVoiceReply() {
        val speech = _lastSpeechText.value.ifBlank { _lastSpokenReply.value }
        if (speech.isNotBlank()) {
            voiceEngine.speak(speech, activeLanguage.value)
        }
    }

    /**
     * One-tap multilingual showcase preset:
     * displays Tenglish / romanized [preset.displayText] on screen and sends ONLY
     * native-script [preset.speechText] to Sarvam AI TTS with [preset.bcp47].
     */
    fun playLanguageDemo(preset: LanguageDemoPreset) {
        _preferredLanguageOverride.value = preset.codeName
        _localProfileOverride.value = profileState.value.copy(preferredLanguage = preset.codeName)
        _hasSpokenInSession.value = true
        _lastFilledFields.value = listOf("Name", "State", "Category", "Income", "Course", "Marks %", "Bank")
        _lastSpokenReply.value = preset.displayText
        _lastSpeechText.value = preset.speechText

        _voiceMessages.value = _voiceMessages.value +
            VoiceChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = preset.sampleUtterance
            ) +
            VoiceChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = preset.displayText,
                filledFieldLabels = _lastFilledFields.value
            )

        voiceEngine.speak(preset.speechText, preset.codeName)
    }

    fun startApplicationFor(scholarship: Scholarship) {
        val p = profileState.value
        _highlightedFields.value = emptySet()
        _activeDraft.value = ScholarshipApplication(
            userId = currentUserId,
            scholarshipId = scholarship.id,
            scholarshipTitle = scholarship.title,
            state = scholarship.state,
            awardAmount = scholarship.awardAmount,
            status = "DRAFT",
            applicantName = p.fullName,
            dateOfBirth = p.dateOfBirth,
            gender = if (p.gender == "All") "" else p.gender,
            district = p.district,
            category = p.category,
            familyIncome = p.familyIncome,
            educationLevel = p.educationLevel,
            institution = p.institution,
            course = p.course,
            percentage = p.percentage,
            mobile = p.mobile,
            bankName = p.bankName,
            ifscCode = p.ifscCode,
            accountHolder = p.accountHolder.ifBlank { p.fullName },
            aadhaarLast4 = p.aadhaarLast4,
            completedDocuments = emptyList(),
            voiceAutoFilled = false,
            notes = ""
        )
    }

    fun editExistingApplication(app: ScholarshipApplication) {
        _highlightedFields.value = emptySet()
        _activeDraft.value = app
    }

    fun updateDraft(transform: (ScholarshipApplication) -> ScholarshipApplication) {
        _activeDraft.value = transform(_activeDraft.value)
    }

    fun toggleDraftDocument(documentName: String) {
        val current = _activeDraft.value.completedDocuments.toMutableList()
        if (current.contains(documentName)) {
            current.remove(documentName)
        } else {
            current.add(documentName)
        }
        _activeDraft.value = _activeDraft.value.copy(completedDocuments = current)
    }

    fun saveProfile(profile: StudentProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val updated = profile.copy(userId = currentUserId)
            _localProfileOverride.value = updated
            _preferredLanguageOverride.value = updated.preferredLanguage
            _selectedStateFilter.value = updated.state
            val repo = repository
            if (isDemoMode || repo == null) {
                _snackbarEvents.emit("Demo profile updated! Sign in on Profile tab to sync to cloud.")
                onSuccess()
                return@launch
            }
            val result = repo.saveProfile(updated)
            result.onSuccess {
                _snackbarEvents.emit("Profile saved & eligibility updated.")
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.emit("Could not save profile: ${err.localizedMessage ?: "Try again"}")
            }
        }
    }

    fun saveApplication(submit: Boolean, onDone: (ScholarshipApplication) -> Unit = {}) {
        val draft = _activeDraft.value
        if (draft.applicantName.isBlank()) {
            viewModelScope.launch { _snackbarEvents.emit("Please enter applicant name or use Voice Auto-Fill.") }
            return
        }
        viewModelScope.launch {
            _formSaving.value = true
            val toSave = draft.copy(
                userId = currentUserId,
                status = if (submit) "SUBMITTED" else "DRAFT"
            )
            val repo = repository
            if (isDemoMode || repo == null) {
                val id = toSave.id.ifBlank { "demo_app_${UUID.randomUUID().toString().take(8)}" }
                val refCode = toSave.referenceCode.ifBlank { "VS-2026-${(100000..999999).random()}" }
                val saved = toSave.copy(id = id, referenceCode = refCode)
                _demoApplications.value = listOf(saved) + _demoApplications.value.filterNot { it.id == id }
                _activeDraft.value = saved
                _formSaving.value = false
                _snackbarEvents.emit(
                    if (submit) "Demo submitted! Ref: $refCode"
                    else "Demo draft saved."
                )
                onDone(saved)
                return@launch
            }
            val result = repo.saveApplication(toSave)
            _formSaving.value = false
            result.onSuccess { saved ->
                _activeDraft.value = saved
                _snackbarEvents.emit(
                    if (submit) "Application submitted! Ref: ${saved.referenceCode}"
                    else "Application draft saved."
                )
                onDone(saved)
            }.onFailure { err ->
                _snackbarEvents.emit("Save failed: ${err.localizedMessage ?: "Please check connection."}")
            }
        }
    }

    fun deleteApplication(appId: String) {
        viewModelScope.launch {
            val repo = repository
            if (isDemoMode || repo == null) {
                _demoApplications.value = _demoApplications.value.filterNot { it.id == appId }
                _snackbarEvents.emit("Application removed from demo list.")
                return@launch
            }
            repo.deleteApplication(appId).onSuccess {
                _snackbarEvents.emit("Application deleted.")
            }.onFailure {
                _snackbarEvents.emit("Could not delete application.")
            }
        }
    }

    fun markAlertRead(alertId: String) {
        viewModelScope.launch {
            val repo = repository
            if (isDemoMode || repo == null) {
                _demoAlerts.value = _demoAlerts.value.map {
                    if (it.id == alertId) it.copy(read = true) else it
                }
                return@launch
            }
            repo.markAlertRead(alertId)
        }
    }

    fun processVoiceAutoFill(
        utterance: String,
        targetScholarship: Scholarship?,
        speakReply: Boolean = true,
        alsoSaveToProfile: Boolean = true,
        onFilled: ((List<String>) -> Unit)? = null
    ) {
        val clean = utterance.trim()
        if (clean.isEmpty()) return

        _voiceMessages.value = _voiceMessages.value + VoiceChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean
        )
        viewModelScope.launch {
            _isAiBusy.value = true
            _aiStatusText.value = "Understanding speech & calculating scholarships..."
            try {
                val activeProfile = profileState.value.copy(preferredLanguage = activeLanguage.value)
                val extraction = aiService.extractApplicationDetails(
                    spokenText = clean,
                    currentProfile = activeProfile,
                    scholarship = targetScholarship,
                    allScholarships = allScholarships.value
                )
                val replyLanguage = extraction.detectedLanguage?.takeIf { it.isNotBlank() }
                    ?: activeLanguage.value
                _preferredLanguageOverride.value = replyLanguage

                val filledLabels = applyExtractionToDraftAndProfile(extraction, alsoSaveToProfile, replyLanguage)
                _hasSpokenInSession.value = true
                _lastFilledFields.value = filledLabels
                _lastSpokenReply.value = extraction.displayText
                _lastSpeechText.value = extraction.speechText

                val updatedSummary = EligibilityEngine.summarize(allScholarships.value, profileState.value)
                val messageText = buildString {
                    append(extraction.displayText)
                    if (updatedSummary.eligibleMatches.isNotEmpty()) {
                        append("\nEligible Aid: ${updatedSummary.eligibleMatches.size} scheme(s) · ${updatedSummary.headlineAmountText}")
                    }
                    if (extraction.missingFields.isNotEmpty()) {
                        append("\nStill needed: ${extraction.missingFields.take(4).joinToString(", ")}.")
                    }
                    if (extraction.recommendedDocuments.isNotEmpty()) {
                        append("\nDocuments: ${extraction.recommendedDocuments.take(4).joinToString(", ")}.")
                    }
                }
                _voiceMessages.value = _voiceMessages.value + VoiceChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = messageText,
                    filledFieldLabels = filledLabels
                )
                if (speakReply) {
                    voiceEngine.speak(extraction.speechText, replyLanguage)
                }
                if (filledLabels.isNotEmpty()) {
                    _snackbarEvents.emit("Voice AI filled ${filledLabels.size} field(s) · ${updatedSummary.headlineAmountText}")
                }
                onFilled?.invoke(filledLabels)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice AI extraction timed out", e)
                appendAiError("Voice AI timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI extraction failed", e)
                if (isDemoMode) {
                    val preset = LanguageDemos.forLanguage(activeLanguage.value)
                    _hasSpokenInSession.value = true
                    _lastSpokenReply.value = preset.displayText
                    _lastSpeechText.value = preset.speechText
                    _voiceMessages.value = _voiceMessages.value + VoiceChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = preset.displayText
                    )
                    if (speakReply) {
                        voiceEngine.speak(preset.speechText, preset.codeName)
                    }
                } else {
                    appendAiError(e.localizedMessage ?: "Voice AI could not process your request right now.")
                }
            } finally {
                _isAiBusy.value = false
                _aiStatusText.value = ""
            }
        }
    }

    fun askVoiceAdvisor(question: String, speakReply: Boolean = true) {
        val clean = question.trim()
        if (clean.isEmpty()) return

        _voiceMessages.value = _voiceMessages.value + VoiceChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean
        )
        val replyId = UUID.randomUUID().toString()
        _voiceMessages.value = _voiceMessages.value + VoiceChatMessage(
            id = replyId,
            isUser = false,
            text = "Thinking..."
        )

        viewModelScope.launch {
            _isAiBusy.value = true
            _aiStatusText.value = "Checking scholarships..."
            try {
                val reply = aiService.askAdvisor(
                    question = clean,
                    profile = profileState.value,
                    scholarships = allScholarships.value
                ) { displayText ->
                    _voiceMessages.value = _voiceMessages.value.map { msg ->
                        if (msg.id == replyId) msg.copy(text = displayText) else msg
                    }
                }
                _lastSpeechText.value = reply.speechText
                if (reply.speechText.isNotBlank() && speakReply) {
                    voiceEngine.speak(reply.speechText, profileState.value.preferredLanguage)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Advisor timed out", e)
                updateStreamingError(replyId, "Response timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Advisor failed", e)
                if (isDemoMode) {
                    val preset = LanguageDemos.forLanguage(activeLanguage.value)
                    _lastSpeechText.value = preset.speechText
                    _voiceMessages.value = _voiceMessages.value.map { msg ->
                        if (msg.id == replyId) msg.copy(text = preset.displayText) else msg
                    }
                    if (speakReply) {
                        voiceEngine.speak(preset.speechText, preset.codeName)
                    }
                } else {
                    updateStreamingError(replyId, e.localizedMessage ?: "Could not reach Vidya Sahayak AI.")
                }
            } finally {
                _isAiBusy.value = false
                _aiStatusText.value = ""
            }
        }
    }

    fun announceScholarshipByVoice(scholarship: Scholarship) {
        val replyId = UUID.randomUUID().toString()
        _voiceMessages.value = _voiceMessages.value + VoiceChatMessage(
            id = replyId,
            isUser = false,
            text = "Preparing voice briefing for ${scholarship.title}..."
        )
        viewModelScope.launch {
            _isAiBusy.value = true
            _aiStatusText.value = "Generating voice alert..."
            try {
                val briefing = aiService.generateVoiceBriefing(
                    scholarship = scholarship,
                    profile = profileState.value
                ) { displayText ->
                    _voiceMessages.value = _voiceMessages.value.map { msg ->
                        if (msg.id == replyId) msg.copy(text = displayText) else msg
                    }
                }
                _lastSpeechText.value = briefing.speechText
                if (briefing.speechText.isNotBlank()) {
                    voiceEngine.speak(briefing.speechText, profileState.value.preferredLanguage)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice briefing failed", e)
                val preset = LanguageDemos.forLanguage(activeLanguage.value)
                val displayNotice = "New scholarship: ${scholarship.title} (${scholarship.state}). " +
                    "Award: ${scholarship.awardAmount}. Apply at ${scholarship.applyWhere}. " +
                    "Required documents: ${scholarship.requiredDocuments.joinToString(", ")}."
                val speechToPlay = if (activeLanguage.value.equals("English", true)) displayNotice else preset.speechText
                _lastSpeechText.value = speechToPlay
                _voiceMessages.value = _voiceMessages.value.map { msg ->
                    if (msg.id == replyId) msg.copy(text = displayNotice) else msg
                }
                voiceEngine.speak(speechToPlay, activeLanguage.value)
            } finally {
                _isAiBusy.value = false
                _aiStatusText.value = ""
            }
        }
    }

    fun publishNewSchemeAlert(context: Context) {
        val template = ScholarshipCatalog.incomingNewSchemes[demoSchemeIndex % ScholarshipCatalog.incomingNewSchemes.size]
        demoSchemeIndex++
        val targeted = if (profileState.value.state != "All States" && !template.isNational) {
            template.copy(state = profileState.value.state)
        } else template

        viewModelScope.launch {
            val repo = repository
            val success = if (isDemoMode || repo == null) {
                val alertId = "demo_alert_${UUID.randomUUID().toString().take(8)}"
                _demoCustomScholarships.value = listOf(
                    CustomScholarship(
                        id = targeted.id + "_" + demoSchemeIndex,
                        userId = currentUserId,
                        title = targeted.title,
                        provider = targeted.provider,
                        state = targeted.state,
                        categoryTags = targeted.categoryTags,
                        educationLevels = targeted.educationLevels,
                        maxIncome = targeted.maxIncome,
                        minPercentage = targeted.minPercentage,
                        awardAmount = targeted.awardAmount,
                        deadline = targeted.deadline,
                        applyUrl = targeted.applyUrl,
                        applySteps = targeted.applySteps,
                        requiredDocuments = targeted.requiredDocuments,
                        genderRestriction = targeted.genderRestriction,
                        summary = targeted.summary,
                        newlyAdded = true
                    )
                ) + _demoCustomScholarships.value
                _demoAlerts.value = listOf(
                    ScholarshipAlert(
                        id = alertId,
                        userId = currentUserId,
                        scholarshipId = targeted.id,
                        title = targeted.title,
                        state = targeted.state,
                        provider = targeted.provider,
                        awardSummary = targeted.awardAmount,
                        deadline = targeted.deadline,
                        requiredDocuments = targeted.requiredDocuments,
                        applyWhere = targeted.applyWhere,
                        read = false
                    )
                ) + _demoAlerts.value
                true
            } else {
                val result = repo.addCustomScholarshipAndAlert(targeted)
                result.onFailure { err ->
                    _snackbarEvents.emit("Could not add alert: ${err.localizedMessage ?: "Try again"}")
                }
                result.isSuccess
            }
            if (success) {
                val posted = NotificationHelper.postScholarshipAlert(
                    context = context,
                    notificationId = (System.currentTimeMillis() % 100000).toInt(),
                    title = targeted.title,
                    awardSummary = targeted.awardAmount,
                    state = targeted.state,
                    requiredDocuments = targeted.requiredDocuments
                )
                val notice = if (posted) {
                    "New scholarship alert posted & notification sent!"
                } else {
                    "New scholarship alert added! Enable notifications for push alerts."
                }
                _snackbarEvents.emit(notice)
                if (profileState.value.voiceAlertsEnabled) {
                    val preset = LanguageDemos.forLanguage(activeLanguage.value)
                    val spoken = if (activeLanguage.value.equals("English", true)) {
                        "New scholarship added in ${targeted.state}: ${targeted.title}. " +
                            "Award is ${targeted.awardAmount}. Documents required: " +
                            "${targeted.requiredDocuments.take(4).joinToString(", ")}. Open Alerts to apply."
                    } else preset.speechText
                    voiceEngine.speak(spoken, activeLanguage.value)
                }
            }
        }
    }

    fun addCustomScholarship(
        context: Context,
        title: String,
        provider: String,
        state: String,
        awardAmount: String,
        deadline: String,
        maxIncome: Long,
        minPercentage: Double,
        requiredDocumentsCsv: String,
        applyWhere: String,
        onDone: () -> Unit
    ) {
        if (title.isBlank() || awardAmount.isBlank()) {
            viewModelScope.launch { _snackbarEvents.emit("Please enter scholarship title and award amount.") }
            return
        }
        val docs = requiredDocumentsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("Income Certificate", "Bonafide Certificate", "Previous Marksheet", "Bank Passbook") }

        val scholarship = Scholarship(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            provider = provider.trim().ifBlank { "State Education Department" },
            state = state.ifBlank { profileState.value.state },
            categoryTags = listOf("General", "OBC", "SC", "ST", "EWS", "Minority"),
            educationLevels = listOf("Class 11–12 / Intermediate", "Diploma / Polytechnic", "Undergraduate", "Postgraduate"),
            maxIncome = maxIncome.coerceIn(0L, 100_000_000L),
            minPercentage = minPercentage.coerceIn(0.0, 100.0),
            awardAmount = awardAmount.trim(),
            deadline = deadline.trim().ifBlank { "Open" },
            applyUrl = "https://scholarships.gov.in",
            applyWhere = applyWhere.trim().ifBlank { "Official State Scholarship Portal" },
            applySteps = listOf(
                "Check your eligibility in Vidya Sahayak AI.",
                "Gather all required documents listed below.",
                "Auto-fill your application using Voice AI and submit via the official portal."
            ),
            requiredDocuments = docs,
            summary = "Added to Vidya Sahayak AI scholarship watch with live alerts and voice reminders.",
            isNational = state.equals("All States", ignoreCase = true),
            newlyAdded = true
        )

        viewModelScope.launch {
            val repo = repository
            val success = if (isDemoMode || repo == null) {
                _demoCustomScholarships.value = listOf(
                    CustomScholarship(
                        id = scholarship.id,
                        userId = currentUserId,
                        title = scholarship.title,
                        provider = scholarship.provider,
                        state = scholarship.state,
                        categoryTags = scholarship.categoryTags,
                        educationLevels = scholarship.educationLevels,
                        maxIncome = scholarship.maxIncome,
                        minPercentage = scholarship.minPercentage,
                        awardAmount = scholarship.awardAmount,
                        deadline = scholarship.deadline,
                        applyUrl = scholarship.applyUrl,
                        applySteps = scholarship.applySteps,
                        requiredDocuments = scholarship.requiredDocuments,
                        genderRestriction = scholarship.genderRestriction,
                        summary = scholarship.summary,
                        newlyAdded = true
                    )
                ) + _demoCustomScholarships.value
                _demoAlerts.value = listOf(
                    ScholarshipAlert(
                        id = "demo_alert_${UUID.randomUUID().toString().take(8)}",
                        userId = currentUserId,
                        scholarshipId = scholarship.id,
                        title = scholarship.title,
                        state = scholarship.state,
                        provider = scholarship.provider,
                        awardSummary = scholarship.awardAmount,
                        deadline = scholarship.deadline,
                        requiredDocuments = docs,
                        applyWhere = scholarship.applyWhere,
                        read = false
                    )
                ) + _demoAlerts.value
                true
            } else {
                val res = repo.addCustomScholarshipAndAlert(scholarship)
                res.onFailure { err ->
                    _snackbarEvents.emit("Failed to add scholarship: ${err.localizedMessage ?: "Try again"}")
                }
                res.isSuccess
            }
            if (success) {
                NotificationHelper.postScholarshipAlert(
                    context = context,
                    notificationId = (System.currentTimeMillis() % 100000).toInt(),
                    title = scholarship.title,
                    awardSummary = scholarship.awardAmount,
                    state = scholarship.state,
                    requiredDocuments = scholarship.requiredDocuments
                )
                if (profileState.value.voiceAlertsEnabled) {
                    val preset = LanguageDemos.forLanguage(activeLanguage.value)
                    val spoken = if (activeLanguage.value.equals("English", true)) {
                        "New scholarship added: ${scholarship.title} for ${scholarship.state}. Documents required: ${docs.joinToString(", ")}."
                    } else preset.speechText
                    voiceEngine.speak(spoken, activeLanguage.value)
                }
                _snackbarEvents.emit("Scholarship added with alert & voice update.")
                onDone()
            }
        }
    }

    private suspend fun applyExtractionToDraftAndProfile(
        e: VoiceFormExtraction,
        saveToProfile: Boolean,
        replyLanguage: String
    ): List<String> {
        val filled = mutableListOf<String>()
        val highlighted = mutableSetOf<String>()
        var draft = _activeDraft.value
        var profile = profileState.value.copy(preferredLanguage = replyLanguage)

        e.applicantName?.let {
            draft = draft.copy(applicantName = it)
            profile = profile.copy(fullName = it)
            filled += "Name"; highlighted += "applicantName"
        }
        e.dateOfBirth?.let {
            draft = draft.copy(dateOfBirth = it)
            profile = profile.copy(dateOfBirth = it)
            filled += "DOB"; highlighted += "dateOfBirth"
        }
        e.gender?.let {
            draft = draft.copy(gender = it)
            profile = profile.copy(gender = it)
            filled += "Gender"; highlighted += "gender"
        }
        e.state?.let {
            draft = draft.copy(state = it)
            profile = profile.copy(state = it)
            _selectedStateFilter.value = it
            filled += "State"; highlighted += "state"
        }
        e.district?.let {
            draft = draft.copy(district = it)
            profile = profile.copy(district = it)
            filled += "District"; highlighted += "district"
        }
        e.category?.let {
            draft = draft.copy(category = it)
            profile = profile.copy(category = it)
            filled += "Category"; highlighted += "category"
        }
        e.familyIncome?.let {
            draft = draft.copy(familyIncome = it)
            profile = profile.copy(familyIncome = it)
            filled += "Income"; highlighted += "familyIncome"
        }
        e.educationLevel?.let {
            draft = draft.copy(educationLevel = it)
            profile = profile.copy(educationLevel = it)
            filled += "Education"; highlighted += "educationLevel"
        }
        e.institution?.let {
            draft = draft.copy(institution = it)
            profile = profile.copy(institution = it)
            filled += "Institution"; highlighted += "institution"
        }
        e.course?.let {
            draft = draft.copy(course = it)
            profile = profile.copy(course = it)
            filled += "Course"; highlighted += "course"
        }
        e.percentage?.let {
            draft = draft.copy(percentage = it)
            profile = profile.copy(percentage = it)
            filled += "Marks %"; highlighted += "percentage"
        }
        e.mobile?.let {
            draft = draft.copy(mobile = it)
            profile = profile.copy(mobile = it)
            filled += "Mobile"; highlighted += "mobile"
        }
        e.bankName?.let {
            draft = draft.copy(bankName = it)
            profile = profile.copy(bankName = it)
            filled += "Bank"; highlighted += "bankName"
        }
        e.ifscCode?.let {
            draft = draft.copy(ifscCode = it)
            profile = profile.copy(ifscCode = it)
            filled += "IFSC"; highlighted += "ifscCode"
        }
        e.accountHolder?.let {
            draft = draft.copy(accountHolder = it)
            profile = profile.copy(accountHolder = it)
            filled += "Account Holder"; highlighted += "accountHolder"
        }
        e.aadhaarLast4?.let {
            draft = draft.copy(aadhaarLast4 = it)
            profile = profile.copy(aadhaarLast4 = it)
            filled += "Aadhaar Last 4"; highlighted += "aadhaarLast4"
        }

        if (filled.isNotEmpty()) {
            _activeDraft.value = draft.copy(voiceAutoFilled = true)
            _highlightedFields.value = _highlightedFields.value + highlighted
            _localProfileOverride.value = profile
            if (saveToProfile && !isDemoMode) {
                repository?.saveProfile(profile.copy(userId = currentUserId))
            }
        }
        return filled
    }

    private fun appendAiError(message: String) {
        _voiceMessages.value = _voiceMessages.value + VoiceChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = message,
            isError = true
        )
    }

    private fun updateStreamingError(messageId: String, message: String) {
        _voiceMessages.value = _voiceMessages.value.map { msg ->
            if (msg.id == messageId) msg.copy(text = message, isError = true) else msg
        }
    }

    private fun findFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    override fun onCleared() {
        voiceEngine.release()
        super.onCleared()
    }
}
