package com.x2tora.torabox.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val actions = buildList {
        add(
            ToolbarAction(
                label = if (allSelectedInTab) "해제" else "전체",
                icon = SolarBoldDuotoneIcons.VerifiedCheck.vector,
                onClick = onToggleSelectAll
            )
        )
        if (selectedTab == 0) {
            add(
                ToolbarAction(
                    label = "고정",
                    icon = SolarBoldDuotoneIcons.Pin.vector,
                    enabled = hasSelection,
                    onClick = onTogglePinSelected
                )
            )
            add(
                ToolbarAction(
                    label = "보관",
                    icon = SolarBoldDuotoneIcons.ArchiveBox.vector,
                    tint = colors.accent,
                    enabled = hasSelection,
                    onClick = onArchiveSelected
                )
            )
        } else {
            add(
                ToolbarAction(
                    label = "복원",
                    icon = SolarBoldDuotoneIcons.ArchiveBox.vector,
                    tint = statusColors.delivered,
                    enabled = hasSelection,
                    onClick = onRestoreSelected
                )
            )
        }
        add(
            ToolbarAction(
                label = "삭제",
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
