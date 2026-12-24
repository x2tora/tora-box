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
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.irisClickable
import dev.irisui.effects.touchMotion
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
    val typo = IrisTheme.typography
    val shapes = IrisTheme.shapes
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IrisText(
                text = title,
                style = typo.title,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleIcons, key = { it.id }) { spec ->
                    val selected = spec.id == normalizedCurrent
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchMotion(shape = shapes.field, dragAxes = TouchDragAxes.None)
                            .clip(shapes.field)
                            .background(
                                if (selected) statusColors.accentSoft else colors.surfaceElevated,
                                shapes.field
                            )
                            .then(
                                if (selected) Modifier.border(1.5.dp, colors.accent, shapes.field)
                                else Modifier
                            )
                            .irisClickable(onClick = {
                                onSelect(spec.id)
                                onDismiss()
                            })
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
