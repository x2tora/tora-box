package com.x2tora.torabox.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.x2tora.torabox.ui.designsystem.ShipmentCardSkeleton
import com.x2tora.torabox.ui.designsystem.ToraAnchoredMenu
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraDivider
import com.x2tora.torabox.ui.designsystem.ToraFilterChip
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraOdometerText
import com.x2tora.torabox.ui.designsystem.ToraPullToRefresh
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraTextField
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.ToraTopBarScrollState
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.designsystem.toraElasticOverscroll
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxMotion

@Composable
fun HomeScreen(
    listState: LazyListState,
    state: ToraBoxDataState,
    refreshingIds: Set<String>,
    isProbing: Boolean,
    clipboardCandidateWaybill: String?,
    onDismissClipboardBanner: () -> Unit,
    onQuickTrackAndAdd: (waybill: String, carrierId: String?) -> Unit,
    onOpenAddWithPrefill: (waybill: String?, carrierId: String?) -> Unit,
    onOpenShipmentDetail: (String) -> Unit,
    onRefreshAllActive: () -> Unit,
    onLoadSampleShipments: () -> Unit,
    onNavigateToSmartDetect: () -> Unit,
    onNotify: (String) -> Unit,
    topBarScrollState: ToraTopBarScrollState? = null,
    isSearchVisible: Boolean = false,
    onCloseSearch: () -> Unit = {},
    isSelectionMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onEnterSelectionMode: (String) -> Unit = {},
    onToggleSelect: (String) -> Unit = {},
    onSelectAll: (List<String>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onArchiveSelected: () -> Unit = {},
    onRequestDeleteSelected: () -> Unit = {},
    onOpenScanner: () -> Unit = {},
    onArchiveAllDelivered: () -> Unit = {},
    onSwipeArchive: (String) -> Unit = {},
    onTogglePin: (String) -> Unit = {},
    onRequestDeleteSingle: (ShipmentRecord) -> Unit = {},
    onAcceptPendingCapture: (PendingCaptureItem) -> Unit = {},
    onDismissPendingCapture: (String) -> Unit = {},
    onChangeSortOption: (HomeSortOption) -> Unit = {}
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val wideDualEnabled = LocalWideDualLayoutEnabled.current
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val isDarkTheme = ToraTheme.isDark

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

    ToraPullToRefresh(
        isRefreshing = refreshingIds.isNotEmpty(),
        onRefresh = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onRefreshAllActive()
        },
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDualColumn = wideDualEnabled && maxWidth >= 600.dp
            val sidePad = if (isDualColumn) 20.dp else ((maxWidth - 600.dp) / 2f).coerceAtLeast(16.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (topBarScrollState != null) Modifier.nestedScroll(topBarScrollState.nestedScrollConnection)
                        else Modifier
                    )
                    .toraElasticOverscroll(allowTopBounce = false, allowBottomBounce = true),
                contentPadding = PaddingValues(
                    start = sidePad,
                    end = sidePad,
                    top = 6.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Single unified search bar toggled from TopBar
                item(key = "home_inline_search") {
                    AnimatedVisibility(
                        visible = isSearchVisible || searchQuery.isNotEmpty(),
                        enter = ToraBoxMotion.expandEnter(),
                        exit = ToraBoxMotion.shrinkExit()
                    ) {
                        ToraTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "물품명 · 보낸이 · 송장번호 · #태그 검색",
                            backgroundColor = colors.surface,
                            leadingIcon = {
                                ToraMonoIcon(
                                    icon = SolarBoldDuotoneIcons.Search,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    size = 18.dp
                                )
                            },
                            trailingIcon = {
                                ToraIconButton(
                                    onClick = {
                                        searchQuery = ""
                                        onCloseSearch()
                                    },
                                    size = 30.dp
                                ) {
                                    ToraMonoIcon(
                                        icon = SolarBoldDuotoneIcons.Close,
                                        contentDescription = "검색 닫기",
                                        tint = colors.textMuted,
                                        size = 16.dp
                                    )
                                }
                            }
                        )
                    }
                }

                // Zero-friction clipboard auto-detect banner
                if (!clipboardCandidateWaybill.isNullOrBlank()) {
                    item(key = "clipboard_banner") {
                        ToraCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(ToraShapes.control)
                                        .background(colors.brandSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ToraDuotoneIcon(
                                        icon = ToraCustomIcons.WaybillSlip,
                                        contentDescription = null,
                                        size = 20.dp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = "복사한 송장번호 감지됨",
                                        style = typo.caption.copy(
                                            color = colors.brandTextOnSoft,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    BasicText(
                                        text = formatReadableWaybill(clipboardCandidateWaybill),
                                        style = typo.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1
                                    )
                                }
                                ToraBadge(
                                    text = "바로 조회",
                                    backgroundColor = colors.brandPrimary,
                                    contentColor = colors.brandOnPrimary,
                                    onClick = {
                                        onDismissClipboardBanner()
                                        onQuickTrackAndAdd(clipboardCandidateWaybill, null)
                                    }
                                )
                                ToraIconButton(onClick = onDismissClipboardBanner, size = 34.dp) {
                                    ToraMonoIcon(
                                        icon = SolarBoldDuotoneIcons.Close,
                                        contentDescription = "닫기",
                                        tint = colors.textMuted,
                                        size = 17.dp
                                    )
                                }
                            }
                        }
                    }
                }

                val latestPending = state.pendingCaptures.firstOrNull()
                if (latestPending != null) {
                    item(key = "pending_capture_banner") {
                        ToraCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(ToraShapes.control)
                                        .background(colors.statusDelivered.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ToraDuotoneIcon(
                                        icon = ToraCustomIcons.SmsParseBubble,
                                        contentDescription = null,
                                        size = 20.dp,
                                        primaryColor = colors.statusDelivered,
                                        secondaryColor = colors.statusDelivered,
                                        secondaryAlpha = 0.35f
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = "${latestPending.sourceAppLabel} 알림 송장 (${state.pendingCaptures.size}건)",
                                        style = typo.caption.copy(
                                            color = colors.statusDelivered,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    BasicText(
                                        text = listOf(latestPending.itemNameHint, formatReadableWaybill(latestPending.waybillNumber))
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        style = typo.bodyMedium.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ToraBadge(
                                    text = "등록",
                                    backgroundColor = colors.statusDelivered,
                                    contentColor = Color.White,
                                    onClick = { onAcceptPendingCapture(latestPending) }
                                )
                                ToraIconButton(onClick = { onDismissPendingCapture(latestPending.id) }, size = 34.dp) {
                                    ToraMonoIcon(
                                        icon = SolarBoldDuotoneIcons.Close,
                                        contentDescription = "무시",
                                        tint = colors.textMuted,
                                        size = 17.dp
                                    )
                                }
                            }
                        }
                    }
                }

                // Parcel / SmartTracker benchmarked 3-KPI interactive status summary strip
                if (activeShipments.isNotEmpty()) {
                    item(key = "status_kpi_strip") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatusKpiTile(
                                label = "이동중",
                                count = inTransitCount,
                                accentColor = colors.statusTransit,
                                selected = activeFilterTab == 1,
                                onClick = { activeFilterTab = if (activeFilterTab == 1) 0 else 1 },
                                modifier = Modifier.weight(1f)
                            )
                            StatusKpiTile(
                                label = "오늘 도착",
                                count = outForDeliveryCount,
                                accentColor = colors.statusOutForDelivery,
                                selected = activeFilterTab == 2,
                                onClick = { activeFilterTab = if (activeFilterTab == 2) 0 else 2 },
                                modifier = Modifier.weight(1f)
                            )
                            StatusKpiTile(
                                label = "배송완료",
                                count = deliveredCount,
                                accentColor = colors.statusDelivered,
                                selected = activeFilterTab == 3,
                                onClick = { activeFilterTab = if (activeFilterTab == 3) 0 else 3 },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Compact Today Arrival hero banner (only when out for delivery & viewing All or Today)
                if (outForDeliveryShipments.isNotEmpty() && !isSelectionMode && activeFilterTab in setOf(0, 2)) {
                    item(key = "today_delivery_briefing") {
                        ToraCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(androidx.compose.foundation.shape.CircleShape)
                                                .background(colors.statusOutForDelivery)
                                        )
                                        BasicText(
                                            text = "오늘 도착 예정 ${outForDeliveryCount}건",
                                            style = typo.labelLarge.copy(
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                    ToraBadge(
                                        text = "부재 문구 복사",
                                        backgroundColor = colors.brandSoft,
                                        contentColor = colors.brandTextOnSoft,
                                        leadingIcon = SolarBoldDuotoneIcons.Copy,
                                        onClick = {
                                            val doorHint = state.settings.doorLockHint
                                            val msg = buildString {
                                                append("안녕하세요, 택배 기사님. 부재 중이니 문 앞에 안전하게 놓아주세요. 감사합니다.")
                                                if (doorHint.isNotBlank()) {
                                                    append(" (출입 안내: ").append(doorHint).append(")")
                                                }
                                            }
                                            clipboardManager.setText(AnnotatedString(msg))
                                            onNotify("부재 요청 문구를 복사했습니다")
                                        }
                                    )
                                }

                                outForDeliveryShipments.take(3).forEachIndexed { idx, item ->
                                    if (idx > 0) ToraDivider()
                                    val cShort = KoreanCarrierCatalog.findById(item.carrierId)?.shortName ?: item.carrierId
                                    val driverEv = item.events.firstOrNull { it.driverPhone.isNotBlank() }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenShipmentDetail(item.id) }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            BasicText(
                                                text = item.displayTitle(cShort),
                                                style = typo.bodyMedium.copy(
                                                    color = colors.textPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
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
                                            BasicText(
                                                text = sub,
                                                style = typo.caption.copy(color = colors.textSecondary),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (driverEv != null) {
                                            ToraBadge(
                                                text = "전화",
                                                backgroundColor = colors.surfaceMuted,
                                                contentColor = colors.brandTextOnSoft,
                                                leadingIcon = SolarBoldDuotoneIcons.Phone,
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

                // Single quiet filter & sort chip bar
                if (activeShipments.isNotEmpty() && !isSelectionMode) {
                    val hasActiveFilters = searchQuery.isNotBlank() || selectedTag != null || pinnedOnly || anomalyOnly || activeFilterTab != 0
                    item(key = "home_filter_bar") {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "sort_cycle") {
                                val sortOptions = HomeSortOption.entries
                                Box {
                                    ToraBadge(
                                        text = "${sortOption.label} ▾",
                                        backgroundColor = colors.surface,
                                        contentColor = colors.textSecondary,
                                        onClick = { showSortMenu = true }
                                    )
                                    ToraAnchoredMenu(
                                        expanded = showSortMenu,
                                        items = sortOptions.map { it.label },
                                        selectedIndex = sortOptions.indexOf(sortOption).coerceAtLeast(0),
                                        onDismissRequest = { showSortMenu = false },
                                        onSelect = { idx -> onChangeSortOption(sortOptions[idx]) },
                                        alignment = Alignment.TopStart,
                                        offsetYDp = 42f
                                    )
                                }
                            }
                            if (activeFilterTab == 0 && activeShipments.size >= 2) {
                                item(key = "filter_group_toggle") {
                                    ToraFilterChip(
                                        label = "상태별 묶기",
                                        selected = groupByStatus,
                                        onClick = { groupByStatus = !groupByStatus }
                                    )
                                }
                            }
                            if (stalledCount > 0) {
                                item(key = "filter_anomaly") {
                                    ToraBadge(
                                        text = "주의 ${stalledCount}건",
                                        backgroundColor = if (anomalyOnly) colors.statusError else colors.statusError.copy(alpha = 0.12f),
                                        contentColor = if (anomalyOnly) colors.brandOnPrimary else colors.statusError,
                                        onClick = { anomalyOnly = !anomalyOnly }
                                    )
                                }
                            }
                            if (pinnedCount > 0) {
                                item(key = "filter_pinned") {
                                    ToraFilterChip(
                                        label = "고정됨 $pinnedCount",
                                        selected = pinnedOnly,
                                        onClick = { pinnedOnly = !pinnedOnly }
                                    )
                                }
                            }
                            items(availableTags, key = { "tag_$it" }) { tag ->
                                val tagSelected = selectedTag == tag
                                ToraFilterChip(
                                    label = "#$tag",
                                    selected = tagSelected,
                                    onClick = { selectedTag = if (tagSelected) null else tag }
                                )
                            }
                            if (deliveredCount > 0) {
                                item(key = "archive_all_delivered") {
                                    ToraBadge(
                                        text = "완료 ${deliveredCount}건 보관",
                                        backgroundColor = colors.statusDelivered.copy(alpha = 0.12f),
                                        contentColor = colors.statusDelivered,
                                        onClick = onArchiveAllDelivered
                                    )
                                }
                            }
                            if (hasActiveFilters) {
                                item(key = "filter_reset") {
                                    ToraBadge(
                                        text = "전체 보기",
                                        backgroundColor = colors.surfaceMuted,
                                        contentColor = colors.textSecondary,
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
                        ShipmentCardSkeleton(modifier = Modifier.animateItem())
                    }
                }

                if (activeShipments.isEmpty()) {
                    item(key = "empty_home") {
                        EmptyDataBanner(
                            icon = ToraCustomIcons.ParcelBox,
                            title = "추적 중인 택배가 없습니다",
                            subtitle = "하단 '등록' 버튼을 누르거나 바코드를 스캔해\n택배사와 배송 현황을 자동으로 불러오세요",
                            actionLabel = "송장 등록하기",
                            onAction = { onOpenAddWithPrefill(null, null) },
                            secondaryActionLabel = "샘플 배송 3건으로 둘러보기",
                            onSecondaryAction = onLoadSampleShipments
                        )
                    }
                } else if (filteredShipments.isEmpty()) {
                    item(key = "empty_filter") {
                        EmptyDataBanner(
                            icon = ToraCustomIcons.ParcelBox,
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
                                    }
                                )
                            }
                            if (!isCollapsed) {
                                items(groupItems, key = { it.id }) { shipment ->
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
                                        onEnterSelectionMode = onEnterSelectionMode,
                                        onSwipeArchive = onSwipeArchive,
                                        onTogglePin = onTogglePin,
                                        onRequestDeleteSingle = onRequestDeleteSingle,
                                        onShowQr = { qrTargetShipment = shipment },
                                        onNotify = onNotify,
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    } else if (isDualColumn) {
                        val pairs = filteredShipments.chunked(2)
                        items(pairs, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                        items(filteredShipments, key = { it.id }) { shipment ->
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
                                onEnterSelectionMode = onEnterSelectionMode,
                                onSwipeArchive = onSwipeArchive,
                                onTogglePin = onTogglePin,
                                onRequestDeleteSingle = onRequestDeleteSingle,
                                onShowQr = { qrTargetShipment = shipment },
                                onNotify = onNotify,
                                modifier = Modifier.animateItem()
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
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val isDark = ToraTheme.isDark
    val bg = when {
        selected -> accentColor.copy(alpha = if (isDark) 0.22f else 0.11f)
        else -> colors.surface
    }
    val borderColor = if (selected) accentColor else colors.border

    Column(
        modifier = modifier
            .clip(ToraShapes.control)
            .background(bg, ToraShapes.control)
            .border(if (selected) 1.5.dp else 0.75.dp, borderColor, ToraShapes.control)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BasicText(
            text = label,
            style = typo.caption.copy(
                color = if (selected) accentColor else colors.textSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1
        )
        ToraOdometerText(
            count = count,
            suffix = "건",
            style = typo.titleMedium.copy(
                fontSize = 20.sp,
                lineHeight = 26.sp,
                color = if (count > 0 || selected) accentColor else colors.textMuted,
                fontWeight = FontWeight.Bold
            )
        )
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
            onRefresh = {}
        )
    }
}

@Composable
private fun AccordionGroupHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "accordionChevron"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ToraShapes.control)
            .background(colors.surfaceMuted.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicText(
                text = title,
                style = typo.labelLarge.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
            ToraBadge(
                text = "${count}건",
                backgroundColor = colors.surface,
                contentColor = colors.brandTextOnSoft
            )
        }
        ToraMonoIcon(
            icon = SolarBoldDuotoneIcons.ChevronRight,
            contentDescription = if (expanded) "접기" else "펼치기",
            tint = colors.textSecondary,
            size = 18.dp,
            modifier = Modifier.graphicsLayer { rotationZ = rotation }
        )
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
    SwipeActionOption.ARCHIVE -> ToraCustomIcons.ArchiveBox
    SwipeActionOption.PIN -> SolarBoldDuotoneIcons.Pin
    SwipeActionOption.DELETE -> SolarBoldDuotoneIcons.Delete
}
