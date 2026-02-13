package com.example.pixqandroid.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    // Accents
    primary = PixQTeal,
    secondary = PixQTealDark,
    tertiary = PixQGold,

    // ✅ Wallpaper / canvas
    background = PixQBlack,

    // ✅ Floating cards / sheets
    surface = PixQDarkSurface,
    surfaceVariant = PixQDarkSurfaceVariant,
    outline = PixQDarkOutline,

    // Text / icon colors
    onPrimary = PixQBlack,
    onSecondary = PixQBlack,
    onTertiary = PixQBlack,

    onBackground = PixQDarkOnBackground,
    onSurface = PixQDarkOnSurface,
    onSurfaceVariant = PixQDarkOnSurfaceVariant,

    // Optional but helpful for “soft light”
    inverseSurface = Color(0xFFEDEDED),
    inverseOnSurface = Color(0xFF111827)
)

private val LightColorScheme = lightColorScheme(
    // Accents (still teal/gold, but light UI)
    primary = PixQTealDark,
    secondary = PixQTeal,
    tertiary = PixQGold,

    background = PixQLightBackground,
    surface = PixQLightSurface,
    surfaceVariant = PixQLightSurfaceVariant,
    outline = PixQLightOutline,

    onPrimary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFFFFFFFF),
    onTertiary = Color(0xFF111827),

    onBackground = PixQLightOnBackground,
    onSurface = PixQLightOnSurface,
    onSurfaceVariant = PixQLightOnSurfaceVariant
)

@Composable
fun PixQAndroidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // keeping behavior stable (no dynamic palette surprises)
    content: @Composable () -> Unit
) {
    // keep param used to avoid warnings without changing behavior
    @Suppress("UNUSED_VARIABLE")
    val unusedDynamicColor = dynamicColor

    val scheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        content = content
    )
}
