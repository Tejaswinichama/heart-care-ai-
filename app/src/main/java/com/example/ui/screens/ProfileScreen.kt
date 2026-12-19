package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.GenderOption
import com.example.data.model.PatientProfile
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.theme.RiskHigh
import com.example.ui.viewmodel.DataUiState

@Composable
fun ProfileScreen(
    profileState: DataUiState<PatientProfile?>,
    fallbackName: String,
    userEmail: String,
    isSaving: Boolean,
    onSaveProfile: (
        fullName: String,
        birthYear: Long,
        gender: GenderOption,
        bloodGroup: String,
        emergencyContactName: String,
        emergencyContactPhone: String,
        physicianName: String,
        existsAlready: Boolean
    ) -> Unit,
    onLoadSampleData: () -> Unit,
    onSignOut: () -> Unit
) {
    val existing = (profileState as? DataUiState.Success)?.data
    val existsAlready = existing != null

    var fullName by remember { mutableStateOf(fallbackName) }
    var birthYearText by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(GenderOption.UNSPECIFIED) }
    var bloodGroup by remember { mutableStateOf("") }
    var emergencyName by remember { mutableStateOf("") }
    var emergencyPhone by remember { mutableStateOf("") }
    var physicianName by remember { mutableStateOf("") }

    LaunchedEffect(existing) {
        if (existing != null) {
            fullName = existing.fullName
            birthYearText = if (existing.dateOfBirthYear > 0L) existing.dateOfBirthYear.toString() else ""
            gender = GenderOption.fromRaw(existing.gender)
            bloodGroup = existing.bloodGroup
            emergencyName = existing.emergencyContactName
            emergencyPhone = existing.emergencyContactPhone
            physicianName = existing.physicianName
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fullName.ifBlank { "HeartCare Patient" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = userEmail.ifBlank { "Signed in with Google" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Editable Profile Form
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Patient Profile & Emergency Info",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it.take(100) },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = birthYearText,
                            onValueChange = { birthYearText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Birth Year") },
                            placeholder = { Text("e.g., 1982") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bloodGroup,
                            onValueChange = { bloodGroup = it.take(12) },
                            label = { Text("Blood Group") },
                            placeholder = { Text("e.g., O+") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Gender", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(GenderOption.FEMALE, GenderOption.MALE, GenderOption.OTHER).forEach { opt ->
                            FilterChip(
                                selected = gender == opt,
                                onClick = { gender = opt },
                                label = { Text(opt.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = physicianName,
                        onValueChange = { physicianName = it.take(100) },
                        label = { Text("Primary Physician / Cardiologist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emergencyName,
                        onValueChange = { emergencyName = it.take(100) },
                        label = { Text("Emergency Contact Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emergencyPhone,
                        onValueChange = { emergencyPhone = it.take(32) },
                        label = { Text("Emergency Contact Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button"),
                        onClick = {
                            val birthYear = birthYearText.toLongOrNull() ?: 0L
                            onSaveProfile(
                                fullName,
                                birthYear,
                                gender,
                                bloodGroup,
                                emergencyName,
                                emergencyPhone,
                                physicianName,
                                existsAlready
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isSaving) "Saving..." else "Save Profile")
                    }
                }
            }
        }

        // Utilities: Sample test data & Logout
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Account & Demo Data",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = onLoadSampleData,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_load_samples_button")
                    ) {
                        Icon(Icons.Filled.Dataset, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Load Sample Assessments & Vitals")
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RiskHigh),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        item {
            MedicalDisclaimerBanner(
                text = "Your profile and screening records are private to your signed-in Google account and protected by zero-trust Firestore security rules."
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
