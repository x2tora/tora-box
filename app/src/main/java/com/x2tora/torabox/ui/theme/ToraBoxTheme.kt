package com.x2tora.torabox.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.ui.designsystem.ToraTheme

val LocalIsDarkTheme = compositionLocalOf { false }
val LocalWideDualLayoutEnabled = compositionLocalOf { false }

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

    CompositionLocalProvider(LocalIsDarkTheme provides effectiveDark) {
        ToraTheme(darkTheme = effectiveDark, amoledBlack = amoledBlack) {
            content()
        }
    }
}
