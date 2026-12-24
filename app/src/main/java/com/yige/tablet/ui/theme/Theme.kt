package com.yige.tablet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

@Composable
fun YigeTheme(
    darkTheme: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    YigePaletteState.dark = darkTheme
    val scheme = if (darkTheme) {
        darkColorScheme(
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
    } else {
        lightColorScheme(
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
    }
    // 在系统字体缩放基础上再乘以档位倍率，所有以 sp 声明的字号与行高同步放大
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * fontScale.coerceIn(1f, 1.4f)),
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = YigeTypography,
            content = content,
        )
    }
}
