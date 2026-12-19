package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AssessmentInput
import com.example.data.model.ChestPainType
import com.example.data.model.RestingEcgType
import com.example.data.model.StSlopeType
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighContainer

@Composable
fun AssessmentScreen(
    isSaving: Boolean,
    onSubmit: (AssessmentInput) -> Unit,
    onTriggerEmergency: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }

    // Safety triage
    var activeChestPainNow by remember { mutableStateOf(false) }
    var severeBreathlessnessNow by remember { mutableStateOf(false) }
    var faintingNow by remember { mutableStateOf(false) }

    // 11 clinical features
    var ageText by remember { mutableStateOf("48") }
    var sexMale by remember { mutableStateOf(true) }
    var chestPainType by remember { mutableStateOf(ChestPainType.NON_ANGINAL) }
    var bpText by remember { mutableStateOf("126") }
    var cholText by remember { mutableStateOf("208") }
    var fbsHigh by remember { mutableStateOf(false) }
    var restingEcg by remember { mutableStateOf(RestingEcgType.NORMAL) }
    var maxHrText by remember { mutableStateOf("152") }
    var exerciseAngina by remember { mutableStateOf(false) }
    var oldpeakText by remember { mutableStateOf("0.4") }
    var stSlope by remember { mutableStateOf(StSlopeType.UPSLOPING) }

    var validationError by remember { mutableStateOf<String?>(null) }

    val stepTitles = listOf("Safety & Basics", "Vitals & Lab Markers", "ECG & Exercise")

    Column(modifier = Modifier.fillMaxSize()) {
        // Header + connected clinical stepper
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Heart Risk Assessment",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${step + 1} / 3",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shortLabels = listOf("Basics", "Vitals", "ECG")
                shortLabels.forEachIndexed { idx, label ->
                    val completed = idx < step
                    val active = idx == step
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when {
                                completed || active -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(
                                contentAlignment = Alignment.Center
                            ) {
                                if (completed) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active || completed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (idx < 2) {
                        Surface(
                            color = if (idx < step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.weight(1f).height(2.dp).padding(horizontal = 8.dp)
                        ) {}
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stepTitles[step],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            label = "assessment_step"
        ) { currentStep ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (currentStep) {
                    0 -> {
                        // Safety triage card
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = RiskHighContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, RiskHigh.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Warning, contentDescription = null, tint = RiskHigh, modifier = Modifier.size(20.dp))
                                        Text(
                                            "Quick Emergency Safety Check",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = RiskHigh
                                        )
                                    }
                                    Text(
                                        "Check any symptom happening RIGHT NOW:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TriageCheckRow("Active chest pain or tightness", activeChestPainNow) {
                                        activeChestPainNow = it
                                        if (it) onTriggerEmergency()
                                    }
                                    TriageCheckRow("Severe shortness of breath", severeBreathlessnessNow) {
                                        severeBreathlessnessNow = it
                                        if (it) onTriggerEmergency()
                                    }
                                    TriageCheckRow("Fainting or sudden dizziness", faintingNow) {
                                        faintingNow = it
                                        if (it) onTriggerEmergency()
                                    }
                                }
                            }
                        }

                        // Age & Gender
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedTextField(
                                        value = ageText,
                                        onValueChange = { ageText = it.filter(Char::isDigit).take(3); validationError = null },
                                        label = { Text("Age (years)") },
                                        supportingText = { Text("Valid range: 18–110 years") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("input_age")
                                    )
                                    Text("Biological Sex", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FilterChip(
                                            selected = sexMale,
                                            onClick = { sexMale = true },
                                            label = { Text("Male") },
                                            leadingIcon = if (sexMale) { { Icon(Icons.Filled.CheckCircle, null, Modifier.size(16.dp)) } } else null,
                                            modifier = Modifier.weight(1f).testTag("sex_male_chip")
                                        )
                                        FilterChip(
                                            selected = !sexMale,
                                            onClick = { sexMale = false },
                                            label = { Text("Female") },
                                            leadingIcon = if (!sexMale) { { Icon(Icons.Filled.CheckCircle, null, Modifier.size(16.dp)) } } else null,
                                            modifier = Modifier.weight(1f).testTag("sex_female_chip")
                                        )
                                    }
                                }
                            }
                        }

                        // Chest pain type
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Chest Pain Pattern", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    ChestPainType.entries.forEach { option ->
                                        OptionRadioCard(
                                            selected = chestPainType == option,
                                            title = option.label,
                                            subtitle = option.helper,
                                            onClick = { chestPainType = option }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    OutlinedTextField(
                                        value = bpText,
                                        onValueChange = { bpText = it.filter(Char::isDigit).take(3); validationError = null },
                                        label = { Text("Resting Systolic BP (mmHg)") },
                                        supportingText = { Text("Top number when seated calmly. Typical: 110–130. Valid: 70–260.") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("input_bp")
                                    )
                                    OutlinedTextField(
                                        value = cholText,
                                        onValueChange = { cholText = it.filter(Char::isDigit).take(3); validationError = null },
                                        label = { Text("Serum Cholesterol (mg/dL)") },
                                        supportingText = { Text("Total cholesterol from blood lab panel. Desirable: < 200. Valid: 80–650.") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("input_cholesterol")
                                    )
                                    OutlinedTextField(
                                        value = maxHrText,
                                        onValueChange = { maxHrText = it.filter(Char::isDigit).take(3); validationError = null },
                                        label = { Text("Maximum Heart Rate Achieved (bpm)") },
                                        supportingText = { Text("Peak heart rate during exercise/stress test. Valid: 50–240.") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("input_max_hr")
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "Fasting Blood Sugar > 120 mg/dL",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    "Toggle on if your fasting glucose lab is above 120 mg/dL.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Switch(
                                                checked = fbsHigh,
                                                onCheckedChange = { fbsHigh = it },
                                                modifier = Modifier.testTag("switch_fbs")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Resting ECG Result", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "If unknown, select Normal until reviewed by a clinician.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    RestingEcgType.entries.forEach { option ->
                                        OptionRadioCard(
                                            selected = restingEcg == option,
                                            title = option.label,
                                            subtitle = option.helper,
                                            onClick = { restingEcg = option }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "Exercise-Induced Angina",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    "Chest pain/pressure triggered during physical exertion.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Switch(
                                                checked = exerciseAngina,
                                                onCheckedChange = { exerciseAngina = it },
                                                modifier = Modifier.testTag("switch_exercise_angina")
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = oldpeakText,
                                        onValueChange = { oldpeakText = it.filter { c -> c.isDigit() || c == '.' }.take(4); validationError = null },
                                        label = { Text("ST Depression — Oldpeak (mm)") },
                                        supportingText = { Text("Exercise ECG ST depression relative to rest. Valid: 0.0–8.0 mm.") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("input_oldpeak")
                                    )

                                    Text("Peak Exercise ST Slope", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    StSlopeType.entries.forEach { option ->
                                        OptionRadioCard(
                                            selected = stSlope == option,
                                            title = option.label,
                                            subtitle = option.helper,
                                            onClick = { stSlope = option }
                                        )
                                    }
                                }
                            }
                        }

                        item { MedicalDisclaimerBanner() }
                    }
                }
            }
        }

        // Validation error & step controls footer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                validationError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { validationError = null; step-- },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Back")
                        }
                    }
                    Button(
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(if (step > 0) 1.5f else 1f).height(50.dp).testTag("assessment_next_submit_button"),
                        onClick = {
                            when (step) {
                                0 -> {
                                    val age = ageText.toIntOrNull()
                                    if (age == null || age !in 18..110) {
                                        validationError = "Please enter an age between 18 and 110 years."
                                    } else {
                                        validationError = null
                                        step = 1
                                    }
                                }
                                1 -> {
                                    val bp = bpText.toIntOrNull()
                                    val chol = cholText.toIntOrNull()
                                    val hr = maxHrText.toIntOrNull()
                                    when {
                                        bp == null || bp !in 70..260 -> validationError = "Resting BP must be between 70 and 260 mmHg."
                                        chol == null || chol !in 80..650 -> validationError = "Cholesterol must be between 80 and 650 mg/dL."
                                        hr == null || hr !in 50..240 -> validationError = "Max heart rate must be between 50 and 240 bpm."
                                        else -> {
                                            validationError = null
                                            step = 2
                                        }
                                    }
                                }
                                2 -> {
                                    val oldpeak = oldpeakText.toDoubleOrNull()
                                    val age = ageText.toIntOrNull() ?: 48
                                    val bp = bpText.toIntOrNull() ?: 126
                                    val chol = cholText.toIntOrNull() ?: 208
                                    val hr = maxHrText.toIntOrNull() ?: 152
                                    if (oldpeak == null || oldpeak !in 0.0..8.0) {
                                        validationError = "ST depression (Oldpeak) must be between 0.0 and 8.0 mm."
                                    } else {
                                        validationError = null
                                        onSubmit(
                                            AssessmentInput(
                                                age = age,
                                                sexMale = sexMale,
                                                chestPainType = chestPainType,
                                                restingBp = bp,
                                                cholesterol = chol,
                                                fastingBloodSugarHigh = fbsHigh,
                                                restingEcg = restingEcg,
                                                maxHeartRate = hr,
                                                exerciseAngina = exerciseAngina,
                                                oldpeak = oldpeak,
                                                stSlope = stSlope,
                                                activeChestPainNow = activeChestPainNow,
                                                severeBreathlessnessNow = severeBreathlessnessNow,
                                                faintingOrDizzinessNow = faintingNow
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Calculating...")
                        } else if (step < 2) {
                            Text("Continue")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Calculate Heart Risk")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TriageCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun OptionRadioCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
