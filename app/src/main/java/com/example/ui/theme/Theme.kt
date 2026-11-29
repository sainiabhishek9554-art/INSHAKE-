package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val InshakeDarkColorScheme = darkColorScheme(
    primary = OrangeShade4Vibrant,
    onPrimary = CyberBlack,
    primaryContainer = OrangeShade1Dark,
    onPrimaryContainer = OrangeShade6Light,
    secondary = OrangeShade5Bright,
    onSecondary = CyberBlack,
    secondaryContainer = OrangeShade2Deep,
    onSecondaryContainer = OrangeShade5Bright,
    tertiary = OrangeShade3Rich,
    onTertiary = CyberBlack,
    background = CyberBlack,
    onBackground = CyberTextPrimary,
    surface = CyberDarkSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberCardSurface,
    onSurfaceVariant = CyberTextSecondary,
    outline = CyberCardBorder,
    error = Color(0xFFFF453A),
    onError = Color.White
)

@Composable
fun InshakeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = InshakeDarkColorScheme,
        typography = Typography,
        content = content
    )
}
