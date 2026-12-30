package com.x2tora.torabox.ui.screens

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.ui.components.AppUpdateDialog
import com.x2tora.torabox.ui.components.ConfirmActionDialog
import com.x2tora.torabox.ui.designsystem.IrisToastHost
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.rememberIrisToastHostState
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraStateTransition
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.viewmodel.ToraBoxViewModel
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.inputs.IrisTextField
import dev.irisui.navigation.IrisBottomNavPill
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.IrisPageHost
import dev.irisui.navigation.NavCenterAction
import dev.irisui.navigation.NavItem
import dev.irisui.navigation.rememberPageStack
import dev.irisui.navigation.titleScrollOffset
import dev.irisui.popups.IrisBottomSheet
import dev.irisui.popups.IrisFloatingToolbar
import dev.irisui.popups.ToolbarAction
import kotlinx.coroutines.launch

sealed interface AppRoute {
    data object Main : AppRoute
    data class ShipmentDetail(val shipmentId: String) : AppRoute
    data class AddEditShipment(
        val prefillWaybill: String? = null,
        val prefillCarrierId: String? = null,
        val prefillItemName: String? = null,
        val prefillSenderName: String? = null
    ) : AppRoute
    data class BarcodeScanner(val fromAddEdit: Boolean = false) : AppRoute
    data object SmartDetect : AppRoute
    data object CarrierDirectory : AppRoute
    data object Settings : AppRoute
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScaffoldScreen(
    viewModel: ToraBoxViewModel,
    pendingSharedText: String? = null,
    onConsumeSharedText: () -> Unit = {},
    pendingShipmentId: String? = null,
    onConsumeShipmentId: () -> Unit = {},
    pendingShortcutAction: String? = null,
    onConsumeShortcutAction: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshingIds by viewModel.refreshingIds.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbingWaybill.collectAsStateWithLifecycle()
    val pageStack = rememberPageStack<AppRoute>(AppRoute.Main)
    val toastHostState = rememberIrisToastHostState()
    val colors = IrisTheme.colors
    var scannedWaybillForAddEdit by remember { mutableStateOf<String?>(null) }

    val notify: (String) -> Unit = { message ->
        toastHostState.show(message = message)
    }

    val notifyWithUndo: (String, () -> Unit) -> Unit = { message, onUndo ->
        toastHostState.show(
            message = message,
            actionLabel = "되돌리기",
            durationMs = 3600L,
            onAction = onUndo
        )
    }

    @Suppress("DEPRECATION")
    val rootClipboard = LocalClipboardManager.current

    LaunchedEffect(pendingShortcutAction) {
        when (pendingShortcutAction) {
            "com.x2tora.torabox.ACTION_SCAN_BARCODE" -> {
                pageStack.push(AppRoute.BarcodeScanner(fromAddEdit = false))
                onConsumeShortcutAction()
            }
            "com.x2tora.torabox.ACTION_ADD_SHIPMENT" -> {
                pageStack.push(AppRoute.AddEditShipment(null, null))
                onConsumeShortcutAction()
            }
            "com.x2tora.torabox.ACTION_CLIPBOARD_TRACK" -> {
                kotlinx.coroutines.delay(180L)
                var clip = rootClipboard.getText()?.text.orEmpty()
                if (clip.isBlank()) {
                    kotlinx.coroutines.delay(200L)
                    clip = rootClipboard.getText()?.text.orEmpty()
                }
                val parsed = WaybillDetector.parseNotificationText(clip)
                if (parsed.waybillNumber.length >= 6) {
                    viewModel.trackAndAddShipment(
                        rawWaybill = parsed.waybillNumber,
                        preferredCarrierId = parsed.carrierHintId,
                        itemNameHint = parsed.itemNameHint,
                        senderNameHint = parsed.senderNameHint
                    ) { res ->
                        res.onSuccess { added ->
                            notify("클립보드 송장을 조회·등록했습니다")
                            pageStack.push(AppRoute.ShipmentDetail(added.id))
                        }.onFailure {
                            pageStack.push(AppRoute.AddEditShipment(parsed.waybillNumber, parsed.carrierHintId))
                        }
                    }
                } else {
                    notify("클립보드에서 유효한 송장번호를 찾지 못했습니다")
                }
                onConsumeShortcutAction()
            }
        }
    }

    LaunchedEffect(pendingShipmentId) {
        if (!pendingShipmentId.isNullOrBlank()) {
            pageStack.push(AppRoute.ShipmentDetail(pendingShipmentId))
            onConsumeShipmentId()
        }
    }

    LaunchedEffect(pendingSharedText) {
        if (!pendingSharedText.isNullOrBlank()) {
            val parsed = WaybillDetector.parseNotificationText(pendingSharedText)
            if (parsed.waybillNumber.length >= 6) {
                pageStack.push(
                    AppRoute.AddEditShipment(
                        prefillWaybill = parsed.waybillNumber,
                        prefillCarrierId = parsed.carrierHintId,
                        prefillItemName = parsed.itemNameHint.ifBlank { null },
                        prefillSenderName = parsed.senderNameHint.ifBlank { null }
                    )
                )
                notify("공유된 메시지에서 송장번호를 불러왔습니다")
            } else {
                notify("공유된 내용에서 송장번호를 찾지 못했습니다")
            }
            onConsumeSharedText()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        CompositionLocalProvider(
            LocalWideDualLayoutEnabled provides state.settings.wideDualLayoutEnabled
        ) {
            IrisPageHost(stack = pageStack) { route ->
                when (route) {
                    AppRoute.Main -> MainTabsHost(
                        viewModel = viewModel,
                        notify = notify,
                        notifyWithUndo = notifyWithUndo,
                        onOpenDetail = { id -> pageStack.push(AppRoute.ShipmentDetail(id)) },
                        onOpenAdd = { waybill, carrierId ->
                            pageStack.push(AppRoute.AddEditShipment(waybill, carrierId))
                        },
                        onOpenScanner = {
                            pageStack.push(AppRoute.BarcodeScanner(fromAddEdit = false))
                        },
                        onOpenSettings = { pageStack.push(AppRoute.Settings) }
                    )

                    is AppRoute.ShipmentDetail -> {
                        val shipment = state.shipments.find { it.id == route.shipmentId }
                        ShipmentDetailScreen(
                            shipment = shipment,
                            isRefreshing = route.shipmentId in refreshingIds,
                            onBack = { pageStack.pop() },
                            onRefresh = { id ->
                                viewModel.refreshShipment(id) { _, msg -> notify(msg) }
                            },
                            onUpdateRecord = viewModel::upsertShipment,
                            onTogglePin = viewModel::togglePin,
                            onToggleArchive = viewModel::toggleArchive,
                            onDelete = { id ->
                                viewModel.deleteShipment(id)
                                notify("송장을 삭제했습니다")
                            },
                            onNotify = notify,
                            doorLockHint = state.settings.doorLockHint,
                            onUpdateGroupTag = viewModel::updateGroupTag,
                            onAddPhotoUri = viewModel::addPhotoUri,
                            onRemovePhotoUri = viewModel::removePhotoUri,
                            onToggleLiveUpdate = viewModel::toggleLiveUpdatePin,
                            allShipments = state.shipments,
                            onOpenLinkedShipment = { linkedId ->
                                pageStack.push(AppRoute.ShipmentDetail(linkedId))
                            },
                            onLinkAndTrackWaybill = { wb, carrierId, relTag ->
                                viewModel.linkAndTrackRelatedWaybill(
                                    sourceShipmentId = route.shipmentId,
                                    rawWaybill = wb,
                                    preferredCarrierId = carrierId,
                                    relationTag = relTag
                                ) { res ->
                                    res.onSuccess { linked ->
                                        notify("연계 송장을 연결했습니다")
                                        pageStack.push(AppRoute.ShipmentDetail(linked.id))
                                    }.onFailure { err ->
                                        notify(err.message ?: "연계 송장을 등록하지 못했습니다")
                                    }
                                }
                            }
                        )
                    }

                    is AppRoute.AddEditShipment -> AddEditShipmentScreen(
                        prefillWaybill = route.prefillWaybill,
                        prefillCarrierId = route.prefillCarrierId,
                        prefillItemName = route.prefillItemName,
                        prefillSenderName = route.prefillSenderName,
                        scannedWaybill = scannedWaybillForAddEdit,
                        onConsumeScannedWaybill = { scannedWaybillForAddEdit = null },
                        onOpenScanner = {
                            pageStack.push(AppRoute.BarcodeScanner(fromAddEdit = true))
                        },
                        isProbing = isProbing,
                        onProbePreview = viewModel::probeMetadataPreview,
                        onSave = { record ->
                            viewModel.upsertShipment(record)
                            pageStack.replaceTop(AppRoute.ShipmentDetail(record.id))
                            notify("새 송장을 등록했습니다")
                        },
                        onBack = { pageStack.pop() },
                        onNotify = notify,
                        existingShipments = state.shipments,
                        onOpenExistingDetail = { existingId ->
                            pageStack.replaceTop(AppRoute.ShipmentDetail(existingId))
                        }
                    )

                    is AppRoute.BarcodeScanner -> BarcodeScannerScreen(
                        onBarcodeDetected = { waybill ->
                            pageStack.pop()
                            if (route.fromAddEdit) {
                                scannedWaybillForAddEdit = waybill
                            } else {
                                val guessedCarrier = WaybillDetector.recommendCarriers(waybill)
                                    .firstOrNull()?.carrier?.id
                                pageStack.push(
                                    AppRoute.AddEditShipment(
                                        prefillWaybill = waybill,
                                        prefillCarrierId = guessedCarrier
                                    )
                                )
                            }
                            notify("스캔된 송장: $waybill")
                        },
                        onBack = { pageStack.pop() }
                    )

                    AppRoute.SmartDetect -> SmartDetectScreen(
                        isProbing = isProbing,
                        onBack = { pageStack.pop() },
                        onProbeAndAdd = { waybill, carrierId, itemHint, senderHint ->
                            viewModel.trackAndAddShipment(
                                rawWaybill = waybill,
                                preferredCarrierId = carrierId,
                                itemNameHint = itemHint,
                                senderNameHint = senderHint
                            ) { res ->
                                res.onSuccess { added ->
                                    notify("송장을 분석·등록했습니다")
                                    pageStack.replaceTop(AppRoute.ShipmentDetail(added.id))
                                }.onFailure { err ->
                                    notify(err.message ?: "배송 정보를 찾지 못했습니다")
                                }
                            }
                        },
                        onBatchProbeAndAdd = { items ->
                            viewModel.batchTrackAndAddShipments(items) { added, skipped, total ->
                                val msg = buildString {
                                    append("${total}건 중 ${added}건 등록 완료")
                                    if (skipped > 0) append(" (중복 ${skipped}건 제외)")
                                }
                                notify(msg)
                                if (added > 0) pageStack.pop()
                            }
                        },
                        onNotify = notify
                    )

                    AppRoute.CarrierDirectory -> CarrierDirectoryScreen(
                        onBack = { pageStack.pop() },
                        onAddWithCarrier = { carrierId ->
                            pageStack.push(AppRoute.AddEditShipment(null, carrierId))
                        }
                    )

                    AppRoute.Settings -> SettingsScreenHost(
                        viewModel = viewModel,
                        notify = notify,
                        onOpenCarrierDirectory = { pageStack.push(AppRoute.CarrierDirectory) },
                        onBack = { pageStack.pop() }
                    )
                }
            }
        }

        IrisToastHost(
            hostState = toastHostState,
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)
                )
                .padding(bottom = 112.dp)
        )
    }
}

@Composable
private fun MainTabsHost(
    viewModel: ToraBoxViewModel,
    notify: (String) -> Unit,
    notifyWithUndo: (String, () -> Unit) -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenAdd: (String?, String?) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshingIds by viewModel.refreshingIds.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbingWaybill.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val motion = ToraIrisTheme.motion
    val haptics = rememberToraHaptics()
    val hostContext = LocalContext.current
    val focusManager = LocalFocusManager.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=배송, 1=분석기, 2=보관함, 3=리포트
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var isHomeSearchVisible by remember { mutableStateOf(false) }
    var archiveFilterQuery by remember { mutableStateOf("") }
    var archiveScopeTab by remember { mutableIntStateOf(0) }
    var lastBackPressedAtMs by remember { mutableLongStateOf(0L) }
    var clipboardCandidate by remember { mutableStateOf<String?>(null) }
    var dismissedClipWaybill by remember { mutableStateOf<String?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var pendingSingleDelete by remember { mutableStateOf<ShipmentRecord?>(null) }

    val clearSelection: () -> Unit = {
        isSelectionMode = false
        selectedIds = emptySet()
    }
    val enterSelectionMode: (String) -> Unit = { id ->
        isSelectionMode = true
        selectedIds = setOf(id)
    }
    val toggleSelection: (String) -> Unit = { id ->
        val updated = if (id in selectedIds) selectedIds - id else selectedIds + id
        selectedIds = updated
        if (updated.isEmpty()) isSelectionMode = false
    }

    val homeListState = rememberLazyListState()
    val detectListState = rememberLazyListState()
    val archiveListState = rememberLazyListState()
    val reportListState = rememberLazyListState()
    val tabScope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner, state.settings.autoDetectClipboardWaybill, state.shipments) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.reloadFromStorage()
            }
            if (event == Lifecycle.Event.ON_RESUME && state.settings.autoDetectClipboardWaybill) {
                val clip = clipboardManager.getText()?.text.orEmpty()
                val parsed = WaybillDetector.parseNotificationText(clip)
                val wb = parsed.waybillNumber
                if (wb.length in 10..20 &&
                    wb != dismissedClipWaybill &&
                    state.shipments.none { it.waybillNumber == wb }
                ) {
                    clipboardCandidate = wb
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        when {
            showQuickAddSheet -> showQuickAddSheet = false
            isSelectionMode -> clearSelection()
            selectedTab != 0 -> {
                selectedTab = 0
                lastBackPressedAtMs = 0L
            }
            else -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastBackPressedAtMs <= 2_000L) {
                    (hostContext as? Activity)?.finish()
                } else {
                    lastBackPressedAtMs = now
                    notify("뒤로가기를 한 번 더 누르면 앱이 종료됩니다")
                }
            }
        }
    }

    val activeShipments = remember(state.shipments) { state.shipments.filter { !it.isArchived } }
    val outForDeliveryCount = remember(activeShipments) {
        activeShipments.count { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
    }
    val archivedCount = remember(state.shipments) { state.shipments.count { it.isArchived } }
    val navItems = remember(outForDeliveryCount) {
        listOf(
            NavItem(
                label = "배송",
                icon = SolarBoldDuotoneIcons.ParcelBoxLinear,
                selectedIcon = SolarBoldDuotoneIcons.ParcelBox.vector,
                badgeCount = outForDeliveryCount
            ),
            NavItem(
                label = "분석기",
                icon = SolarBoldDuotoneIcons.SmsParseLinear,
                selectedIcon = SolarBoldDuotoneIcons.SmsParse.vector
            ),
            NavItem(
                label = "보관함",
                icon = SolarBoldDuotoneIcons.ArchiveBoxLinear,
                selectedIcon = SolarBoldDuotoneIcons.ArchiveBox.vector
            ),
            NavItem(
                label = "리포트",
                icon = SolarBoldDuotoneIcons.NotesLinear,
                selectedIcon = SolarBoldDuotoneIcons.Notes.vector
            )
        )
    }
    val activeListState = when (selectedTab) {
        0 -> homeListState
        1 -> detectListState
        2 -> archiveListState
        else -> reportListState
    }
    val activeTitle = when {
        isSelectionMode -> "${selectedIds.size}건 선택"
        selectedTab == 0 -> "토라박스"
        selectedTab == 1 -> "분석기"
        selectedTab == 2 -> "보관함"
        else -> "리포트"
    }
    val activeSubtitle = when {
        isSelectionMode -> null
        selectedTab == 0 -> if (outForDeliveryCount > 0) "오늘 도착 ${outForDeliveryCount}건" else "배송중 ${activeShipments.size}건"
        selectedTab == 1 -> "문자 · 알림톡 송장 자동 추출"
        selectedTab == 2 -> "전체 ${state.shipments.size}건 · 보관 ${archivedCount}건"
        else -> "월별 배송 통계 · 캘린더"
    }
    val currentTabIds = remember(state.shipments, selectedTab) {
        when (selectedTab) {
            0 -> state.shipments.filter { !it.isArchived }.map { it.id }
            2 -> state.shipments.map { it.id }
            else -> emptyList()
        }
    }
    val allSelectedInTab = currentTabIds.isNotEmpty() && currentTabIds.all { it in selectedIds }

    IrisLargeTitleScaffold(
        title = activeTitle,
        subtitle = activeSubtitle,
        scrollOffset = activeListState.titleScrollOffset(),
        dockedBottomBar = !(isSelectionMode && (selectedTab == 0 || selectedTab == 2)),
        navigationIcon = if (isSelectionMode) {
            {
                IrisIconButton(
                    icon = SolarBoldDuotoneIcons.Close.vector,
                    onClick = clearSelection,
                    contentDescription = "선택 취소",
                    style = IconButtonStyle.Glass
                )
            }
        } else null,
        actions = {
            if (!isSelectionMode) {
                if (selectedTab == 0) {
                    IrisIconButton(
                        icon = SolarBoldDuotoneIcons.Search.vector,
                        onClick = { isHomeSearchVisible = !isHomeSearchVisible },
                        contentDescription = "배송 검색",
                        style = IconButtonStyle.Glass,
                        tint = if (isHomeSearchVisible) colors.accent else Color.Unspecified
                    )
                    IrisIconButton(
                        icon = SolarBoldDuotoneIcons.BarcodeScan.vector,
                        onClick = {
                            showQuickAddSheet = false
                            onOpenScanner()
                        },
                        contentDescription = "바코드 스캔",
                        style = IconButtonStyle.Glass
                    )
                }
                IrisIconButton(
                    icon = SolarBoldDuotoneIcons.Settings.vector,
                    onClick = {
                        showQuickAddSheet = false
                        onOpenSettings()
                    },
                    contentDescription = "설정 및 백업",
                    style = IconButtonStyle.Glass
                )
            }
        },
        bottomBar = {
            AnimatedContent(
                targetState = isSelectionMode && (selectedTab == 0 || selectedTab == 2),
                transitionSpec = {
                    (slideInVertically(animationSpec = motion.smoothIntOffset) { it } + fadeIn(motion.smoothFloat)) togetherWith
                        (slideOutVertically(animationSpec = motion.snappyIntOffset) { it } + fadeOut(motion.snappyFloat))
                },
                label = "bottomBarSelectionTransition"
            ) { selecting ->
                if (selecting) {
                    val hasSelection = selectedIds.isNotEmpty()
                    val actions = buildList {
                        add(
                            ToolbarAction(
                                label = if (allSelectedInTab) "해제" else "전체",
                                icon = SolarBoldDuotoneIcons.VerifiedCheck.vector,
                                onClick = {
                                    selectedIds = if (allSelectedInTab) emptySet() else currentTabIds.toSet()
                                }
                            )
                        )
                        if (selectedTab == 0) {
                            add(
                                ToolbarAction(
                                    label = "고정",
                                    icon = SolarBoldDuotoneIcons.Pin.vector,
                                    enabled = hasSelection,
                                    onClick = {
                                        val targets = selectedIds
                                        val count = targets.size
                                        viewModel.togglePinShipments(targets)
                                        clearSelection()
                                        notify("${count}건의 고정 상태를 변경했어요")
                                    }
                                )
                            )
                            add(
                                ToolbarAction(
                                    label = "보관",
                                    icon = SolarBoldDuotoneIcons.ArchiveBox.vector,
                                    tint = colors.accent,
                                    enabled = hasSelection,
                                    onClick = {
                                        val targets = selectedIds
                                        val count = targets.size
                                        viewModel.archiveShipments(targets, archived = true)
                                        clearSelection()
                                        notifyWithUndo("${count}건을 보관함으로 이동했어요") {
                                            viewModel.archiveShipments(targets, archived = false)
                                        }
                                    }
                                )
                            )
                        } else {
                            add(
                                ToolbarAction(
                                    label = "복원",
                                    icon = SolarBoldDuotoneIcons.ArchiveBox.vector,
                                    tint = statusColors.delivered,
                                    enabled = hasSelection,
                                    onClick = {
                                        val targets = selectedIds
                                        val count = targets.size
                                        viewModel.archiveShipments(targets, archived = false)
                                        clearSelection()
                                        notifyWithUndo("${count}건을 배송 목록으로 복원했어요") {
                                            viewModel.archiveShipments(targets, archived = true)
                                        }
                                    }
                                )
                            )
                        }
                        add(
                            ToolbarAction(
                                label = "삭제",
                                icon = SolarBoldDuotoneIcons.Delete.vector,
                                destructive = true,
                                enabled = hasSelection,
                                onClick = {
                                    if (selectedIds.isNotEmpty()) showBatchDeleteConfirm = true
                                }
                            )
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        IrisFloatingToolbar(
                            actions = actions,
                            visible = true
                        )
                    }
                } else {
                    IrisBottomNavPill(
                        items = navItems,
                        selectedIndex = selectedTab,
                        centerAction = NavCenterAction(
                            onClick = {
                                focusManager.clearFocus()
                                haptics.perform(ToraHapticKind.Snap)
                                showQuickAddSheet = true
                            },
                            contentDescription = "송장 등록"
                        ),
                        onSelectedChange = { next ->
                            showQuickAddSheet = false
                            if (isSelectionMode) clearSelection()
                            selectedTab = next
                        },
                        onReselected = { tab ->
                            showQuickAddSheet = false
                            tabScope.launch {
                                when (tab) {
                                    0 -> homeListState.animateScrollToItem(0)
                                    1 -> detectListState.animateScrollToItem(0)
                                    2 -> archiveListState.animateScrollToItem(0)
                                    else -> reportListState.animateScrollToItem(0)
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { scaffoldPadding ->
        ToraStateTransition(
            targetState = selectedTab,
            label = "mainTabCrossfade"
        ) { tab ->
            when (tab) {
                0 -> HomeScreen(
                    listState = homeListState,
                    scaffoldPadding = scaffoldPadding,
                    header = { item(key = "home_large_title") { LargeTitle() } },
                    isSearchVisible = isHomeSearchVisible,
                    onCloseSearch = { isHomeSearchVisible = false },
                    state = state,
                    refreshingIds = refreshingIds,
                    isProbing = isProbing,
                    clipboardCandidateWaybill = clipboardCandidate,
                    onDismissClipboardBanner = {
                        dismissedClipWaybill = clipboardCandidate
                        clipboardCandidate = null
                    },
                    onQuickTrackAndAdd = { waybill, carrierId ->
                        viewModel.trackAndAddShipment(
                            rawWaybill = waybill,
                            preferredCarrierId = carrierId
                        ) { res ->
                            res.onSuccess { added ->
                                notify("송장을 조회·등록했습니다")
                                onOpenDetail(added.id)
                            }.onFailure { err ->
                                notify(err.message ?: "조회 실패 · 직접 등록으로 이동합니다")
                                onOpenAdd(waybill, carrierId)
                            }
                        }
                    },
                    onOpenAddWithPrefill = onOpenAdd,
                    onOpenShipmentDetail = onOpenDetail,
                    onRefreshShipment = { id ->
                        viewModel.refreshShipment(id) { _, msg -> notify(msg) }
                    },
                    onRefreshAllActive = {
                        viewModel.refreshAllActiveShipments { ok, total ->
                            notify(if (total == 0) "새로고침할 배송이 없습니다" else "${total}건 중 ${ok}건 업데이트 완료")
                        }
                    },
                    onLoadSampleShipments = {
                        viewModel.loadSampleShipments()
                        notify("샘플 배송 3건을 추가했습니다")
                    },
                    onNotify = notify,
                    isSelectionMode = isSelectionMode,
                    selectedIds = selectedIds,
                    onEnterSelectionMode = enterSelectionMode,
                    onToggleSelect = toggleSelection,
                    onArchiveAllDelivered = {
                        val deliveredIds = state.shipments
                            .filter { !it.isArchived && it.currentPhase == StandardDeliveryPhase.DELIVERED }
                            .map { it.id }
                            .toSet()
                        if (deliveredIds.isNotEmpty()) {
                            viewModel.archiveShipments(deliveredIds, archived = true)
                            notifyWithUndo("배송완료 ${deliveredIds.size}건을 보관함으로 이동했어요") {
                                viewModel.archiveShipments(deliveredIds, archived = false)
                            }
                        }
                    },
                    onSwipeArchive = { id ->
                        viewModel.archiveShipments(setOf(id), archived = true)
                        notifyWithUndo("보관함으로 이동했어요") {
                            viewModel.archiveShipments(setOf(id), archived = false)
                        }
                    },
                    onTogglePin = { id ->
                        viewModel.togglePin(id)
                        notify("상단 고정 상태를 변경했어요")
                    },
                    onRequestDeleteSingle = { record ->
                        pendingSingleDelete = record
                    },
                    onAcceptPendingCapture = { item ->
                        viewModel.acceptPendingCapture(item) { msg -> notify(msg) }
                    },
                    onDismissPendingCapture = viewModel::dismissPendingCapture,
                    onChangeSortOption = viewModel::updateHomeSortOption
                )

                1 -> SmartDetectScreen(
                    isProbing = isProbing,
                    embeddedInTab = true,
                    listState = detectListState,
                    contentPadding = scaffoldPadding,
                    header = { item(key = "detect_large_title") { LargeTitle() } },
                    onProbeAndAdd = { waybill, carrierId, itemHint, senderHint ->
                        viewModel.trackAndAddShipment(
                            rawWaybill = waybill,
                            preferredCarrierId = carrierId,
                            itemNameHint = itemHint,
                            senderNameHint = senderHint
                        ) { res ->
                            res.onSuccess { added ->
                                notify("송장을 분석·등록했습니다")
                                onOpenDetail(added.id)
                            }.onFailure { err ->
                                notify(err.message ?: "배송 정보를 찾지 못했습니다")
                            }
                        }
                    },
                    onBatchProbeAndAdd = { items ->
                        viewModel.batchTrackAndAddShipments(items) { added, skipped, total ->
                            val msg = buildString {
                                append("${total}건 중 ${added}건 등록 완료")
                                if (skipped > 0) append(" (중복 ${skipped}건 제외)")
                            }
                            notify(msg)
                            if (added > 0) selectedTab = 0
                        }
                    },
                    onNotify = notify
                )

                2 -> ArchiveStatsScreen(
                    fixedViewMode = 0,
                    externalQuery = archiveFilterQuery,
                    onExternalQueryChange = { archiveFilterQuery = it },
                    externalScopeTab = archiveScopeTab,
                    onExternalScopeTabChange = { archiveScopeTab = it },
                    listState = archiveListState,
                    scaffoldPadding = scaffoldPadding,
                    header = { item(key = "archive_large_title") { LargeTitle() } },
                    state = state,
                    refreshingIds = refreshingIds,
                    onOpenShipmentDetail = onOpenDetail,
                    onNotify = notify,
                    onRefreshShipment = { id ->
                        viewModel.refreshShipment(id) { _, msg -> notify(msg) }
                    },
                    onRefreshAllActive = {
                        viewModel.refreshAllActiveShipments { ok, total ->
                            notify(if (total == 0) "새로고침할 배송이 없습니다" else "${total}건 중 ${ok}건 업데이트 완료")
                        }
                    },
                    isSelectionMode = isSelectionMode,
                    selectedIds = selectedIds,
                    onEnterSelectionMode = enterSelectionMode,
                    onToggleSelect = toggleSelection,
                    onToggleArchiveSingle = { id ->
                        val target = state.shipments.find { it.id == id }
                        val toArchived = target?.isArchived == false
                        viewModel.toggleArchive(id)
                        notifyWithUndo(if (toArchived) "보관함으로 이동했어요" else "배송 목록으로 복원했어요") {
                            viewModel.toggleArchive(id)
                        }
                    },
                    onRequestDeleteSingle = { record ->
                        pendingSingleDelete = record
                    }
                )

                else -> ArchiveStatsScreen(
                    fixedViewMode = 1,
                    onSenderClick = { sender ->
                        archiveFilterQuery = sender
                        archiveScopeTab = 0
                        selectedTab = 2
                    },
                    listState = reportListState,
                    scaffoldPadding = scaffoldPadding,
                    header = { item(key = "report_large_title") { LargeTitle() } },
                    state = state,
                    refreshingIds = refreshingIds,
                    onOpenShipmentDetail = onOpenDetail,
                    onNotify = notify,
                    onRefreshShipment = { id ->
                        viewModel.refreshShipment(id) { _, msg -> notify(msg) }
                    },
                    onRefreshAllActive = {
                        viewModel.refreshAllActiveShipments { ok, total ->
                            notify(if (total == 0) "새로고침할 배송이 없습니다" else "${total}건 중 ${ok}건 업데이트 완료")
                        }
                    },
                    isSelectionMode = false,
                    selectedIds = emptySet(),
                    onEnterSelectionMode = {},
                    onToggleSelect = {},
                    onToggleArchiveSingle = { id ->
                        val target = state.shipments.find { it.id == id }
                        val toArchived = target?.isArchived == false
                        viewModel.toggleArchive(id)
                        notifyWithUndo(if (toArchived) "보관함으로 이동했어요" else "배송 목록으로 복원했어요") {
                            viewModel.toggleArchive(id)
                        }
                    },
                    onRequestDeleteSingle = { record ->
                        pendingSingleDelete = record
                    }
                )
            }
        }
    }

    var quickSheetInput by remember(showQuickAddSheet) { mutableStateOf("") }
    val sheetParsed = remember(quickSheetInput) { WaybillDetector.parseNotificationText(quickSheetInput) }
    val sheetWaybill = sheetParsed.waybillNumber
    val sheetRecs = remember(sheetWaybill, sheetParsed.carrierHintId) {
        if (sheetWaybill.length >= 6) {
            WaybillDetector.recommendCarriers(sheetWaybill, sheetParsed.carrierHintId)
        } else emptyList()
    }
    var sheetSelectedCarrierId by remember(sheetWaybill, sheetRecs) { mutableStateOf<String?>(null) }
    val sheetDuplicate = remember(sheetWaybill, state.shipments) {
        if (sheetWaybill.length >= 6) {
            state.shipments.firstOrNull { WaybillDetector.normalizeWaybill(it.waybillNumber) == sheetWaybill }
        } else null
    }

    IrisBottomSheet(
        visible = showQuickAddSheet,
        onDismissRequest = { showQuickAddSheet = false },
        showHandle = true,
        floatingCard = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            IrisText(
                text = "송장 빠른 등록",
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IrisTextField(
                    value = quickSheetInput,
                    onValueChange = { quickSheetInput = it },
                    placeholder = "운송장 번호 또는 안내 문자 붙여넣기",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (sheetWaybill.length >= 6) {
                                showQuickAddSheet = false
                                viewModel.trackAndAddShipment(
                                    rawWaybill = sheetWaybill,
                                    preferredCarrierId = sheetSelectedCarrierId ?: sheetParsed.carrierHintId,
                                    itemNameHint = sheetParsed.itemNameHint,
                                    senderNameHint = sheetParsed.senderNameHint
                                ) { res ->
                                    res.onSuccess { added ->
                                        notify("송장을 조회·등록했습니다")
                                        onOpenDetail(added.id)
                                    }.onFailure { err ->
                                        notify(err.message ?: "조회 실패 · 직접 등록으로 이동합니다")
                                        onOpenAdd(sheetWaybill, sheetSelectedCarrierId ?: sheetParsed.carrierHintId)
                                    }
                                }
                            }
                        }
                    ),
                    trailing = if (quickSheetInput.isNotEmpty()) {
                        {
                            IrisIconButton(
                                icon = SolarBoldDuotoneIcons.Close.vector,
                                onClick = { quickSheetInput = "" },
                                contentDescription = "지우기",
                                style = IconButtonStyle.Plain,
                                size = 28.dp,
                                tint = colors.contentTertiary
                            )
                        }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
                IrisIconButton(
                    icon = SolarBoldDuotoneIcons.Paste.vector,
                    onClick = {
                        val clip = clipboardManager.getText()?.text.orEmpty()
                        if (clip.isBlank()) {
                            notify("클립보드가 비어 있습니다")
                        } else {
                            quickSheetInput = clip
                        }
                    },
                    contentDescription = "붙여넣기",
                    style = IconButtonStyle.Filled,
                    size = 48.dp
                )
            }

            AnimatedVisibility(
                visible = sheetRecs.isNotEmpty(),
                enter = ToraBoxMotion.expandEnter(),
                exit = ToraBoxMotion.shrinkExit()
            ) {
                IrisChipRow(contentPadding = PaddingValues(horizontal = 16.dp)) {
                    item {
                        IrisChip(
                            text = "자동 탐지",
                            selected = sheetSelectedCarrierId == null,
                            onClick = { sheetSelectedCarrierId = null }
                        )
                    }
                    items(sheetRecs, key = { it.carrier.id }) { rec ->
                        IrisChip(
                            text = "${rec.carrier.shortName} ${rec.confidencePercent}%",
                            selected = sheetSelectedCarrierId == rec.carrier.id,
                            onClick = { sheetSelectedCarrierId = rec.carrier.id }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = sheetDuplicate != null,
                enter = ToraBoxMotion.expandEnter(),
                exit = ToraBoxMotion.shrinkExit()
            ) {
                val dup = sheetDuplicate
                if (dup != null) {
                    ToraHeroCard(
                        accentColor = statusColors.outForDelivery,
                        shape = ToraIrisTheme.shapes.md,
                        contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IrisText(
                                text = "이미 등록된 송장입니다",
                                style = typo.captionStrong,
                                color = statusColors.outForDelivery
                            )
                            ToraStatusPill(
                                text = "상세 보기",
                                backgroundColor = statusColors.accentSoft,
                                contentColor = colors.accentText,
                                onClick = {
                                    showQuickAddSheet = false
                                    onOpenDetail(dup.id)
                                }
                            )
                        }
                    }
                }
            }

            IrisPrimaryButton(
                text = if (isProbing) "조회 중..." else "조회 및 등록",
                enabled = !isProbing && sheetWaybill.length >= 6,
                onClick = {
                    haptics.perform(ToraHapticKind.Confirm)
                    showQuickAddSheet = false
                    viewModel.trackAndAddShipment(
                        rawWaybill = sheetWaybill,
                        preferredCarrierId = sheetSelectedCarrierId ?: sheetParsed.carrierHintId,
                        itemNameHint = sheetParsed.itemNameHint,
                        senderNameHint = sheetParsed.senderNameHint
                    ) { res ->
                        res.onSuccess { added ->
                            notify("송장을 조회·등록했습니다")
                            onOpenDetail(added.id)
                        }.onFailure { err ->
                            notify(err.message ?: "조회 실패 · 직접 등록으로 이동합니다")
                            onOpenAdd(sheetWaybill, sheetSelectedCarrierId ?: sheetParsed.carrierHintId)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.sm, vertical = spacing.xxs),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                IrisSecondaryButton(
                    text = "바코드 스캔",
                    leadingIcon = SolarBoldDuotoneIcons.BarcodeScan.vector,
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Tap)
                        showQuickAddSheet = false
                        onOpenScanner()
                    },
                    containerColor = colors.surfaceElevated,
                    modifier = Modifier.weight(1f)
                )
                IrisSecondaryButton(
                    text = "문자 분석",
                    leadingIcon = SolarBoldDuotoneIcons.SmsParse.vector,
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Tap)
                        showQuickAddSheet = false
                        selectedTab = 1
                    },
                    containerColor = colors.surfaceElevated,
                    modifier = Modifier.weight(1f)
                )
                IrisSecondaryButton(
                    text = "직접 입력",
                    leadingIcon = SolarBoldDuotoneIcons.WaybillSlip.vector,
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Tap)
                        showQuickAddSheet = false
                        onOpenAdd(sheetWaybill.ifBlank { null }, sheetSelectedCarrierId ?: sheetParsed.carrierHintId)
                    },
                    containerColor = colors.surfaceElevated,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    AppUpdateDialog(
        uiState = updateUiState,
        onDismiss = viewModel::dismissUpdateDialog,
        onStartDownload = viewModel::startUpdateDownloadAndInstall,
        onRetryInstall = viewModel::retryApkInstall,
        onOpenPermissionSettings = viewModel::openInstallUnknownSourcesSettings
    )

    ConfirmActionDialog(
        show = showBatchDeleteConfirm,
        title = "선택한 송장 삭제",
        summary = "선택한 ${selectedIds.size}건의 배송 기록과 추적 이력을 완전히 삭제할까요? 삭제 후에는 되돌릴 수 없습니다.",
        confirmText = "${selectedIds.size}건 삭제",
        isDestructive = true,
        onDismiss = { showBatchDeleteConfirm = false },
        onConfirm = {
            val targets = selectedIds
            val count = targets.size
            showBatchDeleteConfirm = false
            clearSelection()
            viewModel.deleteShipments(targets)
            notify("${count}건의 배송 기록을 삭제했어요")
        }
    )

    ConfirmActionDialog(
        show = pendingSingleDelete != null,
        title = "송장 삭제",
        summary = pendingSingleDelete?.let { record ->
            val shortName = KoreanCarrierCatalog.findById(record.carrierId)?.shortName
                ?: record.carrierId
            "'${record.displayTitle(shortName)}' (${record.waybillNumber}) 배송 기록을 삭제할까요?"
        }.orEmpty(),
        confirmText = "삭제",
        isDestructive = true,
        onDismiss = { pendingSingleDelete = null },
        onConfirm = {
            val target = pendingSingleDelete ?: return@ConfirmActionDialog
            pendingSingleDelete = null
            viewModel.deleteShipment(target.id)
            notify("송장을 삭제했어요")
        }
    )
}

@Composable
private fun SettingsScreenHost(
    viewModel: ToraBoxViewModel,
    notify: (String) -> Unit,
    onOpenCarrierDirectory: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()

    MoreSettingsScreen(
        state = state,
        updateUiState = updateUiState,
        onBack = onBack,
        onUpdateTheme = viewModel::updateTheme,
        onUpdateAmoledBlack = viewModel::updateAmoledBlackEnabled,
        onUpdateWideDualLayout = viewModel::updateWideDualLayout,
        onOpenCarrierDirectory = onOpenCarrierDirectory,
        onUpdateAutoRefreshOnLaunch = viewModel::updateAutoRefreshOnLaunch,
        onUpdateAutoDetectClipboard = viewModel::updateAutoDetectClipboard,
        onUpdateAutoArchiveDays = viewModel::updateAutoArchiveDeliveredDays,
        onUpdateBackgroundSync = viewModel::updateBackgroundSync,
        onUpdateLiveUpdatesEnabled = viewModel::updateLiveUpdatesEnabled,
        onUpdateAutoCaptureNotifications = viewModel::updateAutoCaptureNotifications,
        onUpdateAutoCaptureRegisterImmediately = viewModel::updateAutoCaptureRegisterImmediately,
        onToggleCapturePackage = viewModel::toggleCapturePackage,
        onUpdateQuietHours = viewModel::updateQuietHours,
        onToggleNotifyPhase = viewModel::toggleNotifyPhase,
        onUpdateNotifyAnomalies = viewModel::updateNotifyAnomalies,
        onUpdatePersonalCustomsCode = viewModel::updatePersonalCustomsCode,
        onUpdateBiometricLock = viewModel::updateBiometricLock,
        onUpdateSwipeActions = viewModel::updateSwipeActions,
        onUpdateDoorLockHint = viewModel::updateDoorLockHint,
        onUpdateAutoLocalBackup = viewModel::updateAutoLocalBackupEnabled,
        onListLocalSnapshots = viewModel::listLocalSnapshots,
        onCreateLocalSnapshot = viewModel::createManualLocalSnapshot,
        onRestoreLocalSnapshot = viewModel::restoreLocalSnapshot,
        onUpdateSweetTrackerApiKey = viewModel::updateSweetTrackerApiKey,
        onUpdateCustomTrackerEndpoint = viewModel::updateCustomTrackerEndpoint,
        onLoadSampleShipments = viewModel::loadSampleShipments,
        onExportJson = { viewModel.exportBackupJson(includeSecrets = false) },
        onPreviewBackupJson = viewModel::previewBackupJson,
        onImportJson = viewModel::importBackupJson,
        onResetAllData = viewModel::resetAllData,
        onCheckForUpdate = { viewModel.checkForUpdate(manual = true, onFeedback = notify) },
        onNotify = notify
    )

    AppUpdateDialog(
        uiState = updateUiState,
        onDismiss = viewModel::dismissUpdateDialog,
        onStartDownload = viewModel::startUpdateDownloadAndInstall,
        onRetryInstall = viewModel::retryApkInstall,
        onOpenPermissionSettings = viewModel::openInstallUnknownSourcesSettings
    )
}
