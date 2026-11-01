package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
    outline = SteelGray40,
    outlineVariant = Color(0x3364748B),
    error = SignalRed,
    onError = Color.White,
    errorContainer = Color(0x26EF4444),
    onErrorContainer = SignalRedLight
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
    outline = SteelGray60,
    outlineVariant = Color(0xFFCBD5E1),
    error = SignalRed,
    onError = Color.White,
    errorContainer = Color(0x26EF4444),
    onErrorContainer = SignalRed
)

@Composable
fun DopravceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Handcrafted railway dispatch palette preferred by default
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val dispatchColors = if (darkTheme) {
        DispatchSemanticColors()
    } else {
        DispatchSemanticColors(
            surfaceBase = SteelGray90,
            surfacePanel = Color.White,
            surfaceCard = Color.White,
            surfaceCardElevated = Color(0xFFF8FAFC),
            border = Color(0xFFCBD5E1),
            borderSubtle = Color(0xFFE2E8F0),
            positive = Color(0xFF059669),
            positiveSubtle = Color(0x1A059669),
            warning = Color(0xFFD97706),
            warningSubtle = Color(0x1AD97706),
            critical = Color(0xFFDC2626),
            criticalSubtle = Color(0x1ADC2626),
            info = Color(0xFF0284C7),
            infoSubtle = Color(0x1A0284C7),
            textPrimary = SteelGray10,
            textSecondary = SteelGray40,
            textMuted = SteelGray60,
            accentAzure = Color(0xFF0284C7)
        )
    }

    CompositionLocalProvider(
        LocalDispatchColors provides dispatchColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
