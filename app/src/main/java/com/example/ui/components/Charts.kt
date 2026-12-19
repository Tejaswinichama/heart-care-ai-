package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.FactorContribution
import com.example.data.model.RiskAssessment
import com.example.data.model.RiskCategory
import com.example.data.model.VitalRecord
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskLow
import com.example.ui.theme.RiskModerate
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.TealPrimary
import kotlin.math.abs

fun riskColorFor(category: RiskCategory): Color = when (category) {
    RiskCategory.LOW -> RiskLow
    RiskCategory.MODERATE -> RiskModerate
    RiskCategory.HIGH -> RiskHigh
}

@Composable
fun RiskGaugeArc(
    probability: Double,
    category: RiskCategory,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    strokeWidth: Dp = 15.dp,
    showSubtitle: Boolean = true
) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(probability) {
        target = probability.toFloat().coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "risk_gauge_anim"
    )
    val accentColor = riskColorFor(category)
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size).padding(strokeWidth / 2)) {
            val sweep = 240f
            val start = 150f
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                style = stroke
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(RiskLow, RiskModerate, accentColor, accentColor)
                ),
                startAngle = start,
                sweepAngle = sweep * animatedProgress,
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(animatedProgress * 100f).toInt()}%",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            if (showSubtitle) {
                Text(
                    text = category.shortLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun BloodPressureTrendChart(
    vitals: List<VitalRecord>,
    modifier: Modifier = Modifier
) {
    val ordered = remember(vitals) { vitals.take(10).reversed() }
    val systolicColor = RiskHigh
    val diastolicColor = SkySecondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    if (ordered.size < 2) {
        ChartPlaceholder("Log at least 2 blood pressure readings to display your BP trend.")
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = systolicColor, label = "Systolic (mmHg)")
            LegendDot(color = diastolicColor, label = "Diastolic (mmHg)")
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val minVal = 50f
            val maxVal = (ordered.maxOf { it.systolicBp }.toFloat() + 18f).coerceAtLeast(160f)
            val range = (maxVal - minVal).coerceAtLeast(1f)
            val leftPad = 8f
            val rightPad = 8f
            val usableW = size.width - leftPad - rightPad
            val stepX = if (ordered.size > 1) usableW / (ordered.size - 1) else usableW

            // Horizontal reference lines
            repeat(4) { i ->
                val y = size.height * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.5f
                )
            }

            fun yFor(v: Float): Float = size.height - ((v - minVal) / range) * size.height

            val sysPath = Path()
            val diaPath = Path()
            ordered.forEachIndexed { i, rec ->
                val x = leftPad + i * stepX
                val sy = yFor(rec.systolicBp.toFloat())
                val dy = yFor(rec.diastolicBp.toFloat())
                if (i == 0) {
                    sysPath.moveTo(x, sy)
                    diaPath.moveTo(x, dy)
                } else {
                    sysPath.lineTo(x, sy)
                    diaPath.lineTo(x, dy)
                }
            }

            drawPath(sysPath, color = systolicColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
            drawPath(diaPath, color = diastolicColor, style = Stroke(width = 5f, cap = StrokeCap.Round))

            ordered.forEachIndexed { i, rec ->
                val x = leftPad + i * stepX
                val sy = yFor(rec.systolicBp.toFloat())
                val dy = yFor(rec.diastolicBp.toFloat())
                drawCircle(color = Color.White, radius = 8f, center = Offset(x, sy))
                drawCircle(color = systolicColor, radius = 5.5f, center = Offset(x, sy))
                drawCircle(color = Color.White, radius = 8f, center = Offset(x, dy))
                drawCircle(color = diastolicColor, radius = 5.5f, center = Offset(x, dy))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Oldest: ${ordered.first().systolicBp}/${ordered.first().diastolicBp}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Latest: ${ordered.last().systolicBp}/${ordered.last().diastolicBp} mmHg",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun RiskTrendChart(
    assessments: List<RiskAssessment>,
    modifier: Modifier = Modifier
) {
    val ordered = remember(assessments) { assessments.take(8).reversed() }
    val tealColor = TealPrimary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    if (ordered.size < 2) {
        ChartPlaceholder("Complete 2+ assessments to visualize how your risk estimate changes over time.")
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = tealColor, label = "Estimated risk (%)")
            LegendDot(color = RiskModerate, label = "35% Moderate line")
            LegendDot(color = RiskHigh, label = "65% High line")
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val leftPad = 8f
            val rightPad = 8f
            val usableW = size.width - leftPad - rightPad
            val stepX = usableW / (ordered.size - 1)

            fun yFor(p: Float): Float = size.height - p.coerceIn(0f, 1f) * size.height

            drawLine(gridColor, Offset(leftPad, 0f), Offset(size.width - rightPad, 0f), 1.5f)
            drawLine(RiskHigh.copy(alpha = 0.4f), Offset(leftPad, yFor(0.65f)), Offset(size.width - rightPad, yFor(0.65f)), 2f)
            drawLine(RiskModerate.copy(alpha = 0.4f), Offset(leftPad, yFor(0.35f)), Offset(size.width - rightPad, yFor(0.35f)), 2f)
            drawLine(gridColor, Offset(leftPad, size.height), Offset(size.width - rightPad, size.height), 1.5f)

            val linePath = Path()
            val fillPath = Path()
            ordered.forEachIndexed { idx, rec ->
                val x = leftPad + idx * stepX
                val y = yFor(rec.riskProbability.toFloat())
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (idx == ordered.lastIndex) {
                    fillPath.lineTo(x, size.height)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(tealColor.copy(alpha = 0.25f), tealColor.copy(alpha = 0.02f))
                )
            )
            drawPath(linePath, color = tealColor, style = Stroke(width = 5f, cap = StrokeCap.Round))

            ordered.forEachIndexed { idx, rec ->
                val x = leftPad + idx * stepX
                val y = yFor(rec.riskProbability.toFloat())
                val dotColor = riskColorFor(rec.categoryEnum)
                drawCircle(color = Color.White, radius = 9f, center = Offset(x, y))
                drawCircle(color = dotColor, radius = 6f, center = Offset(x, y))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Earliest: ${(ordered.first().riskProbability * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Most recent: ${(ordered.last().riskProbability * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = riskColorFor(ordered.last().categoryEnum)
            )
        }
    }
}

@Composable
fun FactorContributionBars(
    contributions: List<FactorContribution>,
    modifier: Modifier = Modifier
) {
    val shown = remember(contributions) { contributions.take(7) }
    val maxAbs = remember(shown) { (shown.maxOfOrNull { abs(it.logOddsDelta) } ?: 1.0).coerceAtLeast(0.4) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        shown.forEach { factor ->
            val ratio = (abs(factor.logOddsDelta) / maxAbs).toFloat().coerceIn(0.06f, 1f)
            val barColor = if (factor.increasesRisk) RiskHigh else RiskLow
            val tagText = if (factor.increasesRisk) "Raises risk" else "Protective"

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${factor.label} · ${factor.detail}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tagText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = barColor
                    )
                }
                Spacer(Modifier.height(5.dp))
                val trackColor = MaterialTheme.colorScheme.outlineVariant
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                ) {
                    drawRoundRect(
                        color = trackColor,
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = barColor,
                        size = Size(size.width * ratio, size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(modifier = Modifier.size(10.dp), shape = CircleShape, color = color) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartPlaceholder(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
