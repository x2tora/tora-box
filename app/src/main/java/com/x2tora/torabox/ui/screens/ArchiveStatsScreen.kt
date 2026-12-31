package com.x2tora.torabox.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.CalendarDayActivity
import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.ShipmentCsvExporter
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.components.QrCodeShareDialog
import com.x2tora.torabox.ui.components.ShipmentShareRenderer
import com.x2tora.torabox.ui.components.ShipmentSummaryCard
import com.x2tora.torabox.ui.components.phaseSemanticColor
import com.x2tora.torabox.ui.designsystem.IrisPullToRefresh
import com.x2tora.torabox.ui.designsystem.ToraOdometerText
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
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
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.irisClickable
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisProgressBar
import dev.irisui.inputs.IrisSearchBar
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.navigation.IrisSegmentedTabs
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ArchiveStatsScreen(
    state: ToraBoxDataState,
    refreshingIds: Set<String>,
    onOpenShipmentDetail: (String) -> Unit,
    onRefreshShipment: (String) -> Unit,
    scaffoldPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
    onNotify: (String) -> Unit = {},
    onRefreshAllActive: () -> Unit = {},
    isSelectionMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onEnterSelectionMode: (String) -> Unit = {},
    onToggleSelect: (String) -> Unit = {},
    onToggleArchiveSingle: (String) -> Unit = {},
    onRequestDeleteSingle: (ShipmentRecord) -> Unit = {},
    fixedViewMode: Int? = null,
    externalQuery: String? = null,
    onExternalQueryChange: ((String) -> Unit)? = null,
    externalScopeTab: Int? = null,
    onExternalScopeTabChange: ((Int) -> Unit)? = null,
    onSenderClick: ((String) -> Unit)? = null,
    header: (LazyListScope.() -> Unit)? = null
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val motion = ToraIrisTheme.motion
    val context = LocalContext.current
    val isDarkTheme = colors.isDark
    val haptics = rememberToraHaptics()
    val scope = rememberCoroutineScope()
    val wideDualEnabled = LocalWideDualLayoutEnabled.current

    var viewMode by remember { mutableIntStateOf(0) } // 0=배송 기록, 1=월별 리포트
    val reportListState = rememberLazyListState()
    var query by remember { mutableStateOf("") }
    var scopeTab by remember { mutableIntStateOf(0) } // 0=전체, 1=보관함, 2=배송완료
    val activeQuery = externalQuery ?: query
    val setActiveQuery: (String) -> Unit = { q ->
        if (onExternalQueryChange != null) onExternalQueryChange(q) else query = q
    }
    val activeScopeTab = externalScopeTab ?: scopeTab
    val setActiveScopeTab: (Int) -> Unit = { tab ->
        if (onExternalScopeTabChange != null) onExternalScopeTabChange(tab) else scopeTab = tab
    }
    var qrTargetShipment by remember { mutableStateOf<ShipmentRecord?>(null) }

    val nowCal = remember { Calendar.getInstance(Locale.KOREA) }
    val todayYear = remember { nowCal.get(Calendar.YEAR) }
    val todayMonth = remember { nowCal.get(Calendar.MONTH) + 1 }
    val todayDateKey = remember {
        String.format(Locale.US, "%04d-%02d-%02d", todayYear, todayMonth, nowCal.get(Calendar.DAY_OF_MONTH))
    }

    var reportYear by remember { mutableIntStateOf(todayYear) }
    var reportMonth by remember { mutableIntStateOf(todayMonth) }
    var selectedCalendarDateKey by remember { mutableStateOf<String?>(null) }

    fun shiftReportMonth(delta: Int) {
        val c = Calendar.getInstance(Locale.KOREA).apply {
            clear()
            set(Calendar.YEAR, reportYear)
            set(Calendar.MONTH, reportMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        reportYear = c.get(Calendar.YEAR)
        reportMonth = c.get(Calendar.MONTH) + 1
        selectedCalendarDateKey = null
    }

    val allShipments = state.shipments

    val filteredRecords = remember(allShipments, activeQuery, activeScopeTab) {
        val q = activeQuery.trim()
        allShipments.filter { s ->
            val scopeOk = when (activeScopeTab) {
                1 -> s.isArchived
                2 -> s.currentPhase == StandardDeliveryPhase.DELIVERED
                else -> true
            }
            val carrierName = KoreanCarrierCatalog.findById(s.carrierId)?.nameKo.orEmpty()
            val qOk = q.isEmpty() ||
                s.itemName.contains(q, ignoreCase = true) ||
                s.customTitle.contains(q, ignoreCase = true) ||
                s.senderName.contains(q, ignoreCase = true) ||
                s.recipientName.contains(q, ignoreCase = true) ||
                s.waybillNumber.contains(q, ignoreCase = true) ||
                carrierName.contains(q, ignoreCase = true)
            scopeOk && qOk
        }.sortedByDescending { maxOf(it.lastUpdatedEpochMs, it.createdAtEpochMs) }
    }

    val groupedByDate = remember(filteredRecords) {
        val dayFmt = SimpleDateFormat("yyyy년 M월 d일 (E)", Locale.KOREA)
        val map = linkedMapOf<String, MutableList<ShipmentRecord>>()
        filteredRecords.forEach { rec ->
            val epoch = rec.createdAtEpochMs.takeIf { it > 0L } ?: rec.lastUpdatedEpochMs
            val label = if (epoch > 0L) dayFmt.format(Date(epoch)) else "날짜 미상"
            map.getOrPut(label) { mutableListOf() }.add(rec)
        }
        map.entries.map { it.key to it.value.toList() }
    }

    val monthShipments = remember(allShipments, reportYear, reportMonth) {
        val cal = Calendar.getInstance(Locale.KOREA)
        allShipments.filter { rec ->
            val epoch = rec.createdAtEpochMs.takeIf { it > 0L } ?: rec.lastUpdatedEpochMs
            if (epoch <= 0L) false else {
                cal.timeInMillis = epoch
                cal.get(Calendar.YEAR) == reportYear && (cal.get(Calendar.MONTH) + 1) == reportMonth
            }
        }.sortedByDescending { maxOf(it.lastUpdatedEpochMs, it.createdAtEpochMs) }
    }
    val monthDelivered = remember(monthShipments) {
        monthShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
    }
    val monthAvgHours = remember(monthShipments) {
        DeliveryIntelligence.computeOverallAverageDeliveryHours(monthShipments)
    }

    val selectedDayShipments = remember(monthShipments, selectedCalendarDateKey) {
        val target = selectedCalendarDateKey ?: return@remember emptyList()
        val cal = Calendar.getInstance(Locale.KOREA)
        monthShipments.filter { rec ->
            val epoch = rec.createdAtEpochMs.takeIf { it > 0L } ?: rec.lastUpdatedEpochMs
            if (epoch <= 0L) false else {
                cal.timeInMillis = epoch
                val key = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                key == target
            }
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

            val effectiveMode = fixedViewMode ?: viewMode
            ToraStateTransition(
                targetState = effectiveMode,
                label = "archiveViewModeTransition"
            ) { mode ->
                LazyColumn(
                    state = if (fixedViewMode != null || mode == 0) listState else reportListState,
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
                    if (fixedViewMode == null) {
                        item(key = "archive_mode_switch") {
                            Box(Modifier.padding(horizontal = sidePad)) {
                                IrisSegmentedTabs(
                                    options = listOf("배송 기록 ${allShipments.size}", "월별 리포트"),
                                    selectedIndex = viewMode,
                                    onSelectedChange = {
                                        haptics.perform(ToraHapticKind.Tab)
                                        viewMode = it
                                    }
                                )
                            }
                        }
                    }

                    if (mode == 0) {
                        item(key = "history_search_bar") {
                            Box(Modifier.padding(horizontal = sidePad)) {
                                IrisSearchBar(
                                    query = activeQuery,
                                    onQueryChange = setActiveQuery,
                                    placeholder = "물품명 · 보낸이 · 송장번호 검색",
                                    cancelText = "취소"
                                )
                            }
                        }

                        item(key = "history_scope_chips") {
                            IrisChipRow(contentPadding = PaddingValues(horizontal = sidePad)) {
                                item(key = "scope_all") {
                                    IrisChip(
                                        text = "전체 ${allShipments.size}",
                                        selected = activeScopeTab == 0,
                                        onClick = { setActiveScopeTab(0) }
                                    )
                                }
                                item(key = "scope_archived") {
                                    val archivedCnt = allShipments.count { it.isArchived }
                                    IrisChip(
                                        text = "보관함 $archivedCnt",
                                        selected = activeScopeTab == 1,
                                        onClick = { setActiveScopeTab(1) }
                                    )
                                }
                                item(key = "scope_delivered") {
                                    val delivCnt = allShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                                    IrisChip(
                                        text = "배송완료 $delivCnt",
                                        selected = activeScopeTab == 2,
                                        onClick = { setActiveScopeTab(2) }
                                    )
                                }
                                if (allShipments.isNotEmpty()) {
                                    item(key = "export_csv") {
                                        ToraStatusPill(
                                            text = "CSV 내보내기",
                                            backgroundColor = statusColors.accentSoft,
                                            contentColor = colors.accentText,
                                            minHeight = 32.dp,
                                            onClick = {
                                                scope.launch {
                                                    ShipmentCsvExporter.exportAndShareCsvAsync(context, allShipments)
                                                        .onFailure { onNotify("CSV 파일을 생성하지 못했습니다") }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredRecords.isEmpty()) {
                            item(key = "history_empty") {
                                ToraStateTransition(
                                    targetState = activeScopeTab,
                                    modifier = Modifier.padding(horizontal = sidePad),
                                    label = "historyEmptyTransition"
                                ) {
                                    EmptyDataBanner(
                                        icon = SolarBoldDuotoneIcons.ArchiveBox,
                                        title = "표시할 배송 기록이 없습니다",
                                        subtitle = "물품명이나 보낸이, 송장번호로\n이전 배송 내역을 빠르게 찾을 수 있습니다"
                                    )
                                }
                            }
                        } else {
                            groupedByDate.forEach { (dateHeader, dayItems) ->
                                item(key = "date_hdr_$dateHeader") {
                                    IrisSectionHeader(
                                        text = dateHeader,
                                        topPadding = spacing.sm,
                                        trailing = {
                                            IrisText(
                                                text = "${dayItems.size}건",
                                                style = typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                                                color = colors.contentTertiary
                                            )
                                        },
                                        modifier = Modifier.padding(horizontal = (sidePad - spacing.md).coerceAtLeast(0.dp))
                                    )
                                }
                                itemsIndexed(dayItems, key = { _, it -> it.id }) { idx, shipment ->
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
                                        onRefresh = { onRefreshShipment(shipment.id) },
                                        onCopyWaybill = { onNotify("송장번호를 복사했습니다") },
                                        onToggleArchive = { onToggleArchiveSingle(shipment.id) },
                                        archiveActionLabel = if (shipment.isArchived) "목록으로 복원" else "보관함 이동",
                                        onShare = { shareArchiveShipmentSummary(context, shipment) },
                                        onShareImage = {
                                            scope.launch {
                                                ShipmentShareRenderer.shareShipmentCardImageAsync(context, shipment, isDarkTheme)
                                                    .onFailure { onNotify("이미지 카드를 생성하지 못했습니다") }
                                            }
                                        },
                                        onShowQr = { qrTargetShipment = shipment },
                                        onDelete = { onRequestDeleteSingle(shipment) },
                                        modifier = Modifier
                                            .padding(horizontal = sidePad)
                                            .staggeredEntrance(idx, key = shipment.id)
                                            .animateItem(placementSpec = motion.smoothIntOffset)
                                    )
                                }
                            }
                        }
                    } else {
                        val isCurrentMonth = reportYear == todayYear && reportMonth == todayMonth

                        item(key = "month_navigator_and_calendar") {
                            val calGrid = remember(allShipments, reportYear, reportMonth) {
                                DeliveryIntelligence.computeMonthCalendarGrid(allShipments, reportYear, reportMonth)
                            }
                            val weekHeaders = listOf("일", "월", "화", "수", "목", "금", "토")

                            ToraHeroCard(
                                accentColor = colors.accent,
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
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(shapes.pill)
                                                    .irisClickable(
                                                        onClick = {
                                                            haptics.perform(ToraHapticKind.Tap)
                                                            shiftReportMonth(-1)
                                                        },
                                                        haptic = IrisHaptic.Tick
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(shapes.pill)
                                                        .background(colors.surfaceVariant, shapes.pill),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    IrisIcon(
                                                        imageVector = SolarBoldDuotoneIcons.AltArrowLeft.vector,
                                                        contentDescription = "이전 달",
                                                        tint = colors.content,
                                                        size = 18.dp
                                                    )
                                                }
                                            }
                                            IrisText(
                                                text = "${reportYear}년 ${reportMonth}월",
                                                style = typo.numericTitle,
                                                color = colors.content,
                                                modifier = Modifier.padding(horizontal = spacing.xxs)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(shapes.pill)
                                                    .irisClickable(
                                                        onClick = {
                                                            haptics.perform(ToraHapticKind.Tap)
                                                            shiftReportMonth(1)
                                                        },
                                                        haptic = IrisHaptic.Tick
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(shapes.pill)
                                                        .background(colors.surfaceVariant, shapes.pill),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    IrisIcon(
                                                        imageVector = SolarBoldDuotoneIcons.ChevronRight.vector,
                                                        contentDescription = "다음 달",
                                                        tint = colors.content,
                                                        size = 18.dp
                                                    )
                                                }
                                            }
                                        }

                                        if (!isCurrentMonth) {
                                            ToraStatusPill(
                                                text = "이번 달",
                                                backgroundColor = statusColors.accentSoft,
                                                contentColor = colors.accentText,
                                                onClick = {
                                                    reportYear = todayYear
                                                    reportMonth = todayMonth
                                                    selectedCalendarDateKey = null
                                                }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shapes.nestedHero16)
                                            .background(colors.surfaceVariant.copy(alpha = if (isDarkTheme) 0.5f else 0.65f))
                                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                    ) {
                                        StatBox("이달 택배", monthShipments.size, colors.accentText, Modifier.weight(1f))
                                        StatBox("배송 완료", monthDelivered, statusColors.delivered, Modifier.weight(1f))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            IrisText(
                                                text = if (monthAvgHours != null) {
                                                    if (monthAvgHours >= 24.0) String.format(Locale.KOREA, "%.1f일", monthAvgHours / 24.0)
                                                    else String.format(Locale.KOREA, "%.0f시간", monthAvgHours)
                                                } else "—",
                                                style = typo.numericTitle,
                                                color = colors.content
                                            )
                                            IrisText(
                                                text = "평균 소요",
                                                style = typo.caption,
                                                color = colors.contentSecondary
                                            )
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        weekHeaders.forEachIndexed { idx, dayLabel ->
                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                IrisText(
                                                    text = dayLabel,
                                                    style = typo.captionStrong,
                                                    color = if (idx == 0) statusColors.error else colors.contentSecondary
                                                )
                                            }
                                        }
                                    }

                                    val paddedCells: List<CalendarDayActivity?> =
                                        List(calGrid.firstDayOfWeekOffset) { null } + calGrid.days
                                    val rows = paddedCells.chunked(7)
                                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                                        rows.forEach { week ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
                                            ) {
                                                for (col in 0 until 7) {
                                                    val cell = week.getOrNull(col)
                                                    if (cell == null) {
                                                        Box(modifier = Modifier.weight(1f).height(42.dp))
                                                    } else {
                                                        val isToday = cell.dateKey == todayDateKey
                                                        val isPicked = selectedCalendarDateKey == cell.dateKey
                                                        val hasItems = cell.count > 0
                                                        val cellDesc = buildString {
                                                            append("${reportMonth}월 ${cell.dayOfMonth}일")
                                                            if (hasItems) {
                                                                append(", 배송 ${cell.count}건")
                                                                if (cell.hasDelivered) append(", 배송완료 포함")
                                                            } else {
                                                                append(", 배송 없음")
                                                            }
                                                        }
                                                        val cellState = when {
                                                            isPicked && isToday -> "오늘, 선택됨"
                                                            isPicked -> "선택됨"
                                                            isToday -> "오늘"
                                                            else -> ""
                                                        }
                                                        Column(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(42.dp)
                                                                .clip(shapes.xs)
                                                                .then(
                                                                    when {
                                                                        isPicked -> Modifier.background(colors.accent)
                                                                        hasItems -> Modifier.background(statusColors.accentSoft)
                                                                        isToday -> Modifier.background(colors.surfaceVariant)
                                                                        else -> Modifier
                                                                    }
                                                                )
                                                                .semantics(mergeDescendants = true) {
                                                                    contentDescription = cellDesc
                                                                    if (cellState.isNotEmpty()) stateDescription = cellState
                                                                    selected = isPicked
                                                                    if (hasItems || isPicked) role = Role.Button
                                                                }
                                                                .toraPressable(
                                                                    onClick = if (hasItems || isPicked) {
                                                                        { selectedCalendarDateKey = if (isPicked) null else cell.dateKey }
                                                                    } else null,
                                                                    enabled = hasItems || isPicked,
                                                                    pressedScale = 0.94f,
                                                                    haptic = ToraHapticKind.Tap
                                                                ),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            IrisText(
                                                                text = "${cell.dayOfMonth}",
                                                                style = typo.numericCaption.copy(
                                                                    fontWeight = if (hasItems || isPicked || isToday) FontWeight.Bold else FontWeight.Normal
                                                                ),
                                                                color = when {
                                                                    isPicked -> colors.onAccent
                                                                    hasItems || isToday -> colors.accentText
                                                                    else -> colors.contentSecondary
                                                                }
                                                            )
                                                            if (hasItems) {
                                                                IrisText(
                                                                    text = "${cell.count}건",
                                                                    style = typo.numericMicro,
                                                                    color = when {
                                                                        isPicked -> colors.onAccent.copy(alpha = 0.9f)
                                                                        cell.hasDelivered -> statusColors.delivered
                                                                        else -> colors.accentText
                                                                    },
                                                                    maxLines = 1
                                                                )
                                                            }
                                                            if (isToday && !isPicked) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .padding(top = if (hasItems) 1.dp else 2.dp)
                                                                        .size(4.dp)
                                                                        .clip(CircleShape)
                                                                        .background(colors.accent)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = selectedCalendarDateKey != null,
                                        enter = ToraBoxMotion.expandEnter(),
                                        exit = ToraBoxMotion.shrinkExit()
                                    ) {
                                        val pickedKey = selectedCalendarDateKey.orEmpty()
                                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                            ToraSubtleHairline()
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IrisText(
                                                    text = "${pickedKey.replace('-', '.')} 배송 ${selectedDayShipments.size}건",
                                                    style = typo.label.tabular(),
                                                    color = colors.content
                                                )
                                                IrisChip(
                                                    text = "선택 해제",
                                                    selected = false,
                                                    onClick = { selectedCalendarDateKey = null }
                                                )
                                            }
                                            selectedDayShipments.forEach { rec ->
                                                val cShort = KoreanCarrierCatalog.findById(rec.carrierId)?.shortName ?: rec.carrierId
                                                val sColor = phaseSemanticColor(rec.currentPhase)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(shapes.sm)
                                                        .background(colors.surfaceVariant.copy(alpha = if (isDarkTheme) 0.5f else 0.6f))
                                                        .toraPressable(
                                                            onClick = { onOpenShipmentDetail(rec.id) },
                                                            pressedScale = 0.98f,
                                                            haptic = ToraHapticKind.Tap
                                                        )
                                                        .padding(horizontal = spacing.sm, vertical = spacing.xs),
                                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(sColor)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        IrisText(
                                                            text = rec.displayTitle(cShort),
                                                            style = typo.label,
                                                            color = colors.content,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        IrisText(
                                                            text = "$cShort · ${rec.currentStatusLabel.ifBlank { rec.currentPhase.label }}",
                                                            style = typo.caption,
                                                            color = colors.contentSecondary,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    IrisIcon(
                                                        imageVector = SolarBoldDuotoneIcons.ChevronRight.vector,
                                                        contentDescription = null,
                                                        tint = colors.contentTertiary,
                                                        size = 16.dp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (allShipments.isNotEmpty()) {
                            item(key = "six_month_trend_card") {
                                val monthlyCounts = remember(allShipments) {
                                    DeliveryIntelligence.computeMonthlyCounts(allShipments, months = 6)
                                }
                                val maxMonthly = (monthlyCounts.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                                val activeMonthKey = String.format(Locale.US, "%04d-%02d", reportYear, reportMonth)

                                ToraSurfaceCard(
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
                                            IrisText(
                                                text = "최근 6개월 추이",
                                                style = typo.titleMedium,
                                                color = colors.content
                                            )
                                            IrisText(
                                                text = "막대 탭하여 월 이동",
                                                style = typo.caption,
                                                color = colors.contentTertiary
                                            )
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(116.dp),
                                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            monthlyCounts.forEach { bucket ->
                                                val isSelectedMonth = bucket.yearMonthKey == activeMonthKey
                                                val barFraction = if (bucket.count == 0) 0.08f
                                                else (bucket.count.toFloat() / maxMonthly.toFloat()).coerceIn(0.18f, 1f)
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(shapes.xs)
                                                        .semantics(mergeDescendants = true) {
                                                            contentDescription = "${bucket.monthLabel} 배송 ${bucket.count}건"
                                                            if (isSelectedMonth) stateDescription = "현재 선택된 월"
                                                            selected = isSelectedMonth
                                                            role = Role.Button
                                                        }
                                                        .toraPressable(
                                                            onClick = {
                                                                val y = bucket.yearMonthKey.substringBefore('-').toIntOrNull()
                                                                val m = bucket.yearMonthKey.substringAfter('-').toIntOrNull()
                                                                if (y != null && m != null) {
                                                                    reportYear = y
                                                                    reportMonth = m
                                                                    selectedCalendarDateKey = null
                                                                }
                                                            },
                                                            pressedScale = 0.94f,
                                                            haptic = ToraHapticKind.Snap
                                                        )
                                                        .padding(vertical = spacing.xxs),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Bottom
                                                ) {
                                                    IrisText(
                                                        text = "${bucket.count}",
                                                        style = if (isSelectedMonth || bucket.count > 0) typo.numericCaption else typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                                                        color = if (isSelectedMonth) colors.accentText else colors.contentSecondary
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(0.56f)
                                                            .height((66f * barFraction).dp)
                                                            .padding(top = spacing.xxs)
                                                            .clip(shapes.xs)
                                                            .background(
                                                                when {
                                                                    bucket.count == 0 -> colors.trackEmpty
                                                                    isSelectedMonth -> colors.accent
                                                                    else -> colors.accent.copy(alpha = if (isDarkTheme) 0.48f else 0.42f)
                                                                }
                                                            )
                                                    )
                                                    IrisText(
                                                        text = bucket.monthLabel,
                                                        style = if (isSelectedMonth) typo.numericCaption.copy(fontWeight = FontWeight.Bold) else typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                                                        color = if (isSelectedMonth) colors.content else colors.contentSecondary,
                                                        modifier = Modifier.padding(top = spacing.xxs)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "unified_insights_card") {
                                val topCarriers = remember(allShipments) {
                                    allShipments
                                        .groupBy { it.carrierId }
                                        .entries
                                        .sortedByDescending { it.value.size }
                                        .take(4)
                                }
                                val avgHoursByCarrier = remember(allShipments, topCarriers) {
                                    topCarriers.associate { (carrierId, _) ->
                                        carrierId to DeliveryIntelligence.computeAverageDeliveryHours(allShipments, carrierId)
                                    }
                                }
                                val maxCarrierCount = (topCarriers.maxOfOrNull { it.value.size } ?: 1).coerceAtLeast(1)
                                val topSenders = remember(allShipments) {
                                    DeliveryIntelligence.computeTopSenders(allShipments, limit = 5)
                                }

                                ToraSurfaceCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = sidePad),
                                    contentPadding = PaddingValues(spacing.md)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                        IrisText(
                                            text = "택배사별 이용 · 배송 속도",
                                            style = typo.titleMedium,
                                            color = colors.content
                                        )
                                        topCarriers.forEachIndexed { idx, (carrierId, records) ->
                                            val carrier = KoreanCarrierCatalog.findById(carrierId)
                                            val name = carrier?.shortName ?: carrierId
                                            val avgHours = avgHoursByCarrier[carrierId]
                                            val ratio = (records.size.toFloat() / maxCarrierCount.toFloat()).coerceIn(0.12f, 1f)
                                            val barColor = if (idx == 0) colors.accent else colors.contentSecondary

                                            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    IrisText(
                                                        text = name,
                                                        style = typo.label,
                                                        color = colors.content
                                                    )
                                                    IrisText(
                                                        text = if (avgHours != null) {
                                                            "${records.size}건 · ${DeliveryIntelligence.formatAverageDurationKo(avgHours)}"
                                                        } else "${records.size}건",
                                                        style = typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                                                        color = colors.contentSecondary
                                                    )
                                                }
                                                IrisProgressBar(
                                                    progress = ratio,
                                                    color = barColor,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }

                                        if (topSenders.isNotEmpty()) {
                                            ToraSubtleHairline()
                                            IrisText(
                                                text = "자주 이용하는 발송처 Top ${topSenders.size}",
                                                style = typo.titleMedium,
                                                color = colors.content
                                            )
                                            topSenders.forEachIndexed { idx, stat ->
                                                IrisListItem(
                                                    headline = "${idx + 1}. ${stat.senderName}",
                                                    trailing = {
                                                        ToraStatusPill(
                                                            text = "${stat.count}건",
                                                            backgroundColor = if (idx == 0) statusColors.accentSoft else colors.surfaceVariant,
                                                            contentColor = if (idx == 0) colors.accentText else colors.contentSecondary
                                                        )
                                                    },
                                                    onClick = {
                                                        if (onSenderClick != null) {
                                                            onSenderClick(stat.senderName)
                                                        } else {
                                                            setActiveQuery(stat.senderName)
                                                            setActiveScopeTab(0)
                                                            viewMode = 0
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
private fun StatBox(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToraOdometerText(
            count = count,
            suffix = "건",
            style = typo.numericTitle,
            color = color
        )
        IrisText(
            text = label,
            style = typo.caption,
            color = colors.contentSecondary
        )
    }
}

private fun shareArchiveShipmentSummary(context: Context, shipment: ShipmentRecord) {
    val carrierShort = KoreanCarrierCatalog.findById(shipment.carrierId)?.shortName ?: shipment.carrierId
    val status = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label }
    val text = buildString {
        append("[토라박스] ").append(shipment.displayTitle(carrierShort)).append('\n')
        append("택배사: ").append(carrierShort).append('\n')
        append("송장번호: ").append(shipment.waybillNumber).append('\n')
        append("상태: ").append(status)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "배송 현황 공유"))
    }
}
