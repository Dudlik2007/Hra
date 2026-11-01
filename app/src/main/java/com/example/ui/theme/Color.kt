package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ============================================================================
// Modern Railway Palette (Existing tokens preserved for full compatibility)
// ============================================================================
val RailwayBlue90 = Color(0xFFD6E4FF)
val RailwayBlue80 = Color(0xFFADC8FF)
val RailwayBlue40 = Color(0xFF0F3A66)
val RailwayNavyDark = Color(0xFF0A192F)
val RailwayNavySurface = Color(0xFF132238)
val RailwayNavyCard = Color(0xFF1A2C46)

val SignalAmber = Color(0xFFF59E0B)
val SignalAmberLight = Color(0xFFFDE68A)
val SignalGreen = Color(0xFF10B981)
val SignalGreenLight = Color(0xFFA7F3D0)
val SignalRed = Color(0xFFE11D48)
val SignalRedLight = Color(0xFFFECDD3)

val SteelGray10 = Color(0xFF0F172A)
val SteelGray20 = Color(0xFF1E293B)
val SteelGray40 = Color(0xFF334155)
val SteelGray60 = Color(0xFF64748B)
val SteelGray80 = Color(0xFFCBD5E1)
val SteelGray90 = Color(0xFFF1F5F9)

val TrackBrown = Color(0xFF8B5E3C)
val Motor810Red = Color(0xFFDC2626)
val Motor810Cream = Color(0xFFFEF3C7)

// Module Brand Colors (perfectly matched with Tutorial and Navigation)
val ModuleDepotColor = Color(0xFF1D4ED8)        // Vozové depo - Railway Blue
val ModulePersonnelColor = Color(0xFF7C3AED)    // Čety a personál - Royal Purple
val ModuleRoutesColor = Color(0xFF059669)       // Linky a soutěže - Emerald Green
val ModuleFinanceColor = Color(0xFFB45309)      // Finance a palivo - Amber Brown
val ModuleOfficeColor = Color(0xFF334155)       // Drážní úřad - Slate Gray
val ModuleLeaderboardColor = Color(0xFFD97706)  // Žebříček dopravců - Trophy Gold
val ModuleDispatchColor = Color(0xFFF59E0B)     // Dispečink - Signal Amber

// ============================================================================
// Unified Railway Dispatch Design System Tokens (Fáze 1)
// ============================================================================

// Base dark blue & deep graphite tones
val DispatchDarkBase = Color(0xFF0A192F)
val DispatchNavySurface = Color(0xFF0F172A)
val DispatchPanel = Color(0xFF132238)
val DispatchCardSurface = Color(0xFF1E293B)
val DispatchCardElevated = Color(0xFF24334B)
val DispatchBorder = Color(0xFF334155)
val DispatchBorderSubtle = Color(0x3364748B)

// Active & Positive states (turquoise / emerald green)
val DispatchStatusPositive = Color(0xFF10B981)
val DispatchStatusPositiveSubtle = Color(0x2610B981)
val DispatchEmerald = Color(0xFF059669)
val DispatchTeal = Color(0xFF06B6D4)
val DispatchMint = Color(0xFF34D399)

// Warnings & Alerts (signal amber / orange)
val DispatchStatusWarning = Color(0xFFF59E0B)
val DispatchStatusWarningSubtle = Color(0x26F59E0B)
val DispatchAmberDark = Color(0xFFD97706)
val DispatchAmberLight = Color(0xFFFDE68A)

// Errors & Critical states (signal red / rose)
val DispatchStatusCritical = Color(0xFFEF4444)
val DispatchStatusCriticalSubtle = Color(0x26EF4444)
val DispatchRose = Color(0xFFE11D48)
val DispatchRedLight = Color(0xFFFECDD3)

// Information & Active telemetry
val DispatchStatusInfo = Color(0xFF0284C7)
val DispatchStatusInfoSubtle = Color(0x260284C7)
val DispatchAzure = Color(0xFF38BDF8)

// High-contrast, accessible typography text colors
val DispatchTextPrimary = Color(0xFFF8FAFC)
val DispatchTextSecondary = Color(0xFFCBD5E1)
val DispatchTextMuted = Color(0xFF94A3B8)
val DispatchTextInverse = Color(0xFF0F172A)

/**
 * Semantic Dispatch Design System Color Palette for dispatch components.
 */
@Immutable
data class DispatchSemanticColors(
    val surfaceBase: Color = DispatchDarkBase,
    val surfacePanel: Color = DispatchPanel,
    val surfaceCard: Color = DispatchCardSurface,
    val surfaceCardElevated: Color = DispatchCardElevated,
    val border: Color = DispatchBorder,
    val borderSubtle: Color = DispatchBorderSubtle,
    val positive: Color = DispatchStatusPositive,
    val positiveSubtle: Color = DispatchStatusPositiveSubtle,
    val warning: Color = DispatchStatusWarning,
    val warningSubtle: Color = DispatchStatusWarningSubtle,
    val critical: Color = DispatchStatusCritical,
    val criticalSubtle: Color = DispatchStatusCriticalSubtle,
    val info: Color = DispatchStatusInfo,
    val infoSubtle: Color = DispatchStatusInfoSubtle,
    val textPrimary: Color = DispatchTextPrimary,
    val textSecondary: Color = DispatchTextSecondary,
    val textMuted: Color = DispatchTextMuted,
    val accentAzure: Color = DispatchAzure
)

val LocalDispatchColors = staticCompositionLocalOf { DispatchSemanticColors() }
