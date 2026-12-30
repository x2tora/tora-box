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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
                    text = "복사한 송장번호 감지됨",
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
                text = "바로 조회",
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
                    contentDescription = "닫기",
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
                    text = "${latestPending.sourceAppLabel} 알림 송장 (${pendingCount}건)",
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
                text = "등록",
                backgroundColor = statusColors.delivered,
                contentColor = Color.White,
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
                    contentDescription = "무시",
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
            label = "이동중",
            count = inTransitCount,
            accentColor = statusColors.transit,
            selected = activeFilterTab == 1,
            onClick = { onToggleTab(1) },
            modifier = Modifier.weight(1f)
        )
        StatusKpiTile(
            label = "오늘 도착",
            count = outForDeliveryCount,
            accentColor = statusColors.outForDelivery,
            selected = activeFilterTab == 2,
            onClick = { onToggleTab(2) },
            modifier = Modifier.weight(1f)
        )
        StatusKpiTile(
            label = "배송완료",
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
                        text = "오늘 도착 예정 ${outForDeliveryShipments.size}건",
                        style = typo.label.tabular().copy(fontWeight = FontWeight.Bold),
                        color = colors.content
                    )
                }
                ToraStatusPill(
                    text = "부재 문구 복사",
                    backgroundColor = statusColors.accentSoft,
                    contentColor = colors.accentText,
                    leadingToraIcon = SolarBoldDuotoneIcons.Copy,
                    onClick = {
                        val msg = buildString {
                            append("안녕하세요, 택배 기사님. 부재 중이니 문 앞에 안전하게 놓아주세요. 감사합니다.")
                            if (doorLockHint.isNotBlank()) {
                                append(" (출입 안내: ").append(doorLockHint).append(")")
                            }
                        }
                        clipboardManager.setText(AnnotatedString(msg))
                        haptics.perform(ToraHapticKind.Confirm)
                        onNotify("부재 요청 문구를 복사했습니다")
                    }
                )
            }

            outForDeliveryShipments.take(3).forEachIndexed { idx, item ->
                if (idx > 0) ToraSubtleHairline()
                val cShort = KoreanCarrierCatalog.findById(item.carrierId)?.shortName ?: item.carrierId
                val driverEv = item.events.firstOrNull { it.driverPhone.isNotBlank() }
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
                            if (driverEv?.driverName?.isNotBlank() == true) {
                                append(" · ").append(driverEv.driverName).append(" 기사님")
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
                            text = "전화",
                            backgroundColor = colors.surfaceVariant,
                            contentColor = colors.accentText,
                            leadingToraIcon = SolarBoldDuotoneIcons.Phone,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${driverEv.driverPhone}"))
                                    )
                                }.onFailure {
                                    onNotify("전화 앱을 열 수 없습니다")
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
                            text = opt.label,
                            checked = opt == sortOption,
                            onClick = { onChangeSortOption(opt) }
                        )
                    }
                }
            ) {
                IrisChip(
                    text = "${sortOption.label} ▾",
                    selected = false,
                    onClick = { onShowSortMenuChange(true) }
                )
            }
        }
        if (activeFilterTab == 0 && activeShipmentsSize >= 2) {
            item(key = "filter_group_toggle") {
                IrisChip(
                    text = "상태별 묶기",
                    selected = groupByStatus,
                    onClick = onToggleGroupByStatus
                )
            }
        }
        if (stalledCount > 0) {
            item(key = "filter_anomaly") {
                IrisChip(
                    text = "주의 ${stalledCount}건",
                    selected = anomalyOnly,
                    badge = !anomalyOnly,
                    onClick = onToggleAnomalyOnly
                )
            }
        }
        if (pinnedCount > 0) {
            item(key = "filter_pinned") {
                IrisChip(
                    text = "고정됨 $pinnedCount",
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
                    text = "완료 ${deliveredCount}건 보관",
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
                    text = "전체 보기",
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
    val bg = if (selected) accentColor.copy(alpha = if (tc.isDark) 0.22f else 0.12f) else tc.surfaceBase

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
                suffix = "건",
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
        containerColor = colors.surfaceVariant.copy(alpha = if (colors.isDark) 0.55f else 0.65f),
        shape = ToraIrisTheme.shapes.md,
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
                    text = "${count}건",
                    backgroundColor = statusColors.accentSoft,
                    contentColor = colors.accentText
                )
            }
            IrisIcon(
                imageVector = SolarBoldDuotoneIcons.ChevronRight.vector,
                contentDescription = if (expanded) "접기" else "펼치기",
                tint = colors.contentSecondary,
                size = 18.dp,
                modifier = Modifier.graphicsLayer { rotationZ = rotation }
            )
        }
    }
}
