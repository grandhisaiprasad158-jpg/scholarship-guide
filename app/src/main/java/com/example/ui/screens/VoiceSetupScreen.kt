package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.VoiceEngine
import com.example.data.EligibilitySummary
import com.example.data.LanguageDemoPreset
import com.example.data.LanguageDemos
import com.example.data.Scholarship
import com.example.data.StudentProfile
import com.example.ui.components.PulsingVoiceOrb
import com.example.ui.theme.JetBrainsMonoFontFamily

private data class LanguageOption(val codeName: String, val nativeLabel: String, val bcp47: String)

private val VOICE_LANGUAGE_OPTIONS = listOf(
    LanguageOption("English", "English", "en-IN"),
    LanguageOption("Telugu", "తెలుగు", "te-IN"),
    LanguageOption("Hindi", "हिंदी", "hi-IN"),
    LanguageOption("Tamil", "தமிழ்", "ta-IN"),
    LanguageOption("Kannada", "ಕನ್ನಡ", "kn-IN"),
    LanguageOption("Marathi", "मराठी", "mr-IN"),
    LanguageOption("Bengali", "বাংলা", "bn-IN")
)

private val GOLD_ACCENT = Color(0xFFFBBF24)
private val AQUA_ACCENT = Color(0xFF5EEAD4)
private val DEEP_EMERALD = Color(0xFF062C29)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceSetupScreen(
    profile: StudentProfile,
    activeLanguage: String,
    eligibilitySummary: EligibilitySummary,
    hasSpokenInSession: Boolean,
    lastFilledFields: List<String>,
    lastSpokenReply: String,
    isAiBusy: Boolean,
    aiStatusText: String,
    voiceEngine: VoiceEngine,
    onLanguageSelected: (String) -> Unit,
    onVoiceInputSubmitted: (String) -> Unit,
    onReplayVoice: () -> Unit,
    onPlayLanguageDemo: (LanguageDemoPreset) -> Unit,
    onApplyScholarship: (Scholarship) -> Unit,
    onContinueToApp: () -> Unit
) {
    val context = LocalContext.current
    BackHandler { onContinueToApp() }
    val isListening by voiceEngine.isListening.collectAsState()
    val rmsLevel by voiceEngine.rmsLevel.collectAsState()
    val partialTranscript by voiceEngine.partialTranscript.collectAsState()
    val voiceError by voiceEngine.voiceError.collectAsState()

    var manualInput by remember { mutableStateOf("") }
    val selectedLangOption = VOICE_LANGUAGE_OPTIONS.firstOrNull {
        it.codeName.equals(activeLanguage, ignoreCase = true)
    } ?: VOICE_LANGUAGE_OPTIONS.first()

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceEngine.startListening(languageTag = selectedLangOption.bcp47) { spoken ->
                onVoiceInputSubmitted(spoken)
            }
        }
    }

    val stagePreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_bg_voice_stage_1798554354951)
    } else null

    val stageRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_bg_voice_stage_1798554354951)
            .allowHardware(false)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DEEP_EMERALD)
    ) {
        // Dramatic full-bleed emerald + gold concentric soundwave stage background
        AsyncImage(
            model = stageRequest,
            contentDescription = null,
            placeholder = stagePreview,
            error = stagePreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF042220).copy(alpha = 0.55f),
                            Color(0xFF042220).copy(alpha = 0.35f),
                            Color(0xFF042220).copy(alpha = 0.85f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with step badge + skip/dashboard button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AQUA_ACCENT.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AQUA_ACCENT,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (voiceEngine.isSarvamConfigured) "Sarvam AI · ${selectedLangOption.bcp47}"
                            else "Device TTS · ${selectedLangOption.bcp47}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                TextButton(
                    onClick = onContinueToApp,
                    modifier = Modifier.testTag("voice_setup_skip_button")
                ) {
                    Text(
                        text = if (hasSpokenInSession) "Dashboard →" else "Skip",
                        color = AQUA_ACCENT,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Language Selector Row ("vallu adigina language lo adi matladali")
            Text(
                text = "Choose your voice language",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VOICE_LANGUAGE_OPTIONS.forEach { lang ->
                    val selected = lang.codeName.equals(activeLanguage, true)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) GOLD_ACCENT else Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) GOLD_ACCENT else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onLanguageSelected(lang.codeName) }
                            .testTag("setup_lang_${lang.codeName.lowercase()}")
                    ) {
                        Text(
                            text = lang.nativeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) DEEP_EMERALD else Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Title & Prompt
            Text(
                text = if (hasSpokenInSession) "Here's what you qualify for"
                else "Tap the mic & tell me about yourself",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Say your name, state, category, income, course & marks. I will auto-fill your details and tell you exact scholarships & money in $activeLanguage.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.80f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Centerpiece Glowing Pulsing Voice Orb seated inside the rings
            PulsingVoiceOrb(
                isListening = isListening,
                isBusy = isAiBusy,
                rmsLevel = rmsLevel,
                onClick = {
                    voiceEngine.clearError()
                    if (isListening) {
                        voiceEngine.stopListening()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            voiceEngine.startListening(languageTag = selectedLangOption.bcp47) { spoken ->
                                onVoiceInputSubmitted(spoken)
                            }
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                modifier = Modifier
                    .size(132.dp)
                    .testTag("setup_voice_orb")
            )

            Text(
                text = when {
                    isAiBusy -> aiStatusText.ifBlank { "Analyzing & calculating eligible money..." }
                    isListening -> if (partialTranscript.isNotBlank()) "\"$partialTranscript\"" else "Listening in ${selectedLangOption.nativeLabel}... speak now"
                    else -> "Tap mic to start speaking"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (isListening || isAiBusy) GOLD_ACCENT else Color.White.copy(alpha = 0.90f),
                textAlign = TextAlign.Center
            )

            if (!voiceError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF7F1D1D).copy(alpha = 0.85f)
                ) {
                    Text(
                        text = voiceError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick 7-Language Sarvam AI TTS Demo Chips (instant native-script playback!)
            Text(
                text = "Tap any language for instant Sarvam AI voice demo:",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LanguageDemos.all.forEach { preset ->
                    DemoSpeechChip(
                        label = "${preset.nativeLabel} Demo",
                        onClick = { onPlayLanguageDemo(preset) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Manual fallback input box
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = { manualInput = it },
                    placeholder = {
                        Text(
                            "Or type your details in any language...",
                            color = Color.White.copy(alpha = 0.55f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.White.copy(alpha = 0.12f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                        focusedBorderColor = GOLD_ACCENT,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val txt = manualInput.trim()
                        if (txt.isNotEmpty() && !isAiBusy) {
                            manualInput = ""
                            onVoiceInputSubmitted(txt)
                        }
                    },
                    enabled = manualInput.isNotBlank() && !isAiBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (manualInput.isNotBlank() && !isAiBusy) GOLD_ACCENT else Color.White.copy(alpha = 0.18f))
                ) {
                    if (isAiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DEEP_EMERALD, strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send details",
                            tint = DEEP_EMERALD
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Animated Results Card: Eligible Money + Auto-Filled Profile + Spoken Reply + Apply Now!
            AnimatedVisibility(
                visible = hasSpokenInSession || lastFilledFields.isNotEmpty(),
                enter = fadeIn() + slideInVertically { it / 3 }
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFFAF6EE).copy(alpha = 0.97f),
                    border = BorderStroke(1.5.dp, GOLD_ACCENT.copy(alpha = 0.65f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Total Scholarship Money Banner
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = DEEP_EMERALD,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = GOLD_ACCENT,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${eligibilitySummary.eligibleMatches.size} ELIGIBLE SCHOLARSHIPS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AQUA_ACCENT,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = eligibilitySummary.headlineAmountText,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = GOLD_ACCENT,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Estimated annual support based on your spoken details",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.80f)
                                )
                            }
                        }

                        // Auto-Filled Fields Badges
                        if (lastFilledFields.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Auto-filled from your voice (${lastFilledFields.size} fields)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DEEP_EMERALD
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    lastFilledFields.forEach { field ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFFDCFCE7)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color(0xFF15803D),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = field,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF15803D),
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Spoken Reply + Replay button
                        if (lastSpokenReply.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFEEE8DC),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = lastSpokenReply,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF1A1C19),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onReplayVoice,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.VolumeUp,
                                            contentDescription = "Replay voice reply",
                                            tint = DEEP_EMERALD
                                        )
                                    }
                                }
                            }
                        }

                        // Top eligible scholarship rows with direct Apply trigger
                        if (eligibilitySummary.eligibleMatches.isNotEmpty()) {
                            Text(
                                text = "Top Matches — Tap to Auto-Fill & Apply",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF1A1C19)
                            )
                            eligibilitySummary.eligibleMatches.take(3).forEach { (sch, _) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFE9E3D8)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onApplyScholarship(sch) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = sch.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color(0xFF1A1C19),
                                                maxLines = 1
                                            )
                                            Text(
                                                text = sch.awardAmount,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = Color(0xFF0B4F4A)
                                            )
                                        }
                                        Icon(
                                            Icons.Rounded.KeyboardArrowRight,
                                            contentDescription = "Apply now",
                                            tint = Color(0xFF0B4F4A)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReplayVoice,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hear Again")
                            }
                            Button(
                                onClick = onContinueToApp,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DEEP_EMERALD),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("setup_explore_button")
                            ) {
                                Text("Explore All Schemes")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DemoSpeechChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, GOLD_ACCENT.copy(alpha = 0.55f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = GOLD_ACCENT,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
