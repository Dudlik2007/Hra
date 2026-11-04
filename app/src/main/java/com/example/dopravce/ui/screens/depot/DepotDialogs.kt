package com.example.dopravce.ui.screens.depot

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.dopravce.ui.components.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AttachVehicleDialog(
    leadUnit: OwnedTrainUnit,
    state: GameState,
    onAttach: (carUnitId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val availableVehicles = remember(leadUnit, state.ownedTrains) {
        TrainCompositionHelper.getAvailableVehiclesToAttach(leadUnit, state.ownedTrains)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AddLink, contentDescription = null, tint = DispatchTeal)
                Text("Připojit vozidlo k soupravě", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Cílová souprava: ${leadUnit.customName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchSubtext
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (availableVehicles.isEmpty()) {
                    Surface(
                        color = DispatchDarkNavy,
                        border = BorderStroke(1.dp, DispatchBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nemáte žádné volné vozy ani motorové jednotky k připojení. Pořiďte přívěsný vůz (např. 010/Btax nebo Bdmtee) v katalogu nových vozidel nebo v bazaru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DispatchSubtext,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableVehicles, key = { it.id }) { candidate ->
                            val spec = TrainCatalog.getById(candidate.specId)
                            Surface(
                                color = DispatchDarkNavy,
                                border = BorderStroke(1.dp, DispatchBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = candidate.customName,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = DispatchTextLight
                                            )
                                        )
                                        Text(
                                            text = "${spec.modelName} • ${spec.seats} míst • stav ${candidate.conditionPercent} %",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 10.sp,
                                                color = DispatchSubtext
                                            )
                                        )
                                    }

                                    Button(
                                        onClick = { onAttach(candidate.id) },
                                        shape = RoundedCornerShape(6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = DispatchTeal),
                                        modifier = Modifier.testTag("confirm_attach_${candidate.id}")
                                    ) {
                                        Text("Připojit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Zavřít")
            }
        }
    )
}

@Composable
fun AssignRouteDialog(
    leadUnit: OwnedTrainUnit,
    state: GameState,
    onToggleAssignment: (routeId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val currentAssignedRouteId = leadUnit.assignedRouteId
        ?: state.activeContracts.find { it.assignedTrainUnitIds.contains(leadUnit.id) }?.routeId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AltRoute, contentDescription = null, tint = DispatchTeal)
                Text("Nasazení na linku", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Vyberte smluvní linku pro soupravu ${leadUnit.customName}:",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchSubtext
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (state.activeContracts.isEmpty()) {
                    Surface(
                        color = DispatchDarkNavy,
                        border = BorderStroke(1.dp, DispatchBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Zatím nemáte vysoutěženou žádnou aktivní linku. Přejděte do modulu \"Linky a soutěže\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = DispatchSubtext,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.activeContracts, key = { it.routeId }) { contract ->
                            val route = RouteCatalog.getById(contract.routeId)
                            val isAssignedHere = contract.assignedTrainUnitIds.contains(leadUnit.id) || currentAssignedRouteId == contract.routeId

                            Surface(
                                color = if (isAssignedHere) DispatchNavy else DispatchDarkNavy,
                                border = BorderStroke(1.dp, if (isAssignedHere) DispatchGreen else DispatchBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                color = DispatchGreen.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(4.dp),
                                                border = BorderStroke(1.dp, DispatchGreen.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = route.lineDesignation,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = DispatchGreen,
                                                        fontSize = 10.sp
                                                    ),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = route.name,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = DispatchTextLight
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${route.category.title} • ${route.roundVlKm} vlkm • ${route.traction.displayName}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 10.sp,
                                                color = DispatchSubtext
                                            )
                                        )
                                    }

                                    Button(
                                        onClick = { onToggleAssignment(contract.routeId) },
                                        shape = RoundedCornerShape(6.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isAssignedHere) DispatchRed else DispatchGreen
                                        ),
                                        modifier = Modifier.testTag("toggle_assign_route_${contract.routeId}")
                                    ) {
                                        Text(
                                            text = if (isAssignedHere) "Stáhnout" else "Nasadit",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Zavřít")
            }
        }
    )
}

@Composable
fun SellVehicleDialog(
    unit: OwnedTrainUnit,
    numberFormat: NumberFormat,
    onConfirmSell: () -> Unit,
    onDismiss: () -> Unit
) {
    val spec = TrainCatalog.getById(unit.specId)
    val resalePrice = (spec.minResaleValue * (unit.conditionPercent / 100.0)).toLong()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = DispatchRed)
                Text("Prodej vozidla", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Text(
                text = "Opravdu chcete prodat vozidlo \"${unit.customName}\" za zůstatkovou cenu ${numberFormat.format(resalePrice)} Kč?",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmSell,
                colors = ButtonDefaults.buttonColors(containerColor = DispatchRed),
                modifier = Modifier.testTag("confirm_sell_button")
            ) {
                Text("Prodat vozidlo", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Zrušit")
            }
        }
    )
}

@Composable
fun RenameVehicleDialog(
    unit: OwnedTrainUnit,
    onConfirmRename: (newName: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameText by remember { mutableStateOf(unit.customName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = DispatchTeal)
                Text("Přejmenovat", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                Text(
                    text = "Zadejte nové označení nebo jméno:",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchSubtext
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    singleLine = true,
                    label = { Text("Název") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_input_field")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = nameText.trim()
                    if (trimmed.isNotBlank()) {
                        onConfirmRename(trimmed)
                    }
                },
                enabled = nameText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DispatchTeal),
                modifier = Modifier.testTag("confirm_rename_button")
            ) {
                Text("Uložit", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Zrušit")
            }
        }
    )
}
