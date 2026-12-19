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
import androidx.compose.ui.graphics.PathEffect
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
import kotlin.math.cos
import kotlin.math.sin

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
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "risk_gauge_anim"
    )
    val accentColor = riskColorFor(category)
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size).padding(strokeWidth / 2)) {
            val sweep = 240f
            val start = 150f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = (this.size.minDimension / 2f)
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)

            // Subtle inner tinted radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.10f), Color.Transparent),
                    center = center,
                    radius = radius * 0.92f
                ),
                radius = radius * 0.92f,
                center = center
            )

            // Subtle outer clinical tick marks
            val tickCount = 24
            for (i in 0..tickCount) {
                val angleDeg = start + (sweep * i / tickCount)
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val outerR = radius + strokeWidth.toPx() * 0.36f
                val innerR = radius + strokeWidth.toPx() * 0.18f
                val isMajor = i % 6 == 0
                drawLine(
                    color = if (isMajor) trackColor.copy(alpha = 0.95f) else trackColor.copy(alpha = 0.55f),
                    start = Offset(
                        center.x + (innerR * cos(angleRad)).toFloat(),
                        center.y + (innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        center.x + ((if (isMajor) outerR + 3f else outerR) * cos(angleRad)).toFloat(),
                        center.y + ((if (isMajor) outerR + 3f else outerR) * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 2.5f else 1.5f,
                    cap = StrokeCap.Round
                )
            }

            // Track arc
            drawArc(
                color = trackColor.copy(alpha = 0.7f),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                style = stroke
            )

            // Active progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(RiskLow, RiskModerate, accentColor, accentColor)
                ),
                startAngle = start,
                sweepAngle = sweep * animatedProgress,
                useCenter = false,
                style = stroke
            )

            // Glowing tip indicator dot
            val tipAngle = Math.toRadians((start + sweep * animatedProgress).toDouble())
            val tipCenter = Offset(
                center.x + (radius * cos(tipAngle)).toFloat(),
                center.y + (radius * sin(tipAngle)).toFloat()
            )
            drawCircle(color = Color.White, radius = strokeWidth.toPx() * 0.36f, center = tipCenter)
            drawCircle(color = accentColor, radius = strokeWidth.toPx() * 0.22f, center = tipCenter)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(animatedProgress * 100f).toInt()}%",
                style = if (size >= 150.dp) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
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
fun RiskSpectrumBar(
    probability: Double,
    modifier: Modifier = Modifier
) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(probability) { target = probability.toFloat().coerceIn(0.02f, 0.98f) }
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "risk_spectrum_marker"
    )
    val markerColor = when {
        probability >= 0.65 -> RiskHigh
        probability >= 0.35 -> RiskModerate
        else -> RiskLow
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val barTop = 6.dp.toPx()
            val barHeight = 8.dp.toPx()
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to RiskLow,
                        0.34f to RiskLow,
                        0.36f to RiskModerate,
                        0.64f to RiskModerate,
                        0.66f to RiskHigh,
                        1.0f to RiskHigh
                    )
                ),
                topLeft = Offset(0f, barTop),
                size = Size(size.width, barHeight),
                cornerRadius = corner
            )

            // Threshold divider ticks at 35% and 65%
            listOf(0.35f, 0.65f).forEach { mark ->
                val mx = size.width * mark
                drawLine(
                    color = Color.White,
                    start = Offset(mx, barTop - 1f),
                    end = Offset(mx, barTop + barHeight + 1f),
                    strokeWidth = 3f
                )
            }

            // Patient marker pill
            val x = (size.width * animated).coerceIn(10f, size.width - 10f)
            drawCircle(color = Color.White, radius = 9.dp.toPx(), center = Offset(x, barTop + barHeight / 2f))
            drawCircle(color = markerColor, radius = 5.5.dp.toPx(), center = Offset(x, barTop + barHeight / 2f))
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Low (<35%)", style = MaterialTheme.typography.labelSmall, color = RiskLow, fontWeight = FontWeight.Medium)
            Text("Moderate (35–64%)", style = MaterialTheme.typography.labelSmall, color = RiskModerate, fontWeight = FontWeight.Medium)
            Text("High (≥65%)", style = MaterialTheme.typography.labelSmall, color = RiskHigh, fontWeight = FontWeight.Medium)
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
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = systolicColor, label = "Systolic")
            LegendDot(color = diastolicColor, label = "Diastolic")
            LegendDot(color = RiskLow, label = "120 target")
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val minVal = 50f
            val maxVal = (ordered.maxOf { it.systolicBp }.toFloat() + 18f).coerceAtLeast(160f)
            val range = (maxVal - minVal).coerceAtLeast(1f)
            val leftPad = 10f
            val rightPad = 10f
            val usableW = size.width - leftPad - rightPad
            val stepX = usableW / (ordered.size - 1)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

            fun yFor(v: Float): Float = size.height - ((v - minVal) / range) * size.height

            // Grid lines
            repeat(4) { i ->
                val y = size.height * (i / 3f)
                drawLine(gridColor.copy(alpha = 0.7f), Offset(leftPad, y), Offset(size.width - rightPad, y), 1.5f)
            }

            // 120 mmHg healthy systolic target reference line
            val targetY = yFor(120f)
            drawLine(
                color = RiskLow.copy(alpha = 0.55f),
                start = Offset(leftPad, targetY),
                end = Offset(size.width - rightPad, targetY),
                strokeWidth = 2f,
                pathEffect = dashEffect
            )

            val sysPts = ordered.mapIndexed { i, rec -> Offset(leftPad + i * stepX, yFor(rec.systolicBp.toFloat())) }
            val diaPts = ordered.mapIndexed { i, rec -> Offset(leftPad + i * stepX, yFor(rec.diastolicBp.toFloat())) }

            val sysPath = buildSmoothPath(sysPts)
            val diaPath = buildSmoothPath(diaPts)

            // Soft area fill under systolic curve
            val sysFill = Path().apply {
                addPath(sysPath)
                lineTo(sysPts.last().x, size.height)
                lineTo(sysPts.first().x, size.height)
                close()
            }
            drawPath(
                sysFill,
                brush = Brush.verticalGradient(listOf(systolicColor.copy(alpha = 0.14f), Color.Transparent))
            )

            drawPath(sysPath, color = systolicColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
            drawPath(diaPath, color = diastolicColor, style = Stroke(width = 5f, cap = StrokeCap.Round))

            sysPts.forEach { pt ->
                drawCircle(color = Color.White, radius = 9f, center = pt)
                drawCircle(color = systolicColor, radius = 5.5f, center = pt)
            }
            diaPts.forEach { pt ->
                drawCircle(color = Color.White, radius = 9f, center = pt)
                drawCircle(color = diastolicColor, radius = 5.5f, center = pt)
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
            LegendDot(color = tealColor, label = "Risk (%)")
            LegendDot(color = RiskModerate, label = "35% Mod")
            LegendDot(color = RiskHigh, label = "65% High")
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val leftPad = 10f
            val rightPad = 10f
            val usableW = size.width - leftPad - rightPad
            val stepX = usableW / (ordered.size - 1)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

            fun yFor(p: Float): Float = size.height - p.coerceIn(0f, 1f) * size.height

            drawLine(gridColor.copy(alpha = 0.7f), Offset(leftPad, 0f), Offset(size.width - rightPad, 0f), 1.5f)
            drawLine(RiskHigh.copy(alpha = 0.48f), Offset(leftPad, yFor(0.65f)), Offset(size.width - rightPad, yFor(0.65f)), 2f, pathEffect = dashEffect)
            drawLine(RiskModerate.copy(alpha = 0.48f), Offset(leftPad, yFor(0.35f)), Offset(size.width - rightPad, yFor(0.35f)), 2f, pathEffect = dashEffect)
            drawLine(gridColor.copy(alpha = 0.7f), Offset(leftPad, size.height), Offset(size.width - rightPad, size.height), 1.5f)

            val pts = ordered.mapIndexed { idx, rec ->
                Offset(leftPad + idx * stepX, yFor(rec.riskProbability.toFloat()))
            }
            val linePath = buildSmoothPath(pts)
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, size.height)
                lineTo(pts.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(tealColor.copy(alpha = 0.26f), tealColor.copy(alpha = 0.01f))
                )
            )
            drawPath(linePath, color = tealColor, style = Stroke(width = 5.5f, cap = StrokeCap.Round))

            pts.forEachIndexed { idx, pt ->
                val dotColor = riskColorFor(ordered[idx].categoryEnum)
                drawCircle(color = dotColor.copy(alpha = 0.18f), radius = 15f, center = pt)
                drawCircle(color = Color.White, radius = 9.5f, center = pt)
                drawCircle(color = dotColor, radius = 6f, center = pt)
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
fun EcgPulseDecoration(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height * 0.56f
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, midY)
            lineTo(w * 0.22f, midY)
            lineTo(w * 0.27f, midY - h * 0.12f)
            lineTo(w * 0.31f, midY)
            lineTo(w * 0.36f, midY)
            lineTo(w * 0.39f, midY + h * 0.14f)
            lineTo(w * 0.44f, midY - h * 0.42f)
            lineTo(w * 0.49f, midY + h * 0.26f)
            lineTo(w * 0.53f, midY)
            lineTo(w * 0.62f, midY)
            lineTo(w * 0.68f, midY - h * 0.16f)
            lineTo(w * 0.74f, midY)
            lineTo(w, midY)
        }
        drawPath(path, color = color, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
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
                        .height(9.dp)
                ) {
                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.7f),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(barColor.copy(alpha = 0.78f), barColor)
                        ),
                        size = Size(size.width * ratio, size.height),
                        cornerRadius = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())
                    )
                }
            }
        }
    }
}

private fun buildSmoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
    return path
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(modifier = Modifier.size(9.dp), shape = CircleShape, color = color) {}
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
