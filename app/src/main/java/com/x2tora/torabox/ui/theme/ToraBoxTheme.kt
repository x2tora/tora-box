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
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.x2tora.torabox.R
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.ui.theme.iris.LocalToraIrisColors
import com.x2tora.torabox.ui.theme.iris.LocalToraIrisMotion
import com.x2tora.torabox.ui.theme.iris.LocalToraIrisShapes
import com.x2tora.torabox.ui.theme.iris.LocalToraIrisSpacing
import com.x2tora.torabox.ui.theme.iris.LocalToraIrisTypography
import com.x2tora.torabox.ui.theme.iris.ToraIrisMotionDefaults
import com.x2tora.torabox.ui.theme.iris.ToraIrisShapesDefaults
import com.x2tora.torabox.ui.theme.iris.ToraIrisSpacingDefaults
import com.x2tora.torabox.ui.theme.iris.ToraIrisTypographyDefaults
import com.x2tora.torabox.ui.theme.iris.toraIrisDarkColors
import com.x2tora.torabox.ui.theme.iris.toraIrisLightColors
import dev.irisui.core.IrisColors
import dev.irisui.core.IrisTypography
import dev.irisui.core.irisDarkColors
import dev.irisui.core.irisLightColors
import dev.irisui.ui.IrisApp

val LocalIsDarkTheme = compositionLocalOf { false }
val LocalWideDualLayoutEnabled = compositionLocalOf { true }

val WantedSansFamily = FontFamily(
    Font(
        resId = R.font.wanted_sans_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.wanted_sans_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.wanted_sans_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.wanted_sans_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@Immutable
data class ToraStatusColors(
    val transit: Color,
    val outForDelivery: Color,
    val delivered: Color,
    val error: Color,
    val accentSoft: Color
)

private val DefaultLightIris = toraIrisLightColors()
private val LightStatusColors = ToraStatusColors(
    transit = DefaultLightIris.transit,
    outForDelivery = DefaultLightIris.outForDelivery,
    delivered = DefaultLightIris.delivered,
    error = DefaultLightIris.error,
    accentSoft = DefaultLightIris.accentSoft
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

    val toraColors = remember(effectiveDark, amoledBlack) {
        if (effectiveDark) toraIrisDarkColors(amoledBlack) else toraIrisLightColors()
    }
    val irisColors = remember(toraColors, amoledBlack) {
        val base = if (toraColors.isDark) irisDarkColors() else irisLightColors()
        val accent = when {
            !toraColors.isDark -> Color(0xFF6038FF)
            amoledBlack -> Color(0xFF6F4EF5)
            else -> Color(0xFF6B4AEF)
        }
        val accentText = when {
            !toraColors.isDark -> Color(0xFF522CE8)
            amoledBlack -> Color(0xFFB39FFF)
            else -> Color(0xFFAE99FF)
        }
        IrisColors(
            isDark = base.isDark,
            background = toraColors.canvas,
            surface = toraColors.surfaceBase,
            surfaceElevated = toraColors.surfaceElevated,
            surfaceVariant = toraColors.surfaceVariant,
            field = toraColors.surfaceField,
            glass = toraColors.surfaceGlass,
            sheet = toraColors.surfaceOverlay,
            dialog = toraColors.surfaceOverlay,
            content = base.content,
            contentSecondary = base.contentSecondary,
            contentTertiary = base.contentTertiary,
            divider = toraColors.dividerSubtle,
            accent = accent,
            onAccent = base.onAccent,
            destructive = base.destructive,
            switchTrackOff = base.switchTrackOff,
            pressOverlay = base.pressOverlay,
            scrim = base.scrim,
            rimHighlight = toraColors.heroTopHighlight,
            rimShade = toraColors.hairlineBorder,
            accentText = accentText,
            contentVariant = base.contentVariant,
            contentSecondaryVariant = base.contentSecondaryVariant,
            contentQuaternary = base.contentQuaternary,
            trackEmpty = if (toraColors.isDark) Color(0x29FFFFFF) else Color(0x26000000),
            anchorHighlight = base.anchorHighlight,
            destructiveContainer = base.destructiveContainer
        )
    }
    val statusColors = remember(toraColors) {
        ToraStatusColors(
            transit = toraColors.transit,
            outForDelivery = toraColors.outForDelivery,
            delivered = toraColors.delivered,
            error = toraColors.error,
            accentSoft = toraColors.accentSoft
        )
    }
    val typography = rememberToraIrisTypography()

    CompositionLocalProvider(
        LocalIsDarkTheme provides effectiveDark,
        LocalToraStatusColors provides statusColors,
        LocalToraIrisColors provides toraColors,
        LocalToraIrisShapes provides ToraIrisShapesDefaults,
        LocalToraIrisTypography provides ToraIrisTypographyDefaults,
        LocalToraIrisSpacing provides ToraIrisSpacingDefaults,
        LocalToraIrisMotion provides ToraIrisMotionDefaults
    ) {
        IrisApp(
            darkTheme = effectiveDark,
            colors = irisColors,
            typography = typography,
            content = content
        )
    }
}
