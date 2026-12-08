package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7AD2C3),
    onPrimary = Color(0xFF062722),
    primaryContainer = Color(0xFF1B4F47),
    onPrimaryContainer = Color(0xFFD4EAE5),
    secondary = PrismCyan,
    onSecondary = Color(0xFF041A2B),
    secondaryContainer = StudioSurfaceVariantDark,
    onSecondaryContainer = Color(0xFFE2F1EE),
    tertiary = MintSparkleGold,
    onTertiary = Color(0xFF2B1E00),
    background = StudioBgDark,
    onBackground = Color(0xFFECF3F1),
    surface = StudioSurfaceDark,
    onSurface = Color(0xFFECF3F1),
    surfaceVariant = StudioSurfaceVariantDark,
    onSurfaceVariant = Color(0xFF9FB2AE),
    outline = StudioOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = PineTeal,
    onPrimary = Color.White,
    primaryContainer = PineTealLight,
    onPrimaryContainer = PineTealDark,
    secondary = Color(0xFF3C7E74),
    onSecondary = Color.White,
    secondaryContainer = MintSoftTile,
    onSecondaryContainer = MintInkPrimary,
    tertiary = MintSparkleGold,
    onTertiary = Color.White,
    background = MintCanvasBg,
    onBackground = MintInkPrimary,
    surface = MintSurfaceWhite,
    onSurface = MintInkPrimary,
    surfaceVariant = MintSoftTile,
    onSurfaceVariant = MintInkSecondary,
    outline = MintHairline
)

@Composable
fun ColourBoardTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
