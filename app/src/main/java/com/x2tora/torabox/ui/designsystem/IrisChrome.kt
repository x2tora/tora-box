package com.x2tora.torabox.ui.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.Backdrop
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.LocalBackdrop
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.buttonRim
import dev.irisui.effects.glass
import dev.irisui.effects.irisClickable
import dev.irisui.effects.softShadow
import dev.irisui.effects.touchGlow
import dev.irisui.effects.touchMotion
import kotlinx.coroutines.launch

/**
 * Returns a smooth pixel scroll offset for compact headers and progressive top-bar blur,
 * skipping any leading 0px-height item (such as a collapsed AnimatedVisibility search bar).
 */
fun LazyListState.smoothHeaderScrollPx(): Float {
    val visible = layoutInfo.visibleItemsInfo
    val firstNonZero = visible.firstOrNull { it.size > 0 } ?: return 0f
    return if (firstNonZero.index <= 1) {
        (-firstNonZero.offset).coerceAtLeast(0).toFloat()
    } else {
        10_000f
    }
}

/**
 * Zero-recomposition compact single-row collapsing glass header with a scroll-linked 0.5dp bottom hairline.
 * Height collapses in the layout phase and title scales on GPU without re-shaping glyphs.
 */
@Composable
fun IrisCollapsingTopBar(
    title: String,
    scrollPx: () -> Float,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val density = LocalDensity.current
    val spacing = ToraIrisTheme.spacing
    val hairlineColor = ToraIrisTheme.colors.hairlineBorder
    val collapseRangePx = with(density) { 48.dp.toPx() }
    val expandedHeightPx = with(density) { 62.dp.roundToPx() }
    val collapsedHeightPx = with(density) { 52.dp.roundToPx() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val f = (scrollPx() / collapseRangePx).coerceIn(0f, 1f)
                val h = (expandedHeightPx - (expandedHeightPx - collapsedHeightPx) * f).toInt()
                val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                layout(placeable.width, h) {
                    placeable.place(0, 0)
                }
            }
            .drawBehind {
                val f = (scrollPx() / collapseRangePx).coerceIn(0f, 1f)
                if (f > 0.02f) {
                    val strokePx = 0.5.dp.toPx()
                    drawLine(
                        color = hairlineColor.copy(alpha = hairlineColor.alpha * f),
                        start = Offset(0f, size.height - strokePx / 2f),
                        end = Offset(size.width, size.height - strokePx / 2f),
                        strokeWidth = strokePx
                    )
                }
            }
            .padding(start = spacing.lg, end = spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IrisText(
            text = title,
            style = ToraIrisTheme.typography.display,
            color = IrisTheme.colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    val f = (scrollPx() / collapseRangePx).coerceIn(0f, 1f)
                    val s = 1f - (1f - 18f / 26f) * f
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            content = actions
        )
    }
}

/**
 * Compact 3-slot balanced bottom navigation bar (배송 | + 등록 | 보관함)
 * rendered inside a single Aquamorphic floating glass pill with a zero-layout-cost
 * spring-gliding active tab capsule indicator drawn in the draw phase.
 */
@Composable
fun IrisToraBottomBar(
    selectedTab: Int,
    outForDeliveryCount: Int,
    onSelectHome: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onSelectArchive: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current
) {
    val colors = IrisTheme.colors
    val tc = ToraIrisTheme.colors
    val typo = ToraIrisTheme.typography
    val motion = ToraIrisTheme.motion
    val shape = ToraIrisTheme.shapes.pill
    val haptics = rememberToraHaptics()

    val homeSelected = selectedTab == 0
    val archiveSelected = selectedTab == 1

    val homeTint by animateColorAsState(
        targetValue = if (homeSelected) colors.content else colors.contentVariant,
        animationSpec = motion.smoothColor,
        label = "homeNavTint"
    )
    val archiveTint by animateColorAsState(
        targetValue = if (archiveSelected) colors.content else colors.contentVariant,
        animationSpec = motion.smoothColor,
        label = "archiveNavTint"
    )

    var homeBounds by remember { mutableStateOf<Rect?>(null) }
    var archiveBounds by remember { mutableStateOf<Rect?>(null) }
    val targetBounds = if (homeSelected) homeBounds else archiveBounds

    val indicatorX = remember { Animatable(-1f) }
    val indicatorW = remember { Animatable(0f) }

    LaunchedEffect(homeSelected, targetBounds) {
        val target = targetBounds ?: return@LaunchedEffect
        if (indicatorX.value < 0f) {
            indicatorX.snapTo(target.left)
            indicatorW.snapTo(target.width)
        } else {
            launch { indicatorX.animateTo(target.left, motion.smoothFloat) }
            launch { indicatorW.animateTo(target.width, motion.smoothFloat) }
        }
    }

    val centerBrush = remember(colors.accent) {
        Brush.verticalGradient(
            listOf(lerp(colors.accent, Color.White, 0.06f), lerp(colors.accent, Color.White, 0.16f))
        )
    }
    val indicatorColor = if (tc.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 248.dp, max = 276.dp)
                .fillMaxWidth(0.76f)
                .height(58.dp)
                .then(
                    if (!colors.isDark) {
                        Modifier.softShadow(
                            shape = shape,
                            blur = 16.dp,
                            color = Color.Black.copy(alpha = 0.09f),
                            offsetY = 4.dp
                        )
                    } else {
                        Modifier
                    }
                )
                .glass(shape, GlassDefaults.bottomBar(), backdrop)
                .clip(shape)
                .border(width = 0.5.dp, color = tc.hairlineBorder, shape = shape)
                .touchGlow(strength = 0.12f, radius = 110.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .drawBehind {
                        val w = indicatorW.value
                        val x = indicatorX.value
                        if (w > 1f && x >= 0f) {
                            val outline = shape.createOutline(Size(w, size.height), layoutDirection, this)
                            translate(left = x, top = 0f) {
                                drawOutline(outline, color = indicatorColor)
                                drawOutline(
                                    outline,
                                    color = tc.hairlineBorder,
                                    style = Stroke(width = 0.5.dp.toPx())
                                )
                            }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInParent()
                                if (b != homeBounds) homeBounds = b
                            }
                            .touchMotion(
                                shape = shape,
                                dragAxes = TouchDragAxes.None,
                                claimAxes = TouchDragAxes.None,
                                highlightAlpha = 0f
                            )
                            .clip(shape)
                            .irisClickable(
                                onClick = {
                                    haptics.perform(ToraHapticKind.Tab)
                                    onSelectHome()
                                },
                                role = Role.Tab
                            ),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            IrisIcon(
                                imageVector = SolarBoldDuotoneIcons.ParcelBox.vector,
                                contentDescription = "배송",
                                tint = homeTint,
                                size = 21.dp
                            )
                            if (outForDeliveryCount > 0) {
                                val badgeLabel = if (outForDeliveryCount > 99) "99+" else outForDeliveryCount.toString()
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 9.dp, y = (-4).dp)
                                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                        .background(colors.destructiveContainer, shape)
                                        .padding(horizontal = if (badgeLabel.length > 1) 4.dp else 0.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IrisText(
                                        text = badgeLabel,
                                        style = typo.numericMicro,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(1.dp))
                        IrisText(
                            text = "배송",
                            style = typo.numericMicro.copy(
                                fontWeight = if (homeSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = homeTint,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .touchMotion(
                                shape = shape,
                                dragAxes = TouchDragAxes.None,
                                claimAxes = TouchDragAxes.None,
                                highlightAlpha = 0f
                            )
                            .clip(shape)
                            .background(centerBrush)
                            .buttonRim(shape, 0.30f)
                            .touchGlow(strength = 0.24f, radius = 64.dp)
                            .irisClickable(
                                onClick = {
                                    haptics.perform(ToraHapticKind.Tap)
                                    onOpenQuickAdd()
                                },
                                role = Role.Button
                            )
                            .padding(horizontal = ToraIrisTheme.spacing.md),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ToraIrisTheme.spacing.xxs)
                        ) {
                            IrisIcon(
                                imageVector = SolarBoldDuotoneIcons.Add.vector,
                                contentDescription = null,
                                tint = colors.onAccent,
                                size = 18.dp
                            )
                            IrisText(
                                text = "등록",
                                style = typo.label,
                                color = colors.onAccent,
                                maxLines = 1
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInParent()
                                if (b != archiveBounds) archiveBounds = b
                            }
                            .touchMotion(
                                shape = shape,
                                dragAxes = TouchDragAxes.None,
                                claimAxes = TouchDragAxes.None,
                                highlightAlpha = 0f
                            )
                            .clip(shape)
                            .irisClickable(
                                onClick = {
                                    haptics.perform(ToraHapticKind.Tab)
                                    onSelectArchive()
                                },
                                role = Role.Tab
                            ),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IrisIcon(
                            imageVector = SolarBoldDuotoneIcons.ArchiveBox.vector,
                            contentDescription = "보관함",
                            tint = archiveTint,
                            size = 21.dp
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        IrisText(
                            text = "보관함",
                            style = typo.numericMicro.copy(
                                fontWeight = if (archiveSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = archiveTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Multi-select floating glass pill keeping all actions visible at once
 * (선택 건수 · 전체/해제 · 고정 · 보관/복원 · 삭제) with hairline rim & haptics.
 */
@Composable
fun IrisSelectionBar(
    selectedCount: Int,
    allSelected: Boolean,
    archiveLabel: String,
    showPinAction: Boolean,
    onToggleSelectAll: () -> Unit,
    onPinSelected: () -> Unit,
    onArchiveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExitSelection: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current
) {
    val colors = IrisTheme.colors
    val tc = ToraIrisTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val statusColors = ToraStatusTheme.colors
    val shape = ToraIrisTheme.shapes.pill
    val hasSelection = selectedCount > 0
    val haptics = rememberToraHaptics()

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(58.dp)
                .then(
                    if (!colors.isDark) {
                        Modifier.softShadow(
                            shape = shape,
                            blur = 16.dp,
                            color = Color.Black.copy(alpha = 0.09f),
                            offsetY = 4.dp
                        )
                    } else {
                        Modifier
                    }
                )
                .glass(shape, GlassDefaults.bottomBar(), backdrop)
                .clip(shape)
                .border(width = 0.5.dp, color = tc.hairlineBorder, shape = shape)
                .padding(start = spacing.xs, end = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
        ) {
            IrisIconButton(
                icon = SolarBoldDuotoneIcons.Close.vector,
                onClick = {
                    haptics.perform(ToraHapticKind.Tap)
                    onExitSelection()
                },
                contentDescription = "선택 취소",
                style = IconButtonStyle.Plain,
                size = 34.dp,
                tint = colors.contentSecondary
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
            ) {
                ToraOdometerText(
                    count = selectedCount,
                    style = typo.numericTitle,
                    color = colors.accentText
                )
                IrisText(
                    text = "건",
                    style = typo.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.content,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.widthIn(min = spacing.xxs))
                ToraStatusPill(
                    text = if (allSelected) "해제" else "전체",
                    backgroundColor = statusColors.accentSoft,
                    contentColor = colors.accentText,
                    onClick = onToggleSelectAll
                )
            }
            if (showPinAction) {
                SelectionActionItem(
                    icon = SolarBoldDuotoneIcons.Pin.vector,
                    label = "고정",
                    tint = colors.content,
                    enabled = hasSelection,
                    haptic = ToraHapticKind.Tap,
                    onClick = onPinSelected
                )
            }
            SelectionActionItem(
                icon = SolarBoldDuotoneIcons.ArchiveBox.vector,
                label = archiveLabel,
                tint = colors.accentText,
                enabled = hasSelection,
                haptic = ToraHapticKind.Confirm,
                onClick = onArchiveSelected
            )
            SelectionActionItem(
                icon = SolarBoldDuotoneIcons.Delete.vector,
                label = "삭제",
                tint = colors.destructive,
                enabled = hasSelection,
                haptic = ToraHapticKind.Reject,
                onClick = onDeleteSelected
            )
        }
    }
}

@Composable
private fun SelectionActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    haptic: ToraHapticKind,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.35f)
            .clip(ToraIrisTheme.shapes.xs)
            .toraPressable(
                onClick = onClick,
                enabled = enabled,
                pressedScale = 0.94f,
                haptic = haptic
            )
            .padding(horizontal = ToraIrisTheme.spacing.xs, vertical = ToraIrisTheme.spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        IrisIcon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            size = 18.dp
        )
        IrisText(
            text = label,
            style = ToraIrisTheme.typography.numericMicro,
            color = tint,
            maxLines = 1
        )
    }
}
