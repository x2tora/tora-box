package com.x2tora.torabox.ui.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraIconSpec
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// -----------------------------------------------------------------------------
// 1. Collapsing Large TopBar (MIUIX-inspired)
// -----------------------------------------------------------------------------

@Stable
class ToraTopBarScrollState(
    internal val maxCollapsePx: Float
) {
    var collapseOffsetPx by mutableFloatStateOf(0f)
        private set

    val collapsedFraction: Float
        get() = if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx).coerceIn(0f, 1f)

    suspend fun expand() {
        val anim = Animatable(collapseOffsetPx)
        anim.animateTo(0f, tween(ToraMotion.EnterMs, easing = ToraMotion.Easing)) {
            collapseOffsetPx = value
        }
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < 0f && collapseOffsetPx < maxCollapsePx) {
                val next = (collapseOffsetPx - available.y).coerceIn(0f, maxCollapsePx)
                val consumedY = collapseOffsetPx - next
                collapseOffsetPx = next
                return Offset(0f, consumedY)
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            if (available.y > 0f && collapseOffsetPx > 0f) {
                val next = (collapseOffsetPx - available.y).coerceIn(0f, maxCollapsePx)
                val consumedY = collapseOffsetPx - next
                collapseOffsetPx = next
                return Offset(0f, consumedY)
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberToraTopBarScrollState(collapseDistanceDp: Float = 44f): ToraTopBarScrollState {
    val maxPx = with(LocalDensity.current) { collapseDistanceDp.dp.toPx() }
    return remember(maxPx) { ToraTopBarScrollState(maxPx) }
}

@Composable
fun ToraCollapsingTopBar(
    title: String,
    scrollState: ToraTopBarScrollState,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val f = scrollState.collapsedFraction
    val titleSizeSp = (26f - (8f * f)).sp
    val topPad = (12f - (8f * f)).dp
    val bottomPad = (8f - (4f * f)).dp
    val barMinHeight = (56f - (6f * f)).dp
    val dividerAlpha = ((f - 0.65f) / 0.35f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = barMinHeight)
                .padding(start = 20.dp, end = 12.dp, top = topPad, bottom = bottomPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = title,
                style = typo.titleLarge.copy(
                    color = colors.textPrimary,
                    fontSize = titleSizeSp,
                    lineHeight = (32f - (8f * f)).sp,
                    letterSpacing = (-0.4f + (0.2f * f)).sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                content = actions
            )
        }
        ToraDivider(
            color = colors.border.copy(alpha = colors.border.alpha * dividerAlpha)
        )
    }
}

// -----------------------------------------------------------------------------
// 2. Elastic Vertical Overscroll (MIUIX/iOS rubber-band boundary feel)
// -----------------------------------------------------------------------------

fun Modifier.toraElasticOverscroll(
    allowTopBounce: Boolean = true,
    allowBottomBounce: Boolean = true,
    maxBounceDp: Float = 44f
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val maxPx = with(LocalDensity.current) { maxBounceDp.dp.toPx() }
    val offsetY = remember { Animatable(0f) }

    val connection = remember(allowTopBounce, allowBottomBounce, maxPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val cur = offsetY.value
                if (cur != 0f && source == NestedScrollSource.UserInput) {
                    val pullingBack = (cur > 0f && available.y < 0f) || (cur < 0f && available.y > 0f)
                    if (pullingBack) {
                        val next = if (cur > 0f) (cur + available.y).coerceAtLeast(0f)
                        else (cur + available.y).coerceAtMost(0f)
                        val consumed = next - cur
                        scope.launch { offsetY.snapTo(next) }
                        return Offset(0f, consumed)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    val canBounce = (available.y > 0f && allowTopBounce) ||
                        (available.y < 0f && allowBottomBounce)
                    if (canBounce) {
                        val cur = offsetY.value
                        val factor = (1f - (kotlin.math.abs(cur) / maxPx) * 0.65f).coerceIn(0.12f, 0.42f)
                        val next = (cur + available.y * factor).coerceIn(
                            if (allowBottomBounce) -maxPx else 0f,
                            if (allowTopBounce) maxPx else 0f
                        )
                        scope.launch { offsetY.snapTo(next) }
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (offsetY.value != 0f) {
                    offsetY.animateTo(0f, tween(ToraMotion.EnterMs, easing = ToraMotion.Easing))
                }
                return Velocity.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offsetY.value != 0f) {
                    offsetY.animateTo(0f, tween(ToraMotion.EnterMs, easing = ToraMotion.Easing))
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer { translationY = offsetY.value }
}

// -----------------------------------------------------------------------------
// 3. Animated Odometer Counter
// -----------------------------------------------------------------------------

@Composable
fun ToraOdometerText(
    count: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = ""
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            if (targetState >= initialState) {
                (slideInVertically(tween(180, easing = ToraMotion.Easing)) { it / 2 } +
                    fadeIn(tween(150))) togetherWith
                    (slideOutVertically(tween(180, easing = ToraMotion.Easing)) { -it / 2 } +
                        fadeOut(tween(120)))
            } else {
                (slideInVertically(tween(180, easing = ToraMotion.Easing)) { -it / 2 } +
                    fadeIn(tween(150))) togetherWith
                    (slideOutVertically(tween(180, easing = ToraMotion.Easing)) { it / 2 } +
                        fadeOut(tween(120)))
            }
        },
        modifier = modifier,
        label = "toraOdometer"
    ) { value ->
        BasicText(
            text = "$prefix$value$suffix",
            style = style.copy(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
}

// -----------------------------------------------------------------------------
// 4. Anchored Context Dropdown Menu (in-place MIUIX-style popup)
// -----------------------------------------------------------------------------

fun Modifier.toraPressScale(
    pressed: Boolean,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 520f
        ),
        label = "toraPressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun ToraAnchoredMenu(
    expanded: Boolean,
    items: List<String>,
    selectedIndex: Int,
    onDismissRequest: () -> Unit,
    onSelect: (Int) -> Unit,
    alignment: Alignment = Alignment.TopStart,
    offsetYDp: Float = 44f,
    destructiveIndices: Set<Int> = emptySet()
) {
    var anchorWindowPos by remember { mutableStateOf(IntOffset.Zero) }
    var anchorSize by remember { mutableStateOf(IntSize.Zero) }

    // Invisible anchor marker measuring exact window position at the call site
    Box(
        modifier = Modifier
            .size(0.dp)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                anchorWindowPos = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                anchorSize = coords.size
            }
    )

    var isMounted by remember { mutableStateOf(expanded) }
    val progress = remember { Animatable(if (expanded) 1f else 0f) }

    LaunchedEffect(expanded) {
        if (expanded) {
            isMounted = true
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f)
            )
        } else if (isMounted) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 160, easing = ToraMotion.Easing)
            )
            isMounted = false
        }
    }

    if (!isMounted) return

    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val density = LocalDensity.current
    val yOffsetPx = with(density) { offsetYDp.dp.roundToPx() }
    val edgeMarginPx = with(density) { 12.dp.roundToPx() }

    var popupSize by remember { mutableStateOf(IntSize.Zero) }
    var popupWindowOrigin by remember { mutableStateOf(IntOffset.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    val fullScreenProvider = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset = IntOffset.Zero
        }
    }

    Popup(
        popupPositionProvider = fullScreenProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            clippingEnabled = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInWindow()
                    popupWindowOrigin = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                    popupSize = coords.size
                }
        ) {
            // Full-screen dimmed scrim synced with spring/exit progress
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f * progress.value.coerceIn(0f, 1f)))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest
                    )
            )

            val localAnchorX = anchorWindowPos.x - popupWindowOrigin.x
            val localAnchorY = anchorWindowPos.y - popupWindowOrigin.y + yOffsetPx
            val rawX = if (alignment == Alignment.TopEnd) {
                localAnchorX + anchorSize.width - menuSize.width
            } else {
                localAnchorX
            }
            val maxX = (popupSize.width - menuSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val maxY = (popupSize.height - menuSize.height - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val clampedX = if (popupSize.width > 0 && menuSize.width > 0) {
                rawX.coerceIn(edgeMarginPx, maxX)
            } else rawX.coerceAtLeast(0)
            val clampedY = if (popupSize.height > 0 && menuSize.height > 0) {
                localAnchorY.coerceIn(edgeMarginPx, maxY)
            } else localAnchorY.coerceAtLeast(0)

            val origin = if (alignment == Alignment.TopEnd) {
                TransformOrigin(1f, 0f)
            } else {
                TransformOrigin(0f, 0f)
            }

            Column(
                modifier = Modifier
                    .offset { IntOffset(clampedX, clampedY) }
                    .onSizeChanged { menuSize = it }
                    .graphicsLayer {
                        val p = progress.value.coerceIn(0f, 1.05f)
                        val s = 0.88f + (0.12f * p)
                        scaleX = s
                        scaleY = s
                        alpha = progress.value.coerceIn(0f, 1f)
                        transformOrigin = origin
                    }
                    .widthIn(min = 176.dp, max = 260.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = ToraShapes.control,
                        ambientColor = Color.Black.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.18f)
                    )
                    .clip(ToraShapes.control)
                    .background(colors.surface, ToraShapes.control)
                    .border(1.dp, colors.border, ToraShapes.control)
                    .padding(vertical = 4.dp)
            ) {
                items.forEachIndexed { idx, label ->
                    val isSelected = idx == selectedIndex
                    val isDestructive = idx in destructiveIndices
                    val textColor = when {
                        isDestructive -> colors.statusError
                        isSelected -> colors.brandTextOnSoft
                        else -> colors.textPrimary
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .background(if (isSelected && !isDestructive) colors.brandSoft.copy(alpha = 0.6f) else Color.Transparent)
                            .clickable {
                                onDismissRequest()
                                onSelect(idx)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicText(
                            text = label,
                            style = typo.bodyMedium.copy(
                                color = textColor,
                                fontWeight = if (isSelected || isDestructive) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        if (isSelected) {
                            ToraDuotoneIcon(
                                icon = SolarBoldDuotoneIcons.Check,
                                contentDescription = "선택됨",
                                size = 18.dp
                            )
                        }
                    }
                    if (idx < items.lastIndex) {
                        ToraDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 5. Shimmer Skeleton Loading (pure Compose Foundation, neutral palette)
// -----------------------------------------------------------------------------

fun Modifier.toraShimmer(active: Boolean = true): Modifier = composed {
    if (!active) return@composed this
    val colors = ToraTheme.colors
    val transition = rememberInfiniteTransition(label = "toraShimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "toraShimmerTranslate"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            colors.surfaceMuted,
            colors.surface,
            colors.surfaceMuted
        ),
        start = Offset(translate, 0f),
        end = Offset(translate + 320f, 160f)
    )
    this.background(brush)
}

@Composable
fun ShipmentCardSkeleton(modifier: Modifier = Modifier) {
    ToraCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(ToraShapes.control)
                        .toraShimmer()
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .toraShimmer()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .toraShimmer()
                    )
                }
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(24.dp)
                        .clip(ToraShapes.badge)
                        .toraShimmer()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .toraShimmer()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .toraShimmer()
            )
        }
    }
}

@Composable
fun TimelineEventSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .toraShimmer()
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .toraShimmer()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .toraShimmer()
            )
        }
    }
}

// -----------------------------------------------------------------------------
// 6. Floating Multi-Select Action Bar (MIUIX-inspired spring bottom dock)
// -----------------------------------------------------------------------------

@Composable
fun ToraFloatingSelectionBar(
    selectedCount: Int,
    allSelected: Boolean,
    archiveLabel: String,
    showPinAction: Boolean,
    onToggleSelectAll: () -> Unit,
    onPinSelected: () -> Unit,
    onArchiveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExitSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val hasSelection = selectedCount > 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.14f)
                )
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface, RoundedCornerShape(24.dp))
                .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToraIconButton(onClick = onExitSelection, size = 36.dp) {
                ToraMonoIcon(
                    icon = SolarBoldDuotoneIcons.Close,
                    contentDescription = "선택 취소",
                    tint = colors.textSecondary,
                    size = 18.dp
                )
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ToraOdometerText(
                    count = selectedCount,
                    style = typo.titleSmall.copy(
                        color = colors.brandTextOnSoft,
                        fontWeight = FontWeight.Bold
                    )
                )
                BasicText(
                    text = "건 선택",
                    style = typo.labelMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(6.dp))
                ToraBadge(
                    text = if (allSelected) "해제" else "전체",
                    backgroundColor = colors.surfaceMuted,
                    contentColor = colors.textSecondary,
                    onClick = onToggleSelectAll
                )
            }
            if (showPinAction) {
                FloatingBarAction(
                    icon = SolarBoldDuotoneIcons.Pin,
                    label = "고정",
                    tint = colors.textPrimary,
                    enabled = hasSelection,
                    onClick = onPinSelected
                )
            }
            FloatingBarAction(
                icon = ToraCustomIcons.ArchiveBox,
                label = archiveLabel,
                tint = colors.brandTextOnSoft,
                enabled = hasSelection,
                onClick = onArchiveSelected
            )
            FloatingBarAction(
                icon = SolarBoldDuotoneIcons.Delete,
                label = "삭제",
                tint = colors.statusError,
                enabled = hasSelection,
                onClick = onDeleteSelected
            )
        }
    }
}

@Composable
private fun FloatingBarAction(
    icon: ToraIconSpec,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val typo = ToraTheme.typography
    Column(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToraMonoIcon(
            icon = icon,
            contentDescription = label,
            tint = tint,
            size = 18.dp
        )
        BasicText(
            text = label,
            style = typo.caption.copy(
                color = tint,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp
            ),
            maxLines = 1
        )
    }
}
