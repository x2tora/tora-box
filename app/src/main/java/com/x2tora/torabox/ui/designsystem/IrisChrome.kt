package com.x2tora.torabox.ui.designsystem

import androidx.compose.foundation.lazy.LazyListState

/**
 * Returns a smooth pixel scroll offset for compact headers and progressive top-bar blur,
 * skipping any leading 0px-height item (such as a collapsed AnimatedVisibility search bar).
 */
fun LazyListState.smoothHeaderScrollPx(): Float {
    val visible = layoutInfo.visibleItemsInfo
    val firstNonZero = visible.firstOrNull { it.size > 0 } ?: return 0f
    return if (firstNonZero.index <= 1) {
        (-firstNonZero.offset).coerceAtLeast(0).toFloat()
    } else {
        10_000f
    }
}
