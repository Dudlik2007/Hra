package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SignalAmber,
    onPrimary = RailwayNavyDark,
    primaryContainer = RailwayNavyCard,
    onPrimaryContainer = SignalAmberLight,
    secondary = RailwayBlue80,
    onSecondary = RailwayNavyDark,
    secondaryContainer = RailwayBlue40,
    onSecondaryContainer = RailwayBlue90,
    tertiary = SignalGreen,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = SignalGreenLight,
    background = RailwayNavyDark,
    onBackground = SteelGray90,
    surface = RailwayNavySurface,
    onSurface = SteelGray90,
    surfaceVariant = RailwayNavyCard,
    onSurfaceVariant = SteelGray80,
    error = SignalRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = RailwayBlue40,
    onPrimary = Color.White,
    primaryContainer = RailwayBlue90,
    onPrimaryContainer = RailwayBlue40,
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = SignalAmberLight,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = Color(0xFF047857),
    onTertiary = Color.White,
    tertiaryContainer = SignalGreenLight,
    onTertiaryContainer = Color(0xFF064E3B),
    background = SteelGray90,
    onBackground = SteelGray10,
    surface = Color.White,
    onSurface = SteelGray10,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = SteelGray40,
    error = SignalRed,
    onError = Color.White
)

@Composable
fun DopravceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Use our handcrafted railway palette by default
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> DarkColorScheme // Railway dispatcher view looks great in rich dark mode by default
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
