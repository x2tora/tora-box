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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.unit.dp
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
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraOdometerText
import com.x2tora.torabox.ui.designsystem.ToraPullToRefresh
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraSegmentedTabs
import com.x2tora.torabox.ui.designsystem.ToraTextField
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.ToraTopBarScrollState
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.designsystem.toraElasticOverscroll
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import java.util.Calendar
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
    var query by remember { mutableStateOf("") }
    var scopeTab by remember { mutableIntStateOf(0) } // 0=전체, 1=보관함, 2=배송완료
    var selectedMonthKey by remember { mutableStateOf<String?>(null) }
    var qrTargetShipment by remember { mutableStateOf<ShipmentRecord?>(null) }
    val haptics = LocalHapticFeedback.current

    val allShipments = state.shipments
    val totalCount = allShipments.size
    val deliveredCount = remember(allShipments) {
        allShipments.count { it.currentPhase == StandardDeliveryPhase.DELIVERED }
    }
    val archivedCount = remember(allShipments) {
        allShipments.count { it.isArchived }
    }
    val topCarrierSummary = remember(allShipments) {
        allShipments.groupingBy { it.carrierId }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .mapNotNull { (id, cnt) ->
                val name = KoreanCarrierCatalog.findById(id)?.shortName ?: id
                "$name ${cnt}건"
            }
            .joinToString(" · ")
            .ifBlank { "기록 없음" }
    }

    val filtered = remember(allShipments, query, scopeTab, selectedMonthKey) {
        val q = query.trim()
        val cal = Calendar.getInstance(Locale.KOREA)
        allShipments.filter { s ->
            val scopeOk = when (scopeTab) {
                1 -> s.isArchived
                2 -> s.currentPhase == StandardDeliveryPhase.DELIVERED
                else -> true
            }
            val monthOk = if (selectedMonthKey == null) true else {
                val epoch = s.createdAtEpochMs.takeIf { it > 0L }
                    ?: s.lastUpdatedEpochMs.takeIf { it > 0L }
                    ?: 0L
                if (epoch <= 0L) false else {
                    cal.timeInMillis = epoch
                    val key = String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
                    key == selectedMonthKey
                }
            }
            val carrierName = KoreanCarrierCatalog.findById(s.carrierId)?.nameKo.orEmpty()
            val qOk = q.isEmpty() ||
                s.itemName.contains(q, ignoreCase = true) ||
                s.customTitle.contains(q, ignoreCase = true) ||
                s.senderName.contains(q, ignoreCase = true) ||
                s.recipientName.contains(q, ignoreCase = true) ||
                s.waybillNumber.contains(q, ignoreCase = true) ||
                carrierName.contains(q, ignoreCase = true)
            scopeOk && monthOk && qOk
        }.sortedByDescending { maxOf(it.lastUpdatedEpochMs, it.createdAtEpochMs) }
    }

    val wideDualEnabled = LocalWideDualLayoutEnabled.current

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
            val singleSidePad = ((maxWidth - 600.dp) / 2f).coerceAtLeast(16.dp)

            val summaryLeftContent: LazyListScope.() -> Unit = {
                item(key = "stats_card") {
                    ToraCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(
                                    text = "누적 배송 요약",
                                    style = typo.titleSmall.copy(color = colors.textPrimary)
                                )
                                if (allShipments.isNotEmpty()) {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatBox("전체 송장", totalCount, colors.brandPrimary, Modifier.weight(1f))
                                StatBox("배송 완료", deliveredCount, colors.statusDelivered, Modifier.weight(1f))
                                StatBox("보관함", archivedCount, colors.textSecondary, Modifier.weight(1f))
                            }
                            BasicText(
                                text = "주요 이용 택배사 · $topCarrierSummary",
                                style = typo.caption.copy(
                                    color = colors.textSecondary,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }

                if (state.shipments.isNotEmpty()) {
                    item(key = "monthly_report_card") {
                        val monthlyCounts = remember(state.shipments) {
                            DeliveryIntelligence.computeMonthlyCounts(state.shipments, months = 6)
                        }
                        val maxMonthly = (monthlyCounts.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                        val overallAvgHours = remember(state.shipments) {
                            DeliveryIntelligence.computeOverallAverageDeliveryHours(state.shipments)
                        }
                        val fastestCarrier = remember(state.shipments) {
                            state.shipments
                                .map { it.carrierId }
                                .distinct()
                                .mapNotNull { id ->
                                    DeliveryIntelligence.computeAverageDeliveryHours(state.shipments, id)?.let { id to it }
                                }
                                .minByOrNull { it.second }
                        }

                        ToraCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        text = "월별 택배 리포트",
                                        style = typo.titleSmall.copy(color = colors.textPrimary)
                                    )
                                    BasicText(
                                        text = "최근 6개월",
                                        style = typo.caption.copy(color = colors.textMuted)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(112.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    monthlyCounts.forEachIndexed { idx, bucket ->
                                        val isSelectedMonth = selectedMonthKey == bucket.yearMonthKey
                                        val isCurrentOrPeak = idx == monthlyCounts.lastIndex || (bucket.count > 0 && bucket.count == maxMonthly)
                                        val barFraction = if (bucket.count == 0) 0.08f else (bucket.count.toFloat() / maxMonthly.toFloat()).coerceIn(0.18f, 1f)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .then(
                                                    if (isSelectedMonth) Modifier
                                                        .background(colors.brandSoft.copy(alpha = 0.45f))
                                                        .border(1.2.dp, colors.brandPrimary, RoundedCornerShape(10.dp))
                                                    else Modifier
                                                )
                                                .clickable {
                                                    selectedMonthKey = if (isSelectedMonth) null else bucket.yearMonthKey
                                                }
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            BasicText(
                                                text = "${bucket.count}",
                                                style = typo.caption.copy(
                                                    color = if ((isSelectedMonth || isCurrentOrPeak) && bucket.count > 0) colors.brandTextOnSoft else colors.textMuted,
                                                    fontWeight = if (bucket.count > 0 || isSelectedMonth) FontWeight.SemiBold else FontWeight.Normal,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.62f)
                                                    .height((64f * barFraction).dp)
                                                    .padding(top = 4.dp)
                                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                                    .background(
                                                        when {
                                                            bucket.count == 0 -> colors.surfaceMuted
                                                            isSelectedMonth || isCurrentOrPeak -> colors.brandPrimary
                                                            else -> colors.brandSoft
                                                        }
                                                    )
                                            )
                                            BasicText(
                                                text = bucket.monthLabel,
                                                style = typo.caption.copy(
                                                    color = if (isSelectedMonth || idx == monthlyCounts.lastIndex) colors.textPrimary else colors.textSecondary,
                                                    fontWeight = if (isSelectedMonth || idx == monthlyCounts.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                modifier = Modifier.padding(top = 6.dp)
                                            )
                                        }
                                    }
                                }

                                if (overallAvgHours != null || fastestCarrier != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (overallAvgHours != null) {
                                            BasicText(
                                                text = "평균 배송 소요 · ${DeliveryIntelligence.formatAverageDurationKo(overallAvgHours)}",
                                                style = typo.caption.copy(
                                                    color = colors.textSecondary,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                        if (fastestCarrier != null) {
                                            val fastName = KoreanCarrierCatalog.findById(fastestCarrier.first)?.shortName ?: fastestCarrier.first
                                            BasicText(
                                                text = "최단 $fastName",
                                                style = typo.caption.copy(
                                                    color = colors.brandTextOnSoft,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "insights_card") {
                        val topCarriers = remember(state.shipments) {
                            state.shipments
                                .groupBy { it.carrierId }
                                .entries
                                .sortedByDescending { it.value.size }
                                .take(4)
                        }
                        val maxCarrierCount = (topCarriers.maxOfOrNull { it.value.size } ?: 1).coerceAtLeast(1)

                        ToraCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                BasicText(
                                    text = "택배사별 이용 현황",
                                    style = typo.titleSmall.copy(color = colors.textPrimary)
                                )
                                topCarriers.forEachIndexed { idx, (carrierId, records) ->
                                    val carrier = KoreanCarrierCatalog.findById(carrierId)
                                    val name = carrier?.shortName ?: carrierId
                                    val avgHours = DeliveryIntelligence.computeAverageDeliveryHours(state.shipments, carrierId)
                                    val ratio = (records.size.toFloat() / maxCarrierCount.toFloat()).coerceIn(0.12f, 1f)
                                    val barColor = if (idx == 0) colors.brandPrimary else colors.textMuted.copy(alpha = 0.45f)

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
                                                .height(6.dp)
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
                            }
                        }
                    }
                }

                item(key = "archive_search") {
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
                                    ToraIconButton(onClick = { query = "" }, size = 32.dp) {
                                        ToraMonoIcon(
                                            icon = SolarBoldDuotoneIcons.Clear,
                                            contentDescription = "지우기",
                                            tint = colors.textMuted,
                                            size = 18.dp
                                        )
                                    }
                                }
                            }
                        )

                        ToraSegmentedTabs(
                            tabs = listOf("전체 기록", "보관함", "배송완료"),
                            selectedIndex = scopeTab,
                            onTabSelected = { scopeTab = it }
                        )
                    }
                }
            }

            val archiveRightContent: LazyListScope.() -> Unit = {
                item(key = "archive_title") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToraSectionHeader(
                            title = "조회 내역 (${filtered.size}건)",
                            modifier = Modifier.weight(1f)
                        )
                        val activeMonth = selectedMonthKey
                        if (activeMonth != null) {
                            val monthNum = activeMonth.substringAfter('-').toIntOrNull()
                            ToraBadge(
                                text = "${monthNum ?: activeMonth}월 필터 ×",
                                backgroundColor = colors.brandSoft,
                                contentColor = colors.brandTextOnSoft,
                                onClick = { selectedMonthKey = null }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "archive_empty") {
                        EmptyDataBanner(
                            icon = ToraCustomIcons.ArchiveBox,
                            title = "표시할 배송 기록이 없습니다",
                            subtitle = "물품명이나 보낸이, 송장번호로\n이전 배송 내역을 검색할 수 있습니다"
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { shipment ->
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

            if (isDualColumn) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = summaryLeftContent
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = archiveRightContent
                    )
                }
            } else {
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
                        start = singleSidePad,
                        end = singleSidePad,
                        top = 8.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    summaryLeftContent()
                    archiveRightContent()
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
                color = color,
                fontWeight = FontWeight.Bold
            )
        )
        BasicText(
            text = label,
            style = typo.caption.copy(color = colors.textSecondary)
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
