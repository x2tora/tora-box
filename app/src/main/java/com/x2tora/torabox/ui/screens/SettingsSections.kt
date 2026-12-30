package com.x2tora.torabox.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.BuildConfig
import com.x2tora.torabox.domain.NotificationMessageParser
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.SwipeActionOption
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.notification.LiveUpdateNotificationManager
import com.x2tora.torabox.notification.NotificationHelper
import com.x2tora.torabox.notification.ToraBoxNotificationListenerService
import com.x2tora.torabox.ui.components.AppUpdateUiState
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisIconTile
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.inputs.IrisSwitch
import dev.irisui.popups.IrisMenuItem
import dev.irisui.popups.IrisPopupMenuBox

@Composable
internal fun ThemeSettingsSection(
    state: ToraBoxDataState,
    themeMenuOpen: Boolean,
    onThemeMenuOpenChange: (Boolean) -> Unit,
    onUpdateTheme: (ThemeOption) -> Unit,
    onUpdateAmoledBlack: (Boolean) -> Unit,
    onUpdateWideDualLayout: (Boolean) -> Unit,
    headerPad: Dp,
    sidePad: Dp,
    onNotify: (String) -> Unit
) {
    val tiles = ToraIrisTheme.colors.tiles
    IrisSectionHeader(
        "화면 · 테마 설정",
        topPadding = 12.dp,
        modifier = Modifier.paddingSettingsHorizontal(headerPad)
    )
    IrisGroupedList(
        dividerStart = 68.dp,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
    ) {
        item {
            val options = ThemeOption.entries
            IrisPopupMenuBox(
                expanded = themeMenuOpen,
                onDismissRequest = { onThemeMenuOpenChange(false) },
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
                    onClick = { onThemeMenuOpenChange(true) }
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

@Composable
internal fun TrackingSettingsSection(
    context: Context,
    state: ToraBoxDataState,
    intervalMenuOpen: Boolean,
    onIntervalMenuOpenChange: (Boolean) -> Unit,
    archiveMenuOpen: Boolean,
    onArchiveMenuOpenChange: (Boolean) -> Unit,
    onUpdateAutoRefreshOnLaunch: (Boolean) -> Unit,
    onUpdateAutoDetectClipboard: (Boolean) -> Unit,
    onUpdateBackgroundSync: (Boolean, Int) -> Unit,
    onRequestNotificationPermission: (String) -> Unit,
    onUpdateAutoArchiveDays: (Int) -> Unit,
    onOpenSweetTrackerDialog: () -> Unit,
    onOpenEndpointDialog: () -> Unit,
    onOpenCarrierDirectory: () -> Unit,
    onLoadSampleShipments: () -> Unit,
    headerPad: Dp,
    sidePad: Dp,
    onNotify: (String) -> Unit
) {
    val tiles = ToraIrisTheme.colors.tiles
    IrisSectionHeader("배송 조회 · 확장 API", modifier = Modifier.paddingSettingsHorizontal(headerPad))
    IrisGroupedList(
        dividerStart = 68.dp,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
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
                    onRequestNotificationPermission(Manifest.permission.POST_NOTIFICATIONS)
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
                    onDismissRequest = { onIntervalMenuOpenChange(false) },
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
                        onClick = { onIntervalMenuOpenChange(true) }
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
                onDismissRequest = { onArchiveMenuOpenChange(false) },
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
                    onClick = { onArchiveMenuOpenChange(true) }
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
                onClick = onOpenSweetTrackerDialog
            )
        }
        item {
            IrisListItem(
                headline = "Delivery Tracker 엔드포인트",
                supporting = state.settings.customTrackerEndpoint,
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Globe.vector, tiles.blue) },
                showChevron = true,
                onClick = onOpenEndpointDialog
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

@Composable
internal fun NotificationSettingsSection(
    context: Context,
    state: ToraBoxDataState,
    listenerGranted: Boolean,
    canPostPromoted: Boolean,
    onUpdateAutoCaptureNotifications: (Boolean) -> Unit,
    onUpdateAutoCaptureRegisterImmediately: (Boolean) -> Unit,
    onOpenCaptureAppsDialog: () -> Unit,
    onOpenNotifyPhasesDialog: () -> Unit,
    onUpdateQuietHours: (Boolean, Int, Int) -> Unit,
    onOpenQuietHoursDialog: () -> Unit,
    onUpdateNotifyAnomalies: (Boolean) -> Unit,
    onUpdateLiveUpdatesEnabled: (Boolean) -> Unit,
    onRequestLiveUpdatePermission: (String) -> Unit,
    headerPad: Dp,
    sidePad: Dp,
    onNotify: (String) -> Unit
) {
    val statusColors = ToraStatusTheme.colors
    val tiles = ToraIrisTheme.colors.tiles
    IrisSectionHeader("알림 자동 수집 · 스마트 알림", modifier = Modifier.paddingSettingsHorizontal(headerPad))
    IrisGroupedList(
        dividerStart = 68.dp,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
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
                    onClick = onOpenCaptureAppsDialog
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
                onClick = onOpenNotifyPhasesDialog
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
                    onClick = onOpenQuietHoursDialog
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
                        onRequestLiveUpdatePermission(Manifest.permission.POST_NOTIFICATIONS)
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

@Composable
internal fun SecurityConvenienceSection(
    state: ToraBoxDataState,
    biometricAvailable: Boolean,
    swipeRightMenuOpen: Boolean,
    onSwipeRightMenuOpenChange: (Boolean) -> Unit,
    swipeLeftMenuOpen: Boolean,
    onSwipeLeftMenuOpenChange: (Boolean) -> Unit,
    onOpenPcccDialog: () -> Unit,
    onUpdateBiometricLock: (Boolean) -> Unit,
    onOpenDoorLockDialog: () -> Unit,
    onUpdateSwipeActions: (SwipeActionOption, SwipeActionOption) -> Unit,
    headerPad: Dp,
    sidePad: Dp,
    onNotify: (String) -> Unit
) {
    val statusColors = ToraStatusTheme.colors
    val tiles = ToraIrisTheme.colors.tiles
    IrisSectionHeader("보안 · 해외직구 · 편의 동작", modifier = Modifier.paddingSettingsHorizontal(headerPad))
    IrisGroupedList(
        dividerStart = 68.dp,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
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
                onClick = onOpenPcccDialog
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
                onClick = onOpenDoorLockDialog
            )
        }
        item {
            val swipeOpts = SwipeActionOption.entries
            IrisPopupMenuBox(
                expanded = swipeRightMenuOpen,
                onDismissRequest = { onSwipeRightMenuOpenChange(false) },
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
                    onClick = { onSwipeRightMenuOpenChange(true) }
                )
            }
        }
        item {
            val swipeOpts = SwipeActionOption.entries
            IrisPopupMenuBox(
                expanded = swipeLeftMenuOpen,
                onDismissRequest = { onSwipeLeftMenuOpenChange(false) },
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
                    onClick = { onSwipeLeftMenuOpenChange(true) }
                )
            }
        }
    }
}

@Composable
internal fun BackupDataSection(
    state: ToraBoxDataState,
    onUpdateAutoLocalBackup: (Boolean) -> Unit,
    onOpenSnapshotsDialog: () -> Unit,
    onExportBackupFile: () -> Unit,
    onImportBackupFile: () -> Unit,
    onOpenPasteRestoreDialog: () -> Unit,
    onOpenResetConfirm: () -> Unit,
    headerPad: Dp,
    sidePad: Dp
) {
    val statusColors = ToraStatusTheme.colors
    val tiles = ToraIrisTheme.colors.tiles
    IrisSectionHeader("백업 및 데이터", modifier = Modifier.paddingSettingsHorizontal(headerPad))
    IrisGroupedList(
        dividerStart = 68.dp,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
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
                onClick = onOpenSnapshotsDialog
            )
        }
        item {
            IrisListItem(
                headline = "JSON 백업 내보내기",
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Backup.vector, tiles.emerald) },
                showChevron = true,
                onClick = onExportBackupFile
            )
        }
        item {
            IrisListItem(
                headline = "JSON 백업 가져오기",
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Import.vector, tiles.cyan) },
                showChevron = true,
                onClick = onImportBackupFile
            )
        }
        item {
            IrisListItem(
                headline = "클립보드 백업 · 복원",
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Copy.vector, tiles.neutral) },
                showChevron = true,
                onClick = onOpenPasteRestoreDialog
            )
        }
        item {
            IrisListItem(
                headline = "모든 배송 데이터 초기화",
                supporting = "테마·기본 설정은 유지됩니다",
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Reset.vector, statusColors.error) },
                showChevron = true,
                onClick = onOpenResetConfirm
            )
        }
    }
}

@Composable
internal fun AppInfoSection(
    updateUiState: AppUpdateUiState,
    onCheckForUpdate: () -> Unit,
    onOpenLicenseDialog: () -> Unit,
    headerPad: Dp,
    sidePad: Dp
) {
    val tiles = ToraIrisTheme.colors.tiles
    IrisSectionHeader("앱 정보 및 라이선스", modifier = Modifier.paddingSettingsHorizontal(headerPad))
    IrisGroupedList(
        dividerStart = 68.dp,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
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
                onClick = onOpenLicenseDialog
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

private fun Modifier.paddingSettingsHorizontal(pad: Dp): Modifier =
    padding(horizontal = pad)
