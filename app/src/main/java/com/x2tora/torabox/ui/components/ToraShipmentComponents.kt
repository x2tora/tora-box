package com.x2tora.torabox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.ui.designsystem.ToraCompactRouteTrack
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraIconSpec
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.designsystem.irisShimmer
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.ui.theme.iris.tabular
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisCardElevation
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.irisCardShadow
import dev.irisui.effects.irisClickable
import dev.irisui.inputs.IrisCheckbox
import dev.irisui.popups.IrisDialog
import dev.irisui.popups.IrisMenuDivider
import dev.irisui.popups.IrisMenuItem
import dev.irisui.popups.IrisPopupMenuBox
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

fun formatReadableWaybill(raw: String): String {
    val clean = raw.trim()
    if (!clean.all(Char::isDigit)) return clean
    return when (clean.length) {
        10 -> "${clean.substring(0, 3)}-${clean.substring(3, 6)}-${clean.substring(6)}"
        11 -> "${clean.substring(0, 3)}-${clean.substring(3, 7)}-${clean.substring(7)}"
        12 -> "${clean.substring(0, 4)}-${clean.substring(4, 8)}-${clean.substring(8)}"
        13 -> "${clean.substring(0, 5)}-${clean.substring(5, 9)}-${clean.substring(9)}"
        14 -> "${clean.substring(0, 4)}-${clean.substring(4, 8)}-${clean.substring(8, 12)}-${clean.substring(12)}"
        else -> clean
    }
}

/** Adjusts raw carrier brand hex so icons pass >= 3.2:1 in both Light and Dark/AMOLED themes. */
fun adaptiveCarrierAccent(raw: Color, isDark: Boolean): Color {
    val lum = raw.luminance()
    return when {
        isDark && lum < 0.22f -> lerp(raw, Color.White, ((0.24f - lum) / 0.45f).coerceIn(0.25f, 0.58f))
        !isDark && lum > 0.28f -> lerp(raw, Color.Black, ((lum - 0.22f) / 0.65f).coerceIn(0.25f, 0.52f))
        else -> raw
    }
}

@Composable
fun phaseSemanticColor(phase: StandardDeliveryPhase): Color {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    return when (phase) {
        StandardDeliveryPhase.PREPARING -> colors.contentSecondary
        StandardDeliveryPhase.PICKED_UP -> statusColors.transit
        StandardDeliveryPhase.IN_TRANSIT -> statusColors.transit
        StandardDeliveryPhase.ARRIVED_AT_BRANCH -> colors.accentText
        StandardDeliveryPhase.OUT_FOR_DELIVERY -> statusColors.outForDelivery
        StandardDeliveryPhase.DELIVERED -> statusColors.delivered
        StandardDeliveryPhase.EXCEPTION -> statusColors.error
    }
}

@Composable
fun EmptyDataBanner(
    icon: ToraIconSpec,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    ToraSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(spacing.xl)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(shapes.md)
                    .background(statusColors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                ToraDuotoneIcon(
                    icon = icon,
                    contentDescription = null,
                    size = 34.dp,
                    primaryColor = colors.accent,
                    secondaryColor = colors.accent,
                    secondaryAlpha = 0.35f
                )
            }
            Spacer(modifier = Modifier.height(spacing.md))
            IrisText(
                text = title,
                style = typo.titleMedium,
                color = colors.content,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(spacing.xs))
            IrisText(
                text = subtitle,
                style = typo.bodySmall,
                color = colors.contentSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(spacing.lg))
                IrisPrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(spacing.sm))
                IrisSecondaryButton(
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
    onConfirm: () -> Unit,
    dismissText: String = stringResource(R.string.action_cancel)
) {
    IrisDialog(
        visible = show,
        onDismissRequest = onDismiss,
        title = title,
        message = summary,
        confirmText = confirmText,
        onConfirm = {
            onConfirm()
            onDismiss()
        },
        dismissText = dismissText,
        destructive = isDestructive
    )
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
    highlighted: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onCopyWaybill: ((String) -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onToggleArchive: (() -> Unit)? = null,
    archiveActionLabel: String = "보관함 이동",
    onShare: (() -> Unit)? = null,
    onShareImage: (() -> Unit)? = null,
    onShowQr: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    showShadow: Boolean = true
) {
    val haptics = rememberToraHaptics()
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val isDark = colors.isDark

    var copiedFeedback by remember { mutableStateOf(false) }
    var showQuickMenu by remember { mutableStateOf(false) }
    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1_200L)
            copiedFeedback = false
        }
    }

    val carrier: CarrierInfo? = KoreanCarrierCatalog.findById(shipment.carrierId)
    val carrierShort = carrier?.shortName ?: shipment.carrierId
    val carrierAccent = remember(carrier?.accentColorHex, shipment.colorHex, isDark) {
        val rawHex = carrier?.accentColorHex ?: shipment.colorHex
        adaptiveCarrierAccent(Color(rawHex), isDark)
    }
    val semanticColor = phaseSemanticColor(shipment.currentPhase)
    val latestEvent = shipment.events.firstOrNull()
    val pipeline = carrier?.stagePipeline.orEmpty()
    val titleText = shipment.displayTitle(carrierShort)
    val formattedWaybill = remember(shipment.waybillNumber) { formatReadableWaybill(shipment.waybillNumber) }
    val liveAnomaly = remember(
        shipment.id,
        shipment.anomalyType,
        shipment.currentPhase,
        shipment.lastUpdatedEpochMs,
        shipment.events.size
    ) {
        shipment.anomalyType ?: DeliveryIntelligence.detectAnomaly(shipment)
    }

    val cardAccessibilityLabel = buildString {
        append(titleText)
        append(", ")
        append(carrierShort)
        append(", ")
        append(shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label })
        if (shipment.estimatedDeliveryLabel.isNotBlank()) {
            append(", ").append(shipment.estimatedDeliveryLabel)
        }
        if (liveAnomaly != null) {
            append(", ").append(liveAnomaly.badgeText)
        }
        if (selectionMode) {
            append(if (isSelected) ", 선택됨" else ", 선택 안 됨")
        }
    }

    val refreshLabel = stringResource(R.string.action_refresh)
    val cardCustomActions = buildList {
        if (!selectionMode) {
            add(CustomAccessibilityAction(refreshLabel) {
                if (!isRefreshing) onRefresh()
                true
            })
            if (onTogglePin != null) {
                add(CustomAccessibilityAction(if (shipment.isPinned) "고정 해제" else "상단 고정") { onTogglePin(); true })
            }
            if (onToggleArchive != null) {
                add(CustomAccessibilityAction(archiveActionLabel) { onToggleArchive(); true })
            }
            if (onDelete != null) {
                add(CustomAccessibilityAction("삭제") { onDelete(); true })
            }
        }
    }

    ToraSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = cardAccessibilityLabel
                if (cardCustomActions.isNotEmpty()) {
                    customActions = cardCustomActions
                }
            },
        selected = selectionMode && isSelected,
        selectedAccent = colors.accent,
        containerColor = if (highlighted && !selectionMode) {
            lerp(ToraIrisTheme.colors.surfaceBase, colors.accent, if (isDark) 0.18f else 0.10f)
        } else null,
        shape = shapes.lg,
        contentPadding = PaddingValues(spacing.cardPadding),
        showShadow = showShadow,
        pressedScale = 0.975f,
        haptic = ToraHapticKind.Tap,
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(shapes.sm)
                    .background(carrierAccent.copy(alpha = if (isDark) 0.20f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                ToraDuotoneIcon(
                    icon = ToraBoxIconCatalog.resolveIcon(shipment.iconKey),
                    contentDescription = titleText,
                    size = 23.dp,
                    primaryColor = carrierAccent,
                    secondaryColor = carrierAccent,
                    secondaryAlpha = 0.35f
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val hasMenu = onCopyWaybill != null || onTogglePin != null || onToggleArchive != null ||
                    onShareImage != null || onShowQr != null || onShare != null || onDelete != null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(shapes.pill)
                            .background(semanticColor.copy(alpha = if (isDark) 0.18f else 0.11f))
                            .padding(horizontal = spacing.xs, vertical = spacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(semanticColor)
                        )
                        IrisText(
                            text = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label },
                            style = typo.captionStrong,
                            color = semanticColor,
                            maxLines = 1
                        )
                    }
                    if (shipment.isPinned) {
                        Box(modifier = Modifier.padding(start = 6.dp)) {
                            ToraMonoIcon(
                                icon = SolarBoldDuotoneIcons.Pin,
                                contentDescription = "고정됨",
                                tint = colors.accentText,
                                size = 13.dp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (selectionMode) {
                        IrisCheckbox(
                            checked = isSelected,
                            onCheckedChange = null
                        )
                    } else if (hasMenu) {
                        IrisPopupMenuBox(
                            expanded = showQuickMenu,
                            onDismissRequest = { showQuickMenu = false },
                            menu = {
                                IrisMenuItem(
                                    refreshLabel,
                                    icon = SolarBoldDuotoneIcons.Refresh.vector,
                                    onClick = { if (!isRefreshing) onRefresh() }
                                )
                                if (onCopyWaybill != null) {
                                    IrisMenuItem("송장번호 복사", onClick = {
                                        clipboardManager.setText(AnnotatedString(shipment.waybillNumber))
                                        haptics.perform(ToraHapticKind.Confirm)
                                        copiedFeedback = true
                                        onCopyWaybill(shipment.waybillNumber)
                                    })
                                }
                                if (onTogglePin != null) {
                                    IrisMenuItem(
                                        if (shipment.isPinned) "고정 해제" else "상단 고정",
                                        onClick = onTogglePin
                                    )
                                }
                                if (onToggleArchive != null) {
                                    IrisMenuItem(archiveActionLabel, onClick = onToggleArchive)
                                }
                                if (onShareImage != null || onShowQr != null || onShare != null) {
                                    IrisMenuDivider()
                                }
                                if (onShareImage != null) {
                                    IrisMenuItem("이미지 카드 공유", onClick = onShareImage)
                                }
                                if (onShowQr != null) {
                                    IrisMenuItem("QR 코드 공유", onClick = onShowQr)
                                }
                                if (onShare != null) {
                                    IrisMenuItem("텍스트 공유", onClick = onShare)
                                }
                                if (onDelete != null) {
                                    IrisMenuDivider()
                                    IrisMenuItem(
                                        "삭제",
                                        icon = SolarBoldDuotoneIcons.Delete.vector,
                                        destructive = true,
                                        onClick = onDelete
                                    )
                                }
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 32.dp, height = 36.dp)
                                    .clip(CircleShape)
                                    .irisClickable(
                                        onClick = { showQuickMenu = true },
                                        haptic = IrisHaptic.Tick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                ToraMonoIcon(
                                    icon = SolarBoldDuotoneIcons.MoreVert,
                                    contentDescription = "추가 작업",
                                    tint = colors.contentSecondary,
                                    size = 18.dp
                                )
                            }
                        }
                    }
                }

                IrisText(
                    text = titleText,
                    style = typo.body.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val subLine = buildString {
                    append(carrierShort)
                    append(" · ")
                    append(formattedWaybill)
                    if (shipment.senderName.isNotBlank()) {
                        append(" · ")
                        append(shipment.senderName)
                    }
                }
                val copyCallback = if (!selectionMode) onCopyWaybill else null
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
                ) {
                    IrisText(
                        text = subLine,
                        style = typo.bodySmall.tabular(),
                        color = if (copiedFeedback) statusColors.delivered else colors.contentSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (copyCallback != null) {
                        Box(
                            modifier = Modifier
                                .clip(shapes.pill)
                                .clickable(role = Role.Button) {
                                    clipboardManager.setText(AnnotatedString(shipment.waybillNumber))
                                    haptics.perform(ToraHapticKind.Confirm)
                                    copiedFeedback = true
                                    copyCallback(shipment.waybillNumber)
                                }
                                .padding(horizontal = spacing.xxs, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ToraMonoIcon(
                                icon = if (copiedFeedback) SolarBoldDuotoneIcons.Check else SolarBoldDuotoneIcons.Copy,
                                contentDescription = "송장번호 복사",
                                tint = if (copiedFeedback) statusColors.delivered else colors.contentTertiary,
                                size = 13.dp
                            )
                        }
                    }
                }
            }
        }

        val hasEta = shipment.estimatedDeliveryLabel.isNotBlank()
        val hasTag = shipment.groupTag.isNotBlank()
        val eventSummary = latestEvent?.let { ev ->
            listOf(ev.location, ev.description)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
                .ifBlank { ev.statusName }
        }.orEmpty()

        if (eventSummary.isNotBlank() || liveAnomaly != null || hasEta || hasTag || isRefreshing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.nestedCard12)
                    .background(
                        if (liveAnomaly != null) statusColors.error.copy(alpha = if (isDark) 0.14f else 0.08f)
                        else colors.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.52f)
                    )
                    .then(if (isRefreshing) Modifier.irisShimmer() else Modifier)
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs)
            ) {
                if (eventSummary.isNotBlank()) {
                    IrisText(
                        text = eventSummary,
                        style = typo.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val metaParts = buildList {
                    if (isRefreshing) add("업데이트 중" to colors.accentText)
                    else if (liveAnomaly != null) add("${liveAnomaly.badgeText} · ${liveAnomaly.label}" to statusColors.error)
                    else if (hasEta) add(shipment.estimatedDeliveryLabel to colors.accentText)
                    if (hasTag) add("#${shipment.groupTag}" to colors.contentSecondary)
                }
                if (metaParts.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        metaParts.forEachIndexed { idx, (text, tint) ->
                            if (idx > 0) {
                                IrisText(
                                    text = "·",
                                    style = typo.caption,
                                    color = colors.contentTertiary
                                )
                            }
                            IrisText(
                                text = text,
                                style = if (idx == 0) typo.captionStrong.tabular() else typo.caption.tabular(),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (pipeline.isNotEmpty()) {
            val clampedIdx = shipment.currentCarrierStageIndex.coerceIn(0, pipeline.lastIndex)
            val activeStepName = pipeline.getOrNull(clampedIdx)?.stageName ?: shipment.currentPhase.label
            val displayStep = if (shipment.currentPhase == StandardDeliveryPhase.DELIVERED) pipeline.size else clampedIdx + 1
            ToraCompactRouteTrack(
                currentStep = displayStep,
                totalSteps = pipeline.size,
                stageName = activeStepName,
                timestamp = latestEvent?.displayTime.orEmpty(),
                accentColor = semanticColor
            )
        }
        }
    }
}

@Composable
fun SwipeableShipmentCard(
    enabled: Boolean,
    rightActionLabel: String = "보관",
    leftActionLabel: String = "삭제",
    rightActionIcon: ToraIconSpec = SolarBoldDuotoneIcons.ArchiveBox,
    leftActionIcon: ToraIconSpec = SolarBoldDuotoneIcons.Delete,
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val statusColors = ToraStatusTheme.colors
    val shapes = ToraIrisTheme.shapes
    val motion = ToraIrisTheme.motion
    val density = LocalDensity.current
    val haptics = rememberToraHaptics()
    val scope = rememberCoroutineScope()
    val maxOffsetPx = with(density) { 128.dp.toPx() }
    val triggerThresholdPx = with(density) { 84.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var triggeredHaptic by remember { mutableStateOf(false) }
    val swipeDir by remember {
        derivedStateOf {
            when {
                offsetX.value > 6f -> 1
                offsetX.value < -6f -> -1
                else -> 0
            }
        }
    }
    val isArmed by remember(triggerThresholdPx) {
        derivedStateOf { abs(offsetX.value) >= triggerThresholdPx }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .irisCardShadow(shapes.lg, IrisCardElevation.Card)
            .clip(shapes.lg)
            .semantics {
                if (enabled) {
                    customActions = listOf(
                        CustomAccessibilityAction(rightActionLabel) { onSwipeRight(); true },
                        CustomAccessibilityAction(leftActionLabel) { onSwipeLeft(); true }
                    )
                }
            }
    ) {
        if (swipeDir > 0) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val progress = (offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
                        drawRect(statusColors.delivered.copy(alpha = 0.10f + progress * 0.16f))
                    }
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val progress = (offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
                        val s = 0.78f + (0.22f * progress)
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + (0.65f * progress)
                    }
                ) {
                    ToraStatusPill(
                        text = rightActionLabel,
                        leadingToraIcon = rightActionIcon,
                        backgroundColor = if (isArmed) statusColors.delivered else ToraIrisTheme.colors.surfaceElevated,
                        contentColor = if (isArmed) {
                            if (ToraIrisTheme.colors.isDark) Color(0xFF052E16) else Color.White
                        } else statusColors.delivered
                    )
                }
            }
        } else if (swipeDir < 0) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val progress = (-offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
                        drawRect(statusColors.error.copy(alpha = 0.10f + progress * 0.16f))
                    }
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val progress = (-offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
                        val s = 0.78f + (0.22f * progress)
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + (0.65f * progress)
                    }
                ) {
                    ToraStatusPill(
                        text = leftActionLabel,
                        leadingToraIcon = leftActionIcon,
                        backgroundColor = if (isArmed) IrisTheme.colors.destructiveContainer else ToraIrisTheme.colors.surfaceElevated,
                        contentColor = if (isArmed) Color.White else statusColors.error
                    )
                }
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
                                haptics.perform(ToraHapticKind.Snap)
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
                                    offsetX.animateTo(0f, motion.smoothFloat)
                                    onSwipeRight()
                                }
                                current <= -triggerThresholdPx -> {
                                    offsetX.animateTo(0f, motion.smoothFloat)
                                    onSwipeLeft()
                                }
                                else -> {
                                    offsetX.animateTo(0f, motion.smoothFloat)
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
