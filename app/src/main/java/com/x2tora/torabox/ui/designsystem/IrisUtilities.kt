package com.x2tora.torabox.ui.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.ui.designsystem.icons.ToraIconSpec
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.tabular
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme

@Composable
fun ToraOdometerText(
    count: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    prefix: String = "",
    suffix: String = ""
) {
    val motion = ToraIrisTheme.motion
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            if (targetState >= initialState) {
                (slideInVertically(motion.snappyIntOffset) { it / 2 } +
                    fadeIn(motion.snappyFloat)) togetherWith
                    (slideOutVertically(motion.snappyIntOffset) { -it / 2 } +
                        fadeOut(motion.snappyFloat))
            } else {
                (slideInVertically(motion.snappyIntOffset) { -it / 2 } +
                    fadeIn(motion.snappyFloat)) togetherWith
                    (slideOutVertically(motion.snappyIntOffset) { it / 2 } +
                        fadeOut(motion.snappyFloat))
            }
        },
        modifier = modifier,
        label = "toraOdometer"
    ) { value ->
        IrisText(
            text = "$prefix$value$suffix",
            style = style.tabular(),
            color = color,
            maxLines = 1
        )
    }
}

fun Modifier.irisShimmer(active: Boolean = true): Modifier = composed {
    if (!active) return@composed this
    val colors = IrisTheme.colors
    val tc = ToraIrisTheme.colors
    val transition = rememberInfiniteTransition(label = "irisShimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "irisShimmerTranslate"
    )
    val base = if (tc.isDark) colors.surfaceVariant else colors.surfaceVariant.copy(alpha = 0.72f)
    val highlight = if (tc.isDark) lerp(colors.surfaceVariant, Color.White, 0.12f) else tc.surfaceBase
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate, 0f),
        end = Offset(translate + 320f, 160f)
    )
    this.background(brush)
}

@Composable
fun ShipmentCardSkeleton(modifier: Modifier = Modifier) {
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    ToraSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(spacing.cardPadding)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(shapes.sm)
                        .irisShimmer()
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(16.dp)
                            .clip(shapes.xs)
                            .irisShimmer()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(12.dp)
                            .clip(shapes.xs)
                            .irisShimmer()
                    )
                }
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(24.dp)
                        .clip(shapes.pill)
                        .irisShimmer()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(shapes.pill)
                    .irisShimmer()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(12.dp)
                    .clip(shapes.xs)
                    .irisShimmer()
            )
        }
    }
}

@Composable
fun TimelineEventSkeleton(modifier: Modifier = Modifier) {
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(shapes.pill)
                .irisShimmer()
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(14.dp)
                    .clip(shapes.xs)
                    .irisShimmer()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(12.dp)
                    .clip(shapes.xs)
                    .irisShimmer()
            )
        }
    }
}

@Composable
fun ToraStatusPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingToraIcon: ToraIconSpec? = null,
    minHeight: Dp = Dp.Unspecified,
    onClick: (() -> Unit)? = null
) {
    val shape = ToraIrisTheme.shapes.pill
    val spacing = ToraIrisTheme.spacing
    val typo = ToraIrisTheme.typography
    val minHeightMod = if (minHeight != Dp.Unspecified) Modifier.defaultMinSize(minHeight = minHeight) else Modifier
    val interactionMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .toraPressable(onClick = onClick, pressedScale = 0.96f, haptic = ToraHapticKind.Tap)
    } else {
        Modifier
            .clip(shape)
            .background(backgroundColor, shape)
    }
    Row(
        modifier = modifier
            .then(minHeightMod)
            .then(interactionMod)
            .padding(
                horizontal = if (onClick != null) spacing.sm else spacing.xs,
                vertical = spacing.xxs
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
    ) {
        if (leadingIcon != null) {
            IrisIcon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                size = 13.dp
            )
        } else if (leadingToraIcon != null) {
            ToraMonoIcon(
                icon = leadingToraIcon,
                contentDescription = null,
                tint = contentColor,
                size = 13.dp,
                secondaryAlpha = 0.4f
            )
        }
        IrisText(
            text = text,
            style = typo.numericCaption,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
