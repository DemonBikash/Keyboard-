package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = PrismCyan,
    onPrimary = Color(0xFF041A2B),
    primaryContainer = Color(0xFF173154),
    onPrimaryContainer = Color(0xFFD5EFFF),
    secondary = PrismViolet,
    onSecondary = Color(0xFF140D33),
    secondaryContainer = Color(0xFF282356),
    onSecondaryContainer = Color(0xFFE7E2FF),
    tertiary = PrismPink,
    onTertiary = Color(0xFF330624),
    background = StudioBgDark,
    onBackground = Color(0xFFF0F4FF),
    surface = StudioSurfaceDark,
    onSurface = Color(0xFFF0F4FF),
    surfaceVariant = StudioSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFA7B5D1),
    outline = StudioOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = PrismBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFECFF),
    onPrimaryContainer = Color(0xFF0B2C66),
    secondary = PrismViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FF),
    onSecondaryContainer = Color(0xFF281B66),
    tertiary = PrismPink,
    onTertiary = Color.White,
    background = StudioBgLight,
    onBackground = BootInkBlack,
    surface = StudioSurfaceLight,
    onSurface = BootInkBlack,
    surfaceVariant = StudioSurfaceVariantLight,
    onSurfaceVariant = BootSubtleSlate,
    outline = StudioOutlineLight
)

@Composable
fun ColourBoardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
