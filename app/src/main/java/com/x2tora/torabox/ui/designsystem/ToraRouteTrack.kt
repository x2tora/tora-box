package com.x2tora.torabox.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ToraBox signature detail: Route Track.
 * Completed segments draw solid, the current location is a ringed node (zero glow),
 * and remaining segments draw as a calm dashed track.
 */
@Composable
fun ToraCompactRouteTrack(
    currentStep: Int,
    totalSteps: Int,
    stageName: String,
    timestamp: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val safeTotal = totalSteps.coerceAtLeast(1)
    val clampedStep = currentStep.coerceIn(1, safeTotal)
    val fraction = if (safeTotal <= 1) 1f else (clampedStep - 1).toFloat() / (safeTotal - 1).toFloat()
    val trackRemaining = colors.textMuted.copy(alpha = 0.28f)
    val surfaceColor = colors.surface

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BasicText(
                text = "$clampedStep/$safeTotal · $stageName",
                style = typo.labelMedium.copy(
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (timestamp.isNotBlank()) {
                BasicText(
                    text = timestamp,
                    style = typo.caption.copy(
                        color = colors.textMuted,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val y = size.height / 2f
            val nodeOuter = 6.2.dp.toPx()
            val nodeInner = 2.8.dp.toPx()
            val startX = nodeOuter
            val endX = size.width - nodeOuter
            val span = (endX - startX).coerceAtLeast(1f)
            val currentX = startX + span * fraction
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)

            // Remaining dashed line
            if (currentX < endX) {
                drawLine(
                    color = trackRemaining,
                    start = Offset(currentX, y),
                    end = Offset(endX, y),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = dashEffect
                )
            }
            // Completed solid line
            if (currentX > startX) {
                drawLine(
                    color = accentColor,
                    start = Offset(startX, y),
                    end = Offset(currentX, y),
                    strokeWidth = 3.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            // Waypoint milestone dots
            if (safeTotal in 2..6) {
                for (stepIdx in 0 until safeTotal) {
                    val stepFrac = stepIdx.toFloat() / (safeTotal - 1).toFloat()
                    val sx = startX + span * stepFrac
                    if (kotlin.math.abs(sx - currentX) < nodeOuter * 1.15f) continue
                    val reached = stepIdx < clampedStep
                    drawCircle(
                        color = if (reached) accentColor else trackRemaining,
                        radius = if (reached) 2.8.dp.toPx() else 2.4.dp.toPx(),
                        center = Offset(sx, y)
                    )
                }
            }
            // Active ringed node
            drawCircle(
                color = surfaceColor,
                radius = nodeOuter,
                center = Offset(currentX, y)
            )
            drawCircle(
                color = accentColor,
                radius = nodeOuter,
                center = Offset(currentX, y),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.6.dp.toPx())
            )
            drawCircle(
                color = accentColor,
                radius = nodeInner,
                center = Offset(currentX, y)
            )
        }
    }
}

@Composable
fun ToraStageRouteStepper(
    stages: List<String>,
    activeIndex: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onStageClick: ((Int) -> Unit)? = null
) {
    if (stages.isEmpty()) return
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val safeActive = activeIndex.coerceIn(0, stages.lastIndex)
    val trackRemaining = colors.textMuted.copy(alpha = 0.28f)
    val surfaceColor = colors.surface

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .padding(horizontal = 16.dp)
        ) {
            val y = size.height / 2f
            val count = stages.size
            val stepX = if (count <= 1) 0f else size.width / (count - 1)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)

            for (i in 0 until count - 1) {
                val x1 = i * stepX
                val x2 = (i + 1) * stepX
                val completed = i < safeActive
                drawLine(
                    color = if (completed) accentColor else trackRemaining,
                    start = Offset(x1, y),
                    end = Offset(x2, y),
                    strokeWidth = if (completed) 3.5.dp.toPx() else 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = if (completed) null else dashEffect
                )
            }

            for (i in 0 until count) {
                val cx = i * stepX
                when {
                    i < safeActive -> {
                        drawCircle(
                            color = accentColor,
                            radius = 4.6.dp.toPx(),
                            center = Offset(cx, y)
                        )
                    }
                    i == safeActive -> {
                        drawCircle(
                            color = surfaceColor,
                            radius = 7.8.dp.toPx(),
                            center = Offset(cx, y)
                        )
                        drawCircle(
                            color = accentColor,
                            radius = 7.8.dp.toPx(),
                            center = Offset(cx, y),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.8.dp.toPx())
                        )
                        drawCircle(
                            color = accentColor,
                            radius = 3.5.dp.toPx(),
                            center = Offset(cx, y)
                        )
                    }
                    else -> {
                        drawCircle(
                            color = surfaceColor,
                            radius = 4.2.dp.toPx(),
                            center = Offset(cx, y)
                        )
                        drawCircle(
                            color = trackRemaining,
                            radius = 4.2.dp.toPx(),
                            center = Offset(cx, y),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            stages.forEachIndexed { idx, label ->
                val isCurrent = idx == safeActive
                val isPast = idx < safeActive
                val isInspected = selectedIndex == idx
                val clickMod = if (onStageClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isInspected) colors.brandSoft else Color.Transparent)
                        .clickable { onStageClick(idx) }
                        .padding(vertical = 5.dp, horizontal = 2.dp)
                } else Modifier
                BasicText(
                    text = label,
                    style = typo.caption.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = if (isCurrent || isInspected) FontWeight.Bold else if (isPast) FontWeight.Medium else FontWeight.Normal,
                        color = when {
                            isInspected -> colors.brandTextOnSoft
                            isCurrent -> accentColor
                            isPast -> colors.textSecondary
                            else -> colors.textMuted
                        },
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).then(clickMod)
                )
            }
        }
    }
}
