package com.x2tora.torabox.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.ShipmentMaintenance
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.notification.LiveUpdateNotificationManager
import com.x2tora.torabox.ui.components.ConfirmActionDialog
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.components.QrCodeShareDialog
import com.x2tora.torabox.ui.components.ShipmentShareRenderer
import com.x2tora.torabox.ui.components.formatReadableWaybill
import com.x2tora.torabox.ui.components.phaseSemanticColor
import com.x2tora.torabox.ui.designsystem.IrisPullToRefresh
import com.x2tora.torabox.ui.designsystem.TimelineEventSkeleton
import com.x2tora.torabox.ui.designsystem.ToraStageRouteStepper
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraStateTransition
import com.x2tora.torabox.ui.theme.iris.ToraSubtleHairline
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.ui.theme.iris.tabular
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisListIcon
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.content.IrisTicketDivider
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.core.IrisTicketShape
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisUnderlineTextField
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset
import dev.irisui.popups.IrisBottomSheet
import dev.irisui.popups.IrisDialog
import dev.irisui.popups.IrisInputDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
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

@OptIn(ExperimentalLayoutApi::class)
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
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val colors = IrisTheme.colors
    val tc = ToraIrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    val isDarkTheme = colors.isDark
    val carrier = remember(shipment.carrierId) { KoreanCarrierCatalog.findById(shipment.carrierId) }
    val carrierShort = carrier?.shortName ?: shipment.carrierId
    val semanticColor = phaseSemanticColor(shipment.currentPhase)
    val pipeline = carrier?.stagePipeline.orEmpty()
    val haptics = rememberToraHaptics()
    val listState = rememberLazyListState()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showCustomTagDialog by remember { mutableStateOf(false) }
    var customTagDraft by remember(shipment.id) { mutableStateOf(shipment.groupTag) }
    var didNavigateBack by remember { mutableStateOf(false) }
    var selectedStageIndex by remember(shipment.id) { mutableStateOf<Int?>(null) }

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
                        val density = LocalDensity.current
                        var topSectionHeightPx by remember { mutableIntStateOf(0) }
                        val notchY = if (topSectionHeightPx > 0) {
                            topSectionHeightPx + with(density) { 10.dp.toPx() }
                        } else {
                            -1f
                        }
                        val ticketShape = remember(notchY) {
                            IrisTicketShape(
                                cornerRadius = 24.dp,
                                notchRadius = 10.dp,
                                notchCenterYPx = notchY
                            )
                        }
                        val carrierAccent = remember(carrier?.accentColorHex, shipment.colorHex, isDarkTheme) {
                            Color(carrier?.accentColorHex ?: shipment.colorHex)
                        }
                        val formattedWaybill = remember(shipment.waybillNumber) {
                            formatReadableWaybill(shipment.waybillNumber)
                        }
                        ToraHeroCard(
                            modifier = Modifier.padding(horizontal = sidePad),
                            accentColor = semanticColor,
                            shape = ticketShape,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { topSectionHeightPx = it.height }
                                    .padding(spacing.heroPadding),
                                verticalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(shapes.pill)
                                        .background(semanticColor)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(semanticColor)
                                        )
                                        IrisText(
                                            text = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label },
                                            style = typo.titleLarge,
                                            color = semanticColor
                                        )
                                    }
                                    if (shipment.estimatedDeliveryLabel.isNotBlank()) {
                                        ToraStatusPill(
                                            text = shipment.estimatedDeliveryLabel,
                                            backgroundColor = statusColors.accentSoft,
                                            contentColor = colors.accentText
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(shapes.sm)
                                            .background(carrierAccent.copy(alpha = if (isDarkTheme) 0.20f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ToraDuotoneIcon(
                                            icon = ToraBoxIconCatalog.resolveIcon(shipment.iconKey),
                                            contentDescription = null,
                                            size = 26.dp,
                                            primaryColor = carrierAccent,
                                            secondaryColor = carrierAccent,
                                            secondaryAlpha = 0.35f
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                                    ) {
                                        IrisText(
                                            text = shipment.displayTitle(carrierShort),
                                            style = typo.titleMedium,
                                            color = colors.content
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
                                            modifier = Modifier
                                                .clip(shapes.pill)
                                                .toraPressable(
                                                    onClick = {
                                                        clipboardManager.setText(AnnotatedString(shipment.waybillNumber))
                                                        onNotify("송장번호를 복사했습니다")
                                                    },
                                                    pressedScale = 0.96f,
                                                    haptic = ToraHapticKind.Confirm
                                                )
                                                .padding(vertical = 2.dp, horizontal = spacing.xxs)
                                        ) {
                                            IrisText(
                                                text = "${carrier?.nameKo ?: shipment.carrierId} · $formattedWaybill",
                                                style = typo.bodySmall.tabular(),
                                                color = colors.contentSecondary
                                            )
                                            ToraMonoIcon(
                                                icon = SolarBoldDuotoneIcons.Copy,
                                                contentDescription = "복사",
                                                tint = colors.accentText,
                                                size = 14.dp
                                            )
                                        }
                                    }
                                }

                                if (shipment.anomalyType != null || shipment.lastSyncSource.isNotBlank()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                                    ) {
                                        shipment.anomalyType?.let { anomaly ->
                                            ToraStatusPill(
                                                text = "${anomaly.badgeText} · ${anomaly.label}",
                                                backgroundColor = statusColors.error.copy(alpha = 0.14f),
                                                contentColor = statusColors.error
                                            )
                                        }
                                        if (shipment.lastSyncSource.isNotBlank()) {
                                            val diag = if (shipment.lastLatencyMs > 0L) {
                                                "${shipment.lastSyncSource} · ${shipment.lastLatencyMs}ms"
                                            } else shipment.lastSyncSource
                                            ToraStatusPill(
                                                text = diag,
                                                backgroundColor = colors.surfaceVariant,
                                                contentColor = colors.contentSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            // Perforated boarding-pass tear line aligned with the card's semicircular notches
                            IrisTicketDivider(color = ToraIrisTheme.colors.hairlineStrong)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.heroPadding,
                                        end = spacing.heroPadding,
                                        top = spacing.xs,
                                        bottom = spacing.heroPadding
                                    ),
                                verticalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                if (pipeline.isNotEmpty()) {
                                    val clampedIdx = shipment.currentCarrierStageIndex.coerceIn(0, pipeline.lastIndex)
                                    val activeStage = pipeline.getOrNull(clampedIdx)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IrisText(
                                            text = "${carrierShort} 배송 진행단계",
                                            style = typo.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.content
                                        )
                                        IrisText(
                                            text = "${clampedIdx + 1}/${pipeline.size} · ${activeStage?.description.orEmpty()}",
                                            style = typo.numericCaption,
                                            color = semanticColor
                                        )
                                    }
                                    ToraStageRouteStepper(
                                        stages = pipeline.map { it.stageName },
                                        activeIndex = clampedIdx,
                                        accentColor = semanticColor,
                                        selectedIndex = selectedStageIndex,
                                        onStageClick = { idx ->
                                            haptics.perform(ToraHapticKind.Snap)
                                            selectedStageIndex = if (selectedStageIndex == idx) null else idx
                                        }
                                    )
                                    AnimatedVisibility(
                                        visible = selectedStageIndex != null && selectedStageIndex!! in pipeline.indices,
                                        enter = ToraBoxMotion.expandEnter(),
                                        exit = ToraBoxMotion.shrinkExit()
                                    ) {
                                        val idx = selectedStageIndex ?: 0
                                        val step = pipeline.getOrNull(idx)
                                        if (step != null) {
                                            val matchedEvent = shipment.events.firstOrNull {
                                                it.carrierStageIndex == idx || it.phase == step.mappedPhase
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(shapes.sm)
                                                    .background(statusColors.accentSoft)
                                                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
                                                verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IrisText(
                                                        text = "${idx + 1}단계 · ${step.stageName}",
                                                        style = typo.numericCaption.copy(fontWeight = FontWeight.Bold),
                                                        color = colors.accentText
                                                    )
                                                    if (matchedEvent?.displayTime?.isNotBlank() == true) {
                                                        IrisText(
                                                            text = matchedEvent.displayTime,
                                                            style = typo.numericCaption.copy(fontWeight = FontWeight.Normal),
                                                            color = colors.contentSecondary
                                                        )
                                                    }
                                                }
                                                IrisText(
                                                    text = matchedEvent?.let { ev ->
                                                        listOf(ev.location, ev.description).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { step.description }
                                                    } ?: if (idx > clampedIdx) "${step.description} (진행 전)" else step.description,
                                                    style = typo.caption,
                                                    color = colors.content
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                                ) {
                                    IrisSecondaryButton(
                                        text = if (shipment.isPinned) "고정 해제" else "상단 고정",
                                        compact = true,
                                        onClick = {
                                            haptics.perform(ToraHapticKind.Tap)
                                            onTogglePin(shipment.id)
                                            onNotify(if (shipment.isPinned) "상단 고정을 해제했습니다" else "홈 상단에 고정했습니다")
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IrisSecondaryButton(
                                        text = if (shipment.isArchived) "복원" else "보관",
                                        compact = true,
                                        onClick = {
                                            haptics.perform(ToraHapticKind.Confirm)
                                            onToggleArchive(shipment.id)
                                            onNotify(if (shipment.isArchived) "활성 목록으로 복원했습니다" else "보관함으로 이동했습니다")
                                        },
                                        modifier = Modifier.weight(0.85f)
                                    )
                                    IrisPrimaryButton(
                                        text = "더보기",
                                        compact = true,
                                        onClick = {
                                            haptics.perform(ToraHapticKind.Tap)
                                            showMoreSheet = true
                                        },
                                        modifier = Modifier.weight(0.95f)
                                    )
                                }
                            }
                        }
                    }

                    val liveAnomaly = shipment.anomalyType ?: DeliveryIntelligence.detectAnomaly(shipment)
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
                        Box(modifier = Modifier.padding(horizontal = sidePad)) {
                        val timelineState = when {
                            shipment.events.isEmpty() && isRefreshing -> "loading"
                            shipment.events.isEmpty() -> "empty"
                            else -> "data"
                        }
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
                                    onAction = { onRefresh(shipment.id) }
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

                    item(key = "metadata_section") {
                        val presetAndCustomTags = remember(allShipments, shipment.groupTag) {
                            (listOf("개인", "가족", "직구", "반품") +
                                allShipments.map { it.groupTag.trim() } +
                                listOf(shipment.groupTag.trim()))
                                .filter { it.isNotEmpty() }
                                .distinct()
                        }
                        Column(
                            modifier = Modifier.padding(horizontal = sidePad),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            IrisSectionHeader("송장 정보 · 분류 태그", topPadding = spacing.sm)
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
                                                    onUpdateGroupTag(shipment.id, if (shipment.groupTag == tag) "" else tag)
                                                }
                                            )
                                        }
                                        IrisChip(
                                            text = "+ 태그 입력",
                                            selected = false,
                                            onClick = {
                                                customTagDraft = shipment.groupTag
                                                showCustomTagDialog = true
                                            }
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
                                                            onRemovePhotoUri(shipment.id, uriStr)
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
                                                        onRemovePhotoUri(shipment.id, uriStr)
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
                }
            }
        }
    }

    IrisBottomSheet(
        visible = showMoreSheet,
        onDismissRequest = { showMoreSheet = false },
        showHandle = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "배송 관리",
                style = typo.titleLarge,
                color = colors.content,
                modifier = Modifier.padding(horizontal = ToraIrisTheme.spacing.xxs)
            )
            IrisGroupedList(
                dividerStart = 56.dp,
                color = colors.surfaceElevated
            ) {
                if (LiveUpdateNotificationManager.isSupported() &&
                    !shipment.isArchived &&
                    shipment.currentPhase != StandardDeliveryPhase.DELIVERED
                ) {
                    item {
                        IrisListItem(
                            headline = if (shipment.isLiveUpdatePinned) "실시간 알림 고정 해제" else "실시간 알림 (Live Update) 고정",
                            supporting = "상태바 칩과 잠금화면 진행바로 실시간 추적",
                            leading = { IrisListIcon(SolarBoldDuotoneIcons.DeliveryTruck.vector, colors.accent) },
                            onClick = {
                                showMoreSheet = false
                                onToggleLiveUpdate(shipment.id)
                                onNotify(
                                    if (shipment.isLiveUpdatePinned) "실시간 알림 고정을 해제했습니다"
                                    else "상태바·잠금화면 Live Update로 고정했습니다"
                                )
                            }
                        )
                    }
                }
                item {
                    IrisListItem(
                        headline = "이름 · 물품명 · 메모 편집",
                        supporting = "별칭이나 보낸이 정보를 직접 수정합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Edit.vector, colors.accent) },
                        onClick = {
                            showMoreSheet = false
                            showEditDialog = true
                        }
                    )
                }
                item {
                    IrisListItem(
                        headline = "이미지 카드로 공유",
                        supporting = "경로선 포함 요약 카드를 PNG 이미지로 공유합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Share.vector, statusColors.transit) },
                        onClick = {
                            showMoreSheet = false
                            ShipmentShareRenderer.shareShipmentCardImage(context, shipment, isDarkTheme)
                                .onFailure { onNotify("이미지 카드를 생성하지 못했습니다") }
                        }
                    )
                }
                item {
                    IrisListItem(
                        headline = "QR 코드 공유",
                        supporting = "다른 기기의 토라박스 스캐너로 바로 등록합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.QrCode.vector, colors.content) },
                        onClick = {
                            showMoreSheet = false
                            showQrDialog = true
                        }
                    )
                }
                item {
                    IrisListItem(
                        headline = "부재 메시지 복사",
                        supporting = if (doorLockHint.isNotBlank()) "출입 안내 포함 문구를 복사합니다" else "문 앞 배송 요청 문구를 복사합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Copy.vector, statusColors.delivered) },
                        onClick = {
                            showMoreSheet = false
                            val msg = buildString {
                                append("안녕하세요, 택배 기사님. 부재 중이니 문 앞에 안전하게 놓아주세요. 감사합니다.")
                                if (doorLockHint.isNotBlank()) {
                                    append(" (출입 안내: ").append(doorLockHint).append(")")
                                }
                            }
                            @Suppress("DEPRECATION")
                            clipboardManager.setText(AnnotatedString(msg))
                            onNotify("부재 요청 문구를 복사했습니다")
                        }
                    )
                }
                item {
                    IrisListItem(
                        headline = if (shipment.photoUris.isEmpty()) "수령 · 영수증 사진 첨부" else "사진 추가 첨부 (현재 ${shipment.photoUris.size}장)",
                        supporting = "기기 내부 사진 URI를 안전하게 연결합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Photos.vector, statusColors.outForDelivery) },
                        onClick = {
                            showMoreSheet = false
                            photoPickerLauncher.launch(arrayOf("image/*"))
                        }
                    )
                }
                if (carrier != null) {
                    item {
                        IrisListItem(
                            headline = "택배사 공식 웹 조회 열기",
                            supporting = carrier.nameKo,
                            leading = { IrisListIcon(SolarBoldDuotoneIcons.Globe.vector, colors.accent) },
                            showChevron = true,
                            onClick = {
                                showMoreSheet = false
                                val url = KoreanCarrierCatalog.buildTrackingUrl(carrier, shipment.waybillNumber)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure {
                                    onNotify("브라우저를 열 수 없습니다")
                                }
                            }
                        )
                    }
                }
                item {
                    IrisListItem(
                        headline = "송장 삭제",
                        supporting = "배송 기록과 추적 이력을 완전히 삭제합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Delete.vector, statusColors.error) },
                        onClick = {
                            showMoreSheet = false
                            showDeleteConfirm = true
                        }
                    )
                }
            }
        }
    }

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

    IrisInputDialog(
        visible = showCustomTagDialog,
        onDismissRequest = { showCustomTagDialog = false },
        title = "사용자 정의 태그",
        message = "비워두고 적용하면 태그가 해제됩니다",
        value = customTagDraft,
        onValueChange = { customTagDraft = it },
        placeholder = "예: 회사, 선물, 중고거래",
        confirmText = "적용",
        dismissText = "취소",
        maxLength = 16,
        allowEmpty = true,
        onConfirm = { raw ->
            val cleaned = raw.trim().removePrefix("#").trim()
            onUpdateGroupTag(shipment.id, cleaned)
            showCustomTagDialog = false
            onNotify(if (cleaned.isNotBlank()) "#$cleaned 태그를 적용했습니다" else "태그를 해제했습니다")
        }
    )

    var aliasText by remember(showEditDialog, shipment.id) { mutableStateOf(shipment.customTitle) }
    var itemText by remember(showEditDialog, shipment.id) { mutableStateOf(shipment.itemName) }
    var senderText by remember(showEditDialog, shipment.id) { mutableStateOf(shipment.senderName) }
    var memoText by remember(showEditDialog, shipment.id) { mutableStateOf(shipment.memo) }

    IrisDialog(
        visible = showEditDialog,
        onDismissRequest = { showEditDialog = false },
        title = "배송 정보 편집",
        confirmText = "저장",
        dismissText = "취소",
        onConfirm = {
            onUpdateRecord(
                shipment.copy(
                    customTitle = aliasText.trim(),
                    itemName = itemText.trim(),
                    senderName = senderText.trim(),
                    memo = memoText.trim()
                )
            )
            showEditDialog = false
            onNotify("배송 정보를 수정했습니다")
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrisUnderlineTextField(
                    value = aliasText,
                    onValueChange = { aliasText = it },
                    placeholder = "사용자 별칭 (비워두면 물품명 사용)"
                )
                IrisUnderlineTextField(
                    value = itemText,
                    onValueChange = { itemText = it },
                    placeholder = "물품명"
                )
                IrisUnderlineTextField(
                    value = senderText,
                    onValueChange = { senderText = it },
                    placeholder = "보낸이"
                )
                IrisUnderlineTextField(
                    value = memoText,
                    onValueChange = { memoText = it },
                    placeholder = "메모",
                    singleLine = false
                )
            }
        }
    )
}

private val YEAR_PREFIX_REGEX = Regex("^\\d{4}\\.")

private data class RelatedWaybillLink(
    val label: String,
    val waybill: String,
    val carrierHintId: String?,
    val relationTag: String,
    val existing: ShipmentRecord?
)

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
