package com.payalert.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Ocean Blue (#1E6BFB) Primary with Clean White (#FFFFFF) & Soft Blue Ice Canvas
private val OceanLightColorScheme = lightColorScheme(
    primary = OceanBlue,
    onPrimary = Color.White,
    primaryContainer = OceanBlueLight,
    onPrimaryContainer = OceanBlue,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    tertiary = OceanBlueDark,
    background = DarkBackground, // Pure White
    surface = CardBackground, // White
    surfaceVariant = OceanBlueSurface,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder
)

@Composable
fun PayAlertTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.White.toArgb()
            window.navigationBarColor = Color.White.toArgb()
            val insets = WindowCompat.getInsetsController(window, view)
            // Dark icons on white status/navigation bars
            insets.isAppearanceLightStatusBars = true
            insets.isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = OceanLightColorScheme,
        typography = Typography,
        content = content
    )
}
