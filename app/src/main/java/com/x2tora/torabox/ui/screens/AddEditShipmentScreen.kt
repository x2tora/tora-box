package com.x2tora.torabox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.CarrierCategory
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.TrackingEvent
import com.x2tora.torabox.model.TrackingResult
import com.x2tora.torabox.ui.components.ConfirmActionDialog
import com.x2tora.torabox.ui.components.ToraIconPickerSheet
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraBoxMotion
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
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisSearchBar
import dev.irisui.inputs.IrisTextField
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset
import dev.irisui.popups.IrisBottomSheet
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AddEditShipmentScreen(
    prefillWaybill: String?,
    prefillCarrierId: String?,
    prefillItemName: String? = null,
    prefillSenderName: String? = null,
    scannedWaybill: String? = null,
    onConsumeScannedWaybill: () -> Unit = {},
    onOpenScanner: (() -> Unit)? = null,
    isProbing: Boolean,
    onProbePreview: (waybill: String, carrierId: String?, onResult: (Result<TrackingResult>) -> Unit) -> Unit,
    onSave: (ShipmentRecord) -> Unit,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    existingShipments: List<ShipmentRecord> = emptyList(),
    onOpenExistingDetail: (String) -> Unit = {}
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val haptics = rememberToraHaptics()
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing

    var showAdvancedFields by remember { mutableStateOf(!prefillSenderName.isNullOrBlank()) }
    var waybillInput by remember { mutableStateOf(prefillWaybill.orEmpty()) }
    var selectedCarrierId by remember { mutableStateOf(prefillCarrierId) }
    var customTitle by remember { mutableStateOf("") }
    var itemName by remember { mutableStateOf(prefillItemName.orEmpty()) }
    var itemQuantity by remember { mutableStateOf("") }
    var senderName by remember { mutableStateOf(prefillSenderName.orEmpty()) }

    LaunchedEffect(scannedWaybill) {
        if (!scannedWaybill.isNullOrBlank()) {
            waybillInput = scannedWaybill
            onConsumeScannedWaybill()
        }
    }
    var senderPhone by remember { mutableStateOf("") }
    var senderAddress by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("") }
    var recipientAddress by remember { mutableStateOf("") }
    var accepterName by remember { mutableStateOf("") }
    var serviceType by remember { mutableStateOf("") }
    var memo by remember { mutableStateOf("") }
    var iconKey by remember {
        mutableStateOf(prefillCarrierId?.let { KoreanCarrierCatalog.findById(it)?.iconKey } ?: "box")
    }
    var colorHex by remember {
        mutableLongStateOf(prefillCarrierId?.let { KoreanCarrierCatalog.findById(it)?.accentColorHex } ?: 0xFF6038FF)
    }
    var previewEvents by remember { mutableStateOf<List<TrackingEvent>>(emptyList()) }
    var previewStatusLabel by remember { mutableStateOf("조회 대기") }
    var previewPhase by remember { mutableStateOf(StandardDeliveryPhase.PREPARING) }
    var previewStageIndex by remember { mutableStateOf(0) }
    var previewSyncSource by remember { mutableStateOf("") }

    var showCarrierPicker by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val parsed = remember(waybillInput) { WaybillDetector.parseNotificationText(waybillInput) }
    val normalizedWaybill = parsed.waybillNumber.ifBlank { WaybillDetector.normalizeWaybill(waybillInput) }
    val duplicateShipment = remember(normalizedWaybill, existingShipments) {
        if (normalizedWaybill.length >= 6) {
            existingShipments.firstOrNull {
                WaybillDetector.normalizeWaybill(it.waybillNumber) == normalizedWaybill
            }
        } else null
    }
    val recommendations = remember(normalizedWaybill, parsed.carrierHintId) {
        if (normalizedWaybill.length >= 6) {
            WaybillDetector.recommendCarriers(normalizedWaybill, parsed.carrierHintId)
        } else emptyList()
    }
    val chosenCarrier = remember(selectedCarrierId, recommendations) {
        selectedCarrierId?.let { KoreanCarrierCatalog.findById(it) }
            ?: recommendations.firstOrNull()?.carrier
    }
    val isDirty = waybillInput.isNotBlank() || itemName.isNotBlank() || senderName.isNotBlank() || customTitle.isNotBlank()

    BackHandler {
        if (isDirty) showDiscardConfirm = true else onBack()
    }

    fun applyPreviewResult(tr: TrackingResult) {
        selectedCarrierId = tr.carrierId
        KoreanCarrierCatalog.findById(tr.carrierId)?.let { c ->
            iconKey = c.iconKey
            colorHex = c.accentColorHex
        }
        if (tr.itemName.isNotBlank()) itemName = tr.itemName
        if (tr.itemQuantity.isNotBlank()) itemQuantity = tr.itemQuantity
        if (tr.senderName.isNotBlank()) senderName = tr.senderName
        if (tr.senderPhone.isNotBlank()) senderPhone = tr.senderPhone
        if (tr.senderAddress.isNotBlank()) senderAddress = tr.senderAddress
        if (tr.recipientName.isNotBlank()) recipientName = tr.recipientName
        if (tr.recipientPhone.isNotBlank()) recipientPhone = tr.recipientPhone
        if (tr.recipientAddress.isNotBlank()) recipientAddress = tr.recipientAddress
        if (tr.accepterName.isNotBlank()) accepterName = tr.accepterName
        if (tr.serviceType.isNotBlank()) serviceType = tr.serviceType
        previewEvents = tr.events
        previewStatusLabel = tr.currentStatusLabel.ifBlank { tr.currentPhase.label }
        previewPhase = tr.currentPhase
        previewStageIndex = tr.currentCarrierStageIndex
        previewSyncSource = tr.syncSource
    }

    fun saveAction() {
        focusManager.clearFocus()
        if (normalizedWaybill.length < 6) {
            haptics.perform(ToraHapticKind.Reject)
            scope.launch { listState.animateScrollToItem(0) }
            onNotify("유효한 운송장 번호를 입력해 주세요")
            return
        }
        val finalCarrier = chosenCarrier
        if (finalCarrier == null) {
            haptics.perform(ToraHapticKind.Reject)
            scope.launch { listState.animateScrollToItem(0) }
            onNotify("택배사를 선택해 주세요")
            return
        }
        haptics.perform(ToraHapticKind.Confirm)
        onSave(
            ShipmentRecord(
                id = UUID.randomUUID().toString(),
                waybillNumber = normalizedWaybill,
                carrierId = finalCarrier.id,
                customTitle = customTitle.trim(),
                itemName = itemName.trim().ifBlank { parsed.itemNameHint },
                itemQuantity = itemQuantity.trim(),
                senderName = senderName.trim().ifBlank { parsed.senderNameHint },
                senderPhone = senderPhone.trim(),
                senderAddress = senderAddress.trim(),
                recipientName = recipientName.trim(),
                recipientPhone = recipientPhone.trim(),
                recipientAddress = recipientAddress.trim(),
                accepterName = accepterName.trim(),
                serviceType = serviceType.trim(),
                currentStatusLabel = previewStatusLabel,
                currentPhase = previewPhase,
                currentCarrierStageIndex = previewStageIndex,
                events = previewEvents,
                iconKey = iconKey,
                colorHex = colorHex,
                memo = memo.trim(),
                createdAtEpochMs = System.currentTimeMillis(),
                lastUpdatedEpochMs = if (previewEvents.isNotEmpty()) System.currentTimeMillis() else 0L,
                lastSyncSource = previewSyncSource
            )
        )
    }

    IrisLargeTitleScaffold(
        title = "새 송장 등록",
        subtitle = "송장번호 입력 · 문자 붙여넣기 · 스캔",
        scrollOffset = listState.titleScrollOffset(),
        navigationIcon = { IrisBackButton(onClick = { if (isDirty) showDiscardConfirm = true else onBack() }) },
        actions = {
            IrisIconButton(
                icon = SolarBoldDuotoneIcons.Check.vector,
                onClick = ::saveAction,
                contentDescription = "저장",
                style = IconButtonStyle.Filled
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val sidePad = ((maxWidth - 620.dp) / 2f).coerceAtLeast(spacing.screenHorizontal)

                LazyColumn(
                    state = listState,
                    flingBehavior = rememberIrisFlingBehavior(),
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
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
                    item(key = "waybill_card") {
                        Column {
                            IrisSectionHeader(
                                "송장번호 및 택배사",
                                topPadding = spacing.xs,
                                modifier = Modifier.padding(horizontal = (sidePad - spacing.md).coerceAtLeast(0.dp))
                            )
                            ToraSurfaceCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sidePad),
                                contentPadding = PaddingValues(spacing.md)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IrisTextField(
                                            value = waybillInput,
                                            onValueChange = { waybillInput = it },
                                            placeholder = "송장번호 입력 또는 문자 붙여넣기",
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (onOpenScanner != null) {
                                            IrisIconButton(
                                                icon = SolarBoldDuotoneIcons.BarcodeScan.vector,
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    haptics.perform(ToraHapticKind.Tap)
                                                    onOpenScanner()
                                                },
                                                contentDescription = "바코드 스캔",
                                                style = IconButtonStyle.Glass,
                                                size = 48.dp
                                            )
                                        }
                                        IrisIconButton(
                                            icon = SolarBoldDuotoneIcons.Paste.vector,
                                            onClick = {
                                                haptics.perform(ToraHapticKind.Tap)
                                                val clip = clipboardManager.getText()?.text.orEmpty()
                                                if (clip.isBlank()) onNotify("클립보드가 비어 있습니다")
                                                else waybillInput = clip
                                            },
                                            contentDescription = "붙여넣기",
                                            style = IconButtonStyle.Filled,
                                            size = 48.dp
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = recommendations.isNotEmpty(),
                                        enter = ToraBoxMotion.expandEnter(),
                                        exit = ToraBoxMotion.shrinkExit()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                            IrisText(
                                                text = "추천 택배사 후보",
                                                style = typo.caption,
                                                color = colors.contentSecondary
                                            )
                                            IrisChipRow(contentPadding = PaddingValues(0.dp)) {
                                                items(recommendations, key = { it.carrier.id }) { rec ->
                                                    val selected = selectedCarrierId == rec.carrier.id
                                                    IrisChip(
                                                        text = "${rec.carrier.shortName} ${rec.confidencePercent}%",
                                                        selected = selected,
                                                        onClick = {
                                                            haptics.perform(ToraHapticKind.Tap)
                                                            selectedCarrierId = rec.carrier.id
                                                            iconKey = rec.carrier.iconKey
                                                            colorHex = rec.carrier.accentColorHex
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = duplicateShipment != null,
                                        enter = ToraBoxMotion.expandEnter(),
                                        exit = ToraBoxMotion.shrinkExit()
                                    ) {
                                        val dup = duplicateShipment
                                        if (dup != null) {
                                            val dupCarrier = KoreanCarrierCatalog.findById(dup.carrierId)?.shortName ?: dup.carrierId
                                            ToraHeroCard(
                                                accentColor = statusColors.outForDelivery,
                                                shape = shapes.nestedCard16,
                                                showShadow = false,
                                                contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        IrisText(
                                                            text = "이미 등록된 송장입니다",
                                                            style = typo.captionStrong.copy(fontWeight = FontWeight.Bold),
                                                            color = statusColors.outForDelivery
                                                        )
                                                        IrisText(
                                                            text = dup.displayTitle(dupCarrier),
                                                            style = typo.caption,
                                                            color = colors.contentSecondary
                                                        )
                                                    }
                                                    ToraStatusPill(
                                                        text = "상세 보기",
                                                        backgroundColor = ToraIrisTheme.colors.surfaceElevated,
                                                        contentColor = colors.accentText,
                                                        onClick = { onOpenExistingDetail(dup.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    IrisListItem(
                                        headline = "택배사 선택",
                                        supporting = chosenCarrier?.let { "${it.nameKo} (${it.category.label})" }
                                            ?: "전체 ${KoreanCarrierCatalog.allCarriers.size}개 택배사 중 선택",
                                        showChevron = true,
                                        onClick = { showCarrierPicker = true }
                                    )

                                    IrisSecondaryButton(
                                        text = if (isProbing) "송장 정보 불러오는 중..." else "송장번호로 물품명·보낸이 자동 조회",
                                        enabled = !isProbing && normalizedWaybill.length >= 6,
                                        onClick = {
                                            focusManager.clearFocus()
                                            haptics.perform(ToraHapticKind.Tap)
                                            onProbePreview(normalizedWaybill, selectedCarrierId) { res ->
                                                res.onSuccess { tr ->
                                                    applyPreviewResult(tr)
                                                    haptics.perform(ToraHapticKind.Confirm)
                                                    val cName = KoreanCarrierCatalog.findById(tr.carrierId)?.shortName ?: tr.carrierId
                                                    val extras = buildList {
                                                        if (tr.itemName.isNotBlank()) add("물품명")
                                                        if (tr.senderName.isNotBlank()) add("보낸이")
                                                        add("${tr.events.size}건 이력")
                                                    }.joinToString(", ")
                                                    onNotify("$cName 조회 완료 ($extras)")
                                                }.onFailure { err ->
                                                    haptics.perform(ToraHapticKind.Reject)
                                                    onNotify(err.message ?: "조회 결과가 없어 직접 입력 후 저장할 수 있습니다")
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    item(key = "item_meta_card") {
                        Column {
                            IrisSectionHeader(
                                "표시 이름 (선택)",
                                topPadding = spacing.sm,
                                modifier = Modifier.padding(horizontal = (sidePad - spacing.md).coerceAtLeast(0.dp))
                            )
                            ToraSurfaceCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sidePad),
                                contentPadding = PaddingValues(spacing.md)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                    IrisTextField(
                                        value = itemName,
                                        onValueChange = { itemName = it },
                                        placeholder = "물품명 (예: 무선 이어폰, 정수기 필터)"
                                    )
                                    IrisTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        placeholder = "표시 별칭 (선택)"
                                    )
                                }
                            }
                        }
                    }

                    item(key = "advanced_accordion") {
                        ToraSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sidePad),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            IrisListItem(
                                headline = "추가 상세 정보 입력 (선택)",
                                supporting = if (showAdvancedFields) "접기" else "보낸이 · 메모 · 아이콘 설정",
                                showChevron = true,
                                onClick = {
                                    haptics.perform(ToraHapticKind.Snap)
                                    showAdvancedFields = !showAdvancedFields
                                }
                            )
                            AnimatedVisibility(
                                visible = showAdvancedFields,
                                enter = ToraBoxMotion.expandEnter(),
                                exit = ToraBoxMotion.shrinkExit()
                            ) {
                                Column(
                                    modifier = Modifier.padding(start = spacing.md, end = spacing.md, bottom = spacing.md),
                                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                                ) {
                                    IrisTextField(
                                        value = senderName,
                                        onValueChange = { senderName = it },
                                        placeholder = "보낸이 / 쇼핑몰"
                                    )
                                    IrisTextField(
                                        value = memo,
                                        onValueChange = { memo = it },
                                        placeholder = "메모 (선택)",
                                        singleLine = false,
                                        minLines = 2
                                    )
                                    IrisListItem(
                                        headline = "카드 아이콘 선택",
                                        supporting = ToraBoxIconCatalog.resolveLabel(iconKey).ifBlank { "일반 택배" },
                                        leading = {
                                            ToraDuotoneIcon(
                                                icon = ToraBoxIconCatalog.resolveIcon(iconKey),
                                                contentDescription = null,
                                                size = 24.dp,
                                                primaryColor = colors.accent,
                                                secondaryColor = colors.accent
                                            )
                                        },
                                        showChevron = true,
                                        onClick = { showIconPicker = true }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "save_btn") {
                        IrisPrimaryButton(
                            text = "배송 저장하기",
                            onClick = ::saveAction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sidePad)
                        )
                    }
                }
            }

            if (showCarrierPicker) {
                CarrierPickerSheet(
                    selectedCarrierId = selectedCarrierId,
                    onDismiss = { showCarrierPicker = false },
                    onSelect = { c ->
                        selectedCarrierId = c.id
                        iconKey = c.iconKey
                        colorHex = c.accentColorHex
                        showCarrierPicker = false
                    }
                )
            }

            ToraIconPickerSheet(
                show = showIconPicker,
                currentIconKey = iconKey,
                onDismiss = { showIconPicker = false },
                onSelect = { iconKey = it }
            )

            ConfirmActionDialog(
                show = showDiscardConfirm,
                title = "작성 취소",
                summary = "입력 중인 송장 정보를 저장하지 않고 나가시겠습니까?",
                confirmText = "나가기",
                isDestructive = true,
                onDismiss = { showDiscardConfirm = false },
                onConfirm = onBack
            )
        }
    }
}

@Composable
internal fun CarrierPickerSheet(
    selectedCarrierId: String?,
    onDismiss: () -> Unit,
    onSelect: (CarrierInfo) -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = IrisTheme.shapes
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<CarrierCategory?>(null) }
    val filtered = remember(search, category) {
        val q = search.trim()
        KoreanCarrierCatalog.allCarriers.filter { c ->
            (category == null || c.category == category) &&
                (q.isEmpty() || c.nameKo.contains(q, true) || c.shortName.contains(q, true))
        }
    }

    IrisBottomSheet(
        visible = true,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IrisText(
                text = "택배사 선택 (${KoreanCarrierCatalog.allCarriers.size}개)",
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
            Box(Modifier.padding(horizontal = 16.dp)) {
                IrisSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "택배사 이름 검색",
                    cancelText = "취소"
                )
            }
            IrisChipRow(contentPadding = PaddingValues(horizontal = 16.dp)) {
                item {
                    IrisChip(
                        text = "전체",
                        selected = category == null,
                        onClick = { category = null }
                    )
                }
                items(CarrierCategory.entries) { cat ->
                    IrisChip(
                        text = cat.label,
                        selected = category == cat,
                        onClick = { category = cat }
                    )
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .padding(horizontal = 8.dp)
            ) {
                items(filtered, key = { it.id }) { carrier ->
                    val isSelected = carrier.id == selectedCarrierId
                    IrisListItem(
                        headline = carrier.nameKo,
                        supporting = "${carrier.category.label} · ${carrier.waybillPatternHint}",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(ToraIrisTheme.shapes.sm)
                                    .background(statusColors.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                ToraDuotoneIcon(
                                    icon = ToraBoxIconCatalog.resolveIcon(carrier.iconKey),
                                    contentDescription = null,
                                    size = 20.dp,
                                    primaryColor = colors.accent,
                                    secondaryColor = colors.accent
                                )
                            }
                        },
                        trailing = if (isSelected) {
                            { IrisIcon(SolarBoldDuotoneIcons.Check.vector, "선택됨", tint = colors.accent, size = 20.dp) }
                        } else null,
                        onClick = { onSelect(carrier) }
                    )
                    ToraSubtleHairline(start = 68.dp, end = 16.dp)
                }
            }
        }
    }
}
