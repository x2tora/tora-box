package com.x2tora.torabox.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.components.phaseSemanticColor
import com.x2tora.torabox.ui.designsystem.TimelineEventSkeleton
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraStateTransition
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.navigation.IrisChip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShipmentTimelineSection(
    shipment: ShipmentRecord,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = IrisTheme.colors
    val tc = ToraIrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val isDarkTheme = colors.isDark

    val timelineState = when {
        shipment.events.isEmpty() && isRefreshing -> "loading"
        shipment.events.isEmpty() -> "empty"
        else -> "data"
    }

    Box(modifier = modifier) {
        ToraStateTransition(
            targetState = timelineState,
            label = "detailTimelineTransition"
        ) { mode ->
            when (mode) {
                "loading" -> ToraSurfaceCard(contentPadding = PaddingValues(spacing.md)) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        TimelineEventSkeleton()
                        TimelineEventSkeleton()
                        TimelineEventSkeleton()
                    }
                }
                "empty" -> EmptyDataBanner(
                    icon = SolarBoldDuotoneIcons.DeliveryTruck,
                    title = "아직 등록된 이동 이력이 없습니다",
                    subtitle = "아래로 당기거나 새로고침 버튼을 눌러\n최신 배송 단계를 불러오세요",
                    actionLabel = if (isRefreshing) "조회 중..." else "지금 배송 조회하기",
                    onAction = onRefresh
                )
                else -> ToraSurfaceCard(contentPadding = PaddingValues(spacing.md)) {
                    Column {
                        shipment.events.forEachIndexed { idx, event ->
                            val isLatest = idx == 0
                            val isLast = idx == shipment.events.lastIndex
                            val evColor = phaseSemanticColor(event.phase)
                            val timeParts = event.displayTime.trim().split(" ", limit = 2)
                            val datePart = timeParts.getOrNull(0).orEmpty().replace(YEAR_PREFIX_REGEX, "")
                            val clockPart = timeParts.getOrNull(1).orEmpty()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier
                                        .width(52.dp)
                                        .padding(top = 2.dp)
                                ) {
                                    if (datePart.isNotBlank()) {
                                        IrisText(
                                            text = datePart,
                                            style = if (isLatest) typo.numericCaption else typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                                            color = if (isLatest) colors.content else colors.contentSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    if (clockPart.isNotBlank()) {
                                        IrisText(
                                            text = clockPart,
                                            style = typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                                            color = colors.contentTertiary,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(16.dp)
                                        .fillMaxHeight()
                                ) {
                                    Spacer(modifier = Modifier.height(spacing.xxs))
                                    Box(
                                        modifier = Modifier
                                            .size(if (isLatest) 13.dp else 9.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isLatest) {
                                                    if (isDarkTheme) tc.surfaceElevated else tc.surfaceBase
                                                } else evColor.copy(alpha = 0.85f)
                                            )
                                            .then(
                                                if (isLatest) Modifier.border(3.dp, evColor, CircleShape)
                                                else Modifier
                                            )
                                    )
                                    if (!isLast) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .weight(1f)
                                                .padding(top = spacing.xxs)
                                                .background(colors.trackEmpty)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = if (isLast) 0.dp else spacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ToraStatusPill(
                                            text = event.statusName.ifBlank { event.phase.label },
                                            backgroundColor = if (isLatest) evColor.copy(alpha = 0.14f) else colors.surfaceVariant,
                                            contentColor = if (isLatest) evColor else colors.contentSecondary
                                        )
                                        if (event.location.isNotBlank()) {
                                            IrisText(
                                                text = event.location,
                                                style = typo.body.copy(
                                                    fontWeight = if (isLatest) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = colors.content,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (event.description.isNotBlank() && event.description != event.statusName) {
                                        IrisText(
                                            text = event.description,
                                            style = typo.bodySmall,
                                            color = colors.contentSecondary
                                        )
                                    }

                                    val contacts = listOfNotNull(
                                        event.branchPhone.takeIf { it.isNotBlank() }?.let { "지점 $it" to it },
                                        event.driverPhone.takeIf { it.isNotBlank() }?.let {
                                            val label = if (event.driverName.isNotBlank()) "${event.driverName} 기사님 $it" else "기사님 $it"
                                            label to it
                                        }
                                    )
                                    if (contacts.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                            contacts.forEach { (label, tel) ->
                                                ToraStatusPill(
                                                    text = label,
                                                    backgroundColor = statusColors.accentSoft,
                                                    contentColor = colors.accentText,
                                                    leadingToraIcon = SolarBoldDuotoneIcons.Phone,
                                                    onClick = {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$tel")))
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShipmentMetadataSection(
    shipment: ShipmentRecord,
    allShipments: List<ShipmentRecord>,
    onUpdateGroupTag: (String) -> Unit,
    onOpenCustomTagDialog: () -> Unit,
    onRemovePhotoUri: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberToraHaptics()
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val isDarkTheme = colors.isDark

    val presetAndCustomTags = remember(allShipments, shipment.groupTag) {
        (listOf("개인", "가족", "직구", "반품") +
            allShipments.map { it.groupTag.trim() } +
            listOf(shipment.groupTag.trim()))
            .filter { it.isNotEmpty() }
            .distinct()
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        IrisSectionHeader("송장 정보 · 분류 태그", topPadding = spacing.sm, horizontalPadding = 16.dp)
        ToraSurfaceCard(contentPadding = PaddingValues(spacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    presetAndCustomTags.forEach { tag ->
                        IrisChip(
                            text = "#$tag",
                            selected = shipment.groupTag == tag,
                            onClick = {
                                haptics.perform(ToraHapticKind.Tap)
                                onUpdateGroupTag(if (shipment.groupTag == tag) "" else tag)
                            }
                        )
                    }
                    IrisChip(
                        text = "+ 태그 입력",
                        selected = false,
                        onClick = onOpenCustomTagDialog
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shapes.nestedCard16)
                        .background(colors.surfaceVariant.copy(alpha = if (isDarkTheme) 0.42f else 0.48f))
                        .padding(horizontal = spacing.sm, vertical = spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    MetadataRow("물품명", shipment.itemName.ifBlank { "정보 없음" })
                    if (shipment.itemQuantity.isNotBlank()) {
                        MetadataRow("수량", shipment.itemQuantity)
                    }
                    MetadataRow("보낸이", shipment.senderName.ifBlank { "정보 없음" })
                    if (shipment.senderPhone.isNotBlank()) {
                        MetadataRow("보낸이 연락처", shipment.senderPhone)
                    }
                    if (shipment.senderAddress.isNotBlank()) {
                        MetadataRow("보낸곳", shipment.senderAddress)
                    }
                    MetadataRow("받는이", shipment.recipientName.ifBlank { "정보 없음" })
                    if (shipment.recipientAddress.isNotBlank()) {
                        MetadataRow("받는곳", shipment.recipientAddress)
                    }
                    if (shipment.accepterName.isNotBlank()) {
                        MetadataRow("인수자·수령", shipment.accepterName)
                    }
                    if (shipment.serviceType.isNotBlank()) {
                        MetadataRow("서비스 구분", shipment.serviceType)
                    }
                    if (shipment.originWaybill.isNotBlank()) {
                        MetadataRow("원운송장", shipment.originWaybill)
                    }
                    if (shipment.returnWaybill.isNotBlank()) {
                        MetadataRow("반품운송장", shipment.returnWaybill)
                    }
                    if (shipment.memo.isNotBlank()) {
                        MetadataRow("내 메모", shipment.memo)
                    }
                    if (shipment.lastUpdatedEpochMs > 0L) {
                        val syncTime = remember(shipment.lastUpdatedEpochMs) {
                            SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA)
                                .format(Date(shipment.lastUpdatedEpochMs))
                        }
                        val sourceText = listOf(shipment.lastSyncSource, syncTime)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        MetadataRow("최근 동기화", sourceText)
                    }
                }
                if (shipment.photoUris.isNotEmpty()) {
                    IrisText(
                        text = "첨부 사진 (${shipment.photoUris.size})",
                        style = typo.numericCaption,
                        color = colors.contentSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        shipment.photoUris.forEachIndexed { idx, uriStr ->
                            ToraStatusPill(
                                text = "사진 ${idx + 1} 보기",
                                backgroundColor = colors.surfaceVariant,
                                contentColor = colors.content,
                                onClick = {
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(Uri.parse(uriStr), "image/*")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                        )
                                    } catch (_: SecurityException) {
                                        onNotify("사진 접근 권한이 만료되어 목록에서 제거했습니다")
                                        onRemovePhotoUri(uriStr)
                                    } catch (_: ActivityNotFoundException) {
                                        onNotify("사진을 열 수 있는 앱이 없습니다")
                                    } catch (_: Exception) {
                                        onNotify("사진을 열지 못했습니다")
                                    }
                                }
                            )
                            ToraStatusPill(
                                text = "제거",
                                backgroundColor = statusColors.error.copy(alpha = 0.14f),
                                contentColor = statusColors.error,
                                onClick = {
                                    onRemovePhotoUri(uriStr)
                                    onNotify("첨부 사진을 제거했습니다")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private val YEAR_PREFIX_REGEX = Regex("^\\d{4}\\.")

@Composable
private fun MetadataRow(label: String, value: String) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        IrisText(
            text = label,
            style = typo.bodySmall,
            color = colors.contentSecondary,
            modifier = Modifier.width(92.dp)
        )
        IrisText(
            text = value,
            style = typo.numericBody,
            color = colors.content,
            modifier = Modifier.weight(1f)
        )
    }
}
