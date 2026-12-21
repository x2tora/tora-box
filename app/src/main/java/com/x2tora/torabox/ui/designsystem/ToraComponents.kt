package com.x2tora.torabox.ui.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraIconSpec
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon

// -----------------------------------------------------------------------------
// Layout & Chrome
// -----------------------------------------------------------------------------

@Composable
fun ToraScaffold(
    modifier: Modifier = Modifier,
    containerColor: Color = ToraTheme.colors.canvas,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
    ) {
        topBar()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            content(PaddingValues(0.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                snackbarHost()
            }
        }
        bottomBar()
    }
}

@Composable
fun ToraLargeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = title,
                style = typo.titleLarge.copy(color = colors.textPrimary),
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
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            BasicText(
                text = subtitle,
                style = typo.caption.copy(color = colors.textMuted),
                maxLines = 1
            )
        }
    }
}

@Composable
fun ToraCompactTopBar(
    title: String,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp)
        ) {
            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                navigationIcon()
            }
            BasicText(
                text = title,
                style = typo.titleSmall.copy(color = colors.textPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 72.dp)
            )
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
        if (showDivider) {
            ToraDivider()
        }
    }
}

data class ToraBottomBarItem(
    val label: String,
    val icon: ToraIconSpec,
    val badgeCount: Int = 0
)

@Composable
fun ToraBottomBar(
    items: List<ToraBottomBarItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
    ) {
        ToraDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, item ->
                val selected = idx == selectedIndex
                val isCenterPrimary = items.size == 3 && idx == 1
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.94f else 1f,
                    animationSpec = tween(ToraMotion.FeedbackMs, easing = ToraMotion.Easing),
                    label = "navScale"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(ToraShapes.control)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onItemSelected(idx) }
                        )
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isCenterPrimary) {
                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(colors.brandPrimary)
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            ToraMonoIcon(
                                icon = item.icon,
                                contentDescription = item.label,
                                tint = colors.brandOnPrimary,
                                size = 19.dp
                            )
                            BasicText(
                                text = item.label,
                                style = typo.labelMedium.copy(
                                    color = colors.brandOnPrimary,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) colors.brandSoft else Color.Transparent)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                ToraDuotoneIcon(
                                    icon = item.icon,
                                    contentDescription = item.label,
                                    size = 22.dp,
                                    primaryColor = colors.brandTextOnSoft,
                                    secondaryColor = colors.brandPrimary,
                                    secondaryAlpha = 0.35f
                                )
                            } else {
                                ToraMonoIcon(
                                    icon = item.icon,
                                    contentDescription = item.label,
                                    tint = colors.textMuted,
                                    size = 22.dp,
                                    secondaryAlpha = 0.25f
                                )
                            }
                            if (item.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 12.dp, y = (-4).dp)
                                        .height(17.dp)
                                        .widthIn(min = 17.dp)
                                        .background(colors.badgeAlert, CircleShape)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.badgeCount > 99) {
                                        BasicText(
                                            text = "99+",
                                            style = TextStyle(
                                                fontFamily = WantedSansFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = Color.White,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1
                                        )
                                    } else {
                                        ToraOdometerText(
                                            count = item.badgeCount,
                                            style = TextStyle(
                                                fontFamily = WantedSansFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        BasicText(
                            text = item.label,
                            style = typo.caption.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) colors.textPrimary else colors.textMuted
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Surfaces & Dividers
// -----------------------------------------------------------------------------

@Composable
fun ToraCard(
    modifier: Modifier = Modifier,
    shape: Shape = ToraShapes.card,
    backgroundColor: Color = ToraTheme.colors.surface,
    borderColor: Color = ToraTheme.colors.border,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = ToraTheme.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else Modifier
    val elevationModifier = if (!isDark) {
        Modifier.shadow(
            elevation = 2.dp,
            shape = shape,
            clip = false,
            ambientColor = Color(0x140F172A),
            spotColor = Color(0x120F172A)
        )
    } else Modifier

    Column(
        modifier = modifier
            .toraPressScale(pressed = onClick != null && pressed, pressedScale = 0.975f)
            .then(elevationModifier)
            .clip(shape)
            .background(backgroundColor, shape)
            .border(if (isDark) 1.dp else 0.75.dp, borderColor, shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun ToraDivider(
    modifier: Modifier = Modifier,
    color: Color = ToraTheme.colors.border
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

@Composable
fun ToraSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        BasicText(
            text = title,
            style = typo.labelMedium.copy(
                fontSize = 13.5.sp,
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing?.invoke()
    }
}

// -----------------------------------------------------------------------------
// Buttons & Inputs
// -----------------------------------------------------------------------------

enum class ToraButtonVariant {
    Primary, Secondary, Ghost, Destructive
}

@Composable
fun ToraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ToraButtonVariant = ToraButtonVariant.Primary,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    leadingIcon: ToraIconSpec? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bgColor = when (variant) {
        ToraButtonVariant.Primary -> colors.brandPrimary
        ToraButtonVariant.Secondary -> colors.surfaceMuted
        ToraButtonVariant.Ghost -> Color.Transparent
        ToraButtonVariant.Destructive -> colors.statusError.copy(alpha = 0.12f)
    }
    val fgColor = when (variant) {
        ToraButtonVariant.Primary -> colors.brandOnPrimary
        ToraButtonVariant.Secondary -> colors.textPrimary
        ToraButtonVariant.Ghost -> colors.brandPrimary
        ToraButtonVariant.Destructive -> colors.statusError
    }

    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .toraPressScale(pressed = enabled && pressed, pressedScale = 0.97f)
            .clip(ToraShapes.control)
            .background(bgColor, ToraShapes.control)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            ToraMonoIcon(
                icon = leadingIcon,
                contentDescription = null,
                tint = fgColor,
                size = 18.dp,
                secondaryAlpha = 0.4f
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        BasicText(
            text = text,
            style = typo.labelLarge.copy(color = fgColor, textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ToraIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    containerColor: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.92f else 1f,
        animationSpec = tween(ToraMotion.FeedbackMs, easing = ToraMotion.Easing),
        label = "iconBtnScale"
    )
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(ToraShapes.control)
            .background(containerColor, ToraShapes.control)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun ToraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    backgroundColor: Color? = null
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) colors.brandPrimary else Color.Transparent,
        animationSpec = tween(ToraMotion.FeedbackMs, easing = ToraMotion.Easing),
        label = "tfBorder"
    )
    val effectiveBg = backgroundColor ?: colors.surfaceMuted
    val effectiveStyle = (textStyle ?: typo.bodyLarge).copy(color = colors.textPrimary)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = effectiveStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(colors.brandPrimary),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (minLines > 1) 88.dp else 48.dp)
                    .clip(ToraShapes.control)
                    .background(effectiveBg, ToraShapes.control)
                    .border(
                        border = BorderStroke(if (focused) 1.5.dp else 1.dp, if (focused) borderColor else colors.border),
                        shape = ToraShapes.control
                    )
                    .padding(horizontal = 14.dp, vertical = if (minLines > 1) 12.dp else 10.dp),
                verticalAlignment = if (minLines > 1) Alignment.Top else Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                leadingIcon?.invoke()
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        BasicText(
                            text = placeholder,
                            style = effectiveStyle.copy(
                                color = colors.textMuted,
                                fontWeight = FontWeight.Normal
                            ),
                            maxLines = if (singleLine) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
                trailingIcon?.invoke()
            }
        }
    )
}

// -----------------------------------------------------------------------------
// Tabs, Badges & Chips
// -----------------------------------------------------------------------------

@Composable
fun ToraSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(ToraShapes.control)
            .background(colors.surfaceMuted, ToraShapes.control)
            .padding(4.dp)
    ) {
        val gap = 4.dp
        val count = tabs.size
        val pillWidth = ((maxWidth - gap * (count - 1)) / count).coerceAtLeast(0.dp)
        val pillOffsetX by animateDpAsState(
            targetValue = (pillWidth + gap) * safeIndex,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 450f),
            label = "segmentedPillOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = pillOffsetX)
                .width(pillWidth)
                .height(38.dp)
                .clip(ToraShapes.badge)
                .background(colors.surface, ToraShapes.badge)
                .border(1.dp, colors.border, ToraShapes.badge)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(ToraShapes.badge)
                        .semantics {
                            role = Role.Tab
                            this.selected = selected
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelected(idx) }
                        )
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = label,
                        style = typo.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) colors.textPrimary else colors.textSecondary,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ToraBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ToraIconSpec? = null,
    onClick: (() -> Unit)? = null
) {
    val typo = ToraTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val clickableMod = if (onClick != null) {
        Modifier
            .heightIn(min = 38.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    } else Modifier
    val padH = if (onClick != null) 12.dp else 9.dp
    val padV = if (onClick != null) 7.dp else 4.dp

    Row(
        modifier = modifier
            .toraPressScale(pressed = onClick != null && pressed, pressedScale = 0.96f)
            .clip(ToraShapes.badge)
            .background(backgroundColor, ToraShapes.badge)
            .then(clickableMod)
            .padding(horizontal = padH, vertical = padV),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            ToraMonoIcon(
                icon = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                size = 14.dp,
                secondaryAlpha = 0.4f
            )
        }
        BasicText(
            text = text,
            style = typo.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ToraFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ToraTheme.colors
    ToraBadge(
        text = label,
        backgroundColor = if (selected) colors.brandSoft else colors.surfaceMuted,
        contentColor = if (selected) colors.brandTextOnSoft else colors.textSecondary,
        onClick = onClick,
        modifier = modifier.semantics {
            role = Role.Checkbox
            this.selected = selected
            stateDescription = if (selected) "선택됨" else "선택 안 됨"
        }
    )
}

// -----------------------------------------------------------------------------
// Settings Rows
// -----------------------------------------------------------------------------

@Composable
fun ToraSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leadingIcon: ToraIconSpec? = null,
    endText: String? = null,
    showChevron: Boolean = false,
    destructive: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) {
            if (destructive) {
                ToraMonoIcon(
                    icon = leadingIcon,
                    contentDescription = null,
                    tint = colors.statusError,
                    size = 22.dp
                )
            } else {
                ToraDuotoneIcon(
                    icon = leadingIcon,
                    contentDescription = null,
                    size = 22.dp
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BasicText(
                text = title,
                style = typo.bodyLarge.copy(
                    color = if (destructive) colors.statusError else colors.textPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!summary.isNullOrBlank()) {
                BasicText(
                    text = summary,
                    style = typo.labelMedium.copy(
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 16.sp
                    )
                )
            }
        }
        if (!endText.isNullOrBlank()) {
            BasicText(
                text = endText,
                style = typo.labelMedium.copy(
                    color = colors.textMuted,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
        }
        if (showChevron) {
            ToraMonoIcon(
                icon = SolarBoldDuotoneIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                size = 18.dp
            )
        }
    }
}

@Composable
fun ToraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = ToraTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var isDragging by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableStateOf(0f) }

    val thumbWidth by animateDpAsState(
        targetValue = if (pressed || isDragging) 28.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 500f),
        label = "swThumbWidth"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.brandPrimary else colors.textMuted.copy(alpha = 0.28f),
        animationSpec = tween(ToraMotion.FeedbackMs, easing = ToraMotion.Easing),
        label = "swTrack"
    )
    val targetOffset = if (checked) (46.dp - thumbWidth - 2.dp) else 2.dp
    val thumbOffset by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "swThumb"
    )

    Box(
        modifier = modifier
            .width(46.dp)
            .height(28.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(trackColor, CircleShape)
            .draggable(
                orientation = Orientation.Horizontal,
                enabled = enabled,
                state = rememberDraggableState { delta ->
                    dragAccumulator += delta
                    if (dragAccumulator > 14f && !checked) {
                        onCheckedChange(true)
                        dragAccumulator = 0f
                    } else if (dragAccumulator < -14f && checked) {
                        onCheckedChange(false)
                        dragAccumulator = 0f
                    }
                },
                onDragStarted = {
                    isDragging = true
                    dragAccumulator = 0f
                },
                onDragStopped = {
                    isDragging = false
                    dragAccumulator = 0f
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(thumbWidth)
                .height(24.dp)
                .clip(CircleShape)
                .background(Color.White, CircleShape)
        )
    }
}

@Composable
fun ToraSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leadingIcon: ToraIconSpec? = null,
    enabled: Boolean = true
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) {
            ToraDuotoneIcon(
                icon = leadingIcon,
                contentDescription = null,
                size = 22.dp
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BasicText(
                text = title,
                style = typo.bodyLarge.copy(color = colors.textPrimary)
            )
            if (!summary.isNullOrBlank()) {
                BasicText(
                    text = summary,
                    style = typo.labelMedium.copy(
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 16.sp
                    )
                )
            }
        }
        ToraSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
fun ToraDropdownRow(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leadingIcon: ToraIconSpec? = null
) {
    var showPicker by remember { mutableStateOf(false) }
    val currentLabel = items.getOrNull(selectedIndex).orEmpty()

    Box(modifier = modifier.fillMaxWidth()) {
        ToraSettingRow(
            title = title,
            summary = summary,
            leadingIcon = leadingIcon,
            endText = currentLabel,
            showChevron = true,
            onClick = { showPicker = true }
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp)
        ) {
            ToraAnchoredMenu(
                expanded = showPicker,
                items = items,
                selectedIndex = selectedIndex,
                onDismissRequest = { showPicker = false },
                onSelect = onSelectedIndexChange,
                alignment = Alignment.TopEnd,
                offsetYDp = 4f
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Dialog, Bottom Sheet, PullToRefresh & Snackbar (Physics Wrapped Only)
// -----------------------------------------------------------------------------

@Composable
fun ToraDialog(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    summary: String? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    var isMounted by remember { mutableStateOf(show) }
    val progress = remember { Animatable(if (show) 1f else 0f) }

    LaunchedEffect(show) {
        if (show) {
            isMounted = true
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 440f)
            )
        } else if (isMounted) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 150, easing = ToraMotion.Easing)
            )
            isMounted = false
        }
    }

    if (!isMounted) return
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f * progress.value.coerceIn(0f, 1f)))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        val p = progress.value.coerceIn(0f, 1.04f)
                        val s = 0.92f + (0.08f * p)
                        scaleX = s
                        scaleY = s
                        alpha = progress.value.coerceIn(0f, 1f)
                    }
                    .clip(ToraShapes.dialog)
                    .background(colors.surface, ToraShapes.dialog)
                    .border(1.dp, colors.border, ToraShapes.dialog)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BasicText(
                    text = title,
                    style = typo.titleMedium.copy(color = colors.textPrimary)
                )
                if (!summary.isNullOrBlank()) {
                    BasicText(
                        text = summary,
                        style = typo.bodyMedium.copy(color = colors.textSecondary)
                    )
                }
                content()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToraBottomSheet(
    show: Boolean,
    title: String? = null,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!show) return
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = ToraShapes.sheet,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.36f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.textMuted.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            if (!title.isNullOrBlank()) {
                BasicText(
                    text = title,
                    style = typo.titleSmall.copy(color = colors.textPrimary, textAlign = TextAlign.Center),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
            content()
        }
    }
}

private enum class ToraPullPhase {
    IDLE, PULLING, READY, REFRESHING, COMPLETE
}

/**
 * Pure Compose Foundation MIUIX-inspired pull-to-refresh container.
 * Pushes content down cleanly to reveal a minimal rotating ring + Korean status label,
 * and guarantees the indicator always collapses cleanly even when refresh completes immediately
 * (e.g., 0 active shipments).
 */
@Composable
fun ToraPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    refreshingText: String = "배송 정보 업데이트 중...",
    content: @Composable BoxScope.() -> Unit
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val maxPullPx = with(density) { 124.dp.toPx() }
    val triggerPx = with(density) { 74.dp.toPx() }
    val restingPx = with(density) { 72.dp.toPx() }

    val offsetPx = remember { Animatable(0f) }
    var phase by remember { mutableStateOf(if (isRefreshing) ToraPullPhase.REFRESHING else ToraPullPhase.IDLE) }
    var sawExternalRefreshing by remember { mutableStateOf(isRefreshing) }
    var readyHapticFired by remember { mutableStateOf(false) }

    // Watch external isRefreshing state transitions with a guaranteed collapse path
    LaunchedEffect(isRefreshing, phase) {
        when (phase) {
            ToraPullPhase.IDLE -> {
                if (isRefreshing) {
                    sawExternalRefreshing = true
                    phase = ToraPullPhase.REFRESHING
                    offsetPx.animateTo(restingPx, tween(ToraMotion.EnterMs, easing = ToraMotion.Easing))
                }
            }
            ToraPullPhase.REFRESHING -> {
                if (isRefreshing) {
                    sawExternalRefreshing = true
                    if (offsetPx.targetValue != restingPx) {
                        offsetPx.animateTo(restingPx, tween(ToraMotion.FeedbackMs, easing = ToraMotion.Easing))
                    }
                } else {
                    if (!sawExternalRefreshing) {
                        // Brief grace window so synchronous state updates can flip isRefreshing to true
                        delay(320L)
                    }
                    if (!isRefreshing && phase == ToraPullPhase.REFRESHING) {
                        phase = ToraPullPhase.COMPLETE
                    }
                }
            }
            ToraPullPhase.COMPLETE -> {
                delay(420L)
                offsetPx.animateTo(0f, tween(ToraMotion.EnterMs, easing = ToraMotion.Easing))
                sawExternalRefreshing = false
                readyHapticFired = false
                phase = ToraPullPhase.IDLE
            }
            else -> Unit
        }
    }

    val nestedScrollConnection = remember(maxPullPx, triggerPx, restingPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput &&
                    (phase == ToraPullPhase.PULLING || phase == ToraPullPhase.READY) &&
                    offsetPx.value > 0f && available.y < 0f
                ) {
                    val consumed = available.y.coerceAtLeast(-offsetPx.value)
                    val next = (offsetPx.value + consumed).coerceIn(0f, maxPullPx)
                    scope.launch { offsetPx.snapTo(next) }
                    if (next <= 0.5f) {
                        phase = ToraPullPhase.IDLE
                        readyHapticFired = false
                    } else if (next < triggerPx) {
                        phase = ToraPullPhase.PULLING
                        readyHapticFired = false
                    }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput &&
                    phase != ToraPullPhase.REFRESHING &&
                    phase != ToraPullPhase.COMPLETE &&
                    available.y > 0f
                ) {
                    val resistance = (1f - (offsetPx.value / maxPullPx) * 0.45f).coerceIn(0.25f, 0.55f)
                    val delta = available.y * resistance
                    val next = (offsetPx.value + delta).coerceIn(0f, maxPullPx)
                    val consumedY = next - offsetPx.value
                    scope.launch { offsetPx.snapTo(next) }
                    if (next >= triggerPx) {
                        if (!readyHapticFired) {
                            readyHapticFired = true
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        phase = ToraPullPhase.READY
                    } else if (next > 2f) {
                        readyHapticFired = false
                        phase = ToraPullPhase.PULLING
                    }
                    return Offset(0f, if (consumedY > 0f) available.y else 0f)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (phase == ToraPullPhase.READY) {
                    sawExternalRefreshing = false
                    readyHapticFired = false
                    phase = ToraPullPhase.REFRESHING
                    scope.launch {
                        offsetPx.animateTo(restingPx, tween(ToraMotion.FeedbackMs, easing = ToraMotion.Easing))
                    }
                    onRefresh()
                    return available
                } else if (phase == ToraPullPhase.PULLING && offsetPx.value > 0f) {
                    readyHapticFired = false
                    phase = ToraPullPhase.IDLE
                    scope.launch {
                        offsetPx.animateTo(0f, tween(ToraMotion.ExitMs, easing = ToraMotion.Easing))
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val pullProgress = (offsetPx.value / triggerPx).coerceIn(0f, 1f)
    val headerAlpha = (offsetPx.value / (restingPx * 0.55f)).coerceIn(0f, 1f)
    val spinTransition = rememberInfiniteTransition(label = "toraPtrSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "toraPtrAngle"
    )

    val statusText = when (phase) {
        ToraPullPhase.PULLING -> "아래로 당겨 새로고침"
        ToraPullPhase.READY -> "놓으면 새로고침"
        ToraPullPhase.REFRESHING -> refreshingText
        ToraPullPhase.COMPLETE -> "업데이트 완료"
        ToraPullPhase.IDLE -> ""
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .nestedScroll(nestedScrollConnection)
    ) {
        if (offsetPx.value > 1f || phase == ToraPullPhase.REFRESHING || phase == ToraPullPhase.COMPLETE) {
            val headerHeightDp = with(density) { offsetPx.value.coerceAtLeast(0f).toDp() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeightDp)
                    .align(Alignment.TopCenter)
                    .graphicsLayer { alpha = headerAlpha },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val trackColor = colors.textMuted.copy(alpha = 0.22f)
                val ringColor = if (phase == ToraPullPhase.COMPLETE) colors.statusDelivered else colors.brandPrimary
                Canvas(modifier = Modifier.size(24.dp)) {
                    val strokePx = 2.4.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(inset, inset)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (size.minDimension - strokePx) / 2f

                    drawCircle(
                        color = trackColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokePx)
                    )

                    when (phase) {
                        ToraPullPhase.COMPLETE -> {
                            drawCircle(
                                color = ringColor,
                                radius = radius,
                                center = center,
                                style = Stroke(width = strokePx)
                            )
                            val checkPath = Path().apply {
                                moveTo(size.width * 0.30f, size.height * 0.52f)
                                lineTo(size.width * 0.45f, size.height * 0.67f)
                                lineTo(size.width * 0.72f, size.height * 0.37f)
                            }
                            drawPath(
                                path = checkPath,
                                color = ringColor,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        ToraPullPhase.REFRESHING -> {
                            drawArc(
                                color = ringColor,
                                startAngle = spinAngle - 90f,
                                sweepAngle = 115f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            val headRad = ((spinAngle + 25f - 90f) * PI / 180.0)
                            drawCircle(
                                color = ringColor,
                                radius = strokePx * 0.75f,
                                center = Offset(
                                    x = center.x + (radius * cos(headRad)).toFloat(),
                                    y = center.y + (radius * sin(headRad)).toFloat()
                                )
                            )
                        }
                        else -> {
                            val sweep = if (phase == ToraPullPhase.READY) 315f else (pullProgress * 290f)
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                if (statusText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    BasicText(
                        text = statusText,
                        style = typo.caption.copy(
                            color = if (phase == ToraPullPhase.COMPLETE) colors.statusDelivered else colors.textSecondary,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = offsetPx.value },
            content = content
        )
    }
}

typealias ToraSnackbarHostState = SnackbarHostState
typealias ToraSnackbarDuration = SnackbarDuration
typealias ToraSnackbarResult = SnackbarResult

@Composable
fun ToraSnackbarHost(
    hostState: ToraSnackbarHostState,
    modifier: Modifier = Modifier
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) { data ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ToraShapes.control)
                .background(colors.snackbarBackground, ToraShapes.control)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BasicText(
                text = data.visuals.message,
                style = typo.bodyMedium.copy(
                    color = colors.snackbarContent,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.weight(1f)
            )
            data.visuals.actionLabel?.let { actionLabel ->
                BasicText(
                    text = actionLabel,
                    style = typo.labelLarge.copy(color = colors.snackbarAction),
                    modifier = Modifier
                        .clip(ToraShapes.badge)
                        .clickable { data.performAction() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
