package com.x2tora.torabox.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraDivider
import com.x2tora.torabox.ui.designsystem.ToraFilterChip
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraOdometerText
import com.x2tora.torabox.ui.designsystem.ToraPullToRefresh
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraSegmentedTabs
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraTextField
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.ToraTopBarScrollState
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.designsystem.toraElasticOverscroll
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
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
    listState: LazyListState = rememberLazyListState(),
    topBarScrollState: ToraTopBarScrollState? = null,
    onNotify: (String) -> Unit = {},
    onRefreshAllActive: () -> Unit = {},
    isSelectionMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onEnterSelectionMode: (String) -> Unit = {},
    onToggleSelect: (String) -> Unit = {},
    onSelectAll: (List<String>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onRestoreSelected: () -> Unit = {},
    onRequestDeleteSelected: () -> Unit = {},
    onToggleArchiveSingle: (String) -> Unit = {},
    onRequestDeleteSingle: (ShipmentRecord) -> Unit = {}
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    val context = LocalContext.current
    val isDarkTheme = ToraTheme.isDark
    val haptics = LocalHapticFeedback.current
    val wideDualEnabled = LocalWideDualLayoutEnabled.current

    // Clean Toss-style 2-mode split: 0 = 배송 기록 (List), 1 = 월별 리포트 (Calendar + Analytics)
    var viewMode by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var scopeTab by remember { mutableIntStateOf(0) } // 0=전체, 1=보관함, 2=배송완료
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

    val filteredRecords = remember(allShipments, query, scopeTab) {
        val q = query.trim()
        allShipments.filter { s ->
            val scopeOk = when (scopeTab) {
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

    // Group filtered records by calendar date (Toss transaction-history rhythm)
    val groupedByDate = remember(filteredRecords) {
        val dayFmt = SimpleDateFormat("M월 d일 (E)", Locale.KOREA)
        val map = linkedMapOf<String, MutableList<ShipmentRecord>>()
        filteredRecords.forEach { rec ->
            val epoch = rec.createdAtEpochMs.takeIf { it > 0L } ?: rec.lastUpdatedEpochMs
            val label = if (epoch > 0L) dayFmt.format(Date(epoch)) else "날짜 미상"
            map.getOrPut(label) { mutableListOf() }.add(rec)
        }
        map.entries.map { it.key to it.value.toList() }
    }

    // Shipments for the selected month in Report mode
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
                // Clear 2-mode switch: Delivery History vs Monthly Calendar & Report
                item(key = "archive_mode_switch") {
                    ToraSegmentedTabs(
                        tabs = listOf("배송 기록 ${allShipments.size}", "월별 리포트"),
                        selectedIndex = viewMode,
                        onTabSelected = { viewMode = it }
                    )
                }

                if (viewMode == 0) {
                    // === MODE 0: DELIVERY HISTORY (Immediate search + Date-grouped list) ===
                    item(key = "history_search_and_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ToraTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = "물품명 · 보낸이 · 송장번호 검색",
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
                                    if (query.isNotEmpty()) {
                                        ToraIconButton(onClick = { query = "" }, size = 30.dp) {
                                            ToraMonoIcon(
                                                icon = SolarBoldDuotoneIcons.Clear,
                                                contentDescription = "지우기",
                                                tint = colors.textMuted,
                                                size = 17.dp
                                            )
                                        }
                                    }
                                }
                            )

                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item(key = "scope_all") {
                                    ToraFilterChip(
                                        label = "전체 ${allShipments.size}",
                                        selected = scopeTab == 0,
                                        onClick = { scopeTab = 0 }
                                    )
                                }
                                item(key = "scope_archived") {
                                    val archivedCnt = allShipments.count { it.isArchived }
                                    ToraFilterChip(
                                        label = "보관함 $archivedCnt",
                                        selected = scopeTab == 1,
                                        onClick = { scopeTab = 1 }
                                    )
                                }
                                item(key = "scope_delivered") {
                                    val delivCnt = allShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                                    ToraFilterChip(
                                        label = "배송완료 $delivCnt",
                                        selected = scopeTab == 2,
                                        onClick = { scopeTab = 2 }
                                    )
                                }
                                if (allShipments.isNotEmpty()) {
                                    item(key = "export_csv") {
                                        ToraBadge(
                                            text = "CSV 내보내기",
                                            backgroundColor = colors.brandSoft,
                                            contentColor = colors.brandTextOnSoft,
                                            onClick = {
                                                ShipmentCsvExporter.exportAndShareCsv(context, allShipments)
                                                    .onFailure { onNotify("CSV 파일을 생성하지 못했습니다") }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredRecords.isEmpty()) {
                        item(key = "history_empty") {
                            EmptyDataBanner(
                                icon = ToraCustomIcons.ArchiveBox,
                                title = "표시할 배송 기록이 없습니다",
                                subtitle = "물품명이나 보낸이, 송장번호로\n이전 배송 내역을 빠르게 찾을 수 있습니다"
                            )
                        }
                    } else {
                        groupedByDate.forEach { (dateHeader, dayItems) ->
                            item(key = "date_hdr_$dateHeader") {
                                ToraSectionHeader(
                                    title = dateHeader,
                                    trailing = {
                                        BasicText(
                                            text = "${dayItems.size}건",
                                            style = typo.caption.copy(
                                                color = colors.textMuted,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                )
                            }
                            items(dayItems, key = { it.id }) { shipment ->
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
                                        ShipmentShareRenderer.shareShipmentCardImage(context, shipment, isDarkTheme)
                                            .onFailure { onNotify("이미지 카드를 생성하지 못했습니다") }
                                    },
                                    onShowQr = { qrTargetShipment = shipment },
                                    onDelete = { onRequestDeleteSingle(shipment) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                } else {
                    // === MODE 1: MONTHLY CALENDAR & INSIGHTS ===
                    val monthDelivered = monthShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                    val monthAvgHours = DeliveryIntelligence.computeOverallAverageDeliveryHours(monthShipments)
                    val isCurrentMonth = reportYear == todayYear && reportMonth == todayMonth

                    // 1. Month Navigator + Monthly KPIs + Interactive Calendar unified cleanly
                    item(key = "month_navigator_and_calendar") {
                        val calGrid = remember(allShipments, reportYear, reportMonth) {
                            DeliveryIntelligence.computeMonthCalendarGrid(allShipments, reportYear, reportMonth)
                        }
                        val weekHeaders = listOf("일", "월", "화", "수", "목", "금", "토")

                        ToraCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                // Native < 2026년 12월 > month navigation header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ToraIconButton(
                                            onClick = { shiftReportMonth(-1) },
                                            size = 36.dp,
                                            containerColor = colors.surfaceMuted
                                        ) {
                                            BasicText(
                                                text = "‹",
                                                style = typo.titleMedium.copy(color = colors.textPrimary)
                                            )
                                        }
                                        BasicText(
                                            text = "${reportYear}년 ${reportMonth}월",
                                            style = typo.titleMedium.copy(
                                                color = colors.textPrimary,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        ToraIconButton(
                                            onClick = { shiftReportMonth(1) },
                                            size = 36.dp,
                                            containerColor = colors.surfaceMuted
                                        ) {
                                            BasicText(
                                                text = "›",
                                                style = typo.titleMedium.copy(color = colors.textPrimary)
                                            )
                                        }
                                    }

                                    if (!isCurrentMonth) {
                                        ToraBadge(
                                            text = "이번 달",
                                            backgroundColor = colors.brandSoft,
                                            contentColor = colors.brandTextOnSoft,
                                            onClick = {
                                                reportYear = todayYear
                                                reportMonth = todayMonth
                                                selectedCalendarDateKey = null
                                            }
                                        )
                                    }
                                }

                                // 3 Monthly KPI figures
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(ToraShapes.control)
                                        .background(colors.surfaceMuted.copy(alpha = 0.65f))
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StatBox("이달 택배", monthShipments.size, colors.brandPrimary, Modifier.weight(1f))
                                    StatBox("배송 완료", monthDelivered, colors.statusDelivered, Modifier.weight(1f))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        BasicText(
                                            text = if (monthAvgHours != null) {
                                                if (monthAvgHours >= 24.0) String.format(Locale.KOREA, "%.1f일", monthAvgHours / 24.0)
                                                else String.format(Locale.KOREA, "%.0f시간", monthAvgHours)
                                            } else "—",
                                            style = typo.titleMedium.copy(
                                                fontSize = 22.sp,
                                                lineHeight = 28.sp,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                        BasicText(
                                            text = "평균 소요",
                                            style = typo.caption.copy(color = colors.textSecondary)
                                        )
                                    }
                                }

                                // Weekday header row
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    weekHeaders.forEachIndexed { idx, dayLabel ->
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                text = dayLabel,
                                                style = typo.caption.copy(
                                                    color = if (idx == 0) colors.statusError.copy(alpha = 0.8f) else colors.textMuted,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }

                                // Crisp 7-column calendar cells
                                val paddedCells: List<CalendarDayActivity?> =
                                    List(calGrid.firstDayOfWeekOffset) { null } + calGrid.days
                                val rows = paddedCells.chunked(7)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    rows.forEach { week ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            for (col in 0 until 7) {
                                                val cell = week.getOrNull(col)
                                                if (cell == null) {
                                                    Box(modifier = Modifier.weight(1f).height(42.dp))
                                                } else {
                                                    val isToday = cell.dateKey == todayDateKey
                                                    val isPicked = selectedCalendarDateKey == cell.dateKey
                                                    val hasItems = cell.count > 0
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(42.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .then(
                                                                when {
                                                                    isPicked -> Modifier.background(colors.brandPrimary)
                                                                    hasItems -> Modifier.background(colors.brandSoft.copy(alpha = 0.72f))
                                                                    else -> Modifier
                                                                }
                                                            )
                                                            .then(
                                                                if (isToday && !isPicked) {
                                                                    Modifier.border(1.25.dp, colors.brandPrimary, RoundedCornerShape(10.dp))
                                                                } else Modifier
                                                            )
                                                            .clickable(enabled = hasItems || isPicked) {
                                                                selectedCalendarDateKey = if (isPicked) null else cell.dateKey
                                                            },
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        BasicText(
                                                            text = "${cell.dayOfMonth}",
                                                            style = typo.labelMedium.copy(
                                                                color = when {
                                                                    isPicked -> colors.brandOnPrimary
                                                                    hasItems || isToday -> colors.brandTextOnSoft
                                                                    else -> colors.textSecondary
                                                                },
                                                                fontWeight = if (hasItems || isPicked || isToday) FontWeight.Bold else FontWeight.Normal,
                                                                fontFeatureSettings = "tnum"
                                                            )
                                                        )
                                                        if (hasItems) {
                                                            BasicText(
                                                                text = "${cell.count}건",
                                                                style = typo.caption.copy(
                                                                    fontSize = 9.5.sp,
                                                                    lineHeight = 11.sp,
                                                                    color = when {
                                                                        isPicked -> colors.brandOnPrimary.copy(alpha = 0.9f)
                                                                        cell.hasDelivered -> colors.statusDelivered
                                                                        else -> colors.brandPrimary
                                                                    },
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Inline selected-day shipment drill-down right inside the calendar card
                                if (selectedCalendarDateKey != null) {
                                    ToraDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText(
                                            text = "${selectedCalendarDateKey!!.replace('-', '.')} 배송 ${selectedDayShipments.size}건",
                                            style = typo.labelMedium.copy(
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                        ToraBadge(
                                            text = "선택 해제",
                                            backgroundColor = colors.surfaceMuted,
                                            contentColor = colors.textSecondary,
                                            onClick = { selectedCalendarDateKey = null }
                                        )
                                    }
                                    selectedDayShipments.forEach { rec ->
                                        val cShort = KoreanCarrierCatalog.findById(rec.carrierId)?.shortName ?: rec.carrierId
                                        val sColor = phaseSemanticColor(rec.currentPhase)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(ToraShapes.control)
                                                .background(colors.surfaceMuted.copy(alpha = 0.6f))
                                                .clickable { onOpenShipmentDetail(rec.id) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(sColor)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                BasicText(
                                                    text = rec.displayTitle(cShort),
                                                    style = typo.bodyMedium.copy(
                                                        color = colors.textPrimary,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                BasicText(
                                                    text = "$cShort · ${rec.currentStatusLabel.ifBlank { rec.currentPhase.label }}",
                                                    style = typo.caption.copy(color = colors.textSecondary),
                                                    maxLines = 1
                                                )
                                            }
                                            ToraMonoIcon(
                                                icon = SolarBoldDuotoneIcons.ChevronRight,
                                                contentDescription = null,
                                                tint = colors.textMuted,
                                                size = 16.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. 6-Month Trend Bar Chart (tapping any bar jumps the month navigator above!)
                    if (allShipments.isNotEmpty()) {
                        item(key = "six_month_trend_card") {
                            val monthlyCounts = remember(allShipments) {
                                DeliveryIntelligence.computeMonthlyCounts(allShipments, months = 6)
                            }
                            val maxMonthly = (monthlyCounts.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                            val activeMonthKey = String.format(Locale.US, "%04d-%02d", reportYear, reportMonth)

                            ToraCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText(
                                            text = "최근 6개월 추이",
                                            style = typo.titleSmall.copy(color = colors.textPrimary)
                                        )
                                        BasicText(
                                            text = "막대 탭하여 월 이동",
                                            style = typo.caption.copy(color = colors.textMuted)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(116.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        monthlyCounts.forEach { bucket ->
                                            val isSelectedMonth = bucket.yearMonthKey == activeMonthKey
                                            val barFraction = if (bucket.count == 0) 0.08f
                                            else (bucket.count.toFloat() / maxMonthly.toFloat()).coerceIn(0.18f, 1f)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        val y = bucket.yearMonthKey.substringBefore('-').toIntOrNull()
                                                        val m = bucket.yearMonthKey.substringAfter('-').toIntOrNull()
                                                        if (y != null && m != null) {
                                                            reportYear = y
                                                            reportMonth = m
                                                            selectedCalendarDateKey = null
                                                        }
                                                    }
                                                    .padding(vertical = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Bottom
                                            ) {
                                                BasicText(
                                                    text = "${bucket.count}",
                                                    style = typo.caption.copy(
                                                        color = if (isSelectedMonth) colors.brandTextOnSoft else colors.textMuted,
                                                        fontWeight = if (isSelectedMonth || bucket.count > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.58f)
                                                        .height((66f * barFraction).dp)
                                                        .padding(top = 4.dp)
                                                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                                        .background(
                                                            when {
                                                                bucket.count == 0 -> colors.surfaceMuted
                                                                isSelectedMonth -> colors.brandPrimary
                                                                else -> colors.brandPrimary.copy(alpha = 0.28f)
                                                            }
                                                        )
                                                )
                                                BasicText(
                                                    text = bucket.monthLabel,
                                                    style = typo.caption.copy(
                                                        color = if (isSelectedMonth) colors.textPrimary else colors.textSecondary,
                                                        fontWeight = if (isSelectedMonth) FontWeight.Bold else FontWeight.Normal,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    modifier = Modifier.padding(top = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Unified Carrier & Top Senders Insights Card
                        item(key = "unified_insights_card") {
                            val topCarriers = remember(allShipments) {
                                allShipments
                                    .groupBy { it.carrierId }
                                    .entries
                                    .sortedByDescending { it.value.size }
                                    .take(4)
                            }
                            val maxCarrierCount = (topCarriers.maxOfOrNull { it.value.size } ?: 1).coerceAtLeast(1)
                            val topSenders = remember(allShipments) {
                                DeliveryIntelligence.computeTopSenders(allShipments, limit = 5)
                            }

                            ToraCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    BasicText(
                                        text = "택배사별 이용 · 배송 속도",
                                        style = typo.titleSmall.copy(color = colors.textPrimary)
                                    )
                                    topCarriers.forEachIndexed { idx, (carrierId, records) ->
                                        val carrier = KoreanCarrierCatalog.findById(carrierId)
                                        val name = carrier?.shortName ?: carrierId
                                        val avgHours = DeliveryIntelligence.computeAverageDeliveryHours(allShipments, carrierId)
                                        val ratio = (records.size.toFloat() / maxCarrierCount.toFloat()).coerceIn(0.12f, 1f)
                                        val barColor = if (idx == 0) colors.brandPrimary else colors.textMuted.copy(alpha = 0.4f)

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                BasicText(
                                                    text = name,
                                                    style = typo.labelMedium.copy(
                                                        color = colors.textPrimary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                                BasicText(
                                                    text = if (avgHours != null) {
                                                        "${records.size}건 · ${DeliveryIntelligence.formatAverageDurationKo(avgHours)}"
                                                    } else "${records.size}건",
                                                    style = typo.caption.copy(
                                                        color = colors.textSecondary,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(7.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.surfaceMuted)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(ratio)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(barColor)
                                                )
                                            }
                                        }
                                    }

                                    if (topSenders.isNotEmpty()) {
                                        ToraDivider()
                                        BasicText(
                                            text = "자주 이용하는 발송처 Top ${topSenders.size}",
                                            style = typo.titleSmall.copy(color = colors.textPrimary)
                                        )
                                        topSenders.forEachIndexed { idx, stat ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        query = stat.senderName
                                                        scopeTab = 0
                                                        viewMode = 0
                                                    }
                                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                BasicText(
                                                    text = "${idx + 1}. ${stat.senderName}",
                                                    style = typo.bodyMedium.copy(
                                                        color = colors.textPrimary,
                                                        fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                ToraBadge(
                                                    text = "${stat.count}건",
                                                    backgroundColor = if (idx == 0) colors.brandSoft else colors.surfaceMuted,
                                                    contentColor = if (idx == 0) colors.brandTextOnSoft else colors.textSecondary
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
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToraOdometerText(
            count = count,
            suffix = "건",
            style = typo.titleMedium.copy(
                fontSize = 22.sp,
                lineHeight = 28.sp,
                color = color,
                fontWeight = FontWeight.Bold
            )
        )
        BasicText(
            text = label,
            style = typo.caption.copy(
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium
            )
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
