package com.example.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ============================================================================
// Railway Dispatch System Spacing & Dimensions
// Strictly adheres to Material Design 3 and Android 8.dp spacing grid
// ============================================================================

object Spacing {
    /** 2.dp - Micro spacing, badge internal padding, LED offsets */
    val xxs: Dp = 2.dp

    /** 4.dp - Tight item separation, icon-text gap */
    val xs: Dp = 4.dp

    /** 6.dp - Badge padding, compact row gap */
    val s6: Dp = 6.dp

    /** 8.dp - Standard component internal spacing */
    val sm: Dp = 8.dp

    /** 12.dp - Card internal padding, medium gaps */
    val md: Dp = 12.dp

    /** 16.dp - Standard container margin & list item padding */
    val lg: Dp = 16.dp

    /** 20.dp - Dialog padding, prominent gaps */
    val xl20: Dp = 20.dp

    /** 24.dp - Screen edge padding on tablets, major section breaks */
    val xl: Dp = 24.dp

    /** 32.dp - Major layout breaks, hero headers */
    val xxl: Dp = 32.dp
}

object DispatchDimensions {
    /** Mandatory Android minimum interactive touch target size (48.dp) */
    val MinTouchTarget: Dp = 48.dp

    /** Standard button height */
    val ButtonHeight: Dp = 44.dp

    /** Compact action button height */
    val CompactButtonHeight: Dp = 36.dp

    /** Subtle border stroke for dispatch cards & panels */
    val BorderThin: Dp = 1.dp

    /** Accent or focused border stroke */
    val BorderFocused: Dp = 2.dp

    /** Status indicator LED dot diameter */
    val StatusIndicatorSize: Dp = 8.dp

    /** Status indicator with glow container */
    val StatusIndicatorGlowSize: Dp = 14.dp

    /** Standard card elevation */
    val CardElevation: Dp = 2.dp

    /** Maximum content width for tablet / expanded layouts */
    val MaxContentWidth: Dp = 720.dp
}
