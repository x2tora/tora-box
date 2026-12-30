package com.x2tora.torabox.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.HomeSortOption
import com.x2tora.torabox.model.PendingCaptureItem
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.SwipeActionOption
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.components.QrCodeShareDialog
import com.x2tora.torabox.ui.components.ShipmentShareRenderer
import com.x2tora.torabox.ui.components.ShipmentSummaryCard
import com.x2tora.torabox.ui.components.SwipeableShipmentCard
import com.x2tora.torabox.ui.components.formatReadableWaybill
import com.x2tora.torabox.ui.designsystem.IrisPullToRefresh
import com.x2tora.torabox.ui.designsystem.ShipmentCardSkeleton
import com.x2tora.torabox.ui.designsystem.ToraOdometerText
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraStateTransition
import com.x2tora.torabox.ui.theme.iris.ToraSubtleHairline
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.ui.theme.iris.staggeredEntrance
import com.x2tora.torabox.ui.theme.iris.tabular
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisSearchBar
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.popups.IrisMenuItem
import dev.irisui.popups.IrisPopupMenuBox

@Composable
fun HomeScreen(
    listState: LazyListState,
    scaffoldPadding: PaddingValues,
    state: ToraBoxDataState,
    refreshingIds: Set<String>,
    isProbing: Boolean,
    clipboardCandidateWaybill: String?,
    onDismissClipboardBanner: () -> Unit,
    onQuickTrackAndAdd: (waybill: String, carrierId: String?) -> Unit,
    onOpenAddWithPrefill: (waybill: String?, carrierId: String?) -> Unit,
    onOpenShipmentDetail: (String) -> Unit,
    onRefreshShipment: (String) -> Unit = {},
    onRefreshAllActive: () -> Unit,
    onLoadSampleShipments: () -> Unit,
    onNotify: (String) -> Unit,
    isSearchVisible: Boolean = false,
    onCloseSearch: () -> Unit = {},
    isSelectionMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onEnterSelectionMode: (String) -> Unit = {},
    onToggleSelect: (String) -> Unit = {},
    onArchiveAllDelivered: () -> Unit = {},
    onSwipeArchive: (String) -> Unit = {},
    onTogglePin: (String) -> Unit = {},
    onRequestDeleteSingle: (ShipmentRecord) -> Unit = {},
    onAcceptPendingCapture: (PendingCaptureItem) -> Unit = {},
    onDismissPendingCapture: (String) -> Unit = {},
    onChangeSortOption: (HomeSortOption) -> Unit = {},
    header: (LazyListScope.() -> Unit)? = null
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = rememberToraHaptics()
    val wideDualEnabled = LocalWideDualLayoutEnabled.current
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val motion = ToraIrisTheme.motion
    val isDarkTheme = colors.isDark

    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var activeFilterTab by remember { mutableIntStateOf(0) } // 0=전체, 1=이동중, 2=오늘도착, 3=배송완료
    var pinnedOnly by remember { mutableStateOf(false) }
    var anomalyOnly by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var groupByStatus by remember { mutableStateOf(false) }
    var collapsedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }
    var qrTargetShipment by remember { mutableStateOf<ShipmentRecord?>(null) }

    val activeShipments = remember(state.shipments) {
        state.shipments.filter { !it.isArchived }
    }
    val inTransitCount = remember(activeShipments) {
        activeShipments.count {
            it.currentPhase in setOf(
                StandardDeliveryPhase.PREPARING,
                StandardDeliveryPhase.PICKED_UP,
                StandardDeliveryPhase.IN_TRANSIT,
                StandardDeliveryPhase.ARRIVED_AT_BRANCH
            )
        }
    }
    val outForDeliveryShipments = remember(activeShipments) {
        activeShipments.filter { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
    }
    val outForDeliveryCount = outForDeliveryShipments.size
    val deliveredCount = remember(activeShipments) {
        activeShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
    }
    val pinnedCount = remember(activeShipments) {
        activeShipments.count { it.isPinned }
    }
    val stalledCount = remember(activeShipments) {
        activeShipments.count { (it.anomalyType ?: DeliveryIntelligence.detectAnomaly(it)) != null }
    }
    val availableTags = remember(activeShipments) {
        activeShipments.map { it.groupTag.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val sortOption = state.settings.homeSortOption

    val filteredShipments = remember(
        activeShipments,
        activeFilterTab,
        pinnedOnly,
        anomalyOnly,
        searchQuery,
        selectedTag,
        sortOption
    ) {
        val q = searchQuery.trim().removePrefix("#")
        val baseList = activeShipments.filter { item ->
            val pinOk = !pinnedOnly || item.isPinned
            val anomalyOk = !anomalyOnly || (item.anomalyType ?: DeliveryIntelligence.detectAnomaly(item)) != null
            val tagOk = selectedTag == null || item.groupTag.trim() == selectedTag
            val queryOk = if (q.isEmpty()) true else {
                val carrierName = KoreanCarrierCatalog.findById(item.carrierId)?.nameKo.orEmpty()
                item.waybillNumber.contains(q, ignoreCase = true) ||
                    item.itemName.contains(q, ignoreCase = true) ||
                    item.customTitle.contains(q, ignoreCase = true) ||
                    item.senderName.contains(q, ignoreCase = true) ||
                    item.memo.contains(q, ignoreCase = true) ||
                    item.groupTag.contains(q, ignoreCase = true) ||
                    carrierName.contains(q, ignoreCase = true)
            }
            pinOk && anomalyOk && tagOk && queryOk
        }
        val list = when (activeFilterTab) {
            1 -> baseList.filter {
                it.currentPhase in setOf(
                    StandardDeliveryPhase.PREPARING,
                    StandardDeliveryPhase.PICKED_UP,
                    StandardDeliveryPhase.IN_TRANSIT,
                    StandardDeliveryPhase.ARRIVED_AT_BRANCH
                )
            }
            2 -> baseList.filter { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
            3 -> baseList.filter { it.currentPhase == StandardDeliveryPhase.DELIVERED }
            else -> baseList
        }
        val baseComparator = compareByDescending<ShipmentRecord> { it.isPinned }
        when (sortOption) {
            HomeSortOption.LATEST -> list.sortedWith(
                baseComparator
                    .thenBy { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                    .thenByDescending { maxOf(it.lastUpdatedEpochMs, it.createdAtEpochMs) }
            )
            HomeSortOption.OUT_FOR_DELIVERY_FIRST -> list.sortedWith(
                baseComparator
                    .thenByDescending { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
                    .thenBy { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                    .thenByDescending { maxOf(it.lastUpdatedEpochMs, it.createdAtEpochMs) }
            )
            HomeSortOption.ETA_SOONEST -> list.sortedWith(
                baseComparator
                    .thenByDescending { it.currentPhase.stepIndex.takeIf { idx -> idx <= 5 } ?: -1 }
                    .thenByDescending { maxOf(it.lastUpdatedEpochMs, it.createdAtEpochMs) }
            )
            HomeSortOption.NAME -> list.sortedWith(
                baseComparator.thenBy {
                    val carrierShort = KoreanCarrierCatalog.findById(it.carrierId)?.shortName ?: it.carrierId
                    it.displayTitle(carrierShort)
                }
            )
        }
    }

    IrisPullToRefresh(
        isRefreshing = refreshingIds.isNotEmpty(),
        onRefresh = {
            haptics.perform(ToraHapticKind.Snap)
            onRefreshAllActive()
        },
        indicatorTopOffset = scaffoldPadding.calculateTopPadding(),
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDualColumn = wideDualEnabled && maxWidth >= 600.dp
            val sidePad = if (isDualColumn) spacing.lg else ((maxWidth - 600.dp) / 2f).coerceAtLeast(spacing.screenHorizontal)

            LazyColumn(
                state = listState,
                flingBehavior = rememberIrisFlingBehavior(),
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(
                    top = scaffoldPadding.calculateTopPadding() + spacing.xs,
                    bottom = scaffoldPadding.calculateBottomPadding() + spacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
            ) {
                header?.invoke(this)
                item(key = "home_inline_search") {
                    AnimatedVisibility(
                        visible = isSearchVisible || searchQuery.isNotEmpty(),
                        enter = ToraBoxMotion.expandEnter(),
                        exit = ToraBoxMotion.shrinkExit()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sidePad),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IrisSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "물품명 · 보낸이 · 송장번호 · #태그 검색",
                                showCancel = false,
                                modifier = Modifier.weight(1f)
                            )
                            ToraStatusPill(
                                text = "취소",
                                backgroundColor = colors.surfaceVariant,
                                contentColor = colors.content,
                                minHeight = 40.dp,
                                onClick = {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                    onCloseSearch()
                                }
                            )
                        }
                    }
                }

                if (!clipboardCandidateWaybill.isNullOrBlank()) {
                    item(key = "clipboard_banner") {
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
                                        text = formatReadableWaybill(clipboardCandidateWaybill),
                                        style = typo.numericBody.copy(fontWeight = FontWeight.Bold),
                                        color = colors.content,
                                        maxLines = 1
                                    )
                                }
                                ToraStatusPill(
                                    text = "바로 조회",
                                    backgroundColor = colors.accent,
                                    contentColor = colors.onAccent,
                                    onClick = {
                                        onDismissClipboardBanner()
                                        onQuickTrackAndAdd(clipboardCandidateWaybill, null)
                                    }
                                )
                                IrisIconButton(
                                    icon = SolarBoldDuotoneIcons.Close.vector,
                                    onClick = onDismissClipboardBanner,
                                    contentDescription = "닫기",
                                    style = IconButtonStyle.Plain,
                                    size = 32.dp,
                                    tint = colors.contentTertiary
                                )
                            }
                        }
                    }
                }

                val latestPending = state.pendingCaptures.firstOrNull()
                if (latestPending != null) {
                    item(key = "pending_capture_banner") {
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
                                        text = "${latestPending.sourceAppLabel} 알림 송장 (${state.pendingCaptures.size}건)",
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
                                    onClick = { onAcceptPendingCapture(latestPending) }
                                )
                                IrisIconButton(
                                    icon = SolarBoldDuotoneIcons.Close.vector,
                                    onClick = { onDismissPendingCapture(latestPending.id) },
                                    contentDescription = "무시",
                                    style = IconButtonStyle.Plain,
                                    size = 32.dp,
                                    tint = colors.contentTertiary
                                )
                            }
                        }
                    }
                }

                if (activeShipments.isNotEmpty()) {
                    item(key = "status_kpi_strip") {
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
                                onClick = { activeFilterTab = if (activeFilterTab == 1) 0 else 1 },
                                modifier = Modifier.weight(1f)
                            )
                            StatusKpiTile(
                                label = "오늘 도착",
                                count = outForDeliveryCount,
                                accentColor = statusColors.outForDelivery,
                                selected = activeFilterTab == 2,
                                onClick = { activeFilterTab = if (activeFilterTab == 2) 0 else 2 },
                                modifier = Modifier.weight(1f)
                            )
                            StatusKpiTile(
                                label = "배송완료",
                                count = deliveredCount,
                                accentColor = statusColors.delivered,
                                selected = activeFilterTab == 3,
                                onClick = { activeFilterTab = if (activeFilterTab == 3) 0 else 3 },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (outForDeliveryShipments.isNotEmpty() && !isSelectionMode && activeFilterTab in setOf(0, 2)) {
                    item(key = "today_delivery_briefing") {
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
                                            text = "오늘 도착 예정 ${outForDeliveryCount}건",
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
                                            val doorHint = state.settings.doorLockHint
                                            val msg = buildString {
                                                append("안녕하세요, 택배 기사님. 부재 중이니 문 앞에 안전하게 놓아주세요. 감사합니다.")
                                                if (doorHint.isNotBlank()) {
                                                    append(" (출입 안내: ").append(doorHint).append(")")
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
                }

                if (activeShipments.isNotEmpty() && !isSelectionMode) {
                    val hasActiveFilters = searchQuery.isNotBlank() || selectedTag != null || pinnedOnly || anomalyOnly || activeFilterTab != 0
                    item(key = "home_filter_bar") {
                        IrisChipRow(contentPadding = PaddingValues(horizontal = sidePad)) {
                            item(key = "sort_cycle") {
                                val sortOptions = HomeSortOption.entries
                                IrisPopupMenuBox(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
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
                                        onClick = { showSortMenu = true }
                                    )
                                }
                            }
                            if (activeFilterTab == 0 && activeShipments.size >= 2) {
                                item(key = "filter_group_toggle") {
                                    IrisChip(
                                        text = "상태별 묶기",
                                        selected = groupByStatus,
                                        onClick = { groupByStatus = !groupByStatus }
                                    )
                                }
                            }
                            if (stalledCount > 0) {
                                item(key = "filter_anomaly") {
                                    IrisChip(
                                        text = "주의 ${stalledCount}건",
                                        selected = anomalyOnly,
                                        badge = !anomalyOnly,
                                        onClick = { anomalyOnly = !anomalyOnly }
                                    )
                                }
                            }
                            if (pinnedCount > 0) {
                                item(key = "filter_pinned") {
                                    IrisChip(
                                        text = "고정됨 $pinnedCount",
                                        selected = pinnedOnly,
                                        onClick = { pinnedOnly = !pinnedOnly }
                                    )
                                }
                            }
                            items(availableTags, key = { "tag_$it" }) { tag ->
                                val tagSelected = selectedTag == tag
                                IrisChip(
                                    text = "#$tag",
                                    selected = tagSelected,
                                    onClick = { selectedTag = if (tagSelected) null else tag }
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
                                        onClick = {
                                            activeFilterTab = 0
                                            searchQuery = ""
                                            selectedTag = null
                                            pinnedOnly = false
                                            anomalyOnly = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isProbing) {
                    item(key = "probing_skeleton") {
                        ShipmentCardSkeleton(
                            modifier = Modifier
                                .padding(horizontal = sidePad)
                                .animateItem(placementSpec = motion.smoothIntOffset)
                        )
                    }
                }

                if (activeShipments.isEmpty() || filteredShipments.isEmpty()) {
                    item(key = "home_empty_state") {
                        val emptyKind = if (activeShipments.isEmpty()) "empty" else "filtered"
                        ToraStateTransition(
                            targetState = emptyKind,
                            modifier = Modifier.padding(horizontal = sidePad),
                            label = "homeEmptyTransition"
                        ) { kind ->
                            if (kind == "empty") {
                                EmptyDataBanner(
                                    icon = SolarBoldDuotoneIcons.ParcelBox,
                                    title = "추적 중인 택배가 없습니다",
                                    subtitle = "하단 '등록' 버튼을 누르거나 바코드를 스캔해\n택배사와 배송 현황을 자동으로 불러오세요",
                                    actionLabel = "송장 등록하기",
                                    onAction = { onOpenAddWithPrefill(null, null) },
                                    secondaryActionLabel = "샘플 배송 3건으로 둘러보기",
                                    onSecondaryAction = onLoadSampleShipments
                                )
                            } else {
                                EmptyDataBanner(
                                    icon = SolarBoldDuotoneIcons.ParcelBox,
                                    title = "조건에 맞는 배송이 없습니다",
                                    subtitle = "다른 상태나 검색어를 선택해 확인해 보세요",
                                    actionLabel = "전체 보기",
                                    onAction = {
                                        activeFilterTab = 0
                                        pinnedOnly = false
                                        anomalyOnly = false
                                        selectedTag = null
                                        searchQuery = ""
                                    }
                                )
                            }
                        }
                    }
                } else {
                    if (!isDualColumn && groupByStatus && activeFilterTab == 0) {
                        val groupedSections = listOf(
                            Triple(
                                "out",
                                "오늘 도착 · 배달출발",
                                filteredShipments.filter { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
                            ),
                            Triple(
                                "transit",
                                "이동중",
                                filteredShipments.filter {
                                    it.currentPhase in setOf(
                                        StandardDeliveryPhase.PREPARING,
                                        StandardDeliveryPhase.PICKED_UP,
                                        StandardDeliveryPhase.IN_TRANSIT,
                                        StandardDeliveryPhase.ARRIVED_AT_BRANCH,
                                        StandardDeliveryPhase.EXCEPTION
                                    )
                                }
                            ),
                            Triple(
                                "done",
                                "배송완료",
                                filteredShipments.filter { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                            )
                        ).filter { it.third.isNotEmpty() }

                        groupedSections.forEach { (groupKey, groupTitle, groupItems) ->
                            val isCollapsed = groupKey in collapsedGroups
                            item(key = "group_hdr_$groupKey") {
                                AccordionGroupHeader(
                                    title = groupTitle,
                                    count = groupItems.size,
                                    expanded = !isCollapsed,
                                    onClick = {
                                        collapsedGroups = if (isCollapsed) {
                                            collapsedGroups - groupKey
                                        } else {
                                            collapsedGroups + groupKey
                                        }
                                    },
                                    modifier = Modifier.padding(horizontal = sidePad)
                                )
                            }
                            if (!isCollapsed) {
                                itemsIndexed(groupItems, key = { _, it -> it.id }) { idx, shipment ->
                                    HomeShipmentCardRow(
                                        shipment = shipment,
                                        state = state,
                                        isRefreshing = shipment.id in refreshingIds,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = shipment.id in selectedIds,
                                        isDarkTheme = isDarkTheme,
                                        context = context,
                                        onToggleSelect = onToggleSelect,
                                        onOpenShipmentDetail = onOpenShipmentDetail,
                                        onRefreshShipment = onRefreshShipment,
                                        onEnterSelectionMode = onEnterSelectionMode,
                                        onSwipeArchive = onSwipeArchive,
                                        onTogglePin = onTogglePin,
                                        onRequestDeleteSingle = onRequestDeleteSingle,
                                        onShowQr = { qrTargetShipment = shipment },
                                        onNotify = onNotify,
                                        modifier = Modifier
                                            .padding(horizontal = sidePad)
                                            .staggeredEntrance(idx, key = shipment.id)
                                            .animateItem(placementSpec = motion.smoothIntOffset)
                                    )
                                }
                            }
                        }
                    } else if (isDualColumn) {
                        val pairs = filteredShipments.chunked(2)
                        itemsIndexed(pairs, key = { _, pair -> pair.joinToString("_") { it.id } }) { idx, pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sidePad)
                                    .staggeredEntrance(idx, key = pair.first().id)
                                    .animateItem(placementSpec = motion.smoothIntOffset),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                pair.forEach { item ->
                                    HomeShipmentCardRow(
                                        shipment = item,
                                        state = state,
                                        isRefreshing = item.id in refreshingIds,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = item.id in selectedIds,
                                        isDarkTheme = isDarkTheme,
                                        context = context,
                                        onToggleSelect = onToggleSelect,
                                        onOpenShipmentDetail = onOpenShipmentDetail,
                                        onRefreshShipment = onRefreshShipment,
                                        onEnterSelectionMode = onEnterSelectionMode,
                                        onSwipeArchive = onSwipeArchive,
                                        onTogglePin = onTogglePin,
                                        onRequestDeleteSingle = onRequestDeleteSingle,
                                        onShowQr = { qrTargetShipment = item },
                                        onNotify = onNotify,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        itemsIndexed(filteredShipments, key = { _, it -> it.id }) { idx, shipment ->
                            HomeShipmentCardRow(
                                shipment = shipment,
                                state = state,
                                isRefreshing = shipment.id in refreshingIds,
                                isSelectionMode = isSelectionMode,
                                isSelected = shipment.id in selectedIds,
                                isDarkTheme = isDarkTheme,
                                context = context,
                                onToggleSelect = onToggleSelect,
                                onOpenShipmentDetail = onOpenShipmentDetail,
                                onRefreshShipment = onRefreshShipment,
                                onEnterSelectionMode = onEnterSelectionMode,
                                onSwipeArchive = onSwipeArchive,
                                onTogglePin = onTogglePin,
                                onRequestDeleteSingle = onRequestDeleteSingle,
                                onShowQr = { qrTargetShipment = shipment },
                                onNotify = onNotify,
                                modifier = Modifier
                                    .padding(horizontal = sidePad)
                                    .staggeredEntrance(idx, key = shipment.id)
                                    .animateItem(placementSpec = motion.smoothIntOffset)
                            )
                        }
                    }
                }
            }
        }
    }

    QrCodeShareDialog(
        shipment = qrTargetShipment,
        onDismiss = { qrTargetShipment = null },
        onCopied = { onNotify("송장번호를 복사했습니다") }
    )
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
private fun HomeShipmentCardRow(
    shipment: ShipmentRecord,
    state: ToraBoxDataState,
    isRefreshing: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isDarkTheme: Boolean,
    context: Context,
    onToggleSelect: (String) -> Unit,
    onOpenShipmentDetail: (String) -> Unit,
    onRefreshShipment: (String) -> Unit,
    onEnterSelectionMode: (String) -> Unit,
    onSwipeArchive: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRequestDeleteSingle: (ShipmentRecord) -> Unit,
    onShowQr: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rightOpt = state.settings.swipeRightAction
    val leftOpt = state.settings.swipeLeftAction
    SwipeableShipmentCard(
        enabled = !isSelectionMode,
        rightActionLabel = rightOpt.label,
        leftActionLabel = leftOpt.label,
        rightActionIcon = swipeActionIcon(rightOpt),
        leftActionIcon = swipeActionIcon(leftOpt),
        onSwipeRight = {
            when (rightOpt) {
                SwipeActionOption.ARCHIVE -> onSwipeArchive(shipment.id)
                SwipeActionOption.PIN -> onTogglePin(shipment.id)
                SwipeActionOption.DELETE -> onRequestDeleteSingle(shipment)
            }
        },
        onSwipeLeft = {
            when (leftOpt) {
                SwipeActionOption.ARCHIVE -> onSwipeArchive(shipment.id)
                SwipeActionOption.PIN -> onTogglePin(shipment.id)
                SwipeActionOption.DELETE -> onRequestDeleteSingle(shipment)
            }
        },
        modifier = modifier
    ) {
        ShipmentSummaryCard(
            shipment = shipment,
            isRefreshing = isRefreshing,
            selectionMode = isSelectionMode,
            isSelected = isSelected,
            onClick = {
                if (isSelectionMode) onToggleSelect(shipment.id)
                else onOpenShipmentDetail(shipment.id)
            },
            onLongClick = {
                if (!isSelectionMode) onEnterSelectionMode(shipment.id)
                else onToggleSelect(shipment.id)
            },
            onCopyWaybill = { onNotify("송장번호를 복사했습니다") },
            onTogglePin = { onTogglePin(shipment.id) },
            onToggleArchive = { onSwipeArchive(shipment.id) },
            archiveActionLabel = "보관함 이동",
            onShare = { shareShipmentSummary(context, shipment) },
            onShareImage = {
                ShipmentShareRenderer.shareShipmentCardImage(context, shipment, isDarkTheme)
                    .onFailure { onNotify("이미지 카드를 생성하지 못했습니다") }
            },
            onShowQr = onShowQr,
            onDelete = { onRequestDeleteSingle(shipment) },
            onRefresh = { onRefreshShipment(shipment.id) }
        )
    }
}

@Composable
private fun AccordionGroupHeader(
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

private fun shareShipmentSummary(context: Context, shipment: ShipmentRecord) {
    val carrierShort = KoreanCarrierCatalog.findById(shipment.carrierId)?.shortName ?: shipment.carrierId
    val status = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label }
    val latest = shipment.events.firstOrNull()
    val text = buildString {
        append("[토라박스] ").append(shipment.displayTitle(carrierShort)).append('\n')
        append("택배사: ").append(carrierShort).append('\n')
        append("송장번호: ").append(shipment.waybillNumber).append('\n')
        append("현재 상태: ").append(status)
        if (latest != null) {
            val detail = listOf(latest.location, latest.description).filter { it.isNotBlank() }.joinToString(" · ")
            if (detail.isNotBlank()) append('\n').append("최근 이력: ").append(detail)
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "배송 현황 공유"))
    }
}

private fun swipeActionIcon(action: SwipeActionOption) = when (action) {
    SwipeActionOption.ARCHIVE -> SolarBoldDuotoneIcons.ArchiveBox
    SwipeActionOption.PIN -> SolarBoldDuotoneIcons.Pin
    SwipeActionOption.DELETE -> SolarBoldDuotoneIcons.Delete
}
