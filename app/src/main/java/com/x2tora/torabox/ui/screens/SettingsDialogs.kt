package com.x2tora.torabox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.data.LocalBackupSnapshot
import com.x2tora.torabox.domain.NotificationMessageParser
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.ui.components.ConfirmActionDialog
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSubtleHairline
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisListItem
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.inputs.IrisNumberPicker
import dev.irisui.inputs.IrisSwitch
import dev.irisui.inputs.IrisUnderlineTextField
import dev.irisui.popups.IrisDialog
import dev.irisui.popups.IrisDialogContainer
import dev.irisui.popups.IrisInputDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SweetTrackerKeyDialog(
    visible: Boolean,
    initialKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var keyText by remember(visible, initialKey) { mutableStateOf(initialKey) }
    IrisInputDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "스마트택배 API 키 설정",
        message = "중소 화물·B2B 택배사까지 모두 API로 조회하려면 키를 입력해 주세요 (비워두면 직접 조회만 사용)",
        value = keyText,
        onValueChange = { keyText = it },
        placeholder = "t_key 입력",
        confirmText = "저장",
        dismissText = "취소",
        allowEmpty = true,
        onConfirm = onSave
    )
}

@Composable
internal fun EndpointConfigDialog(
    visible: Boolean,
    initialEndpoint: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var epText by remember(visible, initialEndpoint) { mutableStateOf(initialEndpoint) }
    IrisDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "Delivery Tracker 엔드포인트",
        message = "직접 조회가 실패할 때 사용할 보조 REST API 주소를 설정합니다",
        confirmText = "저장",
        dismissText = "취소",
        onConfirm = { onSave(epText) },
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
}

@Composable
internal fun PasteRestoreDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onCopyExportJson: () -> Unit,
    onRequestPreview: (String) -> Unit
) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val haptics = rememberToraHaptics()
    var pasteJson by remember(visible) { mutableStateOf("") }

    IrisDialogContainer(
        visible = visible,
        onDismissRequest = onDismiss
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
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            IrisSecondaryButton(
                text = "현재 데이터 JSON 복사",
                onClick = {
                    haptics.perform(ToraHapticKind.Confirm)
                    onCopyExportJson()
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
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                IrisPrimaryButton(
                    text = "복원 실행",
                    onClick = { onRequestPreview(pasteJson) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun PcccConfigDialog(
    visible: Boolean,
    initialCode: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit
) {
    val statusColors = ToraStatusTheme.colors
    var pcccInput by remember(visible, initialCode) { mutableStateOf(initialCode) }
    IrisDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "개인통관고유부호 (PCCC)",
        message = "Android Keystore(AES-GCM)로 기기 내부에만 암호화 보관되며 JSON 백업에는 기본 포함되지 않습니다",
        confirmText = "저장",
        dismissText = "취소",
        onConfirm = { onSave(pcccInput) },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IrisUnderlineTextField(
                    value = pcccInput,
                    onValueChange = { pcccInput = it.uppercase() },
                    placeholder = "예: P123456789012"
                )
                if (initialCode.isNotBlank()) {
                    IrisSecondaryButton(
                        text = "저장된 부호 삭제",
                        onClick = onDelete,
                        contentColor = statusColors.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    )
}

@Composable
internal fun DoorLockHintDialog(
    visible: Boolean,
    initialHint: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var doorLockInput by remember(visible, initialHint) { mutableStateOf(initialHint) }
    IrisInputDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "공동현관 · 부재 안내 문구",
        message = "상세 화면에서 '부재 메시지 복사'를 누르면 기사님 안내 문구에 자동으로 포함됩니다",
        value = doorLockInput,
        onValueChange = { doorLockInput = it },
        placeholder = "예: 공동현관 #1234* / 경비실 앞",
        confirmText = "저장",
        dismissText = "취소",
        allowEmpty = true,
        onConfirm = onSave
    )
}

@Composable
internal fun CaptureAppsDialog(
    visible: Boolean,
    allowedPackages: Set<String>,
    onTogglePackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography

    IrisDialogContainer(
        visible = visible,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "자동 수집 대상 앱 선택",
                style = typo.titleLarge,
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
                                        checked = pkg in allowedPackages,
                                        onCheckedChange = { onTogglePackage(pkg) }
                                    )
                                },
                                onClick = { onTogglePackage(pkg) }
                            )
                        }
                    }
                }
            }
            IrisPrimaryButton(
                text = "완료",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun NotifyPhasesDialog(
    visible: Boolean,
    selectedPhases: Set<StandardDeliveryPhase>,
    onTogglePhase: (StandardDeliveryPhase) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography

    IrisDialogContainer(
        visible = visible,
        onDismissRequest = onDismiss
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
                style = typo.titleLarge,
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
                                        checked = phase in selectedPhases,
                                        onCheckedChange = { onTogglePhase(phase) }
                                    )
                                },
                                onClick = { onTogglePhase(phase) }
                            )
                        }
                    }
                }
            }
            IrisPrimaryButton(
                text = "완료",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun QuietHoursDialog(
    visible: Boolean,
    initialStartHour: Int,
    initialEndHour: Int,
    onDismiss: () -> Unit,
    onApply: (Int, Int) -> Unit
) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    var pickedStart by remember(visible, initialStartHour) { mutableIntStateOf(initialStartHour) }
    var pickedEnd by remember(visible, initialEndHour) { mutableIntStateOf(initialEndHour) }

    IrisDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "야간 방해금지 시간대",
        message = "설정한 시간 동안 배송 상태 및 이상 감지 알림을 보류합니다",
        confirmText = "적용",
        dismissText = "취소",
        onConfirm = { onApply(pickedStart, pickedEnd) },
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
                IrisText("~", style = typo.titleLarge, color = colors.contentSecondary)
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
}

@Composable
internal fun LocalSnapshotsDialog(
    visible: Boolean,
    snapshotsList: List<LocalBackupSnapshot>,
    onCreateSnapshot: () -> Unit,
    onSelectRestoreSnapshot: (LocalBackupSnapshot) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography

    IrisDialogContainer(
        visible = visible,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "로컬 자동 스냅샷 백업",
                style = typo.titleLarge,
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
                onClick = onCreateSnapshot,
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
                                    onClick = { onSelectRestoreSnapshot(snap) }
                                )
                            }
                        }
                    }
                }
            }
            IrisPrimaryButton(
                text = "닫기",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun RestoreSnapshotConfirmDialog(
    snapshot: LocalBackupSnapshot?,
    onDismiss: () -> Unit,
    onConfirmRestore: (LocalBackupSnapshot) -> Unit
) {
    if (snapshot == null) return
    val snapDate = remember(snapshot.createdAtEpochMs) {
        SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA).format(Date(snapshot.createdAtEpochMs))
    }
    ConfirmActionDialog(
        show = true,
        title = "로컬 스냅샷 복원",
        summary = "$snapDate 시점 스냅샷(송장 ${snapshot.shipmentCount}건)으로 복원할까요?\n암호화된 API 키와 개인통관고유부호는 유지됩니다.",
        confirmText = "시점 복원",
        isDestructive = true,
        onDismiss = onDismiss,
        onConfirm = { onConfirmRestore(snapshot) }
    )
}

@Composable
internal fun ImportBackupConfirmDialog(
    pendingImport: Pair<String, ToraBoxDataState>?,
    onDismiss: () -> Unit,
    onConfirmImport: (String) -> Unit
) {
    if (pendingImport == null) return
    val (rawJsonToRestore, preview) = pendingImport
    ConfirmActionDialog(
        show = true,
        title = "백업 데이터 복원 확인",
        summary = "현재 저장된 데이터가 아래 백업 내용으로 덮어씌워집니다.\n\n등록된 송장 ${preview.shipments.size}건\n\n복원을 계속할까요?",
        confirmText = "덮어쓰고 복원",
        isDestructive = true,
        onDismiss = onDismiss,
        onConfirm = { onConfirmImport(rawJsonToRestore) }
    )
}

@Composable
internal fun OpenSourceLicensesDialog(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography

    IrisDialogContainer(
        visible = visible,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "오픈소스 라이선스",
                style = typo.titleLarge,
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
                onClick = onDismiss,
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
