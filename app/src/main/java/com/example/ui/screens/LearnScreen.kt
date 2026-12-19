package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighContainer

private data class EducationTopic(
    val id: String,
    val title: String,
    val summary: String,
    val details: String,
    val icon: ImageVector
)

private val lifestyleTopics = listOf(
    EducationTopic(
        id = "diet",
        title = "Heart-Healthy Nutrition",
        summary = "DASH & Mediterranean food patterns",
        details = "• Fill half your plate with leafy greens, colorful vegetables, and berries.\n• Choose whole grains, oats, legumes, nuts, and olive oil.\n• Limit sodium (< 2,300 mg/day, or lower if advised), sugary drinks, and ultra-processed meats.",
        icon = Icons.Filled.Restaurant
    ),
    EducationTopic(
        id = "exercise",
        title = "Exercise & Daily Movement",
        summary = "150 minutes/week of moderate aerobic activity",
        details = "• Aim for brisk walking, cycling, or swimming 30 minutes most days.\n• Add light resistance training twice per week.\n• Stop exercising and consult a doctor if you feel chest tightness, unusual dizziness, or severe shortness of breath.",
        icon = Icons.Filled.DirectionsRun
    ),
    EducationTopic(
        id = "bp_sugar",
        title = "Blood Pressure, Cholesterol & Glucose",
        summary = "Know your baseline preventive numbers",
        details = "• Typical healthy resting BP target is under 120/80 mmHg.\n• Schedule periodic lipid (LDL/HDL/triglycerides) and fasting glucose or HbA1c checks with your primary physician.\n• Track readings calmly at the same time each day.",
        icon = Icons.Filled.Favorite
    ),
    EducationTopic(
        id = "sleep_stress",
        title = "Restful Sleep & Stress Recovery",
        summary = "7–9 hours of consistent sleep each night",
        details = "• Poor sleep and chronic stress can raise blood pressure and resting heart rate.\n• Practice slow paced breathing, regular outdoor walks, and consistent sleep schedules.\n• Avoid tobacco exposure and limit alcohol intake.",
        icon = Icons.Filled.Nightlight
    )
)

@Composable
fun LearnScreen() {
    val context = LocalContext.current
    var expandedId by remember { mutableStateOf<String?>("diet") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Heart Health Guide",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Evidence-based prevention, emergency warning signs, and doctor visit prep.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Lifestyle Hero Image
        item {
            Image(
                painter = painterResource(id = R.drawable.img_edu_lifestyle),
                contentDescription = "Heart-healthy nutrition and walking lifestyle illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(22.dp))
            )
        }

        // Emergency Warning Section
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RiskHighContainer,
                border = BorderStroke(1.5.dp, RiskHigh.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = RiskHigh)
                        Text(
                            text = "Emergency Warning Signs",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RiskHigh
                        )
                    }
                    Text(
                        text = "Call emergency services immediately if you or someone near you experiences:\n" +
                            "• Chest pressure, squeezing, fullness, or pain lasting more than a few minutes\n" +
                            "• Pain spreading to the arm, back, neck, jaw, or stomach\n" +
                            "• Severe shortness of breath at rest\n" +
                            "• Cold sweats, nausea, sudden dizziness, or fainting",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RiskHigh),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("learn_call_emergency_button")
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call Emergency (911)")
                    }
                }
            }
        }

        // Healthy Lifestyle Section Header
        item {
            Text(
                text = "Healthy Lifestyle & Prevention",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(lifestyleTopics, key = { it.id }) { topic ->
            val isExpanded = expandedId == topic.id
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedId = if (isExpanded) null else topic.id }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = topic.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(topic.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(topic.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Text(
                            text = topic.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }
        }

        // Doctor Consultation Checklist
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Doctor Consultation Guide",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "When preparing for a primary care or cardiology visit:\n" +
                            "• Export and bring your latest HeartCare AI PDF summary report.\n" +
                            "• Bring a list of current medications, supplements, and allergies.\n" +
                            "• Note family history of early heart disease or stroke.\n" +
                            "• Ask which formal lab or imaging tests (lipid panel, ECG, echocardiogram, stress test) are right for you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Model Transparency & Privacy
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Model Limitations & Privacy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "HeartCare AI uses an 11-feature standardized Logistic Regression screening model derived from UCI Cleveland heart disease cohort parameters. " +
                            "Statistical models cannot account for every genetic, lifestyle, imaging, or medication factor and cannot diagnose disease or prescribe treatments.\n\n" +
                            "Your personal health records are isolated strictly under your authenticated Google account UID in Firebase Firestore and are never shared without your explicit action (such as exporting a PDF).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
