package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.RiskCategory
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighContainer
import com.example.ui.theme.RiskLowContainer
import com.example.ui.theme.RiskModerateContainer

@Composable
fun RiskBadgePill(
    category: RiskCategory,
    modifier: Modifier = Modifier
) {
    val bg = when (category) {
        RiskCategory.LOW -> RiskLowContainer
        RiskCategory.MODERATE -> RiskModerateContainer
        RiskCategory.HIGH -> RiskHighContainer
    }
    val fg = riskColorFor(category)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = "${category.shortLabel} Risk",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun MedicalDisclaimerBanner(
    modifier: Modifier = Modifier,
    text: String = "Screening estimate only — not a medical diagnosis or prescription. Always review results with a licensed physician."
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Medical disclaimer",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp).padding(top = 1.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmergencyAlertDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Urgent medical warning",
                tint = RiskHigh,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = "Seek Emergency Care Now",
                style = MaterialTheme.typography.titleLarge,
                color = RiskHigh,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "If you are currently experiencing chest pain or pressure, severe shortness of breath, sudden fainting, dizziness, or cold sweats, do NOT rely on this app.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Call your local emergency number immediately (e.g., 911 / 112 / 108).\n• Do not drive yourself to the hospital.\n• Rest comfortably while waiting for emergency responders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911"))
                    context.startActivity(dialIntent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RiskHigh),
                modifier = Modifier.testTag("emergency_call_button")
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Call Emergency (911)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("I Understand")
            }
        }
    )
}

@Composable
fun LogVitalDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (systolic: Int, diastolic: Int, heartRate: Int, note: String) -> Unit
) {
    var sysText by remember { mutableStateOf("120") }
    var diaText by remember { mutableStateOf("80") }
    var hrText by remember { mutableStateOf("72") }
    var noteText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Log Blood Pressure & Heart Rate", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sit quietly for 5 minutes before recording your resting reading.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sysText,
                        onValueChange = { sysText = it.filter(Char::isDigit).take(3); errorMsg = null },
                        label = { Text("Systolic") },
                        suffix = { Text("mmHg", style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("vital_systolic_input")
                    )
                    OutlinedTextField(
                        value = diaText,
                        onValueChange = { diaText = it.filter(Char::isDigit).take(3); errorMsg = null },
                        label = { Text("Diastolic") },
                        suffix = { Text("mmHg", style = MaterialTheme.typography.labelSmall) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("vital_diastolic_input")
                    )
                }
                OutlinedTextField(
                    value = hrText,
                    onValueChange = { hrText = it.filter(Char::isDigit).take(3); errorMsg = null },
                    label = { Text("Resting Heart Rate (bpm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vital_hr_input")
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(160) },
                    label = { Text("Optional context note") },
                    placeholder = { Text("e.g., Morning before breakfast") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val sys = sysText.toIntOrNull()
                    val dia = diaText.toIntOrNull()
                    val hr = hrText.toIntOrNull()
                    when {
                        sys == null || sys !in 60..280 -> errorMsg = "Enter systolic BP between 60 and 280."
                        dia == null || dia !in 30..180 -> errorMsg = "Enter diastolic BP between 30 and 180."
                        sys <= dia -> errorMsg = "Systolic BP should be higher than diastolic BP."
                        hr == null || hr !in 30..240 -> errorMsg = "Enter heart rate between 30 and 240 bpm."
                        else -> onSave(sys, dia, hr, noteText)
                    }
                },
                modifier = Modifier.testTag("save_vital_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save Reading")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}
