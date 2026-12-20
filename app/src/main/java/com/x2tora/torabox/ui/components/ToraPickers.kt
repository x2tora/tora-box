package com.x2tora.torabox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicText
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
import com.x2tora.torabox.ui.designsystem.ToraBottomSheet
import com.x2tora.torabox.ui.designsystem.ToraSegmentedTabs
import com.x2tora.torabox.ui.designsystem.ToraShapes
import com.x2tora.torabox.ui.designsystem.ToraTheme
import com.x2tora.torabox.ui.designsystem.icons.ToraDuotoneIcon
import com.x2tora.torabox.ui.theme.ToraBoxIconCatalog

@Composable
fun ToraIconPickerSheet(
    show: Boolean,
    title: String = "아이콘 선택",
    currentIconKey: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    var categoryIdx by remember(show) { mutableIntStateOf(0) }
    val normalizedCurrent = remember(currentIconKey) { ToraBoxIconCatalog.normalizeId(currentIconKey) }
    val tabLabels = remember { listOf("전체") + ToraBoxIconCatalog.categories.map { it.label } }
    val visibleIcons = remember(categoryIdx) {
        if (categoryIdx == 0) ToraBoxIconCatalog.allSpecs
        else ToraBoxIconCatalog.categories[categoryIdx - 1].items
    }

    ToraBottomSheet(
        show = show,
        title = title,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToraSegmentedTabs(
                tabs = tabLabels,
                selectedIndex = categoryIdx,
                onTabSelected = { categoryIdx = it }
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(272.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleIcons, key = { it.id }) { spec ->
                    val selected = spec.id == normalizedCurrent
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ToraShapes.control)
                            .background(
                                if (selected) colors.brandSoft else colors.surfaceMuted,
                                ToraShapes.control
                            )
                            .then(
                                if (selected) Modifier.border(1.5.dp, colors.brandPrimary, ToraShapes.control)
                                else Modifier
                            )
                            .clickable {
                                onSelect(spec.id)
                                onDismiss()
                            }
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
                                size = 24.dp
                            )
                        }
                        BasicText(
                            text = spec.label,
                            style = typo.caption.copy(
                                color = if (selected) colors.brandPrimary else colors.textSecondary,
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
