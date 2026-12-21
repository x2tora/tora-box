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
    canvas = Color(0xFFF2F4F6),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF0F2F5),
    border = Color(0x140F172A),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF6B7280),
    brandPrimary = Color(0xFF2563EB),
    brandOnPrimary = Color(0xFFFFFFFF),
    brandSoft = Color(0xFFEFF6FF),
    brandTextOnSoft = Color(0xFF1D4ED8),
    iconPrimary = Color(0xFF1E293B),
    iconSecondary = Color(0xFF2563EB),
    iconSecondaryAlpha = 0.42f,
    statusTransit = Color(0xFF2563EB),
    statusOutForDelivery = Color(0xFFD97706),
    statusDelivered = Color(0xFF059669),
    statusError = Color(0xFFDC2626),
    snackbarBackground = Color(0xFF111827),
    snackbarContent = Color(0xFFFFFFFF),
    snackbarAction = Color(0xFF93C5FD),
    badgeAlert = Color(0xFFDC2626),
    isDark = false
)

val ToraDarkColors = ToraColors(
    canvas = Color(0xFF0B0D11),
    surface = Color(0xFF161922),
    surfaceMuted = Color(0xFF202430),
    border = Color(0x1CFFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFB4BCCB),
    textMuted = Color(0xFF8892A4),
    brandPrimary = Color(0xFF3B82F6),
    brandOnPrimary = Color(0xFFFFFFFF),
    brandSoft = Color(0xFF172554),
    brandTextOnSoft = Color(0xFF93C5FD),
    iconPrimary = Color(0xFFE2E8F0),
    iconSecondary = Color(0xFF60A5FA),
    iconSecondaryAlpha = 0.45f,
    statusTransit = Color(0xFF60A5FA),
    statusOutForDelivery = Color(0xFFFBBF24),
    statusDelivered = Color(0xFF34D399),
    statusError = Color(0xFFF87171),
    snackbarBackground = Color(0xFF242938),
    snackbarContent = Color(0xFFF8FAFC),
    snackbarAction = Color(0xFF93C5FD),
    badgeAlert = Color(0xFFEF4444),
    isDark = true
)

val ToraAmoledColors = ToraDarkColors.copy(
    canvas = Color(0xFF000000),
    surface = Color(0xFF11131A),
    surfaceMuted = Color(0xFF1B1F2A),
    border = Color(0x22FFFFFF)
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
        fontSize = 28.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.5).sp
    ),
    val titleMedium: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    val titleSmall: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.5.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    val bodyLarge: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.1).sp
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 21.sp
    ),
    val labelLarge: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 20.sp
    ),
    val labelMedium: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = WantedSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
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
