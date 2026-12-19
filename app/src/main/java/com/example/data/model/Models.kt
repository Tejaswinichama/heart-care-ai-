package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RiskCategory(val label: String, val shortLabel: String) {
    LOW("Low Screening Risk", "Low"),
    MODERATE("Moderate Screening Risk", "Moderate"),
    HIGH("High Screening Risk", "High");

    companion object {
        fun fromRaw(raw: String): RiskCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOW
    }
}

enum class ChestPainType(val code: Int, val label: String, val helper: String) {
    TYPICAL_ANGINA(0, "Typical Angina", "Chest pressure/tightness triggered by exertion, eased by rest"),
    ATYPICAL_ANGINA(1, "Atypical Angina", "Chest discomfort with only some typical angina traits"),
    NON_ANGINAL(2, "Non-Anginal Pain", "Discomfort likely unrelated to heart blood flow"),
    ASYMPTOMATIC(3, "No Chest Pain (Asymptomatic)", "No chest pain reported during routine checkup");

    companion object {
        fun fromCode(code: Int): ChestPainType = entries.firstOrNull { it.code == code } ?: NON_ANGINAL
    }
}

enum class RestingEcgType(val code: Int, val label: String, val helper: String) {
    NORMAL(0, "Normal", "No significant ST-T or hypertrophy changes"),
    ST_T_ABNORMALITY(1, "ST-T Wave Abnormality", "T-wave inversions or ST elevation/depression"),
    LV_HYPERTROPHY(2, "Left Ventricular Hypertrophy", "Thickened heart muscle pattern on ECG");

    companion object {
        fun fromCode(code: Int): RestingEcgType = entries.firstOrNull { it.code == code } ?: NORMAL
    }
}

enum class StSlopeType(val code: Int, val label: String, val helper: String) {
    UPSLOPING(0, "Upsloping", "Usually reassuring during peak exercise"),
    FLAT(1, "Flat", "Horizontal ST segment — warrants clinical review"),
    DOWNSLOPING(2, "Downsloping", "Downward ST slope — stronger ischemia marker");

    companion object {
        fun fromCode(code: Int): StSlopeType = entries.firstOrNull { it.code == code } ?: UPSLOPING
    }
}

enum class GenderOption(val code: String, val label: String) {
    FEMALE("FEMALE", "Female"),
    MALE("MALE", "Male"),
    OTHER("OTHER", "Other"),
    UNSPECIFIED("UNSPECIFIED", "Prefer not to say");

    companion object {
        fun fromRaw(raw: String): GenderOption =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: UNSPECIFIED
    }
}

@Keep
@IgnoreExtraProperties
data class PatientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val dateOfBirthYear: Long = 0L,
    val gender: String = GenderOption.UNSPECIFIED.code,
    val bloodGroup: String = "",
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val physicianName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RiskAssessment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val age: Long = 45L,
    val sex: Long = 0L,
    val chestPainType: Long = 2L,
    val restingBp: Long = 120L,
    val cholesterol: Long = 190L,
    val fastingBloodSugarHigh: Boolean = false,
    val restingEcg: Long = 0L,
    val maxHeartRate: Long = 155L,
    val exerciseAngina: Boolean = false,
    val oldpeak: Double = 0.0,
    val stSlope: Long = 0L,
    val riskProbability: Double = 0.0,
    val riskCategory: String = RiskCategory.LOW.name,
    val modelName: String = "Logistic Regression (Cleveland-11)",
    val summaryText: String = "",
    val aiInsight: String = "",
    val urgentSymptomsFlag: Boolean = false,
    val topFactors: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: RiskCategory get() = RiskCategory.fromRaw(riskCategory)
}

@Keep
@IgnoreExtraProperties
data class VitalRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val systolicBp: Long = 120L,
    val diastolicBp: Long = 80L,
    val heartRate: Long = 70L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AssessmentInput(
    val age: Int = 48,
    val sexMale: Boolean = false,
    val chestPainType: ChestPainType = ChestPainType.NON_ANGINAL,
    val restingBp: Int = 122,
    val cholesterol: Int = 195,
    val fastingBloodSugarHigh: Boolean = false,
    val restingEcg: RestingEcgType = RestingEcgType.NORMAL,
    val maxHeartRate: Int = 155,
    val exerciseAngina: Boolean = false,
    val oldpeak: Double = 0.2,
    val stSlope: StSlopeType = StSlopeType.UPSLOPING,
    val activeChestPainNow: Boolean = false,
    val severeBreathlessnessNow: Boolean = false,
    val faintingOrDizzinessNow: Boolean = false
) {
    val hasUrgentSymptoms: Boolean
        get() = activeChestPainNow || severeBreathlessnessNow || faintingOrDizzinessNow
}

data class FactorContribution(
    val label: String,
    val detail: String,
    val logOddsDelta: Double
) {
    val increasesRisk: Boolean get() = logOddsDelta > 0.0
}

data class PredictionResult(
    val probability: Double,
    val category: RiskCategory,
    val modelName: String,
    val summaryText: String,
    val contributions: List<FactorContribution>,
    val topFactorStrings: List<String>,
    val urgentSymptomsFlag: Boolean
)
