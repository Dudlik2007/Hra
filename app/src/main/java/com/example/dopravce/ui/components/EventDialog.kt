package com.example.dopravce.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dopravce.model.EventOption
import com.example.dopravce.model.EventSeverity
import com.example.dopravce.model.GameEvent
import com.example.ui.theme.RailwayBlue40
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import java.text.NumberFormat
import java.util.Locale

@Composable
fun EventDialog(
    event: GameEvent,
    onOptionSelected: (Int) -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    Dialog(
        onDismissRequest = { /* Force explicit decision */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("event_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header badge
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val icon = when (event.severity) {
                        EventSeverity.CRITICAL -> Icons.Default.CrisisAlert
                        EventSeverity.WARNING -> Icons.Default.Warning
                        EventSeverity.INFO -> Icons.Default.Info
                    }
                    val tint = when (event.severity) {
                        EventSeverity.CRITICAL -> SignalRed
                        EventSeverity.WARNING -> SignalAmber
                        EventSeverity.INFO -> Color(0xFF38BDF8)
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "MIMOŘÁDNÁ UDÁLOST",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = tint,
                                letterSpacing = 1.2.sp
                            )
                        )
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Location badge
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Místo: ${event.location}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Situation text
                Text(
                    text = event.situation,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Zvolte dispečerské řešení:",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Options list
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    event.options.forEachIndexed { index, option ->
                        EventOptionButton(
                            option = option,
                            numberFormat = numberFormat,
                            onClick = { onOptionSelected(index) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventOptionButton(
    option: EventOption,
    numberFormat: NumberFormat,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_option_${option.optionTitle.take(10)}"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = option.optionTitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = option.description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (option.moneyChange != 0L) {
                    val sign = if (option.moneyChange > 0) "+" else ""
                    val color = if (option.moneyChange > 0) SignalGreen else SignalRed
                    Text(
                        text = "$sign${numberFormat.format(option.moneyChange)} Kč",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                    )
                }
                if (option.reputationChange != 0) {
                    val sign = if (option.reputationChange > 0) "+" else ""
                    Text(
                        text = "Reputace: $sign${option.reputationChange}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (option.reputationChange > 0) SignalGreen else SignalRed
                        )
                    )
                }
            }
        }
    }
}
