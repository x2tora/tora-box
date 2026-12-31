package com.x2tora.torabox.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.HomeSortOption
import com.x2tora.torabox.model.PendingCaptureItem
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.ui.components.formatReadableWaybill
import com.x2tora.torabox.ui.designsystem.ToraOdometerText
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSubtleHairline
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.ui.theme.iris.tabular
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.irisClickable
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.popups.IrisMenuItem
import dev.irisui.popups.IrisPopupMenuBox

@Composable
private fun localizedSortLabel(option: HomeSortOption): String = when (option) {
    HomeSortOption.LATEST -> stringResource(R.string.sort_latest)
    HomeSortOption.OUT_FOR_DELIVERY_FIRST -> stringResource(R.string.sort_out_for_delivery)
    HomeSortOption.ETA_SOONEST -> stringResource(R.string.sort_eta_soonest)
    HomeSortOption.NAME -> stringResource(R.string.sort_name)
}

@Composable
internal fun ClipboardCandidateBanner(
    waybill: String,
    sidePad: Dp,
    onQuickTrack: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing

    ToraHeroCard(
        accentColor = colors.accent,
        shape = shapes.lg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePad),
        contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(shapes.nestedCard12)
                    .background(statusColors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                ToraDuotoneIcon(
                    icon = SolarBoldDuotoneIcons.WaybillSlip,
                    contentDescription = null,
                    size = 20.dp,
                    primaryColor = colors.accent,
                    secondaryColor = colors.accent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                IrisText(
                    text = stringResource(R.string.home_clipboard_detected),
                    style = typo.captionStrong,
                    color = colors.accentText
                )
                IrisText(
                    text = formatReadableWaybill(waybill),
                    style = typo.numericBody.copy(fontWeight = FontWeight.Bold),
                    color = colors.content,
                    maxLines = 1
                )
            }
            ToraStatusPill(
                text = stringResource(R.string.home_clipboard_quick_track),
                backgroundColor = colors.accent,
                contentColor = colors.onAccent,
                onClick = onQuickTrack
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(shapes.pill)
                    .irisClickable(onClick = onDismiss, haptic = IrisHaptic.Tick),
                contentAlignment = Alignment.Center
            ) {
                ToraMonoIcon(
                    icon = SolarBoldDuotoneIcons.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = colors.contentTertiary,
                    size = 18.dp
                )
            }
        }
    }
}

@Composable
internal fun PendingCaptureBanner(
    latestPending: PendingCaptureItem,
    pendingCount: Int,
    sidePad: Dp,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing

    ToraHeroCard(
        accentColor = statusColors.delivered,
        shape = shapes.lg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePad),
        contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(shapes.nestedCard12)
                    .background(statusColors.delivered.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                ToraDuotoneIcon(
                    icon = SolarBoldDuotoneIcons.SmsParse,
                    contentDescription = null,
                    size = 20.dp,
                    primaryColor = statusColors.delivered,
                    secondaryColor = statusColors.delivered,
                    secondaryAlpha = 0.35f
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                IrisText(
                    text = stringResource(R.string.home_pending_capture_title, latestPending.sourceAppLabel, pendingCount),
                    style = typo.numericCaption,
                    color = statusColors.delivered
                )
                IrisText(
                    text = listOf(latestPending.itemNameHint, formatReadableWaybill(latestPending.waybillNumber))
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = typo.bodySmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ToraStatusPill(
                text = stringResource(R.string.action_register),
                backgroundColor = statusColors.delivered,
                contentColor = if (colors.isDark) Color(0xFF052E16) else Color.White,
                onClick = onAccept
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(shapes.pill)
                    .irisClickable(onClick = onDismiss, haptic = IrisHaptic.Tick),
                contentAlignment = Alignment.Center
            ) {
                ToraMonoIcon(
                    icon = SolarBoldDuotoneIcons.Close,
                    contentDescription = stringResource(R.string.action_dismiss),
                    tint = colors.contentTertiary,
                    size = 18.dp
                )
            }
        }
    }
}

@Composable
internal fun StatusKpiStrip(
    inTransitCount: Int,
    outForDeliveryCount: Int,
    deliveredCount: Int,
    activeFilterTab: Int,
    sidePad: Dp,
    onToggleTab: (Int) -> Unit
) {
    val statusColors = ToraStatusTheme.colors
    val spacing = ToraIrisTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePad),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        StatusKpiTile(
            label = stringResource(R.string.home_kpi_in_transit),
            count = inTransitCount,
            accentColor = statusColors.transit,
            selected = activeFilterTab == 1,
            onClick = { onToggleTab(1) },
            modifier = Modifier.weight(1f)
        )
        StatusKpiTile(
            label = stringResource(R.string.home_kpi_out_for_delivery),
            count = outForDeliveryCount,
            accentColor = statusColors.outForDelivery,
            selected = activeFilterTab == 2,
            onClick = { onToggleTab(2) },
            modifier = Modifier.weight(1f)
        )
        StatusKpiTile(
            label = stringResource(R.string.home_kpi_delivered),
            count = deliveredCount,
            accentColor = statusColors.delivered,
            selected = activeFilterTab == 3,
            onClick = { onToggleTab(3) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun TodayDeliveryBriefingCard(
    outForDeliveryShipments: List<ShipmentRecord>,
    doorLockHint: String,
    context: Context,
    sidePad: Dp,
    onOpenShipmentDetail: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val haptics = rememberToraHaptics()
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val absenceMsg = stringResource(R.string.home_briefing_absence_msg)
    val doorSuffixFmt = stringResource(R.string.home_briefing_absence_door_suffix)
    val copiedMsg = stringResource(R.string.toast_door_lock_copied)
    val dialFailedMsg = stringResource(R.string.toast_dial_failed)

    ToraHeroCard(
        accentColor = statusColors.outForDelivery,
        shape = shapes.lg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePad),
        contentPadding = PaddingValues(spacing.md)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColors.outForDelivery)
                    )
                    IrisText(
                        text = stringResource(R.string.home_briefing_title, outForDeliveryShipments.size),
                        style = typo.label.tabular().copy(fontWeight = FontWeight.Bold),
                        color = colors.content
                    )
                }
                ToraStatusPill(
                    text = stringResource(R.string.home_briefing_copy_absence),
                    backgroundColor = statusColors.accentSoft,
                    contentColor = colors.accentText,
                    leadingToraIcon = SolarBoldDuotoneIcons.Copy,
                    onClick = {
                        val msg = buildString {
                            append(absenceMsg)
                            if (doorLockHint.isNotBlank()) {
                                append(String.format(doorSuffixFmt, doorLockHint))
                            }
                        }
                        clipboardManager.setText(AnnotatedString(msg))
                        haptics.perform(ToraHapticKind.Confirm)
                        onNotify(copiedMsg)
                    }
                )
            }

            outForDeliveryShipments.take(3).forEachIndexed { idx, item ->
                if (idx > 0) ToraSubtleHairline()
                val cShort = KoreanCarrierCatalog.findById(item.carrierId)?.shortName ?: item.carrierId
                val driverEv = item.events.firstOrNull { it.driverPhone.isNotBlank() }
                val driverLabel = driverEv?.driverName?.takeIf { it.isNotBlank() }?.let {
                    stringResource(R.string.home_briefing_driver_suffix, it)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shapes.nestedCard16)
                        .toraPressable(
                            onClick = { onOpenShipmentDetail(item.id) },
                            pressedScale = 0.98f,
                            haptic = ToraHapticKind.Tap
                        )
                        .padding(vertical = spacing.xxs, horizontal = spacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        IrisText(
                            text = item.displayTitle(cShort),
                            style = typo.body.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = buildString {
                            append(cShort)
                            val loc = item.events.firstOrNull()?.location.orEmpty()
                            if (loc.isNotBlank()) append(" · ").append(loc)
                            if (!driverLabel.isNullOrBlank()) {
                                append(" · ").append(driverLabel)
                            }
                        }
                        IrisText(
                            text = sub,
                            style = typo.caption,
                            color = colors.contentSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (driverEv != null) {
                        ToraStatusPill(
                            text = stringResource(R.string.home_briefing_call),
                            backgroundColor = colors.surfaceVariant,
                            contentColor = colors.accentText,
                            leadingToraIcon = SolarBoldDuotoneIcons.Phone,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${driverEv.driverPhone}"))
                                    )
                                }.onFailure {
                                    onNotify(dialFailedMsg)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeFilterChipBar(
    sortOption: HomeSortOption,
    showSortMenu: Boolean,
    onShowSortMenuChange: (Boolean) -> Unit,
    onChangeSortOption: (HomeSortOption) -> Unit,
    activeFilterTab: Int,
    activeShipmentsSize: Int,
    groupByStatus: Boolean,
    onToggleGroupByStatus: () -> Unit,
    stalledCount: Int,
    anomalyOnly: Boolean,
    onToggleAnomalyOnly: () -> Unit,
    pinnedCount: Int,
    pinnedOnly: Boolean,
    onTogglePinnedOnly: () -> Unit,
    availableTags: List<String>,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
    deliveredCount: Int,
    onArchiveAllDelivered: () -> Unit,
    hasActiveFilters: Boolean,
    onResetFilters: () -> Unit,
    sidePad: Dp
) {
    val statusColors = ToraStatusTheme.colors
    IrisChipRow(contentPadding = PaddingValues(horizontal = sidePad)) {
        item(key = "sort_cycle") {
            val sortOptions = HomeSortOption.entries
            IrisPopupMenuBox(
                expanded = showSortMenu,
                onDismissRequest = { onShowSortMenuChange(false) },
                menu = {
                    sortOptions.forEach { opt ->
                        IrisMenuItem(
                            text = localizedSortLabel(opt),
                            checked = opt == sortOption,
                            onClick = { onChangeSortOption(opt) }
                        )
                    }
                }
            ) {
                IrisChip(
                    text = localizedSortLabel(sortOption),
                    selected = false,
                    trailingIcon = SolarBoldDuotoneIcons.ChevronDown.vector,
                    onClick = { onShowSortMenuChange(true) }
                )
            }
        }
        if (activeFilterTab == 0 && activeShipmentsSize >= 2) {
            item(key = "filter_group_toggle") {
                IrisChip(
                    text = stringResource(R.string.home_filter_group_by_status),
                    selected = groupByStatus,
                    onClick = onToggleGroupByStatus
                )
            }
        }
        if (stalledCount > 0) {
            item(key = "filter_anomaly") {
                IrisChip(
                    text = stringResource(R.string.home_filter_anomaly, stalledCount),
                    selected = anomalyOnly,
                    badge = !anomalyOnly,
                    onClick = onToggleAnomalyOnly
                )
            }
        }
        if (pinnedCount > 0) {
            item(key = "filter_pinned") {
                IrisChip(
                    text = stringResource(R.string.home_filter_pinned, pinnedCount),
                    selected = pinnedOnly,
                    onClick = onTogglePinnedOnly
                )
            }
        }
        items(availableTags, key = { "tag_$it" }) { tag ->
            val tagSelected = selectedTag == tag
            IrisChip(
                text = "#$tag",
                selected = tagSelected,
                onClick = { onSelectTag(if (tagSelected) null else tag) }
            )
        }
        if (deliveredCount > 0) {
            item(key = "archive_all_delivered") {
                ToraStatusPill(
                    text = stringResource(R.string.home_filter_archive_delivered, deliveredCount),
                    backgroundColor = statusColors.delivered.copy(alpha = 0.14f),
                    contentColor = statusColors.delivered,
                    minHeight = 32.dp,
                    onClick = onArchiveAllDelivered
                )
            }
        }
        if (hasActiveFilters) {
            item(key = "filter_reset") {
                IrisChip(
                    text = stringResource(R.string.home_filter_show_all),
                    selected = false,
                    onClick = onResetFilters
                )
            }
        }
    }
}

@Composable
private fun StatusKpiTile(
    label: String,
    count: Int,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IrisTheme.colors
    val tc = ToraIrisTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val bg = if (selected) {
        androidx.compose.ui.graphics.lerp(tc.surfaceBase, accentColor, if (tc.isDark) 0.22f else 0.12f)
    } else {
        tc.surfaceBase
    }

    ToraSurfaceCard(
        modifier = modifier,
        selected = selected,
        selectedAccent = accentColor,
        containerColor = bg,
        contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.sm),
        pressedScale = 0.96f,
        haptic = ToraHapticKind.Tap,
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            IrisText(
                text = label,
                style = if (selected) typo.captionStrong else typo.caption,
                color = if (selected) accentColor else colors.contentSecondary,
                maxLines = 1
            )
            ToraOdometerText(
                count = count,
                suffix = "",
                style = typo.numericTitle,
                color = if (count > 0 || selected) accentColor else colors.contentTertiary
            )
        }
    }
}

@Composable
internal fun AccordionGroupHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = ToraIrisTheme.motion.smoothFloat,
        label = "accordionChevron"
    )
    ToraSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = androidx.compose.ui.graphics.lerp(ToraIrisTheme.colors.canvas, colors.surfaceVariant, 0.72f),
        shape = ToraIrisTheme.shapes.md,
        showShadow = false,
        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.xs),
        pressedScale = 0.98f,
        haptic = ToraHapticKind.Snap,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                IrisText(
                    text = title,
                    style = typo.label,
                    color = colors.content
                )
                ToraStatusPill(
                    text = "$count",
                    backgroundColor = statusColors.accentSoft,
                    contentColor = colors.accentText
                )
            }
            IrisIcon(
                imageVector = SolarBoldDuotoneIcons.ChevronRight.vector,
                contentDescription = if (expanded) {
                    stringResource(R.string.action_collapse)
                } else {
                    stringResource(R.string.action_expand)
                },
                tint = colors.contentSecondary,
                size = 18.dp,
                modifier = Modifier.graphicsLayer { rotationZ = rotation }
            )
        }
    }
}
