package com.yige.tablet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val YigeColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Card,
    secondary = Ink2,
    onSecondary = Card,
    background = PageBg,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = FillGray,
    onSurfaceVariant = Ink2,
    outline = LineColor,
    error = DangerText,
)

@Composable
fun YigeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = YigeColorScheme,
        typography = YigeTypography,
        content = content,
    )
}
