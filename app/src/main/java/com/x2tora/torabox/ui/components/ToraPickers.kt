package com.x2tora.torabox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraHapticKind
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.toraPressable
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.navigation.IrisSegmentedTabs
import dev.irisui.popups.IrisBottomSheet

@Composable
fun ToraIconPickerSheet(
    show: Boolean,
    title: String = "아이콘 선택",
    currentIconKey: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = ToraIrisTheme.shapes
    val spacing = ToraIrisTheme.spacing
    var categoryIdx by remember(show) { mutableIntStateOf(0) }
    val normalizedCurrent = remember(currentIconKey) { ToraBoxIconCatalog.normalizeId(currentIconKey) }
    val tabLabels = remember { listOf("전체") + ToraBoxIconCatalog.categories.map { it.label } }
    val visibleIcons = remember(categoryIdx) {
        if (categoryIdx == 0) ToraBoxIconCatalog.allSpecs
        else ToraBoxIconCatalog.categories[categoryIdx - 1].items
    }

    IrisBottomSheet(
        visible = show,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            IrisText(
                text = title,
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            IrisSegmentedTabs(
                options = tabLabels,
                selectedIndex = categoryIdx,
                onSelectedChange = { categoryIdx = it }
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                items(visibleIcons, key = { it.id }) { spec ->
                    val selected = spec.id == normalizedCurrent
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.md)
                            .background(
                                if (selected) statusColors.accentSoft else ToraIrisTheme.colors.surfaceElevated,
                                shapes.md
                            )
                            .then(
                                if (selected) Modifier.border(1.5.dp, colors.accent, shapes.md)
                                else Modifier.border(0.5.dp, ToraIrisTheme.colors.hairlineBorder, shapes.md)
                            )
                            .toraPressable(
                                onClick = {
                                    onSelect(spec.id)
                                    onDismiss()
                                },
                                pressedScale = 0.94f,
                                haptic = ToraHapticKind.Tap
                            )
                            .padding(vertical = spacing.sm, horizontal = spacing.xxs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ToraDuotoneIcon(
                                icon = spec.icon,
                                contentDescription = spec.label,
                                size = 24.dp,
                                primaryColor = if (selected) colors.accent else colors.content,
                                secondaryColor = colors.accent,
                                secondaryAlpha = if (selected) 0.45f else 0.30f
                            )
                        }
                        IrisText(
                            text = spec.label,
                            style = typo.caption,
                            color = if (selected) colors.accentText else colors.contentSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
