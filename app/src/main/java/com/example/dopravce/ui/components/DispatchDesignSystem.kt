package com.example.dopravce.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

// SCADA Telemetry & Console standard design token aliases
val DispatchBackground: Color = DispatchDarkBase
val DispatchDarkNavy: Color = DispatchNavySurface
val DispatchNavy: Color = DispatchPanel
val DispatchConsoleSurface: Color = DispatchCardSurface
val DispatchTextLight: Color = DispatchTextPrimary
val DispatchSubtext: Color = DispatchTextMuted
val DispatchGreen: Color = DispatchStatusPositive
val DispatchAmber: Color = DispatchStatusWarning
val DispatchRed: Color = DispatchStatusCritical

/**
 * Dispatch Badge and Indicator semantic status variants.
 */
enum class DispatchBadgeVariant {
    POSITIVE,
    WARNING,
    CRITICAL,
    INFO,
    NEUTRAL
}

/**
 * DispatchCard - Standard dispatch container surface with crisp borders and rounded corners.
 */
@Composable
fun DispatchCard(
    modifier: Modifier = Modifier,
    shape: Shape = DispatchCardShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    borderWidth: Dp = DispatchDimensions.BorderThin,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.md),
    content: @Composable ColumnScope.() -> Unit
) {
    val borderStroke = borderColor?.let { BorderStroke(borderWidth, it) }
    val baseModifier = modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = baseModifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = borderStroke,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    } else {
        Surface(
            modifier = baseModifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = borderStroke,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * DispatchBadge / StatusBadge - Pill or badge displaying discrete status, state, or category.
 */
@Composable
fun DispatchBadge(
    text: String,
    modifier: Modifier = Modifier,
    variant: DispatchBadgeVariant = DispatchBadgeVariant.NEUTRAL,
    shape: Shape = DispatchBadgeShape,
    icon: ImageVector? = null,
    showIndicator: Boolean = false,
    testTag: String? = null
) {
    val dispatchColors = LocalDispatchColors.current
    val (bgColor, fgColor, strokeColor) = when (variant) {
        DispatchBadgeVariant.POSITIVE -> Triple(
            dispatchColors.positiveSubtle,
            dispatchColors.positive,
            dispatchColors.positive.copy(alpha = 0.35f)
        )
        DispatchBadgeVariant.WARNING -> Triple(
            dispatchColors.warningSubtle,
            dispatchColors.warning,
            dispatchColors.warning.copy(alpha = 0.35f)
        )
        DispatchBadgeVariant.CRITICAL -> Triple(
            dispatchColors.criticalSubtle,
            dispatchColors.critical,
            dispatchColors.critical.copy(alpha = 0.35f)
        )
        DispatchBadgeVariant.INFO -> Triple(
            dispatchColors.infoSubtle,
            dispatchColors.info,
            dispatchColors.info.copy(alpha = 0.35f)
        )
        DispatchBadgeVariant.NEUTRAL -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        )
    }

    Surface(
        color = bgColor,
        contentColor = fgColor,
        shape = shape,
        border = BorderStroke(DispatchDimensions.BorderThin, strokeColor),
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            if (showIndicator) {
                Box(
                    modifier = Modifier
                        .size(DispatchDimensions.StatusIndicatorSize)
                        .clip(CircleShape)
                        .background(fgColor)
                )
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * DispatchStatusIndicator - Circular LED-style dispatch status dot with glow effect.
 */
@Composable
fun DispatchStatusIndicator(
    variant: DispatchBadgeVariant = DispatchBadgeVariant.POSITIVE,
    modifier: Modifier = Modifier,
    size: Dp = DispatchDimensions.StatusIndicatorSize,
    withGlow: Boolean = true
) {
    val dispatchColors = LocalDispatchColors.current
    val (ledColor, glowColor) = when (variant) {
        DispatchBadgeVariant.POSITIVE -> dispatchColors.positive to dispatchColors.positiveSubtle
        DispatchBadgeVariant.WARNING -> dispatchColors.warning to dispatchColors.warningSubtle
        DispatchBadgeVariant.CRITICAL -> dispatchColors.critical to dispatchColors.criticalSubtle
        DispatchBadgeVariant.INFO -> dispatchColors.info to dispatchColors.infoSubtle
        DispatchBadgeVariant.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }

    if (withGlow) {
        Box(
            modifier = modifier
                .size(size + 6.dp)
                .clip(CircleShape)
                .background(glowColor),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(ledColor)
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(ledColor)
        )
    }
}

/**
 * DispatchButton - Primary and tonal action button meeting M3 guidelines and 48.dp touch target.
 */
@Composable
fun DispatchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
    icon: ImageVector? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    ),
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = Shapes.small,
        colors = colors,
        contentPadding = contentPadding,
        modifier = modifier
            .defaultMinSize(minHeight = DispatchDimensions.MinTouchTarget)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
        }
        content()
    }
}

/**
 * DispatchOutlinedButton - Secondary action button with crisp border and 48.dp touch target.
 */
@Composable
fun DispatchOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
    icon: ImageVector? = null,
    border: BorderStroke? = BorderStroke(
        DispatchDimensions.BorderThin,
        if (enabled) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
    ),
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = Shapes.small,
        border = border,
        contentPadding = contentPadding,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .defaultMinSize(minHeight = DispatchDimensions.MinTouchTarget)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
        }
        content()
    }
}

/**
 * DispatchMetricCard - Prominent KPI display for financial figures, passenger counts, and telemetry.
 */
@Composable
fun DispatchMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    badgeText: String? = null,
    badgeVariant: DispatchBadgeVariant = DispatchBadgeVariant.NEUTRAL,
    testTag: String? = null,
    onClick: (() -> Unit)? = null
) {
    DispatchCard(
        modifier = modifier,
        onClick = onClick,
        testTag = testTag,
        contentPadding = PaddingValues(Spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(Shapes.extraSmall)
                            .background(iconTint.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeText != null) {
                DispatchBadge(
                    text = badgeText,
                    variant = badgeVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (unit != null) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

/**
 * DispatchInfoRow - Compact key-value spec row with optional icon and trailing divider.
 */
@Composable
fun DispatchInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    showDivider: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                thickness = DispatchDimensions.BorderThin
            )
        }
    }
}

/**
 * DispatchSectionHeader - Header for sections within a screen or sheet.
 */
@Composable
fun DispatchSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    badgeText: String? = null,
    badgeVariant: DispatchBadgeVariant = DispatchBadgeVariant.INFO,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (badgeText != null) {
                        DispatchBadge(
                            text = badgeText,
                            variant = badgeVariant
                        )
                    }
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (action != null) {
            action()
        }
    }
}

/**
 * DispatchConsoleLed - High-visibility railway signal / OCC telemetry status LED.
 */
@Composable
fun DispatchConsoleLed(
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 10.dp,
    withGlow: Boolean = true
) {
    val glowColor = if (isActive) color.copy(alpha = 0.35f) else Color.Transparent
    val activeColor = if (isActive) color else DispatchBorder.copy(alpha = 0.7f)

    Box(
        modifier = modifier
            .size(if (withGlow) size + 6.dp else size)
            .clip(CircleShape)
            .background(glowColor),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(activeColor)
        )
    }
}

/**
 * DispatchConsoleCard - Dark graphite telemetry console container with crisp technical 1dp border.
 */
@Composable
fun DispatchConsoleCard(
    modifier: Modifier = Modifier,
    shape: Shape = Shapes.medium,
    containerColor: Color = DispatchCardSurface,
    borderColor: Color = DispatchBorder,
    borderWidth: Dp = DispatchDimensions.BorderThin,
    accentStripColor: Color? = null,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.md),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    DispatchCard(
        modifier = modifier,
        shape = shape,
        containerColor = containerColor,
        contentColor = DispatchTextPrimary,
        borderColor = borderColor,
        borderWidth = borderWidth,
        onClick = onClick,
        testTag = testTag,
        contentPadding = PaddingValues(0.dp)
    ) {
        if (accentStripColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(accentStripColor)
            )
        }
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * DispatchConsoleMetricSegment - Tabular SCADA digital telemetry readout.
 */
@Composable
fun DispatchConsoleMetricSegment(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    valueColor: Color = DispatchTextPrimary,
    badgeText: String? = null,
    badgeColor: Color = DispatchTeal,
    icon: ImageVector? = null,
    iconTint: Color = DispatchTeal,
    onClick: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = Shapes.small,
        color = DispatchCardElevated.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, DispatchBorder.copy(alpha = 0.8f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DispatchTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (badgeText != null) {
                    Surface(
                        shape = Shapes.extraSmall,
                        color = badgeColor.copy(alpha = 0.15f),
                        border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = DispatchTextMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}
