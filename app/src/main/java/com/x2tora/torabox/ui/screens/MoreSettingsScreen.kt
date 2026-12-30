package com.x2tora.torabox.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.BuildConfig
import com.x2tora.torabox.data.LocalBackupSnapshot
import com.x2tora.torabox.domain.NotificationMessageParser
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.SwipeActionOption
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.notification.LiveUpdateNotificationManager
import com.x2tora.torabox.notification.NotificationHelper
import com.x2tora.torabox.notification.ToraBoxNotificationListenerService
import com.x2tora.torabox.security.BiometricAuthHelper
import com.x2tora.torabox.ui.components.AppUpdateUiState
import com.x2tora.torabox.ui.components.ConfirmActionDialog
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSubtleHairline
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisIconTile
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisNumberPicker
import dev.irisui.inputs.IrisSwitch
import dev.irisui.inputs.IrisUnderlineTextField
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset
import dev.irisui.popups.IrisDialog
import dev.irisui.popups.IrisDialogContainer
import dev.irisui.popups.IrisInputDialog
import dev.irisui.popups.IrisMenuItem
import dev.irisui.popups.IrisPopupMenuBox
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
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val tiles = ToraIrisTheme.colors.tiles
    val spacing = ToraIrisTheme.spacing
    val typo = IrisTheme.typography
    val haptics = rememberToraHaptics()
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
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onNotify("JSON 백업 파일을 저장했습니다")
            }.onFailure {
                onNotify("백업 파일 저장에 실패했습니다")
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("파일을 읽을 수 없습니다")
            }.fold(
                onSuccess = { jsonText ->
                    onPreviewBackupJson(jsonText).onSuccess { parsed ->
                        pendingImportBackup = jsonText to parsed
                    }.onFailure {
                        onNotify("올바른 ToraBox 백업 파일이 아닙니다")
                    }
                },
                onFailure = { onNotify("백업 파일 읽기에 실패했습니다") }
            )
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
                // 1. 화면 · 테마 설정
                item(key = "sec_theme") {
                    IrisSectionHeader("화면 · 테마 설정", topPadding = 12.dp, modifier = Modifier.padding(horizontal = headerPad))
                    IrisGroupedList(
                        dividerStart = 68.dp,
                        modifier = Modifier.padding(horizontal = sidePad)
                    ) {
                        item {
                            val options = ThemeOption.entries
                            IrisPopupMenuBox(
                                expanded = themeMenuOpen,
                                onDismissRequest = { themeMenuOpen = false },
                                menu = {
                                    options.forEach { opt ->
                                        IrisMenuItem(
                                            text = opt.label,
                                            checked = opt == state.settings.themeOption,
                                            onClick = { onUpdateTheme(opt) }
                                        )
                                    }
                                }
                            ) {
                                IrisListItem(
                                    headline = "테마 모드",
                                    supporting = "ColorOS 17 글래스 팔레트 적용",
                                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Sun.vector, tiles.blue) },
                                    value = state.settings.themeOption.label,
                                    showDropdown = true,
                                    highlighted = themeMenuOpen,
                                    onClick = { themeMenuOpen = true }
                                )
                            }
                        }
                        item {
                            IrisListItem(
                                headline = "AMOLED 순수 블랙",
                                supporting = "다크 모드에서 완전한 검은색(#000000) 배경 사용",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Theme.vector, tiles.indigo) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.amoledBlackEnabled,
                                        onCheckedChange = { enabled ->
                                            onUpdateAmoledBlack(enabled)
                                            onNotify(
                                                if (enabled) "AMOLED 순수 블랙 다크 모드를 켰습니다"
                                                else "기본 다크 팔레트로 전환했습니다"
                                            )
                                        }
                                    )
                                },
                                onClick = {
                                    val next = !state.settings.amoledBlackEnabled
                                    onUpdateAmoledBlack(next)
                                    onNotify(
                                        if (next) "AMOLED 순수 블랙 다크 모드를 켰습니다"
                                        else "기본 다크 팔레트로 전환했습니다"
                                    )
                                }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "대화면 듀얼 칼럼 보기",
                                supporting = "태블릿·폴더블에서 좌우 2단 분할 표시",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Tune.vector, tiles.emerald) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.wideDualLayoutEnabled,
                                        onCheckedChange = { enabled ->
                                            onUpdateWideDualLayout(enabled)
                                            onNotify(
                                                if (enabled) "넓은 화면에서 듀얼 칼럼 레이아웃이 활성화되었습니다"
                                                else "대화면에서도 중앙 단일 보기로 표시됩니다"
                                            )
                                        }
                                    )
                                },
                                onClick = {
                                    val next = !state.settings.wideDualLayoutEnabled
                                    onUpdateWideDualLayout(next)
                                    onNotify(
                                        if (next) "넓은 화면에서 듀얼 칼럼 레이아웃이 활성화되었습니다"
                                        else "대화면에서도 중앙 단일 보기로 표시됩니다"
                                    )
                                }
                            )
                        }
                    }
                }

                // 2. 배송 조회 · 확장 API
                item(key = "sec_tracking") {
                    IrisSectionHeader("배송 조회 · 확장 API", modifier = Modifier.padding(horizontal = headerPad))
                    IrisGroupedList(
                        dividerStart = 68.dp,
                        modifier = Modifier.padding(horizontal = sidePad)
                    ) {
                        item {
                            IrisListItem(
                                headline = "앱 실행 시 자동 새로고침",
                                supporting = "진행 중인 배송 현황을 자동으로 업데이트",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Refresh.vector, tiles.blue) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.autoRefreshOnLaunch,
                                        onCheckedChange = onUpdateAutoRefreshOnLaunch
                                    )
                                },
                                onClick = { onUpdateAutoRefreshOnLaunch(!state.settings.autoRefreshOnLaunch) }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "클립보드 송장번호 자동 감지",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Paste.vector, tiles.cyan) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.autoDetectClipboardWaybill,
                                        onCheckedChange = onUpdateAutoDetectClipboard
                                    )
                                },
                                onClick = { onUpdateAutoDetectClipboard(!state.settings.autoDetectClipboardWaybill) }
                            )
                        }
                        item {
                            val toggleBgSync: (Boolean) -> Unit = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateBackgroundSync(enable, state.settings.backgroundSyncIntervalHours)
                                    onNotify(if (enable) "백그라운드 배송 알림이 활성화되었습니다" else "백그라운드 배송 알림을 껐습니다")
                                }
                            }
                            IrisListItem(
                                headline = "백그라운드 배송 알림",
                                supporting = "집하·이동·배송출발·완료 단계 변경 시 알림",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Bell.vector, tiles.amber) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.backgroundSyncEnabled,
                                        onCheckedChange = toggleBgSync
                                    )
                                },
                                onClick = { toggleBgSync(!state.settings.backgroundSyncEnabled) }
                            )
                        }
                        if (state.settings.backgroundSyncEnabled) {
                            item {
                                val intervals = listOf(1, 3, 6, 12)
                                val intervalLabels = intervals.map { "${it}시간마다" }
                                val selectedIntervalIndex = intervals.indexOf(state.settings.backgroundSyncIntervalHours)
                                    .takeIf { it >= 0 } ?: 1
                                IrisPopupMenuBox(
                                    expanded = intervalMenuOpen,
                                    onDismissRequest = { intervalMenuOpen = false },
                                    menu = {
                                        intervalLabels.forEachIndexed { idx, label ->
                                            IrisMenuItem(
                                                text = label,
                                                checked = idx == selectedIntervalIndex,
                                                onClick = { onUpdateBackgroundSync(true, intervals[idx]) }
                                            )
                                        }
                                    }
                                ) {
                                    IrisListItem(
                                        headline = "자동 조회 주기",
                                        leading = { IrisIconTile(SolarBoldDuotoneIcons.Stopwatch.vector, tiles.amber) },
                                        value = intervalLabels[selectedIntervalIndex],
                                        showDropdown = true,
                                        highlighted = intervalMenuOpen,
                                        onClick = { intervalMenuOpen = true }
                                    )
                                }
                            }
                        }
                        item {
                            val archiveDaysOptions = listOf(0, 3, 7, 14)
                            val archiveLabels = listOf("사용 안 함", "3일 후", "7일 후", "14일 후")
                            val selectedArchiveIndex = archiveDaysOptions.indexOf(state.settings.autoArchiveDeliveredDays)
                                .takeIf { it >= 0 } ?: 0
                            IrisPopupMenuBox(
                                expanded = archiveMenuOpen,
                                onDismissRequest = { archiveMenuOpen = false },
                                menu = {
                                    archiveLabels.forEachIndexed { idx, label ->
                                        IrisMenuItem(
                                            text = label,
                                            checked = idx == selectedArchiveIndex,
                                            onClick = { onUpdateAutoArchiveDays(archiveDaysOptions[idx]) }
                                        )
                                    }
                                }
                            ) {
                                IrisListItem(
                                    headline = "배송완료 자동 보관",
                                    leading = { IrisIconTile(SolarBoldDuotoneIcons.ArchiveBox.vector, tiles.emerald) },
                                    value = archiveLabels[selectedArchiveIndex],
                                    showDropdown = true,
                                    highlighted = archiveMenuOpen,
                                    onClick = { archiveMenuOpen = true }
                                )
                            }
                        }
                        item {
                            IrisListItem(
                                headline = "스마트택배 API 키 (선택)",
                                supporting = if (state.settings.sweetTrackerApiKey.isBlank()) {
                                    "미설정 · 주요 택배사는 키 없이도 직접 조회 가능"
                                } else "설정됨 · 73개 국내 택배사 확장 조회 사용",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Lock.vector, tiles.neutral) },
                                showChevron = true,
                                onClick = { showSweetTrackerDialog = true }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "Delivery Tracker 엔드포인트",
                                supporting = state.settings.customTrackerEndpoint,
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Globe.vector, tiles.blue) },
                                showChevron = true,
                                onClick = { showEndpointDialog = true }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "지원 택배사 도감 (109종)",
                                supporting = "각 택배사별 배송 진행단계·고객센터·송장 규칙 확인",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.HubWarehouse.vector, tiles.indigo) },
                                showChevron = true,
                                onClick = onOpenCarrierDirectory
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "샘플 배송 데이터 추가",
                                supporting = "CJ대한통운 · 우체국 · GS반값택배 예시 확인",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.ParcelBox.vector, tiles.emerald) },
                                showChevron = true,
                                onClick = {
                                    onLoadSampleShipments()
                                    onNotify("샘플 배송 3건을 추가했습니다")
                                }
                            )
                        }
                    }
                }

                // 3. 알림 자동 수집 · 스마트 알림
                item(key = "sec_notifications") {
                    IrisSectionHeader("알림 자동 수집 · 스마트 알림", modifier = Modifier.padding(horizontal = headerPad))
                    IrisGroupedList(
                        dividerStart = 68.dp,
                        modifier = Modifier.padding(horizontal = sidePad)
                    ) {
                        item {
                            val toggleCapture: (Boolean) -> Unit = { enable ->
                                if (enable && !ToraBoxNotificationListenerService.isEnabled(context)) {
                                    onUpdateAutoCaptureNotifications(true)
                                    ToraBoxNotificationListenerService.openSettings(context)
                                    onNotify("시스템 설정에서 '토라박스' 알림 접근을 허용해 주세요")
                                } else {
                                    onUpdateAutoCaptureNotifications(enable)
                                }
                            }
                            IrisListItem(
                                headline = "카톡·쇼핑몰 알림 자동 수집",
                                supporting = if (listenerGranted) {
                                    "앱을 열지 않아도 알림에서 송장을 자동 추출합니다"
                                } else {
                                    "권한 허용 필요 · 탭하여 시스템 알림 접근 설정 열기"
                                },
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.SmsParse.vector, tiles.emerald) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.autoCaptureNotificationsEnabled && listenerGranted,
                                        onCheckedChange = toggleCapture
                                    )
                                },
                                onClick = { toggleCapture(!(state.settings.autoCaptureNotificationsEnabled && listenerGranted)) }
                            )
                        }
                        if (state.settings.autoCaptureNotificationsEnabled) {
                            item {
                                IrisListItem(
                                    headline = "감지 즉시 자동 등록",
                                    supporting = if (state.settings.autoCaptureRegisterImmediately) {
                                        "켜짐 · 송장 목록에 바로 추가하고 조회합니다"
                                    } else {
                                        "꺼짐 · 홈 상단 대기함 배너에서 확인 후 등록"
                                    },
                                    leading = { IrisIconTile(SolarBoldDuotoneIcons.WaybillSlip.vector, tiles.blue) },
                                    trailing = {
                                        IrisSwitch(
                                            checked = state.settings.autoCaptureRegisterImmediately,
                                            onCheckedChange = onUpdateAutoCaptureRegisterImmediately
                                        )
                                    },
                                    onClick = { onUpdateAutoCaptureRegisterImmediately(!state.settings.autoCaptureRegisterImmediately) }
                                )
                            }
                            item {
                                val enabledAppNames = NotificationMessageParser.supportedCaptureApps
                                    .filter { (pkg, _) -> pkg in state.settings.autoCaptureAllowedPackages }
                                    .map { it.second }
                                IrisListItem(
                                    headline = "자동 수집 대상 앱",
                                    supporting = if (enabledAppNames.isEmpty()) {
                                        "선택된 앱 없음"
                                    } else {
                                        "${enabledAppNames.size}개 선택 · ${enabledAppNames.take(3).joinToString(", ")}" +
                                            if (enabledAppNames.size > 3) " 외 ${enabledAppNames.size - 3}개" else ""
                                    },
                                    leading = { IrisIconTile(SolarBoldDuotoneIcons.AppsGrid.vector, tiles.indigo) },
                                    showChevron = true,
                                    onClick = { showCaptureAppsDialog = true }
                                )
                            }
                        }
                        item {
                            val selectablePhases = listOf(
                                StandardDeliveryPhase.PICKED_UP,
                                StandardDeliveryPhase.IN_TRANSIT,
                                StandardDeliveryPhase.ARRIVED_AT_BRANCH,
                                StandardDeliveryPhase.OUT_FOR_DELIVERY,
                                StandardDeliveryPhase.DELIVERED,
                                StandardDeliveryPhase.EXCEPTION
                            )
                            val selectedPhaseNames = selectablePhases
                                .filter { it in state.settings.notifyPhases }
                                .map { it.label }
                            IrisListItem(
                                headline = "알림 받을 배송 단계",
                                supporting = if (selectedPhaseNames.isEmpty()) {
                                    "선택된 단계 없음 (단계 알림 꺼짐)"
                                } else {
                                    selectedPhaseNames.joinToString(" · ")
                                },
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Bell.vector, tiles.amber) },
                                showChevron = true,
                                onClick = { showNotifyPhasesDialog = true }
                            )
                        }
                        item {
                            val quietStart = state.settings.quietHoursStartHour
                            val quietEnd = state.settings.quietHoursEndHour
                            IrisListItem(
                                headline = "야간 방해금지 (${quietStart}시 ~ ${quietEnd}시)",
                                supporting = "설정한 야간 시간에는 푸시 알림을 보내지 않습니다",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.MoonSleep.vector, tiles.indigo) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.quietHoursEnabled,
                                        onCheckedChange = { enabled ->
                                            onUpdateQuietHours(enabled, quietStart, quietEnd)
                                        }
                                    )
                                },
                                onClick = {
                                    onUpdateQuietHours(!state.settings.quietHoursEnabled, quietStart, quietEnd)
                                }
                            )
                        }
                        if (state.settings.quietHoursEnabled) {
                            item {
                                val quietStart = state.settings.quietHoursStartHour
                                val quietEnd = state.settings.quietHoursEndHour
                                val endPrefix = if (quietStart > quietEnd) "다음날 " else ""
                                IrisListItem(
                                    headline = "방해금지 시간대 변경",
                                    supporting = "${quietStart}시 00분 ~ ${endPrefix}${quietEnd}시 00분",
                                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Stopwatch.vector, tiles.indigo) },
                                    showChevron = true,
                                    onClick = { showQuietHoursDialog = true }
                                )
                            }
                        }
                        item {
                            IrisListItem(
                                headline = "정체·반송·통관보류 이상 감지",
                                supporting = "48시간 정체, 오분류, 반송, 통관 보류 감지 시 즉시 알림",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Warning.vector, statusColors.error) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.notifyAnomalies,
                                        onCheckedChange = onUpdateNotifyAnomalies
                                    )
                                },
                                onClick = { onUpdateNotifyAnomalies(!state.settings.notifyAnomalies) }
                            )
                        }
                        if (LiveUpdateNotificationManager.isSupported()) {
                            item {
                                val toggleLive: (Boolean) -> Unit = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        liveUpdatePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateLiveUpdatesEnabled(enable)
                                    }
                                }
                                IrisListItem(
                                    headline = "상태바·잠금화면 Live Updates",
                                    supporting = "배송출발·고정 배송을 상태바 칩과 진행바로 실시간 표시",
                                    leading = { IrisIconTile(SolarBoldDuotoneIcons.DeliveryTruck.vector, tiles.blue) },
                                    trailing = {
                                        IrisSwitch(
                                            checked = state.settings.liveUpdatesEnabled,
                                            onCheckedChange = toggleLive
                                        )
                                    },
                                    onClick = { toggleLive(!state.settings.liveUpdatesEnabled) }
                                )
                            }
                            if (state.settings.liveUpdatesEnabled && !canPostPromoted) {
                                item {
                                    IrisListItem(
                                        headline = "승격 알림(Live Updates) 시스템 허용",
                                        supporting = "상태바 칩 노출을 위해 시스템 설정에서 허용해 주세요",
                                        leading = { IrisIconTile(SolarBoldDuotoneIcons.Info.vector, tiles.amber) },
                                        showChevron = true,
                                        onClick = { LiveUpdateNotificationManager.openPromotionSettings(context) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. 보안 · 해외직구 · 편의 동작
                item(key = "sec_security") {
                    IrisSectionHeader("보안 · 해외직구 · 편의 동작", modifier = Modifier.padding(horizontal = headerPad))
                    IrisGroupedList(
                        dividerStart = 68.dp,
                        modifier = Modifier.padding(horizontal = sidePad)
                    ) {
                        item {
                            val maskedPccc = state.settings.personalCustomsCode.let { p ->
                                if (p.length >= 6) "${p.take(2)}*******${p.takeLast(3)}"
                                else if (p.isNotBlank()) "설정됨"
                                else "미설정 · UNI-PASS 암호화 저장"
                            }
                            IrisListItem(
                                headline = "개인통관고유부호 (PCCC)",
                                supporting = maskedPccc,
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.CustomsPlane.vector, tiles.blue) },
                                showChevron = true,
                                onClick = { showPcccDialog = true }
                            )
                        }
                        item {
                            val toggleBio: (Boolean) -> Unit = { enable ->
                                if (enable && !biometricAvailable) {
                                    onNotify("먼저 기기 설정에서 화면 잠금이나 생체인증을 등록해 주세요")
                                } else {
                                    onUpdateBiometricLock(enable)
                                }
                            }
                            IrisListItem(
                                headline = "생체인증 · 기기 잠금",
                                supporting = if (biometricAvailable) {
                                    "앱 실행 시 지문·얼굴·기기 비밀번호로 보호합니다"
                                } else {
                                    "기기에 생체인증 또는 화면 잠금이 설정되어 있지 않습니다"
                                },
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.ShieldCheck.vector, tiles.emerald) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.biometricLockEnabled,
                                        onCheckedChange = toggleBio
                                    )
                                },
                                onClick = { toggleBio(!state.settings.biometricLockEnabled) }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "공동현관 · 부재 안내 문구",
                                supporting = state.settings.doorLockHint.ifBlank { "미설정 · '부재 메시지 복사'에 자동 포함" },
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Notes.vector, tiles.cyan) },
                                showChevron = true,
                                onClick = { showDoorLockDialog = true }
                            )
                        }
                        item {
                            val swipeOpts = SwipeActionOption.entries
                            IrisPopupMenuBox(
                                expanded = swipeRightMenuOpen,
                                onDismissRequest = { swipeRightMenuOpen = false },
                                menu = {
                                    swipeOpts.forEach { opt ->
                                        IrisMenuItem(
                                            text = opt.label,
                                            checked = opt == state.settings.swipeRightAction,
                                            onClick = { onUpdateSwipeActions(opt, state.settings.swipeLeftAction) }
                                        )
                                    }
                                }
                            ) {
                                IrisListItem(
                                    headline = "오른쪽 스와이프 동작",
                                    leading = { IrisIconTile(SolarBoldDuotoneIcons.ArchiveBox.vector, tiles.emerald) },
                                    value = state.settings.swipeRightAction.label,
                                    showDropdown = true,
                                    highlighted = swipeRightMenuOpen,
                                    onClick = { swipeRightMenuOpen = true }
                                )
                            }
                        }
                        item {
                            val swipeOpts = SwipeActionOption.entries
                            IrisPopupMenuBox(
                                expanded = swipeLeftMenuOpen,
                                onDismissRequest = { swipeLeftMenuOpen = false },
                                menu = {
                                    swipeOpts.forEach { opt ->
                                        IrisMenuItem(
                                            text = opt.label,
                                            checked = opt == state.settings.swipeLeftAction,
                                            onClick = { onUpdateSwipeActions(state.settings.swipeRightAction, opt) }
                                        )
                                    }
                                }
                            ) {
                                IrisListItem(
                                    headline = "왼쪽 스와이프 동작",
                                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Delete.vector, statusColors.error) },
                                    value = state.settings.swipeLeftAction.label,
                                    showDropdown = true,
                                    highlighted = swipeLeftMenuOpen,
                                    onClick = { swipeLeftMenuOpen = true }
                                )
                            }
                        }
                    }
                }

                // 5. 백업 및 데이터
                item(key = "sec_backup") {
                    IrisSectionHeader("백업 및 데이터", modifier = Modifier.padding(horizontal = headerPad))
                    IrisGroupedList(
                        dividerStart = 68.dp,
                        modifier = Modifier.padding(horizontal = sidePad)
                    ) {
                        item {
                            IrisListItem(
                                headline = "자동 로컬 스냅샷 백업",
                                supporting = "변경 시 최근 7개 시점 스냅샷을 기기 내부에 자동 보관",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Backup.vector, tiles.blue) },
                                trailing = {
                                    IrisSwitch(
                                        checked = state.settings.autoLocalBackupEnabled,
                                        onCheckedChange = onUpdateAutoLocalBackup
                                    )
                                },
                                onClick = { onUpdateAutoLocalBackup(!state.settings.autoLocalBackupEnabled) }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "로컬 스냅샷 관리 · 시점 복원",
                                supporting = "SQLite DB 저장소 보호 · 최근 스냅샷에서 즉시 복원",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Stopwatch.vector, tiles.indigo) },
                                showChevron = true,
                                onClick = {
                                    snapshotsList = onListLocalSnapshots()
                                    showSnapshotsDialog = true
                                }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "JSON 백업 내보내기",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Backup.vector, tiles.emerald) },
                                showChevron = true,
                                onClick = {
                                    val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                    exportFileLauncher.launch("torabox-backup-$today.json")
                                }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "JSON 백업 가져오기",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Import.vector, tiles.cyan) },
                                showChevron = true,
                                onClick = {
                                    importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "클립보드 백업 · 복원",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Copy.vector, tiles.neutral) },
                                showChevron = true,
                                onClick = { showPasteRestoreDialog = true }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "모든 배송 데이터 초기화",
                                supporting = "테마·기본 설정은 유지됩니다",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Reset.vector, statusColors.error) },
                                showChevron = true,
                                onClick = { showResetConfirm = true }
                            )
                        }
                    }
                }

                // 6. 앱 정보 및 라이선스
                item(key = "sec_info") {
                    IrisSectionHeader("앱 정보 및 라이선스", modifier = Modifier.padding(horizontal = headerPad))
                    IrisGroupedList(
                        dividerStart = 68.dp,
                        modifier = Modifier.padding(horizontal = sidePad)
                    ) {
                        item {
                            IrisListItem(
                                headline = "앱 업데이트 확인",
                                supporting = when {
                                    updateUiState.isChecking -> "확인 중"
                                    !updateUiState.lastStatusNote.isNullOrBlank() -> "v${BuildConfig.VERSION_NAME} · ${updateUiState.lastStatusNote}"
                                    else -> "v${BuildConfig.VERSION_NAME}"
                                },
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Refresh.vector, tiles.blue) },
                                showChevron = true,
                                onClick = onCheckForUpdate
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "오픈소스 라이선스",
                                supporting = "Iris UI (Apache 2.0) · Solar Icons · Wanted Sans",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.Info.vector, tiles.neutral) },
                                showChevron = true,
                                onClick = { showLicenseDialog = true }
                            )
                        }
                        item {
                            IrisListItem(
                                headline = "토라박스 (ToraBox)",
                                supporting = "v${BuildConfig.VERSION_NAME} · Iris UI (ColorOS 17)",
                                leading = { IrisIconTile(SolarBoldDuotoneIcons.BoxMinimal.vector, tiles.blue) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    var keyText by remember(showSweetTrackerDialog, state.settings.sweetTrackerApiKey) {
        mutableStateOf(state.settings.sweetTrackerApiKey)
    }
    IrisInputDialog(
        visible = showSweetTrackerDialog,
        onDismissRequest = { showSweetTrackerDialog = false },
        title = "스마트택배 API 키 설정",
        message = "중소 화물·B2B 택배사까지 모두 API로 조회하려면 키를 입력해 주세요 (비워두면 직접 조회만 사용)",
        value = keyText,
        onValueChange = { keyText = it },
        placeholder = "t_key 입력",
        confirmText = "저장",
        dismissText = "취소",
        allowEmpty = true,
        onConfirm = { value ->
            onUpdateSweetTrackerApiKey(value)
            showSweetTrackerDialog = false
            onNotify(if (value.isBlank()) "스마트택배 API 키를 비웠습니다" else "스마트택배 API 키를 저장했습니다")
        }
    )

    var epText by remember(showEndpointDialog, state.settings.customTrackerEndpoint) {
        mutableStateOf(state.settings.customTrackerEndpoint)
    }
    IrisDialog(
        visible = showEndpointDialog,
        onDismissRequest = { showEndpointDialog = false },
        title = "Delivery Tracker 엔드포인트",
        message = "직접 조회가 실패할 때 사용할 보조 REST API 주소를 설정합니다",
        confirmText = "저장",
        dismissText = "취소",
        onConfirm = {
            onUpdateCustomTrackerEndpoint(epText)
            showEndpointDialog = false
            onNotify("보조 조회 엔드포인트를 저장했습니다")
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IrisUnderlineTextField(
                    value = epText,
                    onValueChange = { epText = it },
                    placeholder = "HTTPS 기본 URL"
                )
                IrisSecondaryButton(
                    text = "기본값으로 복원",
                    onClick = { epText = "https://apis.tracker.delivery" },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )

    var pasteJson by remember(showPasteRestoreDialog) { mutableStateOf("") }
    IrisDialogContainer(
        visible = showPasteRestoreDialog,
        onDismissRequest = { showPasteRestoreDialog = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            IrisText(
                text = "클립보드 JSON 백업 · 복원",
                style = typo.dialogTitle,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            IrisSecondaryButton(
                text = "현재 데이터 JSON 복사",
                onClick = {
                    haptics.perform(ToraHapticKind.Confirm)
                    clipboardManager.setText(AnnotatedString(onExportJson()))
                    onNotify("백업 JSON을 클립보드에 복사했습니다")
                },
                modifier = Modifier.fillMaxWidth()
            )
            ToraSubtleHairline()
            IrisUnderlineTextField(
                value = pasteJson,
                onValueChange = { pasteJson = it },
                placeholder = "복원할 JSON 텍스트 붙여넣기",
                singleLine = false
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IrisSecondaryButton(
                    text = "취소",
                    onClick = { showPasteRestoreDialog = false },
                    modifier = Modifier.weight(1f)
                )
                IrisPrimaryButton(
                    text = "복원 실행",
                    onClick = {
                        onPreviewBackupJson(pasteJson).onSuccess { parsed ->
                            showPasteRestoreDialog = false
                            pendingImportBackup = pasteJson to parsed
                        }.onFailure {
                            onNotify("유효한 JSON 형식이 아닙니다")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    val importPair = pendingImportBackup
    if (importPair != null) {
        val (rawJsonToRestore, preview) = importPair
        ConfirmActionDialog(
            show = true,
            title = "백업 데이터 복원 확인",
            summary = "현재 저장된 데이터가 아래 백업 내용으로 덮어씌워집니다.\n\n등록된 송장 ${preview.shipments.size}건\n\n복원을 계속할까요?",
            confirmText = "덮어쓰고 복원",
            isDestructive = true,
            onDismiss = { pendingImportBackup = null },
            onConfirm = {
                pendingImportBackup = null
                onImportJson(rawJsonToRestore).onSuccess {
                    onNotify("백업 데이터를 복원했습니다")
                }.onFailure {
                    onNotify("백업 복원 중 오류가 발생했습니다")
                }
            }
        )
    }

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

    var pcccInput by remember(showPcccDialog, state.settings.personalCustomsCode) {
        mutableStateOf(state.settings.personalCustomsCode)
    }
    IrisDialog(
        visible = showPcccDialog,
        onDismissRequest = { showPcccDialog = false },
        title = "개인통관고유부호 (PCCC)",
        message = "Android Keystore(AES-GCM)로 기기 내부에만 암호화 보관되며 JSON 백업에는 기본 포함되지 않습니다",
        confirmText = "저장",
        dismissText = "취소",
        onConfirm = {
            onUpdatePersonalCustomsCode(pcccInput)
            showPcccDialog = false
            onNotify("개인통관고유부호를 암호화 저장했습니다")
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IrisUnderlineTextField(
                    value = pcccInput,
                    onValueChange = { pcccInput = it.uppercase() },
                    placeholder = "예: P123456789012"
                )
                if (state.settings.personalCustomsCode.isNotBlank()) {
                    IrisSecondaryButton(
                        text = "저장된 부호 삭제",
                        onClick = {
                            onUpdatePersonalCustomsCode("")
                            showPcccDialog = false
                            onNotify("개인통관고유부호를 삭제했습니다")
                        },
                        contentColor = statusColors.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    )

    var doorLockInput by remember(showDoorLockDialog, state.settings.doorLockHint) {
        mutableStateOf(state.settings.doorLockHint)
    }
    IrisInputDialog(
        visible = showDoorLockDialog,
        onDismissRequest = { showDoorLockDialog = false },
        title = "공동현관 · 부재 안내 문구",
        message = "상세 화면에서 '부재 메시지 복사'를 누르면 기사님 안내 문구에 자동으로 포함됩니다",
        value = doorLockInput,
        onValueChange = { doorLockInput = it },
        placeholder = "예: 공동현관 #1234* / 경비실 앞",
        confirmText = "저장",
        dismissText = "취소",
        allowEmpty = true,
        onConfirm = { value ->
            onUpdateDoorLockHint(value)
            showDoorLockDialog = false
            onNotify("부재 안내 문구를 저장했습니다")
        }
    )

    IrisDialogContainer(
        visible = showCaptureAppsDialog,
        onDismissRequest = { showCaptureAppsDialog = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "자동 수집 대상 앱 선택",
                style = typo.dialogTitle,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                IrisGroupedList(dividerStart = 16.dp, color = colors.surfaceElevated) {
                    NotificationMessageParser.supportedCaptureApps.forEach { (pkg, label) ->
                        item {
                            IrisListItem(
                                headline = label,
                                supporting = pkg,
                                trailing = {
                                    IrisSwitch(
                                        checked = pkg in state.settings.autoCaptureAllowedPackages,
                                        onCheckedChange = { onToggleCapturePackage(pkg) }
                                    )
                                },
                                onClick = { onToggleCapturePackage(pkg) }
                            )
                        }
                    }
                }
            }
            IrisPrimaryButton(
                text = "완료",
                onClick = { showCaptureAppsDialog = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    IrisDialogContainer(
        visible = showNotifyPhasesDialog,
        onDismissRequest = { showNotifyPhasesDialog = false }
    ) {
        val selectablePhases = listOf(
            StandardDeliveryPhase.PICKED_UP to "택배사가 상품을 인수했을 때",
            StandardDeliveryPhase.IN_TRANSIT to "허브·터미널 간 이동 중일 때",
            StandardDeliveryPhase.ARRIVED_AT_BRANCH to "배달 영업소·지점에 도착했을 때",
            StandardDeliveryPhase.OUT_FOR_DELIVERY to "배송 기사님이 출발했을 때",
            StandardDeliveryPhase.DELIVERED to "배송이 완료되었을 때",
            StandardDeliveryPhase.EXCEPTION to "반송·미배달 등 예외 발생 시"
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "알림 받을 배송 단계",
                style = typo.dialogTitle,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                IrisGroupedList(dividerStart = 16.dp, color = colors.surfaceElevated) {
                    selectablePhases.forEach { (phase, desc) ->
                        item {
                            IrisListItem(
                                headline = phase.label,
                                supporting = desc,
                                trailing = {
                                    IrisSwitch(
                                        checked = phase in state.settings.notifyPhases,
                                        onCheckedChange = { onToggleNotifyPhase(phase) }
                                    )
                                },
                                onClick = { onToggleNotifyPhase(phase) }
                            )
                        }
                    }
                }
            }
            IrisPrimaryButton(
                text = "완료",
                onClick = { showNotifyPhasesDialog = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    var pickedStart by remember(showQuietHoursDialog, state.settings.quietHoursStartHour) {
        mutableIntStateOf(state.settings.quietHoursStartHour)
    }
    var pickedEnd by remember(showQuietHoursDialog, state.settings.quietHoursEndHour) {
        mutableIntStateOf(state.settings.quietHoursEndHour)
    }
    IrisDialog(
        visible = showQuietHoursDialog,
        onDismissRequest = { showQuietHoursDialog = false },
        title = "야간 방해금지 시간대",
        message = "설정한 시간 동안 배송 상태 및 이상 감지 알림을 보류합니다",
        confirmText = "적용",
        dismissText = "취소",
        onConfirm = {
            onUpdateQuietHours(true, pickedStart, pickedEnd)
            showQuietHoursDialog = false
            onNotify("방해금지 시간을 ${pickedStart}시 ~ ${pickedEnd}시로 설정했습니다")
        },
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IrisText("시작", style = typo.caption, color = colors.contentSecondary)
                    IrisNumberPicker(
                        value = pickedStart,
                        onValueChange = { pickedStart = it },
                        range = 0..23,
                        format = { "${it}시" }
                    )
                }
                IrisText("~", style = typo.title, color = colors.contentSecondary)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IrisText("종료", style = typo.caption, color = colors.contentSecondary)
                    IrisNumberPicker(
                        value = pickedEnd,
                        onValueChange = { pickedEnd = it },
                        range = 0..23,
                        format = { "${it}시" }
                    )
                }
            }
        }
    )

    IrisDialogContainer(
        visible = showSnapshotsDialog,
        onDismissRequest = { showSnapshotsDialog = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "로컬 자동 스냅샷 백업",
                style = typo.dialogTitle,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            IrisText(
                text = "기기 내부에 보관된 최근 시점 스냅샷(최대 7개)에서 즉시 복원할 수 있습니다",
                style = typo.bodySmall,
                color = colors.contentSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            IrisSecondaryButton(
                text = "지금 스냅샷 만들기",
                onClick = {
                    val created = onCreateLocalSnapshot()
                    snapshotsList = onListLocalSnapshots()
                    onNotify(if (created != null) "현재 시점 스냅샷을 저장했습니다" else "스냅샷 생성에 실패했습니다")
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (snapshotsList.isEmpty()) {
                IrisText(
                    text = "아직 저장된 로컬 스냅샷이 없습니다.",
                    style = typo.caption,
                    color = colors.contentSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                val fmt = remember { SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    IrisGroupedList(dividerStart = 16.dp, color = colors.surfaceElevated) {
                        snapshotsList.forEach { snap ->
                            val kb = ((snap.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                            item {
                                IrisListItem(
                                    headline = fmt.format(Date(snap.createdAtEpochMs)),
                                    supporting = "송장 ${snap.shipmentCount}건 · ${kb}KB",
                                    showChevron = true,
                                    onClick = {
                                        showSnapshotsDialog = false
                                        pendingRestoreSnapshot = snap
                                    }
                                )
                            }
                        }
                    }
                }
            }
            IrisPrimaryButton(
                text = "닫기",
                onClick = { showSnapshotsDialog = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    val snapToRestore = pendingRestoreSnapshot
    if (snapToRestore != null) {
        val snapDate = remember(snapToRestore.createdAtEpochMs) {
            SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA).format(Date(snapToRestore.createdAtEpochMs))
        }
        ConfirmActionDialog(
            show = true,
            title = "로컬 스냅샷 복원",
            summary = "$snapDate 시점 스냅샷(송장 ${snapToRestore.shipmentCount}건)으로 복원할까요?\n암호화된 API 키와 개인통관고유부호는 유지됩니다.",
            confirmText = "시점 복원",
            isDestructive = true,
            onDismiss = { pendingRestoreSnapshot = null },
            onConfirm = {
                pendingRestoreSnapshot = null
                onRestoreLocalSnapshot(snapToRestore.fileName)
                    .onSuccess { count -> onNotify("스냅샷에서 송장 ${count}건을 복원했습니다") }
                    .onFailure { onNotify("스냅샷 복원에 실패했습니다") }
            }
        )
    }

    IrisDialogContainer(
        visible = showLicenseDialog,
        onDismissRequest = { showLicenseDialog = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "오픈소스 라이선스",
                style = typo.dialogTitle,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LicenseBlock(
                    name = "Iris UI Kit (ColorOS 17 style)",
                    license = "Apache 2.0",
                    detail = "Copyright 2026 Markus-Q\nhttps://github.com/Markus-Q/ColorOS-17-Jetpack-Compose\nApache License 2.0에 따라 사용합니다. ColorOS 및 OnePlus는 해당 소유자의 상표입니다."
                )
                ToraSubtleHairline()
                LicenseBlock(
                    name = "Solar Icons (Bold Duotone)",
                    license = "CC BY 4.0",
                    detail = "Copyright © 480 Design\nhttps://github.com/480-Design/Solar-Icon-Set\nCreative Commons Attribution 4.0 International (CC BY 4.0)"
                )
                ToraSubtleHairline()
                LicenseBlock(
                    name = "Wanted Sans",
                    license = "SIL OFL 1.1",
                    detail = "Copyright © Wanted Lab, Inc.\nhttps://github.com/wanteddev/wanted-sans\nSIL Open Font License 1.1에 따라 번들 탑재되었습니다."
                )
                ToraSubtleHairline()
                LicenseBlock(
                    name = "Jetpack Compose · AndroidX · Kotlin",
                    license = "Apache 2.0",
                    detail = "Copyright © Google LLC / JetBrains s.r.o.\nApache License 2.0에 따라 사용합니다."
                )
            }
            IrisPrimaryButton(
                text = "닫기",
                onClick = { showLicenseDialog = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun LicenseBlock(name: String, license: String, detail: String) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(ToraIrisTheme.spacing.xxs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IrisText(
                text = name,
                style = typo.label,
                color = colors.content,
                modifier = Modifier.weight(1f)
            )
            IrisText(
                text = license,
                style = typo.captionStrong,
                color = colors.accentText
            )
        }
        IrisText(
            text = detail,
            style = typo.caption,
            color = colors.contentSecondary
        )
    }
}
