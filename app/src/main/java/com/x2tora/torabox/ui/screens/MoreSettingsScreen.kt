package com.x2tora.torabox.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraDialog
import com.x2tora.torabox.ui.designsystem.ToraDivider
import com.x2tora.torabox.ui.designsystem.ToraDropdownRow
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraSettingRow
import com.x2tora.torabox.ui.designsystem.ToraSwitchRow
import com.x2tora.torabox.ui.designsystem.ToraTextField
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.toraElasticOverscroll
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreSettingsScreen(
    state: ToraBoxDataState,
    updateUiState: AppUpdateUiState,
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
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sidePad = ((maxWidth - 620.dp) / 2f).coerceAtLeast(16.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .toraElasticOverscroll(allowTopBounce = true, allowBottomBounce = true),
            contentPadding = PaddingValues(
                start = sidePad,
                end = sidePad,
                top = 12.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToraSectionHeader(title = "화면 · 테마 설정")
                    ToraCard(contentPadding = PaddingValues(0.dp)) {
                        val options = ThemeOption.entries
                        ToraDropdownRow(
                            title = "테마 모드",
                            summary = "토라박스 고유 브랜드 팔레트 적용",
                            items = options.map { it.label },
                            selectedIndex = options.indexOf(state.settings.themeOption).coerceAtLeast(0),
                            onSelectedIndexChange = { onUpdateTheme(options[it]) },
                            leadingIcon = SolarBoldDuotoneIcons.Theme
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSwitchRow(
                            title = "AMOLED 순수 블랙",
                            summary = "다크 모드에서 완전한 검은색(#000000) 배경 사용",
                            checked = state.settings.amoledBlackEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateAmoledBlack(enabled)
                                onNotify(
                                    if (enabled) "AMOLED 순수 블랙 다크 모드를 켰습니다"
                                    else "기본 다크 팔레트로 전환했습니다"
                                )
                            },
                            leadingIcon = SolarBoldDuotoneIcons.Theme
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSwitchRow(
                            title = "대화면 듀얼 칼럼 보기",
                            summary = "태블릿·폴더블에서 좌우 2단 분할 표시",
                            checked = state.settings.wideDualLayoutEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateWideDualLayout(enabled)
                                onNotify(
                                    if (enabled) "넓은 화면에서 듀얼 칼럼 레이아웃이 활성화되었습니다"
                                    else "대화면에서도 중앙 단일 보기로 표시됩니다"
                                )
                            },
                            leadingIcon = SolarBoldDuotoneIcons.Tune
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToraSectionHeader(title = "배송 조회 · 확장 API")
                    ToraCard(contentPadding = PaddingValues(0.dp)) {
                        ToraSwitchRow(
                            title = "앱 실행 시 진행중 배송 자동 새로고침",
                            checked = state.settings.autoRefreshOnLaunch,
                            onCheckedChange = onUpdateAutoRefreshOnLaunch,
                            leadingIcon = SolarBoldDuotoneIcons.Refresh
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSwitchRow(
                            title = "클립보드 송장번호 자동 감지",
                            checked = state.settings.autoDetectClipboardWaybill,
                            onCheckedChange = onUpdateAutoDetectClipboard,
                            leadingIcon = SolarBoldDuotoneIcons.Paste
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSwitchRow(
                            title = "백그라운드 배송 알림",
                            summary = "집하·이동·배송출발·완료 단계 변경 시 알림",
                            checked = state.settings.backgroundSyncEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateBackgroundSync(enable, state.settings.backgroundSyncIntervalHours)
                                    onNotify(if (enable) "백그라운드 배송 알림이 활성화되었습니다" else "백그라운드 배송 알림을 껐습니다")
                                }
                            },
                            leadingIcon = SolarBoldDuotoneIcons.Bell
                        )
                        AnimatedVisibility(
                            visible = state.settings.backgroundSyncEnabled,
                            enter = ToraBoxMotion.expandEnter(),
                            exit = ToraBoxMotion.shrinkExit()
                        ) {
                            Column {
                                ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                val intervals = listOf(1, 3, 6, 12)
                                val intervalLabels = intervals.map { "${it}시간마다 자동 조회" }
                                val selectedIntervalIndex = intervals.indexOf(state.settings.backgroundSyncIntervalHours)
                                    .takeIf { it >= 0 } ?: 1
                                ToraDropdownRow(
                                    title = "자동 조회 주기",
                                    items = intervalLabels,
                                    selectedIndex = selectedIntervalIndex,
                                    onSelectedIndexChange = { idx ->
                                        onUpdateBackgroundSync(true, intervals[idx])
                                    },
                                    leadingIcon = SolarBoldDuotoneIcons.Timer
                                )
                            }
                        }
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        val archiveDaysOptions = listOf(0, 3, 7, 14)
                        val archiveLabels = listOf("사용 안 함", "3일 후 자동 보관", "7일 후 자동 보관", "14일 후 자동 보관")
                        val selectedArchiveIndex = archiveDaysOptions.indexOf(state.settings.autoArchiveDeliveredDays)
                            .takeIf { it >= 0 } ?: 0
                        ToraDropdownRow(
                            title = "배송완료 자동 보관",
                            items = archiveLabels,
                            selectedIndex = selectedArchiveIndex,
                            onSelectedIndexChange = { idx ->
                                onUpdateAutoArchiveDays(archiveDaysOptions[idx])
                            },
                            leadingIcon = ToraCustomIcons.ArchiveBox
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "스마트택배 API 키 (선택)",
                            summary = if (state.settings.sweetTrackerApiKey.isBlank()) {
                                "미설정 · 주요 택배사는 키 없이도 직접 조회 가능"
                            } else "설정됨 · 73개 국내 택배사 확장 조회 사용",
                            leadingIcon = SolarBoldDuotoneIcons.Lock,
                            showChevron = true,
                            onClick = { showSweetTrackerDialog = true }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "Delivery Tracker 통합 엔드포인트",
                            summary = state.settings.customTrackerEndpoint,
                            leadingIcon = SolarBoldDuotoneIcons.Link,
                            showChevron = true,
                            onClick = { showEndpointDialog = true }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "지원 택배사 도감 (109종)",
                            summary = "각 택배사별 배송 진행단계·고객센터·송장 규칙 확인",
                            leadingIcon = ToraCustomIcons.HubWarehouse,
                            showChevron = true,
                            onClick = onOpenCarrierDirectory
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "샘플 배송 데이터 추가",
                            summary = "CJ대한통운 · 우체국 · GS반값택배 예시 확인",
                            leadingIcon = ToraCustomIcons.ParcelBox,
                            showChevron = true,
                            onClick = {
                                onLoadSampleShipments()
                                onNotify("샘플 배송 3건을 추가했습니다")
                            }
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToraSectionHeader(title = "알림 자동 수집 · 스마트 알림")
                    ToraCard(contentPadding = PaddingValues(0.dp)) {
                        val listenerGranted = ToraBoxNotificationListenerService.isEnabled(context)
                        ToraSwitchRow(
                            title = "카톡·쇼핑몰 알림 자동 수집",
                            summary = if (listenerGranted) {
                                "앱을 열지 않아도 알림에서 송장을 자동 추출합니다"
                            } else {
                                "권한 허용 필요 · 탭하여 시스템 알림 접근 설정 열기"
                            },
                            checked = state.settings.autoCaptureNotificationsEnabled && listenerGranted,
                            onCheckedChange = { enable ->
                                if (enable && !ToraBoxNotificationListenerService.isEnabled(context)) {
                                    onUpdateAutoCaptureNotifications(true)
                                    ToraBoxNotificationListenerService.openSettings(context)
                                    onNotify("시스템 설정에서 '토라박스' 알림 접근을 허용해 주세요")
                                } else {
                                    onUpdateAutoCaptureNotifications(enable)
                                }
                            },
                            leadingIcon = ToraCustomIcons.SmsParseBubble
                        )
                        AnimatedVisibility(
                            visible = state.settings.autoCaptureNotificationsEnabled,
                            enter = ToraBoxMotion.expandEnter(),
                            exit = ToraBoxMotion.shrinkExit()
                        ) {
                            Column {
                                ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                ToraSwitchRow(
                                    title = "감지 즉시 자동 등록",
                                    summary = if (state.settings.autoCaptureRegisterImmediately) {
                                        "켜짐 · 송장 목록에 바로 추가하고 조회합니다"
                                    } else {
                                        "꺼짐 · 홈 상단 대기함 배너에서 확인 후 등록"
                                    },
                                    checked = state.settings.autoCaptureRegisterImmediately,
                                    onCheckedChange = onUpdateAutoCaptureRegisterImmediately,
                                    leadingIcon = ToraCustomIcons.WaybillSlip
                                )
                                ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                val enabledAppNames = NotificationMessageParser.supportedCaptureApps
                                    .filter { (pkg, _) -> pkg in state.settings.autoCaptureAllowedPackages }
                                    .map { it.second }
                                ToraSettingRow(
                                    title = "자동 수집 대상 앱",
                                    summary = if (enabledAppNames.isEmpty()) {
                                        "선택된 앱 없음"
                                    } else {
                                        "${enabledAppNames.size}개 선택 · ${enabledAppNames.take(3).joinToString(", ")}" +
                                            if (enabledAppNames.size > 3) " 외 ${enabledAppNames.size - 3}개" else ""
                                    },
                                    leadingIcon = SolarBoldDuotoneIcons.Tune,
                                    showChevron = true,
                                    onClick = { showCaptureAppsDialog = true }
                                )
                            }
                        }
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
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
                        ToraSettingRow(
                            title = "알림 받을 배송 단계",
                            summary = if (selectedPhaseNames.isEmpty()) {
                                "선택된 단계 없음 (단계 알림 꺼짐)"
                            } else {
                                selectedPhaseNames.joinToString(" · ")
                            },
                            leadingIcon = SolarBoldDuotoneIcons.Bell,
                            showChevron = true,
                            onClick = { showNotifyPhasesDialog = true }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        val quietStart = state.settings.quietHoursStartHour
                        val quietEnd = state.settings.quietHoursEndHour
                        ToraSwitchRow(
                            title = "야간 방해금지 (${quietStart}시 ~ ${quietEnd}시)",
                            summary = "설정한 야간 시간에는 푸시 알림을 보내지 않습니다",
                            checked = state.settings.quietHoursEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateQuietHours(enabled, quietStart, quietEnd)
                            },
                            leadingIcon = SolarBoldDuotoneIcons.Alarm
                        )
                        AnimatedVisibility(
                            visible = state.settings.quietHoursEnabled,
                            enter = ToraBoxMotion.expandEnter(),
                            exit = ToraBoxMotion.shrinkExit()
                        ) {
                            Column {
                                ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                ToraSettingRow(
                                    title = "방해금지 시간대 변경",
                                    summary = "${quietStart}시 00분 ~ 다음날 ${quietEnd}시 00분",
                                    leadingIcon = SolarBoldDuotoneIcons.Timer,
                                    showChevron = true,
                                    onClick = { showQuietHoursDialog = true }
                                )
                            }
                        }
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSwitchRow(
                            title = "정체·반송·통관보류 이상 감지 알림",
                            summary = "48시간 정체, 오분류, 반송, 통관 보류 감지 시 즉시 알림",
                            checked = state.settings.notifyAnomalies,
                            onCheckedChange = onUpdateNotifyAnomalies,
                            leadingIcon = SolarBoldDuotoneIcons.Warning
                        )
                        if (LiveUpdateNotificationManager.isSupported()) {
                            ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ToraSwitchRow(
                                title = "상태바·잠금화면 Live Updates",
                                summary = "배송출발·고정 배송을 상태바 칩과 진행바로 실시간 표시",
                                checked = state.settings.liveUpdatesEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onUpdateLiveUpdatesEnabled(enable)
                                },
                                leadingIcon = ToraCustomIcons.DeliveryTruck
                            )
                            if (state.settings.liveUpdatesEnabled && !LiveUpdateNotificationManager.canPostPromoted(context)) {
                                ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                ToraSettingRow(
                                    title = "승격 알림(Live Updates) 시스템 허용",
                                    summary = "상태바 칩 노출을 위해 시스템 설정에서 허용해 주세요",
                                    leadingIcon = SolarBoldDuotoneIcons.Info,
                                    showChevron = true,
                                    onClick = { LiveUpdateNotificationManager.openPromotionSettings(context) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToraSectionHeader(title = "보안 · 해외직구 · 편의 동작")
                    ToraCard(contentPadding = PaddingValues(0.dp)) {
                        val maskedPccc = state.settings.personalCustomsCode.let { p ->
                            if (p.length >= 6) "${p.take(2)}*******${p.takeLast(3)}" else if (p.isNotBlank()) "설정됨" else "미설정 · UNI-PASS 암호화 저장"
                        }
                        ToraSettingRow(
                            title = "개인통관고유부호 (PCCC)",
                            summary = maskedPccc,
                            leadingIcon = ToraCustomIcons.CustomsPlane,
                            showChevron = true,
                            onClick = { showPcccDialog = true }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSwitchRow(
                            title = "생체인증 · 기기 잠금",
                            summary = if (BiometricAuthHelper.canAuthenticate(context)) {
                                "앱 실행 시 지문·얼굴·기기 비밀번호로 보호합니다"
                            } else {
                                "기기에 생체인증 또는 화면 잠금이 설정되어 있지 않습니다"
                            },
                            checked = state.settings.biometricLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !BiometricAuthHelper.canAuthenticate(context)) {
                                    onNotify("먼저 기기 설정에서 화면 잠금이나 생체인증을 등록해 주세요")
                                } else {
                                    onUpdateBiometricLock(enable)
                                }
                            },
                            leadingIcon = SolarBoldDuotoneIcons.ShieldCheck
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "공동현관 · 부재 안내 문구",
                            summary = state.settings.doorLockHint.ifBlank { "미설정 · 상세 화면 '부재 메시지 복사'에 자동 포함" },
                            leadingIcon = SolarBoldDuotoneIcons.Notes,
                            showChevron = true,
                            onClick = { showDoorLockDialog = true }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        val swipeOpts = SwipeActionOption.entries
                        ToraDropdownRow(
                            title = "오른쪽 스와이프 동작",
                            items = swipeOpts.map { it.label },
                            selectedIndex = swipeOpts.indexOf(state.settings.swipeRightAction).coerceAtLeast(0),
                            onSelectedIndexChange = { idx ->
                                onUpdateSwipeActions(swipeOpts[idx], state.settings.swipeLeftAction)
                            },
                            leadingIcon = ToraCustomIcons.ArchiveBox
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraDropdownRow(
                            title = "왼쪽 스와이프 동작",
                            items = swipeOpts.map { it.label },
                            selectedIndex = swipeOpts.indexOf(state.settings.swipeLeftAction).coerceAtLeast(0),
                            onSelectedIndexChange = { idx ->
                                onUpdateSwipeActions(state.settings.swipeRightAction, swipeOpts[idx])
                            },
                            leadingIcon = SolarBoldDuotoneIcons.Delete
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToraSectionHeader(title = "백업 및 데이터")
                    ToraCard(contentPadding = PaddingValues(0.dp)) {
                        ToraSwitchRow(
                            title = "자동 로컬 스냅샷 백업",
                            summary = "변경 시 최근 7개 시점 스냅샷을 기기 내부에 자동 보관",
                            checked = state.settings.autoLocalBackupEnabled,
                            onCheckedChange = onUpdateAutoLocalBackup,
                            leadingIcon = SolarBoldDuotoneIcons.Backup
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "로컬 스냅샷 관리 · 시점 복원",
                            summary = "SQLite DB 저장소 보호 · 최근 스냅샷에서 즉시 복원",
                            leadingIcon = SolarBoldDuotoneIcons.Timer,
                            showChevron = true,
                            onClick = {
                                snapshotsList = onListLocalSnapshots()
                                showSnapshotsDialog = true
                            }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "JSON 백업 내보내기",
                            leadingIcon = SolarBoldDuotoneIcons.Backup,
                            showChevron = true,
                            onClick = {
                                val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                exportFileLauncher.launch("torabox-backup-$today.json")
                            }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "JSON 백업 가져오기",
                            leadingIcon = SolarBoldDuotoneIcons.Import,
                            showChevron = true,
                            onClick = {
                                importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "클립보드 백업 · 복원",
                            leadingIcon = SolarBoldDuotoneIcons.Copy,
                            showChevron = true,
                            onClick = { showPasteRestoreDialog = true }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "모든 배송 데이터 초기화",
                            summary = "테마·기본 설정은 유지됩니다",
                            leadingIcon = SolarBoldDuotoneIcons.Reset,
                            destructive = true,
                            showChevron = true,
                            onClick = { showResetConfirm = true }
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToraSectionHeader(title = "앱 정보 및 라이선스")
                    ToraCard(contentPadding = PaddingValues(0.dp)) {
                        ToraSettingRow(
                            title = "앱 업데이트 확인",
                            summary = when {
                                updateUiState.isChecking -> "확인 중"
                                !updateUiState.lastStatusNote.isNullOrBlank() -> "v${BuildConfig.VERSION_NAME} · ${updateUiState.lastStatusNote}"
                                else -> "v${BuildConfig.VERSION_NAME}"
                            },
                            leadingIcon = SolarBoldDuotoneIcons.Refresh,
                            showChevron = true,
                            onClick = onCheckForUpdate
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "오픈소스 라이선스",
                            summary = "Solar Icons (CC BY 4.0) · Wanted Sans (OFL 1.1)",
                            leadingIcon = SolarBoldDuotoneIcons.Info,
                            showChevron = true,
                            onClick = { showLicenseDialog = true }
                        )
                        ToraDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ToraSettingRow(
                            title = "토라박스 (ToraBox)",
                            summary = "v${BuildConfig.VERSION_NAME} · ToraDS",
                            leadingIcon = ToraCustomIcons.ToraBoxMark
                        )
                    }
                }
            }
        }
    }

    if (showSweetTrackerDialog) {
        var keyText by remember(state.settings.sweetTrackerApiKey) { mutableStateOf(state.settings.sweetTrackerApiKey) }
        ToraDialog(
            show = true,
            title = "스마트택배 API 키 설정",
            summary = "주요 택배사는 키 없이도 직접 조회되며, 중소 화물·B2B 택배사까지 모두 API로 조회하려면 키를 입력해 주세요",
            onDismissRequest = { showSweetTrackerDialog = false }
        ) {
            ToraTextField(
                value = keyText,
                onValueChange = { keyText = it },
                placeholder = "t_key 입력 (비워두면 직접 조회만 사용)"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToraButton(text = "취소", onClick = { showSweetTrackerDialog = false }, variant = ToraButtonVariant.Secondary, modifier = Modifier.weight(1f))
                ToraButton(
                    text = "저장",
                    onClick = {
                        onUpdateSweetTrackerApiKey(keyText)
                        showSweetTrackerDialog = false
                        onNotify(if (keyText.isBlank()) "스마트택배 API 키를 비웠습니다" else "스마트택배 API 키를 저장했습니다")
                    },
                    variant = ToraButtonVariant.Primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showEndpointDialog) {
        var epText by remember(state.settings.customTrackerEndpoint) { mutableStateOf(state.settings.customTrackerEndpoint) }
        ToraDialog(
            show = true,
            title = "Delivery Tracker 엔드포인트",
            summary = "직접 조회가 실패할 때 사용할 보조 REST API 주소를 설정합니다",
            onDismissRequest = { showEndpointDialog = false }
        ) {
            ToraTextField(
                value = epText,
                onValueChange = { epText = it },
                placeholder = "HTTPS 기본 URL"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToraButton(text = "기본값", onClick = { epText = "https://apis.tracker.delivery" }, variant = ToraButtonVariant.Secondary, modifier = Modifier.weight(0.9f))
                ToraButton(
                    text = "저장",
                    onClick = {
                        onUpdateCustomTrackerEndpoint(epText)
                        showEndpointDialog = false
                        onNotify("보조 조회 엔드포인트를 저장했습니다")
                    },
                    variant = ToraButtonVariant.Primary,
                    modifier = Modifier.weight(1.1f)
                )
            }
        }
    }

    var pasteJson by remember(showPasteRestoreDialog) { mutableStateOf("") }
    ToraDialog(
        show = showPasteRestoreDialog,
        title = "클립보드 JSON 백업 · 복원",
        onDismissRequest = { showPasteRestoreDialog = false }
    ) {
        ToraButton(
            text = "현재 데이터 JSON 복사",
            onClick = {
                clipboardManager.setText(AnnotatedString(onExportJson()))
                onNotify("백업 JSON을 클립보드에 복사했습니다")
            },
            variant = ToraButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
        ToraDivider()
        ToraTextField(
            value = pasteJson,
            onValueChange = { pasteJson = it },
            placeholder = "복원할 JSON 텍스트 붙여넣기",
            singleLine = false,
            minLines = 3
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToraButton(text = "취소", onClick = { showPasteRestoreDialog = false }, variant = ToraButtonVariant.Secondary, modifier = Modifier.weight(1f))
            ToraButton(
                text = "복원 실행",
                onClick = {
                    onPreviewBackupJson(pasteJson).onSuccess { parsed ->
                        showPasteRestoreDialog = false
                        pendingImportBackup = pasteJson to parsed
                    }.onFailure {
                        onNotify("유효한 JSON 형식이 아닙니다")
                    }
                },
                variant = ToraButtonVariant.Primary,
                modifier = Modifier.weight(1f)
            )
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

    var pcccInput by remember(showPcccDialog) { mutableStateOf(state.settings.personalCustomsCode) }
    ToraDialog(
        show = showPcccDialog,
        title = "개인통관고유부호 (PCCC)",
        summary = "Android Keystore(AES-GCM)로 기기 내부에만 암호화 보관되며 JSON 백업에는 기본 포함되지 않습니다",
        onDismissRequest = { showPcccDialog = false }
    ) {
        ToraTextField(
            value = pcccInput,
            onValueChange = { pcccInput = it.uppercase() },
            placeholder = "예: P123456789012"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToraButton(
                text = "삭제",
                onClick = {
                    onUpdatePersonalCustomsCode("")
                    showPcccDialog = false
                    onNotify("개인통관고유부호를 삭제했습니다")
                },
                variant = ToraButtonVariant.Secondary,
                modifier = Modifier.weight(0.9f)
            )
            ToraButton(
                text = "저장",
                onClick = {
                    onUpdatePersonalCustomsCode(pcccInput)
                    showPcccDialog = false
                    onNotify("개인통관고유부호를 암호화 저장했습니다")
                },
                variant = ToraButtonVariant.Primary,
                modifier = Modifier.weight(1.1f)
            )
        }
    }

    var doorLockInput by remember(showDoorLockDialog) { mutableStateOf(state.settings.doorLockHint) }
    ToraDialog(
        show = showDoorLockDialog,
        title = "공동현관 · 부재 안내 문구",
        summary = "상세 화면에서 '부재 메시지 복사'를 누르면 기사님 안내 문구에 자동으로 포함됩니다",
        onDismissRequest = { showDoorLockDialog = false }
    ) {
        ToraTextField(
            value = doorLockInput,
            onValueChange = { doorLockInput = it },
            placeholder = "예: 공동현관 #1234* / 경비실 앞"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToraButton(text = "취소", onClick = { showDoorLockDialog = false }, variant = ToraButtonVariant.Secondary, modifier = Modifier.weight(0.9f))
            ToraButton(
                text = "저장",
                onClick = {
                    onUpdateDoorLockHint(doorLockInput)
                    showDoorLockDialog = false
                    onNotify("부재 안내 문구를 저장했습니다")
                },
                variant = ToraButtonVariant.Primary,
                modifier = Modifier.weight(1.1f)
            )
        }
    }

    ToraDialog(
        show = showCaptureAppsDialog,
        title = "자동 수집 대상 앱 선택",
        summary = "알림에서 운송장을 자동 추출할 앱을 선택하세요",
        onDismissRequest = { showCaptureAppsDialog = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
        ) {
            NotificationMessageParser.supportedCaptureApps.forEachIndexed { idx, (pkg, label) ->
                if (idx > 0) ToraDivider()
                ToraSwitchRow(
                    title = label,
                    summary = pkg,
                    checked = pkg in state.settings.autoCaptureAllowedPackages,
                    onCheckedChange = { onToggleCapturePackage(pkg) }
                )
            }
        }
        ToraButton(
            text = "완료",
            onClick = { showCaptureAppsDialog = false },
            variant = ToraButtonVariant.Primary,
            modifier = Modifier.fillMaxWidth()
        )
    }

    ToraDialog(
        show = showNotifyPhasesDialog,
        title = "알림 받을 배송 단계",
        summary = "백그라운드 동기화 시 푸시 알림을 받을 단계를 선택하세요",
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
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
        ) {
            selectablePhases.forEachIndexed { idx, (phase, desc) ->
                if (idx > 0) ToraDivider()
                ToraSwitchRow(
                    title = phase.label,
                    summary = desc,
                    checked = phase in state.settings.notifyPhases,
                    onCheckedChange = { onToggleNotifyPhase(phase) }
                )
            }
        }
        ToraButton(
            text = "완료",
            onClick = { showNotifyPhasesDialog = false },
            variant = ToraButtonVariant.Primary,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showQuietHoursDialog) {
        val startOptions = listOf(20, 21, 22, 23, 0)
        val endOptions = listOf(5, 6, 7, 8, 9, 10)
        var pickedStart by remember(state.settings.quietHoursStartHour) { mutableStateOf(state.settings.quietHoursStartHour) }
        var pickedEnd by remember(state.settings.quietHoursEndHour) { mutableStateOf(state.settings.quietHoursEndHour) }
        ToraDialog(
            show = true,
            title = "야간 방해금지 시간대",
            summary = "설정한 시간 동안은 배송 상태 및 이상 감지 알림을 잠시 보류합니다",
            onDismissRequest = { showQuietHoursDialog = false }
        ) {
            ToraDropdownRow(
                title = "시작 시각",
                items = startOptions.map { "${it}시 00분" },
                selectedIndex = startOptions.indexOf(pickedStart).takeIf { it >= 0 } ?: 3,
                onSelectedIndexChange = { pickedStart = startOptions[it] }
            )
            ToraDivider()
            ToraDropdownRow(
                title = "종료 시각",
                items = endOptions.map { "${it}시 00분" },
                selectedIndex = endOptions.indexOf(pickedEnd).takeIf { it >= 0 } ?: 2,
                onSelectedIndexChange = { pickedEnd = endOptions[it] }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToraButton(
                    text = "취소",
                    onClick = { showQuietHoursDialog = false },
                    variant = ToraButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                ToraButton(
                    text = "적용",
                    onClick = {
                        onUpdateQuietHours(true, pickedStart, pickedEnd)
                        showQuietHoursDialog = false
                        onNotify("방해금지 시간을 ${pickedStart}시 ~ ${pickedEnd}시로 설정했습니다")
                    },
                    variant = ToraButtonVariant.Primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    ToraDialog(
        show = showSnapshotsDialog,
        title = "로컬 자동 스냅샷 백업",
        summary = "기기 내부에 보관된 최근 시점 스냅샷(최대 7개)에서 즉시 복원할 수 있습니다",
        onDismissRequest = { showSnapshotsDialog = false }
    ) {
        ToraButton(
            text = "지금 스냅샷 만들기",
            onClick = {
                val created = onCreateLocalSnapshot()
                snapshotsList = onListLocalSnapshots()
                onNotify(if (created != null) "현재 시점 스냅샷을 저장했습니다" else "스냅샷 생성에 실패했습니다")
            },
            variant = ToraButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
        ToraDivider()
        if (snapshotsList.isEmpty()) {
            BasicText(
                text = "아직 저장된 로컬 스냅샷이 없습니다. 위 버튼으로 첫 스냅샷을 만들어 보세요.",
                style = typo.caption.copy(color = colors.textSecondary)
            )
        } else {
            val fmt = remember { SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                snapshotsList.forEachIndexed { idx, snap ->
                    if (idx > 0) ToraDivider()
                    val kb = ((snap.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                    ToraSettingRow(
                        title = fmt.format(Date(snap.createdAtEpochMs)),
                        summary = "송장 ${snap.shipmentCount}건 · ${kb}KB",
                        showChevron = true,
                        onClick = {
                            showSnapshotsDialog = false
                            pendingRestoreSnapshot = snap
                        }
                    )
                }
            }
        }
        ToraButton(
            text = "닫기",
            onClick = { showSnapshotsDialog = false },
            variant = ToraButtonVariant.Primary,
            modifier = Modifier.fillMaxWidth()
        )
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

    ToraDialog(
        show = showLicenseDialog,
        title = "오픈소스 라이선스",
        onDismissRequest = { showLicenseDialog = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LicenseBlock(
                name = "Solar Icons (Bold Duotone)",
                license = "CC BY 4.0",
                detail = "Copyright © 480 Design\nhttps://github.com/480-Design/Solar-Icon-Set\nCreative Commons Attribution 4.0 International (CC BY 4.0)에 따라 표기하며, 듀오톤 레이어 색상을 토라박스 브랜드 팔레트로 적용했습니다."
            )
            ToraDivider()
            LicenseBlock(
                name = "Wanted Sans",
                license = "SIL OFL 1.1",
                detail = "Copyright © Wanted Lab, Inc.\nhttps://github.com/wanteddev/wanted-sans\nSIL Open Font License 1.1에 따라 번들 탑재되었습니다."
            )
            ToraDivider()
            LicenseBlock(
                name = "Jetpack Compose · AndroidX · Kotlin",
                license = "Apache 2.0",
                detail = "Copyright © Google LLC / JetBrains s.r.o.\nApache License 2.0에 따라 사용합니다."
            )
        }
        ToraButton(
            text = "닫기",
            onClick = { showLicenseDialog = false },
            variant = ToraButtonVariant.Primary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LicenseBlock(name: String, license: String, detail: String) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BasicText(
                text = name,
                style = typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f)
            )
            BasicText(
                text = license,
                style = typo.caption.copy(color = colors.brandPrimary, fontWeight = FontWeight.SemiBold)
            )
        }
        BasicText(
            text = detail,
            style = typo.caption.copy(color = colors.textSecondary)
        )
    }
}
