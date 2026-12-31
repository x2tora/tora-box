package com.x2tora.torabox.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.R
import com.x2tora.torabox.data.BackupDiffSummary
import com.x2tora.torabox.data.LocalBackupSnapshot
import com.x2tora.torabox.data.RestoreMode
import com.x2tora.torabox.domain.NotificationMessageParser
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.ToraBoxDataState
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
        title = stringResource(R.string.dialog_sweettracker_title),
        message = stringResource(R.string.dialog_sweettracker_msg),
        value = keyText,
        onValueChange = { keyText = it },
        placeholder = stringResource(R.string.dialog_sweettracker_hint),
        confirmText = stringResource(R.string.action_save),
        dismissText = stringResource(R.string.action_cancel),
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
        title = stringResource(R.string.dialog_endpoint_title),
        message = stringResource(R.string.dialog_endpoint_msg),
        confirmText = stringResource(R.string.action_save),
        dismissText = stringResource(R.string.action_cancel),
        onConfirm = { onSave(epText) },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IrisUnderlineTextField(
                    value = epText,
                    onValueChange = { epText = it },
                    placeholder = stringResource(R.string.dialog_endpoint_hint)
                )
                IrisSecondaryButton(
                    text = stringResource(R.string.dialog_endpoint_restore_default),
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
                text = stringResource(R.string.dialog_paste_title),
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            IrisSecondaryButton(
                text = stringResource(R.string.dialog_paste_copy_btn),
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
                placeholder = stringResource(R.string.dialog_paste_hint),
                singleLine = false
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IrisSecondaryButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                IrisPrimaryButton(
                    text = stringResource(R.string.dialog_paste_run_btn),
                    onClick = { onRequestPreview(pasteJson) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private val PCCC_REGEX = Regex("^P\\d{12}$")

@Composable
internal fun PcccConfigDialog(
    visible: Boolean,
    initialCode: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit
) {
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    var pcccInput by remember(visible, initialCode) { mutableStateOf(initialCode) }
    val normalized = pcccInput.trim().uppercase(Locale.US)
    val isValid = normalized.isEmpty() || PCCC_REGEX.matches(normalized)
    val showFormatError = normalized.isNotEmpty() && !PCCC_REGEX.matches(normalized)

    IrisDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.dialog_pccc_title),
        message = stringResource(R.string.dialog_pccc_msg),
        confirmText = stringResource(R.string.action_save),
        dismissText = stringResource(R.string.action_cancel),
        confirmEnabled = isValid,
        onConfirm = {
            if (isValid) onSave(normalized)
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IrisUnderlineTextField(
                    value = pcccInput,
                    onValueChange = { pcccInput = it.uppercase(Locale.US) },
                    placeholder = stringResource(R.string.dialog_pccc_hint)
                )
                if (showFormatError) {
                    IrisText(
                        text = stringResource(R.string.dialog_pccc_error),
                        style = typo.caption,
                        color = statusColors.error
                    )
                }
                if (initialCode.isNotBlank()) {
                    IrisSecondaryButton(
                        text = stringResource(R.string.dialog_pccc_delete),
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
        title = stringResource(R.string.dialog_door_lock_title),
        message = stringResource(R.string.dialog_door_lock_msg),
        value = doorLockInput,
        onValueChange = { doorLockInput = it },
        placeholder = stringResource(R.string.dialog_door_lock_hint),
        confirmText = stringResource(R.string.action_save),
        dismissText = stringResource(R.string.action_cancel),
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
                text = stringResource(R.string.dialog_capture_apps_title),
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
                text = stringResource(R.string.action_done),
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
            StandardDeliveryPhase.PICKED_UP to stringResource(R.string.dialog_phase_picked_up_desc),
            StandardDeliveryPhase.IN_TRANSIT to stringResource(R.string.dialog_phase_in_transit_desc),
            StandardDeliveryPhase.ARRIVED_AT_BRANCH to stringResource(R.string.dialog_phase_arrived_desc),
            StandardDeliveryPhase.OUT_FOR_DELIVERY to stringResource(R.string.dialog_phase_out_desc),
            StandardDeliveryPhase.DELIVERED to stringResource(R.string.dialog_phase_delivered_desc),
            StandardDeliveryPhase.EXCEPTION to stringResource(R.string.dialog_phase_exception_desc)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IrisText(
                text = stringResource(R.string.dialog_notify_phases_title),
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
                                headline = localizedPhaseLabel(phase),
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
                text = stringResource(R.string.action_done),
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
    val hourFmt = stringResource(R.string.dialog_quiet_hour_fmt)
    var pickedStart by remember(visible, initialStartHour) { mutableIntStateOf(initialStartHour) }
    var pickedEnd by remember(visible, initialEndHour) { mutableIntStateOf(initialEndHour) }

    IrisDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.dialog_quiet_title),
        message = stringResource(R.string.dialog_quiet_msg),
        confirmText = stringResource(R.string.action_apply),
        dismissText = stringResource(R.string.action_cancel),
        onConfirm = { onApply(pickedStart, pickedEnd) },
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IrisText(stringResource(R.string.dialog_quiet_start), style = typo.caption, color = colors.contentSecondary)
                    IrisNumberPicker(
                        value = pickedStart,
                        onValueChange = { pickedStart = it },
                        range = 0..23,
                        format = { String.format(Locale.getDefault(), hourFmt, it) }
                    )
                }
                IrisText("~", style = typo.titleLarge, color = colors.contentSecondary)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IrisText(stringResource(R.string.dialog_quiet_end), style = typo.caption, color = colors.contentSecondary)
                    IrisNumberPicker(
                        value = pickedEnd,
                        onValueChange = { pickedEnd = it },
                        range = 0..23,
                        format = { String.format(Locale.getDefault(), hourFmt, it) }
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
                text = stringResource(R.string.dialog_snapshots_title),
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            IrisText(
                text = stringResource(R.string.dialog_snapshots_msg),
                style = typo.bodySmall,
                color = colors.contentSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            IrisSecondaryButton(
                text = stringResource(R.string.dialog_snapshots_create_now),
                onClick = onCreateSnapshot,
                modifier = Modifier.fillMaxWidth()
            )
            if (snapshotsList.isEmpty()) {
                IrisText(
                    text = stringResource(R.string.dialog_snapshots_empty),
                    style = typo.caption,
                    color = colors.contentSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                val fmt = remember { SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()) }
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
                                    supporting = stringResource(R.string.dialog_snapshots_item_fmt, snap.shipmentCount, kb),
                                    showChevron = true,
                                    onClick = { onSelectRestoreSnapshot(snap) }
                                )
                            }
                        }
                    }
                }
            }
            IrisPrimaryButton(
                text = stringResource(R.string.action_close),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun RestoreSnapshotConfirmDialog(
    snapshot: LocalBackupSnapshot?,
    diffSummary: BackupDiffSummary?,
    onDismiss: () -> Unit,
    onConfirmRestore: (LocalBackupSnapshot, RestoreMode) -> Unit
) {
    if (snapshot == null) return
    val snapDate = remember(snapshot.createdAtEpochMs) {
        SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date(snapshot.createdAtEpochMs))
    }
    BackupDiffRestoreDialog(
        visible = true,
        title = stringResource(R.string.dialog_restore_snapshot_title),
        message = stringResource(R.string.dialog_restore_snapshot_msg, snapDate, snapshot.shipmentCount),
        diffSummary = diffSummary,
        onDismiss = onDismiss,
        onSelectMode = { mode -> onConfirmRestore(snapshot, mode) }
    )
}

@Composable
internal fun ImportBackupConfirmDialog(
    pendingImport: Pair<String, ToraBoxDataState>?,
    diffSummary: BackupDiffSummary?,
    onDismiss: () -> Unit,
    onConfirmImport: (String, RestoreMode) -> Unit
) {
    if (pendingImport == null) return
    val (rawJsonToRestore, _) = pendingImport
    BackupDiffRestoreDialog(
        visible = true,
        title = stringResource(R.string.dialog_import_title),
        message = stringResource(R.string.dialog_import_msg),
        diffSummary = diffSummary,
        onDismiss = onDismiss,
        onSelectMode = { mode -> onConfirmImport(rawJsonToRestore, mode) }
    )
}

@Composable
private fun BackupDiffRestoreDialog(
    visible: Boolean,
    title: String,
    message: String,
    diffSummary: BackupDiffSummary?,
    onDismiss: () -> Unit,
    onSelectMode: (RestoreMode) -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val shapes = ToraIrisTheme.shapes

    IrisDialogContainer(
        visible = visible,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            IrisText(
                text = title,
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            IrisText(
                text = message,
                style = typo.bodySmall,
                color = colors.contentSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (diffSummary != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    DiffStatPill(
                        label = stringResource(R.string.backup_diff_added),
                        count = diffSummary.added,
                        accentColor = statusColors.delivered,
                        modifier = Modifier.weight(1f)
                    )
                    DiffStatPill(
                        label = stringResource(R.string.backup_diff_updated),
                        count = diffSummary.updated,
                        accentColor = statusColors.transit,
                        modifier = Modifier.weight(1f)
                    )
                    DiffStatPill(
                        label = stringResource(R.string.backup_diff_unchanged),
                        count = diffSummary.unchanged,
                        accentColor = colors.contentSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                val baseSummary = stringResource(
                    R.string.backup_diff_summary_base,
                    diffSummary.added,
                    diffSummary.updated,
                    diffSummary.unchanged
                )
                val removedSuffix = if (diffSummary.removedOnOverwrite > 0) {
                    stringResource(R.string.backup_diff_summary_removed, diffSummary.removedOnOverwrite)
                } else ""
                val settingsSuffix = if (diffSummary.settingsChanged) {
                    stringResource(R.string.backup_diff_summary_settings)
                } else ""
                IrisText(
                    text = baseSummary + removedSuffix + settingsSuffix,
                    style = typo.caption,
                    color = colors.contentSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shapes.sm)
                        .background(colors.surfaceVariant.copy(alpha = 0.5f))
                        .padding(horizontal = spacing.sm, vertical = spacing.xs)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                IrisSecondaryButton(
                    text = stringResource(R.string.backup_restore_overwrite),
                    contentColor = statusColors.error,
                    onClick = { onSelectMode(RestoreMode.OVERWRITE) },
                    modifier = Modifier.weight(1f)
                )
                IrisPrimaryButton(
                    text = stringResource(R.string.backup_restore_merge),
                    onClick = { onSelectMode(RestoreMode.MERGE) },
                    modifier = Modifier.weight(1f)
                )
            }
            IrisSecondaryButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DiffStatPill(
    label: String,
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val shapes = ToraIrisTheme.shapes
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    Column(
        modifier = modifier
            .clip(shapes.sm)
            .background(accentColor.copy(alpha = 0.12f))
            .padding(vertical = spacing.xs, horizontal = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IrisText(
            text = label,
            style = typo.caption,
            color = accentColor
        )
        IrisText(
            text = stringResource(R.string.backup_diff_count_fmt, count),
            style = typo.numericBody,
            color = accentColor
        )
    }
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
                text = stringResource(R.string.dialog_licenses_title),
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
                    detail = "Copyright 2026 Markus-Q\nhttps://github.com/Markus-Q/ColorOS-17-Jetpack-Compose\nApache License 2.0 · ColorOS and OnePlus are trademarks of their respective owners."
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
                    detail = "Copyright © Wanted Lab, Inc.\nhttps://github.com/wanteddev/wanted-sans\nBundled under the SIL Open Font License 1.1."
                )
                ToraSubtleHairline()
                LicenseBlock(
                    name = "Jetpack Compose · AndroidX · Kotlin",
                    license = "Apache 2.0",
                    detail = "Copyright © Google LLC / JetBrains s.r.o.\nApache License 2.0"
                )
            }
            IrisPrimaryButton(
                text = stringResource(R.string.action_close),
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
