package com.x2tora.torabox.ui.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x2tora.torabox.R

@Immutable
data class ToraColors(
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val brandPrimary: Color,
    val brandOnPrimary: Color,
    val brandSoft: Color,
    val brandTextOnSoft: Color,
    val iconPrimary: Color,
    val iconSecondary: Color,
    val iconSecondaryAlpha: Float,
    val statusTransit: Color,
    val statusOutForDelivery: Color,
    val statusDelivered: Color,
    val statusError: Color,
    val snackbarBackground: Color,
    val snackbarContent: Color,
    val snackbarAction: Color,
    val badgeAlert: Color,
    val isDark: Boolean
)

val ToraLightColors = ToraColors(
    canvas = Color(0xFFF5F6F8),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFECEFF3),
    border = Color(0x12000000),
    textPrimary = Color(0xFF14161A),
    textSecondary = Color(0xFF525866),
    textMuted = Color(0xFF868E9E),
    brandPrimary = Color(0xFF4625EB),
    brandOnPrimary = Color(0xFFFFFFFF),
    brandSoft = Color(0xFFEFEBFD),
    brandTextOnSoft = Color(0xFF4625EB),
    iconPrimary = Color(0xFF281345),
    iconSecondary = Color(0xFF4625EB),
    iconSecondaryAlpha = 0.5f,
    statusTransit = Color(0xFF2563EB),
    statusOutForDelivery = Color(0xFFD97706),
    statusDelivered = Color(0xFF059669),
    statusError = Color(0xFFDC2626),
    snackbarBackground = Color(0xFF1C1F26),
    snackbarContent = Color(0xFFFFFFFF),
    snackbarAction = Color(0xFFE4DBFE),
    badgeAlert = Color(0xFFDC2626),
    isDark = false
)

val ToraDarkColors = ToraColors(
    canvas = Color(0xFF0F1014),
    surface = Color(0xFF181A20),
    surfaceMuted = Color(0xFF22252E),
    border = Color(0x14FFFFFF),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFFA1A7B5),
    textMuted = Color(0xFF6E7585),
    brandPrimary = Color(0xFF6F57FF),
    brandOnPrimary = Color(0xFFFFFFFF),
    brandSoft = Color(0xFF231E3D),
    brandTextOnSoft = Color(0xFFD5C9FF),
    iconPrimary = Color(0xFFE4DBFE),
    iconSecondary = Color(0xFF6F57FF),
    iconSecondaryAlpha = 0.5f,
    statusTransit = Color(0xFF60A5FA),
    statusOutForDelivery = Color(0xFFFBBF24),
    statusDelivered = Color(0xFF34D399),
    statusError = Color(0xFFF87171),
    snackbarBackground = Color(0xFF272A35),
    snackbarContent = Color(0xFFF3F4F6),
    snackbarAction = Color(0xFFE4DBFE),
    badgeAlert = Color(0xFFEF4444),
    isDark = true
)

val ToraAmoledColors = ToraDarkColors.copy(
    canvas = Color(0xFF000000),
    surface = Color(0xFF101216),
    surfaceMuted = Color(0xFF1A1D24),
    border = Color(0x1AFFFFFF)
)

val WantedSansFamily = FontFamily(
    Font(R.font.wanted_sans_regular, FontWeight.Normal),
    Font(R.font.wanted_sans_medium, FontWeight.Medium),
    Font(R.font.wanted_sans_semibold, FontWeight.SemiBold),
    Font(R.font.wanted_sans_bold, FontWeight.Bold)
)

@Immutable
data class ToraTypography(
    val titleLarge: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    val titleMedium: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    val titleSmall: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.1).sp
    ),
    val bodyLarge: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    val labelLarge: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    val labelMedium: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

object ToraShapes {
    val sheet: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val dialog: Shape = RoundedCornerShape(24.dp)
    val card: Shape = RoundedCornerShape(20.dp)
    val control: Shape = RoundedCornerShape(14.dp)
    val badge: Shape = RoundedCornerShape(10.dp)
}

object ToraSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

object ToraMotion {
    const val FeedbackMs = 150
    const val EnterMs = 220
    const val ExitMs = 180
    val Easing = FastOutSlowInEasing
    val DecelEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
}

val LocalToraColors = staticCompositionLocalOf { ToraLightColors }
val LocalToraTypography = staticCompositionLocalOf { ToraTypography() }
val LocalToraIsDark = compositionLocalOf { false }

object ToraTheme {
    val colors: ToraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalToraColors.current

    val typography: ToraTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalToraTypography.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalToraIsDark.current
}

@Composable
fun ToraTheme(
    darkTheme: Boolean,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = when {
        darkTheme && amoledBlack -> ToraAmoledColors
        darkTheme -> ToraDarkColors
        else -> ToraLightColors
    }
    val typography = ToraTypography()
    CompositionLocalProvider(
        LocalToraColors provides colors,
        LocalToraTypography provides typography,
        LocalToraIsDark provides darkTheme
    ) {
        content()
    }
}
