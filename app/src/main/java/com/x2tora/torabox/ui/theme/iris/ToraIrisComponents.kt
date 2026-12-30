package com.x2tora.torabox.ui.theme.iris

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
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

private data class ToraPressVisualElement(
    val interactionSource: MutableInteractionSource,
    val enabled: Boolean,
    val pressedScale: Float,
    val overlayColor: Color,
    val showOverlay: Boolean
) : ModifierNodeElement<ToraPressVisualNode>() {
    override fun create() = ToraPressVisualNode(
        interactionSource = interactionSource,
        enabled = enabled,
        pressedScale = pressedScale,
        overlayColor = overlayColor,
        showOverlay = showOverlay
    )

    override fun update(node: ToraPressVisualNode) {
        val sourceChanged = node.interactionSource !== interactionSource
        node.interactionSource = interactionSource
        node.enabled = enabled
        node.pressedScale = pressedScale
        node.overlayColor = overlayColor
        node.showOverlay = showOverlay
        if (!enabled) {
            node.reset()
        } else if (sourceChanged) {
            node.restartObserver()
        }
    }
}

private class ToraPressVisualNode(
    var interactionSource: MutableInteractionSource,
    var enabled: Boolean,
    var pressedScale: Float,
    var overlayColor: Color,
    var showOverlay: Boolean
) : Modifier.Node(), LayoutModifierNode, DrawModifierNode {
    private val scaleAnim = Animatable(1f)
    private val overlayAnim = Animatable(0f)
    private var observeJob: Job? = null
    private var animJob: Job? = null

    override fun onAttach() {
        restartObserver()
    }

    override fun onDetach() {
        observeJob?.cancel()
        animJob?.cancel()
        observeJob = null
        animJob = null
    }

    fun reset() {
        animJob?.cancel()
        animJob = coroutineScope.launch {
            launch { scaleAnim.snapTo(1f) }
            launch { overlayAnim.snapTo(0f) }
            invalidateDraw()
        }
    }

    fun restartObserver() {
        observeJob?.cancel()
        if (!isAttached) return
        observeJob = coroutineScope.launch {
            val activePresses = mutableSetOf<PressInteraction.Press>()
            interactionSource.interactions.collectLatest { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> if (enabled) activePresses.add(interaction)
                    is PressInteraction.Release -> activePresses.remove(interaction.press)
                    is PressInteraction.Cancel -> activePresses.remove(interaction.press)
                }
                val isPressed = enabled && activePresses.isNotEmpty()
                val targetScale = if (isPressed) pressedScale else 1f
                val targetOverlay = if (isPressed && showOverlay) overlayColor.alpha * 0.55f else 0f
                animJob?.cancel()
                animJob = coroutineScope.launch {
                    launch { scaleAnim.animateTo(targetScale, ToraIrisMotionDefaults.snappyFloat) }
                    launch { overlayAnim.animateTo(targetOverlay, ToraIrisMotionDefaults.snappyFloat) }
                }
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            val s = scaleAnim.value
            if (s != 1f) {
                placeable.placeWithLayer(0, 0) {
                    scaleX = s
                    scaleY = s
                }
            } else {
                placeable.place(0, 0)
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val a = overlayAnim.value
        if (a > 0.002f) {
            drawRect(overlayColor.copy(alpha = a))
        }
    }
}

/**
 * Interactive / Micro tier pressable modifier with zero-recomposition Modifier.Node
 * SnappySpring scale, subtle press overlay, and unified semantic haptics.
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
    val overlayColor = IrisTheme.colors.pressOverlay
    val haptics = rememberToraHaptics()

    this
        .then(
            ToraPressVisualElement(
                interactionSource = interactionSource,
                enabled = enabled,
                pressedScale = pressedScale,
                overlayColor = overlayColor,
                showOverlay = showOverlay
            )
        )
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
 * cached gradient brushes, and optional live Liquid Glass (enable [useGlass] only on static overlays).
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
    val topBorder = accentColor.copy(alpha = if (tc.isDark) 0.44f else 0.26f)
    val bottomBorder = accentColor.copy(alpha = if (tc.isDark) 0.14f else 0.08f)
    val shadowColor = accentColor.copy(alpha = if (tc.isDark) 0.16f else 0.10f)
    val bgBrush = remember(tc, containerColor, accentColor) {
        if (containerColor != null) {
            Brush.verticalGradient(
                colors = listOf(
                    lerp(containerColor, accentColor, if (tc.isDark) 0.14f else 0.08f),
                    containerColor
                )
            )
        } else {
            Brush.verticalGradient(colors = listOf(tc.heroGradientTop, tc.heroGradientBottom))
        }
    }
    val accentWash = remember(tc.isDark, accentColor, containerColor) {
        if (containerColor == null) {
            Brush.verticalGradient(
                0f to accentColor.copy(alpha = if (tc.isDark) 0.14f else 0.08f),
                0.55f to accentColor.copy(alpha = if (tc.isDark) 0.04f else 0.02f),
                1f to Color.Transparent
            )
        } else null
    }
    val rimBrush = remember(topBorder, tc.hairlineBorder, bottomBorder) {
        Brush.verticalGradient(
            0f to topBorder,
            0.45f to tc.hairlineBorder,
            1f to bottomBorder
        )
    }

    val shadowMod = Modifier.softShadow(
        shape = shape,
        blur = 20.dp,
        color = shadowColor,
        offsetY = 8.dp,
        cutOut = false
    )

    val surfaceMod = if (useGlass) {
        Modifier
            .glass(shape, GlassDefaults.popup(), backdrop)
            .border(width = 0.75.dp, brush = rimBrush, shape = shape)
    } else {
        Modifier.drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val borderStroke = Stroke(width = 0.75.dp.toPx() * 2f)
            onDrawWithContent {
                drawOutline(outline, brush = bgBrush)
                if (accentWash != null) {
                    drawOutline(outline, brush = accentWash)
                }
                drawContent()
                drawOutline(outline, brush = rimBrush, style = borderStroke)
            }
        }
    }

    val clickMod = if (onClick != null) {
        Modifier.toraPressable(
            onClick = onClick,
            pressedScale = 0.985f,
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
    val borderWidth = if (selected) 1.5.dp else 0.75.dp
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
    androidx.compose.foundation.layout.Box(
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
            .border(width = 0.75.dp, color = tc.hairlineBorder, shape = shape),
        content = content
    )
}

/**
 * Spring-physics AnimatedContent wrapper with subtle scale transition for state swaps.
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

private class StaggeredEntranceState(var played: Boolean = false)

private data class StaggeredEntranceElement(
    val index: Int,
    val state: StaggeredEntranceState
) : ModifierNodeElement<StaggeredEntranceNode>() {
    override fun create() = StaggeredEntranceNode(index, state)
    override fun update(node: StaggeredEntranceNode) {
        node.index = index
        node.state = state
    }
}

private class StaggeredEntranceNode(
    var index: Int,
    var state: StaggeredEntranceState
) : Modifier.Node(), LayoutModifierNode {
    private val progress = Animatable(if (state.played) 1f else 0f)
    private var job: Job? = null

    override fun onAttach() {
        if (state.played) {
            coroutineScope.launch { progress.snapTo(1f) }
            return
        }
        job?.cancel()
        job = coroutineScope.launch {
            if (index > 0) delay(index.coerceAtMost(6) * 24L)
            progress.animateTo(1f, ToraIrisMotionDefaults.smoothFloat)
            state.played = true
        }
    }

    override fun onDetach() {
        job?.cancel()
        job = null
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        val distancePx = 12.dp.toPx()
        return layout(placeable.width, placeable.height) {
            val p = progress.value
            if (p < 0.999f || progress.isRunning) {
                val clamped = p.coerceIn(0f, 1.05f)
                placeable.placeWithLayer(0, 0) {
                    alpha = clamped.coerceIn(0f, 1f)
                    translationY = (1f - clamped) * distancePx
                }
            } else {
                placeable.place(0, 0)
            }
        }
    }
}

/**
 * Subtle one-shot staggered fade + upward slide for the initial visible items (index < 7).
 * Uses a Modifier.Node that drops its hardware layer as soon as the entrance settles.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    key: Any? = Unit
): Modifier = composed {
    if (index >= 7) return@composed this
    val state = remember(key) { StaggeredEntranceState() }
    this.then(StaggeredEntranceElement(index, state))
}
