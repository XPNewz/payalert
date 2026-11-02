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

// 2-Color Philosophy: Discord Blue (#5865F2) Primary with Clean White (#FFFFFF) Background
private val DiscordLightColorScheme = lightColorScheme(
    primary = DiscordBlue,
    onPrimary = Color.White,
    primaryContainer = SurfaceMuted,
    onPrimaryContainer = DiscordBlue,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    tertiary = NavyPrimaryVariant,
    background = DarkBackground, // Pure White
    surface = CardBackground, // White
    surfaceVariant = SurfaceMuted,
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
        colorScheme = DiscordLightColorScheme,
        typography = Typography,
        content = content
    )
}
