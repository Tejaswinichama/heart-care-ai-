package com.example.data.firebase

import android.util.Log
import com.example.data.model.RiskAssessment
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "HeartAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class HeartAiService {
    private val systemPrompt = content {
        text(
            "You are a preventive cardiology education assistant inside HeartCare AI. " +
            "Explain statistical heart risk screening results clearly for non-technical patients. " +
            "SAFETY RULES: Never diagnose heart disease. Never prescribe or recommend specific medications or dosages. " +
            "Always frame output as educational screening guidance and encourage discussing results with a licensed physician. " +
            "Keep responses concise (under 220 words), warm, plain-English, and structured into 3 brief headings: " +
            "What This Estimate Means, Healthy Habits to Focus On, and Questions for Your Doctor."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    fun streamInsight(assessment: RiskAssessment): Flow<String> = flow {
        val percent = (assessment.riskProbability * 100.0).toInt()
        val prompt = buildString {
            appendLine("Summarize this heart disease screening estimate for a patient:")
            appendLine("- Estimated ML screening probability: $percent% (${assessment.riskCategory} risk band)")
            appendLine("- Model: ${assessment.modelName}")
            appendLine("- Age: ${assessment.age}, Sex: ${if (assessment.sex == 1L) "Male" else "Female"}")
            appendLine("- Resting BP: ${assessment.restingBp} mmHg, Cholesterol: ${assessment.cholesterol} mg/dL")
            appendLine("- Fasting blood sugar >120 mg/dL: ${if (assessment.fastingBloodSugarHigh) "Yes" else "No"}")
            appendLine("- Max heart rate: ${assessment.maxHeartRate} bpm, Exercise angina: ${if (assessment.exerciseAngina) "Yes" else "No"}")
            appendLine("- ST depression (Oldpeak): ${assessment.oldpeak} mm")
            if (assessment.topFactors.isNotEmpty()) {
                appendLine("- Key model factors: ${assessment.topFactors.joinToString("; ")}")
            }
            if (assessment.urgentSymptomsFlag) {
                appendLine("- NOTE: User flagged active urgent symptoms; emphasize seeking immediate emergency care first.")
            }
        }

        val streamBlock: suspend (GenerativeModel) -> String = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { streamBlock(primaryModel) }
            if (result.isBlank()) throw IllegalStateException("Empty AI response")
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { streamBlock(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { streamBlock(fallbackModel) }
        }
    }
}
