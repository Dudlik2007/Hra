package com.example.dopravce.ui.components.minigames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.MinigameScenarios
import com.example.ui.theme.DispatchBorder
import com.example.ui.theme.DispatchCardElevated
import com.example.ui.theme.DispatchCardSurface
import com.example.ui.theme.DispatchTeal
import com.example.ui.theme.DispatchTelemetryStyle
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed

@Composable
fun DiagnosticsMinigame(
    eventId: String,
    onComplete: (Boolean) -> Unit
) {
    val scenario = remember(eventId) {
        MinigameScenarios.createDiagnosticsScenario(eventId)
    }

    var probedIds by remember(eventId) { mutableStateOf(emptySet<String>()) }
    var selectedSequence by remember(eventId) { mutableStateOf(emptyList<String>()) }
    var verdict by remember(eventId) { mutableStateOf<Pair<Boolean, String>?>(null) }

    val remainingProbes = (scenario.maxProbes - probedIds.size).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diagnostics_minigame"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Zadání
        Surface(
            color = DispatchCardSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DispatchBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = scenario.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = DispatchTeal.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Měření: $remainingProbes",
                            style = DispatchTelemetryStyle.copy(fontSize = 13.sp, color = DispatchTeal),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = scenario.brief,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                )
            }
        }

        // Krok 1: Měření podezřelých uzlů
        Text(
            text = "1. Diagnostika uzlů",
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = SignalAmber
            )
        )

        scenario.subsystems.forEach { subsystem ->
            val isProbed = probedIds.contains(subsystem.id)
            val borderColor = when {
                isProbed && subsystem.isFaulty -> SignalRed
                isProbed && !subsystem.isFaulty -> SignalGreen
                else -> DispatchBorder
            }
            Surface(
                color = DispatchCardSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(if (isProbed) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subsystem.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Telemetrie: ${subsystem.telemetrySummary}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        if (isProbed) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subsystem.detailedMeasurement,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (subsystem.isFaulty) SignalRed else SignalGreen
                                )
                            )
                        }
                    }

                    if (!isProbed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (remainingProbes > 0 && verdict == null) {
                                    probedIds = probedIds + subsystem.id
                                }
                            },
                            enabled = remainingProbes > 0 && verdict == null,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("probe_${subsystem.id}"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Změřit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Krok 2: Přesná sekvence opravy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "2. Opravná sekvence (${selectedSequence.size}/${scenario.requiredSequence.size})",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = SignalAmber
                )
            )
            if (selectedSequence.isNotEmpty() && verdict == null) {
                TextButton(
                    onClick = { selectedSequence = emptyList() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Vymazat postup", fontSize = 12.sp)
                }
            }
        }

        // Vybrané pořadí kroků
        Surface(
            color = DispatchCardElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, DispatchBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                scenario.requiredSequence.indices.forEach { stepIdx ->
                    val chosen = selectedSequence.getOrNull(stepIdx)
                    Text(
                        text = "${stepIdx + 1}. ${chosen ?: "— vyberte úkon níže —"}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (chosen != null) FontWeight.Bold else FontWeight.Normal,
                            color = if (chosen != null) DispatchTeal else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }

        // Nabídka úkonů
        if (verdict == null) {
            scenario.actionChoices.forEachIndexed { idx, action ->
                val alreadySelected = selectedSequence.contains(action)
                OutlinedButton(
                    onClick = {
                        if (!alreadySelected && selectedSequence.size < scenario.requiredSequence.size) {
                            selectedSequence = selectedSequence + action
                        }
                    },
                    enabled = !alreadySelected && selectedSequence.size < scenario.requiredSequence.size,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("diag_action_$idx"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = if (alreadySelected) "✓ $action" else "+ $action",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val isExact = selectedSequence == scenario.requiredSequence
                    verdict = if (isExact) {
                        true to "Technický zásah proběhl podle přesného bezpečnostního předpisu."
                    } else {
                        false to "Chybné pořadí úkonů způsobilo aktivaci ochrany a delší výpadek soupravy."
                    }
                },
                enabled = selectedSequence.size == scenario.requiredSequence.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("diag_confirm_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SignalGreen)
            ) {
                Text(
                    text = "Spustit opravnou sekvenci",
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        } else {
            val (success, msg) = verdict!!
            VerdictBanner(
                success = success,
                title = if (success) "Závada úspěšně odstraněna" else "Opravný postup selhal",
                message = msg,
                buttonText = if (success) "Pokračovat k vyhodnocení" else "Uzavřít hlášení (selhání)",
                testTag = "diag_finish_button",
                onConfirm = { onComplete(success) }
            )
        }
    }
}
