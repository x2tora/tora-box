package com.x2tora.torabox.ui.screens

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.ui.components.AppUpdateDialog
import com.x2tora.torabox.ui.components.ConfirmActionDialog
import com.x2tora.torabox.ui.designsystem.IrisToastHost
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.rememberIrisToastHostState
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraStateTransition
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.viewmodel.ToraBoxViewModel
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.core.IrisTheme
import dev.irisui.navigation.IrisBottomNavPill
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.IrisPageHost
import dev.irisui.navigation.NavCenterAction
import dev.irisui.navigation.NavItem
import dev.irisui.navigation.rememberPageStack
import dev.irisui.navigation.titleScrollOffset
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
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val pageStack = rememberPageStack<AppRoute>(AppRoute.Main)
    val toastHostState = rememberIrisToastHostState()
    val colors = IrisTheme.colors
    var scannedWaybillForAddEdit by remember { mutableStateOf<String?>(null) }

    val undoLabel = stringResource(R.string.action_undo)
    val clipboardTrackedMsg = stringResource(R.string.toast_clipboard_tracked)
    val clipboardNotFoundMsg = stringResource(R.string.toast_clipboard_not_found)
    val sharedLoadedMsg = stringResource(R.string.toast_shared_loaded)
    val sharedNotFoundMsg = stringResource(R.string.toast_shared_not_found)
    val deletedSingleDoneMsg = stringResource(R.string.toast_deleted_single_done)
    val linkedConnectedMsg = stringResource(R.string.toast_linked_connected)
    val linkedFailedMsg = stringResource(R.string.toast_linked_failed)
    val shipmentAddedMsg = stringResource(R.string.toast_shipment_added)
    val scannedWaybillFmt = stringResource(R.string.toast_scanned_waybill)
    val detectedAddedMsg = stringResource(R.string.toast_shipment_detected_added)
    val infoNotFoundMsg = stringResource(R.string.toast_track_info_not_found)
    val batchAddedFmt = stringResource(R.string.toast_batch_added)
    val batchSkippedFmt = stringResource(R.string.toast_batch_skipped_suffix)

    val notify: (String) -> Unit = { message ->
        toastHostState.show(message = message)
    }

    val notifyWithUndo: (String, () -> Unit) -> Unit = { message, onUndo ->
        toastHostState.show(
            message = message,
            actionLabel = undoLabel,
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
                            notify(clipboardTrackedMsg)
                            pageStack.push(AppRoute.ShipmentDetail(added.id))
                        }.onFailure {
                            pageStack.push(AppRoute.AddEditShipment(parsed.waybillNumber, parsed.carrierHintId))
                        }
                    }
                } else {
                    notify(clipboardNotFoundMsg)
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
                notify(sharedLoadedMsg)
            } else {
                notify(sharedNotFoundMsg)
            }
            onConsumeSharedText()
        }
    }

    val toastBottomPadding by animateDpAsState(
        targetValue = if (pageStack.current == AppRoute.Main) 104.dp else 24.dp,
        label = "toastBottomPadding"
    )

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
                                notify(deletedSingleDoneMsg)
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
                                        notify(linkedConnectedMsg)
                                        pageStack.push(AppRoute.ShipmentDetail(linked.id))
                                    }.onFailure { err ->
                                        notify(err.message ?: linkedFailedMsg)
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
                            notify(shipmentAddedMsg)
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
                            notify(String.format(scannedWaybillFmt, waybill))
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
                                    notify(detectedAddedMsg)
                                    pageStack.replaceTop(AppRoute.ShipmentDetail(added.id))
                                }.onFailure { err ->
                                    notify(err.message ?: infoNotFoundMsg)
                                }
                            }
                        },
                        onBatchProbeAndAdd = { items ->
                            viewModel.batchTrackAndAddShipments(items) { added, skipped, total ->
                                val msg = buildString {
                                    append(String.format(batchAddedFmt, total, added))
                                    if (skipped > 0) append(String.format(batchSkippedFmt, skipped))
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

        AppUpdateDialog(
            uiState = updateUiState,
            onDismiss = viewModel::dismissUpdateDialog,
            onStartDownload = viewModel::startUpdateDownloadAndInstall,
            onRetryInstall = viewModel::retryApkInstall,
            onOpenPermissionSettings = viewModel::openInstallUnknownSourcesSettings
        )

        IrisToastHost(
            hostState = toastHostState,
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)
                )
                .padding(bottom = toastBottomPadding)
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
    val colors = IrisTheme.colors
    val motion = ToraIrisTheme.motion
    val haptics = rememberToraHaptics()
    val hostContext = LocalContext.current
    val focusManager = LocalFocusManager.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=배송, 1=분석기, 2=보관함, 3=리포트
    var splitSelectedShipmentId by remember { mutableStateOf<String?>(null) }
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

    val backAgainExitMsg = stringResource(R.string.toast_back_again_exit)
    val pinUpdatedFmt = stringResource(R.string.toast_pin_updated)
    val movedArchiveCountFmt = stringResource(R.string.toast_moved_to_archive_count)
    val restoredCountFmt = stringResource(R.string.toast_restored_count)
    val deliveredArchivedFmt = stringResource(R.string.toast_delivered_archived_count)
    val movedArchiveMsg = stringResource(R.string.toast_moved_to_archive)
    val restoredSingleMsg = stringResource(R.string.toast_restored_single)
    val pinSingleUpdatedMsg = stringResource(R.string.toast_pin_single_updated)
    val refreshNoneMsg = stringResource(R.string.toast_refresh_none)
    val refreshDoneFmt = stringResource(R.string.toast_refresh_done)
    val samplesAddedMsg = stringResource(R.string.toast_samples_added)
    val trackedAddedMsg = stringResource(R.string.toast_shipment_tracked_added)
    val trackFailedManualMsg = stringResource(R.string.toast_track_failed_manual)
    val detectedAddedMsg = stringResource(R.string.toast_shipment_detected_added)
    val infoNotFoundMsg = stringResource(R.string.toast_track_info_not_found)
    val batchAddedFmt = stringResource(R.string.toast_batch_added)
    val batchSkippedFmt = stringResource(R.string.toast_batch_skipped_suffix)
    val deletedCountFmt = stringResource(R.string.toast_deleted_count)
    val deletedSingleMsg = stringResource(R.string.toast_deleted_single)
    val linkedConnectedMsg = stringResource(R.string.toast_linked_connected)
    val linkedFailedMsg = stringResource(R.string.toast_linked_failed)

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
                    notify(backAgainExitMsg)
                }
            }
        }
    }

    val activeShipments = remember(state.shipments) { state.shipments.filter { !it.isArchived } }
    val outForDeliveryCount = remember(activeShipments) {
        activeShipments.count { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
    }
    val archivedCount = remember(state.shipments) { state.shipments.count { it.isArchived } }
    val navShipmentsLabel = stringResource(R.string.nav_shipments)
    val navDetectLabel = stringResource(R.string.nav_detect)
    val navArchiveLabel = stringResource(R.string.nav_archive)
    val navReportLabel = stringResource(R.string.nav_report)

    val navItems = remember(outForDeliveryCount, navShipmentsLabel, navDetectLabel, navArchiveLabel, navReportLabel) {
        listOf(
            NavItem(
                label = navShipmentsLabel,
                icon = SolarBoldDuotoneIcons.ParcelBoxLinear,
                selectedIcon = SolarBoldDuotoneIcons.ParcelBox.vector,
                badgeCount = outForDeliveryCount
            ),
            NavItem(
                label = navDetectLabel,
                icon = SolarBoldDuotoneIcons.SmsParseLinear,
                selectedIcon = SolarBoldDuotoneIcons.SmsParse.vector
            ),
            NavItem(
                label = navArchiveLabel,
                icon = SolarBoldDuotoneIcons.ArchiveBoxLinear,
                selectedIcon = SolarBoldDuotoneIcons.ArchiveBox.vector
            ),
            NavItem(
                label = navReportLabel,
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
        isSelectionMode -> stringResource(R.string.header_selected_count, selectedIds.size)
        selectedTab == 0 -> stringResource(R.string.app_name)
        selectedTab == 1 -> navDetectLabel
        selectedTab == 2 -> navArchiveLabel
        else -> navReportLabel
    }
    val activeSubtitle = when {
        isSelectionMode -> null
        selectedTab == 0 -> if (outForDeliveryCount > 0) {
            stringResource(R.string.header_today_arriving, outForDeliveryCount)
        } else {
            stringResource(R.string.header_in_transit_count, activeShipments.size)
        }
        selectedTab == 1 -> stringResource(R.string.header_detect_subtitle)
        selectedTab == 2 -> stringResource(R.string.header_archive_subtitle, state.shipments.size, archivedCount)
        else -> stringResource(R.string.header_report_subtitle)
    }
    val currentTabIds = remember(state.shipments, selectedTab) {
        when (selectedTab) {
            0 -> state.shipments.filter { !it.isArchived }.map { it.id }
            2 -> state.shipments.map { it.id }
            else -> emptyList()
        }
    }
    val allSelectedInTab = currentTabIds.isNotEmpty() && currentTabIds.all { it in selectedIds }

    val effectiveSplitShipment = remember(splitSelectedShipmentId, state.shipments, activeShipments) {
        splitSelectedShipmentId?.let { id -> state.shipments.find { it.id == id } }
            ?: activeShipments.firstOrNull()
    }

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
                    contentDescription = stringResource(R.string.cd_cancel_selection),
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
                        contentDescription = stringResource(R.string.cd_search_shipments),
                        style = IconButtonStyle.Glass,
                        tint = if (isHomeSearchVisible) colors.accent else Color.Unspecified
                    )
                    IrisIconButton(
                        icon = SolarBoldDuotoneIcons.BarcodeScan.vector,
                        onClick = {
                            showQuickAddSheet = false
                            onOpenScanner()
                        },
                        contentDescription = stringResource(R.string.cd_scan_barcode),
                        style = IconButtonStyle.Glass
                    )
                }
                IrisIconButton(
                    icon = SolarBoldDuotoneIcons.Settings.vector,
                    onClick = {
                        showQuickAddSheet = false
                        onOpenSettings()
                    },
                    contentDescription = stringResource(R.string.cd_settings_backup),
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
                    SelectionToolbar(
                        selectedTab = selectedTab,
                        hasSelection = selectedIds.isNotEmpty(),
                        allSelectedInTab = allSelectedInTab,
                        onToggleSelectAll = {
                            selectedIds = if (allSelectedInTab) emptySet() else currentTabIds.toSet()
                        },
                        onTogglePinSelected = {
                            val targets = selectedIds
                            val count = targets.size
                            viewModel.togglePinShipments(targets)
                            clearSelection()
                            notify(String.format(pinUpdatedFmt, count))
                        },
                        onArchiveSelected = {
                            val targets = selectedIds
                            val count = targets.size
                            viewModel.archiveShipments(targets, archived = true)
                            clearSelection()
                            notifyWithUndo(String.format(movedArchiveCountFmt, count)) {
                                viewModel.archiveShipments(targets, archived = false)
                            }
                        },
                        onRestoreSelected = {
                            val targets = selectedIds
                            val count = targets.size
                            viewModel.archiveShipments(targets, archived = false)
                            clearSelection()
                            notifyWithUndo(String.format(restoredCountFmt, count)) {
                                viewModel.archiveShipments(targets, archived = true)
                            }
                        },
                        onDeleteSelected = {
                            if (selectedIds.isNotEmpty()) showBatchDeleteConfirm = true
                        }
                    )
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
                            contentDescription = stringResource(R.string.cd_register_waybill)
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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isMasterDetail = selectedTab == 0 && state.settings.wideDualLayoutEnabled && maxWidth >= 600.dp

            ToraStateTransition(
                targetState = selectedTab,
                label = "mainTabCrossfade"
            ) { tab ->
                when (tab) {
                    0 -> {
                        val openShipmentHandler: (String) -> Unit = { id ->
                            if (isMasterDetail) {
                                splitSelectedShipmentId = id
                            } else {
                                onOpenDetail(id)
                            }
                        }
                        if (isMasterDetail) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.42f)
                                        .fillMaxHeight()
                                ) {
                                    HomeScreen(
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
                                                    notify(trackedAddedMsg)
                                                    openShipmentHandler(added.id)
                                                }.onFailure { err ->
                                                    notify(err.message ?: trackFailedManualMsg)
                                                    onOpenAdd(waybill, carrierId)
                                                }
                                            }
                                        },
                                        onOpenAddWithPrefill = onOpenAdd,
                                        onOpenShipmentDetail = openShipmentHandler,
                                        onRefreshShipment = { id ->
                                            viewModel.refreshShipment(id) { _, msg -> notify(msg) }
                                        },
                                        onRefreshAllActive = {
                                            viewModel.refreshAllActiveShipments { ok, total ->
                                                notify(
                                                    if (total == 0) refreshNoneMsg
                                                    else String.format(refreshDoneFmt, total, ok)
                                                )
                                            }
                                        },
                                        onLoadSampleShipments = {
                                            viewModel.loadSampleShipments()
                                            notify(samplesAddedMsg)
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
                                                notifyWithUndo(String.format(deliveredArchivedFmt, deliveredIds.size)) {
                                                    viewModel.archiveShipments(deliveredIds, archived = false)
                                                }
                                            }
                                        },
                                        onSwipeArchive = { id ->
                                            viewModel.archiveShipments(setOf(id), archived = true)
                                            notifyWithUndo(movedArchiveMsg) {
                                                viewModel.archiveShipments(setOf(id), archived = false)
                                            }
                                        },
                                        onTogglePin = { id ->
                                            viewModel.togglePin(id)
                                            notify(pinSingleUpdatedMsg)
                                        },
                                        onRequestDeleteSingle = { record ->
                                            pendingSingleDelete = record
                                        },
                                        onAcceptPendingCapture = { item ->
                                            viewModel.acceptPendingCapture(item) { msg -> notify(msg) }
                                        },
                                        onDismissPendingCapture = viewModel::dismissPendingCapture,
                                        onChangeSortOption = viewModel::updateHomeSortOption,
                                        embeddedInSplitPane = true,
                                        highlightedShipmentId = effectiveSplitShipment?.id
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(0.5.dp)
                                        .fillMaxHeight()
                                        .padding(top = scaffoldPadding.calculateTopPadding())
                                        .background(colors.divider)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.58f)
                                        .fillMaxHeight()
                                ) {
                                    val detailTarget = effectiveSplitShipment
                                    ShipmentDetailScreen(
                                        shipment = detailTarget,
                                        isRefreshing = detailTarget != null && detailTarget.id in refreshingIds,
                                        onBack = {},
                                        onRefresh = { id ->
                                            viewModel.refreshShipment(id) { _, msg -> notify(msg) }
                                        },
                                        onUpdateRecord = viewModel::upsertShipment,
                                        onTogglePin = viewModel::togglePin,
                                        onToggleArchive = viewModel::toggleArchive,
                                        onDelete = { id ->
                                            viewModel.deleteShipment(id)
                                            if (splitSelectedShipmentId == id) {
                                                splitSelectedShipmentId = null
                                            }
                                            notify(deletedSingleMsg)
                                        },
                                        onNotify = notify,
                                        doorLockHint = state.settings.doorLockHint,
                                        onUpdateGroupTag = viewModel::updateGroupTag,
                                        onAddPhotoUri = viewModel::addPhotoUri,
                                        onRemovePhotoUri = viewModel::removePhotoUri,
                                        onToggleLiveUpdate = viewModel::toggleLiveUpdatePin,
                                        allShipments = state.shipments,
                                        onOpenLinkedShipment = { linkedId ->
                                            splitSelectedShipmentId = linkedId
                                        },
                                        onLinkAndTrackWaybill = { wb, carrierId, relTag ->
                                            val sourceId = detailTarget?.id ?: return@ShipmentDetailScreen
                                            viewModel.linkAndTrackRelatedWaybill(
                                                sourceShipmentId = sourceId,
                                                rawWaybill = wb,
                                                preferredCarrierId = carrierId,
                                                relationTag = relTag
                                            ) { res ->
                                                res.onSuccess { linked ->
                                                    notify(linkedConnectedMsg)
                                                    splitSelectedShipmentId = linked.id
                                                }.onFailure { err ->
                                                    notify(err.message ?: linkedFailedMsg)
                                                }
                                            }
                                        },
                                        embeddedInSplitPane = true,
                                        externalTopPadding = scaffoldPadding.calculateTopPadding(),
                                        externalBottomPadding = scaffoldPadding.calculateBottomPadding()
                                    )
                                }
                            }
                        } else {
                            HomeScreen(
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
                                            notify(trackedAddedMsg)
                                            onOpenDetail(added.id)
                                        }.onFailure { err ->
                                            notify(err.message ?: trackFailedManualMsg)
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
                                        notify(
                                            if (total == 0) refreshNoneMsg
                                            else String.format(refreshDoneFmt, total, ok)
                                        )
                                    }
                                },
                                onLoadSampleShipments = {
                                    viewModel.loadSampleShipments()
                                    notify(samplesAddedMsg)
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
                                        notifyWithUndo(String.format(deliveredArchivedFmt, deliveredIds.size)) {
                                            viewModel.archiveShipments(deliveredIds, archived = false)
                                        }
                                    }
                                },
                                onSwipeArchive = { id ->
                                    viewModel.archiveShipments(setOf(id), archived = true)
                                    notifyWithUndo(movedArchiveMsg) {
                                        viewModel.archiveShipments(setOf(id), archived = false)
                                    }
                                },
                                onTogglePin = { id ->
                                    viewModel.togglePin(id)
                                    notify(pinSingleUpdatedMsg)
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
                        }
                    }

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
                                    notify(detectedAddedMsg)
                                    onOpenDetail(added.id)
                                }.onFailure { err ->
                                    notify(err.message ?: infoNotFoundMsg)
                                }
                            }
                        },
                        onBatchProbeAndAdd = { items ->
                            viewModel.batchTrackAndAddShipments(items) { added, skipped, total ->
                                val msg = buildString {
                                    append(String.format(batchAddedFmt, total, added))
                                    if (skipped > 0) append(String.format(batchSkippedFmt, skipped))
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
                                notify(
                                    if (total == 0) refreshNoneMsg
                                    else String.format(refreshDoneFmt, total, ok)
                                )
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
                            notifyWithUndo(if (toArchived) movedArchiveMsg else restoredSingleMsg) {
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
                                notify(
                                    if (total == 0) refreshNoneMsg
                                    else String.format(refreshDoneFmt, total, ok)
                                )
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
                            notifyWithUndo(if (toArchived) movedArchiveMsg else restoredSingleMsg) {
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
    }

    QuickAddBottomSheet(
        visible = showQuickAddSheet,
        isProbing = isProbing,
        existingShipments = state.shipments,
        onDismiss = { showQuickAddSheet = false },
        onTrackAndAdd = { waybill, carrierId, itemHint, senderHint ->
            viewModel.trackAndAddShipment(
                rawWaybill = waybill,
                preferredCarrierId = carrierId,
                itemNameHint = itemHint,
                senderNameHint = senderHint
            ) { res ->
                res.onSuccess { added ->
                    notify(trackedAddedMsg)
                    onOpenDetail(added.id)
                }.onFailure { err ->
                    notify(err.message ?: trackFailedManualMsg)
                    onOpenAdd(waybill, carrierId)
                }
            }
        },
        onOpenDetail = onOpenDetail,
        onOpenScanner = onOpenScanner,
        onOpenSmartDetect = { selectedTab = 1 },
        onOpenManualAdd = onOpenAdd,
        onNotify = notify
    )

    ConfirmActionDialog(
        show = showBatchDeleteConfirm,
        title = stringResource(R.string.dialog_delete_batch_title),
        summary = stringResource(R.string.dialog_delete_batch_summary, selectedIds.size),
        confirmText = stringResource(R.string.dialog_delete_batch_confirm, selectedIds.size),
        isDestructive = true,
        onDismiss = { showBatchDeleteConfirm = false },
        onConfirm = {
            val targets = selectedIds
            val count = targets.size
            showBatchDeleteConfirm = false
            clearSelection()
            viewModel.deleteShipments(targets)
            if (splitSelectedShipmentId in targets) splitSelectedShipmentId = null
            notify(String.format(deletedCountFmt, count))
        }
    )

    ConfirmActionDialog(
        show = pendingSingleDelete != null,
        title = stringResource(R.string.dialog_delete_single_title),
        summary = pendingSingleDelete?.let { record ->
            val shortName = KoreanCarrierCatalog.findById(record.carrierId)?.shortName
                ?: record.carrierId
            stringResource(
                R.string.dialog_delete_single_summary,
                record.displayTitle(shortName),
                record.waybillNumber
            )
        }.orEmpty(),
        confirmText = stringResource(R.string.action_delete),
        isDestructive = true,
        onDismiss = { pendingSingleDelete = null },
        onConfirm = {
            val target = pendingSingleDelete ?: return@ConfirmActionDialog
            pendingSingleDelete = null
            viewModel.deleteShipment(target.id)
            if (splitSelectedShipmentId == target.id) splitSelectedShipmentId = null
            notify(deletedSingleMsg)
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
        onUpdateAppLanguage = viewModel::updateAppLanguage,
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
        onUpdateAutoBackupTreeUri = viewModel::updateAutoBackupTreeUri,
        onRunAutoBackupNow = viewModel::runAutoBackupNow,
        onReadSafLatestBackup = viewModel::readSafLatestBackup,
        onListLocalSnapshots = viewModel::listLocalSnapshots,
        onCreateLocalSnapshot = viewModel::createManualLocalSnapshot,
        onReadLocalSnapshot = viewModel::readLocalSnapshot,
        onComputeBackupDiff = viewModel::computeBackupDiff,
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
}
