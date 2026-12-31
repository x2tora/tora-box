package com.x2tora.torabox.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.x2tora.torabox.R
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import dev.irisui.core.IrisTheme
import dev.irisui.popups.IrisFloatingToolbar
import dev.irisui.popups.ToolbarAction

@Composable
internal fun SelectionToolbar(
    selectedTab: Int,
    hasSelection: Boolean,
    allSelectedInTab: Boolean,
    onToggleSelectAll: () -> Unit,
    onTogglePinSelected: () -> Unit,
    onArchiveSelected: () -> Unit,
    onRestoreSelected: () -> Unit,
    onDeleteSelected: () -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val selectAllLabel = if (allSelectedInTab) {
        stringResource(R.string.action_deselect_all)
    } else {
        stringResource(R.string.action_select_all)
    }
    val pinLabel = stringResource(R.string.action_pin)
    val archiveLabel = stringResource(R.string.action_archive)
    val restoreLabel = stringResource(R.string.action_restore)
    val deleteLabel = stringResource(R.string.action_delete)

    val actions = buildList {
        add(
            ToolbarAction(
                label = selectAllLabel,
                icon = SolarBoldDuotoneIcons.VerifiedCheck.vector,
                onClick = onToggleSelectAll
            )
        )
        if (selectedTab == 0) {
            add(
                ToolbarAction(
                    label = pinLabel,
                    icon = SolarBoldDuotoneIcons.Pin.vector,
                    enabled = hasSelection,
                    onClick = onTogglePinSelected
                )
            )
            add(
                ToolbarAction(
                    label = archiveLabel,
                    icon = SolarBoldDuotoneIcons.ArchiveBox.vector,
                    tint = colors.accentText,
                    enabled = hasSelection,
                    onClick = onArchiveSelected
                )
            )
        } else {
            add(
                ToolbarAction(
                    label = restoreLabel,
                    icon = SolarBoldDuotoneIcons.ArchiveBox.vector,
                    tint = statusColors.delivered,
                    enabled = hasSelection,
                    onClick = onRestoreSelected
                )
            )
        }
        add(
            ToolbarAction(
                label = deleteLabel,
                icon = SolarBoldDuotoneIcons.Delete.vector,
                destructive = true,
                enabled = hasSelection,
                onClick = onDeleteSelected
            )
        )
    }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        IrisFloatingToolbar(
            actions = actions,
            visible = true
        )
    }
}
