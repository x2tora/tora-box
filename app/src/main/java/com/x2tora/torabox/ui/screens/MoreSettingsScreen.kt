package com.x2tora.torabox.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.x2tora.torabox.R
import com.x2tora.torabox.data.AutoBackupManager
import com.x2tora.torabox.data.BackupDiffSummary
import com.x2tora.torabox.data.LocalBackupSnapshot
import com.x2tora.torabox.data.RestoreMode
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
    onUpdateAppLanguage: (String) -> Unit = {},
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
    onUpdateAutoBackupTreeUri: (String) -> Unit = {},
    onRunAutoBackupNow: (treeUriOverride: String?, onResult: (Result<Long>) -> Unit) -> Unit = { _, _ -> },
    onReadSafLatestBackup: () -> Result<String> = { Result.failure(IllegalStateException()) },
    onListLocalSnapshots: () -> List<LocalBackupSnapshot> = { emptyList() },
    onCreateLocalSnapshot: () -> LocalBackupSnapshot? = { null },
    onReadLocalSnapshot: (String) -> Result<ToraBoxDataState> = { Result.failure(IllegalStateException()) },
    onComputeBackupDiff: (ToraBoxDataState) -> BackupDiffSummary = { incoming ->
        AutoBackupManager.computeBackupDiff(state, incoming)
    },
    onRestoreLocalSnapshot: (String, RestoreMode) -> Result<Int> = { _, _ -> Result.failure(IllegalStateException()) },
    onUpdateSweetTrackerApiKey: (String) -> Unit,
    onUpdateCustomTrackerEndpoint: (String) -> Unit,
    onLoadSampleShipments: () -> Unit,
    onExportJson: () -> String,
    onPreviewBackupJson: (String) -> Result<ToraBoxDataState>,
    onImportJson: (String, RestoreMode) -> Result<Unit>,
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
    var pendingImportDiff by remember { mutableStateOf<BackupDiffSummary?>(null) }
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
    var pendingSnapshotDiff by remember { mutableStateOf<BackupDiffSummary?>(null) }

    var themeMenuOpen by remember { mutableStateOf(false) }
    var languageMenuOpen by remember { mutableStateOf(false) }
    var intervalMenuOpen by remember { mutableStateOf(false) }
    var archiveMenuOpen by remember { mutableStateOf(false) }
    var swipeRightMenuOpen by remember { mutableStateOf(false) }
    var swipeLeftMenuOpen by remember { mutableStateOf(false) }

    // Capture localized messages for async callbacks
    val bgOnMsg = stringResource(R.string.toast_bg_sync_on)
    val bgNoPermMsg = stringResource(R.string.toast_bg_sync_no_perm)
    val liveOnMsg = stringResource(R.string.toast_live_updates_on)
    val liveNoPermMsg = stringResource(R.string.toast_live_updates_no_perm)
    val exportOkMsg = stringResource(R.string.toast_export_success)
    val exportFailMsg = stringResource(R.string.toast_export_failed)
    val importInvalidMsg = stringResource(R.string.toast_import_invalid)
    val importReadFailMsg = stringResource(R.string.toast_import_read_failed)
    val safConnectedMsg = stringResource(R.string.toast_saf_connected)
    val safDisconnectedMsg = stringResource(R.string.toast_saf_disconnected)
    val safBackupOkMsg = stringResource(R.string.toast_saf_backup_success)
    val safBackupFailMsg = stringResource(R.string.toast_saf_backup_failed)
    val safRestoreMissingMsg = stringResource(R.string.toast_saf_restore_missing)
    val sweetClearedMsg = stringResource(R.string.toast_sweettracker_cleared)
    val sweetSavedMsg = stringResource(R.string.toast_sweettracker_saved)
    val endpointSavedMsg = stringResource(R.string.toast_endpoint_saved)
    val jsonCopiedMsg = stringResource(R.string.toast_json_copied)
    val jsonInvalidMsg = stringResource(R.string.toast_json_invalid)
    val restoredOverwriteMsg = stringResource(R.string.toast_backup_restored_overwrite)
    val restoredMergeMsg = stringResource(R.string.toast_backup_restored_merge)
    val restoreFailMsg = stringResource(R.string.toast_backup_restore_failed)
    val resetDoneMsg = stringResource(R.string.toast_reset_done)
    val pcccSavedMsg = stringResource(R.string.toast_pccc_saved)
    val pcccDeletedMsg = stringResource(R.string.toast_pccc_deleted)
    val doorLockSavedMsg = stringResource(R.string.toast_door_lock_saved)
    val quietSavedFmt = stringResource(R.string.toast_quiet_saved)
    val snapshotCreatedMsg = stringResource(R.string.toast_snapshot_created)
    val snapshotFailMsg = stringResource(R.string.toast_snapshot_failed)
    val snapshotRestoredFmt = stringResource(R.string.toast_snapshot_restored)
    val snapshotRestoreFailMsg = stringResource(R.string.toast_snapshot_restore_failed)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateBackgroundSync(true, state.settings.backgroundSyncIntervalHours)
            onNotify(bgOnMsg)
        } else {
            onUpdateBackgroundSync(false, state.settings.backgroundSyncIntervalHours)
            onNotify(bgNoPermMsg)
        }
    }

    val liveUpdatePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateLiveUpdatesEnabled(true)
            onNotify(liveOnMsg)
        } else {
            onUpdateLiveUpdatesEnabled(false)
            onNotify(liveNoPermMsg)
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

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            val uriStr = uri.toString()
            onUpdateAutoBackupTreeUri(uriStr)
            onNotify(safConnectedMsg)
            onRunAutoBackupNow(uriStr) { res ->
                res.onSuccess { onNotify(safBackupOkMsg) }
                    .onFailure { onNotify(safBackupFailMsg) }
            }
        }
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
                        } ?: error("Cannot open output stream")
                    }
                }
                res.onSuccess { onNotify(exportOkMsg) }
                    .onFailure { onNotify(exportFailMsg) }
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
                        } ?: error("Cannot read file")
                        jsonText to onPreviewBackupJson(jsonText)
                    }
                }
                readRes.fold(
                    onSuccess = { (jsonText, previewRes) ->
                        previewRes.onSuccess { parsed ->
                            pendingImportDiff = onComputeBackupDiff(parsed)
                            pendingImportBackup = jsonText to parsed
                        }.onFailure {
                            onNotify(importInvalidMsg)
                        }
                    },
                    onFailure = { onNotify(importReadFailMsg) }
                )
            }
        }
    }

    IrisLargeTitleScaffold(
        title = stringResource(R.string.settings_title),
        scrollOffset = listState.titleScrollOffset(),
        navigationIcon = { IrisBackButton(onBack) }
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDualColumn = state.settings.wideDualLayoutEnabled && maxWidth >= 600.dp
            val sidePad = if (isDualColumn) spacing.lg else ((maxWidth - 620.dp) / 2f).coerceAtLeast(spacing.screenHorizontal)
            val headerPad = (sidePad - spacing.md).coerceAtLeast(0.dp)

            val renderTheme: @Composable (Dp, Dp) -> Unit = { hPad, sPad ->
                ThemeSettingsSection(
                    state = state,
                    themeMenuOpen = themeMenuOpen,
                    onThemeMenuOpenChange = { themeMenuOpen = it },
                    languageMenuOpen = languageMenuOpen,
                    onLanguageMenuOpenChange = { languageMenuOpen = it },
                    onUpdateTheme = onUpdateTheme,
                    onUpdateAppLanguage = onUpdateAppLanguage,
                    onUpdateAmoledBlack = onUpdateAmoledBlack,
                    onUpdateWideDualLayout = onUpdateWideDualLayout,
                    headerPad = hPad,
                    sidePad = sPad,
                    onNotify = onNotify
                )
            }
            val renderTracking: @Composable (Dp, Dp) -> Unit = { hPad, sPad ->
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
                    headerPad = hPad,
                    sidePad = sPad,
                    onNotify = onNotify
                )
            }
            val renderNotifications: @Composable (Dp, Dp) -> Unit = { hPad, sPad ->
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
                    headerPad = hPad,
                    sidePad = sPad,
                    onNotify = onNotify
                )
            }
            val renderSecurity: @Composable (Dp, Dp) -> Unit = { hPad, sPad ->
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
                    headerPad = hPad,
                    sidePad = sPad,
                    onNotify = onNotify
                )
            }
            val renderBackup: @Composable (Dp, Dp) -> Unit = { hPad, sPad ->
                BackupDataSection(
                    state = state,
                    onUpdateAutoLocalBackup = onUpdateAutoLocalBackup,
                    onOpenSnapshotsDialog = {
                        showSnapshotsDialog = true
                        scope.launch {
                            snapshotsList = withContext(Dispatchers.IO) { onListLocalSnapshots() }
                        }
                    },
                    onPickSafBackupFolder = {
                        val initialUri = state.settings.autoBackupTreeUri
                            .takeIf { it.isNotBlank() }
                            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                        safFolderLauncher.launch(initialUri)
                    },
                    onRunSafBackupNow = {
                        onRunAutoBackupNow(null) { res ->
                            res.onSuccess { onNotify(safBackupOkMsg) }
                                .onFailure { onNotify(safBackupFailMsg) }
                        }
                    },
                    onRestoreSafLatest = {
                        scope.launch {
                            val readRes = withContext(Dispatchers.IO) {
                                val rawRes = onReadSafLatestBackup()
                                rawRes.map { raw -> raw to onPreviewBackupJson(raw) }
                            }
                            readRes.fold(
                                onSuccess = { (raw, previewRes) ->
                                    previewRes.onSuccess { parsed ->
                                        pendingImportDiff = onComputeBackupDiff(parsed)
                                        pendingImportBackup = raw to parsed
                                    }.onFailure {
                                        onNotify(importInvalidMsg)
                                    }
                                },
                                onFailure = { onNotify(safRestoreMissingMsg) }
                            )
                        }
                    },
                    onDisconnectSafFolder = {
                        val oldUri = state.settings.autoBackupTreeUri
                        if (oldUri.isNotBlank()) {
                            runCatching {
                                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                context.contentResolver.releasePersistableUriPermission(Uri.parse(oldUri), flags)
                            }
                        }
                        onUpdateAutoBackupTreeUri("")
                        onNotify(safDisconnectedMsg)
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
                    headerPad = hPad,
                    sidePad = sPad
                )
            }
            val renderInfo: @Composable (Dp, Dp) -> Unit = { hPad, sPad ->
                AppInfoSection(
                    updateUiState = updateUiState,
                    onCheckForUpdate = onCheckForUpdate,
                    onOpenLicenseDialog = { showLicenseDialog = true },
                    headerPad = hPad,
                    sidePad = sPad
                )
            }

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
                if (isDualColumn) {
                    item(key = "settings_dual_grid") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sidePad),
                            horizontalArrangement = Arrangement.spacedBy(spacing.lg)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                renderTheme(spacing.xs, 0.dp)
                                renderTracking(spacing.xs, 0.dp)
                                renderNotifications(spacing.xs, 0.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                renderSecurity(spacing.xs, 0.dp)
                                renderBackup(spacing.xs, 0.dp)
                                renderInfo(spacing.xs, 0.dp)
                            }
                        }
                    }
                } else {
                    item(key = "sec_theme") { renderTheme(headerPad, sidePad) }
                    item(key = "sec_tracking") { renderTracking(headerPad, sidePad) }
                    item(key = "sec_notifications") { renderNotifications(headerPad, sidePad) }
                    item(key = "sec_security") { renderSecurity(headerPad, sidePad) }
                    item(key = "sec_backup") { renderBackup(headerPad, sidePad) }
                    item(key = "sec_info") { renderInfo(headerPad, sidePad) }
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
            onNotify(if (value.isBlank()) sweetClearedMsg else sweetSavedMsg)
        }
    )

    EndpointConfigDialog(
        visible = showEndpointDialog,
        initialEndpoint = state.settings.customTrackerEndpoint,
        onDismiss = { showEndpointDialog = false },
        onSave = { ep ->
            onUpdateCustomTrackerEndpoint(ep)
            showEndpointDialog = false
            onNotify(endpointSavedMsg)
        }
    )

    PasteRestoreDialog(
        visible = showPasteRestoreDialog,
        onDismiss = { showPasteRestoreDialog = false },
        onCopyExportJson = {
            scope.launch {
                val exported = withContext(Dispatchers.IO) { onExportJson() }
                clipboardManager.setText(AnnotatedString(exported))
                onNotify(jsonCopiedMsg)
            }
        },
        onRequestPreview = { pasteJson ->
            scope.launch {
                val res = withContext(Dispatchers.IO) { onPreviewBackupJson(pasteJson) }
                res.onSuccess { parsed ->
                    showPasteRestoreDialog = false
                    pendingImportDiff = onComputeBackupDiff(parsed)
                    pendingImportBackup = pasteJson to parsed
                }.onFailure {
                    onNotify(jsonInvalidMsg)
                }
            }
        }
    )

    ImportBackupConfirmDialog(
        pendingImport = pendingImportBackup,
        diffSummary = pendingImportDiff,
        onDismiss = {
            pendingImportBackup = null
            pendingImportDiff = null
        },
        onConfirmImport = { rawJsonToRestore, mode ->
            pendingImportBackup = null
            pendingImportDiff = null
            scope.launch {
                val res = withContext(Dispatchers.IO) { onImportJson(rawJsonToRestore, mode) }
                res.onSuccess {
                    onNotify(if (mode == RestoreMode.MERGE) restoredMergeMsg else restoredOverwriteMsg)
                }.onFailure {
                    onNotify(restoreFailMsg)
                }
            }
        }
    )

    ConfirmActionDialog(
        show = showResetConfirm,
        title = stringResource(R.string.dialog_reset_title),
        summary = stringResource(R.string.dialog_reset_summary),
        confirmText = stringResource(R.string.action_reset),
        isDestructive = true,
        onDismiss = { showResetConfirm = false },
        onConfirm = {
            onResetAllData()
            showResetConfirm = false
            onNotify(resetDoneMsg)
        }
    )

    PcccConfigDialog(
        visible = showPcccDialog,
        initialCode = state.settings.personalCustomsCode,
        onDismiss = { showPcccDialog = false },
        onSave = { code ->
            onUpdatePersonalCustomsCode(code)
            showPcccDialog = false
            onNotify(if (code.isBlank()) pcccDeletedMsg else pcccSavedMsg)
        },
        onDelete = {
            onUpdatePersonalCustomsCode("")
            showPcccDialog = false
            onNotify(pcccDeletedMsg)
        }
    )

    DoorLockHintDialog(
        visible = showDoorLockDialog,
        initialHint = state.settings.doorLockHint,
        onDismiss = { showDoorLockDialog = false },
        onSave = { value ->
            onUpdateDoorLockHint(value)
            showDoorLockDialog = false
            onNotify(doorLockSavedMsg)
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
            onNotify(String.format(Locale.getDefault(), quietSavedFmt, pickedStart, pickedEnd))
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
                onNotify(if (created != null) snapshotCreatedMsg else snapshotFailMsg)
            }
        },
        onSelectRestoreSnapshot = { snap ->
            showSnapshotsDialog = false
            scope.launch {
                val diff = withContext(Dispatchers.IO) {
                    onReadLocalSnapshot(snap.fileName).getOrNull()?.let(onComputeBackupDiff)
                }
                pendingSnapshotDiff = diff
                pendingRestoreSnapshot = snap
            }
        },
        onDismiss = { showSnapshotsDialog = false }
    )

    RestoreSnapshotConfirmDialog(
        snapshot = pendingRestoreSnapshot,
        diffSummary = pendingSnapshotDiff,
        onDismiss = {
            pendingRestoreSnapshot = null
            pendingSnapshotDiff = null
        },
        onConfirmRestore = { snapToRestore, mode ->
            pendingRestoreSnapshot = null
            pendingSnapshotDiff = null
            scope.launch {
                val res = withContext(Dispatchers.IO) { onRestoreLocalSnapshot(snapToRestore.fileName, mode) }
                res.onSuccess { count -> onNotify(String.format(Locale.getDefault(), snapshotRestoredFmt, count)) }
                    .onFailure { onNotify(snapshotRestoreFailMsg) }
            }
        }
    )

    OpenSourceLicensesDialog(
        visible = showLicenseDialog,
        onDismiss = { showLicenseDialog = false }
    )
}
