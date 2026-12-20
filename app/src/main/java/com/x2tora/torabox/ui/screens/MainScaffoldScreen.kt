package com.x2tora.torabox.ui.screens

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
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
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.viewmodel.ToraBoxViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object Main : AppRoute

    @Serializable
    data class ShipmentDetail(val shipmentId: String) : AppRoute

    @Serializable
    data class AddEditShipment(
        val prefillWaybill: String? = null,
        val prefillCarrierId: String? = null,
        val prefillItemName: String? = null,
        val prefillSenderName: String? = null
    ) : AppRoute

    @Serializable
    data class BarcodeScanner(val fromAddEdit: Boolean = false) : AppRoute

    @Serializable
    data object SmartDetect : AppRoute

    @Serializable
    data object CarrierDirectory : AppRoute

    @Serializable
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
    val backStack = rememberNavBackStack<AppRoute>(AppRoute.Main)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val surfaceBg = MiuixTheme.colorScheme.surface
    var scannedWaybillForAddEdit by remember { mutableStateOf<String?>(null) }

    val notify: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    val notifyWithUndo: (String, () -> Unit) -> Unit = { message, onUndo ->
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "되돌리기",
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndo()
            }
        }
    }

    @Suppress("DEPRECATION")
    val rootClipboard = LocalClipboardManager.current

    LaunchedEffect(pendingShortcutAction) {
        when (pendingShortcutAction) {
            "com.x2tora.torabox.ACTION_SCAN_BARCODE" -> {
                backStack.add(AppRoute.BarcodeScanner(fromAddEdit = false))
                onConsumeShortcutAction()
            }
            "com.x2tora.torabox.ACTION_ADD_SHIPMENT" -> {
                backStack.add(AppRoute.AddEditShipment(null, null))
                onConsumeShortcutAction()
            }
            "com.x2tora.torabox.ACTION_CLIPBOARD_TRACK" -> {
                val clip = rootClipboard.getText()?.text.orEmpty()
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
                            backStack.add(AppRoute.ShipmentDetail(added.id))
                        }.onFailure {
                            backStack.add(AppRoute.AddEditShipment(parsed.waybillNumber, parsed.carrierHintId))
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
            backStack.add(AppRoute.ShipmentDetail(pendingShipmentId))
            onConsumeShipmentId()
        }
    }

    LaunchedEffect(pendingSharedText) {
        if (!pendingSharedText.isNullOrBlank()) {
            val parsed = WaybillDetector.parseNotificationText(pendingSharedText)
            if (parsed.waybillNumber.length >= 6) {
                backStack.add(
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
            .background(surfaceBg)
    ) {
        CompositionLocalProvider(
            LocalWideDualLayoutEnabled provides state.settings.wideDualLayoutEnabled
        ) {
            NavDisplay(
                backStack = backStack,
                onBack = {
                    if (backStack.size > 1) {
                        backStack.removeAt(backStack.lastIndex)
                    }
                },
                transition = NavTransitions.MiuixDefault
            ) {
                entry<AppRoute.Main> {
                    MainTabsHost(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        notify = notify,
                        notifyWithUndo = notifyWithUndo,
                        onOpenDetail = { id -> backStack.add(AppRoute.ShipmentDetail(id)) },
                        onOpenAdd = { waybill, carrierId ->
                            backStack.add(AppRoute.AddEditShipment(waybill, carrierId))
                        },
                        onOpenScanner = {
                            backStack.add(AppRoute.BarcodeScanner(fromAddEdit = false))
                        },
                        onOpenSmartDetect = { backStack.add(AppRoute.SmartDetect) },
                        onOpenSettings = { backStack.add(AppRoute.Settings) }
                    )
                }

                entry<AppRoute.ShipmentDetail> { route ->
                    val shipment = state.shipments.find { it.id == route.shipmentId }
                    ShipmentDetailScreen(
                        shipment = shipment,
                        isRefreshing = route.shipmentId in refreshingIds,
                        snackbarHostState = snackbarHostState,
                        onBack = {
                            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                        },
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
                        onToggleLiveUpdate = viewModel::toggleLiveUpdatePin
                    )
                }

                entry<AppRoute.AddEditShipment> { route ->
                    AddEditShipmentScreen(
                        prefillWaybill = route.prefillWaybill,
                        prefillCarrierId = route.prefillCarrierId,
                        prefillItemName = route.prefillItemName,
                        prefillSenderName = route.prefillSenderName,
                        scannedWaybill = scannedWaybillForAddEdit,
                        onConsumeScannedWaybill = { scannedWaybillForAddEdit = null },
                        onOpenScanner = {
                            backStack.add(AppRoute.BarcodeScanner(fromAddEdit = true))
                        },
                        isProbing = isProbing,
                        snackbarHostState = snackbarHostState,
                        onProbePreview = viewModel::probeMetadataPreview,
                        onSave = { record ->
                            viewModel.upsertShipment(record)
                            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                            backStack.add(AppRoute.ShipmentDetail(record.id))
                            notify("새 송장을 등록했습니다")
                        },
                        onBack = {
                            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                        },
                        onNotify = notify
                    )
                }

                entry<AppRoute.BarcodeScanner> { route ->
                    BarcodeScannerScreen(
                        onBarcodeDetected = { waybill ->
                            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                            if (route.fromAddEdit) {
                                scannedWaybillForAddEdit = waybill
                            } else {
                                val guessedCarrier = WaybillDetector.recommendCarriers(waybill)
                                    .firstOrNull()?.carrier?.id
                                backStack.add(
                                    AppRoute.AddEditShipment(
                                        prefillWaybill = waybill,
                                        prefillCarrierId = guessedCarrier
                                    )
                                )
                            }
                            notify("스캔된 송장: $waybill")
                        },
                        onBack = {
                            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                        }
                    )
                }

                entry<AppRoute.SmartDetect> {
                    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = surfaceBg,
                        snackbarHost = { SnackbarHost(state = snackbarHostState) },
                        topBar = {
                            SmallTopAppBar(
                                title = "문자 · 알림톡 분석기",
                                scrollBehavior = scrollBehavior,
                                navigationIcon = {
                                    IconButton(
                                        onClick = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(imageVector = MiuixIcons.Back, contentDescription = "뒤로가기")
                                    }
                                }
                            )
                        }
                    ) { paddingValues ->
                        SmartDetectScreen(
                            isProbing = isProbing,
                            scrollBehavior = scrollBehavior,
                            topInset = paddingValues.calculateTopPadding(),
                            bottomBarExtraPadding = paddingValues.calculateBottomPadding(),
                            onProbeAndAdd = { waybill, carrierId, itemHint, senderHint ->
                                viewModel.trackAndAddShipment(
                                    rawWaybill = waybill,
                                    preferredCarrierId = carrierId,
                                    itemNameHint = itemHint,
                                    senderNameHint = senderHint
                                ) { res ->
                                    res.onSuccess { added ->
                                        notify("송장을 분석·등록했습니다")
                                        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                        backStack.add(AppRoute.ShipmentDetail(added.id))
                                    }.onFailure { err ->
                                        notify(err.message ?: "배송 정보를 찾지 못했습니다")
                                    }
                                }
                            },
                            onNotify = notify
                        )
                    }
                }

                entry<AppRoute.CarrierDirectory> {
                    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = surfaceBg,
                        snackbarHost = { SnackbarHost(state = snackbarHostState) },
                        topBar = {
                            SmallTopAppBar(
                                title = "지원 택배사 도감",
                                scrollBehavior = scrollBehavior,
                                navigationIcon = {
                                    IconButton(
                                        onClick = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(imageVector = MiuixIcons.Back, contentDescription = "뒤로가기")
                                    }
                                }
                            )
                        }
                    ) { paddingValues ->
                        CarrierDirectoryScreen(
                            scrollBehavior = scrollBehavior,
                            topInset = paddingValues.calculateTopPadding(),
                            bottomBarExtraPadding = paddingValues.calculateBottomPadding(),
                            onAddWithCarrier = { carrierId ->
                                backStack.add(AppRoute.AddEditShipment(null, carrierId))
                            }
                        )
                    }
                }

                entry<AppRoute.Settings> {
                    SettingsScreenHost(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        notify = notify,
                        onOpenCarrierDirectory = { backStack.add(AppRoute.CarrierDirectory) },
                        onBack = {
                            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabsHost(
    viewModel: ToraBoxViewModel,
    snackbarHostState: SnackbarHostState,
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
    val surfaceBg = MiuixTheme.colorScheme.surface
    val hostContext = LocalContext.current
    val focusManager = LocalFocusManager.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=배송, 1=보관함
    var showQuickAddSheet by remember { mutableStateOf(false) }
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

    val tabTitles = listOf("토라박스", "보관함 · 통계")
    val scrollBehavior0 = MiuixScrollBehavior(state = rememberTopAppBarState())
    val scrollBehavior1 = MiuixScrollBehavior(state = rememberTopAppBarState())
    val activeScrollBehavior = if (selectedTab == 0) scrollBehavior0 else scrollBehavior1

    val activeCount = remember(state.shipments) {
        state.shipments.count { !it.isArchived && it.currentPhase != StandardDeliveryPhase.DELIVERED }
    }
    val outForDeliveryCount = remember(state.shipments) {
        state.shipments.count { !it.isArchived && it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = surfaceBg,
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = tabTitles[selectedTab],
                scrollBehavior = activeScrollBehavior,
                actions = {
                    IconButton(
                        onClick = {
                            showQuickAddSheet = false
                            onOpenSettings()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Regular.Settings,
                            contentDescription = "설정 및 백업",
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceBg)
            ) {
                HorizontalDivider(modifier = Modifier.align(Alignment.TopCenter))
                NavigationBar(
                    showDivider = false,
                    defaultWindowInsetsPadding = true,
                    mode = NavigationBarDisplayMode.IconAndText,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = {
                            if (selectedTab != 0) clearSelection()
                            selectedTab = 0
                        },
                        icon = MiuixIcons.Regular.Home,
                        label = "배송",
                        badge = if (activeCount > 0) {
                            {
                                if (outForDeliveryCount > 0) {
                                    Box(modifier = Modifier.offset(x = 6.dp, y = (-3).dp)) {
                                        Badge { Text(outForDeliveryCount.toString()) }
                                    }
                                } else {
                                    Box(modifier = Modifier.offset(x = 6.dp, y = (-4).dp)) {
                                        Badge(modifier = Modifier.size(7.dp))
                                    }
                                }
                            }
                        } else null
                    )
                    NavigationBarItem(
                        selected = showQuickAddSheet,
                        onClick = {
                            focusManager.clearFocus()
                            showQuickAddSheet = true
                        },
                        icon = MiuixIcons.Add,
                        label = "등록"
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = {
                            if (selectedTab != 1) clearSelection()
                            selectedTab = 1
                        },
                        icon = MiuixIcons.Regular.Folder,
                        label = "보관함"
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 200),
                label = "mainTabCrossfade"
            ) { tab ->
                when (tab) {
                    0 -> HomeScreen(
                        listState = homeListState,
                        state = state,
                        refreshingIds = refreshingIds,
                        isProbing = isProbing,
                        scrollBehavior = scrollBehavior0,
                        contentPadding = paddingValues,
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
                        state = state,
                        refreshingIds = refreshingIds,
                        scrollBehavior = scrollBehavior1,
                        contentPadding = paddingValues,
                        onOpenShipmentDetail = onOpenDetail,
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
                        }
                    )
                }
            }

            // Native Miuix OverlayBottomSheet for Quick Add (replaces Liquid Glass floating menu)
            OverlayBottomSheet(
                show = showQuickAddSheet,
                title = "송장 빠른 등록",
                onDismissRequest = { showQuickAddSheet = false }
            ) {
                Column(modifier = Modifier.navigationBarsPadding().padding(bottom = 20.dp)) {
                    BasicComponent(
                        title = "바코드 · QR 스캔",
                        summary = "택배 상자나 영수증 바코드를 카메라로 즉시 인식합니다",
                        onClick = {
                            showQuickAddSheet = false
                            onOpenScanner()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    BasicComponent(
                        title = "클립보드 송장 즉시 조회",
                        summary = "복사한 송장번호나 안내 문자에서 자동 추출·등록",
                        onClick = {
                            showQuickAddSheet = false
                            val clip = clipboardManager.getText()?.text.orEmpty()
                            val parsed = WaybillDetector.parseNotificationText(clip)
                            if (parsed.waybillNumber.length < 6) {
                                notify("클립보드에서 유효한 송장번호를 찾지 못했습니다")
                            } else {
                                viewModel.trackAndAddShipment(
                                    rawWaybill = parsed.waybillNumber,
                                    preferredCarrierId = parsed.carrierHintId,
                                    itemNameHint = parsed.itemNameHint,
                                    senderNameHint = parsed.senderNameHint
                                ) { res ->
                                    res.onSuccess { added ->
                                        notify("클립보드 송장을 조회·등록했습니다")
                                        onOpenDetail(added.id)
                                    }.onFailure {
                                        onOpenAdd(parsed.waybillNumber, parsed.carrierHintId)
                                    }
                                }
                            }
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    BasicComponent(
                        title = "운송장 직접 등록",
                        summary = "택배사 선택 · 물품명 조회 후 직접 저장",
                        onClick = {
                            showQuickAddSheet = false
                            onOpenAdd(null, null)
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    BasicComponent(
                        title = "문자 · 알림톡 분석기",
                        summary = "긴 배송 안내 메시지를 통째로 붙여넣어 분석",
                        onClick = {
                            showQuickAddSheet = false
                            onOpenSmartDetect()
                        }
                    )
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
                    "'${record.displayTitle(shortName)}'(${record.waybillNumber}) 배송 기록을 삭제할까요?"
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
    }
}

@Composable
private fun SettingsScreenHost(
    viewModel: ToraBoxViewModel,
    snackbarHostState: SnackbarHostState,
    notify: (String) -> Unit,
    onOpenCarrierDirectory: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())
    val surfaceBg = MiuixTheme.colorScheme.surface

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = surfaceBg,
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
        topBar = {
            SmallTopAppBar(
                title = "설정",
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = "뒤로가기",
                            tint = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            MoreSettingsScreen(
                state = state,
                scrollBehavior = scrollBehavior,
                topInset = paddingValues.calculateTopPadding(),
                updateUiState = updateUiState,
                onUpdateTheme = viewModel::updateTheme,
                onUpdateThemeColorStyle = viewModel::updateThemeColorStyle,
                onUpdateCustomKeyColor = viewModel::updateCustomKeyColor,
                onUpdateWideDualLayout = viewModel::updateWideDualLayout,
                onOpenCarrierDirectory = onOpenCarrierDirectory,
                onUpdateAutoRefreshOnLaunch = viewModel::updateAutoRefreshOnLaunch,
                onUpdateAutoDetectClipboard = viewModel::updateAutoDetectClipboard,
                onUpdateAutoArchiveDays = viewModel::updateAutoArchiveDeliveredDays,
                onUpdateBackgroundSync = viewModel::updateBackgroundSync,
                onUpdateLiveUpdatesEnabled = viewModel::updateLiveUpdatesEnabled,
                onUpdateAutoCaptureNotifications = viewModel::updateAutoCaptureNotifications,
                onUpdateAutoCaptureRegisterImmediately = viewModel::updateAutoCaptureRegisterImmediately,
                onUpdateQuietHours = viewModel::updateQuietHours,
                onUpdateNotifyAnomalies = viewModel::updateNotifyAnomalies,
                onUpdatePersonalCustomsCode = viewModel::updatePersonalCustomsCode,
                onUpdateBiometricLock = viewModel::updateBiometricLock,
                onUpdateSwipeActions = viewModel::updateSwipeActions,
                onUpdateDoorLockHint = viewModel::updateDoorLockHint,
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
}
