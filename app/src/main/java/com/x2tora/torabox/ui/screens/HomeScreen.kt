package com.x2tora.torabox.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.R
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
import com.x2tora.torabox.ui.designsystem.IrisPullToRefresh
import com.x2tora.torabox.ui.designsystem.ShipmentCardSkeleton
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraStateTransition
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.ui.theme.iris.staggeredEntrance
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.core.IrisTheme
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisSearchBar
import kotlinx.coroutines.launch

private const val INITIAL_HOME_LIST_CAP = 10
private const val INITIAL_DELIVERED_GROUP_CAP = 5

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
    embeddedInSplitPane: Boolean = false,
    highlightedShipmentId: String? = null,
    header: (LazyListScope.() -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = rememberToraHaptics()
    val wideDualEnabled = LocalWideDualLayoutEnabled.current
    val scope = rememberCoroutineScope()
    val colors = IrisTheme.colors
    val spacing = ToraIrisTheme.spacing
    val motion = ToraIrisTheme.motion
    val isDarkTheme = colors.isDark
    val shareImageFailedMsg = stringResource(R.string.toast_share_image_failed)
    val waybillCopiedMsg = stringResource(R.string.toast_waybill_copied)

    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var activeFilterTab by remember { mutableIntStateOf(0) } // 0=전체, 1=이동중, 2=오늘도착, 3=배송완료
    var pinnedOnly by remember { mutableStateOf(false) }
    var anomalyOnly by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var groupByStatus by remember { mutableStateOf(false) }
    var collapsedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAllFiltered by remember(activeFilterTab, pinnedOnly, anomalyOnly, selectedTag, searchQuery) {
        mutableStateOf(false)
    }
    var showAllDeliveredGroup by remember { mutableStateOf(false) }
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

    val onShareImageAsync: (ShipmentRecord) -> Unit = { target ->
        scope.launch {
            ShipmentShareRenderer.shareShipmentCardImageAsync(context, target, isDarkTheme)
                .onFailure { onNotify(shareImageFailedMsg) }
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
            val isDualColumn = !embeddedInSplitPane && wideDualEnabled && maxWidth >= 600.dp
            val sidePad = when {
                embeddedInSplitPane -> spacing.md
                isDualColumn -> spacing.lg
                else -> ((maxWidth - 600.dp) / 2f).coerceAtLeast(spacing.screenHorizontal)
            }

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
                                placeholder = stringResource(R.string.home_search_placeholder),
                                showCancel = false,
                                modifier = Modifier.weight(1f)
                            )
                            ToraStatusPill(
                                text = stringResource(R.string.action_cancel),
                                backgroundColor = colors.surfaceVariant,
                                contentColor = colors.content,
                                minHeight = 48.dp,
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
                        ClipboardCandidateBanner(
                            waybill = clipboardCandidateWaybill,
                            sidePad = sidePad,
                            onQuickTrack = {
                                onDismissClipboardBanner()
                                onQuickTrackAndAdd(clipboardCandidateWaybill, null)
                            },
                            onDismiss = onDismissClipboardBanner
                        )
                    }
                }

                val latestPending = state.pendingCaptures.firstOrNull()
                if (latestPending != null) {
                    item(key = "pending_capture_banner") {
                        PendingCaptureBanner(
                            latestPending = latestPending,
                            pendingCount = state.pendingCaptures.size,
                            sidePad = sidePad,
                            onAccept = { onAcceptPendingCapture(latestPending) },
                            onDismiss = { onDismissPendingCapture(latestPending.id) }
                        )
                    }
                }

                if (activeShipments.isNotEmpty()) {
                    item(key = "status_kpi_strip") {
                        StatusKpiStrip(
                            inTransitCount = inTransitCount,
                            outForDeliveryCount = outForDeliveryCount,
                            deliveredCount = deliveredCount,
                            activeFilterTab = activeFilterTab,
                            sidePad = sidePad,
                            onToggleTab = { tab ->
                                activeFilterTab = if (activeFilterTab == tab) 0 else tab
                            }
                        )
                    }
                }

                if (outForDeliveryShipments.isNotEmpty() && !isSelectionMode && activeFilterTab in setOf(0, 2)) {
                    item(key = "today_delivery_briefing") {
                        TodayDeliveryBriefingCard(
                            outForDeliveryShipments = outForDeliveryShipments,
                            doorLockHint = state.settings.doorLockHint,
                            context = context,
                            sidePad = sidePad,
                            onOpenShipmentDetail = onOpenShipmentDetail,
                            onNotify = onNotify
                        )
                    }
                }

                if (activeShipments.isNotEmpty() && !isSelectionMode) {
                    val hasActiveFilters = searchQuery.isNotBlank() || selectedTag != null || pinnedOnly || anomalyOnly || activeFilterTab != 0
                    item(key = "home_filter_bar") {
                        HomeFilterChipBar(
                            sortOption = sortOption,
                            showSortMenu = showSortMenu,
                            onShowSortMenuChange = { showSortMenu = it },
                            onChangeSortOption = onChangeSortOption,
                            activeFilterTab = activeFilterTab,
                            activeShipmentsSize = activeShipments.size,
                            groupByStatus = groupByStatus,
                            onToggleGroupByStatus = { groupByStatus = !groupByStatus },
                            stalledCount = stalledCount,
                            anomalyOnly = anomalyOnly,
                            onToggleAnomalyOnly = { anomalyOnly = !anomalyOnly },
                            pinnedCount = pinnedCount,
                            pinnedOnly = pinnedOnly,
                            onTogglePinnedOnly = { pinnedOnly = !pinnedOnly },
                            availableTags = availableTags,
                            selectedTag = selectedTag,
                            onSelectTag = { selectedTag = it },
                            deliveredCount = deliveredCount,
                            onArchiveAllDelivered = onArchiveAllDelivered,
                            hasActiveFilters = hasActiveFilters,
                            onResetFilters = {
                                activeFilterTab = 0
                                searchQuery = ""
                                selectedTag = null
                                pinnedOnly = false
                                anomalyOnly = false
                            },
                            sidePad = sidePad
                        )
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
                                    title = stringResource(R.string.home_empty_title),
                                    subtitle = stringResource(R.string.home_empty_subtitle),
                                    actionLabel = stringResource(R.string.home_empty_action),
                                    onAction = { onOpenAddWithPrefill(null, null) },
                                    secondaryActionLabel = stringResource(R.string.home_empty_secondary),
                                    onSecondaryAction = onLoadSampleShipments
                                )
                            } else {
                                EmptyDataBanner(
                                    icon = SolarBoldDuotoneIcons.ParcelBox,
                                    title = stringResource(R.string.home_filtered_empty_title),
                                    subtitle = stringResource(R.string.home_filtered_empty_subtitle),
                                    actionLabel = stringResource(R.string.home_filter_show_all),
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
                                R.string.home_group_out,
                                filteredShipments.filter { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
                            ),
                            Triple(
                                "transit",
                                R.string.home_group_transit,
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
                                R.string.home_group_done,
                                filteredShipments.filter { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                            )
                        ).filter { it.third.isNotEmpty() }

                        groupedSections.forEach { (groupKey, groupTitleRes, groupItems) ->
                            val isCollapsed = groupKey in collapsedGroups
                            item(key = "group_hdr_$groupKey") {
                                AccordionGroupHeader(
                                    title = stringResource(groupTitleRes),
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
                                val isCappedDoneGroup = groupKey == "done" &&
                                    !showAllDeliveredGroup &&
                                    groupItems.size > INITIAL_DELIVERED_GROUP_CAP
                                val visibleGroupItems = if (isCappedDoneGroup) {
                                    groupItems.take(INITIAL_DELIVERED_GROUP_CAP)
                                } else groupItems
                                itemsIndexed(visibleGroupItems, key = { _, it -> it.id }) { idx, shipment ->
                                    HomeShipmentCardRow(
                                        shipment = shipment,
                                        state = state,
                                        isRefreshing = shipment.id in refreshingIds,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = shipment.id in selectedIds,
                                        isHighlighted = embeddedInSplitPane && !isSelectionMode && shipment.id == highlightedShipmentId,
                                        context = context,
                                        onToggleSelect = onToggleSelect,
                                        onOpenShipmentDetail = onOpenShipmentDetail,
                                        onRefreshShipment = onRefreshShipment,
                                        onEnterSelectionMode = onEnterSelectionMode,
                                        onSwipeArchive = onSwipeArchive,
                                        onTogglePin = onTogglePin,
                                        onRequestDeleteSingle = onRequestDeleteSingle,
                                        onShareImage = { onShareImageAsync(shipment) },
                                        onShowQr = { qrTargetShipment = shipment },
                                        onNotify = onNotify,
                                        modifier = Modifier
                                            .padding(horizontal = sidePad)
                                            .staggeredEntrance(idx, key = shipment.id)
                                            .animateItem(placementSpec = motion.smoothIntOffset)
                                    )
                                }
                                if (groupKey == "done" && groupItems.size > INITIAL_DELIVERED_GROUP_CAP) {
                                    val hiddenCount = groupItems.size - INITIAL_DELIVERED_GROUP_CAP
                                    item(key = "home_done_group_more") {
                                        IrisSecondaryButton(
                                            text = if (showAllDeliveredGroup) {
                                                stringResource(R.string.home_show_less)
                                            } else {
                                                stringResource(R.string.home_show_more, hiddenCount)
                                            },
                                            compact = true,
                                            onClick = { showAllDeliveredGroup = !showAllDeliveredGroup },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = sidePad)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isDualColumn) {
                        val visibleShipments = if (!showAllFiltered && filteredShipments.size > INITIAL_HOME_LIST_CAP) {
                            filteredShipments.take(INITIAL_HOME_LIST_CAP)
                        } else filteredShipments
                        val pairs = visibleShipments.chunked(2)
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
                                        isHighlighted = false,
                                        context = context,
                                        onToggleSelect = onToggleSelect,
                                        onOpenShipmentDetail = onOpenShipmentDetail,
                                        onRefreshShipment = onRefreshShipment,
                                        onEnterSelectionMode = onEnterSelectionMode,
                                        onSwipeArchive = onSwipeArchive,
                                        onTogglePin = onTogglePin,
                                        onRequestDeleteSingle = onRequestDeleteSingle,
                                        onShareImage = { onShareImageAsync(item) },
                                        onShowQr = { qrTargetShipment = item },
                                        onNotify = onNotify,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        if (filteredShipments.size > INITIAL_HOME_LIST_CAP) {
                            val hiddenCount = filteredShipments.size - INITIAL_HOME_LIST_CAP
                            item(key = "home_dual_show_more") {
                                IrisSecondaryButton(
                                    text = if (showAllFiltered) {
                                        stringResource(R.string.home_show_less)
                                    } else {
                                        stringResource(R.string.home_show_more, hiddenCount)
                                    },
                                    compact = true,
                                    onClick = { showAllFiltered = !showAllFiltered },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = sidePad)
                                )
                            }
                        }
                    } else {
                        val visibleShipments = if (!showAllFiltered && filteredShipments.size > INITIAL_HOME_LIST_CAP) {
                            filteredShipments.take(INITIAL_HOME_LIST_CAP)
                        } else filteredShipments
                        itemsIndexed(visibleShipments, key = { _, it -> it.id }) { idx, shipment ->
                            HomeShipmentCardRow(
                                shipment = shipment,
                                state = state,
                                isRefreshing = shipment.id in refreshingIds,
                                isSelectionMode = isSelectionMode,
                                isSelected = shipment.id in selectedIds,
                                isHighlighted = embeddedInSplitPane && !isSelectionMode && shipment.id == highlightedShipmentId,
                                context = context,
                                onToggleSelect = onToggleSelect,
                                onOpenShipmentDetail = onOpenShipmentDetail,
                                onRefreshShipment = onRefreshShipment,
                                onEnterSelectionMode = onEnterSelectionMode,
                                onSwipeArchive = onSwipeArchive,
                                onTogglePin = onTogglePin,
                                onRequestDeleteSingle = onRequestDeleteSingle,
                                onShareImage = { onShareImageAsync(shipment) },
                                onShowQr = { qrTargetShipment = shipment },
                                onNotify = onNotify,
                                modifier = Modifier
                                    .padding(horizontal = sidePad)
                                    .staggeredEntrance(idx, key = shipment.id)
                                    .animateItem(placementSpec = motion.smoothIntOffset)
                            )
                        }
                        if (filteredShipments.size > INITIAL_HOME_LIST_CAP) {
                            val hiddenCount = filteredShipments.size - INITIAL_HOME_LIST_CAP
                            item(key = "home_list_show_more") {
                                IrisSecondaryButton(
                                    text = if (showAllFiltered) {
                                        stringResource(R.string.home_show_less)
                                    } else {
                                        stringResource(R.string.home_show_more, hiddenCount)
                                    },
                                    compact = true,
                                    onClick = { showAllFiltered = !showAllFiltered },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = sidePad)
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
        onCopied = { onNotify(waybillCopiedMsg) }
    )
}

@Composable
private fun HomeShipmentCardRow(
    shipment: ShipmentRecord,
    state: ToraBoxDataState,
    isRefreshing: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isHighlighted: Boolean,
    context: Context,
    onToggleSelect: (String) -> Unit,
    onOpenShipmentDetail: (String) -> Unit,
    onRefreshShipment: (String) -> Unit,
    onEnterSelectionMode: (String) -> Unit,
    onSwipeArchive: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRequestDeleteSingle: (ShipmentRecord) -> Unit,
    onShareImage: () -> Unit,
    onShowQr: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IrisTheme.colors
    val shapes = ToraIrisTheme.shapes
    val rightOpt = state.settings.swipeRightAction
    val leftOpt = state.settings.swipeLeftAction
    val waybillCopiedMsg = stringResource(R.string.toast_waybill_copied)
    val archiveActionLabel = stringResource(R.string.home_archive_action_label)

    SwipeableShipmentCard(
        enabled = !isSelectionMode,
        rightActionLabel = localizedSwipeLabel(rightOpt),
        leftActionLabel = localizedSwipeLabel(leftOpt),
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
        modifier = modifier.then(
            if (isHighlighted) {
                Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.72f), shapes.lg)
            } else {
                Modifier
            }
        )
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
            onCopyWaybill = { onNotify(waybillCopiedMsg) },
            onTogglePin = { onTogglePin(shipment.id) },
            onToggleArchive = { onSwipeArchive(shipment.id) },
            archiveActionLabel = archiveActionLabel,
            onShare = { shareShipmentSummary(context, shipment) },
            onShareImage = onShareImage,
            onShowQr = onShowQr,
            onDelete = { onRequestDeleteSingle(shipment) },
            onRefresh = { onRefreshShipment(shipment.id) }
        )
    }
}

private fun shareShipmentSummary(context: Context, shipment: ShipmentRecord) {
    val carrierShort = KoreanCarrierCatalog.findById(shipment.carrierId)?.shortName ?: shipment.carrierId
    val status = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label }
    val latest = shipment.events.firstOrNull()
    val appName = context.getString(R.string.app_name)
    val text = buildString {
        append("[$appName] ").append(shipment.displayTitle(carrierShort)).append('\n')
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
        context.startActivity(Intent.createChooser(intent, appName))
    }
}

private fun swipeActionIcon(action: SwipeActionOption) = when (action) {
    SwipeActionOption.ARCHIVE -> SolarBoldDuotoneIcons.ArchiveBox
    SwipeActionOption.PIN -> SolarBoldDuotoneIcons.Pin
    SwipeActionOption.DELETE -> SolarBoldDuotoneIcons.Delete
}
