package com.x2tora.torabox.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.x2tora.torabox.R
import com.x2tora.torabox.model.ThemeOption
import dev.irisui.core.IrisTypography
import dev.irisui.core.irisDarkColors
import dev.irisui.core.irisLightColors
import dev.irisui.ui.IrisApp

val LocalIsDarkTheme = compositionLocalOf { false }
val LocalWideDualLayoutEnabled = compositionLocalOf { false }

val WantedSansFamily = FontFamily(
    Font(R.font.wanted_sans_regular, FontWeight.Normal),
    Font(R.font.wanted_sans_medium, FontWeight.Medium),
    Font(R.font.wanted_sans_semibold, FontWeight.SemiBold),
    Font(R.font.wanted_sans_bold, FontWeight.Bold)
)

@Immutable
data class ToraStatusColors(
    val transit: Color,
    val outForDelivery: Color,
    val delivered: Color,
    val error: Color,
    val accentSoft: Color
)

private val LightStatusColors = ToraStatusColors(
    transit = Color(0xFF0080FF),
    outForDelivery = Color(0xFFE68A00),
    delivered = Color(0xFF00A859),
    error = Color(0xFFDB382C),
    accentSoft = Color(0x1A0080FF)
)

private val DarkStatusColors = ToraStatusColors(
    transit = Color(0xFF428AF7),
    outForDelivery = Color(0xFFFFB020),
    delivered = Color(0xFF34D399),
    error = Color(0xFFFF6C61),
    accentSoft = Color(0x2E1A8CFF)
)

val LocalToraStatusColors = staticCompositionLocalOf { LightStatusColors }

object ToraStatusTheme {
    val colors: ToraStatusColors
        @Composable
        @ReadOnlyComposable
        get() = LocalToraStatusColors.current
}

@Composable
private fun rememberToraIrisTypography(): IrisTypography = remember {
    val base = IrisTypography()
    IrisTypography(
        largeTitle = base.largeTitle.copy(fontFamily = WantedSansFamily),
        largeTitleXL = base.largeTitleXL.copy(fontFamily = WantedSansFamily),
        numeric = base.numeric.copy(fontFamily = WantedSansFamily),
        subtitleSmall = base.subtitleSmall.copy(fontFamily = WantedSansFamily),
        title = base.title.copy(fontFamily = WantedSansFamily),
        dialogTitle = base.dialogTitle.copy(fontFamily = WantedSansFamily),
        topBarTitle = base.topBarTitle.copy(fontFamily = WantedSansFamily),
        headline = base.headline.copy(fontFamily = WantedSansFamily),
        body = base.body.copy(fontFamily = WantedSansFamily),
        bodySmall = base.bodySmall.copy(fontFamily = WantedSansFamily),
        subtitle = base.subtitle.copy(fontFamily = WantedSansFamily),
        label = base.label.copy(fontFamily = WantedSansFamily),
        button = base.button.copy(fontFamily = WantedSansFamily),
        tabLabel = base.tabLabel.copy(fontFamily = WantedSansFamily),
        chip = base.chip.copy(fontFamily = WantedSansFamily),
        menuItem = base.menuItem.copy(fontFamily = WantedSansFamily),
        sectionHeader = base.sectionHeader.copy(fontFamily = WantedSansFamily),
        caption = base.caption.copy(fontFamily = WantedSansFamily)
    )
}

@Composable
fun ToraBoxTheme(
    themeOption: ThemeOption,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (themeOption) {
        ThemeOption.SYSTEM -> systemDark
        ThemeOption.LIGHT -> false
        ThemeOption.DARK -> true
    }

    val irisColors = remember(effectiveDark, amoledBlack) {
        when {
            !effectiveDark -> irisLightColors()
            amoledBlack -> irisDarkColors()
            else -> irisDarkColors().copy(background = Color(0xFF0E0E10))
        }
    }
    val statusColors = if (effectiveDark) DarkStatusColors else LightStatusColors
    val typography = rememberToraIrisTypography()

    CompositionLocalProvider(
        LocalIsDarkTheme provides effectiveDark,
        LocalToraStatusColors provides statusColors
    ) {
        IrisApp(
            darkTheme = effectiveDark,
            colors = irisColors,
            typography = typography,
            content = content
        )
    }
}
