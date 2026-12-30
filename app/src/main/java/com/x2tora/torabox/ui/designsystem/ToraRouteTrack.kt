package com.x2tora.torabox.ui.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme

/**
 * ToraBox signature detail: Route Track.
 * Completed segments draw solid, the current location is a ringed node,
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
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val safeTotal = totalSteps.coerceAtLeast(1)
    val clampedStep = currentStep.coerceIn(1, safeTotal)
    val targetFraction = if (safeTotal <= 1) 1f else (clampedStep - 1).toFloat() / (safeTotal - 1).toFloat()
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = ToraIrisTheme.motion.smoothFloat,
        label = "compactRouteFraction"
    )
    val trackRemaining = colors.trackEmpty
    val nodeCenterColor = if (colors.isDark) ToraIrisTheme.colors.surfaceElevated else ToraIrisTheme.colors.surfaceBase

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xxs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IrisText(
                text = "$clampedStep/$safeTotal · $stageName",
                style = typo.numericCaption,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (timestamp.isNotBlank()) {
                IrisText(
                    text = timestamp,
                    style = typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                    color = colors.contentTertiary,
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
            if (currentX > startX) {
                drawLine(
                    color = accentColor,
                    start = Offset(startX, y),
                    end = Offset(currentX, y),
                    strokeWidth = 3.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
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
            drawCircle(
                color = nodeCenterColor,
                radius = nodeOuter,
                center = Offset(currentX, y)
            )
            drawCircle(
                color = accentColor,
                radius = nodeOuter,
                center = Offset(currentX, y),
                style = Stroke(width = 2.6.dp.toPx())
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
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val safeActive = activeIndex.coerceIn(0, stages.lastIndex)
    val animatedActive by animateFloatAsState(
        targetValue = safeActive.toFloat(),
        animationSpec = ToraIrisTheme.motion.smoothFloat,
        label = "stageRouteActive"
    )
    val trackRemaining = colors.trackEmpty
    val nodeCenterColor = if (colors.isDark) ToraIrisTheme.colors.surfaceElevated else ToraIrisTheme.colors.surfaceBase

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .padding(horizontal = spacing.md)
        ) {
            val y = size.height / 2f
            val count = stages.size
            val stepX = if (count <= 1) 0f else size.width / (count - 1)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
            val activeX = animatedActive * stepX

            if (activeX < size.width) {
                drawLine(
                    color = trackRemaining,
                    start = Offset(activeX, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = dashEffect
                )
            }
            if (activeX > 0f) {
                drawLine(
                    color = accentColor,
                    start = Offset(0f, y),
                    end = Offset(activeX, y),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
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
                            color = nodeCenterColor,
                            radius = 7.8.dp.toPx(),
                            center = Offset(cx, y)
                        )
                        drawCircle(
                            color = accentColor,
                            radius = 7.8.dp.toPx(),
                            center = Offset(cx, y),
                            style = Stroke(width = 2.8.dp.toPx())
                        )
                        drawCircle(
                            color = accentColor,
                            radius = 3.5.dp.toPx(),
                            center = Offset(cx, y)
                        )
                    }
                    else -> {
                        drawCircle(
                            color = nodeCenterColor,
                            radius = 4.2.dp.toPx(),
                            center = Offset(cx, y)
                        )
                        drawCircle(
                            color = trackRemaining,
                            radius = 4.2.dp.toPx(),
                            center = Offset(cx, y),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.xs))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            stages.forEachIndexed { idx, label ->
                val isCurrent = idx == safeActive
                val isPast = idx < safeActive
                val isInspected = selectedIndex == idx
                val clickMod = if (onStageClick != null) {
                    val stageState = when {
                        isInspected && isCurrent -> "현재 단계, 상세 표시 중"
                        isInspected -> "상세 표시 중"
                        isCurrent -> "현재 단계"
                        isPast -> "완료됨"
                        else -> "진행 전"
                    }
                    Modifier
                        .clip(shapes.xs)
                        .background(if (isInspected) statusColors.accentSoft else Color.Transparent)
                        .semantics {
                            contentDescription = "${idx + 1}단계 $label"
                            stateDescription = stageState
                            selected = isInspected
                            role = Role.Button
                        }
                        .toraPressable(
                            onClick = { onStageClick(idx) },
                            pressedScale = 0.95f,
                            haptic = ToraHapticKind.Snap
                        )
                        .padding(vertical = spacing.xxs, horizontal = 2.dp)
                } else Modifier
                IrisText(
                    text = label,
                    style = typo.micro.copy(
                        fontWeight = if (isCurrent || isInspected) FontWeight.Bold else if (isPast) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = when {
                        isInspected -> colors.accentText
                        isCurrent -> accentColor
                        isPast -> colors.contentSecondary
                        else -> colors.contentTertiary
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).then(clickMod)
                )
            }
        }
    }
}
