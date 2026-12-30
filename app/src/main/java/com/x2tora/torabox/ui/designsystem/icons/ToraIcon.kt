package com.x2tora.torabox.ui.designsystem.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.irisui.core.IrisTheme

@Immutable
data class ToraIconSpec(
    val primary: ImageVector,
    val secondary: ImageVector? = null,
    val vector: ImageVector = primary
)

internal data class ToraPathData(
    val pathData: String,
    val evenOdd: Boolean = false
)

internal fun buildToraVector(
    name: String,
    paths: List<ToraPathData>,
    viewportSize: Float = 24f
): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = viewportSize,
        viewportHeight = viewportSize
    )
    paths.forEach { p ->
        val nodes = PathParser().parsePathString(p.pathData).toNodes()
        builder.addPath(
            pathData = nodes,
            pathFillType = if (p.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = SolidColor(Color.Black)
        )
    }
    return builder.build()
}

internal fun buildSolarLinearVector(
    name: String,
    paths: List<String>,
    strokeWidth: Float = 1.65f,
    viewportSize: Float = 24f
): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = viewportSize,
        viewportHeight = viewportSize
    )
    paths.forEach { d ->
        builder.addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
    return builder.build()
}

internal fun buildSolarDuotoneSpec(
    name: String,
    primaryPaths: List<ToraPathData>,
    secondaryPaths: List<ToraPathData> = emptyList(),
    secondaryAlpha: Float = 0.45f,
    viewportSize: Float = 24f
): ToraIconSpec {
    val primary = buildToraVector("${name}Primary", primaryPaths, viewportSize)
    val secondary = if (secondaryPaths.isEmpty()) null else buildToraVector("${name}Secondary", secondaryPaths, viewportSize)
    val compositeBuilder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = viewportSize,
        viewportHeight = viewportSize
    )
    secondaryPaths.forEach { p ->
        compositeBuilder.addPath(
            pathData = PathParser().parsePathString(p.pathData).toNodes(),
            pathFillType = if (p.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = SolidColor(Color.Black),
            fillAlpha = secondaryAlpha
        )
    }
    primaryPaths.forEach { p ->
        compositeBuilder.addPath(
            pathData = PathParser().parsePathString(p.pathData).toNodes(),
            pathFillType = if (p.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = SolidColor(Color.Black),
            fillAlpha = 1f
        )
    }
    return ToraIconSpec(
        primary = primary,
        secondary = secondary,
        vector = compositeBuilder.build()
    )
}

/**
 * Renders a 2-layer Solar Bold Duotone (or custom ToraDS domain) icon.
 * Light mode default: primary #281345, secondary #4625EB at 0.5 alpha.
 * Dark mode default:  primary #E4DBFE, secondary #6F57FF at 0.5 alpha.
 */
@Composable
fun ToraDuotoneIcon(
    icon: ToraIconSpec,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    primaryColor: Color = IrisTheme.colors.content,
    secondaryColor: Color = IrisTheme.colors.accent,
    secondaryAlpha: Float = 0.40f
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        icon.secondary?.let { sec ->
            Image(
                imageVector = sec,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                colorFilter = ColorFilter.tint(secondaryColor.copy(alpha = secondaryAlpha))
            )
        }
        Image(
            imageVector = icon.primary,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(primaryColor)
        )
    }
}

/**
 * Renders a ToraIconSpec in a single calm neutral/semantic tint for chrome controls.
 */
@Composable
fun ToraMonoIcon(
    icon: ToraIconSpec,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    secondaryAlpha: Float = 0.35f
) {
    ToraDuotoneIcon(
        icon = icon,
        contentDescription = contentDescription,
        modifier = modifier,
        size = size,
        primaryColor = tint,
        secondaryColor = tint,
        secondaryAlpha = secondaryAlpha
    )
}
