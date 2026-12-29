package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ASSISTANT_LANGUAGES
import com.example.data.EDUCATION_LEVELS
import com.example.data.GENDERS
import com.example.data.INDIAN_STATES
import com.example.data.RESERVATION_CATEGORIES
import com.example.data.StudentProfile
import com.example.ui.components.SectionHeader

@Composable
fun ProfileScreen(
    profile: StudentProfile,
    userEmail: String,
    onSaveProfile: (StudentProfile) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    isDemoMode: Boolean = false,
    onSignIn: () -> Unit = {}
) {
    var fullName by remember { mutableStateOf(profile.fullName) }
    var dateOfBirth by remember { mutableStateOf(profile.dateOfBirth) }
    var gender by remember { mutableStateOf(profile.gender) }
    var state by remember { mutableStateOf(profile.state) }
    var district by remember { mutableStateOf(profile.district) }
    var category by remember { mutableStateOf(profile.category) }
    var familyIncome by remember { mutableStateOf(profile.familyIncome.toString()) }
    var educationLevel by remember { mutableStateOf(profile.educationLevel) }
    var institution by remember { mutableStateOf(profile.institution) }
    var course by remember { mutableStateOf(profile.course) }
    var percentage by remember { mutableStateOf(profile.percentage.toString()) }
    var mobile by remember { mutableStateOf(profile.mobile) }
    var bankName by remember { mutableStateOf(profile.bankName) }
    var ifscCode by remember { mutableStateOf(profile.ifscCode) }
    var accountHolder by remember { mutableStateOf(profile.accountHolder) }
    var aadhaarLast4 by remember { mutableStateOf(profile.aadhaarLast4) }
    var preferredLanguage by remember { mutableStateOf(profile.preferredLanguage) }
    var voiceAlertsEnabled by remember { mutableStateOf(profile.voiceAlertsEnabled) }

    LaunchedEffect(profile.updatedAt, profile.fullName, profile.state) {
        fullName = profile.fullName
        dateOfBirth = profile.dateOfBirth
        gender = profile.gender
        state = profile.state
        district = profile.district
        category = profile.category
        familyIncome = profile.familyIncome.toString()
        educationLevel = profile.educationLevel
        institution = profile.institution
        course = profile.course
        percentage = profile.percentage.toString()
        mobile = profile.mobile
        bankName = profile.bankName
        ifscCode = profile.ifscCode
        accountHolder = profile.accountHolder
        aadhaarLast4 = profile.aadhaarLast4
        preferredLanguage = profile.preferredLanguage
        voiceAlertsEnabled = profile.voiceAlertsEnabled
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Student Profile",
                subtitle = if (isDemoMode) "Live Demo Mode · Local preview (no login required)"
                else userEmail.ifBlank { "Used for eligibility matching & instant form auto-fill" }
            )
        }

        item {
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
                    Text("Eligibility & State", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownField("State", state, INDIAN_STATES) { state = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownField("Category", category, RESERVATION_CATEGORIES, Modifier.weight(1f)) { category = it }
                        DropdownField("Gender", gender, GENDERS, Modifier.weight(1f)) { gender = it }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = familyIncome,
                            onValueChange = { familyIncome = it.filter { c -> c.isDigit() } },
                            label = { Text("Annual Income ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = percentage,
                            onValueChange = { percentage = it },
                            label = { Text("Marks %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                    DropdownField("Education Level", educationLevel, EDUCATION_LEVELS) { educationLevel = it }
                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        label = { Text("District") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = institution,
                        onValueChange = { institution = it },
                        label = { Text("College / School Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = course,
                        onValueChange = { course = it },
                        label = { Text("Course / Branch") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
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
                    Text("Voice AI & Auto-Fill Bank Info", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    DropdownField("Voice Assistant Language", preferredLanguage, ASSISTANT_LANGUAGES) { preferredLanguage = it }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Speak New Scholarship Alerts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Announce new state schemes & required documents aloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = voiceAlertsEnabled,
                            onCheckedChange = { voiceAlertsEnabled = it }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bankName,
                            onValueChange = { bankName = it },
                            label = { Text("Bank Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ifscCode,
                            onValueChange = { ifscCode = it.uppercase().take(11) },
                            label = { Text("IFSC") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = accountHolder,
                        onValueChange = { accountHolder = it },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                            label = { Text("Mobile") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = aadhaarLast4,
                            onValueChange = { aadhaarLast4 = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Aadhaar Last 4") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSaveProfile(
                        profile.copy(
                            fullName = fullName,
                            dateOfBirth = dateOfBirth,
                            gender = gender,
                            state = state,
                            district = district,
                            category = category,
                            familyIncome = familyIncome.toLongOrNull() ?: 200000L,
                            educationLevel = educationLevel,
                            institution = institution,
                            course = course,
                            percentage = percentage.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 75.0,
                            mobile = mobile,
                            bankName = bankName,
                            ifscCode = ifscCode,
                            accountHolder = accountHolder,
                            aadhaarLast4 = aadhaarLast4,
                            preferredLanguage = preferredLanguage,
                            voiceAlertsEnabled = voiceAlertsEnabled
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_profile_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Profile & Refresh Matches", style = MaterialTheme.typography.labelLarge)
            }
        }

        item {
            if (isDemoMode) {
                OutlinedButton(
                    onClick = onSignIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_sign_in_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign in with Google to Sync (Optional)")
                }
            } else {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
private fun DropdownField(
    label: String,
    selected: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, maxLines = 1) },
            trailingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Select $label") },
            modifier = Modifier.fillMaxWidth()
        )
        // Transparent click overlay for reliable 48dp touch handling
        Surface(
            color = androidx.compose.ui.graphics.Color.Transparent,
            modifier = Modifier
                .matchParentSize()
                .testTag("dropdown_${label.lowercase().replace(" ", "_")}"),
            onClick = { expanded = true }
        ) {}
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
