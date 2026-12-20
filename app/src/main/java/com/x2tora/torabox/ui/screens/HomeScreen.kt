package com.x2tora.torabox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.HomeSortOption
import com.x2tora.torabox.model.PendingCaptureItem
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.SwipeActionOption
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.components.MiuixGlassIcon
import com.x2tora.torabox.ui.components.SelectionActionBar
import com.x2tora.torabox.ui.components.ShipmentSummaryCard
import com.x2tora.torabox.ui.components.SquirclePillBadge
import com.x2tora.torabox.ui.components.SwipeableShipmentCard
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Clear
import top.yukonga.miuix.kmp.icon.extended.Layers
import top.yukonga.miuix.kmp.icon.extended.Paste
import top.yukonga.miuix.kmp.icon.extended.Scan
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

private val koreanRefreshTexts = listOf(
    "아래로 당겨 새로고침",
    "놓으면 새로고침",
    "배송 정보 업데이트 중...",
    "업데이트 완료"
)

@Composable
fun HomeScreen(
    listState: LazyListState,
    state: ToraBoxDataState,
    refreshingIds: Set<String>,
    isProbing: Boolean,
    scrollBehavior: ScrollBehavior,
    contentPadding: PaddingValues,
    clipboardCandidateWaybill: String?,
    onDismissClipboardBanner: () -> Unit,
    onQuickTrackAndAdd: (waybill: String, carrierId: String?) -> Unit,
    onOpenAddWithPrefill: (waybill: String?, carrierId: String?) -> Unit,
    onOpenShipmentDetail: (String) -> Unit,
    onRefreshAllActive: () -> Unit,
    onLoadSampleShipments: () -> Unit,
    onNavigateToSmartDetect: () -> Unit,
    onNotify: (String) -> Unit,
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
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val wideDualEnabled = LocalWideDualLayoutEnabled.current

    var quickInput by remember { mutableStateOf("") }
    var isQuickInputExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var activeFilterTab by remember { mutableIntStateOf(0) } // 0=전체, 1=이동중, 2=배송출발, 3=완료
    var pinnedOnly by remember { mutableStateOf(false) }

    val parsedInput = remember(quickInput) { WaybillDetector.parseNotificationText(quickInput) }
    val normalizedWaybill = parsedInput.waybillNumber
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
    val outForDeliveryCount = remember(activeShipments) {
        activeShipments.count { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
    }
    val deliveredCount = remember(activeShipments) {
        activeShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
    }
    val pinnedCount = remember(activeShipments) {
        activeShipments.count { it.isPinned }
    }
    val availableTags = remember(activeShipments) {
        activeShipments.map { it.groupTag.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val sortOption = state.settings.homeSortOption

    val filteredShipments = remember(activeShipments, activeFilterTab, pinnedOnly, searchQuery, selectedTag, sortOption) {
        val q = searchQuery.trim()
        val baseList = activeShipments.filter { item ->
            val pinOk = !pinnedOnly || item.isPinned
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
            pinOk && tagOk && queryOk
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

    val topPad: Dp = contentPadding.calculateTopPadding()
    val bottomPad: Dp = contentPadding.calculateBottomPadding()

    PullToRefresh(
        isRefreshing = refreshingIds.isNotEmpty(),
        onRefresh = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onRefreshAllActive()
        },
        topAppBarScrollBehavior = scrollBehavior,
        contentPadding = PaddingValues(top = topPad),
        refreshTexts = koreanRefreshTexts,
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDualColumn = wideDualEnabled && maxWidth >= 600.dp
            val sidePad = if (isDualColumn) 20.dp else ((maxWidth - 600.dp) / 2f).coerceAtLeast(16.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = sidePad,
                    end = sidePad,
                    top = topPad + 8.dp,
                    bottom = bottomPad + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!clipboardCandidateWaybill.isNullOrBlank()) {
                    item(key = "clipboard_banner") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MiuixGlassIcon(
                                    icon = MiuixIcons.Scan,
                                    contentDescription = null,
                                    accentColor = MiuixTheme.colorScheme.primary,
                                    size = 38.dp,
                                    iconSize = 18.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "클립보드 송장 감지됨",
                                        style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.SemiBold),
                                        color = MiuixTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = clipboardCandidateWaybill,
                                        style = MiuixTheme.textStyles.body2.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                                SquirclePillBadge(
                                    text = "조회",
                                    backgroundColor = MiuixTheme.colorScheme.primary,
                                    contentColor = MiuixTheme.colorScheme.onPrimary,
                                    onClick = {
                                        onDismissClipboardBanner()
                                        onQuickTrackAndAdd(clipboardCandidateWaybill, null)
                                    }
                                )
                                IconButton(
                                    onClick = onDismissClipboardBanner,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Clear,
                                        contentDescription = "닫기",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                val latestPending = state.pendingCaptures.firstOrNull()
                if (latestPending != null) {
                    item(key = "pending_capture_banner") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MiuixGlassIcon(
                                    icon = MiuixIcons.Scan,
                                    contentDescription = null,
                                    accentColor = Color(0xFF10B981),
                                    size = 38.dp,
                                    iconSize = 18.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${latestPending.sourceAppLabel} 알림 송장 (${state.pendingCaptures.size}건)",
                                        style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFF10B981)
                                    )
                                    Text(
                                        text = listOf(latestPending.itemNameHint, latestPending.waybillNumber)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Bold),
                                        color = MiuixTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                                SquirclePillBadge(
                                    text = "등록",
                                    backgroundColor = Color(0xFF10B981),
                                    contentColor = Color.White,
                                    onClick = { onAcceptPendingCapture(latestPending) }
                                )
                                IconButton(
                                    onClick = { onDismissPendingCapture(latestPending.id) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Clear,
                                        contentDescription = "무시",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Delivery-first top bar: 1-row compact bar when active shipments exist, expanded when empty or tapped
                val showExpandedQuickTrack = activeShipments.isEmpty() || isQuickInputExpanded || quickInput.isNotBlank()
                item(key = "quick_track_hero") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = ToraBoxMotion.LayoutSizeSpring),
                        cornerRadius = 18.dp,
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = if (showExpandedQuickTrack) 16.dp else 8.dp)
                    ) {
                        if (!showExpandedQuickTrack) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isQuickInputExpanded = true }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Search,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "송장번호 입력 · 택배사 자동 추천",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onOpenScanner()
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Scan,
                                        contentDescription = "바코드 스캔",
                                        tint = MiuixTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val clipText = clipboardManager.getText()?.text.orEmpty()
                                        if (clipText.isBlank()) {
                                            onNotify("클립보드가 비어 있습니다")
                                        } else {
                                            quickInput = clipText
                                            isQuickInputExpanded = true
                                        }
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Paste,
                                        contentDescription = "붙여넣기",
                                        tint = MiuixTheme.colorScheme.primary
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
                                    Text(
                                        text = "빠른 송장 조회",
                                        style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.Bold),
                                        color = MiuixTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        SquirclePillBadge(
                                            text = "문자 분석기",
                                            backgroundColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            contentColor = MiuixTheme.colorScheme.primary,
                                            onClick = onNavigateToSmartDetect
                                        )
                                        if (activeShipments.isNotEmpty() && quickInput.isBlank()) {
                                            IconButton(
                                                onClick = { isQuickInputExpanded = false },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = MiuixIcons.Clear,
                                                    contentDescription = "접기",
                                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextField(
                                        value = quickInput,
                                        onValueChange = { quickInput = it },
                                        label = "운송장 번호 입력",
                                        singleLine = true,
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
                                                IconButton(onClick = { quickInput = "" }) {
                                                    Icon(
                                                        imageVector = MiuixIcons.Clear,
                                                        contentDescription = "지우기",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            focusManager.clearFocus()
                                            onOpenScanner()
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Scan,
                                            contentDescription = "바코드 스캔",
                                            tint = MiuixTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val clipText = clipboardManager.getText()?.text.orEmpty()
                                            if (clipText.isBlank()) {
                                                onNotify("클립보드가 비어 있습니다")
                                            } else {
                                                quickInput = clipText
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Paste,
                                            contentDescription = "붙여넣기",
                                            tint = MiuixTheme.colorScheme.primary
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
                                            val autoSelected = selectedCarrierId == null
                                            SquirclePillBadge(
                                                text = "자동 탐지",
                                                backgroundColor = if (autoSelected) {
                                                    MiuixTheme.colorScheme.primary
                                                } else MiuixTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = if (autoSelected) {
                                                    MiuixTheme.colorScheme.onPrimary
                                                } else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                onClick = { selectedCarrierId = null }
                                            )
                                        }
                                        items(recommendations, key = { it.carrier.id }) { rec ->
                                            val active = selectedCarrierId == rec.carrier.id
                                            val label = if (rec.isChecksumVerified) {
                                                "${rec.carrier.shortName} ${rec.confidencePercent}% · 검증됨"
                                            } else {
                                                "${rec.carrier.shortName} ${rec.confidencePercent}%"
                                            }
                                            SquirclePillBadge(
                                                text = label,
                                                backgroundColor = if (active) {
                                                    Color(rec.carrier.accentColorHex)
                                                } else Color(rec.carrier.accentColorHex).copy(alpha = 0.13f),
                                                contentColor = if (active) Color.White else Color(rec.carrier.accentColorHex),
                                                onClick = { selectedCarrierId = rec.carrier.id }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TextButton(
                                        text = "직접 등록",
                                        onClick = {
                                            focusManager.clearFocus()
                                            onOpenAddWithPrefill(
                                                normalizedWaybill.ifBlank { null },
                                                selectedCarrierId ?: recommendations.firstOrNull()?.carrier?.id
                                            )
                                        },
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    TextButton(
                                        text = if (isProbing) "조회 중..." else "조회 및 추가",
                                        enabled = !isProbing && normalizedWaybill.length >= 6,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onQuickTrackAndAdd(normalizedWaybill, selectedCarrierId)
                                        },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.weight(1.4f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Native Miuix TabRow for status filtering
                if (activeShipments.isNotEmpty()) {
                    item(key = "status_tab_row") {
                        TabRow(
                            tabs = listOf(
                                "전체 ${activeShipments.size}",
                                "이동중 $inTransitCount",
                                "출발 $outForDeliveryCount",
                                "완료 $deliveredCount"
                            ),
                            selectedTabIndex = activeFilterTab,
                            onTabSelected = { activeFilterTab = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (activeShipments.isNotEmpty() && !isSelectionMode && (pinnedCount > 0 || deliveredCount > 0 || availableTags.isNotEmpty() || activeShipments.size >= 4)) {
                    item(key = "home_search_and_tags") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (activeShipments.size >= 4 || searchQuery.isNotEmpty()) {
                                TextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    label = "내 배송 검색 (물품명·송장·보낸이)",
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = MiuixIcons.Search,
                                            contentDescription = null,
                                            modifier = Modifier.padding(start = 12.dp).size(18.dp),
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(imageVector = MiuixIcons.Clear, contentDescription = "지우기", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "sort_cycle") {
                                    val nextSort = HomeSortOption.entries[(sortOption.ordinal + 1) % HomeSortOption.entries.size]
                                    SquirclePillBadge(
                                        text = sortOption.label,
                                        backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MiuixTheme.colorScheme.onSurface,
                                        onClick = { onChangeSortOption(nextSort) }
                                    )
                                }
                                if (pinnedCount > 0) {
                                    item(key = "filter_pinned") {
                                        SquirclePillBadge(
                                            text = if (pinnedOnly) "고정됨 ${pinnedCount} ✓" else "고정됨 $pinnedCount",
                                            backgroundColor = if (pinnedOnly) {
                                                MiuixTheme.colorScheme.primary
                                            } else MiuixTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (pinnedOnly) {
                                                MiuixTheme.colorScheme.onPrimary
                                            } else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            onClick = { pinnedOnly = !pinnedOnly }
                                        )
                                    }
                                }
                                items(availableTags, key = { "tag_$it" }) { tag ->
                                    val tagSelected = selectedTag == tag
                                    SquirclePillBadge(
                                        text = "#$tag",
                                        backgroundColor = if (tagSelected) {
                                            MiuixTheme.colorScheme.primary
                                        } else MiuixTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (tagSelected) {
                                            MiuixTheme.colorScheme.onPrimary
                                        } else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        onClick = { selectedTag = if (tagSelected) null else tag }
                                    )
                                }
                                if (deliveredCount > 0) {
                                    item(key = "archive_all_delivered") {
                                        SquirclePillBadge(
                                            text = "완료 ${deliveredCount}건 보관",
                                            backgroundColor = Color(0xFF16A34A).copy(alpha = 0.14f),
                                            contentColor = Color(0xFF16A34A),
                                            onClick = onArchiveAllDelivered
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeShipments.isNotEmpty() && isSelectionMode) {
                    item(key = "selection_bar") {
                        val visibleIds = remember(filteredShipments) { filteredShipments.map { it.id } }
                        val allSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }
                        SelectionActionBar(
                            selectedCount = selectedIds.size,
                            allSelected = allSelected,
                            archiveLabel = "보관",
                            onToggleSelectAll = {
                                if (allSelected) onSelectAll(emptyList()) else onSelectAll(visibleIds)
                            },
                            onArchiveSelected = onArchiveSelected,
                            onDeleteSelected = onRequestDeleteSelected,
                            onExitSelection = onClearSelection
                        )
                    }
                }

                if (activeShipments.isEmpty()) {
                    item(key = "empty_home") {
                        EmptyDataBanner(
                            icon = MiuixIcons.Layers,
                            title = "등록된 배송이 없습니다",
                            subtitle = "위 입력창이나 하단 '등록' 버튼을 눌러\n송장번호를 추가하면 택배사와 물품명을 자동으로 불러옵니다.",
                            accentColor = MiuixTheme.colorScheme.primary,
                            actionLabel = "송장 직접 등록하기",
                            onAction = { onOpenAddWithPrefill(null, null) },
                            secondaryActionLabel = "샘플 배송 3건 체험하기",
                            onSecondaryAction = onLoadSampleShipments
                        )
                    }
                } else if (filteredShipments.isEmpty()) {
                    item(key = "empty_filter") {
                        EmptyDataBanner(
                            icon = MiuixIcons.Layers,
                            title = "해당 조건의 배송이 없습니다",
                            subtitle = "다른 탭이나 검색어를 선택해 확인해 보세요.",
                            accentColor = MiuixTheme.colorScheme.primary,
                            actionLabel = "전체 보기",
                            onAction = {
                                activeFilterTab = 0
                                pinnedOnly = false
                                selectedTag = null
                                searchQuery = ""
                            }
                        )
                    }
                } else {
                    item(key = "list_hint") {
                        SmallTitle(text = "배송 목록 (${filteredShipments.size}) · 길게 눌러 여러 건 선택")
                    }

                    if (isDualColumn) {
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
                                    onRefresh = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
