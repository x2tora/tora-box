package com.x2tora.torabox.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.notification.LiveUpdateNotificationManager
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisListIcon
import dev.irisui.content.IrisListItem
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.inputs.IrisUnderlineTextField
import dev.irisui.popups.IrisBottomSheet
import dev.irisui.popups.IrisDialog
import dev.irisui.popups.IrisInputDialog

internal data class RelatedWaybillLink(
    val label: String,
    val waybill: String,
    val carrierHintId: String?,
    val relationTag: String,
    val existing: ShipmentRecord?
)

@Composable
internal fun ShipmentDetailMoreSheet(
    visible: Boolean,
    shipment: ShipmentRecord,
    carrier: CarrierInfo?,
    doorLockHint: String,
    onDismiss: () -> Unit,
    onToggleLiveUpdate: () -> Unit,
    onOpenEditDialog: () -> Unit,
    onShareImage: () -> Unit,
    onOpenQrDialog: () -> Unit,
    onLaunchPhotoPicker: () -> Unit,
    onRequestDelete: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography

    IrisBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = "배송 관리",
                style = typo.titleLarge,
                color = colors.content,
                modifier = Modifier.padding(horizontal = ToraIrisTheme.spacing.xxs)
            )
            IrisGroupedList(
                dividerStart = 56.dp,
                color = colors.surfaceElevated
            ) {
                if (LiveUpdateNotificationManager.isSupported() &&
                    !shipment.isArchived &&
                    shipment.currentPhase != StandardDeliveryPhase.DELIVERED
                ) {
                    item {
                        IrisListItem(
                            headline = if (shipment.isLiveUpdatePinned) "실시간 알림 고정 해제" else "실시간 알림 (Live Update) 고정",
                            supporting = "상태바 칩과 잠금화면 진행바로 실시간 추적",
                            leading = { IrisListIcon(SolarBoldDuotoneIcons.DeliveryTruck.vector, colors.accent) },
                            onClick = {
                                onDismiss()
                                onToggleLiveUpdate()
                                onNotify(
                                    if (shipment.isLiveUpdatePinned) "실시간 알림 고정을 해제했습니다"
                                    else "상태바·잠금화면 Live Update로 고정했습니다"
                                )
                            }
                        )
                    }
                }
                item {
                    IrisListItem(
                        headline = "이름 · 물품명 · 메모 편집",
                        supporting = "별칭이나 보낸이 정보를 직접 수정합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Edit.vector, colors.accent) },
                        onClick = {
                            onDismiss()
                            onOpenEditDialog()
                        }
                    )
                }
                item {
                    IrisListItem(
                        headline = "이미지 카드로 공유",
                        supporting = "경로선 포함 요약 카드를 PNG 이미지로 공유합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Share.vector, statusColors.transit) },
                        onClick = {
                            onDismiss()
                            onShareImage()
                        }
                    )
                }
                item {
                    IrisListItem(
                        headline = "QR 코드 공유",
                        supporting = "다른 기기의 토라박스 스캐너로 바로 등록합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.QrCode.vector, colors.content) },
                        onClick = {
                            onDismiss()
                            onOpenQrDialog()
                        }
                    )
                }
                item {
                    IrisListItem(
                        headline = "부재 메시지 복사",
                        supporting = if (doorLockHint.isNotBlank()) "출입 안내 포함 문구를 복사합니다" else "문 앞 배송 요청 문구를 복사합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Copy.vector, statusColors.delivered) },
                        onClick = {
                            onDismiss()
                            val msg = buildString {
                                append("안녕하세요, 택배 기사님. 부재 중이니 문 앞에 안전하게 놓아주세요. 감사합니다.")
                                if (doorLockHint.isNotBlank()) {
                                    append(" (출입 안내: ").append(doorLockHint).append(")")
                                }
                            }
                            clipboardManager.setText(AnnotatedString(msg))
                            onNotify("부재 요청 문구를 복사했습니다")
                        }
                    )
                }
                item {
                    IrisListItem(
                        headline = if (shipment.photoUris.isEmpty()) "수령 · 영수증 사진 첨부" else "사진 추가 첨부 (현재 ${shipment.photoUris.size}장)",
                        supporting = "기기 내부 사진 URI를 안전하게 연결합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Photos.vector, statusColors.outForDelivery) },
                        onClick = {
                            onDismiss()
                            onLaunchPhotoPicker()
                        }
                    )
                }
                if (carrier != null) {
                    item {
                        IrisListItem(
                            headline = "택배사 공식 웹 조회 열기",
                            supporting = carrier.nameKo,
                            leading = { IrisListIcon(SolarBoldDuotoneIcons.Globe.vector, colors.accent) },
                            showChevron = true,
                            onClick = {
                                onDismiss()
                                val url = KoreanCarrierCatalog.buildTrackingUrl(carrier, shipment.waybillNumber)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure {
                                    onNotify("브라우저를 열 수 없습니다")
                                }
                            }
                        )
                    }
                }
                item {
                    IrisListItem(
                        headline = "송장 삭제",
                        supporting = "배송 기록과 추적 이력을 완전히 삭제합니다",
                        leading = { IrisListIcon(SolarBoldDuotoneIcons.Delete.vector, statusColors.error) },
                        onClick = {
                            onDismiss()
                            onRequestDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun ShipmentCustomTagDialog(
    visible: Boolean,
    initialTag: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var draft by remember(visible, initialTag) { mutableStateOf(initialTag) }
    IrisInputDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "사용자 정의 태그",
        message = "비워두고 적용하면 태그가 해제됩니다",
        value = draft,
        onValueChange = { draft = it },
        placeholder = "예: 회사, 선물, 중고거래",
        confirmText = "적용",
        dismissText = "취소",
        maxLength = 16,
        allowEmpty = true,
        onConfirm = { raw ->
            onConfirm(raw.trim().removePrefix("#").trim())
        }
    )
}

@Composable
internal fun ShipmentEditDialog(
    visible: Boolean,
    shipment: ShipmentRecord,
    onDismiss: () -> Unit,
    onSave: (updated: ShipmentRecord, carrierOrWaybillChanged: Boolean) -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography

    var carrierId by remember(visible, shipment.id) { mutableStateOf(shipment.carrierId) }
    var waybillText by remember(visible, shipment.id) { mutableStateOf(shipment.waybillNumber) }
    var aliasText by remember(visible, shipment.id) { mutableStateOf(shipment.customTitle) }
    var itemText by remember(visible, shipment.id) { mutableStateOf(shipment.itemName) }
    var senderText by remember(visible, shipment.id) { mutableStateOf(shipment.senderName) }
    var memoText by remember(visible, shipment.id) { mutableStateOf(shipment.memo) }
    var showCarrierPicker by remember(visible, shipment.id) { mutableStateOf(false) }

    val normalizedWaybill = remember(waybillText) { WaybillDetector.normalizeWaybill(waybillText) }
    val isWaybillValid = normalizedWaybill.length >= 6 && normalizedWaybill.any(Char::isDigit)
    val selectedCarrier = remember(carrierId) { KoreanCarrierCatalog.findById(carrierId) }
    val originalNormalizedWaybill = remember(shipment.waybillNumber) {
        WaybillDetector.normalizeWaybill(shipment.waybillNumber)
    }
    val pendingStatusLabel = stringResource(R.string.detail_edit_status_pending)

    IrisDialog(
        visible = visible && !showCarrierPicker,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.detail_edit_title),
        confirmText = stringResource(R.string.action_save),
        dismissText = stringResource(R.string.action_cancel),
        confirmEnabled = isWaybillValid,
        onConfirm = {
            if (!isWaybillValid) return@IrisDialog
            val carrierChanged = carrierId != shipment.carrierId
            val waybillChanged = normalizedWaybill != originalNormalizedWaybill
            val needsRetrack = carrierChanged || waybillChanged
            val updated = if (needsRetrack) {
                shipment.copy(
                    carrierId = carrierId,
                    waybillNumber = normalizedWaybill,
                    customTitle = aliasText.trim(),
                    itemName = itemText.trim(),
                    senderName = senderText.trim(),
                    memo = memoText.trim(),
                    iconKey = if (carrierChanged) (selectedCarrier?.iconKey ?: shipment.iconKey) else shipment.iconKey,
                    colorHex = if (carrierChanged) (selectedCarrier?.accentColorHex ?: shipment.colorHex) else shipment.colorHex,
                    currentStatusLabel = pendingStatusLabel,
                    currentPhase = StandardDeliveryPhase.PREPARING,
                    currentCarrierStageIndex = 0,
                    events = emptyList(),
                    anomalyType = null,
                    estimatedDeliveryLabel = "",
                    lastSyncError = ""
                )
            } else {
                shipment.copy(
                    customTitle = aliasText.trim(),
                    itemName = itemText.trim(),
                    senderName = senderText.trim(),
                    memo = memoText.trim()
                )
            }
            onSave(updated, needsRetrack)
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrisListItem(
                    headline = stringResource(R.string.detail_edit_carrier),
                    supporting = selectedCarrier?.nameKo ?: carrierId,
                    showChevron = true,
                    onClick = { showCarrierPicker = true }
                )
                IrisUnderlineTextField(
                    value = waybillText,
                    onValueChange = { waybillText = it },
                    placeholder = stringResource(R.string.detail_edit_waybill_hint)
                )
                if (!isWaybillValid) {
                    IrisText(
                        text = stringResource(R.string.detail_edit_waybill_error),
                        style = typo.caption,
                        color = statusColors.error
                    )
                }
                IrisUnderlineTextField(
                    value = aliasText,
                    onValueChange = { aliasText = it },
                    placeholder = "사용자 별칭 (비워두면 물품명 사용)"
                )
                IrisUnderlineTextField(
                    value = itemText,
                    onValueChange = { itemText = it },
                    placeholder = "물품명"
                )
                IrisUnderlineTextField(
                    value = senderText,
                    onValueChange = { senderText = it },
                    placeholder = "보낸이"
                )
                IrisUnderlineTextField(
                    value = memoText,
                    onValueChange = { memoText = it },
                    placeholder = "메모",
                    singleLine = false
                )
                if (carrierId != shipment.carrierId || normalizedWaybill != originalNormalizedWaybill) {
                    IrisText(
                        text = stringResource(R.string.detail_edit_retracking),
                        style = typo.caption,
                        color = colors.accentText
                    )
                }
            }
        }
    )

    if (visible && showCarrierPicker) {
        CarrierPickerSheet(
            selectedCarrierId = carrierId,
            onDismiss = { showCarrierPicker = false },
            onSelect = { picked ->
                carrierId = picked.id
                showCarrierPicker = false
            }
        )
    }
}
