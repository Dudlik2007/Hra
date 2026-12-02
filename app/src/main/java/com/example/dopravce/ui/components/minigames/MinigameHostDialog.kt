package com.example.dopravce.ui.components.minigames

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRailway
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dopravce.model.EventOption
import com.example.dopravce.model.GameEvent
import com.example.dopravce.model.MinigameType
import com.example.dopravce.model.RailwayRoute
import com.example.ui.theme.DispatchBorder
import com.example.ui.theme.DispatchDarkBase
import com.example.ui.theme.DispatchPanel
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalRed

@Composable
fun MinigameHostDialog(
    event: GameEvent,
    option: EventOption,
    route: RailwayRoute?,
    onCompleted: (succeeded: Boolean) -> Unit
) {
    val minigameType = option.minigameType ?: return
    var showForfeitConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { showForfeitConfirm = true },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = DispatchDarkBase,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .testTag("minigame_host_dialog")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Horní hlavička dispečerského zásahu
                    Surface(
                        color = DispatchPanel,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DispatchBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val headerIcon = when (minigameType) {
                                        MinigameType.SHUNTING_PUZZLE -> Icons.Default.DirectionsRailway
                                        MinigameType.SWITCH_ROUTING -> Icons.Default.Traffic
                                        MinigameType.SIGNAL_BRAKING -> Icons.Default.Speed
                                        MinigameType.FAULT_DIAGNOSIS -> Icons.Default.Build
                                        MinigameType.TRAIN_COMPOSITION -> Icons.Default.Engineering
                                    }
                                    Surface(
                                        color = SignalAmber.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = headerIcon,
                                            contentDescription = minigameType.displayName,
                                            tint = SignalAmber,
                                            modifier = Modifier
                                                .padding(8.dp)
                                                .size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = minigameType.badgeLabel.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = SignalAmber,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.sp
                                            )
                                        )
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = { showForfeitConfirm = true },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("minigame_forfeit_button"),
                                    colors = ButtonDefaults.textButtonColors(contentColor = SignalRed)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Vzdát zásah",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Vzdát",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = DispatchBorder.copy(alpha = 0.6f))
                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = option.optionTitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Obsah konkrétní minihry
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        when (minigameType) {
                            MinigameType.SHUNTING_PUZZLE -> ShuntingMinigame(
                                eventId = event.id,
                                onComplete = onCompleted
                            )
                            MinigameType.SWITCH_ROUTING -> RoutingMinigame(
                                eventId = event.id,
                                onComplete = onCompleted
                            )
                            MinigameType.SIGNAL_BRAKING -> BrakingMinigame(
                                eventId = event.id,
                                onComplete = onCompleted
                            )
                            MinigameType.FAULT_DIAGNOSIS -> DiagnosticsMinigame(
                                eventId = event.id,
                                onComplete = onCompleted
                            )
                            MinigameType.TRAIN_COMPOSITION -> CompositionMinigame(
                                eventId = event.id,
                                route = route,
                                onComplete = onCompleted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForfeitConfirm) {
        AlertDialog(
            onDismissRequest = { showForfeitConfirm = false },
            title = { Text("Předat zásah zálohám?") },
            text = {
                Text("Pokud zásah vzdáte, úkol nebude splněn včas a uplatní se sankce či zpoždění za neúspěšné řešení.")
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        showForfeitConfirm = false
                        onCompleted(false)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalRed)
                ) {
                    Text("Vzdát zásah", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForfeitConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Pokračovat v zásahu")
                }
            }
        )
    }
}
