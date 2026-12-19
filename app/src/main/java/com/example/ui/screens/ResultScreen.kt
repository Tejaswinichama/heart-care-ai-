package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ChestPainType
import com.example.data.model.FactorContribution
import com.example.data.model.PatientProfile
import com.example.data.model.RestingEcgType
import com.example.data.model.RiskAssessment
import com.example.data.model.StSlopeType
import com.example.ui.components.FactorContributionBars
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.RiskBadgePill
import com.example.ui.components.RiskGaugeArc
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighContainer
import com.example.ui.viewmodel.AiInsightState
import com.example.util.PdfReportExporter
import java.util.Locale

@Composable
fun ResultScreen(
    assessment: RiskAssessment?,
    contributions: List<FactorContribution>,
    profile: PatientProfile?,
    aiInsightState: AiInsightState,
    onBack: () -> Unit,
    onGenerateAiInsight: (RiskAssessment) -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenLearn: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current

    if (assessment == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("No assessment selected.", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back to Dashboard") }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("result_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Screening Result",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatDate(assessment.createdAt?.toDate()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RiskBadgePill(assessment.categoryEnum)
            }
        }

        // Urgent warning if flagged
        if (assessment.urgentSymptomsFlag) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RiskHighContainer,
                    border = BorderStroke(1.5.dp, RiskHigh),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = RiskHigh)
                            Text(
                                "Urgent Symptoms Reported",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RiskHigh
                            )
                        }
                        Text(
                            "You noted active symptoms like chest pain, severe breathlessness, or fainting. Seek emergency medical care immediately — do not wait based on a screening percentage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = onOpenEmergency,
                            colors = ButtonDefaults.buttonColors(containerColor = RiskHigh)
                        ) {
                            Text("View Emergency Instructions")
                        }
                    }
                }
            }
        }

        // Main Risk Gauge Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    com.example.ui.components.RiskGaugeArc(
                        probability = assessment.riskProbability,
                        category = assessment.categoryEnum,
                        size = 188.dp,
                        strokeWidth = 17.dp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = assessment.categoryEnum.label,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = assessment.summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    com.example.ui.components.RiskSpectrumBar(probability = assessment.riskProbability)
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = assessment.modelName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Primary Actions: Export PDF & Doctor Consultation Guide
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        PdfReportExporter.exportAndShare(context, assessment, profile)
                            .onFailure { onToast(it.localizedMessage ?: "PDF export failed.") }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("export_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF")
                }
                OutlinedButton(
                    onClick = onOpenLearn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("consult_doctor_button")
                ) {
                    Icon(Icons.Filled.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Care Guide")
                }
            }
        }

        // Contributing Factors
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Key Contributing Risk Factors",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Calculated directly from the logistic regression model's standardized log-odds weights on your entered measurements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    if (contributions.isNotEmpty()) {
                        FactorContributionBars(contributions = contributions)
                    } else {
                        assessment.topFactors.forEach { factor ->
                            Text("• $factor", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Personalized AI Educational Summary (Firebase AI Logic)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Plain-Language AI Explanation",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    when (aiInsightState) {
                        AiInsightState.Idle -> {
                            Text(
                                text = "Get a clear, educational breakdown of what these markers mean, daily habits to discuss, and helpful questions to bring to your doctor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onGenerateAiInsight(assessment) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("generate_ai_insight_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Explain My Screening Result")
                            }
                        }
                        AiInsightState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Preparing plain-language summary...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiInsightState.Streaming -> {
                            Text(
                                text = aiInsightState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is AiInsightState.Success -> {
                            Text(
                                text = aiInsightState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is AiInsightState.Error -> {
                            Text(
                                text = aiInsightState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(onClick = { onGenerateAiInsight(assessment) }) {
                                Text("Retry Explanation")
                            }
                        }
                    }
                }
            }
        }

        // Clinical Input Snapshot Table
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Entered Clinical Parameters",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val rows = listOf(
                        "Age / Sex" to "${assessment.age} yrs · ${if (assessment.sex == 1L) "Male" else "Female"}",
                        "Chest Pain Type" to ChestPainType.fromCode(assessment.chestPainType.toInt()).label,
                        "Resting Blood Pressure" to "${assessment.restingBp} mmHg",
                        "Serum Cholesterol" to "${assessment.cholesterol} mg/dL",
                        "Fasting Blood Sugar > 120" to if (assessment.fastingBloodSugarHigh) "Yes" else "No",
                        "Resting ECG" to RestingEcgType.fromCode(assessment.restingEcg.toInt()).label,
                        "Max Heart Rate" to "${assessment.maxHeartRate} bpm",
                        "Exercise-Induced Angina" to if (assessment.exerciseAngina) "Yes" else "No",
                        "ST Depression (Oldpeak)" to String.format(Locale.US, "%.1f mm", assessment.oldpeak),
                        "ST Slope" to StSlopeType.fromCode(assessment.stSlope.toInt()).label
                    )
                    rows.forEachIndexed { idx, (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }

        item {
            MedicalDisclaimerBanner(
                text = "This screening output is generated by a statistical machine learning model and is NOT a medical diagnosis. " +
                    "Do not start, stop, or adjust medication based on this result. Always consult a qualified physician."
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
