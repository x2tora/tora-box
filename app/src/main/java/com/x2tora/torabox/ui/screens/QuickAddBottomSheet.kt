package com.x2tora.torabox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.ui.designsystem.ToraStatusPill
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraMonoIcon
import com.x2tora.torabox.ui.theme.ToraBoxMotion
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraHeroCard
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.rememberToraHaptics
import dev.irisui.buttons.IconButtonStyle
import dev.irisui.buttons.IrisIconButton
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.irisClickable
import dev.irisui.inputs.IrisTextField
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow
import dev.irisui.popups.IrisBottomSheet

@Composable
internal fun QuickAddBottomSheet(
    visible: Boolean,
    isProbing: Boolean,
    existingShipments: List<ShipmentRecord>,
    onDismiss: () -> Unit,
    onTrackAndAdd: (waybill: String, carrierId: String?, itemNameHint: String, senderNameHint: String) -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenSmartDetect: () -> Unit,
    onOpenManualAdd: (waybill: String?, carrierId: String?) -> Unit,
    onNotify: (String) -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val shapes = ToraIrisTheme.shapes
    val haptics = rememberToraHaptics()
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val clipboardEmptyMsg = stringResource(R.string.toast_clipboard_empty)

    var quickSheetInput by remember(visible) { mutableStateOf("") }
    val sheetParsed = remember(quickSheetInput) { WaybillDetector.parseNotificationText(quickSheetInput) }
    val sheetWaybill = sheetParsed.waybillNumber
    val sheetRecs = remember(sheetWaybill, sheetParsed.carrierHintId) {
        if (sheetWaybill.length >= 6) {
            WaybillDetector.recommendCarriers(sheetWaybill, sheetParsed.carrierHintId)
        } else emptyList()
    }
    var sheetSelectedCarrierId by remember(sheetWaybill, sheetRecs) { mutableStateOf<String?>(null) }
    val sheetDuplicate = remember(sheetWaybill, existingShipments) {
        if (sheetWaybill.length >= 6) {
            existingShipments.firstOrNull { WaybillDetector.normalizeWaybill(it.waybillNumber) == sheetWaybill }
        } else null
    }

    val submitQuickTrack: () -> Unit = {
        if (sheetWaybill.length >= 6) {
            onDismiss()
            onTrackAndAdd(
                sheetWaybill,
                sheetSelectedCarrierId ?: sheetParsed.carrierHintId,
                sheetParsed.itemNameHint,
                sheetParsed.senderNameHint
            )
        }
    }

    IrisBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true,
        floatingCard = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            IrisText(
                text = stringResource(R.string.quick_add_title),
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IrisTextField(
                    value = quickSheetInput,
                    onValueChange = { quickSheetInput = it },
                    placeholder = stringResource(R.string.quick_add_placeholder),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitQuickTrack() }),
                    trailing = if (quickSheetInput.isNotEmpty()) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(shapes.pill)
                                    .irisClickable(
                                        onClick = { quickSheetInput = "" },
                                        haptic = IrisHaptic.Tick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                ToraMonoIcon(
                                    icon = SolarBoldDuotoneIcons.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = colors.contentTertiary,
                                    size = 18.dp
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
                IrisIconButton(
                    icon = SolarBoldDuotoneIcons.Paste.vector,
                    onClick = {
                        val clip = clipboardManager.getText()?.text.orEmpty()
                        if (clip.isBlank()) {
                            onNotify(clipboardEmptyMsg)
                        } else {
                            quickSheetInput = clip
                        }
                    },
                    contentDescription = stringResource(R.string.action_paste),
                    style = IconButtonStyle.Filled,
                    size = 48.dp
                )
            }

            AnimatedVisibility(
                visible = sheetRecs.isNotEmpty(),
                enter = ToraBoxMotion.expandEnter(),
                exit = ToraBoxMotion.shrinkExit()
            ) {
                IrisChipRow(contentPadding = PaddingValues(horizontal = spacing.md)) {
                    item {
                        IrisChip(
                            text = stringResource(R.string.quick_add_auto_detect),
                            selected = sheetSelectedCarrierId == null,
                            onClick = { sheetSelectedCarrierId = null }
                        )
                    }
                    items(sheetRecs, key = { it.carrier.id }) { rec ->
                        IrisChip(
                            text = "${rec.carrier.shortName} ${rec.confidencePercent}%",
                            selected = sheetSelectedCarrierId == rec.carrier.id,
                            onClick = { sheetSelectedCarrierId = rec.carrier.id }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = sheetDuplicate != null,
                enter = ToraBoxMotion.expandEnter(),
                exit = ToraBoxMotion.shrinkExit()
            ) {
                val dup = sheetDuplicate
                if (dup != null) {
                    ToraHeroCard(
                        accentColor = statusColors.outForDelivery,
                        shape = shapes.md,
                        showShadow = false,
                        contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IrisText(
                                text = stringResource(R.string.quick_add_duplicate),
                                style = typo.captionStrong,
                                color = statusColors.outForDelivery
                            )
                            ToraStatusPill(
                                text = stringResource(R.string.quick_add_view_detail),
                                backgroundColor = statusColors.accentSoft,
                                contentColor = colors.accentText,
                                onClick = {
                                    onDismiss()
                                    onOpenDetail(dup.id)
                                }
                            )
                        }
                    }
                }
            }

            IrisPrimaryButton(
                text = if (isProbing) {
                    stringResource(R.string.quick_add_submitting)
                } else {
                    stringResource(R.string.quick_add_submit)
                },
                enabled = !isProbing && sheetWaybill.length >= 6,
                onClick = {
                    haptics.perform(ToraHapticKind.Confirm)
                    submitQuickTrack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = spacing.xxs),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                IrisSecondaryButton(
                    text = stringResource(R.string.quick_add_scan),
                    leadingIcon = SolarBoldDuotoneIcons.BarcodeScan.vector,
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Tap)
                        onDismiss()
                        onOpenScanner()
                    },
                    containerColor = colors.surfaceElevated,
                    modifier = Modifier.weight(1f)
                )
                IrisSecondaryButton(
                    text = stringResource(R.string.quick_add_parse),
                    leadingIcon = SolarBoldDuotoneIcons.SmsParse.vector,
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Tap)
                        onDismiss()
                        onOpenSmartDetect()
                    },
                    containerColor = colors.surfaceElevated,
                    modifier = Modifier.weight(1f)
                )
                IrisSecondaryButton(
                    text = stringResource(R.string.quick_add_manual),
                    leadingIcon = SolarBoldDuotoneIcons.WaybillSlip.vector,
                    compact = true,
                    onClick = {
                        haptics.perform(ToraHapticKind.Tap)
                        onDismiss()
                        onOpenManualAdd(sheetWaybill.ifBlank { null }, sheetSelectedCarrierId ?: sheetParsed.carrierHintId)
                    },
                    containerColor = colors.surfaceElevated,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
