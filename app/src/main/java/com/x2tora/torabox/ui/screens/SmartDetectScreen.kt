package com.x2tora.torabox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.ExtractedWaybillNotice
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraCompactRouteTrack
import com.x2tora.torabox.ui.designsystem.ToraDivider
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraTextField
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.toraElasticOverscroll
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraBoxMotion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartDetectScreen(
    isProbing: Boolean,
    topInset: Dp = 0.dp,
    bottomBarExtraPadding: Dp = 0.dp,
    onProbeAndAdd: (waybill: String, carrierId: String?, itemHint: String, senderHint: String) -> Unit,
    onNotify: (String) -> Unit,
    onBatchProbeAndAdd: (List<ExtractedWaybillNotice>) -> Unit = {}
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    var rawText by remember { mutableStateOf("") }

    val multiNotices = remember(rawText) { WaybillDetector.parseMultipleWaybills(rawText) }
    var deselectedWaybills by remember(multiNotices) { mutableStateOf<Set<String>>(emptySet()) }
    val extracted = remember(rawText) { WaybillDetector.parseNotificationText(rawText) }
    val recommendations = remember(extracted.waybillNumber, extracted.carrierHintId) {
        if (extracted.waybillNumber.length >= 6) {
            WaybillDetector.recommendCarriers(extracted.waybillNumber, extracted.carrierHintId)
        } else emptyList()
    }
    val hintCarrier = remember(extracted.carrierHintId) {
        extracted.carrierHintId?.let { KoreanCarrierCatalog.findById(it) }
    }

    val wideDualEnabled = LocalWideDualLayoutEnabled.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPad = maxOf(bottomBarExtraPadding + 20.dp, 32.dp + navBottomInset)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDualColumn = wideDualEnabled && maxWidth >= 600.dp
        val singleSidePad = ((maxWidth - 600.dp) / 2f).coerceAtLeast(16.dp)

        val inputContent: LazyListScope.() -> Unit = {
            item(key = "analyzer_input") {
                ToraCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                BasicText(
                                    text = "송장번호 · 알림톡 스마트 분석",
                                    style = typo.titleSmall.copy(color = colors.textPrimary)
                                )
                                BasicText(
                                    text = "문자·카톡 배송 안내를 통째로 붙여넣으면 번호·택배사·물품명을 추출합니다",
                                    style = typo.caption.copy(color = colors.textSecondary)
                                )
                            }
                            ToraBadge(
                                text = "붙여넣기",
                                backgroundColor = colors.brandSoft,
                                contentColor = colors.brandPrimary,
                                leadingIcon = SolarBoldDuotoneIcons.Paste,
                                onClick = {
                                    val clip = clipboardManager.getText()?.text.orEmpty()
                                    if (clip.isBlank()) onNotify("클립보드가 비어 있습니다")
                                    else rawText = clip
                                }
                            )
                        }

                        ToraTextField(
                            value = rawText,
                            onValueChange = { rawText = it },
                            placeholder = "송장번호 또는 배송 안내 메시지 입력",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 8,
                            trailingIcon = {
                                if (rawText.isNotEmpty()) {
                                    ToraIconButton(onClick = { rawText = "" }, size = 32.dp) {
                                        ToraMonoIcon(
                                            icon = SolarBoldDuotoneIcons.Clear,
                                            contentDescription = "지우기",
                                            tint = colors.textMuted,
                                            size = 18.dp
                                        )
                                    }
                                }
                            }
                        )

                        AnimatedVisibility(
                            visible = multiNotices.size == 1 && extracted.waybillNumber.isNotBlank(),
                            enter = ToraBoxMotion.expandEnter(),
                            exit = ToraBoxMotion.shrinkExit()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ToraDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        text = "추출된 송장번호",
                                        style = typo.labelMedium.copy(color = colors.textSecondary)
                                    )
                                    BasicText(
                                        text = extracted.waybillNumber,
                                        style = typo.bodyLarge.copy(
                                            color = colors.brandPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                                if (hintCarrier != null) {
                                    InfoLine("감지된 택배사 키워드", hintCarrier.nameKo)
                                }
                                if (extracted.itemNameHint.isNotBlank()) {
                                    InfoLine("메시지 내 상품명", extracted.itemNameHint)
                                }
                                if (extracted.senderNameHint.isNotBlank()) {
                                    InfoLine("메시지 내 보낸이", extracted.senderNameHint)
                                }
                                ToraButton(
                                    text = if (isProbing) "후보 택배사 동시 탐색 중..." else "후보 택배사 동시 탐색 및 등록",
                                    enabled = !isProbing,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onProbeAndAdd(
                                            extracted.waybillNumber,
                                            null,
                                            extracted.itemNameHint,
                                            extracted.senderNameHint
                                        )
                                    },
                                    variant = ToraButtonVariant.Primary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        val recommendationsContent: LazyListScope.() -> Unit = {
            if (multiNotices.size >= 2) {
                item(key = "batch_register_card") {
                    val selectedItems = multiNotices.filter { it.waybillNumber !in deselectedWaybills }
                    val allSelected = selectedItems.size == multiNotices.size
                    ToraCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(
                                    text = "복수 송장 일괄 등록 (${multiNotices.size}건 감지)",
                                    style = typo.titleSmall.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                ToraBadge(
                                    text = if (allSelected) "전체 해제" else "전체 선택",
                                    backgroundColor = colors.surfaceMuted,
                                    contentColor = colors.textSecondary,
                                    onClick = {
                                        deselectedWaybills = if (allSelected) {
                                            multiNotices.map { it.waybillNumber }.toSet()
                                        } else emptySet()
                                    }
                                )
                            }

                            multiNotices.forEachIndexed { idx, notice ->
                                val isChecked = notice.waybillNumber !in deselectedWaybills
                                val topRec = remember(notice.waybillNumber, notice.carrierHintId) {
                                    WaybillDetector.recommendCarriers(notice.waybillNumber, notice.carrierHintId).firstOrNull()
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(ToraShapes.control)
                                        .background(if (isChecked) colors.brandSoft.copy(alpha = 0.45f) else colors.surfaceMuted.copy(alpha = 0.4f))
                                        .clickable {
                                            deselectedWaybills = if (isChecked) {
                                                deselectedWaybills + notice.waybillNumber
                                            } else {
                                                deselectedWaybills - notice.waybillNumber
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (isChecked) colors.brandPrimary else Color.Transparent)
                                            .border(
                                                width = 1.5.dp,
                                                color = if (isChecked) colors.brandPrimary else colors.textMuted.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isChecked) {
                                            ToraMonoIcon(
                                                icon = SolarBoldDuotoneIcons.Check,
                                                contentDescription = "선택됨",
                                                tint = colors.brandOnPrimary,
                                                size = 13.dp
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        BasicText(
                                            text = notice.waybillNumber,
                                            style = typo.bodyMedium.copy(
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                        val hintLine = listOf(notice.itemNameHint, notice.senderNameHint)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · ")
                                        if (hintLine.isNotBlank()) {
                                            BasicText(
                                                text = hintLine,
                                                style = typo.caption.copy(color = colors.textSecondary)
                                            )
                                        }
                                    }
                                    if (topRec != null) {
                                        ToraBadge(
                                            text = "${topRec.carrier.shortName} ${topRec.confidencePercent}%",
                                            backgroundColor = colors.brandSoft,
                                            contentColor = colors.brandTextOnSoft
                                        )
                                    }
                                }
                                if (idx < multiNotices.lastIndex) {
                                    ToraDivider()
                                }
                            }

                            ToraButton(
                                text = if (isProbing) "일괄 조회 및 등록 중..." else "선택한 ${selectedItems.size}건 일괄 조회 및 등록",
                                enabled = !isProbing && selectedItems.isNotEmpty(),
                                onClick = {
                                    focusManager.clearFocus()
                                    onBatchProbeAndAdd(selectedItems)
                                },
                                variant = ToraButtonVariant.Primary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else if (recommendations.isNotEmpty()) {
                item(key = "rec_header") {
                    ToraSectionHeader(title = "자릿수 · 체크섬 · 대역 기반 추천 (${recommendations.size}개 후보)")
                }

                items(recommendations, key = { it.carrier.id }) { rec ->
                    val carrier = rec.carrier
                    ToraCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            focusManager.clearFocus()
                            onProbeAndAdd(
                                extracted.waybillNumber,
                                carrier.id,
                                extracted.itemNameHint,
                                extracted.senderNameHint
                            )
                        },
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(ToraShapes.control)
                                        .background(colors.brandSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ToraDuotoneIcon(
                                        icon = ToraBoxIconCatalog.resolveIcon(carrier.iconKey),
                                        contentDescription = carrier.nameKo,
                                        size = 24.dp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = carrier.nameKo,
                                        style = typo.bodyLarge.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    BasicText(
                                        text = carrier.waybillPatternHint,
                                        style = typo.caption.copy(color = colors.textSecondary)
                                    )
                                }
                                ToraBadge(
                                    text = "일치도 ${rec.confidencePercent}%",
                                    backgroundColor = colors.brandSoft,
                                    contentColor = colors.brandPrimary
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rec.reasonBadges.forEach { reason ->
                                    ToraBadge(
                                        text = reason,
                                        backgroundColor = colors.surfaceMuted,
                                        contentColor = colors.textSecondary
                                    )
                                }
                                if (carrier.supportsDirectItemName) {
                                    ToraBadge(
                                        text = "물품명 추출 지원",
                                        backgroundColor = colors.statusDelivered.copy(alpha = 0.12f),
                                        contentColor = colors.statusDelivered
                                    )
                                }
                                if (carrier.supportsDirectSender) {
                                    ToraBadge(
                                        text = "보낸이 추출 지원",
                                        backgroundColor = colors.statusTransit.copy(alpha = 0.12f),
                                        contentColor = colors.statusTransit
                                    )
                                }
                            }

                            if (carrier.stagePipeline.isNotEmpty()) {
                                ToraCompactRouteTrack(
                                    currentStep = 1,
                                    totalSteps = carrier.stagePipeline.size,
                                    stageName = carrier.stagePipeline.first().stageName,
                                    timestamp = "",
                                    accentColor = colors.brandPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "rec_empty") {
                    EmptyDataBanner(
                        icon = ToraCustomIcons.SmsParseBubble,
                        title = "분석할 송장번호를 입력해 보세요",
                        subtitle = "12자리(CJ·롯데·한진 체크섬), 13자리(우체국·대신·경동·UPU), 11자리(로젠), 14자리(쿠팡), 직구 송장(LP/1Z)을 자동 분석합니다"
                    )
                }
            }
        }

        if (isDualColumn) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(top = topInset + 12.dp, bottom = bottomPad),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = inputContent
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(top = topInset + 12.dp, bottom = bottomPad),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = recommendationsContent
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .toraElasticOverscroll(allowTopBounce = true, allowBottomBounce = true),
                contentPadding = PaddingValues(
                    start = singleSidePad,
                    end = singleSidePad,
                    top = topInset + 12.dp,
                    bottom = bottomPad
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                inputContent()
                recommendationsContent()
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        BasicText(
            text = label,
            style = typo.labelMedium.copy(color = colors.textSecondary)
        )
        BasicText(
            text = value,
            style = typo.labelMedium.copy(
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}
