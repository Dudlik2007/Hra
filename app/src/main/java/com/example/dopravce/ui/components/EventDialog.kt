package com.example.dopravce.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import java.text.NumberFormat
import java.util.Locale
import kotlin.random.Random

@Composable
fun EventDialog(
    event: GameEvent,
    onOptionSelected: (Int) -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    // Náhodné proházení možností, aby nejvýhodnější varianta nebyla vždy na prvním místě.
    // Ukládáme původní index, aby se po volbě aplikovaly správné hodnoty v GameViewModel.
    val shuffledOptions = remember(event.id) {
        val random = Random(event.id.hashCode())
        event.options.mapIndexed { originalIndex, option ->
            originalIndex to option
        }.shuffled(random)
    }

    // Stav pro zobrazení vyhodnocení jako okno po kliknutí
    var resolvedChoice by remember { mutableStateOf<Pair<Int, EventOption>?>(null) }

    Dialog(
        onDismissRequest = { /* Vyžadováno explicitní potvrzení */ },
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
                if (resolvedChoice == null) {
                    // === FÁZE 1: ZADÁNÍ UDÁLOSTI A VOLBA ŘEŠENÍ (BEZ PENALIZACÍ) ===

                    // Hlavička události se závažností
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

                    // Kategorie a lokace události
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = event.category.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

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
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Text situace na trati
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

                    // Seznam možností (penalizace i zisky jsou skryté, pořadí je proházené)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        shuffledOptions.forEach { (originalIndex, option) ->
                            EventOptionButton(
                                option = option,
                                onClick = {
                                    // Po kliknutí se otevře okno s výsledkem a dopady
                                    resolvedChoice = originalIndex to option
                                }
                            )
                        }
                    }
                } else {
                    // === FÁZE 2: OKNO S VÝSLEDKEM A VYHODNOCENÍM DOPADŮ ===
                    val (originalIndex, option) = resolvedChoice!!

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SignalGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "VÝSLEDEK ROZHODNUTÍ",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = SignalGreen,
                                    letterSpacing = 1.2.sp
                                )
                            )
                            Text(
                                text = "Zásah dispečinku zaznamenán",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Zvolený postup
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Zvolené řešení:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = option.optionTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Příběhový text vyústění
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = option.resultStoryText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 21.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Dopady dispečerského rozhodnutí:",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Kartičky s konkrétním vyčíslením dopadů
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Finance
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = if (option.moneyChange >= 0) SignalGreen.copy(alpha = 0.12f) else SignalRed.copy(alpha = 0.12f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val sign = if (option.moneyChange > 0) "+" else ""
                                val tint = if (option.moneyChange >= 0) SignalGreen else SignalRed
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$sign${numberFormat.format(option.moneyChange)} Kč",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tint
                                )
                                Text("Finance", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // 2. Reputace
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = if (option.reputationChange >= 0) SignalGreen.copy(alpha = 0.12f) else SignalRed.copy(alpha = 0.12f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val sign = if (option.reputationChange > 0) "+" else ""
                                val tint = if (option.reputationChange >= 0) SignalGreen else SignalRed
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$sign${option.reputationChange}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tint
                                )
                                Text("Reputace", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // 3. Spokojenost
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = if (option.satisfactionChange >= 0) SignalGreen.copy(alpha = 0.12f) else SignalRed.copy(alpha = 0.12f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val sign = if (option.satisfactionChange > 0) "+" else ""
                                val tint = if (option.satisfactionChange >= 0) SignalGreen else SignalRed
                                Icon(
                                    imageVector = Icons.Default.People,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$sign${option.satisfactionChange} %",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tint
                                )
                                Text("Spokojenost", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Potvrzovací tlačítko pro pokračování ve hře
                    Button(
                        onClick = {
                            onOptionSelected(originalIndex)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("event_result_confirm_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = "Rozumím, pokračovat k vyhodnocení kola",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tlačítko volby dispečerského řešení:
 * Penalizace a číselné dopady jsou záměrně skryté, aby se hráč rozhodoval podle reality na trati.
 */
@Composable
private fun EventOptionButton(
    option: EventOption,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            )
        }
    }
}
