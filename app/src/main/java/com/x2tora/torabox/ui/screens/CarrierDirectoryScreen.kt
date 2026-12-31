package com.x2tora.torabox.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.CarrierCategory
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.designsystem.ToraStageRouteStepper
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.smoothHeaderScrollPx
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.theme.LocalWideDualLayoutEnabled
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraStateTransition
import com.x2tora.torabox.ui.theme.iris.ToraSubtleHairline
import com.x2tora.torabox.ui.theme.iris.ToraSurfaceCard
import com.x2tora.torabox.ui.theme.iris.tabular
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.rememberIrisFlingBehavior
import dev.irisui.inputs.IrisSearchBar
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.titleScrollOffset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarrierDirectoryScreen(
    onBack: () -> Unit = {},
    onAddWithCarrier: (String) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CarrierCategory?>(null) }
    var expandedCarrierId by remember { mutableStateOf<String?>("kr.cjlogistics") }

    val filtered = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim()
        KoreanCarrierCatalog.allCarriers.filter { carrier ->
            val catMatch = selectedCategory == null || carrier.category == selectedCategory
            val textMatch = q.isEmpty() ||
                carrier.nameKo.contains(q, ignoreCase = true) ||
                carrier.shortName.contains(q, ignoreCase = true) ||
                carrier.sweetTrackerCode.contains(q, ignoreCase = true) ||
                carrier.id.contains(q, ignoreCase = true)
            catMatch && textMatch
        }
    }

    val spacing = ToraIrisTheme.spacing
    val wideDualEnabled = LocalWideDualLayoutEnabled.current

    IrisLargeTitleScaffold(
        title = "지원 택배사 도감",
        scrollOffset = listState.titleScrollOffset(),
        navigationIcon = { IrisBackButton(onBack) }
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDualColumn = wideDualEnabled && maxWidth >= 600.dp
            val sidePad = if (isDualColumn) spacing.lg else ((maxWidth - 600.dp) / 2f).coerceAtLeast(spacing.screenHorizontal)
            val headerPad = (sidePad - spacing.md).coerceAtLeast(0.dp)

            LazyColumn(
                state = listState,
                flingBehavior = rememberIrisFlingBehavior(),
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + spacing.xs,
                    bottom = padding.calculateBottomPadding() + spacing.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
            ) {
                item(key = "directory_large_title") { LargeTitle() }
                item(key = "directory_search") {
                    Box(Modifier.padding(horizontal = sidePad)) {
                        IrisSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "택배사 이름 · 코드 검색",
                            cancelText = "취소"
                        )
                    }
                }

                item(key = "directory_categories") {
                    IrisChipRow(contentPadding = PaddingValues(horizontal = sidePad)) {
                        item {
                            IrisChip(
                                text = "전체 (${KoreanCarrierCatalog.allCarriers.size})",
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null }
                            )
                        }
                        items(CarrierCategory.entries) { cat ->
                            val count = KoreanCarrierCatalog.allCarriers.count { it.category == cat }
                            IrisChip(
                                text = "${cat.label} ($count)",
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat }
                            )
                        }
                    }
                }

                item(key = "directory_count") {
                    IrisSectionHeader(
                        "지원 택배사 목록 (${filtered.size}개) · 탭하여 배송 단계 확인",
                        topPadding = 8.dp,
                        modifier = Modifier.padding(horizontal = headerPad)
                    )
                }

                if (filtered.isEmpty()) {
                    item(key = "directory_empty") {
                        ToraStateTransition(
                            targetState = selectedCategory?.name ?: "ALL",
                            modifier = Modifier.padding(horizontal = sidePad),
                            label = "directoryEmptyTransition"
                        ) {
                            EmptyDataBanner(
                                icon = SolarBoldDuotoneIcons.HubWarehouse,
                                title = "일치하는 택배사가 없습니다",
                                subtitle = "다른 검색어나 분류를 선택해 보세요",
                                actionLabel = "전체 택배사 보기",
                                onAction = {
                                    searchQuery = ""
                                    selectedCategory = null
                                }
                            )
                        }
                    }
                } else if (isDualColumn) {
                    val pairs = filtered.chunked(2)
                    items(pairs, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sidePad),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            pair.forEach { carrier ->
                                CarrierDirectoryCard(
                                    carrier = carrier,
                                    expanded = expandedCarrierId == carrier.id,
                                    onToggle = {
                                        expandedCarrierId = if (expandedCarrierId == carrier.id) null else carrier.id
                                    },
                                    onAddWithCarrier = onAddWithCarrier,
                                    onDialPhone = { phone ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { carrier ->
                        CarrierDirectoryCard(
                            carrier = carrier,
                            expanded = expandedCarrierId == carrier.id,
                            onToggle = {
                                expandedCarrierId = if (expandedCarrierId == carrier.id) null else carrier.id
                            },
                            onAddWithCarrier = onAddWithCarrier,
                            onDialPhone = { phone ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sidePad)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CarrierDirectoryCard(
    carrier: CarrierInfo,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAddWithCarrier: (String) -> Unit,
    onDialPhone: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing

    ToraSurfaceCard(
        modifier = modifier,
        pressedScale = 0.98f,
        haptic = ToraHapticKind.Snap,
        onClick = onToggle,
        contentPadding = PaddingValues(spacing.md)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(shapes.sm)
                        .background(statusColors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    ToraDuotoneIcon(
                        icon = ToraBoxIconCatalog.resolveIcon(carrier.iconKey),
                        contentDescription = carrier.nameKo,
                        size = 22.dp,
                        primaryColor = colors.accent,
                        secondaryColor = colors.accent
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IrisText(
                        text = carrier.nameKo,
                        style = typo.titleMedium,
                        color = colors.content
                    )
                    IrisText(
                        text = "${carrier.category.label} · ${carrier.waybillPatternHint}",
                        style = typo.caption,
                        color = colors.contentSecondary
                    )
                }
                val badgeText = when {
                    carrier.supportsDirectQuery -> stringResource(R.string.carrier_badge_direct)
                    !carrier.trackerDeliveryId.isNullOrBlank() -> stringResource(R.string.carrier_badge_api_fallback)
                    carrier.trackingUrlTemplate.isNotBlank() -> stringResource(R.string.carrier_badge_web_fallback)
                    else -> stringResource(R.string.carrier_badge_sweettracker)
                }
                val badgeBg = when {
                    carrier.supportsDirectQuery -> statusColors.delivered.copy(alpha = 0.14f)
                    !carrier.trackerDeliveryId.isNullOrBlank() -> statusColors.transit.copy(alpha = 0.14f)
                    else -> colors.surfaceVariant
                }
                val badgeFg = when {
                    carrier.supportsDirectQuery -> statusColors.delivered
                    !carrier.trackerDeliveryId.isNullOrBlank() -> statusColors.transit
                    else -> colors.contentSecondary
                }
                ToraStatusPill(
                    text = badgeText,
                    backgroundColor = badgeBg,
                    contentColor = badgeFg
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = ToraBoxMotion.expandEnter(),
                exit = ToraBoxMotion.shrinkExit()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    ToraSubtleHairline()

                    IrisText(
                        text = "${carrier.shortName} 배송 진행단계 (${carrier.stagePipeline.size}단계)",
                        style = typo.numericCaption,
                        color = colors.accentText
                    )

                    ToraStageRouteStepper(
                        stages = carrier.stagePipeline.map { it.shortName.ifBlank { it.stageName } },
                        activeIndex = 2,
                        accentColor = colors.accentText
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                        carrier.stagePipeline.forEach { step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IrisText(
                                    text = "${step.index + 1}. ${step.stageName}",
                                    style = typo.bodySmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.content
                                )
                                IrisText(
                                    text = step.description,
                                    style = typo.caption,
                                    color = colors.contentSecondary
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                    ) {
                        ToraStatusPill(
                            text = "코드 ${carrier.sweetTrackerCode}",
                            backgroundColor = colors.surfaceVariant,
                            contentColor = colors.contentSecondary
                        )
                        if (carrier.supportsDirectItemName) {
                            ToraStatusPill(
                                text = "물품명 제공",
                                backgroundColor = statusColors.delivered.copy(alpha = 0.14f),
                                contentColor = statusColors.delivered
                            )
                        }
                        if (carrier.supportsDirectSender) {
                            ToraStatusPill(
                                text = "보낸이 제공",
                                backgroundColor = statusColors.transit.copy(alpha = 0.14f),
                                contentColor = statusColors.transit
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        if (carrier.phone.isNotBlank()) {
                            IrisSecondaryButton(
                                text = "전화 ${carrier.phone}",
                                compact = true,
                                onClick = { onDialPhone(carrier.phone) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        IrisPrimaryButton(
                            text = "이 택배사로 등록",
                            compact = true,
                            onClick = { onAddWithCarrier(carrier.id) },
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }
        }
    }
}
