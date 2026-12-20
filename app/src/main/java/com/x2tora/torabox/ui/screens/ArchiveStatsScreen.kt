package com.x2tora.torabox.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.components.SelectionActionBar
import com.x2tora.torabox.ui.components.ShipmentSummaryCard
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraPullToRefresh
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraSegmentedTabs
import com.x2tora.torabox.ui.designsystem.ToraTextField
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled

@Composable
fun ArchiveStatsScreen(
    state: ToraBoxDataState,
    refreshingIds: Set<String>,
    onOpenShipmentDetail: (String) -> Unit,
    onRefreshShipment: (String) -> Unit,
    onRefreshAllActive: () -> Unit = {},
    isSelectionMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onEnterSelectionMode: (String) -> Unit = {},
    onToggleSelect: (String) -> Unit = {},
    onSelectAll: (List<String>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onRestoreSelected: () -> Unit = {},
    onRequestDeleteSelected: () -> Unit = {}
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    var query by remember { mutableStateOf("") }
    var scopeTab by remember { mutableIntStateOf(0) } // 0=전체, 1=보관함, 2=배송완료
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

    val filtered = remember(allShipments, query, scopeTab) {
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
                            BasicText(
                                text = "누적 배송 요약",
                                style = typo.titleSmall.copy(color = colors.textPrimary)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatBox("전체 송장", "${totalCount}건", colors.brandPrimary, Modifier.weight(1f))
                                StatBox("배송 완료", "${deliveredCount}건", colors.statusDelivered, Modifier.weight(1f))
                                StatBox("보관함", "${archivedCount}건", colors.textSecondary, Modifier.weight(1f))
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
                                                    "${records.size}건 · 평균 ${avgHours.toInt()}시간"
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
                if (isSelectionMode) {
                    item(key = "archive_selection_bar") {
                        val visibleIds = remember(filtered) { filtered.map { it.id } }
                        val allSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }
                        SelectionActionBar(
                            selectedCount = selectedIds.size,
                            allSelected = allSelected,
                            archiveLabel = if (scopeTab == 1) "활성 복원" else "보관",
                            onToggleSelectAll = {
                                if (allSelected) onSelectAll(emptyList()) else onSelectAll(visibleIds)
                            },
                            onArchiveSelected = onRestoreSelected,
                            onDeleteSelected = onRequestDeleteSelected,
                            onExitSelection = onClearSelection
                        )
                    }
                }

                item(key = "archive_title") {
                    ToraSectionHeader(title = "조회 내역 (${filtered.size}건)")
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
                    modifier = Modifier.fillMaxSize(),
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
}

@Composable
private fun StatBox(
    label: String,
    value: String,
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
        BasicText(
            text = value,
            style = typo.titleMedium.copy(
                color = color,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
        BasicText(
            text = label,
            style = typo.caption.copy(color = colors.textSecondary)
        )
    }
}
