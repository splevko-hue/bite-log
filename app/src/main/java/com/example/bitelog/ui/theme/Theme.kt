package com.example.bitelog.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    secondary = Secondary,
    onSecondary = OnBackground,
    tertiary = Tertiary,
    onTertiary = OnBackground,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    error = ErrorAllergy,
    onError = OnBackground,
    // Snackbars use the inverse colors; the Material defaults are light and unreadable here.
    inverseSurface = Color(0xFF2E2E40),
    inverseOnSurface = OnBackground,
    inversePrimary = Primary
)

@Composable
fun BiteLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
