package com.x2tora.torabox.ui.screens

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraBottomBar
import com.x2tora.torabox.ui.designsystem.ToraBottomBarItem
import com.x2tora.torabox.ui.designsystem.ToraBottomSheet
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraCollapsingTopBar
import com.x2tora.torabox.ui.designsystem.ToraCompactTopBar
import com.x2tora.torabox.ui.designsystem.ToraDivider
import com.x2tora.torabox.ui.designsystem.ToraFilterChip
import com.x2tora.torabox.ui.designsystem.ToraFloatingSelectionBar
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraMotion
import com.x2tora.torabox.ui.designsystem.ToraNavDisplay
import com.x2tora.torabox.ui.designsystem.ToraScaffold
import com.x2tora.torabox.ui.designsystem.ToraSettingRow
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraSnackbarDuration
import com.x2tora.torabox.ui.designsystem.ToraSnackbarHost
import com.x2tora.torabox.ui.designsystem.ToraSnackbarHostState
import com.x2tora.torabox.ui.designsystem.ToraSnackbarResult
import com.x2tora.torabox.ui.designsystem.ToraTextField
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.designsystem.rememberToraBackStack
import com.x2tora.torabox.ui.designsystem.rememberToraTopBarScrollState
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.viewmodel.ToraBoxViewModel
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
    val backStack = rememberToraBackStack<AppRoute>(AppRoute.Main)
    val snackbarHostState = remember { ToraSnackbarHostState() }
    val scope = rememberCoroutineScope()
    val colors = ToraTheme.colors
    var scannedWaybillForAddEdit by remember { mutableStateOf<String?>(null) }

    val notify: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.showSnackbar(
                message = message,
                duration = ToraSnackbarDuration.Short
            )
        }
    }

    val notifyWithUndo: (String, () -> Unit) -> Unit = { message, onUndo ->
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "되돌리기",
                withDismissAction = true,
                duration = ToraSnackbarDuration.Short
            )
            if (result == ToraSnackbarResult.ActionPerformed) {
                onUndo()
            }
        }
    }

    @Suppress("DEPRECATION")
    val rootClipboard = LocalClipboardManager.current

    LaunchedEffect(pendingShortcutAction) {
        when (pendingShortcutAction) {
            "com.x2tora.torabox.ACTION_SCAN_BARCODE" -> {
                backStack.push(AppRoute.BarcodeScanner(fromAddEdit = false))
                onConsumeShortcutAction()
            }
            "com.x2tora.torabox.ACTION_ADD_SHIPMENT" -> {
                backStack.push(AppRoute.AddEditShipment(null, null))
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
                            backStack.push(AppRoute.ShipmentDetail(added.id))
                        }.onFailure {
                            backStack.push(AppRoute.AddEditShipment(parsed.waybillNumber, parsed.carrierHintId))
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
            backStack.push(AppRoute.ShipmentDetail(pendingShipmentId))
            onConsumeShipmentId()
        }
    }

    LaunchedEffect(pendingSharedText) {
        if (!pendingSharedText.isNullOrBlank()) {
            val parsed = WaybillDetector.parseNotificationText(pendingSharedText)
            if (parsed.waybillNumber.length >= 6) {
                backStack.push(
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
            .background(colors.canvas)
    ) {
        CompositionLocalProvider(
            LocalWideDualLayoutEnabled provides state.settings.wideDualLayoutEnabled
        ) {
            ToraNavDisplay(backStack = backStack) { route ->
                when (route) {
                    AppRoute.Main -> MainTabsHost(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        notify = notify,
                        notifyWithUndo = notifyWithUndo,
                        onOpenDetail = { id -> backStack.push(AppRoute.ShipmentDetail(id)) },
                        onOpenAdd = { waybill, carrierId ->
                            backStack.push(AppRoute.AddEditShipment(waybill, carrierId))
                        },
                        onOpenScanner = {
                            backStack.push(AppRoute.BarcodeScanner(fromAddEdit = false))
                        },
                        onOpenSmartDetect = { backStack.push(AppRoute.SmartDetect) },
                        onOpenSettings = { backStack.push(AppRoute.Settings) }
                    )

                    is AppRoute.ShipmentDetail -> {
                        val shipment = state.shipments.find { it.id == route.shipmentId }
                        ShipmentDetailScreen(
                            shipment = shipment,
                            isRefreshing = route.shipmentId in refreshingIds,
                            snackbarHostState = snackbarHostState,
                            onBack = { backStack.pop() },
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
                                backStack.push(AppRoute.ShipmentDetail(linkedId))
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
                                        backStack.push(AppRoute.ShipmentDetail(linked.id))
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
                            backStack.push(AppRoute.BarcodeScanner(fromAddEdit = true))
                        },
                        isProbing = isProbing,
                        snackbarHostState = snackbarHostState,
                        onProbePreview = viewModel::probeMetadataPreview,
                        onSave = { record ->
                            viewModel.upsertShipment(record)
                            backStack.replaceTop(AppRoute.ShipmentDetail(record.id))
                            notify("새 송장을 등록했습니다")
                        },
                        onBack = { backStack.pop() },
                        onNotify = notify,
                        existingShipments = state.shipments,
                        onOpenExistingDetail = { existingId ->
                            backStack.replaceTop(AppRoute.ShipmentDetail(existingId))
                        }
                    )

                    is AppRoute.BarcodeScanner -> BarcodeScannerScreen(
                        onBarcodeDetected = { waybill ->
                            backStack.pop()
                            if (route.fromAddEdit) {
                                scannedWaybillForAddEdit = waybill
                            } else {
                                val guessedCarrier = WaybillDetector.recommendCarriers(waybill)
                                    .firstOrNull()?.carrier?.id
                                backStack.push(
                                    AppRoute.AddEditShipment(
                                        prefillWaybill = waybill,
                                        prefillCarrierId = guessedCarrier
                                    )
                                )
                            }
                            notify("스캔된 송장: $waybill")
                        },
                        onBack = { backStack.pop() }
                    )

                    AppRoute.SmartDetect -> ToraScaffold(
                        snackbarHost = { ToraSnackbarHost(hostState = snackbarHostState) },
                        topBar = {
                            ToraCompactTopBar(
                                title = "문자 · 알림톡 분석기",
                                navigationIcon = {
                                    ToraIconButton(onClick = { backStack.pop() }) {
                                        ToraMonoIcon(
                                            icon = SolarBoldDuotoneIcons.Back,
                                            contentDescription = "뒤로가기",
                                            tint = colors.textPrimary,
                                            size = 22.dp
                                        )
                                    }
                                }
                            )
                        }
                    ) {
                        SmartDetectScreen(
                            isProbing = isProbing,
                            onProbeAndAdd = { waybill, carrierId, itemHint, senderHint ->
                                viewModel.trackAndAddShipment(
                                    rawWaybill = waybill,
                                    preferredCarrierId = carrierId,
                                    itemNameHint = itemHint,
                                    senderNameHint = senderHint
                                ) { res ->
                                    res.onSuccess { added ->
                                        notify("송장을 분석·등록했습니다")
                                        backStack.replaceTop(AppRoute.ShipmentDetail(added.id))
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
                                    if (added > 0) backStack.pop()
                                }
                            },
                            onNotify = notify
                        )
                    }

                    AppRoute.CarrierDirectory -> ToraScaffold(
                        snackbarHost = { ToraSnackbarHost(hostState = snackbarHostState) },
                        topBar = {
                            ToraCompactTopBar(
                                title = "지원 택배사 도감",
                                navigationIcon = {
                                    ToraIconButton(onClick = { backStack.pop() }) {
                                        ToraMonoIcon(
                                            icon = SolarBoldDuotoneIcons.Back,
                                            contentDescription = "뒤로가기",
                                            tint = colors.textPrimary,
                                            size = 22.dp
                                        )
                                    }
                                }
                            )
                        }
                    ) {
                        CarrierDirectoryScreen(
                            onAddWithCarrier = { carrierId ->
                                backStack.push(AppRoute.AddEditShipment(null, carrierId))
                            }
                        )
                    }

                    AppRoute.Settings -> SettingsScreenHost(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        notify = notify,
                        onOpenCarrierDirectory = { backStack.push(AppRoute.CarrierDirectory) },
                        onBack = { backStack.pop() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabsHost(
    viewModel: ToraBoxViewModel,
    snackbarHostState: ToraSnackbarHostState,
    notify: (String) -> Unit,
    notifyWithUndo: (String, () -> Unit) -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenAdd: (String?, String?) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenSmartDetect: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshingIds by viewModel.refreshingIds.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbingWaybill.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val colors = ToraTheme.colors
    val hostContext = LocalContext.current
    val focusManager = LocalFocusManager.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=배송, 1=보관함
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var isHomeSearchVisible by remember { mutableStateOf(false) }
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
    val archiveListState = rememberLazyListState()
    val homeTopBarScrollState = rememberToraTopBarScrollState()
    val archiveTopBarScrollState = rememberToraTopBarScrollState()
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

    val tabTitles = listOf("토라박스", "보관함 · 리포트")
    val activeTopBarScrollState = if (selectedTab == 0) homeTopBarScrollState else archiveTopBarScrollState
    val outForDeliveryCount = remember(state.shipments) {
        state.shipments.count { !it.isArchived && it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
    }

    ToraScaffold(
        snackbarHost = { ToraSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ToraCollapsingTopBar(
                title = tabTitles[selectedTab],
                scrollState = activeTopBarScrollState,
                actions = {
                    if (selectedTab == 0) {
                        ToraIconButton(
                            onClick = { isHomeSearchVisible = !isHomeSearchVisible }
                        ) {
                            ToraMonoIcon(
                                icon = SolarBoldDuotoneIcons.Search,
                                contentDescription = "배송 검색",
                                tint = if (isHomeSearchVisible) colors.brandPrimary else colors.textPrimary,
                                size = 22.dp
                            )
                        }
                        ToraIconButton(
                            onClick = {
                                showQuickAddSheet = false
                                onOpenScanner()
                            }
                        ) {
                            ToraMonoIcon(
                                icon = ToraCustomIcons.BarcodeFrame,
                                contentDescription = "바코드 스캔",
                                tint = colors.textPrimary,
                                size = 22.dp
                            )
                        }
                    }
                    ToraIconButton(
                        onClick = {
                            showQuickAddSheet = false
                            onOpenSettings()
                        }
                    ) {
                        ToraMonoIcon(
                            icon = SolarBoldDuotoneIcons.Settings,
                            contentDescription = "설정 및 백업",
                            tint = colors.textPrimary,
                            size = 23.dp
                        )
                    }
                }
            )
        },
        bottomBar = {
            val navSelectedIndex = when {
                showQuickAddSheet -> 1
                selectedTab == 0 -> 0
                else -> 2
            }
            val currentTabIds = remember(state.shipments, selectedTab) {
                if (selectedTab == 0) state.shipments.filter { !it.isArchived }.map { it.id }
                else state.shipments.map { it.id }
            }
            val allSelectedInTab = currentTabIds.isNotEmpty() && currentTabIds.all { it in selectedIds }

            AnimatedContent(
                targetState = isSelectionMode,
                transitionSpec = {
                    val slideSpec = spring<IntOffset>(
                        dampingRatio = 0.78f,
                        stiffness = 420f
                    )
                    (slideInVertically(animationSpec = slideSpec) { it } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(animationSpec = tween(160)) { it } + fadeOut(tween(140)))
                },
                label = "bottomBarSelectionTransition"
            ) { selecting ->
                if (selecting) {
                    ToraFloatingSelectionBar(
                        selectedCount = selectedIds.size,
                        allSelected = allSelectedInTab,
                        archiveLabel = if (selectedTab == 0) "보관" else "복원",
                        showPinAction = selectedTab == 0,
                        onToggleSelectAll = {
                            if (allSelectedInTab) {
                                selectedIds = emptySet()
                            } else {
                                selectedIds = currentTabIds.toSet()
                            }
                        },
                        onPinSelected = {
                            val targets = selectedIds
                            val count = targets.size
                            viewModel.togglePinShipments(targets)
                            clearSelection()
                            notify("${count}건의 고정 상태를 변경했어요")
                        },
                        onArchiveSelected = {
                            val targets = selectedIds
                            val count = targets.size
                            val toArchived = selectedTab == 0
                            viewModel.archiveShipments(targets, archived = toArchived)
                            clearSelection()
                            if (toArchived) {
                                notifyWithUndo("${count}건을 보관함으로 이동했어요") {
                                    viewModel.archiveShipments(targets, archived = false)
                                }
                            } else {
                                notifyWithUndo("${count}건을 배송 목록으로 복원했어요") {
                                    viewModel.archiveShipments(targets, archived = true)
                                }
                            }
                        },
                        onDeleteSelected = {
                            if (selectedIds.isNotEmpty()) showBatchDeleteConfirm = true
                        },
                        onExitSelection = clearSelection
                    )
                } else {
                    ToraBottomBar(
                        items = listOf(
                            ToraBottomBarItem(
                                label = "배송",
                                icon = ToraCustomIcons.ParcelBox,
                                badgeCount = outForDeliveryCount
                            ),
                            ToraBottomBarItem(
                                label = "등록",
                                icon = SolarBoldDuotoneIcons.Add
                            ),
                            ToraBottomBarItem(
                                label = "보관함",
                                icon = ToraCustomIcons.ArchiveBox
                            )
                        ),
                        selectedIndex = navSelectedIndex,
                        onItemSelected = { idx ->
                            when (idx) {
                                0 -> {
                                    showQuickAddSheet = false
                                    if (selectedTab == 0) {
                                        tabScope.launch {
                                            homeListState.animateScrollToItem(0)
                                            homeTopBarScrollState.expand()
                                        }
                                    } else {
                                        clearSelection()
                                        selectedTab = 0
                                    }
                                }
                                1 -> {
                                    focusManager.clearFocus()
                                    showQuickAddSheet = true
                                }
                                2 -> {
                                    showQuickAddSheet = false
                                    if (selectedTab == 1) {
                                        tabScope.launch {
                                            archiveListState.animateScrollToItem(0)
                                            archiveTopBarScrollState.expand()
                                        }
                                    } else {
                                        clearSelection()
                                        selectedTab = 1
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    ) {
        Crossfade(
            targetState = selectedTab,
            animationSpec = tween(ToraMotion.FeedbackMs, easing = ToraMotion.Easing),
            label = "mainTabCrossfade"
        ) { tab ->
            when (tab) {
                0 -> HomeScreen(
                    listState = homeListState,
                    topBarScrollState = homeTopBarScrollState,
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
                    onRefreshAllActive = {
                        viewModel.refreshAllActiveShipments { ok, total ->
                            notify(if (total == 0) "새로고침할 배송이 없습니다" else "${total}건 중 ${ok}건 업데이트 완료")
                        }
                    },
                    onLoadSampleShipments = {
                        viewModel.loadSampleShipments()
                        notify("샘플 배송 3건을 추가했습니다")
                    },
                    onNavigateToSmartDetect = onOpenSmartDetect,
                    onNotify = notify,
                    isSelectionMode = isSelectionMode,
                    selectedIds = selectedIds,
                    onEnterSelectionMode = enterSelectionMode,
                    onToggleSelect = toggleSelection,
                    onSelectAll = { ids ->
                        isSelectionMode = ids.isNotEmpty()
                        selectedIds = ids.toSet()
                    },
                    onClearSelection = clearSelection,
                    onArchiveSelected = {
                        val targets = selectedIds
                        val count = targets.size
                        viewModel.archiveShipments(targets, archived = true)
                        clearSelection()
                        notifyWithUndo("${count}건을 보관함으로 이동했어요") {
                            viewModel.archiveShipments(targets, archived = false)
                        }
                    },
                    onRequestDeleteSelected = {
                        if (selectedIds.isNotEmpty()) showBatchDeleteConfirm = true
                    },
                    onOpenScanner = onOpenScanner,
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

                else -> ArchiveStatsScreen(
                    listState = archiveListState,
                    topBarScrollState = archiveTopBarScrollState,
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
                    onSelectAll = { ids ->
                        isSelectionMode = ids.isNotEmpty()
                        selectedIds = ids.toSet()
                    },
                    onClearSelection = clearSelection,
                    onRestoreSelected = {
                        val targets = selectedIds
                        val count = targets.size
                        viewModel.archiveShipments(targets, archived = false)
                        clearSelection()
                        notifyWithUndo("${count}건을 배송 목록으로 복원했어요") {
                            viewModel.archiveShipments(targets, archived = true)
                        }
                    },
                    onRequestDeleteSelected = {
                        if (selectedIds.isNotEmpty()) showBatchDeleteConfirm = true
                    },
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
    val typo = ToraTheme.typography

    ToraBottomSheet(
        show = showQuickAddSheet,
        title = "송장 빠른 등록",
        onDismissRequest = { showQuickAddSheet = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToraTextField(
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
                    trailingIcon = {
                        if (quickSheetInput.isNotEmpty()) {
                            ToraIconButton(onClick = { quickSheetInput = "" }, size = 28.dp) {
                                ToraMonoIcon(
                                    icon = SolarBoldDuotoneIcons.Clear,
                                    contentDescription = "지우기",
                                    tint = colors.textMuted,
                                    size = 16.dp
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ToraIconButton(
                    onClick = {
                        val clip = clipboardManager.getText()?.text.orEmpty()
                        if (clip.isBlank()) {
                            notify("클립보드가 비어 있습니다")
                        } else {
                            quickSheetInput = clip
                        }
                    },
                    size = 48.dp,
                    containerColor = colors.brandSoft
                ) {
                    ToraDuotoneIcon(
                        icon = SolarBoldDuotoneIcons.Paste,
                        contentDescription = "붙여넣기",
                        size = 20.dp
                    )
                }
            }

            AnimatedVisibility(
                visible = sheetRecs.isNotEmpty(),
                enter = ToraBoxMotion.expandEnter(),
                exit = ToraBoxMotion.shrinkExit()
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        ToraFilterChip(
                            label = "자동 탐지",
                            selected = sheetSelectedCarrierId == null,
                            onClick = { sheetSelectedCarrierId = null }
                        )
                    }
                    items(sheetRecs, key = { it.carrier.id }) { rec ->
                        ToraFilterChip(
                            label = "${rec.carrier.shortName} ${rec.confidencePercent}%",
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ToraShapes.control)
                            .background(colors.statusOutForDelivery.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicText(
                            text = "이미 등록된 송장입니다",
                            style = typo.labelMedium.copy(
                                color = colors.statusOutForDelivery,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        ToraBadge(
                            text = "상세 바로가기",
                            backgroundColor = colors.surface,
                            contentColor = colors.brandTextOnSoft,
                            onClick = {
                                showQuickAddSheet = false
                                onOpenDetail(dup.id)
                            }
                        )
                    }
                }
            }

            ToraButton(
                text = if (isProbing) "조회 중..." else "조회 및 등록",
                enabled = !isProbing && sheetWaybill.length >= 6,
                onClick = {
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
                variant = ToraButtonVariant.Primary,
                modifier = Modifier.fillMaxWidth()
            )

            ToraDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToraButton(
                    text = "바코드 스캔",
                    leadingIcon = ToraCustomIcons.BarcodeFrame,
                    onClick = {
                        showQuickAddSheet = false
                        onOpenScanner()
                    },
                    variant = ToraButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                ToraButton(
                    text = "문자 분석",
                    leadingIcon = ToraCustomIcons.SmsParseBubble,
                    onClick = {
                        showQuickAddSheet = false
                        onOpenSmartDetect()
                    },
                    variant = ToraButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                ToraButton(
                    text = "직접 입력",
                    leadingIcon = ToraCustomIcons.WaybillSlip,
                    onClick = {
                        showQuickAddSheet = false
                        onOpenAdd(sheetWaybill.ifBlank { null }, sheetSelectedCarrierId ?: sheetParsed.carrierHintId)
                    },
                    variant = ToraButtonVariant.Secondary,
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
    snackbarHostState: ToraSnackbarHostState,
    notify: (String) -> Unit,
    onOpenCarrierDirectory: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val colors = ToraTheme.colors

    ToraScaffold(
        snackbarHost = { ToraSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ToraCompactTopBar(
                title = "설정",
                navigationIcon = {
                    ToraIconButton(onClick = onBack) {
                        ToraMonoIcon(
                            icon = SolarBoldDuotoneIcons.Back,
                            contentDescription = "뒤로가기",
                            tint = colors.textPrimary,
                            size = 22.dp
                        )
                    }
                }
            )
        }
    ) {
        MoreSettingsScreen(
            state = state,
            updateUiState = updateUiState,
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
}
