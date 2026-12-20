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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.CarrierCategory
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.ui.components.EmptyDataBanner
import com.x2tora.torabox.ui.designsystem.ToraBadge
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraCard
import com.x2tora.torabox.ui.designsystem.ToraDivider
import com.x2tora.torabox.ui.designsystem.ToraFilterChip
import com.x2tora.torabox.ui.designsystem.ToraIconButton
import com.x2tora.torabox.ui.designsystem.ToraSectionHeader
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraStageRouteStepper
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
fun CarrierDirectoryScreen(
    topInset: Dp = 0.dp,
    bottomBarExtraPadding: Dp = 0.dp,
    onAddWithCarrier: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = ToraTheme.colors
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

    val wideDualEnabled = LocalWideDualLayoutEnabled.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPad = maxOf(bottomBarExtraPadding + 20.dp, 32.dp + navBottomInset)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDualColumn = wideDualEnabled && maxWidth >= 600.dp
        val sidePad = if (isDualColumn) 20.dp else ((maxWidth - 600.dp) / 2f).coerceAtLeast(16.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .toraElasticOverscroll(allowTopBounce = true, allowBottomBounce = true),
            contentPadding = PaddingValues(
                start = sidePad,
                end = sidePad,
                top = topInset + 12.dp,
                bottom = bottomPad
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "directory_search") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToraTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "택배사 이름 · 코드 검색 (전체 ${KoreanCarrierCatalog.allCarriers.size}개)",
                        backgroundColor = colors.surface,
                        leadingIcon = {
                            ToraMonoIcon(
                                icon = SolarBoldDuotoneIcons.Search,
                                contentDescription = null,
                                tint = colors.textMuted,
                                size = 18.dp
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                ToraIconButton(onClick = { searchQuery = "" }, size = 32.dp) {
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

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ToraFilterChip(
                                label = "전체 (${KoreanCarrierCatalog.allCarriers.size})",
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null }
                            )
                        }
                        items(CarrierCategory.entries) { cat ->
                            val count = KoreanCarrierCatalog.allCarriers.count { it.category == cat }
                            ToraFilterChip(
                                label = "${cat.label} ($count)",
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat }
                            )
                        }
                    }
                }
            }

            item(key = "directory_count") {
                ToraSectionHeader(title = "지원 택배사 목록 (${filtered.size}개) · 탭하여 배송 단계 확인")
            }

            if (filtered.isEmpty()) {
                item(key = "directory_empty") {
                    EmptyDataBanner(
                        icon = ToraCustomIcons.HubWarehouse,
                        title = "일치하는 택배사가 없습니다",
                        subtitle = "다른 검색어나 분류를 선택해 보세요",
                        actionLabel = "전체 택배사 보기",
                        onAction = {
                            searchQuery = ""
                            selectedCategory = null
                        }
                    )
                }
            } else if (isDualColumn) {
                val pairs = filtered.chunked(2)
                items(pairs, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                        modifier = Modifier.fillMaxWidth()
                    )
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
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography

    ToraCard(
        modifier = modifier,
        onClick = onToggle,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(ToraShapes.control)
                        .background(colors.brandSoft),
                    contentAlignment = Alignment.Center
                ) {
                    ToraDuotoneIcon(
                        icon = ToraBoxIconCatalog.resolveIcon(carrier.iconKey),
                        contentDescription = carrier.nameKo,
                        size = 22.dp
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BasicText(
                        text = carrier.nameKo,
                        style = typo.bodyLarge.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    BasicText(
                        text = "${carrier.category.label} · ${carrier.waybillPatternHint}",
                        style = typo.caption.copy(color = colors.textSecondary)
                    )
                }
                ToraBadge(
                    text = if (carrier.supportsDirectQuery) "직접조회" else "통합지원",
                    backgroundColor = if (carrier.supportsDirectQuery) {
                        colors.statusDelivered.copy(alpha = 0.12f)
                    } else colors.surfaceMuted,
                    contentColor = if (carrier.supportsDirectQuery) {
                        colors.statusDelivered
                    } else colors.textSecondary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = ToraBoxMotion.expandEnter(),
                exit = ToraBoxMotion.shrinkExit()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToraDivider()

                    BasicText(
                        text = "${carrier.shortName} 배송 진행단계 (${carrier.stagePipeline.size}단계)",
                        style = typo.labelMedium.copy(
                            color = colors.brandPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        )
                    )

                    ToraStageRouteStepper(
                        stages = carrier.stagePipeline.map { it.stageName },
                        activeIndex = 2,
                        accentColor = colors.brandPrimary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        carrier.stagePipeline.forEach { step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BasicText(
                                    text = "${step.index + 1}. ${step.stageName}",
                                    style = typo.labelMedium.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                                BasicText(
                                    text = step.description,
                                    style = typo.caption.copy(color = colors.textSecondary)
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ToraBadge(
                            text = "코드 ${carrier.sweetTrackerCode}",
                            backgroundColor = colors.surfaceMuted,
                            contentColor = colors.textSecondary
                        )
                        if (carrier.supportsDirectItemName) {
                            ToraBadge(
                                text = "물품명 제공",
                                backgroundColor = colors.statusDelivered.copy(alpha = 0.12f),
                                contentColor = colors.statusDelivered
                            )
                        }
                        if (carrier.supportsDirectSender) {
                            ToraBadge(
                                text = "보낸이 제공",
                                backgroundColor = colors.statusTransit.copy(alpha = 0.12f),
                                contentColor = colors.statusTransit
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (carrier.phone.isNotBlank()) {
                            ToraButton(
                                text = "전화 ${carrier.phone}",
                                onClick = { onDialPhone(carrier.phone) },
                                variant = ToraButtonVariant.Secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ToraButton(
                            text = "이 택배사로 등록",
                            onClick = { onAddWithCarrier(carrier.id) },
                            variant = ToraButtonVariant.Primary,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }
        }
    }
}
