package com.x2tora.torabox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.ui.designsystem.ToraAnchoredMenu
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraCompactRouteTrack
import com.x2tora.torabox.ui.designsystem.ToraDialog
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraMotion
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.toraPressScale
import com.x2tora.torabox.ui.designsystem.toraShimmer
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraIconSpec
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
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

@Composable
fun phaseSemanticColor(phase: StandardDeliveryPhase): Color {
    val colors = ToraTheme.colors
    return when (phase) {
        StandardDeliveryPhase.PREPARING -> colors.textSecondary
        StandardDeliveryPhase.PICKED_UP -> colors.statusTransit
        StandardDeliveryPhase.IN_TRANSIT -> colors.statusTransit
        StandardDeliveryPhase.ARRIVED_AT_BRANCH -> colors.brandPrimary
        StandardDeliveryPhase.OUT_FOR_DELIVERY -> colors.statusOutForDelivery
        StandardDeliveryPhase.DELIVERED -> colors.statusDelivered
        StandardDeliveryPhase.EXCEPTION -> colors.statusError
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
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    ToraCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(ToraShapes.card)
                    .background(colors.brandSoft),
                contentAlignment = Alignment.Center
            ) {
                ToraDuotoneIcon(
                    icon = icon,
                    contentDescription = null,
                    size = 34.dp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            BasicText(
                text = title,
                style = typo.titleSmall.copy(
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            BasicText(
                text = subtitle,
                style = typo.bodyMedium.copy(
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(20.dp))
                ToraButton(
                    text = actionLabel,
                    onClick = onAction,
                    variant = ToraButtonVariant.Primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                ToraButton(
                    text = secondaryActionLabel,
                    onClick = onSecondaryAction,
                    variant = ToraButtonVariant.Secondary,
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
    ToraDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismiss
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToraButton(
                text = "취소",
                onClick = onDismiss,
                variant = ToraButtonVariant.Secondary,
                modifier = Modifier.weight(1f)
            )
            ToraButton(
                text = confirmText,
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                variant = if (isDestructive) ToraButtonVariant.Destructive else ToraButtonVariant.Primary,
                modifier = Modifier.weight(1f)
            )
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
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    ToraCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "${selectedCount}건 선택됨",
                    style = typo.titleSmall.copy(
                        color = colors.brandPrimary,
                        fontFeatureSettings = "tnum"
                    )
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToraBadge(
                        text = if (allSelected) "선택 해제" else "전체 선택",
                        backgroundColor = colors.surfaceMuted,
                        contentColor = colors.textPrimary,
                        onClick = onToggleSelectAll
                    )
                    ToraIconButton(onClick = onExitSelection, size = 40.dp) {
                        ToraMonoIcon(
                            icon = SolarBoldDuotoneIcons.Close,
                            contentDescription = "선택 모드 닫기",
                            tint = colors.textSecondary,
                            size = 20.dp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToraButton(
                    text = archiveLabel,
                    enabled = selectedCount > 0,
                    onClick = onArchiveSelected,
                    variant = ToraButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                ToraButton(
                    text = if (selectedCount > 0) "삭제 ($selectedCount)" else "삭제",
                    enabled = selectedCount > 0,
                    onClick = onDeleteSelected,
                    variant = ToraButtonVariant.Destructive,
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
    onLongClick: (() -> Unit)? = null,
    onCopyWaybill: ((String) -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onToggleArchive: (() -> Unit)? = null,
    archiveActionLabel: String = "보관함 이동",
    onShare: (() -> Unit)? = null,
    onShareImage: (() -> Unit)? = null,
    onShowQr: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val cardInteractionSource = remember { MutableInteractionSource() }
    val cardPressed by cardInteractionSource.collectIsPressedAsState()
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
    val isDark = ToraTheme.isDark
    val carrierAccent = remember(carrier?.accentColorHex, shipment.colorHex, isDark) {
        val rawHex = carrier?.accentColorHex ?: shipment.colorHex
        val base = Color(rawHex)
        if (isDark) base.copy(alpha = 0.92f) else base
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

    val cardShadowMod = if (!isDark) {
        Modifier.shadow(
            elevation = 2.dp,
            shape = ToraShapes.card,
            clip = false,
            ambientColor = Color(0x140F172A),
            spotColor = Color(0x120F172A)
        )
    } else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = cardAccessibilityLabel
            }
            .toraPressScale(pressed = cardPressed, pressedScale = 0.975f)
            .then(cardShadowMod)
            .clip(ToraShapes.card)
            .background(colors.surface, ToraShapes.card)
            .border(
                width = if (selectionMode && isSelected) 1.5.dp else if (isDark) 1.dp else 0.75.dp,
                color = if (selectionMode && isSelected) colors.brandPrimary else colors.border,
                shape = ToraShapes.card
            )
            .combinedClickable(
                interactionSource = cardInteractionSource,
                indication = null,
                onClick = onClick,
                onLongClick = {
                    if (onLongClick != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                }
            )
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Carrier-branded color avatar
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(ToraShapes.control)
                    .background(carrierAccent.copy(alpha = if (isDark) 0.18f else 0.11f))
                    .border(
                        width = 1.dp,
                        color = carrierAccent.copy(alpha = if (isDark) 0.28f else 0.18f),
                        shape = ToraShapes.control
                    ),
                contentAlignment = Alignment.Center
            ) {
                ToraDuotoneIcon(
                    icon = ToraBoxIconCatalog.resolveIcon(shipment.iconKey),
                    contentDescription = titleText,
                    size = 24.dp,
                    primaryColor = carrierAccent,
                    secondaryColor = carrierAccent,
                    secondaryAlpha = 0.35f
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (shipment.isPinned) {
                        ToraMonoIcon(
                            icon = SolarBoldDuotoneIcons.Pin,
                            contentDescription = "고정됨",
                            tint = colors.brandPrimary,
                            size = 14.dp
                        )
                    }
                    BasicText(
                        text = titleText,
                        style = typo.bodyLarge.copy(
                            fontSize = 16.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BasicText(
                        text = subLine,
                        style = typo.labelMedium.copy(
                            color = if (copiedFeedback) colors.statusDelivered else colors.textSecondary,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (copyCallback != null) {
                        Box(
                            modifier = Modifier
                                .clip(ToraShapes.badge)
                                .clickable {
                                    clipboardManager.setText(AnnotatedString(shipment.waybillNumber))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    copiedFeedback = true
                                    copyCallback(shipment.waybillNumber)
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ToraMonoIcon(
                                icon = if (copiedFeedback) SolarBoldDuotoneIcons.Check else SolarBoldDuotoneIcons.Copy,
                                contentDescription = "송장번호 복사",
                                tint = if (copiedFeedback) colors.statusDelivered else colors.textMuted,
                                size = 13.dp
                            )
                        }
                    }
                }
            }

            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.brandPrimary else Color.Transparent)
                        .border(
                            width = 1.6.dp,
                            color = if (isSelected) colors.brandPrimary else colors.textMuted.copy(alpha = 0.5f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        ToraMonoIcon(
                            icon = SolarBoldDuotoneIcons.Check,
                            contentDescription = "선택됨",
                            tint = colors.brandOnPrimary,
                            size = 16.dp
                        )
                    }
                }
            } else {
                val quickActions = remember(
                    shipment.isPinned,
                    archiveActionLabel,
                    onCopyWaybill != null,
                    onTogglePin != null,
                    onToggleArchive != null,
                    onShare != null,
                    onShareImage != null,
                    onShowQr != null,
                    onDelete != null
                ) {
                    buildList<Pair<String, () -> Unit>> {
                        if (onCopyWaybill != null) {
                            add("송장번호 복사" to {
                                clipboardManager.setText(AnnotatedString(shipment.waybillNumber))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                copiedFeedback = true
                                onCopyWaybill(shipment.waybillNumber)
                            })
                        }
                        if (onTogglePin != null) {
                            add((if (shipment.isPinned) "고정 해제" else "상단 고정") to onTogglePin)
                        }
                        if (onToggleArchive != null) {
                            add(archiveActionLabel to onToggleArchive)
                        }
                        if (onShareImage != null) {
                            add("이미지 카드 공유" to onShareImage)
                        }
                        if (onShowQr != null) {
                            add("QR 코드 공유" to onShowQr)
                        }
                        if (onShare != null) {
                            add("텍스트 공유" to onShare)
                        }
                        if (onDelete != null) {
                            add("삭제" to onDelete)
                        }
                    }
                }
                val destructiveIdx = if (onDelete != null) setOf(quickActions.lastIndex) else emptySet()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(ToraShapes.badge)
                            .background(semanticColor.copy(alpha = if (isDark) 0.18f else 0.11f))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(semanticColor)
                        )
                        BasicText(
                            text = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label },
                            style = typo.caption.copy(
                                fontWeight = FontWeight.Bold,
                                color = semanticColor
                            ),
                            maxLines = 1
                        )
                    }
                    if (quickActions.isNotEmpty()) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { showQuickMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                ToraMonoIcon(
                                    icon = SolarBoldDuotoneIcons.MoreVert,
                                    contentDescription = "추가 작업",
                                    tint = colors.textMuted,
                                    size = 18.dp
                                )
                            }
                            ToraAnchoredMenu(
                                expanded = showQuickMenu,
                                items = quickActions.map { it.first },
                                selectedIndex = -1,
                                onDismissRequest = { showQuickMenu = false },
                                onSelect = { idx -> quickActions.getOrNull(idx)?.second?.invoke() },
                                alignment = Alignment.TopEnd,
                                offsetYDp = 34f,
                                destructiveIndices = destructiveIdx
                            )
                        }
                    }
                }
            }
        }

        // Recessed live scan & ETA highlight strip (puts key status front-and-center)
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
                    .clip(ToraShapes.control)
                    .background(
                        if (liveAnomaly != null) colors.statusError.copy(alpha = if (isDark) 0.14f else 0.07f)
                        else colors.surfaceMuted.copy(alpha = if (isDark) 0.75f else 0.72f)
                    )
                    .then(if (isRefreshing) Modifier.toraShimmer() else Modifier)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (eventSummary.isNotBlank()) {
                    BasicText(
                        text = eventSummary,
                        style = typo.bodyMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val metaParts = buildList {
                    if (isRefreshing) add("업데이트 중" to colors.brandTextOnSoft)
                    else if (liveAnomaly != null) add("${liveAnomaly.badgeText} · ${liveAnomaly.label}" to colors.statusError)
                    else if (hasEta) add(shipment.estimatedDeliveryLabel to colors.brandTextOnSoft)
                    if (hasTag) add("#${shipment.groupTag}" to colors.textSecondary)
                }
                if (metaParts.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        metaParts.forEachIndexed { idx, (text, tint) ->
                            if (idx > 0) {
                                BasicText(
                                    text = "·",
                                    style = typo.caption.copy(color = colors.textMuted)
                                )
                            }
                            BasicText(
                                text = text,
                                style = typo.caption.copy(
                                    color = tint,
                                    fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Medium
                                ),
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

@Composable
fun SwipeableShipmentCard(
    enabled: Boolean,
    rightActionLabel: String = "보관",
    leftActionLabel: String = "삭제",
    rightActionIcon: ToraIconSpec = ToraCustomIcons.ArchiveBox,
    leftActionIcon: ToraIconSpec = SolarBoldDuotoneIcons.Delete,
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = ToraTheme.colors
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxOffsetPx = with(density) { 128.dp.toPx() }
    val triggerThresholdPx = with(density) { 84.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var triggeredHaptic by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(ToraShapes.card)
    ) {
        if (offsetX.value > 6f) {
            val progress = (offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
            val armed = progress >= 1f
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.statusDelivered.copy(alpha = 0.08f + progress * 0.16f))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val s = 0.78f + (0.22f * progress)
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + (0.65f * progress)
                    }
                ) {
                    ToraBadge(
                        text = rightActionLabel,
                        leadingIcon = rightActionIcon,
                        backgroundColor = if (armed) colors.statusDelivered else colors.surface,
                        contentColor = if (armed) Color.White else colors.statusDelivered
                    )
                }
            }
        } else if (offsetX.value < -6f) {
            val progress = (-offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
            val armed = progress >= 1f
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.statusError.copy(alpha = 0.08f + progress * 0.16f))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val s = 0.78f + (0.22f * progress)
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + (0.65f * progress)
                    }
                ) {
                    ToraBadge(
                        text = leftActionLabel,
                        leadingIcon = leftActionIcon,
                        backgroundColor = if (armed) colors.statusError else colors.surface,
                        contentColor = if (armed) Color.White else colors.statusError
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
                                    offsetX.animateTo(0f, tween(ToraMotion.ExitMs, easing = ToraMotion.Easing))
                                    onSwipeRight()
                                }
                                current <= -triggerThresholdPx -> {
                                    offsetX.animateTo(0f, tween(ToraMotion.ExitMs, easing = ToraMotion.Easing))
                                    onSwipeLeft()
                                }
                                else -> {
                                    offsetX.animateTo(0f, tween(ToraMotion.FeedbackMs, easing = ToraMotion.Easing))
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
