package com.x2tora.torabox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.ExtractedWaybillNotice
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.designsystem.ToraCompactRouteTrack
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.smoothHeaderScrollPx
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraSubtleHairline
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisCheckbox
import dev.irisui.inputs.IrisTextField
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartDetectScreen(
    isProbing: Boolean,
    onBack: () -> Unit = {},
    onProbeAndAdd: (waybill: String, carrierId: String?, itemHint: String, senderHint: String) -> Unit,
    onNotify: (String) -> Unit,
    onBatchProbeAndAdd: (List<ExtractedWaybillNotice>) -> Unit = {},
    embeddedInTab: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues? = null,
    header: (LazyListScope.() -> Unit)? = null
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val haptics = rememberToraHaptics()
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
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

    val body: @Composable (PaddingValues, (LazyListScope.() -> Unit)?) -> Unit = { padding, effectiveHeader ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDualColumn = wideDualEnabled && maxWidth >= 600.dp
            val singleSidePad = ((maxWidth - 600.dp) / 2f).coerceAtLeast(spacing.screenHorizontal)

            val inputContent: LazyListScope.() -> Unit = {
                item(key = "analyzer_input") {
                    ToraSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(spacing.md)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = spacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IrisText(
                                        text = "송장번호 · 알림톡 스마트 분석",
                                        style = typo.titleMedium,
                                        color = colors.content
                                    )
                                    IrisText(
                                        text = "문자·카톡 배송 안내를 붙여넣으면 번호·택배사·물품명을 추출합니다",
                                        style = typo.caption,
                                        color = colors.contentSecondary
                                    )
                                }
                                ToraStatusPill(
                                    text = "붙여넣기",
                                    backgroundColor = statusColors.accentSoft,
                                    contentColor = colors.accentText,
                                    onClick = {
                                        val clip = clipboardManager.getText()?.text.orEmpty()
                                        if (clip.isBlank()) onNotify("클립보드가 비어 있습니다")
                                        else rawText = clip
                                    }
                                )
                            }

                            IrisTextField(
                                value = rawText,
                                onValueChange = { rawText = it },
                                placeholder = "송장번호 또는 배송 안내 메시지 입력",
                                singleLine = false,
                                minLines = 3,
                                maxLines = 8,
                                trailing = if (rawText.isNotEmpty()) {
                                    {
                                        IrisIconButton(
                                            icon = SolarBoldDuotoneIcons.Close.vector,
                                            onClick = { rawText = "" },
                                            contentDescription = "지우기",
                                            style = IconButtonStyle.Plain,
                                            size = 28.dp,
                                            tint = colors.contentTertiary
                                        )
                                    }
                                } else null
                            )

                            AnimatedVisibility(
                                visible = multiNotices.size == 1 && extracted.waybillNumber.isNotBlank(),
                                enter = ToraBoxMotion.expandEnter(),
                                exit = ToraBoxMotion.shrinkExit()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                    ToraSubtleHairline()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IrisText(
                                            text = "추출된 송장번호",
                                            style = typo.bodySmall,
                                            color = colors.contentSecondary
                                        )
                                        IrisText(
                                            text = extracted.waybillNumber,
                                            style = typo.numericTitle,
                                            color = colors.accentText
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
                                    IrisPrimaryButton(
                                        text = if (isProbing) "후보 택배사 동시 탐색 중..." else "후보 택배사 동시 탐색 및 등록",
                                        enabled = !isProbing,
                                        onClick = {
                                            focusManager.clearFocus()
                                            haptics.perform(ToraHapticKind.Confirm)
                                            onProbeAndAdd(
                                                extracted.waybillNumber,
                                                null,
                                                extracted.itemNameHint,
                                                extracted.senderNameHint
                                            )
                                        },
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
                        ToraHeroCard(
                            accentColor = colors.accent,
                            shape = shapes.lg,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(spacing.md)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IrisText(
                                        text = "복수 송장 일괄 등록 (${multiNotices.size}건 감지)",
                                        style = typo.titleMedium,
                                        color = colors.content
                                    )
                                    ToraStatusPill(
                                        text = if (allSelected) "전체 해제" else "전체 선택",
                                        backgroundColor = colors.surfaceVariant,
                                        contentColor = colors.contentSecondary,
                                        onClick = {
                                            deselectedWaybills = if (allSelected) {
                                                multiNotices.map { it.waybillNumber }.toSet()
                                            } else emptySet()
                                        }
                                    )
                                }

                                multiNotices.forEach { notice ->
                                    val isChecked = notice.waybillNumber !in deselectedWaybills
                                    val topRec = remember(notice.waybillNumber, notice.carrierHintId) {
                                        WaybillDetector.recommendCarriers(notice.waybillNumber, notice.carrierHintId).firstOrNull()
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shapes.sm)
                                            .background(if (isChecked) statusColors.accentSoft else colors.surfaceVariant.copy(alpha = 0.4f))
                                            .toraPressable(
                                                onClick = {
                                                    deselectedWaybills = if (isChecked) {
                                                        deselectedWaybills + notice.waybillNumber
                                                    } else {
                                                        deselectedWaybills - notice.waybillNumber
                                                    }
                                                },
                                                pressedScale = 0.98f,
                                                haptic = ToraHapticKind.Tap
                                            )
                                            .padding(horizontal = spacing.xs, vertical = spacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                                    ) {
                                        IrisCheckbox(
                                            checked = isChecked,
                                            onCheckedChange = null
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            IrisText(
                                                text = notice.waybillNumber,
                                                style = typo.numericBody,
                                                color = colors.content
                                            )
                                            val hintLine = listOf(notice.itemNameHint, notice.senderNameHint)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · ")
                                            if (hintLine.isNotBlank()) {
                                                IrisText(
                                                    text = hintLine,
                                                    style = typo.caption,
                                                    color = colors.contentSecondary
                                                )
                                            }
                                        }
                                        if (topRec != null) {
                                            ToraStatusPill(
                                                text = "${topRec.carrier.shortName} ${topRec.confidencePercent}%",
                                                backgroundColor = statusColors.accentSoft,
                                                contentColor = colors.accentText
                                            )
                                        }
                                    }
                                }

                                IrisPrimaryButton(
                                    text = if (isProbing) "일괄 조회 및 등록 중..." else "선택한 ${selectedItems.size}건 일괄 등록",
                                    enabled = !isProbing && selectedItems.isNotEmpty(),
                                    onClick = {
                                        focusManager.clearFocus()
                                        haptics.perform(ToraHapticKind.Confirm)
                                        onBatchProbeAndAdd(selectedItems)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else if (recommendations.isNotEmpty()) {
                    item(key = "rec_header") {
                        IrisSectionHeader(
                            "자릿수 · 체크섬 · 대역 기반 추천 (${recommendations.size}개 후보)",
                            topPadding = spacing.xs,
                            horizontalPadding = 16.dp
                        )
                    }

                    items(recommendations, key = { it.carrier.id }) { rec ->
                        val carrier = rec.carrier
                        ToraSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            pressedScale = 0.975f,
                            haptic = ToraHapticKind.Confirm,
                            onClick = {
                                focusManager.clearFocus()
                                onProbeAndAdd(
                                    extracted.waybillNumber,
                                    carrier.id,
                                    extracted.itemNameHint,
                                    extracted.senderNameHint
                                )
                            },
                            contentPadding = PaddingValues(spacing.md)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(shapes.sm)
                                            .background(statusColors.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ToraDuotoneIcon(
                                            icon = ToraBoxIconCatalog.resolveIcon(carrier.iconKey),
                                            contentDescription = carrier.nameKo,
                                            size = 24.dp,
                                            primaryColor = colors.accent,
                                            secondaryColor = colors.accent
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        IrisText(
                                            text = carrier.nameKo,
                                            style = typo.titleMedium,
                                            color = colors.content
                                        )
                                        IrisText(
                                            text = carrier.waybillPatternHint,
                                            style = typo.caption,
                                            color = colors.contentSecondary
                                        )
                                    }
                                    ToraStatusPill(
                                        text = "일치도 ${rec.confidencePercent}%",
                                        backgroundColor = statusColors.accentSoft,
                                        contentColor = colors.accentText
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
                                    verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                                ) {
                                    rec.reasonBadges.forEach { reason ->
                                        ToraStatusPill(
                                            text = reason,
                                            backgroundColor = colors.surfaceVariant,
                                            contentColor = colors.contentSecondary
                                        )
                                    }
                                    if (carrier.supportsDirectItemName) {
                                        ToraStatusPill(
                                            text = "물품명 추출 지원",
                                            backgroundColor = statusColors.delivered.copy(alpha = 0.14f),
                                            contentColor = statusColors.delivered
                                        )
                                    }
                                    if (carrier.supportsDirectSender) {
                                        ToraStatusPill(
                                            text = "보낸이 추출 지원",
                                            backgroundColor = statusColors.transit.copy(alpha = 0.14f),
                                            contentColor = statusColors.transit
                                        )
                                    }
                                }

                                if (carrier.stagePipeline.isNotEmpty()) {
                                    ToraCompactRouteTrack(
                                        currentStep = 1,
                                        totalSteps = carrier.stagePipeline.size,
                                        stageName = carrier.stagePipeline.first().stageName,
                                        timestamp = "",
                                        accentColor = colors.accentText
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "rec_empty") {
                        EmptyDataBanner(
                            icon = SolarBoldDuotoneIcons.SmsParse,
                            title = "분석할 송장번호를 입력해 보세요",
                            subtitle = "12자리(CJ·롯데·한진 체크섬), 13자리(우체국·대신·경동·UPU), 11자리(로젠), 14자리(쿠팡), 직구 송장(LP/1Z)을 자동 분석합니다"
                        )
                    }
                }
            }

            if (isDualColumn) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .padding(horizontal = spacing.lg)
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.lg)
                    ) {
                        LazyColumn(
                            state = listState,
                            flingBehavior = rememberIrisFlingBehavior(),
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentPadding = PaddingValues(
                                top = padding.calculateTopPadding() + spacing.sm,
                                bottom = padding.calculateBottomPadding() + spacing.xxl
                            ),
                            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
                        ) {
                            effectiveHeader?.invoke(this)
                            inputContent()
                        }
                        LazyColumn(
                            flingBehavior = rememberIrisFlingBehavior(),
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentPadding = PaddingValues(
                                top = padding.calculateTopPadding() + spacing.sm,
                                bottom = padding.calculateBottomPadding() + spacing.xxl
                            ),
                            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
                            content = recommendationsContent
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    flingBehavior = rememberIrisFlingBehavior(),
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(
                        start = singleSidePad,
                        end = singleSidePad,
                        top = padding.calculateTopPadding() + spacing.xs,
                        bottom = padding.calculateBottomPadding() + spacing.xxl
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
                ) {
                    effectiveHeader?.invoke(this)
                    inputContent()
                    recommendationsContent()
                }
            }
        }
    }

    if (embeddedInTab) {
        body(contentPadding ?: PaddingValues(0.dp), header)
    } else {
        IrisLargeTitleScaffold(
            title = "문자 · 알림톡 분석기",
            scrollOffset = listState.titleScrollOffset(),
            navigationIcon = { IrisBackButton(onBack) }
        ) { scaffoldPadding ->
            body(scaffoldPadding) { item(key = "detect_large_title") { LargeTitle() } }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IrisText(
            text = label,
            style = typo.bodySmall,
            color = colors.contentSecondary
        )
        IrisText(
            text = value,
            style = typo.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.content
        )
    }
}
