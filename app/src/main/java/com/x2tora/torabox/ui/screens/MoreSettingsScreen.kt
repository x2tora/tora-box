package com.x2tora.torabox.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.x2tora.torabox.data.LocalBackupSnapshot
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.SwipeActionOption
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.notification.LiveUpdateNotificationManager
import com.x2tora.torabox.notification.ToraBoxNotificationListenerService
import com.x2tora.torabox.security.BiometricAuthHelper
import com.x2tora.torabox.ui.components.AppUpdateUiState
import com.x2tora.torabox.ui.components.ConfirmActionDialog
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreSettingsScreen(
    state: ToraBoxDataState,
    updateUiState: AppUpdateUiState,
    onBack: () -> Unit = {},
    onUpdateTheme: (ThemeOption) -> Unit,
    onUpdateAmoledBlack: (Boolean) -> Unit = {},
    onUpdateWideDualLayout: (Boolean) -> Unit,
    onOpenCarrierDirectory: () -> Unit = {},
    onUpdateAutoRefreshOnLaunch: (Boolean) -> Unit,
    onUpdateAutoDetectClipboard: (Boolean) -> Unit,
    onUpdateAutoArchiveDays: (Int) -> Unit = {},
    onUpdateBackgroundSync: (Boolean, Int) -> Unit = { _, _ -> },
    onUpdateLiveUpdatesEnabled: (Boolean) -> Unit = {},
    onUpdateAutoCaptureNotifications: (Boolean) -> Unit = {},
    onUpdateAutoCaptureRegisterImmediately: (Boolean) -> Unit = {},
    onToggleCapturePackage: (String) -> Unit = {},
    onUpdateQuietHours: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onToggleNotifyPhase: (StandardDeliveryPhase) -> Unit = {},
    onUpdateNotifyAnomalies: (Boolean) -> Unit = {},
    onUpdatePersonalCustomsCode: (String) -> Unit = {},
    onUpdateBiometricLock: (Boolean) -> Unit = {},
    onUpdateSwipeActions: (SwipeActionOption, SwipeActionOption) -> Unit = { _, _ -> },
    onUpdateDoorLockHint: (String) -> Unit = {},
    onUpdateAutoLocalBackup: (Boolean) -> Unit = {},
    onListLocalSnapshots: () -> List<LocalBackupSnapshot> = { emptyList() },
    onCreateLocalSnapshot: () -> LocalBackupSnapshot? = { null },
    onRestoreLocalSnapshot: (String) -> Result<Int> = { Result.failure(IllegalStateException()) },
    onUpdateSweetTrackerApiKey: (String) -> Unit,
    onUpdateCustomTrackerEndpoint: (String) -> Unit,
    onLoadSampleShipments: () -> Unit,
    onExportJson: () -> String,
    onPreviewBackupJson: (String) -> Result<ToraBoxDataState>,
    onImportJson: (String) -> Result<Unit>,
    onResetAllData: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val spacing = ToraIrisTheme.spacing
    val listState = rememberLazyListState()

    var showSweetTrackerDialog by remember { mutableStateOf(false) }
    var showEndpointDialog by remember { mutableStateOf(false) }
    var showPasteRestoreDialog by remember { mutableStateOf(false) }
    var pendingImportBackup by remember { mutableStateOf<Pair<String, ToraBoxDataState>?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showPcccDialog by remember { mutableStateOf(false) }
    var showDoorLockDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showCaptureAppsDialog by remember { mutableStateOf(false) }
    var showNotifyPhasesDialog by remember { mutableStateOf(false) }
    var showQuietHoursDialog by remember { mutableStateOf(false) }
    var showSnapshotsDialog by remember { mutableStateOf(false) }
    var snapshotsList by remember { mutableStateOf<List<LocalBackupSnapshot>>(emptyList()) }
    var pendingRestoreSnapshot by remember { mutableStateOf<LocalBackupSnapshot?>(null) }

    var themeMenuOpen by remember { mutableStateOf(false) }
    var intervalMenuOpen by remember { mutableStateOf(false) }
    var archiveMenuOpen by remember { mutableStateOf(false) }
    var swipeRightMenuOpen by remember { mutableStateOf(false) }
    var swipeLeftMenuOpen by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateBackgroundSync(true, state.settings.backgroundSyncIntervalHours)
            onNotify("백그라운드 배송 상태 알림이 활성화되었습니다")
        } else {
            onUpdateBackgroundSync(false, state.settings.backgroundSyncIntervalHours)
            onNotify("알림 권한이 없어 백그라운드 알림을 켤 수 없습니다")
        }
    }

    val liveUpdatePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateLiveUpdatesEnabled(true)
            onNotify("상태바·잠금화면 Live Updates가 활성화되었습니다")
        } else {
            onUpdateLiveUpdatesEnabled(false)
            onNotify("알림 권한이 없어 Live Updates를 켤 수 없습니다")
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var listenerGranted by remember { mutableStateOf(ToraBoxNotificationListenerService.isEnabled(context)) }
    var canPostPromoted by remember { mutableStateOf(LiveUpdateNotificationManager.canPostPromoted(context)) }
    var biometricAvailable by remember { mutableStateOf(BiometricAuthHelper.canAuthenticate(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerGranted = ToraBoxNotificationListenerService.isEnabled(context)
                canPostPromoted = LiveUpdateNotificationManager.canPostPromoted(context)
                biometricAvailable = BiometricAuthHelper.canAuthenticate(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = onExportJson().toByteArray(Charsets.UTF_8)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload)
                        } ?: error("출력 스트림을 열 수 없습니다")
                    }
                }
                res.onSuccess {
                    onNotify("JSON 백업 파일을 저장했습니다")
                }.onFailure {
                    onNotify("백업 파일 저장에 실패했습니다")
                }
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val readRes = withContext(Dispatchers.IO) {
                    runCatching {
                        val jsonText = context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("파일을 읽을 수 없습니다")
                        jsonText to onPreviewBackupJson(jsonText)
                    }
                }
                readRes.fold(
                    onSuccess = { (jsonText, previewRes) ->
                        previewRes.onSuccess { parsed ->
                            pendingImportBackup = jsonText to parsed
                        }.onFailure {
                            onNotify("올바른 ToraBox 백업 파일이 아닙니다")
                        }
                    },
                    onFailure = { onNotify("백업 파일 읽기에 실패했습니다") }
                )
            }
        }
    }

    IrisLargeTitleScaffold(
        title = "설정",
        scrollOffset = listState.titleScrollOffset(),
        navigationIcon = { IrisBackButton(onBack) }
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val sidePad = ((maxWidth - 620.dp) / 2f).coerceAtLeast(spacing.screenHorizontal)
            val headerPad = (sidePad - spacing.md).coerceAtLeast(0.dp)

            LazyColumn(
                state = listState,
                flingBehavior = rememberIrisFlingBehavior(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 36.dp
                )
            ) {
                item(key = "settings_large_title") {
                    LargeTitle(modifier = Modifier.padding(horizontal = headerPad))
                }
                item(key = "sec_theme") {
                    ThemeSettingsSection(
                        state = state,
                        themeMenuOpen = themeMenuOpen,
                        onThemeMenuOpenChange = { themeMenuOpen = it },
                        onUpdateTheme = onUpdateTheme,
                        onUpdateAmoledBlack = onUpdateAmoledBlack,
                        onUpdateWideDualLayout = onUpdateWideDualLayout,
                        headerPad = headerPad,
                        sidePad = sidePad,
                        onNotify = onNotify
                    )
                }
                item(key = "sec_tracking") {
                    TrackingSettingsSection(
                        context = context,
                        state = state,
                        intervalMenuOpen = intervalMenuOpen,
                        onIntervalMenuOpenChange = { intervalMenuOpen = it },
                        archiveMenuOpen = archiveMenuOpen,
                        onArchiveMenuOpenChange = { archiveMenuOpen = it },
                        onUpdateAutoRefreshOnLaunch = onUpdateAutoRefreshOnLaunch,
                        onUpdateAutoDetectClipboard = onUpdateAutoDetectClipboard,
                        onUpdateBackgroundSync = onUpdateBackgroundSync,
                        onRequestNotificationPermission = { perm -> notificationPermissionLauncher.launch(perm) },
                        onUpdateAutoArchiveDays = onUpdateAutoArchiveDays,
                        onOpenSweetTrackerDialog = { showSweetTrackerDialog = true },
                        onOpenEndpointDialog = { showEndpointDialog = true },
                        onOpenCarrierDirectory = onOpenCarrierDirectory,
                        onLoadSampleShipments = onLoadSampleShipments,
                        headerPad = headerPad,
                        sidePad = sidePad,
                        onNotify = onNotify
                    )
                }
                item(key = "sec_notifications") {
                    NotificationSettingsSection(
                        context = context,
                        state = state,
                        listenerGranted = listenerGranted,
                        canPostPromoted = canPostPromoted,
                        onUpdateAutoCaptureNotifications = onUpdateAutoCaptureNotifications,
                        onUpdateAutoCaptureRegisterImmediately = onUpdateAutoCaptureRegisterImmediately,
                        onOpenCaptureAppsDialog = { showCaptureAppsDialog = true },
                        onOpenNotifyPhasesDialog = { showNotifyPhasesDialog = true },
                        onUpdateQuietHours = onUpdateQuietHours,
                        onOpenQuietHoursDialog = { showQuietHoursDialog = true },
                        onUpdateNotifyAnomalies = onUpdateNotifyAnomalies,
                        onUpdateLiveUpdatesEnabled = onUpdateLiveUpdatesEnabled,
                        onRequestLiveUpdatePermission = { perm -> liveUpdatePermissionLauncher.launch(perm) },
                        headerPad = headerPad,
                        sidePad = sidePad,
                        onNotify = onNotify
                    )
                }
                item(key = "sec_security") {
                    SecurityConvenienceSection(
                        state = state,
                        biometricAvailable = biometricAvailable,
                        swipeRightMenuOpen = swipeRightMenuOpen,
                        onSwipeRightMenuOpenChange = { swipeRightMenuOpen = it },
                        swipeLeftMenuOpen = swipeLeftMenuOpen,
                        onSwipeLeftMenuOpenChange = { swipeLeftMenuOpen = it },
                        onOpenPcccDialog = { showPcccDialog = true },
                        onUpdateBiometricLock = onUpdateBiometricLock,
                        onOpenDoorLockDialog = { showDoorLockDialog = true },
                        onUpdateSwipeActions = onUpdateSwipeActions,
                        headerPad = headerPad,
                        sidePad = sidePad,
                        onNotify = onNotify
                    )
                }
                item(key = "sec_backup") {
                    BackupDataSection(
                        state = state,
                        onUpdateAutoLocalBackup = onUpdateAutoLocalBackup,
                        onOpenSnapshotsDialog = {
                            showSnapshotsDialog = true
                            scope.launch {
                                snapshotsList = withContext(Dispatchers.IO) { onListLocalSnapshots() }
                            }
                        },
                        onExportBackupFile = {
                            val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            exportFileLauncher.launch("torabox-backup-$today.json")
                        },
                        onImportBackupFile = {
                            importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onOpenPasteRestoreDialog = { showPasteRestoreDialog = true },
                        onOpenResetConfirm = { showResetConfirm = true },
                        headerPad = headerPad,
                        sidePad = sidePad
                    )
                }
                item(key = "sec_info") {
                    AppInfoSection(
                        updateUiState = updateUiState,
                        onCheckForUpdate = onCheckForUpdate,
                        onOpenLicenseDialog = { showLicenseDialog = true },
                        headerPad = headerPad,
                        sidePad = sidePad
                    )
                }
            }
        }
    }

    SweetTrackerKeyDialog(
        visible = showSweetTrackerDialog,
        initialKey = state.settings.sweetTrackerApiKey,
        onDismiss = { showSweetTrackerDialog = false },
        onSave = { value ->
            onUpdateSweetTrackerApiKey(value)
            showSweetTrackerDialog = false
            onNotify(if (value.isBlank()) "스마트택배 API 키를 비웠습니다" else "스마트택배 API 키를 저장했습니다")
        }
    )

    EndpointConfigDialog(
        visible = showEndpointDialog,
        initialEndpoint = state.settings.customTrackerEndpoint,
        onDismiss = { showEndpointDialog = false },
        onSave = { ep ->
            onUpdateCustomTrackerEndpoint(ep)
            showEndpointDialog = false
            onNotify("보조 조회 엔드포인트를 저장했습니다")
        }
    )

    PasteRestoreDialog(
        visible = showPasteRestoreDialog,
        onDismiss = { showPasteRestoreDialog = false },
        onCopyExportJson = {
            scope.launch {
                val exported = withContext(Dispatchers.IO) { onExportJson() }
                clipboardManager.setText(AnnotatedString(exported))
                onNotify("백업 JSON을 클립보드에 복사했습니다")
            }
        },
        onRequestPreview = { pasteJson ->
            scope.launch {
                val res = withContext(Dispatchers.IO) { onPreviewBackupJson(pasteJson) }
                res.onSuccess { parsed ->
                    showPasteRestoreDialog = false
                    pendingImportBackup = pasteJson to parsed
                }.onFailure {
                    onNotify("유효한 JSON 형식이 아닙니다")
                }
            }
        }
    )

    ImportBackupConfirmDialog(
        pendingImport = pendingImportBackup,
        onDismiss = { pendingImportBackup = null },
        onConfirmImport = { rawJsonToRestore ->
            pendingImportBackup = null
            scope.launch {
                val res = withContext(Dispatchers.IO) { onImportJson(rawJsonToRestore) }
                res.onSuccess {
                    onNotify("백업 데이터를 복원했습니다")
                }.onFailure {
                    onNotify("백업 복원 중 오류가 발생했습니다")
                }
            }
        }
    )

    ConfirmActionDialog(
        show = showResetConfirm,
        title = "전체 배송 데이터 초기화",
        summary = "저장된 모든 송장 번호와 배송 이력이 삭제됩니다. 계속할까요?",
        confirmText = "초기화",
        isDestructive = true,
        onDismiss = { showResetConfirm = false },
        onConfirm = {
            onResetAllData()
            showResetConfirm = false
            onNotify("모든 배송 데이터가 초기화되었습니다")
        }
    )

    PcccConfigDialog(
        visible = showPcccDialog,
        initialCode = state.settings.personalCustomsCode,
        onDismiss = { showPcccDialog = false },
        onSave = { code ->
            onUpdatePersonalCustomsCode(code)
            showPcccDialog = false
            onNotify("개인통관고유부호를 암호화 저장했습니다")
        },
        onDelete = {
            onUpdatePersonalCustomsCode("")
            showPcccDialog = false
            onNotify("개인통관고유부호를 삭제했습니다")
        }
    )

    DoorLockHintDialog(
        visible = showDoorLockDialog,
        initialHint = state.settings.doorLockHint,
        onDismiss = { showDoorLockDialog = false },
        onSave = { value ->
            onUpdateDoorLockHint(value)
            showDoorLockDialog = false
            onNotify("부재 안내 문구를 저장했습니다")
        }
    )

    CaptureAppsDialog(
        visible = showCaptureAppsDialog,
        allowedPackages = state.settings.autoCaptureAllowedPackages,
        onTogglePackage = onToggleCapturePackage,
        onDismiss = { showCaptureAppsDialog = false }
    )

    NotifyPhasesDialog(
        visible = showNotifyPhasesDialog,
        selectedPhases = state.settings.notifyPhases,
        onTogglePhase = onToggleNotifyPhase,
        onDismiss = { showNotifyPhasesDialog = false }
    )

    QuietHoursDialog(
        visible = showQuietHoursDialog,
        initialStartHour = state.settings.quietHoursStartHour,
        initialEndHour = state.settings.quietHoursEndHour,
        onDismiss = { showQuietHoursDialog = false },
        onApply = { pickedStart, pickedEnd ->
            onUpdateQuietHours(true, pickedStart, pickedEnd)
            showQuietHoursDialog = false
            onNotify("방해금지 시간을 ${pickedStart}시 ~ ${pickedEnd}시로 설정했습니다")
        }
    )

    LocalSnapshotsDialog(
        visible = showSnapshotsDialog,
        snapshotsList = snapshotsList,
        onCreateSnapshot = {
            scope.launch {
                val (created, refreshed) = withContext(Dispatchers.IO) {
                    val c = onCreateLocalSnapshot()
                    c to onListLocalSnapshots()
                }
                snapshotsList = refreshed
                onNotify(if (created != null) "현재 시점 스냅샷을 저장했습니다" else "스냅샷 생성에 실패했습니다")
            }
        },
        onSelectRestoreSnapshot = { snap ->
            showSnapshotsDialog = false
            pendingRestoreSnapshot = snap
        },
        onDismiss = { showSnapshotsDialog = false }
    )

    RestoreSnapshotConfirmDialog(
        snapshot = pendingRestoreSnapshot,
        onDismiss = { pendingRestoreSnapshot = null },
        onConfirmRestore = { snapToRestore ->
            pendingRestoreSnapshot = null
            scope.launch {
                val res = withContext(Dispatchers.IO) { onRestoreLocalSnapshot(snapToRestore.fileName) }
                res.onSuccess { count -> onNotify("스냅샷에서 송장 ${count}건을 복원했습니다") }
                    .onFailure { onNotify("스냅샷 복원에 실패했습니다") }
            }
        }
    )

    OpenSourceLicensesDialog(
        visible = showLicenseDialog,
        onDismiss = { showLicenseDialog = false }
    )
}
