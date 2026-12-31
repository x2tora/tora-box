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
    val surfaceVariant: Color,
    val surfaceField: Color,
    val surfaceGlass: Color,
    val surfaceOverlay: Color,
    val hairlineBorder: Color,
    val hairlineStrong: Color,
    val heroTopHighlight: Color,
    val dividerSubtle: Color,
    val heroGradientTop: Color,
    val heroGradientBottom: Color,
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
    canvas = Color(0xFFF2F1F8),
    surfaceBase = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEEECF7),
    surfaceVariant = Color(0xFFEAE7F5),
    surfaceField = Color(0xFFECEAF6),
    surfaceGlass = Color(0xFFFFFFFF),
    surfaceOverlay = Color(0xFFFFFFFF),
    hairlineBorder = Color(0x0F000000),   // Black @ 6%
    hairlineStrong = Color(0x1A000000),   // Black @ 10%
    heroTopHighlight = Color(0xCCFFFFFF), // White @ 80%
    dividerSubtle = Color(0x0D000000),    // Black @ 5%
    heroGradientTop = Color(0xFFFFFFFF),
    heroGradientBottom = Color(0xFFFAF9FE),
    transit = Color(0xFF6038FF),
    outForDelivery = Color(0xFF9A3412),
    delivered = Color(0xFF166534),
    error = Color(0xFFC2271D),
    accentSoft = Color(0x1A6038FF),
    scannerBackdrop = Color(0xCC1C1C1E),
    tiles = ToraTilePalette(
        blue = Color(0xFF6038FF),
        indigo = Color(0xFF4F46E5),
        emerald = Color(0xFF15803D),
        amber = Color(0xFFC25800),
        cyan = Color(0xFF0E7490),
        neutral = Color(0xFF55506B)
    )
)

internal fun toraIrisDarkColors(amoledBlack: Boolean): ToraIrisColors = ToraIrisColors(
    isDark = true,
    canvas = if (amoledBlack) Color(0xFF000000) else Color(0xFF0B0A14),
    surfaceBase = if (amoledBlack) Color(0xFF161424) else Color(0xFF161425),
    surfaceElevated = if (amoledBlack) Color(0xFF211D35) else Color(0xFF201D34),
    surfaceVariant = if (amoledBlack) Color(0xFF26223D) else Color(0xFF25213B),
    surfaceField = if (amoledBlack) Color(0xFF1A172A) else Color(0xFF191628),
    surfaceGlass = if (amoledBlack) Color(0xFF161424) else Color(0xFF161425),
    surfaceOverlay = if (amoledBlack) Color(0xFF221E36) else Color(0xFF221E36),
    hairlineBorder = if (amoledBlack) Color(0x1AFFFFFF) else Color(0x14FFFFFF),
    hairlineStrong = if (amoledBlack) Color(0x29FFFFFF) else Color(0x24FFFFFF),
    heroTopHighlight = if (amoledBlack) Color(0x29FFFFFF) else Color(0x24FFFFFF),
    dividerSubtle = if (amoledBlack) Color(0x14FFFFFF) else Color(0x12FFFFFF),
    heroGradientTop = if (amoledBlack) Color(0xFF211D35) else Color(0xFF221E38),
    heroGradientBottom = if (amoledBlack) Color(0xFF161424) else Color(0xFF161425),
    transit = if (amoledBlack) Color(0xFFB39FFF) else Color(0xFFAE99FF),
    outForDelivery = Color(0xFFFF9500),
    delivered = Color(0xFF34C759),
    error = Color(0xFFFF6C61),
    accentSoft = if (amoledBlack) Color(0x2E6F4EF5) else Color(0x2E6B4AEF),
    scannerBackdrop = Color(0xB8181A20),
    tiles = ToraTilePalette(
        blue = if (amoledBlack) Color(0xFF6F4EF5) else Color(0xFF6B4AEF),
        indigo = Color(0xFF5E5CE6),
        emerald = Color(0xFF15803D),
        amber = Color(0xFFC25800),
        cyan = Color(0xFF0E7490),
        neutral = if (amoledBlack) Color(0xFF4F4A66) else Color(0xFF585370)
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
