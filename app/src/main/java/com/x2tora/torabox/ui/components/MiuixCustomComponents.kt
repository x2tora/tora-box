package com.x2tora.torabox.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.CarrierStageStep
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Pin
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

@Composable
fun MiuixGlassIcon(
    icon: ImageVector,
    contentDescription: String?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    val resolvedIconSize = maxOf(iconSize * 1.42f, (size.value * 0.72f).dp)
    val containerSize = maxOf(resolvedIconSize, (size.value * 0.80f).dp)

    Box(
        modifier = modifier.size(containerSize),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accentColor,
            modifier = Modifier.size(resolvedIconSize)
        )
    }
}

@Composable
fun SquirclePillBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    textStyle: TextStyle = MiuixTheme.textStyles.footnote1.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.94f else 1f,
        animationSpec = ToraBoxMotion.InteractiveSpring,
        label = "pillPressScale"
    )
    val base = modifier
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .squircleBackground(backgroundColor, cornerRadius = 10.dp)
        .squircleClip(10.dp)
    val finalModifier = if (onClick != null) {
        base
            .heightIn(min = 40.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    } else base

    val resolvedPadding = if (onClick != null && contentPadding == PaddingValues(horizontal = 10.dp, vertical = 5.dp)) {
        PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    } else {
        contentPadding
    }

    Box(
        modifier = finalModifier.padding(resolvedPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = textStyle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyDataBanner(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color = MiuixTheme.colorScheme.primary,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MiuixGlassIcon(
                icon = icon,
                contentDescription = null,
                accentColor = accentColor,
                size = 60.dp,
                iconSize = 28.dp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.Bold),
                color = MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    text = actionLabel,
                    onClick = onAction,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    text = secondaryActionLabel,
                    onClick = onSecondaryAction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    show: Boolean,
    title: String,
    summary: String,
    confirmText: String,
    isDestructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismiss
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(text = "취소", onClick = onDismiss, modifier = Modifier.weight(1f))
            TextButton(
                text = confirmText,
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = if (isDestructive) {
                    ButtonDefaults.textButtonColors(
                        color = MiuixTheme.colorScheme.error,
                        textColor = Color.White
                    )
                } else ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun phaseSemanticColor(phase: StandardDeliveryPhase): Color = when (phase) {
    StandardDeliveryPhase.PREPARING -> Color(0xFF64748B)
    StandardDeliveryPhase.PICKED_UP -> Color(0xFF0EA5E9)
    StandardDeliveryPhase.IN_TRANSIT -> MiuixTheme.colorScheme.primary
    StandardDeliveryPhase.ARRIVED_AT_BRANCH -> Color(0xFF8B5CF6)
    StandardDeliveryPhase.OUT_FOR_DELIVERY -> Color(0xFFF97316)
    StandardDeliveryPhase.DELIVERED -> Color(0xFF16A34A)
    StandardDeliveryPhase.EXCEPTION -> MiuixTheme.colorScheme.error
}

@Composable
fun CarrierStageStepper(
    stages: List<CarrierStageStep>,
    currentStageIndex: Int,
    currentPhase: StandardDeliveryPhase,
    accentColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (stages.isEmpty()) return
    val clampedIndex = currentStageIndex.coerceIn(0, stages.lastIndex)
    val isException = currentPhase == StandardDeliveryPhase.EXCEPTION
    val activeColor = if (isException) MiuixTheme.colorScheme.error else accentColor
    val trackBg = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.10f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stages.forEachIndexed { idx, step ->
                val isCompleted = idx < clampedIndex
                val isCurrent = idx == clampedIndex
                val dotColor by animateColorAsState(
                    targetValue = when {
                        isCurrent -> activeColor
                        isCompleted -> activeColor.copy(alpha = 0.78f)
                        else -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                    },
                    animationSpec = tween(260),
                    label = "stageDot_$idx"
                )

                Box(
                    modifier = Modifier
                        .size(if (isCurrent) (if (compact) 11.dp else 14.dp) else (if (compact) 7.dp else 9.dp))
                        .clip(CircleShape)
                        .background(dotColor)
                        .then(
                            if (isCurrent && !compact) {
                                Modifier.border(2.dp, activeColor.copy(alpha = 0.30f), CircleShape)
                            } else Modifier
                        )
                )

                if (idx < stages.lastIndex) {
                    val segColor by animateColorAsState(
                        targetValue = if (idx < clampedIndex) activeColor.copy(alpha = 0.65f) else trackBg,
                        animationSpec = tween(260),
                        label = "stageSeg_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (compact) 2.5.dp else 3.dp)
                            .padding(horizontal = 2.dp)
                            .clip(CircleShape)
                            .background(segColor)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            stages.forEachIndexed { idx, step ->
                val isCurrent = idx == clampedIndex
                val isCompleted = idx < clampedIndex
                Text(
                    text = step.stageName,
                    style = MiuixTheme.textStyles.footnote2.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = when {
                        isCurrent -> activeColor
                        isCompleted -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.76f)
                        else -> MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = when (idx) {
                        0 -> TextAlign.Start
                        stages.lastIndex -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun SelectionActionBar(
    selectedCount: Int,
    allSelected: Boolean,
    archiveLabel: String = "보관",
    onToggleSelectAll: () -> Unit,
    onArchiveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExitSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedCount}건 선택됨",
                    style = MiuixTheme.textStyles.headline1.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MiuixTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SquirclePillBadge(
                        text = if (allSelected) "선택 해제" else "전체 선택",
                        backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MiuixTheme.colorScheme.onSurface,
                        onClick = onToggleSelectAll
                    )
                    IconButton(
                        onClick = onExitSelection,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Close,
                            contentDescription = "선택 모드 닫기",
                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    text = archiveLabel,
                    enabled = selectedCount > 0,
                    onClick = onArchiveSelected,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    text = if (selectedCount > 0) "삭제 (${selectedCount})" else "삭제",
                    enabled = selectedCount > 0,
                    onClick = onDeleteSelected,
                    colors = ButtonDefaults.textButtonColors(
                        color = if (selectedCount > 0) {
                            MiuixTheme.colorScheme.error
                        } else MiuixTheme.colorScheme.error.copy(alpha = 0.35f),
                        textColor = Color.White
                    ),
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShipmentSummaryCard(
    shipment: ShipmentRecord,
    isRefreshing: Boolean,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val carrier: CarrierInfo? = KoreanCarrierCatalog.findById(shipment.carrierId)
    val carrierShort = carrier?.shortName ?: shipment.carrierId
    val semanticColor = phaseSemanticColor(shipment.currentPhase)
    val accentColor = Color(shipment.colorHex)
    val latestEvent = shipment.events.firstOrNull()
    val pipeline = carrier?.stagePipeline.orEmpty()
    val titleText = shipment.displayTitle(carrierShort)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (selectionMode && isSelected) {
                    Modifier.squircleBorder(1.75.dp, MiuixTheme.colorScheme.primary, 18.dp)
                } else Modifier
            )
            .squircleClip(18.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (onLongClick != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                }
            ),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiuixGlassIcon(
                    icon = ToraBoxIconCatalog.resolveIcon(shipment.iconKey),
                    contentDescription = titleText,
                    accentColor = accentColor,
                    size = 42.dp,
                    iconSize = 21.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (shipment.isPinned) {
                            Icon(
                                imageVector = MiuixIcons.Pin,
                                contentDescription = "고정됨",
                                tint = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = titleText,
                            style = MiuixTheme.textStyles.headline2.copy(fontWeight = FontWeight.Bold),
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val subLine = buildString {
                        append(carrierShort)
                        append(" · ")
                        append(shipment.waybillNumber)
                        if (shipment.senderName.isNotBlank()) {
                            append(" · ")
                            append(shipment.senderName)
                        }
                    }
                    Text(
                        text = subLine,
                        style = MiuixTheme.textStyles.footnote2.copy(fontFeatureSettings = "tnum"),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                SquirclePillBadge(
                    text = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label },
                    backgroundColor = semanticColor.copy(alpha = 0.14f),
                    contentColor = semanticColor
                )

                if (selectionMode) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MiuixTheme.colorScheme.primary
                                else Color.Transparent
                            )
                            .border(
                                width = 1.8.dp,
                                color = if (isSelected) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.28f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = MiuixIcons.Ok,
                                contentDescription = "선택됨",
                                tint = MiuixTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            val anomaly = shipment.anomalyType
            val hasEta = shipment.estimatedDeliveryLabel.isNotBlank()
            val hasTag = shipment.groupTag.isNotBlank()
            if (anomaly != null || hasEta || hasTag || isRefreshing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRefreshing) {
                        SquirclePillBadge(
                            text = "업데이트 중",
                            backgroundColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),
                            contentColor = MiuixTheme.colorScheme.primary
                        )
                    } else if (anomaly != null) {
                        SquirclePillBadge(
                            text = anomaly.badgeText,
                            backgroundColor = MiuixTheme.colorScheme.error.copy(alpha = 0.14f),
                            contentColor = MiuixTheme.colorScheme.error
                        )
                    } else if (hasEta) {
                        SquirclePillBadge(
                            text = shipment.estimatedDeliveryLabel,
                            backgroundColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),
                            contentColor = MiuixTheme.colorScheme.primary
                        )
                    }
                    if (hasTag) {
                        SquirclePillBadge(
                            text = "#${shipment.groupTag}",
                            backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }
            }

            if (pipeline.isNotEmpty()) {
                val clampedIdx = shipment.currentCarrierStageIndex.coerceIn(0, pipeline.lastIndex)
                val progressFraction = if (shipment.currentPhase == StandardDeliveryPhase.DELIVERED) {
                    1f
                } else {
                    ((clampedIdx + 1).toFloat() / pipeline.size.toFloat()).coerceIn(0.08f, 1f)
                }
                val activeStepName = pipeline.getOrNull(clampedIdx)?.stageName ?: shipment.currentPhase.label
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${clampedIdx + 1}/${pipeline.size} · $activeStepName",
                            style = MiuixTheme.textStyles.footnote1.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = semanticColor
                        )
                        if (latestEvent?.displayTime?.isNotBlank() == true) {
                            Text(
                                text = latestEvent.displayTime,
                                style = MiuixTheme.textStyles.footnote2.copy(fontFeatureSettings = "tnum"),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = progressFraction,
                        colors = ProgressIndicatorDefaults.progressIndicatorColors(
                            foregroundColor = semanticColor,
                            backgroundColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                        ),
                        height = 5.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (latestEvent != null) {
                val eventSummary = listOf(latestEvent.location, latestEvent.description)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { latestEvent.statusName }
                Text(
                    text = eventSummary,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Wraps a shipment card with horizontal swipe actions (right = archive/restore, left = delete).
 */
@Composable
fun SwipeableShipmentCard(
    enabled: Boolean,
    rightActionLabel: String = "보관",
    leftActionLabel: String = "삭제",
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxOffsetPx = with(density) { 128.dp.toPx() }
    val triggerThresholdPx = with(density) { 84.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var triggeredHaptic by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .squircleClip(18.dp)
    ) {
        if (offsetX.value > 6f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF16A34A).copy(alpha = 0.16f))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                SquirclePillBadge(
                    text = rightActionLabel,
                    backgroundColor = Color(0xFF16A34A),
                    contentColor = Color.White
                )
            }
        } else if (offsetX.value < -6f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFFDC2626).copy(alpha = 0.16f))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                SquirclePillBadge(
                    text = leftActionLabel,
                    backgroundColor = Color(0xFFDC2626),
                    contentColor = Color.White
                )
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.toInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (offsetX.value + delta).coerceIn(-maxOffsetPx, maxOffsetPx)
                            offsetX.snapTo(next)
                            val past = abs(next) >= triggerThresholdPx
                            if (past && !triggeredHaptic) {
                                triggeredHaptic = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else if (!past) {
                                triggeredHaptic = false
                            }
                        }
                    },
                    onDragStopped = {
                        triggeredHaptic = false
                        val current = offsetX.value
                        scope.launch {
                            when {
                                current >= triggerThresholdPx -> {
                                    offsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f))
                                    onSwipeRight()
                                }
                                current <= -triggerThresholdPx -> {
                                    offsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f))
                                    onSwipeLeft()
                                }
                                else -> {
                                    offsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f))
                                }
                            }
                        }
                    }
                )
        ) {
            content()
        }
    }
}
