package com.x2tora.torabox.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.ShipmentMaintenance
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.ui.components.ConfirmActionDialog
import com.x2tora.torabox.ui.components.QrCodeShareDialog
import com.x2tora.torabox.ui.components.ShipmentShareRenderer
import com.x2tora.torabox.ui.components.formatReadableWaybill
import com.x2tora.torabox.ui.components.phaseSemanticColor
import com.x2tora.torabox.ui.designsystem.IrisPullToRefresh
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSubtleHairline
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset
import kotlinx.coroutines.launch

@Composable
fun ShipmentDetailScreen(
    shipment: ShipmentRecord?,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefresh: (String) -> Unit,
    onUpdateRecord: (ShipmentRecord) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDelete: (String) -> Unit,
    onNotify: (String) -> Unit,
    doorLockHint: String = "",
    onUpdateGroupTag: (String, String) -> Unit = { _, _ -> },
    onAddPhotoUri: (String, String) -> Unit = { _, _ -> },
    onRemovePhotoUri: (String, String) -> Unit = { _, _ -> },
    onToggleLiveUpdate: (String) -> Unit = {},
    allShipments: List<ShipmentRecord> = emptyList(),
    onOpenLinkedShipment: (String) -> Unit = {},
    onLinkAndTrackWaybill: (waybill: String, carrierId: String?, relationTag: String) -> Unit = { _, _, _ -> }
) {
    var lastShipment by remember { mutableStateOf(shipment) }
    if (shipment != null) {
        lastShipment = shipment
    }
    val displayShipment = shipment ?: lastShipment
    if (displayShipment == null) {
        var poppedMissing by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!poppedMissing) {
                poppedMissing = true
                onBack()
            }
        }
        return
    }
    ShipmentDetailContent(
        shipment = displayShipment,
        isRefreshing = isRefreshing,
        onBack = onBack,
        onRefresh = onRefresh,
        onUpdateRecord = onUpdateRecord,
        onTogglePin = onTogglePin,
        onToggleArchive = onToggleArchive,
        onDelete = onDelete,
        onNotify = onNotify,
        doorLockHint = doorLockHint,
        onUpdateGroupTag = onUpdateGroupTag,
        onAddPhotoUri = onAddPhotoUri,
        onRemovePhotoUri = onRemovePhotoUri,
        onToggleLiveUpdate = onToggleLiveUpdate,
        allShipments = allShipments,
        onOpenLinkedShipment = onOpenLinkedShipment,
        onLinkAndTrackWaybill = onLinkAndTrackWaybill
    )
}

@Composable
private fun ShipmentDetailContent(
    shipment: ShipmentRecord,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefresh: (String) -> Unit,
    onUpdateRecord: (ShipmentRecord) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDelete: (String) -> Unit,
    onNotify: (String) -> Unit,
    doorLockHint: String,
    onUpdateGroupTag: (String, String) -> Unit,
    onAddPhotoUri: (String, String) -> Unit,
    onRemovePhotoUri: (String, String) -> Unit,
    onToggleLiveUpdate: (String) -> Unit,
    allShipments: List<ShipmentRecord>,
    onOpenLinkedShipment: (String) -> Unit,
    onLinkAndTrackWaybill: (waybill: String, carrierId: String?, relationTag: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val isDarkTheme = colors.isDark
    val carrier = remember(shipment.carrierId) { KoreanCarrierCatalog.findById(shipment.carrierId) }
    val carrierShort = carrier?.shortName ?: shipment.carrierId
    val semanticColor = phaseSemanticColor(shipment.currentPhase)
    val haptics = rememberToraHaptics()
    val listState = rememberLazyListState()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showCustomTagDialog by remember { mutableStateOf(false) }
    var didNavigateBack by remember { mutableStateOf(false) }
    var selectedStageIndex by remember(shipment.id) { mutableStateOf<Int?>(null) }

    val liveAnomaly = remember(
        shipment.id,
        shipment.anomalyType,
        shipment.currentPhase,
        shipment.currentStatusLabel,
        shipment.lastUpdatedEpochMs,
        shipment.events
    ) {
        shipment.anomalyType ?: DeliveryIntelligence.detectAnomaly(shipment)
    }

    val relatedEntries = remember(shipment, allShipments) {
        val list = mutableListOf<RelatedWaybillLink>()
        val seen = hashSetOf(WaybillDetector.normalizeWaybill(shipment.waybillNumber))
        fun addEntry(label: String, wb: String, cId: String?, tag: String, linkedIdHint: String? = null) {
            val clean = WaybillDetector.normalizeWaybill(wb)
            if (clean.length < 6 || !seen.add(clean)) return
            val found = ShipmentMaintenance.findLinkedShipment(clean, allShipments, shipment.id, linkedIdHint)
            list += RelatedWaybillLink(label, clean, cId?.ifBlank { null }, tag, found)
        }
        if (shipment.linkedDomesticWaybill.isNotBlank()) {
            addEntry(
                label = "국내 인계 송장",
                wb = shipment.linkedDomesticWaybill,
                cId = shipment.linkedDomesticCarrierId,
                tag = "직구",
                linkedIdHint = shipment.linkedWaybillId
            )
        }
        if (shipment.returnWaybill.isNotBlank()) {
            addEntry("반품 운송장", shipment.returnWaybill, shipment.carrierId, "반품")
        }
        if (shipment.originWaybill.isNotBlank()) {
            addEntry("원운송장", shipment.originWaybill, shipment.carrierId, "")
        }
        if (!shipment.linkedWaybillId.isNullOrBlank()) {
            val linked = allShipments.firstOrNull { it.id == shipment.linkedWaybillId && it.id != shipment.id }
            if (linked != null) {
                val clean = WaybillDetector.normalizeWaybill(linked.waybillNumber)
                if (seen.add(clean)) {
                    list += RelatedWaybillLink("연결된 송장", clean, linked.carrierId, linked.groupTag, linked)
                }
            }
        }
        list.toList()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onAddPhotoUri(shipment.id, uri.toString())
            onNotify("수령·영수증 사진을 첨부했습니다")
        }
    }
    val safeBack: () -> Unit = {
        if (!didNavigateBack) {
            didNavigateBack = true
            onBack()
        }
    }

    val formattedWaybillSubtitle = remember(shipment.waybillNumber) {
        formatReadableWaybill(shipment.waybillNumber)
    }

    IrisLargeTitleScaffold(
        title = "배송 상세",
        subtitle = "$carrierShort · $formattedWaybillSubtitle",
        scrollOffset = listState.titleScrollOffset(),
        navigationIcon = { IrisBackButton(safeBack) },
        actions = {
            IrisIconButton(
                icon = SolarBoldDuotoneIcons.Refresh.vector,
                onClick = { onRefresh(shipment.id) },
                contentDescription = "배송 새로고침",
                style = IconButtonStyle.Glass,
                tint = if (isRefreshing) colors.accent else Color.Unspecified
            )
            IrisIconButton(
                icon = SolarBoldDuotoneIcons.Edit.vector,
                onClick = { showEditDialog = true },
                contentDescription = "편집",
                style = IconButtonStyle.Glass
            )
        }
    ) { padding ->
        IrisPullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = {
                haptics.perform(ToraHapticKind.Snap)
                onRefresh(shipment.id)
            },
            indicatorTopOffset = padding.calculateTopPadding(),
            refreshingText = "배송 정보 조회 중...",
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val sidePad = ((maxWidth - 620.dp) / 2f).coerceAtLeast(spacing.screenHorizontal)

                LazyColumn(
                    state = listState,
                    flingBehavior = rememberIrisFlingBehavior(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding(),
                        bottom = padding.calculateBottomPadding() + spacing.xxl + spacing.xxs
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
                ) {
                    item(key = "large_title") {
                        LargeTitle(
                            modifier = Modifier.padding(horizontal = (sidePad - spacing.screenHorizontal).coerceAtLeast(0.dp))
                        )
                    }

                    item(key = "hero_detail") {
                        ShipmentTicketCard(
                            shipment = shipment,
                            carrier = carrier,
                            carrierShort = carrierShort,
                            semanticColor = semanticColor,
                            selectedStageIndex = selectedStageIndex,
                            onSelectStageIndex = { selectedStageIndex = it },
                            onTogglePin = { onTogglePin(shipment.id) },
                            onToggleArchive = { onToggleArchive(shipment.id) },
                            onOpenMoreSheet = { showMoreSheet = true },
                            onNotify = onNotify,
                            modifier = Modifier.padding(horizontal = sidePad)
                        )
                    }

                    if (liveAnomaly != null) {
                        item(key = "anomaly_alert_card") {
                            val hasPhone = !carrier?.phone.isNullOrBlank()
                            val hasWebUrl = !carrier?.trackingUrlTemplate.isNullOrBlank()
                            ToraHeroCard(
                                modifier = Modifier.padding(horizontal = sidePad),
                                accentColor = statusColors.error,
                                shape = shapes.lg,
                                contentPadding = PaddingValues(spacing.md)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(shapes.nestedCard16)
                                                .background(statusColors.error.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ToraMonoIcon(
                                                icon = SolarBoldDuotoneIcons.Warning,
                                                contentDescription = null,
                                                tint = statusColors.error,
                                                size = 20.dp
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            IrisText(
                                                text = liveAnomaly.badgeText,
                                                style = typo.captionStrong.copy(fontWeight = FontWeight.Bold),
                                                color = statusColors.error
                                            )
                                            IrisText(
                                                text = "${liveAnomaly.label} 상태가 감지되었습니다. 택배사 확인이 필요할 수 있습니다.",
                                                style = typo.caption,
                                                color = colors.contentSecondary
                                            )
                                        }
                                    }
                                    if (hasPhone || hasWebUrl) {
                                        IrisSecondaryButton(
                                            text = if (hasPhone) "고객센터 전화 (${carrier.phone})" else "웹 조회 열기",
                                            onClick = {
                                                runCatching {
                                                    if (hasPhone) {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${carrier.phone}"))
                                                        )
                                                    } else {
                                                        val url = carrier.trackingUrlTemplate.replace("{waybill}", shipment.waybillNumber)
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                    }
                                                }.onFailure {
                                                    onNotify("연결할 수 있는 앱이 없습니다")
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (shipment.lastSyncError.isNotBlank()) {
                        item(key = "sync_error_diagnostic_card") {
                            ToraHeroCard(
                                modifier = Modifier.padding(horizontal = sidePad),
                                accentColor = statusColors.outForDelivery,
                                shape = shapes.lg,
                                contentPadding = PaddingValues(spacing.md)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(shapes.nestedCard16)
                                                .background(statusColors.outForDelivery.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ToraMonoIcon(
                                                icon = SolarBoldDuotoneIcons.Info,
                                                contentDescription = null,
                                                tint = statusColors.outForDelivery,
                                                size = 20.dp
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            IrisText(
                                                text = "최근 조회 안내",
                                                style = typo.captionStrong.copy(fontWeight = FontWeight.Bold),
                                                color = statusColors.outForDelivery
                                            )
                                            IrisText(
                                                text = shipment.lastSyncError,
                                                style = typo.caption,
                                                color = colors.contentSecondary
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                                    ) {
                                        IrisSecondaryButton(
                                            text = if (isRefreshing) "조회 중..." else "다시 조회",
                                            compact = true,
                                            enabled = !isRefreshing,
                                            onClick = { onRefresh(shipment.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (carrier != null) {
                                            IrisPrimaryButton(
                                                text = "공식 웹 조회",
                                                compact = true,
                                                onClick = {
                                                    val url = KoreanCarrierCatalog.buildTrackingUrl(carrier, shipment.waybillNumber)
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                    }.onFailure {
                                                        onNotify("브라우저를 열 수 없습니다")
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (relatedEntries.isNotEmpty()) {
                        item(key = "linked_waybills_card") {
                            Column(modifier = Modifier.padding(horizontal = sidePad)) {
                                IrisSectionHeader("연계 송장", topPadding = spacing.sm)
                                ToraSurfaceCard(contentPadding = PaddingValues(spacing.md)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                        relatedEntries.forEachIndexed { idx, entry ->
                                            if (idx > 0) ToraSubtleHairline()
                                            val targetCarrier = entry.existing?.carrierId
                                                ?.let { KoreanCarrierCatalog.findById(it)?.shortName }
                                                ?: entry.carrierHintId?.let { KoreanCarrierCatalog.findById(it)?.shortName }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    IrisText(
                                                        text = listOfNotNull(entry.label, targetCarrier).joinToString(" · "),
                                                        style = typo.captionStrong,
                                                        color = colors.accentText
                                                    )
                                                    IrisText(
                                                        text = entry.existing?.let { ex ->
                                                            "${ex.waybillNumber} (${ex.currentStatusLabel.ifBlank { ex.currentPhase.label }})"
                                                        } ?: entry.waybill,
                                                        style = typo.numericBody,
                                                        color = colors.content
                                                    )
                                                }
                                                ToraStatusPill(
                                                    text = if (entry.existing != null) "바로 이동" else "조회·연결",
                                                    backgroundColor = if (entry.existing != null) statusColors.accentSoft else colors.accent,
                                                    contentColor = if (entry.existing != null) colors.accentText else colors.onAccent,
                                                    onClick = {
                                                        val existing = entry.existing
                                                        if (existing != null) {
                                                            onOpenLinkedShipment(existing.id)
                                                        } else {
                                                            onLinkAndTrackWaybill(entry.waybill, entry.carrierHintId, entry.relationTag)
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

                    item(key = "timeline_header") {
                        IrisSectionHeader(
                            "배송 이동 이력 (${shipment.events.size}건)",
                            topPadding = spacing.sm,
                            modifier = Modifier.padding(horizontal = (sidePad - spacing.md).coerceAtLeast(0.dp))
                        )
                    }

                    item(key = "timeline_body") {
                        ShipmentTimelineSection(
                            shipment = shipment,
                            isRefreshing = isRefreshing,
                            onRefresh = { onRefresh(shipment.id) },
                            modifier = Modifier.padding(horizontal = sidePad)
                        )
                    }

                    item(key = "metadata_section") {
                        ShipmentMetadataSection(
                            shipment = shipment,
                            allShipments = allShipments,
                            onUpdateGroupTag = { tag -> onUpdateGroupTag(shipment.id, tag) },
                            onOpenCustomTagDialog = { showCustomTagDialog = true },
                            onRemovePhotoUri = { uriStr -> onRemovePhotoUri(shipment.id, uriStr) },
                            onNotify = onNotify,
                            modifier = Modifier.padding(horizontal = sidePad)
                        )
                    }
                }
            }
        }
    }

    ShipmentDetailMoreSheet(
        visible = showMoreSheet,
        shipment = shipment,
        carrier = carrier,
        doorLockHint = doorLockHint,
        onDismiss = { showMoreSheet = false },
        onToggleLiveUpdate = { onToggleLiveUpdate(shipment.id) },
        onOpenEditDialog = { showEditDialog = true },
        onShareImage = {
            scope.launch {
                ShipmentShareRenderer.shareShipmentCardImageAsync(context, shipment, isDarkTheme)
                    .onFailure { onNotify("이미지 카드를 생성하지 못했습니다") }
            }
        },
        onOpenQrDialog = { showQrDialog = true },
        onLaunchPhotoPicker = { photoPickerLauncher.launch(arrayOf("image/*")) },
        onRequestDelete = { showDeleteConfirm = true },
        onNotify = onNotify
    )

    QrCodeShareDialog(
        shipment = if (showQrDialog) shipment else null,
        onDismiss = { showQrDialog = false },
        onCopied = { onNotify("송장번호를 복사했습니다") }
    )

    ConfirmActionDialog(
        show = showDeleteConfirm,
        title = "송장 삭제",
        summary = "'${shipment.displayTitle(carrierShort)}' (${shipment.waybillNumber}) 기록을 삭제할까요?",
        confirmText = "삭제",
        isDestructive = true,
        onDismiss = { showDeleteConfirm = false },
        onConfirm = {
            onDelete(shipment.id)
            safeBack()
        }
    )

    ShipmentCustomTagDialog(
        visible = showCustomTagDialog,
        initialTag = shipment.groupTag,
        onDismiss = { showCustomTagDialog = false },
        onConfirm = { cleaned ->
            onUpdateGroupTag(shipment.id, cleaned)
            showCustomTagDialog = false
            onNotify(if (cleaned.isNotBlank()) "#$cleaned 태그를 적용했습니다" else "태그를 해제했습니다")
        }
    )

    ShipmentEditDialog(
        visible = showEditDialog,
        shipment = shipment,
        onDismiss = { showEditDialog = false },
        onSave = { updated ->
            onUpdateRecord(updated)
            showEditDialog = false
            onNotify("배송 정보를 수정했습니다")
        }
    )
}
