package com.x2tora.torabox.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WaybillDetector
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
import com.x2tora.torabox.ui.designsystem.ShipmentCardSkeleton
import com.x2tora.torabox.ui.designsystem.ToraAnchoredMenu
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraFilterChip
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraPullToRefresh
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraSegmentedTabs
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
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val wideDualEnabled = LocalWideDualLayoutEnabled.current
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography

    var quickInput by remember { mutableStateOf("") }
    var isQuickInputExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var activeFilterTab by remember { mutableIntStateOf(0) } // 0=전체, 1=이동중, 2=출발, 3=완료
    var pinnedOnly by remember { mutableStateOf(false) }
    var anomalyOnly by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var groupByStatus by remember { mutableStateOf(false) }
    var collapsedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }
    var qrTargetShipment by remember { mutableStateOf<ShipmentRecord?>(null) }
    val isDarkTheme = ToraTheme.isDark

    val parsedInput = remember(quickInput) { WaybillDetector.parseNotificationText(quickInput) }
    val normalizedWaybill = parsedInput.waybillNumber
    val duplicateShipment = remember(normalizedWaybill, state.shipments) {
        if (normalizedWaybill.length >= 6) {
            state.shipments.firstOrNull {
                WaybillDetector.normalizeWaybill(it.waybillNumber) == normalizedWaybill
            }
        } else null
    }
    val recommendations = remember(normalizedWaybill, parsedInput.carrierHintId) {
        if (normalizedWaybill.length >= 6) {
            WaybillDetector.recommendCarriers(normalizedWaybill, parsedInput.carrierHintId)
        } else emptyList()
    }
    var selectedCarrierId by remember(normalizedWaybill, recommendations) {
        mutableStateOf<String?>(null)
    }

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

    val filteredShipments = remember(activeShipments, activeFilterTab, pinnedOnly, anomalyOnly, searchQuery, selectedTag, sortOption) {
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
                    top = 8.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                                        size = 22.dp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = "클립보드 송장 감지됨",
                                        style = typo.caption.copy(
                                            color = colors.brandPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    BasicText(
                                        text = clipboardCandidateWaybill,
                                        style = typo.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                                ToraBadge(
                                    text = "조회",
                                    backgroundColor = colors.brandPrimary,
                                    contentColor = colors.brandOnPrimary,
                                    onClick = {
                                        onDismissClipboardBanner()
                                        onQuickTrackAndAdd(clipboardCandidateWaybill, null)
                                    }
                                )
                                ToraIconButton(onClick = onDismissClipboardBanner, size = 36.dp) {
                                    ToraMonoIcon(
                                        icon = SolarBoldDuotoneIcons.Close,
                                        contentDescription = "닫기",
                                        tint = colors.textMuted,
                                        size = 18.dp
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
                                        size = 22.dp,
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
                                        text = listOf(latestPending.itemNameHint, latestPending.waybillNumber)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        style = typo.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1
                                    )
                                }
                                ToraBadge(
                                    text = "등록",
                                    backgroundColor = colors.statusDelivered,
                                    contentColor = androidx.compose.ui.graphics.Color.White,
                                    onClick = { onAcceptPendingCapture(latestPending) }
                                )
                                ToraIconButton(onClick = { onDismissPendingCapture(latestPending.id) }, size = 36.dp) {
                                    ToraMonoIcon(
                                        icon = SolarBoldDuotoneIcons.Close,
                                        contentDescription = "무시",
                                        tint = colors.textMuted,
                                        size = 18.dp
                                    )
                                }
                            }
                        }
                    }
                }

                // Delivery-first top bar: 1-row compact bar when active shipments exist
                val showExpandedQuickTrack = activeShipments.isEmpty() || isQuickInputExpanded || quickInput.isNotBlank()
                item(key = "quick_track_hero") {
                    ToraCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(
                            horizontal = if (showExpandedQuickTrack) 16.dp else 14.dp,
                            vertical = if (showExpandedQuickTrack) 16.dp else 8.dp
                        )
                    ) {
                        if (!showExpandedQuickTrack) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isQuickInputExpanded = true },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ToraMonoIcon(
                                    icon = SolarBoldDuotoneIcons.Search,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    size = 20.dp
                                )
                                BasicText(
                                    text = "송장번호 입력 · 택배사 자동 추천",
                                    style = typo.bodyMedium.copy(color = colors.textSecondary),
                                    modifier = Modifier.weight(1f)
                                )
                                ToraIconButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onOpenScanner()
                                    },
                                    size = 40.dp,
                                    containerColor = colors.brandSoft
                                ) {
                                    ToraDuotoneIcon(
                                        icon = ToraCustomIcons.BarcodeFrame,
                                        contentDescription = "바코드 스캔",
                                        size = 20.dp
                                    )
                                }
                                ToraIconButton(
                                    onClick = {
                                        val clipText = clipboardManager.getText()?.text.orEmpty()
                                        if (clipText.isBlank()) {
                                            onNotify("클립보드가 비어 있습니다")
                                        } else {
                                            quickInput = clipText
                                            isQuickInputExpanded = true
                                        }
                                    },
                                    size = 40.dp,
                                    containerColor = colors.brandSoft
                                ) {
                                    ToraDuotoneIcon(
                                        icon = SolarBoldDuotoneIcons.Paste,
                                        contentDescription = "붙여넣기",
                                        size = 20.dp
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        text = "빠른 송장 조회",
                                        style = typo.titleSmall.copy(color = colors.textPrimary)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ToraBadge(
                                            text = "문자 분석기",
                                            backgroundColor = colors.brandSoft,
                                            contentColor = colors.brandTextOnSoft,
                                            leadingIcon = ToraCustomIcons.SmsParseBubble,
                                            onClick = onNavigateToSmartDetect
                                        )
                                        if (activeShipments.isNotEmpty() && quickInput.isBlank()) {
                                            ToraIconButton(
                                                onClick = { isQuickInputExpanded = false },
                                                size = 36.dp
                                            ) {
                                                ToraMonoIcon(
                                                    icon = SolarBoldDuotoneIcons.Close,
                                                    contentDescription = "접기",
                                                    tint = colors.textMuted,
                                                    size = 18.dp
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ToraTextField(
                                        value = quickInput,
                                        onValueChange = { quickInput = it },
                                        placeholder = "운송장 번호 입력",
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = {
                                                focusManager.clearFocus()
                                                if (normalizedWaybill.isNotBlank()) {
                                                    onQuickTrackAndAdd(normalizedWaybill, selectedCarrierId)
                                                }
                                            }
                                        ),
                                        trailingIcon = {
                                            if (quickInput.isNotEmpty()) {
                                                ToraIconButton(onClick = { quickInput = "" }, size = 28.dp) {
                                                    ToraMonoIcon(
                                                        icon = SolarBoldDuotoneIcons.Clear,
                                                        contentDescription = "지우기",
                                                        tint = colors.textMuted,
                                                        size = 16.dp
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ToraIconButton(
                                        onClick = {
                                            focusManager.clearFocus()
                                            onOpenScanner()
                                        },
                                        size = 48.dp,
                                        containerColor = colors.brandSoft
                                    ) {
                                        ToraDuotoneIcon(
                                            icon = ToraCustomIcons.BarcodeFrame,
                                            contentDescription = "바코드 스캔",
                                            size = 22.dp
                                        )
                                    }
                                    ToraIconButton(
                                        onClick = {
                                            val clipText = clipboardManager.getText()?.text.orEmpty()
                                            if (clipText.isBlank()) {
                                                onNotify("클립보드가 비어 있습니다")
                                            } else {
                                                quickInput = clipText
                                            }
                                        },
                                        size = 48.dp,
                                        containerColor = colors.brandSoft
                                    ) {
                                        ToraDuotoneIcon(
                                            icon = SolarBoldDuotoneIcons.Paste,
                                            contentDescription = "붙여넣기",
                                            size = 22.dp
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = recommendations.isNotEmpty(),
                                    enter = ToraBoxMotion.expandEnter(),
                                    exit = ToraBoxMotion.shrinkExit()
                                ) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            ToraFilterChip(
                                                label = "자동 탐지",
                                                selected = selectedCarrierId == null,
                                                onClick = { selectedCarrierId = null }
                                            )
                                        }
                                        items(recommendations, key = { it.carrier.id }) { rec ->
                                            val label = if (rec.isChecksumVerified) {
                                                "${rec.carrier.shortName} ${rec.confidencePercent}% · 검증"
                                            } else {
                                                "${rec.carrier.shortName} ${rec.confidencePercent}%"
                                            }
                                            ToraFilterChip(
                                                label = label,
                                                selected = selectedCarrierId == rec.carrier.id,
                                                onClick = { selectedCarrierId = rec.carrier.id }
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = duplicateShipment != null,
                                    enter = ToraBoxMotion.expandEnter(),
                                    exit = ToraBoxMotion.shrinkExit()
                                ) {
                                    val dup = duplicateShipment
                                    if (dup != null) {
                                        val dupCarrier = KoreanCarrierCatalog.findById(dup.carrierId)?.shortName ?: dup.carrierId
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(ToraShapes.control)
                                                .background(colors.statusOutForDelivery.copy(alpha = 0.12f))
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                BasicText(
                                                    text = "이미 등록된 송장입니다",
                                                    style = typo.labelMedium.copy(
                                                        color = colors.statusOutForDelivery,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                                BasicText(
                                                    text = dup.displayTitle(dupCarrier),
                                                    style = typo.caption.copy(color = colors.textSecondary)
                                                )
                                            }
                                            ToraBadge(
                                                text = "상세 바로가기",
                                                backgroundColor = colors.surface,
                                                contentColor = colors.brandTextOnSoft,
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    onOpenShipmentDetail(dup.id)
                                                }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ToraButton(
                                        text = "직접 등록",
                                        onClick = {
                                            focusManager.clearFocus()
                                            onOpenAddWithPrefill(
                                                normalizedWaybill.ifBlank { null },
                                                selectedCarrierId ?: recommendations.firstOrNull()?.carrier?.id
                                            )
                                        },
                                        variant = ToraButtonVariant.Secondary,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    ToraButton(
                                        text = if (isProbing) "조회 중..." else "조회 및 추가",
                                        enabled = !isProbing && normalizedWaybill.length >= 6,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onQuickTrackAndAdd(normalizedWaybill, selectedCarrierId)
                                        },
                                        variant = ToraButtonVariant.Primary,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (outForDeliveryShipments.isNotEmpty() && !isSelectionMode) {
                    item(key = "today_delivery_briefing") {
                        ToraCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(14.dp)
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
                                                .size(32.dp)
                                                .clip(ToraShapes.control)
                                                .background(colors.statusOutForDelivery.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ToraDuotoneIcon(
                                                icon = ToraCustomIcons.DeliveryTruck,
                                                contentDescription = null,
                                                size = 18.dp,
                                                primaryColor = colors.statusOutForDelivery,
                                                secondaryColor = colors.statusOutForDelivery,
                                                secondaryAlpha = 0.35f
                                            )
                                        }
                                        Column {
                                            BasicText(
                                                text = "오늘 도착 예정 ${outForDeliveryCount}건",
                                                style = typo.labelMedium.copy(
                                                    color = colors.statusOutForDelivery,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                            BasicText(
                                                text = "배송 기사님이 출발했습니다",
                                                style = typo.caption.copy(color = colors.textSecondary)
                                            )
                                        }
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
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(msg))
                                            onNotify("부재 요청 문구를 복사했습니다")
                                        }
                                    )
                                }

                                outForDeliveryShipments.take(3).forEach { item ->
                                    val cShort = KoreanCarrierCatalog.findById(item.carrierId)?.shortName ?: item.carrierId
                                    val driverEv = item.events.firstOrNull { it.driverPhone.isNotBlank() }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(ToraShapes.control)
                                            .background(colors.surfaceMuted.copy(alpha = 0.65f))
                                            .clickable { onOpenShipmentDetail(item.id) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                maxLines = 1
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
                                                maxLines = 1
                                            )
                                        }
                                        if (driverEv != null) {
                                            ToraBadge(
                                                text = "전화",
                                                backgroundColor = colors.surface,
                                                contentColor = colors.brandTextOnSoft,
                                                leadingIcon = SolarBoldDuotoneIcons.Phone,
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:${driverEv.driverPhone}"))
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

                if (activeShipments.isNotEmpty()) {
                    item(key = "status_tab_row") {
                        ToraSegmentedTabs(
                            tabs = listOf(
                                "전체 ${activeShipments.size}",
                                "이동중 $inTransitCount",
                                "출발 $outForDeliveryCount",
                                "완료 $deliveredCount"
                            ),
                            selectedIndex = activeFilterTab,
                            onTabSelected = { activeFilterTab = it }
                        )
                    }
                }

                if (activeShipments.isNotEmpty() && !isSelectionMode) {
                    val hasActiveFilters = searchQuery.isNotBlank() || selectedTag != null || pinnedOnly || anomalyOnly
                    item(key = "home_search_and_tags") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimatedVisibility(
                                visible = isSearchExpanded || searchQuery.isNotEmpty() || activeShipments.size >= 4,
                                enter = ToraBoxMotion.expandEnter(),
                                exit = ToraBoxMotion.shrinkExit()
                            ) {
                                ToraTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = "내 배송 검색 (물품명·송장·보낸이·#태그)",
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
                                        if (searchQuery.isNotEmpty()) {
                                            ToraIconButton(onClick = { searchQuery = "" }, size = 28.dp) {
                                                ToraMonoIcon(
                                                    icon = SolarBoldDuotoneIcons.Clear,
                                                    contentDescription = "지우기",
                                                    tint = colors.textMuted,
                                                    size = 16.dp
                                                )
                                            }
                                        }
                                    }
                                )
                            }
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
                                if (activeShipments.size < 4) {
                                    item(key = "filter_search_toggle") {
                                        ToraFilterChip(
                                            label = "검색",
                                            selected = isSearchExpanded || searchQuery.isNotBlank(),
                                            onClick = { isSearchExpanded = !isSearchExpanded }
                                        )
                                    }
                                }
                                if (activeFilterTab == 0 && activeShipments.size >= 2) {
                                    item(key = "filter_group_toggle") {
                                        ToraFilterChip(
                                            label = "그룹 보기",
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
                                if (hasActiveFilters) {
                                    item(key = "filter_reset") {
                                        ToraBadge(
                                            text = "초기화",
                                            backgroundColor = colors.surfaceMuted,
                                            contentColor = colors.textSecondary,
                                            onClick = {
                                                searchQuery = ""
                                                selectedTag = null
                                                pinnedOnly = false
                                                anomalyOnly = false
                                            }
                                        )
                                    }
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
                            title = "등록된 배송이 없습니다",
                            subtitle = "송장번호를 입력하거나 하단 '등록' 버튼을 누르면\n택배사와 물품명을 자동으로 불러옵니다",
                            actionLabel = "송장 직접 등록하기",
                            onAction = { onOpenAddWithPrefill(null, null) },
                            secondaryActionLabel = "샘플 배송 3건 체험하기",
                            onSecondaryAction = onLoadSampleShipments
                        )
                    }
                } else if (filteredShipments.isEmpty()) {
                    item(key = "empty_filter") {
                        EmptyDataBanner(
                            icon = ToraCustomIcons.ParcelBox,
                            title = "해당 조건의 배송이 없습니다",
                            subtitle = "다른 탭이나 검색어를 선택해 확인해 보세요",
                            actionLabel = "전체 보기",
                            onAction = {
                                activeFilterTab = 0
                                pinnedOnly = false
                                anomalyOnly = false
                                selectedTag = null
                                searchQuery = ""
                                isSearchExpanded = false
                            }
                        )
                    }
                } else {
                    item(key = "list_hint") {
                        ToraSectionHeader(title = "배송 목록 (${filteredShipments.size}) · 길게 눌러 여러 건 선택")
                    }

                    if (!isDualColumn && groupByStatus && activeFilterTab == 0) {
                        val groupedSections = listOf(
                            Triple(
                                "out",
                                "배달출발",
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
                                        modifier = Modifier.animateItem()
                                    ) {
                                        ShipmentSummaryCard(
                                            shipment = shipment,
                                            isRefreshing = shipment.id in refreshingIds,
                                            selectionMode = isSelectionMode,
                                            isSelected = shipment.id in selectedIds,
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
                                            onShowQr = { qrTargetShipment = shipment },
                                            onDelete = { onRequestDeleteSingle(shipment) },
                                            onRefresh = {}
                                        )
                                    }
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
                                                SwipeActionOption.ARCHIVE -> onSwipeArchive(item.id)
                                                SwipeActionOption.PIN -> onTogglePin(item.id)
                                                SwipeActionOption.DELETE -> onRequestDeleteSingle(item)
                                            }
                                        },
                                        onSwipeLeft = {
                                            when (leftOpt) {
                                                SwipeActionOption.ARCHIVE -> onSwipeArchive(item.id)
                                                SwipeActionOption.PIN -> onTogglePin(item.id)
                                                SwipeActionOption.DELETE -> onRequestDeleteSingle(item)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        ShipmentSummaryCard(
                                            shipment = item,
                                            isRefreshing = item.id in refreshingIds,
                                            selectionMode = isSelectionMode,
                                            isSelected = item.id in selectedIds,
                                            onClick = {
                                                if (isSelectionMode) onToggleSelect(item.id)
                                                else onOpenShipmentDetail(item.id)
                                            },
                                            onLongClick = {
                                                if (!isSelectionMode) onEnterSelectionMode(item.id)
                                                else onToggleSelect(item.id)
                                            },
                                            onCopyWaybill = { onNotify("송장번호를 복사했습니다") },
                                            onTogglePin = { onTogglePin(item.id) },
                                            onToggleArchive = { onSwipeArchive(item.id) },
                                            archiveActionLabel = "보관함 이동",
                                            onShare = { shareShipmentSummary(context, item) },
                                            onShareImage = {
                                                ShipmentShareRenderer.shareShipmentCardImage(context, item, isDarkTheme)
                                                    .onFailure { onNotify("이미지 카드를 생성하지 못했습니다") }
                                            },
                                            onShowQr = { qrTargetShipment = item },
                                            onDelete = { onRequestDeleteSingle(item) },
                                            onRefresh = {}
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(filteredShipments, key = { it.id }) { shipment ->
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
                                modifier = Modifier.animateItem()
                            ) {
                                ShipmentSummaryCard(
                                    shipment = shipment,
                                    isRefreshing = shipment.id in refreshingIds,
                                    selectionMode = isSelectionMode,
                                    isSelected = shipment.id in selectedIds,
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
                                    onShowQr = { qrTargetShipment = shipment },
                                    onDelete = { onRequestDeleteSingle(shipment) },
                                    onRefresh = {}
                                )
                            }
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
