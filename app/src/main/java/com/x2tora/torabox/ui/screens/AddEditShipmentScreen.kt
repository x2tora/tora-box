package com.x2tora.torabox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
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
import com.x2tora.torabox.ui.designsystem.ToraBottomSheet
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraCompactTopBar
import com.x2tora.torabox.ui.designsystem.ToraDivider
import com.x2tora.torabox.ui.designsystem.ToraFilterChip
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraScaffold
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraSettingRow
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraSnackbarHost
import com.x2tora.torabox.ui.designsystem.ToraSnackbarHostState
import com.x2tora.torabox.ui.designsystem.ToraTextField
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraBoxMotion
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
    snackbarHostState: ToraSnackbarHostState,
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
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography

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
        mutableLongStateOf(prefillCarrierId?.let { KoreanCarrierCatalog.findById(it)?.accentColorHex } ?: 0xFF4625EB)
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
            scope.launch { listState.animateScrollToItem(0) }
            onNotify("유효한 운송장 번호를 입력해 주세요")
            return
        }
        val finalCarrier = chosenCarrier
        if (finalCarrier == null) {
            scope.launch { listState.animateScrollToItem(0) }
            onNotify("택배사를 선택해 주세요")
            return
        }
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

    ToraScaffold(
        snackbarHost = { ToraSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ToraCompactTopBar(
                title = "새 송장 등록",
                navigationIcon = {
                    ToraIconButton(onClick = { if (isDirty) showDiscardConfirm = true else onBack() }) {
                        ToraMonoIcon(
                            icon = SolarBoldDuotoneIcons.Back,
                            contentDescription = "뒤로가기",
                            tint = colors.textPrimary,
                            size = 22.dp
                        )
                    }
                },
                actions = {
                    ToraIconButton(onClick = ::saveAction) {
                        ToraDuotoneIcon(
                            icon = SolarBoldDuotoneIcons.Check,
                            contentDescription = "저장",
                            size = 22.dp
                        )
                    }
                }
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val sidePad = ((maxWidth - 620.dp) / 2f).coerceAtLeast(16.dp)

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(
                        start = sidePad,
                        end = sidePad,
                        top = 12.dp,
                        bottom = 36.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "waybill_card") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToraSectionHeader(title = "송장번호 및 택배사")
                            ToraCard(contentPadding = PaddingValues(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ToraTextField(
                                            value = waybillInput,
                                            onValueChange = { waybillInput = it },
                                            placeholder = "송장번호 입력 또는 문자 붙여넣기",
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (onOpenScanner != null) {
                                            ToraIconButton(
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    onOpenScanner()
                                                },
                                                size = 48.dp,
                                                containerColor = colors.brandSoft
                                            ) {
                                                ToraDuotoneIcon(
                                                    icon = ToraCustomIcons.BarcodeFrame,
                                                    contentDescription = "바코드 스캔",
                                                    size = 22.dp
                                                )
                                            }
                                        }
                                        ToraIconButton(
                                            onClick = {
                                                val clip = clipboardManager.getText()?.text.orEmpty()
                                                if (clip.isBlank()) onNotify("클립보드가 비어 있습니다")
                                                else waybillInput = clip
                                            },
                                            size = 48.dp,
                                            containerColor = colors.brandSoft
                                        ) {
                                            ToraDuotoneIcon(
                                                icon = SolarBoldDuotoneIcons.Paste,
                                                contentDescription = "붙여넣기",
                                                size = 22.dp
                                            )
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = recommendations.isNotEmpty(),
                                        enter = ToraBoxMotion.expandEnter(),
                                        exit = ToraBoxMotion.shrinkExit()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            BasicText(
                                                text = "추천 택배사 후보",
                                                style = typo.labelMedium.copy(color = colors.textSecondary)
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(recommendations, key = { it.carrier.id }) { rec ->
                                                    val selected = selectedCarrierId == rec.carrier.id
                                                    ToraFilterChip(
                                                        label = "${rec.carrier.shortName} ${rec.confidencePercent}%",
                                                        selected = selected,
                                                        onClick = {
                                                            selectedCarrierId = rec.carrier.id
                                                            iconKey = rec.carrier.iconKey
                                                            colorHex = rec.carrier.accentColorHex
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    ToraDivider()

                                    AnimatedVisibility(
                                        visible = duplicateShipment != null,
                                        enter = ToraBoxMotion.expandEnter(),
                                        exit = ToraBoxMotion.shrinkExit()
                                    ) {
                                        val dup = duplicateShipment
                                        if (dup != null) {
                                            val dupCarrier = KoreanCarrierCatalog.findById(dup.carrierId)?.shortName ?: dup.carrierId
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(ToraShapes.control)
                                                    .background(colors.statusOutForDelivery.copy(alpha = 0.12f))
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    BasicText(
                                                        text = "이미 등록된 송장입니다",
                                                        style = typo.labelMedium.copy(
                                                            color = colors.statusOutForDelivery,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                    BasicText(
                                                        text = dup.displayTitle(dupCarrier),
                                                        style = typo.caption.copy(color = colors.textSecondary)
                                                    )
                                                }
                                                ToraBadge(
                                                    text = "상세 바로가기",
                                                    backgroundColor = colors.surface,
                                                    contentColor = colors.brandTextOnSoft,
                                                    onClick = { onOpenExistingDetail(dup.id) }
                                                )
                                            }
                                        }
                                    }

                                    ToraSettingRow(
                                        title = "택배사 선택",
                                        summary = chosenCarrier?.let { "${it.nameKo} (${it.category.label})" }
                                            ?: "전체 ${KoreanCarrierCatalog.allCarriers.size}개 택배사 중 선택",
                                        showChevron = true,
                                        onClick = { showCarrierPicker = true }
                                    )

                                    ToraButton(
                                        text = if (isProbing) "송장 정보 불러오는 중..." else "송장번호로 물품명·보낸이 자동 조회",
                                        enabled = !isProbing && normalizedWaybill.length >= 6,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onProbePreview(normalizedWaybill, selectedCarrierId) { res ->
                                                res.onSuccess { tr ->
                                                    applyPreviewResult(tr)
                                                    val cName = KoreanCarrierCatalog.findById(tr.carrierId)?.shortName ?: tr.carrierId
                                                    val extras = buildList {
                                                        if (tr.itemName.isNotBlank()) add("물품명")
                                                        if (tr.senderName.isNotBlank()) add("보낸이")
                                                        add("${tr.events.size}건 이력")
                                                    }.joinToString(", ")
                                                    onNotify("$cName 조회 완료 ($extras)")
                                                }.onFailure { err ->
                                                    onNotify(err.message ?: "조회 결과가 없어 직접 입력 후 저장할 수 있습니다")
                                                }
                                            }
                                        },
                                        variant = ToraButtonVariant.Secondary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    item(key = "item_meta_card") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToraSectionHeader(title = "표시 이름 (선택)")
                            ToraCard(contentPadding = PaddingValues(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ToraTextField(
                                        value = itemName,
                                        onValueChange = { itemName = it },
                                        placeholder = "물품명 (예: 무선 이어폰, 정수기 필터)"
                                    )
                                    ToraTextField(
                                        value = customTitle,
                                        onValueChange = { customTitle = it },
                                        placeholder = "표시 별칭 (선택)"
                                    )
                                }
                            }
                        }
                    }

                    item(key = "advanced_accordion") {
                        ToraCard(contentPadding = PaddingValues(0.dp)) {
                            ToraSettingRow(
                                title = "추가 상세 정보 입력 (선택)",
                                summary = if (showAdvancedFields) "접기" else "보낸이 · 메모 · 아이콘 설정",
                                showChevron = true,
                                onClick = { showAdvancedFields = !showAdvancedFields }
                            )
                            AnimatedVisibility(
                                visible = showAdvancedFields,
                                enter = ToraBoxMotion.expandEnter(),
                                exit = ToraBoxMotion.shrinkExit()
                            ) {
                                Column(
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ToraDivider()
                                    ToraTextField(
                                        value = senderName,
                                        onValueChange = { senderName = it },
                                        placeholder = "보낸이 / 쇼핑몰"
                                    )
                                    ToraTextField(
                                        value = memo,
                                        onValueChange = { memo = it },
                                        placeholder = "메모 (선택)",
                                        singleLine = false,
                                        minLines = 2
                                    )
                                    ToraDivider()
                                    ToraSettingRow(
                                        title = "카드 아이콘 선택",
                                        summary = ToraBoxIconCatalog.resolveLabel(iconKey).ifBlank { "일반 택배" },
                                        leadingIcon = ToraBoxIconCatalog.resolveIcon(iconKey),
                                        showChevron = true,
                                        onClick = { showIconPicker = true },
                                        modifier = Modifier.padding(horizontal = 0.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "save_btn") {
                        ToraButton(
                            text = "배송 저장하기",
                            onClick = ::saveAction,
                            variant = ToraButtonVariant.Primary,
                            modifier = Modifier.fillMaxWidth()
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
private fun CarrierPickerSheet(
    selectedCarrierId: String?,
    onDismiss: () -> Unit,
    onSelect: (CarrierInfo) -> Unit
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<CarrierCategory?>(null) }
    val filtered = remember(search, category) {
        val q = search.trim()
        KoreanCarrierCatalog.allCarriers.filter { c ->
            (category == null || c.category == category) &&
                (q.isEmpty() || c.nameKo.contains(q, true) || c.shortName.contains(q, true))
        }
    }

    ToraBottomSheet(
        show = true,
        title = "택배사 선택 (${KoreanCarrierCatalog.allCarriers.size}개)",
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToraTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = "택배사 이름 검색",
                leadingIcon = {
                    ToraMonoIcon(
                        icon = SolarBoldDuotoneIcons.Search,
                        contentDescription = null,
                        tint = colors.textMuted,
                        size = 18.dp
                    )
                },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        ToraIconButton(onClick = { search = "" }, size = 32.dp) {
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
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    ToraFilterChip(
                        label = "전체",
                        selected = category == null,
                        onClick = { category = null }
                    )
                }
                items(CarrierCategory.entries) { cat ->
                    ToraFilterChip(
                        label = cat.label,
                        selected = category == cat,
                        onClick = { category = cat }
                    )
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                items(filtered, key = { it.id }) { carrier ->
                    val isSelected = carrier.id == selectedCarrierId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(carrier) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(ToraShapes.control)
                                .background(colors.brandSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            ToraDuotoneIcon(
                                icon = ToraBoxIconCatalog.resolveIcon(carrier.iconKey),
                                contentDescription = null,
                                size = 20.dp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = carrier.nameKo,
                                style = typo.bodyLarge.copy(
                                    color = if (isSelected) colors.brandPrimary else colors.textPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                            BasicText(
                                text = "${carrier.category.label} · ${carrier.waybillPatternHint}",
                                style = typo.caption.copy(color = colors.textSecondary)
                            )
                        }
                        if (isSelected) {
                            ToraDuotoneIcon(
                                icon = SolarBoldDuotoneIcons.Check,
                                contentDescription = "선택됨",
                                size = 20.dp
                            )
                        }
                    }
                    ToraDivider()
                }
            }
        }
    }
}
