package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.ChestPainType
import com.example.data.model.PatientProfile
import com.example.data.model.RestingEcgType
import com.example.data.model.RiskAssessment
import com.example.data.model.RiskCategory
import com.example.data.model.StSlopeType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportExporter {
    fun exportAndShare(
        context: Context,
        assessment: RiskAssessment,
        profile: PatientProfile?
    ): Result<Unit> {
        return try {
            val pdfDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val pdfFile = File(pdfDir, "HeartCare_Report_$stamp.pdf")

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 points
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val primaryTeal = Color.parseColor("#0A6E82")
            val inkDark = Color.parseColor("#0C2230")
            val inkMuted = Color.parseColor("#476273")
            val lightBg = Color.parseColor("#F0F7FB")
            val riskColor = when (assessment.categoryEnum) {
                RiskCategory.LOW -> Color.parseColor("#0F8A6A")
                RiskCategory.MODERATE -> Color.parseColor("#C97A0A")
                RiskCategory.HIGH -> Color.parseColor("#C7333D")
            }

            // Header bar
            val headerPaint = Paint().apply { color = primaryTeal }
            canvas.drawRect(0f, 0f, 595f, 88f, headerPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 22f
                isFakeBoldText = true
            }
            val subTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8F0F6")
                textSize = 11f
            }
            canvas.drawText("HeartCare AI — Screening Summary Report", 36f, 44f, titlePaint)
            val dateText = SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())
                .format(assessment.createdAt?.toDate() ?: Date())
            canvas.drawText("Generated: $dateText   |   Model: ${assessment.modelName}", 36f, 66f, subTitlePaint)

            // Patient details box
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightBg }
            canvas.drawRoundRect(RectF(36f, 108f, 559f, 174f), 10f, 10f, boxPaint)

            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryTeal
                textSize = 12f
                isFakeBoldText = true
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkDark
                textSize = 11f
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkMuted
                textSize = 10f
            }
            canvas.drawText("PATIENT OVERVIEW", 50f, 128f, sectionPaint)
            val pName = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Patient"
            val pEmail = profile?.email?.takeIf { it.isNotBlank() } ?: "—"
            val physician = profile?.physicianName?.takeIf { it.isNotBlank() } ?: "Not recorded"
            canvas.drawText("Name: $pName    |    Age: ${assessment.age} yrs    |    Sex: ${if (assessment.sex == 1L) "Male" else "Female"}", 50f, 146f, bodyPaint)
            canvas.drawText("Email: $pEmail    |    Physician: $physician", 50f, 162f, mutedPaint)

            // Risk result banner
            val riskBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            val riskBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = riskColor
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawRoundRect(RectF(36f, 194f, 559f, 290f), 12f, 12f, riskBoxPaint)
            canvas.drawRoundRect(RectF(36f, 194f, 559f, 290f), 12f, 12f, riskBorderPaint)

            val pct = (assessment.riskProbability * 100.0).toInt()
            val bigRiskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = riskColor
                textSize = 34f
                isFakeBoldText = true
            }
            canvas.drawText("$pct%", 54f, 245f, bigRiskPaint)
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = riskColor
                textSize = 14f
                isFakeBoldText = true
            }
            canvas.drawText(assessment.categoryEnum.label.uppercase(Locale.US), 152f, 224f, badgePaint)
            var y = 244f
            y = drawWrappedText(canvas, assessment.summaryText, 152f, y, 390f, bodyPaint, 15f)

            // Clinical parameters table
            y = 320f
            canvas.drawText("ENTERED CLINICAL PARAMETERS", 36f, y, sectionPaint)
            y += 18f
            val rows = listOf(
                "Resting Blood Pressure" to "${assessment.restingBp} mmHg",
                "Serum Cholesterol" to "${assessment.cholesterol} mg/dL",
                "Fasting Blood Sugar > 120 mg/dL" to if (assessment.fastingBloodSugarHigh) "Yes" else "No",
                "Chest Pain Type" to ChestPainType.fromCode(assessment.chestPainType.toInt()).label,
                "Resting ECG Result" to RestingEcgType.fromCode(assessment.restingEcg.toInt()).label,
                "Maximum Heart Rate" to "${assessment.maxHeartRate} bpm",
                "Exercise-Induced Angina" to if (assessment.exerciseAngina) "Yes" else "No",
                "ST Depression (Oldpeak)" to String.format(Locale.US, "%.1f mm", assessment.oldpeak),
                "ST Segment Slope" to StSlopeType.fromCode(assessment.stSlope.toInt()).label
            )
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#DDE8F0")
                strokeWidth = 1f
            }
            rows.forEachIndexed { idx, (label, value) ->
                if (idx % 2 == 0) {
                    canvas.drawRect(36f, y - 12f, 559f, y + 6f, boxPaint)
                }
                canvas.drawText(label, 48f, y, bodyPaint)
                val valWidth = bodyPaint.measureText(value)
                canvas.drawText(value, 547f - valWidth, y, bodyPaint)
                y += 19f
            }
            canvas.drawLine(36f, y - 10f, 559f, y - 10f, dividerPaint)

            // Top contributing factors
            y += 16f
            canvas.drawText("KEY MODEL CONTRIBUTING FACTORS", 36f, y, sectionPaint)
            y += 18f
            assessment.topFactors.take(6).forEach { factor ->
                y = drawWrappedText(canvas, "• $factor", 44f, y, 505f, bodyPaint, 14f)
                y += 3f
            }

            // Optional AI Educational Insight
            if (assessment.aiInsight.isNotBlank()) {
                y += 14f
                canvas.drawText("PERSONALIZED EDUCATIONAL SUMMARY", 36f, y, sectionPaint)
                y += 16f
                val cleaned = assessment.aiInsight.replace("**", "").replace("##", "").replace("#", "")
                y = drawWrappedText(canvas, cleaned.take(900), 44f, y, 505f, mutedPaint, 13f)
            }

            // Footer safety disclaimer
            val disclaimerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C7333D")
                textSize = 9.5f
            }
            canvas.drawLine(36f, 772f, 559f, 772f, dividerPaint)
            drawWrappedText(
                canvas,
                "IMPORTANT MEDICAL DISCLAIMER: HeartCare AI provides statistical screening estimates for educational purposes only. " +
                "It does NOT diagnose heart disease, replace clinical evaluation, or prescribe medication. " +
                "Seek immediate emergency care if experiencing chest pain, severe breathlessness, or fainting.",
                36f, 790f, 523f, disclaimerPaint, 12f
            )

            doc.finishPage(page)
            FileOutputStream(pdfFile).use { out -> doc.writeTo(out) }
            doc.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "HeartCare AI Screening Report ($pct% ${assessment.categoryEnum.shortLabel} Risk)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share or Save HeartCare AI PDF Report")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun drawWrappedText(
        canvas: android.graphics.Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        var y = startY
        for (paragraph in text.split('\n')) {
            val trimmed = paragraph.trim()
            if (trimmed.isEmpty()) {
                y += lineHeight * 0.5f
                continue
            }
            val words = trimmed.split(Regex("\\s+"))
            val line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line.setLength(0)
                    line.append(candidate)
                } else {
                    if (line.isNotEmpty()) {
                        canvas.drawText(line.toString(), x, y, paint)
                        y += lineHeight
                    }
                    line.setLength(0)
                    line.append(word)
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line.toString(), x, y, paint)
                y += lineHeight
            }
        }
        return y
    }
}
