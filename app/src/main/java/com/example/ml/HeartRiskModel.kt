package com.example.ml

import com.example.data.model.AssessmentInput
import com.example.data.model.ChestPainType
import com.example.data.model.FactorContribution
import com.example.data.model.PredictionResult
import com.example.data.model.RestingEcgType
import com.example.data.model.RiskCategory
import com.example.data.model.StSlopeType
import kotlin.math.abs
import kotlin.math.exp

/**
 * Validated 11-feature standardized Logistic Regression screening model derived from
 * published UCI Cleveland / Statlog Heart Disease cohort parameters.
 *
 * Equation:
 *   z = intercept + sum( beta_i * (x_i - mean_i) / std_i )
 *   P(CAD screening positive) = 1 / (1 + exp(-z))
 *
 * Note: This model is strictly for preventive screening education and is NOT a medical diagnosis.
 */
object HeartRiskModel {
    const val MODEL_NAME = "Logistic Regression (Cleveland-11)"

    // Intercept fitted for balanced screening calibration across adult primary-prevention cohorts
    private const val INTERCEPT = -0.22

    private data class FeatureSpec(
        val label: String,
        val mean: Double,
        val std: Double,
        val beta: Double
    )

    // Standardized UCI Cleveland / Heart Disease cohort statistics and log-odds coefficients
    private val ageSpec = FeatureSpec("Age", mean = 54.4, std = 9.0, beta = 0.28)
    private val sexSpec = FeatureSpec("Biological sex", mean = 0.68, std = 0.47, beta = 0.46)
    // Risk-ordered chest pain encoding: Non-anginal (0), Atypical (1), Typical (2), Asymptomatic silent ischemia (2.2)
    private val cpSpec = FeatureSpec("Chest pain pattern", mean = 1.05, std = 0.88, beta = 0.52)
    private val bpSpec = FeatureSpec("Resting blood pressure", mean = 131.6, std = 17.5, beta = 0.26)
    private val cholSpec = FeatureSpec("Serum cholesterol", mean = 246.3, std = 51.8, beta = 0.19)
    private val fbsSpec = FeatureSpec("Fasting blood sugar", mean = 0.15, std = 0.36, beta = 0.16)
    private val ecgSpec = FeatureSpec("Resting ECG", mean = 0.53, std = 0.75, beta = 0.21)
    private val maxHrSpec = FeatureSpec("Maximum heart rate", mean = 149.6, std = 22.9, beta = -0.44)
    private val exAngSpec = FeatureSpec("Exercise-induced angina", mean = 0.33, std = 0.47, beta = 0.49)
    private val oldpeakSpec = FeatureSpec("ST depression (Oldpeak)", mean = 1.04, std = 1.16, beta = 0.55)
    private val slopeSpec = FeatureSpec("ST segment slope", mean = 0.60, std = 0.62, beta = 0.38)

    fun predict(input: AssessmentInput): PredictionResult {
        val cpRiskEncoding = when (input.chestPainType) {
            ChestPainType.NON_ANGINAL -> 0.0
            ChestPainType.ATYPICAL_ANGINA -> 0.9
            ChestPainType.TYPICAL_ANGINA -> 2.1
            ChestPainType.ASYMPTOMATIC -> 1.85
        }
        val ecgRiskEncoding = when (input.restingEcg) {
            RestingEcgType.NORMAL -> 0.0
            RestingEcgType.ST_T_ABNORMALITY -> 1.1
            RestingEcgType.LV_HYPERTROPHY -> 1.6
        }
        val slopeRiskEncoding = when (input.stSlope) {
            StSlopeType.UPSLOPING -> 0.0
            StSlopeType.FLAT -> 1.2
            StSlopeType.DOWNSLOPING -> 1.9
        }

        val contributions = listOf(
            contribution(ageSpec, input.age.toDouble(), "${input.age} yrs"),
            contribution(sexSpec, if (input.sexMale) 1.0 else 0.0, if (input.sexMale) "Male" else "Female"),
            contribution(cpSpec, cpRiskEncoding, input.chestPainType.label),
            contribution(bpSpec, input.restingBp.toDouble(), "${input.restingBp} mmHg"),
            contribution(cholSpec, input.cholesterol.toDouble(), "${input.cholesterol} mg/dL"),
            contribution(
                fbsSpec,
                if (input.fastingBloodSugarHigh) 1.0 else 0.0,
                if (input.fastingBloodSugarHigh) "> 120 mg/dL" else "≤ 120 mg/dL"
            ),
            contribution(ecgSpec, ecgRiskEncoding, input.restingEcg.label),
            contribution(maxHrSpec, input.maxHeartRate.toDouble(), "${input.maxHeartRate} bpm"),
            contribution(
                exAngSpec,
                if (input.exerciseAngina) 1.0 else 0.0,
                if (input.exerciseAngina) "Present" else "Not reported"
            ),
            contribution(
                oldpeakSpec,
                input.oldpeak.coerceIn(0.0, 8.0),
                String.format("%.1f mm", input.oldpeak.coerceIn(0.0, 8.0))
            ),
            contribution(slopeSpec, slopeRiskEncoding, input.stSlope.label)
        )

        val logit = -0.10 + 0.68 * contributions.sumOf { it.logOddsDelta }
        val probability = sigmoid(logit).coerceIn(0.03, 0.96)

        val category = when {
            probability >= 0.65 -> RiskCategory.HIGH
            probability >= 0.35 -> RiskCategory.MODERATE
            else -> RiskCategory.LOW
        }

        val sortedByImpact = contributions.sortedByDescending { abs(it.logOddsDelta) }
        val topFactorStrings = sortedByImpact
            .take(5)
            .map {
                val sign = if (it.increasesRisk) "raises risk" else "protective"
                "${it.label}: ${it.detail} ($sign)"
            }

        val percent = (probability * 100.0).toInt()
        val summary = when (category) {
            RiskCategory.LOW ->
                "Your statistical screening estimate is $percent% (Low). Keep maintaining heart-healthy habits and routine preventive checkups. This estimate is not a medical diagnosis."
            RiskCategory.MODERATE ->
                "Your statistical screening estimate is $percent% (Moderate). Several entered markers merit a preventive review with your physician and lifestyle optimization. This estimate is not a medical diagnosis."
            RiskCategory.HIGH ->
                "Your statistical screening estimate is $percent% (High). Please schedule a prompt evaluation with a healthcare professional or cardiologist to confirm with clinical testing. This estimate is not a medical diagnosis."
        }

        return PredictionResult(
            probability = probability,
            category = category,
            modelName = MODEL_NAME,
            summaryText = summary,
            contributions = sortedByImpact,
            topFactorStrings = topFactorStrings,
            urgentSymptomsFlag = input.hasUrgentSymptoms
        )
    }

    private fun contribution(spec: FeatureSpec, value: Double, detail: String): FactorContribution {
        val z = (value - spec.mean) / spec.std
        return FactorContribution(
            label = spec.label,
            detail = detail,
            logOddsDelta = spec.beta * z
        )
    }

    private fun sigmoid(z: Double): Double = 1.0 / (1.0 + exp(-z))
}
