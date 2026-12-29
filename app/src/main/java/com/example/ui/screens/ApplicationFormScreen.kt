package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.VoiceEngine
import com.example.data.Scholarship
import com.example.data.ScholarshipApplication
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplicationFormScreen(
    scholarship: Scholarship?,
    draft: ScholarshipApplication,
    highlightedFields: Set<String>,
    isSaving: Boolean,
    isAiBusy: Boolean,
    voiceEngine: VoiceEngine,
    preferredLanguage: String,
    onUpdateDraft: ((ScholarshipApplication) -> ScholarshipApplication) -> Unit,
    onToggleDocument: (String) -> Unit,
    onVoiceAutoFill: (String) -> Unit,
    onSaveDraft: () -> Unit,
    onSubmitApplication: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isListening by voiceEngine.isListening.collectAsState()
    val partialTranscript by voiceEngine.partialTranscript.collectAsState()

    var quickVoiceText by remember { mutableStateOf("") }
    var attachedDocsCount by remember { mutableStateOf(0) }
    var lastAttachedName by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker for attaching document snapshots locally
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            attachedDocsCount++
            lastAttachedName = uri.lastPathSegment ?: "Document image"
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceEngine.startListening(languageTag = if (preferredLanguage.equals("Telugu", true)) "te-IN" else if (preferredLanguage.equals("Hindi", true)) "hi-IN" else "en-IN") { spoken ->
                onVoiceAutoFill(spoken)
            }
        }
    }

    val requiredDocs = scholarship?.requiredDocuments ?: listOf(
        "Income Certificate",
        "Caste Certificate",
        "Bonafide Certificate",
        "Previous Year Marksheet",
        "Bank Passbook (Aadhaar-seeded)",
        "Student Aadhaar Card"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Application Form", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = draft.scholarshipTitle.ifBlank { "Scholarship Application" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("form_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveDraft,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("save_draft_button")
                    ) {
                        Text("Save Draft")
                    }
                    Button(
                        onClick = onSubmitApplication,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("submit_application_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Submit Application", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Inline Voice Auto-Fill Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Voice Agent Auto-Fill",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Speak your name, income, college, marks & bank IFSC to fill all fields instantly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        if (isListening || partialTranscript.isNotBlank()) {
                            Text(
                                text = if (partialTranscript.isNotBlank()) "Heard: \"$partialTranscript\"" else "Listening...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (isListening) {
                                        voiceEngine.stopListening()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            voiceEngine.startListening(languageTag = "en-IN") { spoken ->
                                                onVoiceAutoFill(spoken)
                                            }
                                        } else {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                enabled = !isAiBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isListening) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("form_voice_mic_button")
                            ) {
                                if (isAiBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    when {
                                        isAiBusy -> "Filling..."
                                        isListening -> "Stop"
                                        else -> "Speak Details"
                                    }
                                )
                            }

                            OutlinedTextField(
                                value = quickVoiceText,
                                onValueChange = { quickVoiceText = it },
                                placeholder = { Text("Or paste/type bio...", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (quickVoiceText.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val txt = quickVoiceText
                                    quickVoiceText = ""
                                    onVoiceAutoFill(txt)
                                },
                                enabled = !isAiBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Auto-Fill From Text")
                            }
                        }

                        if (highlightedFields.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SuccessGreenContainer
                            ) {
                                Text(
                                    text = "Auto-filled by Voice AI: ${highlightedFields.size} field(s) updated",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Section 1: Personal Details
            item {
                FormCard(title = "1. Personal Details") {
                    HighlightedField(
                        value = draft.applicantName,
                        onValueChange = { v -> onUpdateDraft { it.copy(applicantName = v) } },
                        label = "Full Name *",
                        highlighted = "applicantName" in highlightedFields,
                        tag = "form_name_input"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HighlightedField(
                            value = draft.dateOfBirth,
                            onValueChange = { v -> onUpdateDraft { it.copy(dateOfBirth = v) } },
                            label = "DOB (DD-MM-YYYY)",
                            highlighted = "dateOfBirth" in highlightedFields,
                            modifier = Modifier.weight(1f)
                        )
                        HighlightedField(
                            value = draft.gender,
                            onValueChange = { v -> onUpdateDraft { it.copy(gender = v) } },
                            label = "Gender",
                            highlighted = "gender" in highlightedFields,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HighlightedField(
                            value = draft.category,
                            onValueChange = { v -> onUpdateDraft { it.copy(category = v) } },
                            label = "Category",
                            highlighted = "category" in highlightedFields,
                            modifier = Modifier.weight(0.8f)
                        )
                        HighlightedField(
                            value = if (draft.familyIncome > 0) draft.familyIncome.toString() else "",
                            onValueChange = { v ->
                                val num = v.filter { it.isDigit() }.toLongOrNull() ?: 0L
                                onUpdateDraft { it.copy(familyIncome = num) }
                            },
                            label = "Annual Income (₹)",
                            highlighted = "familyIncome" in highlightedFields,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HighlightedField(
                            value = draft.district,
                            onValueChange = { v -> onUpdateDraft { it.copy(district = v) } },
                            label = "District",
                            highlighted = "district" in highlightedFields,
                            modifier = Modifier.weight(1f)
                        )
                        HighlightedField(
                            value = draft.mobile,
                            onValueChange = { v -> onUpdateDraft { it.copy(mobile = v.filter { c -> c.isDigit() }.take(10)) } },
                            label = "Mobile Number",
                            highlighted = "mobile" in highlightedFields,
                            keyboardType = KeyboardType.Phone,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Section 2: Academic Details
            item {
                FormCard(title = "2. Academic Details") {
                    HighlightedField(
                        value = draft.educationLevel,
                        onValueChange = { v -> onUpdateDraft { it.copy(educationLevel = v) } },
                        label = "Education Level",
                        highlighted = "educationLevel" in highlightedFields
                    )
                    HighlightedField(
                        value = draft.institution,
                        onValueChange = { v -> onUpdateDraft { it.copy(institution = v) } },
                        label = "College / School Name",
                        highlighted = "institution" in highlightedFields
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HighlightedField(
                            value = draft.course,
                            onValueChange = { v -> onUpdateDraft { it.copy(course = v) } },
                            label = "Course / Stream",
                            highlighted = "course" in highlightedFields,
                            modifier = Modifier.weight(1.2f)
                        )
                        HighlightedField(
                            value = if (draft.percentage > 0) draft.percentage.toString() else "",
                            onValueChange = { v ->
                                onUpdateDraft { it.copy(percentage = v.toDoubleOrNull() ?: 0.0) }
                            },
                            label = "Marks %",
                            highlighted = "percentage" in highlightedFields,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }
            }

            // Section 3: DBT Bank Details
            item {
                FormCard(title = "3. Bank & Verification (Masked)") {
                    HighlightedField(
                        value = draft.accountHolder,
                        onValueChange = { v -> onUpdateDraft { it.copy(accountHolder = v) } },
                        label = "Account Holder Name",
                        highlighted = "accountHolder" in highlightedFields
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HighlightedField(
                            value = draft.bankName,
                            onValueChange = { v -> onUpdateDraft { it.copy(bankName = v) } },
                            label = "Bank Name",
                            highlighted = "bankName" in highlightedFields,
                            modifier = Modifier.weight(1f)
                        )
                        HighlightedField(
                            value = draft.ifscCode,
                            onValueChange = { v -> onUpdateDraft { it.copy(ifscCode = v.uppercase().take(11)) } },
                            label = "IFSC Code",
                            highlighted = "ifscCode" in highlightedFields,
                            mono = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HighlightedField(
                        value = draft.aadhaarLast4,
                        onValueChange = { v -> onUpdateDraft { it.copy(aadhaarLast4 = v.filter { c -> c.isDigit() }.take(4)) } },
                        label = "Aadhaar Last 4 Digits (privacy-safe reference)",
                        highlighted = "aadhaarLast4" in highlightedFields,
                        keyboardType = KeyboardType.Number,
                        mono = true
                    )
                }
            }

            // Section 4: Document Readiness Checklist + Photo Picker
            item {
                FormCard(title = "4. Documents Checklist (${draft.completedDocuments.size}/${requiredDocs.size})") {
                    requiredDocs.forEach { doc ->
                        val checked = draft.completedDocuments.contains(doc)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleDocument(doc) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = if (checked) "Checked" else "Unchecked",
                                tint = if (checked) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = doc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (checked) SuccessGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (attachedDocsCount == 0) "Attach Document Photo (Optional)"
                            else "$attachedDocsCount Document Photo Selected"
                        )
                    }
                    if (!lastAttachedName.isNullOrBlank()) {
                        Text(
                            text = "Latest verified on device: $lastAttachedName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun HighlightedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    mono: Boolean = false,
    tag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        textStyle = if (mono) MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily)
        else MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = if (highlighted) SuccessGreenContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = if (highlighted) SuccessGreenContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = if (highlighted) SuccessGreen
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
    )
}
