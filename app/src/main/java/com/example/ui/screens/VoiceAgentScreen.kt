package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.VoiceEngine
import com.example.data.ASSISTANT_LANGUAGES
import com.example.data.EligibilitySummary
import com.example.data.LanguageDemoPreset
import com.example.data.LanguageDemos
import com.example.data.StudentProfile
import com.example.data.VoiceChatMessage
import com.example.ui.components.PulsingVoiceOrb
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAgentScreen(
    profile: StudentProfile,
    activeLanguage: String,
    eligibilitySummary: EligibilitySummary,
    messages: List<VoiceChatMessage>,
    isAiBusy: Boolean,
    aiStatusText: String,
    voiceEngine: VoiceEngine,
    onLanguageSelected: (String) -> Unit,
    onAutoFillSubmit: (String) -> Unit,
    onAskAdvisorSubmit: (String) -> Unit,
    onPlayLanguageDemo: (LanguageDemoPreset) -> Unit,
    onOpenFullStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isListening by voiceEngine.isListening.collectAsState()
    val isSpeaking by voiceEngine.isSpeaking.collectAsState()
    val rmsLevel by voiceEngine.rmsLevel.collectAsState()
    val partialTranscript by voiceEngine.partialTranscript.collectAsState()
    val voiceError by voiceEngine.voiceError.collectAsState()

    var mode by remember { mutableStateOf("AUTOFILL") } // AUTOFILL | ADVISOR
    var typedInput by remember { mutableStateOf("") }
    var speakReplies by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    val submitText: (String) -> Unit = { text ->
        if (text.isNotBlank() && !isAiBusy) {
            if (mode == "AUTOFILL") onAutoFillSubmit(text) else onAskAdvisorSubmit(text)
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceEngine.startListening(languageTag = languageToTag(activeLanguage)) { spoken ->
                submitText(spoken)
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val avatarPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_voice_assistant_1798540893785)
    } else null

    val headerBgPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_bg_voice_stage_1798554354951)
    } else null
    val headerBgRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_bg_voice_stage_1798554354951)
            .allowHardware(false)
            .crossfade(false)
            .build()
    }
    val avatarRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_voice_assistant_1798540893785)
            .allowHardware(false)
            .crossfade(false)
            .build()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Rich Voice Stage Header Card with background artwork
        Surface(
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = headerBgRequest,
                    contentDescription = null,
                    placeholder = headerBgPreview,
                    error = headerBgPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF042220).copy(alpha = 0.82f),
                                    Color(0xFF062C29).copy(alpha = 0.65f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        AsyncImage(
                            model = avatarRequest,
                            contentDescription = "Vidya Sahayak Voice AI emblem",
                            placeholder = avatarPreview,
                            error = avatarPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                        )
                        Column {
                            Text(
                                "Voice AI Assistant",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = (if (voiceEngine.isSarvamConfigured) "Sarvam AI · " else "Device TTS · ") +
                                    "$activeLanguage · ${eligibilitySummary.headlineAmountText}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color(0xFFFBBF24),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    AssistChip(
                        onClick = onOpenFullStage,
                        label = { Text("Full Stage", style = MaterialTheme.typography.labelSmall, color = Color.White) },
                        leadingIcon = {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                        }
                    )
                    IconButton(
                        onClick = {
                            if (isSpeaking) voiceEngine.stopSpeaking()
                            speakReplies = !speakReplies
                        },
                        modifier = Modifier.testTag("voice_mute_toggle")
                    ) {
                        Icon(
                            imageVector = if (speakReplies) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = if (speakReplies) "Mute spoken replies" else "Enable spoken replies",
                            tint = if (speakReplies) Color(0xFF5EEAD4) else Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // All 7 Indian languages — tap to switch AND play native-script Sarvam TTS demo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LanguageDemos.all.forEach { preset ->
                FilterChip(
                    selected = preset.codeName.equals(activeLanguage, true),
                    onClick = {
                        onLanguageSelected(preset.codeName)
                        onPlayLanguageDemo(preset)
                    },
                    label = { Text("${preset.nativeLabel} · Play", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Mode Chips: Auto-Fill Form vs Ask Advisor
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == "AUTOFILL",
                onClick = { mode = "AUTOFILL" },
                label = { Text("Auto-Fill Form") },
                leadingIcon = {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("mode_autofill_chip")
            )
            FilterChip(
                selected = mode == "ADVISOR",
                onClick = { mode = "ADVISOR" },
                label = { Text("Ask Advisor") },
                leadingIcon = {
                    Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("mode_advisor_chip")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Conversation List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.isUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 18.dp
                        ),
                        color = when {
                            msg.isError -> MaterialTheme.colorScheme.errorContainer
                            msg.isUser -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = if (!msg.isUser && !msg.isError) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        } else null,
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    msg.isError -> MaterialTheme.colorScheme.error
                                    msg.isUser -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (msg.filledFieldLabels.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    msg.filledFieldLabels.forEach { field ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = SuccessGreenContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = field,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SuccessGreen,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isListening || partialTranscript.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (partialTranscript.isNotBlank()) "Listening: \"$partialTranscript\""
                            else "Listening... speak clearly now",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (isAiBusy && aiStatusText.isNotBlank()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = aiStatusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!voiceError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Text(
                    text = voiceError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Quick spoken/tap suggestions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val suggestions = if (mode == "AUTOFILL") {
                listOf(
                    "My name is Ravi Kumar, OBC, Andhra Pradesh, Guntur, B.Tech 2nd year at JNTU, 84%, income 1.8 lakh, SBI IFSC SBIN0001234",
                    "I am Priya Sharma, Female, General, Maharashtra, Pune, Diploma, 79%, income 3 lakh, mobile 9876543210"
                )
            } else {
                listOf(
                    "Which scholarships am I eligible for right now?",
                    "What documents do I need to apply?"
                )
            }
            suggestions.forEach { sample ->
                AssistChip(
                    onClick = { submitText(sample) },
                    label = {
                        Text(
                            text = if (sample.length > 34) sample.take(32) + "…" else sample,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bottom Controls: Voice Orb + Text input fallback
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                            voiceEngine.startListening(languageTag = languageToTag(activeLanguage)) { spoken ->
                                submitText(spoken)
                            }
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                modifier = Modifier
                    .size(88.dp)
                    .testTag("voice_orb_button")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = typedInput,
                    onValueChange = { typedInput = it },
                    placeholder = {
                        Text(
                            if (mode == "AUTOFILL") "Or type details to auto-fill..."
                            else "Ask about scholarships or documents..."
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_text_input")
                )
                IconButton(
                    onClick = {
                        val text = typedInput.trim()
                        if (text.isNotEmpty()) {
                            typedInput = ""
                            submitText(text)
                        }
                    },
                    enabled = typedInput.isNotBlank() && !isAiBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (typedInput.isNotBlank() && !isAiBusy) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .testTag("voice_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = if (typedInput.isNotBlank() && !isAiBusy) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun languageToTag(language: String): String = when (language.lowercase()) {
    "hindi" -> "hi-IN"
    "telugu" -> "te-IN"
    "tamil" -> "ta-IN"
    "kannada" -> "kn-IN"
    "marathi" -> "mr-IN"
    "bengali" -> "bn-IN"
    else -> "en-IN"
}
