package com.x2tora.torabox.ui.theme.iris

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.irisui.core.IrisTheme
import dev.irisui.effects.Backdrop
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.IrisHaptics
import dev.irisui.effects.LocalBackdrop
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.glass
import dev.irisui.effects.softShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ToraHapticKind {
    Tap,
    ToggleOn,
    ToggleOff,
    Tab,
    Snap,
    Confirm,
    Reject,
    LongPress
}

@Stable
class ToraHapticsController(
    private val iris: IrisHaptics,
    private val platform: HapticFeedback
) {
    fun perform(kind: ToraHapticKind) {
        when (kind) {
            ToraHapticKind.Tap -> iris.perform(IrisHaptic.Tap)
            ToraHapticKind.ToggleOn -> iris.perform(IrisHaptic.ToggleOn)
            ToraHapticKind.ToggleOff -> iris.perform(IrisHaptic.ToggleOff)
            ToraHapticKind.Tab -> iris.perform(IrisHaptic.Selection)
            ToraHapticKind.Snap -> {
                iris.perform(IrisHaptic.Tick)
                platform.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            ToraHapticKind.Confirm -> iris.perform(IrisHaptic.Confirm)
            ToraHapticKind.Reject -> iris.perform(IrisHaptic.Reject)
            ToraHapticKind.LongPress -> {
                iris.perform(IrisHaptic.LongPress)
                platform.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
}

@Composable
fun rememberToraHaptics(): ToraHapticsController {
    val iris = LocalColorOSHaptics.current
    val platform = LocalHapticFeedback.current
    return remember(iris, platform) { ToraHapticsController(iris, platform) }
}

/**
 * Interactive / Micro tier pressable modifier with SnappySpring scale,
 * subtle brightness/overlay feedback, and unified semantic haptics.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.toraPressable(
    onClick: (() -> Unit)?,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    haptic: ToraHapticKind? = ToraHapticKind.Tap,
    longPressHaptic: ToraHapticKind? = ToraHapticKind.LongPress,
    role: Role? = Role.Button,
    onLongClick: (() -> Unit)? = null,
    showOverlay: Boolean = true
): Modifier = composed {
    if (onClick == null && onLongClick == null) return@composed this
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = ToraIrisTheme.motion
    val overlayColor = IrisTheme.colors.pressOverlay
    val haptics = rememberToraHaptics()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = motion.snappyFloat,
        label = "toraPressScale"
    )
    val overlayAlpha by animateFloatAsState(
        targetValue = if (pressed && enabled && showOverlay) overlayColor.alpha * 0.55f else 0f,
        animationSpec = motion.snappyFloat,
        label = "toraPressOverlay"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (overlayAlpha > 0.002f) {
                drawRect(overlayColor.copy(alpha = overlayAlpha))
            }
        }
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = {
                if (haptic != null) haptics.perform(haptic)
                onClick?.invoke()
            },
            onLongClick = onLongClick?.let { callback ->
                {
                    if (longPressHaptic != null) haptics.perform(longPressHaptic)
                    callback()
                }
            }
        )
}

/**
 * Primary / Hero tier card: deeper ambient glow wash, crisp top-highlighted rim border,
 * and optional live Liquid Glass (enable [useGlass] only on static overlays, never inside scrolling lists).
 */
@Composable
fun ToraHeroCard(
    modifier: Modifier = Modifier,
    accentColor: Color = IrisTheme.colors.accent,
    shape: Shape = ToraIrisTheme.shapes.lg,
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(ToraIrisTheme.spacing.heroPadding),
    useGlass: Boolean = false,
    backdrop: Backdrop? = LocalBackdrop.current,
    onClick: (() -> Unit)? = null,
    haptic: ToraHapticKind = ToraHapticKind.Tap,
    content: @Composable ColumnScope.() -> Unit
) {
    val tc = ToraIrisTheme.colors
    val glow = tc.ambientGlow(accentColor)
    val base = containerColor ?: tc.surfaceElevated
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            androidx.compose.ui.graphics.lerp(base, accentColor, if (tc.isDark) 0.14f else 0.07f),
            base
        )
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            tc.heroTopHighlight,
            tc.hairlineBorder,
            tc.hairlineBorder.copy(alpha = tc.hairlineBorder.alpha * 0.45f)
        )
    )

    val shadowMod = if (!tc.isDark) {
        Modifier.softShadow(
            shape = shape,
            blur = 18.dp,
            color = glow.copy(alpha = 0.22f),
            offsetY = 6.dp
        )
    } else {
        Modifier.softShadow(
            shape = shape,
            blur = 18.dp,
            color = glow.copy(alpha = 0.30f),
            offsetY = 4.dp
        )
    }

    val surfaceMod = if (useGlass) {
        Modifier.glass(shape, GlassDefaults.popup(), backdrop)
    } else {
        Modifier.background(bgBrush, shape)
    }

    val clickMod = if (onClick != null) {
        Modifier.toraPressable(
            onClick = onClick,
            pressedScale = 0.98f,
            haptic = haptic
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(shadowMod)
            .clip(shape)
            .then(surfaceMod)
            .border(width = 0.75.dp, brush = rimBrush, shape = shape)
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Secondary / Container tier card: quiet Aquamorphic surface with 0.5dp hairline border,
 * continuous Squircle curvature, and optional SnappySpring press feedback.
 */
@Composable
fun ToraSurfaceCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    selected: Boolean = false,
    selectedAccent: Color = IrisTheme.colors.accent,
    containerColor: Color? = null,
    shape: Shape = ToraIrisTheme.shapes.lg,
    contentPadding: PaddingValues = PaddingValues(ToraIrisTheme.spacing.cardPadding),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    pressedScale: Float = 0.975f,
    haptic: ToraHapticKind? = ToraHapticKind.Tap,
    content: @Composable ColumnScope.() -> Unit
) {
    val tc = ToraIrisTheme.colors
    val bg = containerColor ?: if (elevated) tc.surfaceElevated else tc.surfaceBase
    val borderWidth = if (selected) 1.5.dp else 0.5.dp
    val borderColor = if (selected) selectedAccent else tc.hairlineBorder

    val shadowMod = if (!tc.isDark) {
        Modifier.softShadow(
            shape = shape,
            blur = 14.dp,
            color = Color.Black.copy(alpha = 0.05f),
            offsetY = 3.dp
        )
    } else {
        Modifier
    }

    val clickMod = if (onClick != null || onLongClick != null) {
        Modifier.toraPressable(
            onClick = onClick,
            onLongClick = onLongClick,
            pressedScale = pressedScale,
            haptic = haptic
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(shadowMod)
            .clip(shape)
            .background(bg, shape)
            .border(width = borderWidth, color = borderColor, shape = shape)
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun ToraSubtleHairline(
    modifier: Modifier = Modifier,
    start: Dp = 0.dp,
    end: Dp = 0.dp,
    thickness: Dp = 0.5.dp,
    color: Color = ToraIrisTheme.colors.dividerSubtle
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = start, end = end)
            .height(thickness)
            .background(color)
    )
}

/**
 * Noise-free grouped container card for settings, metadata, and detail sections.
 */
@Composable
fun ToraGroupedCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    shape: Shape = ToraIrisTheme.shapes.lg,
    content: @Composable ColumnScope.() -> Unit
) {
    val tc = ToraIrisTheme.colors
    val bg = if (elevated) tc.surfaceElevated else tc.surfaceBase
    val shadowMod = if (!tc.isDark) {
        Modifier.softShadow(
            shape = shape,
            blur = 12.dp,
            color = Color.Black.copy(alpha = 0.045f),
            offsetY = 2.dp
        )
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(shadowMod)
            .clip(shape)
            .background(bg, shape)
            .border(width = 0.5.dp, color = tc.hairlineBorder, shape = shape),
        content = content
    )
}

/**
 * Spring-physics AnimatedContent wrapper with subtle scale transition for state swaps
 * (empty states, error states, filter tabs, view modes).
 */
@Composable
fun <S> ToraStateTransition(
    targetState: S,
    modifier: Modifier = Modifier,
    label: String = "toraStateTransition",
    content: @Composable (S) -> Unit
) {
    val motion = ToraIrisTheme.motion
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            (fadeIn(motion.smoothFloat) + scaleIn(motion.smoothFloat, initialScale = 0.98f)) togetherWith
                (fadeOut(motion.snappyFloat) + scaleOut(motion.snappyFloat, targetScale = 0.98f))
        },
        modifier = modifier,
        label = label,
        content = { state -> content(state) }
    )
}

/**
 * Subtle one-shot staggered fade + upward slide for the initial visible items (index < 7).
 * Items beyond index 6 render immediately so fast scrolling never flickers.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    key: Any? = Unit
): Modifier = composed {
    if (index >= 7) return@composed this
    val motion = ToraIrisTheme.motion
    val distancePx = with(LocalDensity.current) { 12.dp.toPx() }
    val progress = remember(key) { Animatable(0f) }

    LaunchedEffect(key) {
        if (progress.value < 1f) {
            if (index > 0) delay(index.coerceAtMost(6) * 24L)
            launch {
                progress.animateTo(1f, motion.smoothFloat)
            }
        }
    }

    graphicsLayer {
        val p = progress.value.coerceIn(0f, 1.05f)
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * distancePx
    }
}
