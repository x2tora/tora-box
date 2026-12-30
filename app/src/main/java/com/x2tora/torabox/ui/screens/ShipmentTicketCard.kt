package com.x2tora.torabox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.ui.components.formatReadableWaybill
import com.x2tora.torabox.ui.designsystem.ToraStageRouteStepper
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.ui.theme.iris.tabular
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisTicketDivider
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.core.IrisTicketShape

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShipmentTicketCard(
    shipment: ShipmentRecord,
    carrier: CarrierInfo?,
    carrierShort: String,
    semanticColor: Color,
    selectedStageIndex: Int?,
    onSelectStageIndex: (Int?) -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val isDarkTheme = colors.isDark
    val haptics = rememberToraHaptics()
    val pipeline = carrier?.stagePipeline.orEmpty()

    val density = LocalDensity.current
    var topSectionHeightPx by remember { mutableIntStateOf(0) }
    val notchY = if (topSectionHeightPx > 0) {
        topSectionHeightPx + with(density) { 10.dp.toPx() }
    } else {
        -1f
    }
    val ticketShape = remember(notchY) {
        IrisTicketShape(
            cornerRadius = 24.dp,
            notchRadius = 10.dp,
            notchCenterYPx = notchY
        )
    }
    val carrierAccent = remember(carrier?.accentColorHex, shipment.colorHex, isDarkTheme) {
        Color(carrier?.accentColorHex ?: shipment.colorHex)
    }
    val formattedWaybill = remember(shipment.waybillNumber) {
        formatReadableWaybill(shipment.waybillNumber)
    }

    ToraHeroCard(
        modifier = modifier,
        accentColor = semanticColor,
        shape = ticketShape,
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { topSectionHeightPx = it.height }
                .padding(spacing.heroPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(shapes.pill)
                    .background(semanticColor)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(semanticColor)
                    )
                    IrisText(
                        text = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label },
                        style = typo.titleLarge,
                        color = semanticColor
                    )
                }
                if (shipment.estimatedDeliveryLabel.isNotBlank()) {
                    ToraStatusPill(
                        text = shipment.estimatedDeliveryLabel,
                        backgroundColor = statusColors.accentSoft,
                        contentColor = colors.accentText
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(shapes.sm)
                        .background(carrierAccent.copy(alpha = if (isDarkTheme) 0.20f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    ToraDuotoneIcon(
                        icon = ToraBoxIconCatalog.resolveIcon(shipment.iconKey),
                        contentDescription = null,
                        size = 26.dp,
                        primaryColor = carrierAccent,
                        secondaryColor = carrierAccent,
                        secondaryAlpha = 0.35f
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                ) {
                    IrisText(
                        text = shipment.displayTitle(carrierShort),
                        style = typo.titleMedium,
                        color = colors.content
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
                        modifier = Modifier
                            .clip(shapes.pill)
                            .toraPressable(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(shipment.waybillNumber))
                                    onNotify("송장번호를 복사했습니다")
                                },
                                pressedScale = 0.96f,
                                haptic = ToraHapticKind.Confirm
                            )
                            .padding(vertical = 2.dp, horizontal = spacing.xxs)
                    ) {
                        IrisText(
                            text = "${carrier?.nameKo ?: shipment.carrierId} · $formattedWaybill",
                            style = typo.bodySmall.tabular(),
                            color = colors.contentSecondary
                        )
                        ToraMonoIcon(
                            icon = SolarBoldDuotoneIcons.Copy,
                            contentDescription = "송장번호 복사",
                            tint = colors.accentText,
                            size = 14.dp
                        )
                    }
                }
            }

            if (shipment.anomalyType != null || shipment.lastSyncSource.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    shipment.anomalyType?.let { anomaly ->
                        ToraStatusPill(
                            text = "${anomaly.badgeText} · ${anomaly.label}",
                            backgroundColor = statusColors.error.copy(alpha = 0.14f),
                            contentColor = statusColors.error
                        )
                    }
                    if (shipment.lastSyncSource.isNotBlank()) {
                        val diag = if (shipment.lastLatencyMs > 0L) {
                            "${shipment.lastSyncSource} · ${shipment.lastLatencyMs}ms"
                        } else shipment.lastSyncSource
                        ToraStatusPill(
                            text = diag,
                            backgroundColor = colors.surfaceVariant,
                            contentColor = colors.contentSecondary
                        )
                    }
                }
            }
        }

        // Perforated boarding-pass tear line aligned with the card's semicircular notches
        IrisTicketDivider(color = ToraIrisTheme.colors.hairlineStrong)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.heroPadding,
                    end = spacing.heroPadding,
                    top = spacing.xs,
                    bottom = spacing.heroPadding
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            if (pipeline.isNotEmpty()) {
                val clampedIdx = shipment.currentCarrierStageIndex.coerceIn(0, pipeline.lastIndex)
                val activeStage = pipeline.getOrNull(clampedIdx)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IrisText(
                        text = "${carrierShort} 배송 진행단계",
                        style = typo.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.content
                    )
                    IrisText(
                        text = "${clampedIdx + 1}/${pipeline.size} · ${activeStage?.description.orEmpty()}",
                        style = typo.numericCaption,
                        color = semanticColor
                    )
                }
                ToraStageRouteStepper(
                    stages = pipeline.map { it.stageName },
                    activeIndex = clampedIdx,
                    accentColor = semanticColor,
                    selectedIndex = selectedStageIndex,
                    onStageClick = { idx ->
                        haptics.perform(ToraHapticKind.Snap)
                        onSelectStageIndex(if (selectedStageIndex == idx) null else idx)
                    }
                )
                AnimatedVisibility(
                    visible = selectedStageIndex != null && selectedStageIndex in pipeline.indices,
                    enter = ToraBoxMotion.expandEnter(),
                    exit = ToraBoxMotion.shrinkExit()
                ) {
                    val idx = selectedStageIndex ?: 0
                    val step = pipeline.getOrNull(idx)
                    if (step != null) {
                        val matchedEvent = shipment.events.firstOrNull {
                            it.carrierStageIndex == idx || it.phase == step.mappedPhase
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shapes.sm)
                                .background(statusColors.accentSoft)
                                .padding(horizontal = spacing.sm, vertical = spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IrisText(
                                    text = "${idx + 1}단계 · ${step.stageName}",
                                    style = typo.numericCaption.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accentText
                                )
                                if (matchedEvent?.displayTime?.isNotBlank() == true) {
                                    IrisText(
                                        text = matchedEvent.displayTime,
                                        style = typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                                        color = colors.contentSecondary
                                    )
                                }
                            }
                            IrisText(
                                text = matchedEvent?.let { ev ->
                                    listOf(ev.location, ev.description).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { step.description }
                                } ?: if (idx > clampedIdx) "${step.description} (진행 전)" else step.description,
                                style = typo.caption,
                                color = colors.content
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                IrisSecondaryButton(
                    text = if (shipment.isPinned) "고정 해제" else "상단 고정",
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Tap)
                        onTogglePin()
                        onNotify(if (shipment.isPinned) "상단 고정을 해제했습니다" else "홈 상단에 고정했습니다")
                    },
                    modifier = Modifier.weight(1f)
                )
                IrisSecondaryButton(
                    text = if (shipment.isArchived) "복원" else "보관",
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Confirm)
                        onToggleArchive()
                        onNotify(if (shipment.isArchived) "활성 목록으로 복원했습니다" else "보관함으로 이동했습니다")
                    },
                    modifier = Modifier.weight(0.85f)
                )
                IrisPrimaryButton(
                    text = "더보기",
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Tap)
                        onOpenMoreSheet()
                    },
                    modifier = Modifier.weight(0.95f)
                )
            }
        }
    }
}
