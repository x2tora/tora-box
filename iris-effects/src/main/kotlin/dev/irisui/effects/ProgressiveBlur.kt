package dev.irisui.effects

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.irisui.core.IrisTheme

/**
 * The blur under a top bar. Skips GPU blur passes completely when [alpha] <= 0.005f
 * (e.g. when a list is resting at scroll offset 0).
 */
@Composable
fun ProgressiveBlur(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
    /** Blur radius at the top edge (a Gaussian sigma; the stock value is 26 px at 480 dpi). */
    maxBlur: Dp = (26f / 3f).dp,
    steps: Int = 2,
    tint: Color = IrisTheme.colors.background,
    tintAlpha: Float = 0.4f,
    alpha: () -> Float = { 1f },
) {
    val active by remember(alpha) { derivedStateOf { alpha() > 0.005f } }
    if (!active) {
        Box(modifier)
        return
    }
    Box(modifier.graphicsLayer { this.alpha = alpha().coerceIn(0f, 1f) }) {
        for (k in 1..steps) {
            val sigma = maxBlur * (k.toFloat() / steps)
            val fullUntil = 1f - k.toFloat() / steps
            val goneFrom = 1f - (k - 1).toFloat() / steps
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Black,
                                    fullUntil.coerceAtLeast(0.0001f) to Color.Black,
                                    goneFrom to Color.Transparent,
                                    1f to Color.Transparent,
                                ),
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .glass(
                        shape = RectangleShape,
                        style = GlassStyle(material = GlassMaterial(sigma, emptyList()), fallbackBackdrop = tint),
                        backdrop = backdrop,
                        enabled = { alpha() > 0.005f },
                    ),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0f to tint.copy(alpha = tintAlpha),
                            1f to tint.copy(alpha = 0f),
                        ),
                    )
                },
        )
    }
}
