package com.x2tora.torabox.ui.theme.iris

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x2tora.torabox.ui.theme.WantedSansFamily
import dev.irisui.core.SmoothPillShape
import dev.irisui.core.SmoothRoundedCornerShape

/**
 * Adaptive Aquamorphic tile colors used by grouped Settings icons and category badges.
 */
@Immutable
data class ToraTilePalette(
    val blue: Color,
    val indigo: Color,
    val emerald: Color,
    val amber: Color,
    val cyan: Color,
    val neutral: Color
)

/**
 * Five-tier Aquamorphic surface and hairline color hierarchy (Dark-mode first, Light adaptive).
 */
@Immutable
data class ToraIrisColors(
    val isDark: Boolean,
    val canvas: Color,
    val surfaceBase: Color,
    val surfaceElevated: Color,
    val surfaceGlass: Color,
    val surfaceOverlay: Color,
    val hairlineBorder: Color,
    val hairlineStrong: Color,
    val heroTopHighlight: Color,
    val dividerSubtle: Color,
    val transit: Color,
    val outForDelivery: Color,
    val delivered: Color,
    val error: Color,
    val accentSoft: Color,
    val scannerBackdrop: Color,
    val tiles: ToraTilePalette
) {
    fun ambientGlow(tint: Color): Color =
        tint.copy(alpha = if (isDark) 0.16f else 0.09f)
}

internal fun toraIrisLightColors(): ToraIrisColors = ToraIrisColors(
    isDark = false,
    canvas = Color(0xFFF2F3F6),
    surfaceBase = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF8F9FB),
    surfaceGlass = Color(0xCCFDFEFF),
    surfaceOverlay = Color(0xFFF7F8FA),
    hairlineBorder = Color(0x0F000000),   // Black @ 6%
    hairlineStrong = Color(0x1A000000),   // Black @ 10%
    heroTopHighlight = Color(0xD9FFFFFF), // White @ 85%
    dividerSubtle = Color(0x0D000000),    // Black @ 5%
    transit = Color(0xFF0080FF),
    outForDelivery = Color(0xFFE68A00),
    delivered = Color(0xFF00A859),
    error = Color(0xFFDB382C),
    accentSoft = Color(0x1A0080FF),
    scannerBackdrop = Color(0xCC1C1C1E),
    tiles = ToraTilePalette(
        blue = Color(0xFF007AFF),
        indigo = Color(0xFF5856D6),
        emerald = Color(0xFF1F9D57),
        amber = Color(0xFFE68A00),
        cyan = Color(0xFF1294B8),
        neutral = Color(0xFF63666D)
    )
)

internal fun toraIrisDarkColors(amoledBlack: Boolean): ToraIrisColors = ToraIrisColors(
    isDark = true,
    canvas = if (amoledBlack) Color(0xFF000000) else Color(0xFF0D0E12),
    surfaceBase = if (amoledBlack) Color(0xFF141519) else Color(0xFF17181E),
    surfaceElevated = if (amoledBlack) Color(0xFF1E2027) else Color(0xFF22242C),
    surfaceGlass = Color(0xB81B1D24),
    surfaceOverlay = Color(0xFF1A1C22),
    hairlineBorder = Color(0x17FFFFFF),   // White @ 9%
    hairlineStrong = Color(0x26FFFFFF),   // White @ 15%
    heroTopHighlight = Color(0x29FFFFFF), // White @ 16%
    dividerSubtle = Color(0x12FFFFFF),    // White @ 7%
    transit = Color(0xFF428AF7),
    outForDelivery = Color(0xFFFFB020),
    delivered = Color(0xFF34D399),
    error = Color(0xFFFF6C61),
    accentSoft = Color(0x2E1A8CFF),
    scannerBackdrop = Color(0xB8181A20),
    tiles = ToraTilePalette(
        blue = Color(0xFF2B8AFF),
        indigo = Color(0xFF6E6BE8),
        emerald = Color(0xFF2BB673),
        amber = Color(0xFFF59E20),
        cyan = Color(0xFF34B5D9),
        neutral = Color(0xFF6C7078)
    )
)

/**
 * Continuous-curvature (Squircle) shape scale with concentric nested radius helpers.
 */
@Immutable
data class ToraIrisShapes(
    val xs: Shape = SmoothRoundedCornerShape(8.dp, smoothing = 0.55f),
    val sm: Shape = SmoothRoundedCornerShape(12.dp, smoothing = 0.55f),
    val md: Shape = SmoothRoundedCornerShape(16.dp, smoothing = 0.55f),
    val lg: Shape = SmoothRoundedCornerShape(20.dp, smoothing = 0.55f),
    val xl: Shape = SmoothRoundedCornerShape(28.dp, smoothing = 0.55f),
    val pill: Shape = SmoothPillShape(),
    val nestedCard16: Shape = SmoothRoundedCornerShape(8.dp, smoothing = 0.55f),
    val nestedCard12: Shape = SmoothRoundedCornerShape(8.dp, smoothing = 0.55f),
    val nestedHero16: Shape = SmoothRoundedCornerShape(12.dp, smoothing = 0.55f),
    val nestedHero12: Shape = SmoothRoundedCornerShape(16.dp, smoothing = 0.55f)
) {
    /** Inner Radius = max(6.dp, Outer Radius - Padding) */
    fun nested(outerRadius: Dp, padding: Dp): Shape =
        SmoothRoundedCornerShape((outerRadius - padding).coerceAtLeast(6.dp), smoothing = 0.55f)
}

/**
 * WantedSans-based semantic typography scale with built-in tabular numeral (`tnum`) variants.
 */
@Immutable
data class ToraIrisTypography(
    val display: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    val titleLarge: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    val titleMedium: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    val body: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Medium
    ),
    val bodySmall: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    val label: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    val captionStrong: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    val micro: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold
    ),
    val numericDisplay: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    val numericTitle: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    ),
    val numericBody: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    val numericCaption: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    val numericMicro: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    )
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * Strict 4dp-grid spacing tokens.
 */
@Immutable
data class ToraIrisSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val screenHorizontal: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val heroPadding: Dp = 20.dp,
    val sectionGap: Dp = 12.dp
)

/**
 * Physics-based spring tokens replacing rigid duration tweens.
 */
@Immutable
data class ToraIrisMotion(
    val snappyFloat: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 680f),
    val smoothFloat: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.86f, stiffness = 380f),
    val bouncyFloat: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.58f, stiffness = 340f),
    val snappyIntSize: FiniteAnimationSpec<IntSize> = spring(dampingRatio = 0.72f, stiffness = 680f),
    val smoothIntSize: FiniteAnimationSpec<IntSize> = spring(dampingRatio = 0.86f, stiffness = 380f),
    val snappyIntOffset: FiniteAnimationSpec<IntOffset> = spring(dampingRatio = 0.72f, stiffness = 680f),
    val smoothIntOffset: FiniteAnimationSpec<IntOffset> = spring(dampingRatio = 0.86f, stiffness = 380f),
    val bouncyIntOffset: FiniteAnimationSpec<IntOffset> = spring(dampingRatio = 0.58f, stiffness = 340f),
    val snappyColor: FiniteAnimationSpec<Color> = spring(dampingRatio = 0.72f, stiffness = 680f),
    val smoothColor: FiniteAnimationSpec<Color> = spring(dampingRatio = 0.86f, stiffness = 380f)
)

internal val ToraIrisMotionDefaults = ToraIrisMotion()
internal val ToraIrisShapesDefaults = ToraIrisShapes()
internal val ToraIrisTypographyDefaults = ToraIrisTypography()
internal val ToraIrisSpacingDefaults = ToraIrisSpacing()

val LocalToraIrisColors = staticCompositionLocalOf { toraIrisLightColors() }
val LocalToraIrisShapes = staticCompositionLocalOf { ToraIrisShapesDefaults }
val LocalToraIrisTypography = staticCompositionLocalOf { ToraIrisTypographyDefaults }
val LocalToraIrisSpacing = staticCompositionLocalOf { ToraIrisSpacingDefaults }
val LocalToraIrisMotion = staticCompositionLocalOf { ToraIrisMotionDefaults }

object ToraIrisTheme {
    val colors: ToraIrisColors
        @Composable
        @ReadOnlyComposable
        get() = LocalToraIrisColors.current

    val shapes: ToraIrisShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalToraIrisShapes.current

    val typography: ToraIrisTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalToraIrisTypography.current

    val spacing: ToraIrisSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalToraIrisSpacing.current

    val motion: ToraIrisMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalToraIrisMotion.current
}
