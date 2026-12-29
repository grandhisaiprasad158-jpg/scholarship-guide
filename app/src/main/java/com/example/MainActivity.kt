package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.core.NotificationHelper
import com.example.core.VoiceEngine
import com.example.core.configureAppCheck
import com.example.data.AiAssistantService
import com.example.data.EligibilityEngine
import com.example.data.FirestoreRepository
import com.example.data.Scholarship
import com.example.data.UiState
import com.example.ui.VidyaViewModel
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.components.AmbientScholarBackground
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ApplicationFormScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.MyApplicationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ScholarshipDetailScreen
import com.example.ui.screens.VoiceAgentScreen
import com.example.ui.screens.VoiceSetupScreen
import com.example.ui.theme.VidyaSahayakTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DISCOVER("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    VOICE("Voice AI", Icons.Rounded.Mic, Icons.Outlined.Mic, "nav_voice"),
    APPS("My Apps", Icons.Rounded.Description, Icons.Outlined.Description, "nav_apps"),
    ALERTS("Alerts", Icons.Rounded.Notifications, Icons.Outlined.Notifications, "nav_alerts"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        val initialTab = if (intent?.getStringExtra("open_tab") == "alerts") AppTab.ALERTS else AppTab.DISCOVER

        setContent {
            VidyaSahayakTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    VidyaSahayakRoot(initialTab = initialTab)
                }
            }
        }

        // Create notification channel off the main thread so the first frame renders without IPC delay
        lifecycleScope.launch(Dispatchers.IO) {
            NotificationHelper.ensureChannel(applicationContext)
        }
    }
}

@Composable
private fun VidyaSahayakRoot(initialTab: AppTab) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val sessionKey = user?.uid ?: "demo_showcase"
    key(sessionKey) {
        AuthenticatedVidyaApp(
            userId = user?.uid ?: "demo_student",
            displayName = user?.displayName.orEmpty(),
            userEmail = user?.email.orEmpty(),
            isDemoMode = (user == null),
            initialTab = initialTab,
            onAuthStateUpdated = { currentUser = Firebase.auth.currentUser }
        )
    }
}

@Composable
private fun AuthenticatedVidyaApp(
    userId: String,
    displayName: String,
    userEmail: String,
    isDemoMode: Boolean,
    initialTab: AppTab,
    onAuthStateUpdated: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: VidyaViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                VidyaViewModel(
                    repository = if (isDemoMode) null else FirestoreRepository(context.applicationContext),
                    aiService = AiAssistantService(),
                    voiceEngine = VoiceEngine(context.applicationContext),
                    currentUserId = userId,
                    defaultDisplayName = displayName,
                    isDemoMode = isDemoMode
                )
            }
        }
    )

    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val activeLanguage by viewModel.activeLanguage.collectAsStateWithLifecycle()
    val showVoiceSetup by viewModel.showVoiceSetup.collectAsStateWithLifecycle()
    val hasSpokenInSession by viewModel.hasSpokenInSession.collectAsStateWithLifecycle()
    val lastFilledFields by viewModel.lastFilledFields.collectAsStateWithLifecycle()
    val lastSpokenReply by viewModel.lastSpokenReply.collectAsStateWithLifecycle()
    val eligibilitySummary by viewModel.eligibilitySummary.collectAsStateWithLifecycle()
    val selectedState by viewModel.selectedStateFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val eligibleOnly by viewModel.eligibleOnlyFilter.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val filteredScholarships by viewModel.filteredScholarships.collectAsStateWithLifecycle()
    val allScholarships by viewModel.allScholarships.collectAsStateWithLifecycle()
    val applicationsState by viewModel.applicationsState.collectAsStateWithLifecycle()
    val alertsState by viewModel.alertsState.collectAsStateWithLifecycle()
    val activeDraft by viewModel.activeDraft.collectAsStateWithLifecycle()
    val highlightedFields by viewModel.highlightedFields.collectAsStateWithLifecycle()
    val formSaving by viewModel.formSaving.collectAsStateWithLifecycle()
    val voiceMessages by viewModel.voiceMessages.collectAsStateWithLifecycle()
    val isAiBusy by viewModel.isAiBusy.collectAsStateWithLifecycle()
    val aiStatusText by viewModel.aiStatusText.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(initialTab) }
    var selectedScholarshipForDetail by remember { mutableStateOf<Scholarship?>(null) }
    var showApplicationForm by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val unreadAlertsCount = when (val s = alertsState) {
        is UiState.Success -> s.data.count { !it.read }
        else -> 0
    }

    // Secondary full-screen flows with BackHandler support
    if (showApplicationForm) {
        val targetScholarship = selectedScholarshipForDetail
            ?: allScholarships.firstOrNull { it.id == activeDraft.scholarshipId }
        ApplicationFormScreen(
            scholarship = targetScholarship,
            draft = activeDraft,
            highlightedFields = highlightedFields,
            isSaving = formSaving,
            isAiBusy = isAiBusy,
            voiceEngine = viewModel.voiceEngine,
            preferredLanguage = activeLanguage,
            onUpdateDraft = viewModel::updateDraft,
            onToggleDocument = viewModel::toggleDraftDocument,
            onVoiceAutoFill = { utterance ->
                viewModel.processVoiceAutoFill(
                    utterance = utterance,
                    targetScholarship = targetScholarship,
                    speakReply = true,
                    alsoSaveToProfile = true
                )
            },
            onSaveDraft = { viewModel.saveApplication(submit = false) },
            onSubmitApplication = {
                viewModel.saveApplication(submit = true) {
                    showApplicationForm = false
                    selectedScholarshipForDetail = null
                    currentTab = AppTab.APPS
                }
            },
            onBack = { showApplicationForm = false }
        )
        return
    }

    val detailScholarship = selectedScholarshipForDetail
    if (detailScholarship != null) {
        val eligibility = remember(detailScholarship, profile) {
            EligibilityEngine.check(detailScholarship, profile)
        }
        ScholarshipDetailScreen(
            scholarship = detailScholarship,
            eligibility = eligibility,
            onBack = { selectedScholarshipForDetail = null },
            onStartApplication = {
                viewModel.startApplicationFor(detailScholarship)
                showApplicationForm = true
            },
            onSpeakBriefing = {
                viewModel.announceScholarshipByVoice(detailScholarship)
                selectedScholarshipForDetail = null
                currentTab = AppTab.VOICE
            }
        )
        return
    }

    // Show the dramatic post-login Voice Setup Stage right after login!
    if (showVoiceSetup && !showApplicationForm && selectedScholarshipForDetail == null) {
        VoiceSetupScreen(
            profile = profile,
            activeLanguage = activeLanguage,
            eligibilitySummary = eligibilitySummary,
            hasSpokenInSession = hasSpokenInSession,
            lastFilledFields = lastFilledFields,
            lastSpokenReply = lastSpokenReply,
            isAiBusy = isAiBusy,
            aiStatusText = aiStatusText,
            voiceEngine = viewModel.voiceEngine,
            onLanguageSelected = viewModel::setPreferredLanguage,
            onVoiceInputSubmitted = { text ->
                viewModel.processVoiceAutoFill(
                    utterance = text,
                    targetScholarship = null,
                    speakReply = true,
                    alsoSaveToProfile = true
                )
            },
            onReplayVoice = viewModel::replayLastVoiceReply,
            onPlayLanguageDemo = viewModel::playLanguageDemo,
            onApplyScholarship = { sch ->
                viewModel.dismissVoiceSetup()
                viewModel.startApplicationFor(sch)
                selectedScholarshipForDetail = sch
                showApplicationForm = true
            },
            onContinueToApp = { viewModel.dismissVoiceSetup() }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        AmbientScholarBackground {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == AppTab.ALERTS && unreadAlertsCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadAlertsCount.toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == AppTab.ALERTS && unreadAlertsCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadAlertsCount.toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                when (currentTab) {
                    AppTab.DISCOVER -> DiscoverScreen(
                        profile = profile,
                        selectedState = selectedState,
                        searchQuery = searchQuery,
                        eligibleOnly = eligibleOnly,
                        selectedCategory = selectedCategory,
                        scholarships = filteredScholarships,
                        eligibilitySummary = eligibilitySummary,
                        unreadAlertsCount = unreadAlertsCount,
                        isDemoMode = isDemoMode,
                        onStateChange = viewModel::setStateFilter,
                        onSearchChange = viewModel::setSearchQuery,
                        onEligibleOnlyChange = viewModel::setEligibleOnly,
                        onCategoryChange = viewModel::setCategoryFilter,
                        onScholarshipClick = { s -> selectedScholarshipForDetail = s },
                        onOpenVoiceAgent = { viewModel.openVoiceSetup() },
                        onOpenAlerts = { currentTab = AppTab.ALERTS },
                        onOpenProfile = { currentTab = AppTab.PROFILE },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.VOICE -> VoiceAgentScreen(
                        profile = profile,
                        activeLanguage = activeLanguage,
                        eligibilitySummary = eligibilitySummary,
                        messages = voiceMessages,
                        isAiBusy = isAiBusy,
                        aiStatusText = aiStatusText,
                        voiceEngine = viewModel.voiceEngine,
                        onLanguageSelected = viewModel::setPreferredLanguage,
                        onAutoFillSubmit = { text ->
                            viewModel.processVoiceAutoFill(
                                utterance = text,
                                targetScholarship = null,
                                speakReply = true,
                                alsoSaveToProfile = true
                            )
                        },
                        onAskAdvisorSubmit = { text ->
                            viewModel.askVoiceAdvisor(question = text, speakReply = true)
                        },
                        onPlayLanguageDemo = viewModel::playLanguageDemo,
                        onOpenFullStage = { viewModel.openVoiceSetup() },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.APPS -> MyApplicationsScreen(
                        applicationsState = applicationsState,
                        onEditApplication = { app ->
                            viewModel.editExistingApplication(app)
                            showApplicationForm = true
                        },
                        onDeleteApplication = viewModel::deleteApplication,
                        onExploreScholarships = { currentTab = AppTab.DISCOVER },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.ALERTS -> AlertsScreen(
                        alertsState = alertsState,
                        allScholarships = allScholarships,
                        defaultState = selectedState,
                        onCheckNewAlert = { viewModel.publishNewSchemeAlert(context) },
                        onAddCustomScholarship = { title, provider, state, award, deadline, maxIncome, minPct, docs, applyWhere, onDone ->
                            viewModel.addCustomScholarship(
                                context = context,
                                title = title,
                                provider = provider,
                                state = state,
                                awardAmount = award,
                                deadline = deadline,
                                maxIncome = maxIncome,
                                minPercentage = minPct,
                                requiredDocumentsCsv = docs,
                                applyWhere = applyWhere,
                                onDone = onDone
                            )
                        },
                        onReadAlertAloud = { alert ->
                            val matched = allScholarships.firstOrNull {
                                it.id == alert.scholarshipId || it.title.equals(alert.title, true)
                            } ?: Scholarship(
                                id = alert.scholarshipId,
                                title = alert.title,
                                provider = alert.provider,
                                state = alert.state,
                                categoryTags = listOf("All"),
                                educationLevels = listOf("Undergraduate"),
                                maxIncome = 500000L,
                                minPercentage = 50.0,
                                awardAmount = alert.awardSummary,
                                deadline = alert.deadline,
                                applyUrl = "https://scholarships.gov.in",
                                applyWhere = alert.applyWhere,
                                applySteps = emptyList(),
                                requiredDocuments = alert.requiredDocuments,
                                summary = alert.title,
                                newlyAdded = true
                            )
                            viewModel.announceScholarshipByVoice(matched)
                            currentTab = AppTab.VOICE
                        },
                        onMarkRead = viewModel::markAlertRead,
                        onApplyFromAlert = { scholarship ->
                            selectedScholarshipForDetail = scholarship
                        },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.PROFILE -> ProfileScreen(
                        profile = profile,
                        userEmail = userEmail,
                        isDemoMode = isDemoMode,
                        onSaveProfile = { updated -> viewModel.saveProfile(updated) },
                        onSignIn = {
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = onAuthStateUpdated,
                                onAuthError = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                scope = scope
                            )
                        },
                        onSignOut = {
                            signOutUser(credentialManager, scope, onSignOutComplete = onAuthStateUpdated)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        }
    }
}
