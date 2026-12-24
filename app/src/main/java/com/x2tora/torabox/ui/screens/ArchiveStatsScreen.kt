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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalContext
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
import com.x2tora.torabox.ui.designsystem.IrisPullToRefresh
import com.x2tora.torabox.ui.designsystem.ToraOdometerText
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.content.IrisCard
import dev.irisui.content.IrisDivider
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisProgressBar
import dev.irisui.inputs.IrisSearchBar
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.navigation.IrisSegmentedTabs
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
    largeTitle: @Composable () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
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
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = IrisTheme.typography
    val shapes = IrisTheme.shapes
    val context = LocalContext.current
    val isDarkTheme = colors.isDark
    val irisHaptics = LocalColorOSHaptics.current
    val wideDualEnabled = LocalWideDualLayoutEnabled.current

    var viewMode by remember { mutableIntStateOf(0) } // 0=배송 기록, 1=월별 리포트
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

    IrisPullToRefresh(
        isRefreshing = refreshingIds.isNotEmpty(),
        onRefresh = {
            irisHaptics.perform(IrisHaptic.Tick)
            onRefreshAllActive()
        },
        indicatorTopOffset = scaffoldPadding.calculateTopPadding(),
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDualColumn = wideDualEnabled && maxWidth >= 600.dp
            val sidePad = if (isDualColumn) 20.dp else ((maxWidth - 600.dp) / 2f).coerceAtLeast(16.dp)

            LazyColumn(
                state = listState,
                flingBehavior = rememberIrisFlingBehavior(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = scaffoldPadding.calculateTopPadding(),
                    bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "large_title") {
                    Box(Modifier.padding(horizontal = (sidePad - 16.dp).coerceAtLeast(0.dp))) {
                        largeTitle()
                    }
                }

                item(key = "archive_mode_switch") {
                    Box(Modifier.padding(horizontal = sidePad)) {
                        IrisSegmentedTabs(
                            options = listOf("배송 기록 ${allShipments.size}", "월별 리포트"),
                            selectedIndex = viewMode,
                            onSelectedChange = { viewMode = it }
                        )
                    }
                }

                if (viewMode == 0) {
                    item(key = "history_search_bar") {
                        Box(Modifier.padding(horizontal = sidePad)) {
                            IrisSearchBar(
                                query = query,
                                onQueryChange = { query = it },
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
                                    selected = scopeTab == 0,
                                    onClick = { scopeTab = 0 }
                                )
                            }
                            item(key = "scope_archived") {
                                val archivedCnt = allShipments.count { it.isArchived }
                                IrisChip(
                                    text = "보관함 $archivedCnt",
                                    selected = scopeTab == 1,
                                    onClick = { scopeTab = 1 }
                                )
                            }
                            item(key = "scope_delivered") {
                                val delivCnt = allShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                                IrisChip(
                                    text = "배송완료 $delivCnt",
                                    selected = scopeTab == 2,
                                    onClick = { scopeTab = 2 }
                                )
                            }
                            if (allShipments.isNotEmpty()) {
                                item(key = "export_csv") {
                                    ToraStatusPill(
                                        text = "CSV 내보내기",
                                        backgroundColor = statusColors.accentSoft,
                                        contentColor = colors.accentText,
                                        onClick = {
                                            ShipmentCsvExporter.exportAndShareCsv(context, allShipments)
                                                .onFailure { onNotify("CSV 파일을 생성하지 못했습니다") }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (filteredRecords.isEmpty()) {
                        item(key = "history_empty") {
                            Box(Modifier.padding(horizontal = sidePad)) {
                                EmptyDataBanner(
                                    icon = ToraCustomIcons.ArchiveBox,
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
                                    topPadding = 12.dp,
                                    trailing = {
                                        IrisText(
                                            text = "${dayItems.size}건",
                                            style = typo.caption.copy(fontFeatureSettings = "tnum"),
                                            color = colors.contentTertiary
                                        )
                                    },
                                    modifier = Modifier.padding(horizontal = (sidePad - 16.dp).coerceAtLeast(0.dp))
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
                                    modifier = Modifier
                                        .padding(horizontal = sidePad)
                                        .animateItem()
                                )
                            }
                        }
                    }
                } else {
                    val monthDelivered = monthShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                    val monthAvgHours = DeliveryIntelligence.computeOverallAverageDeliveryHours(monthShipments)
                    val isCurrentMonth = reportYear == todayYear && reportMonth == todayMonth

                    item(key = "month_navigator_and_calendar") {
                        val calGrid = remember(allShipments, reportYear, reportMonth) {
                            DeliveryIntelligence.computeMonthCalendarGrid(allShipments, reportYear, reportMonth)
                        }
                        val weekHeaders = listOf("일", "월", "화", "수", "목", "금", "토")

                        IrisCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sidePad),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IrisIconButton(
                                            icon = IrisIcons.Back,
                                            onClick = { shiftReportMonth(-1) },
                                            contentDescription = "이전 달",
                                            style = IconButtonStyle.Glass,
                                            size = 34.dp
                                        )
                                        IrisText(
                                            text = "${reportYear}년 ${reportMonth}월",
                                            style = typo.title.copy(
                                                fontSize = 19.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.content,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        IrisIconButton(
                                            icon = IrisIcons.ChevronRight,
                                            onClick = { shiftReportMonth(1) },
                                            contentDescription = "다음 달",
                                            style = IconButtonStyle.Glass,
                                            size = 34.dp
                                        )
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
                                        .clip(shapes.field)
                                        .background(colors.surfaceVariant.copy(alpha = if (isDarkTheme) 0.5f else 0.65f))
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StatBox("이달 택배", monthShipments.size, colors.accent, Modifier.weight(1f))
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
                                            style = typo.title.copy(
                                                fontSize = 21.sp,
                                                lineHeight = 26.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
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
                                                style = typo.caption.copy(fontWeight = FontWeight.Medium),
                                                color = if (idx == 0) statusColors.error.copy(alpha = 0.85f) else colors.contentTertiary
                                            )
                                        }
                                    }
                                }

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
                                                            .clip(shapes.small)
                                                            .then(
                                                                when {
                                                                    isPicked -> Modifier.background(colors.accent)
                                                                    hasItems -> Modifier.background(statusColors.accentSoft)
                                                                    else -> Modifier
                                                                }
                                                            )
                                                            .then(
                                                                if (isToday && !isPicked) {
                                                                    Modifier.border(1.25.dp, colors.accent, shapes.small)
                                                                } else Modifier
                                                            )
                                                            .clickable(enabled = hasItems || isPicked) {
                                                                selectedCalendarDateKey = if (isPicked) null else cell.dateKey
                                                            },
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        IrisText(
                                                            text = "${cell.dayOfMonth}",
                                                            style = typo.caption.copy(
                                                                fontSize = 13.sp,
                                                                fontWeight = if (hasItems || isPicked || isToday) FontWeight.Bold else FontWeight.Normal,
                                                                fontFeatureSettings = "tnum"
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
                                                                style = typo.caption.copy(
                                                                    fontSize = 9.5.sp,
                                                                    lineHeight = 11.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                color = when {
                                                                    isPicked -> colors.onAccent.copy(alpha = 0.9f)
                                                                    cell.hasDelivered -> statusColors.delivered
                                                                    else -> colors.accent
                                                                },
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (selectedCalendarDateKey != null) {
                                    IrisDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IrisText(
                                            text = "${selectedCalendarDateKey!!.replace('-', '.')} 배송 ${selectedDayShipments.size}건",
                                            style = typo.label.copy(fontFeatureSettings = "tnum"),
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
                                                .clip(shapes.field)
                                                .background(colors.surfaceVariant.copy(alpha = if (isDarkTheme) 0.5f else 0.6f))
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
                                                IrisText(
                                                    text = rec.displayTitle(cShort),
                                                    style = typo.bodySmall.copy(
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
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
                                                imageVector = IrisIcons.ChevronRight,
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

                    if (allShipments.isNotEmpty()) {
                        item(key = "six_month_trend_card") {
                            val monthlyCounts = remember(allShipments) {
                                DeliveryIntelligence.computeMonthlyCounts(allShipments, months = 6)
                            }
                            val maxMonthly = (monthlyCounts.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                            val activeMonthKey = String.format(Locale.US, "%04d-%02d", reportYear, reportMonth)

                            IrisCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sidePad),
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IrisText(
                                            text = "최근 6개월 추이",
                                            style = typo.headline,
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
                                                    .clip(shapes.small)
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
                                                IrisText(
                                                    text = "${bucket.count}",
                                                    style = typo.caption.copy(
                                                        fontWeight = if (isSelectedMonth || bucket.count > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = if (isSelectedMonth) colors.accentText else colors.contentTertiary
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.56f)
                                                        .height((66f * barFraction).dp)
                                                        .padding(top = 4.dp)
                                                        .clip(shapes.small)
                                                        .background(
                                                            when {
                                                                bucket.count == 0 -> colors.trackEmpty
                                                                isSelectedMonth -> colors.accent
                                                                else -> colors.accent.copy(alpha = 0.30f)
                                                            }
                                                        )
                                                )
                                                IrisText(
                                                    text = bucket.monthLabel,
                                                    style = typo.caption.copy(
                                                        fontWeight = if (isSelectedMonth) FontWeight.Bold else FontWeight.Normal,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = if (isSelectedMonth) colors.content else colors.contentSecondary,
                                                    modifier = Modifier.padding(top = 6.dp)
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
                            val maxCarrierCount = (topCarriers.maxOfOrNull { it.value.size } ?: 1).coerceAtLeast(1)
                            val topSenders = remember(allShipments) {
                                DeliveryIntelligence.computeTopSenders(allShipments, limit = 5)
                            }

                            IrisCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sidePad),
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    IrisText(
                                        text = "택배사별 이용 · 배송 속도",
                                        style = typo.headline,
                                        color = colors.content
                                    )
                                    topCarriers.forEachIndexed { idx, (carrierId, records) ->
                                        val carrier = KoreanCarrierCatalog.findById(carrierId)
                                        val name = carrier?.shortName ?: carrierId
                                        val avgHours = DeliveryIntelligence.computeAverageDeliveryHours(allShipments, carrierId)
                                        val ratio = (records.size.toFloat() / maxCarrierCount.toFloat()).coerceIn(0.12f, 1f)
                                        val barColor = if (idx == 0) colors.accent else colors.contentTertiary

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                IrisText(
                                                    text = name,
                                                    style = typo.bodySmall.copy(
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = colors.content
                                                )
                                                IrisText(
                                                    text = if (avgHours != null) {
                                                        "${records.size}건 · ${DeliveryIntelligence.formatAverageDurationKo(avgHours)}"
                                                    } else "${records.size}건",
                                                    style = typo.caption.copy(fontFeatureSettings = "tnum"),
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
                                        IrisDivider()
                                        IrisText(
                                            text = "자주 이용하는 발송처 Top ${topSenders.size}",
                                            style = typo.headline,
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
                                                    query = stat.senderName
                                                    scopeTab = 0
                                                    viewMode = 0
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
    val typo = IrisTheme.typography
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToraOdometerText(
            count = count,
            suffix = "건",
            style = typo.title.copy(
                fontSize = 21.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold
            ),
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
