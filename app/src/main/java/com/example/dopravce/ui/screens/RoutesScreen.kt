package com.example.dopravce.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutesScreen(
    state: GameState,
    onAssignTrain: (routeId: String, trainId: String?) -> Unit,
    onBidForRoute: (RailwayRoute) -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    var selectedTab by remember { mutableStateOf(0) }
    var routeToAssign by remember { mutableStateOf<RailwayRoute?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("routes_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ŽELEZNIČNÍ SÍŤ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = SignalAmber,
                        letterSpacing = 1.1.sp
                    )
                )
                Text(
                    text = "Linky a výběrová řízení",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Surface(
                color = Color(0xFF047857),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "${state.activeContracts.size} provozovaných",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tabs
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = SignalAmber
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Moje linky (${state.activeContracts.size})") },
                modifier = Modifier.testTag("tab_my_routes")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Krajská řízení (${RouteCatalog.allRoutes.filter { r -> state.activeContracts.none { it.routeId == r.id } }.size})") },
                modifier = Modifier.testTag("tab_available_routes")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedTab == 0) {
            // My Active Contracts
            if (state.activeContracts.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.AltRoute, contentDescription = null, tint = SteelGray60, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Nemáte žádnou aktivní linku", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Přejděte na záložku 'Krajská řízení' a podejte nabídku do nového tendru.",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.activeContracts, key = { it.routeId }) { contract ->
                        val route = RouteCatalog.getById(contract.routeId)
                        val assignedTrain = state.ownedTrains.find { it.id == contract.assignedTrainUnitId }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = RailwayBlue40,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = route.code,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }

                                    Surface(
                                        color = if (assignedTrain != null) SignalGreen.copy(alpha = 0.15f) else SignalRed.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (assignedTrain != null) "Souprava nasazena" else "POZOR: Nevypraveno!",
                                            color = if (assignedTrain != null) SignalGreen else SignalRed,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = route.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${route.fromStation}  ⇄  ${route.toStation}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary)
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Contract parameters
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Délka & spoje", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${route.distanceKm} km • ${route.dailyTrips}x denně", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text("Objem vlkm", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${route.roundVlKm} vlkm/kolo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text("Dotace kraje", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${contract.contractedSubsidyPerVlKm.toInt()} Kč/vlkm", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SignalGreen)
                                    }
                                    Column {
                                        Text("Smlouva zbývá", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${contract.contractRoundsLeft} kol", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(10.dp))

                                // Assigned Train Status / Changer
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (assignedTrain != null) {
                                        val spec = TrainCatalog.getById(assignedTrain.specId)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DirectionsTransit,
                                                contentDescription = null,
                                                tint = SignalAmber,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = assignedTrain.customName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    text = "${spec.seats} míst • stav ${assignedTrain.conditionPercent} %",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = { routeToAssign = route },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Změnit soupravu", fontSize = 12.sp)
                                        }
                                    } else {
                                        Text(
                                            text = "Na linku není přiřazeno žádné vozidlo!",
                                            style = MaterialTheme.typography.bodySmall.copy(color = SignalRed, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f)
                                        )

                                        Button(
                                            onClick = { routeToAssign = route },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SignalAmber)
                                        ) {
                                            Text("Přiřadit vlak", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Available Tender Routes
            val uncontracted = RouteCatalog.allRoutes.filter { r ->
                state.activeContracts.none { it.routeId == r.id }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uncontracted, key = { it.id }) { route ->
                    val isRoundLocked = state.currentRound < route.availableFromRound

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = route.code,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = SignalAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                )

                                Surface(
                                    color = if (route.traction == TractionType.ELECTRIC) Color(0xFF0284C7).copy(alpha = 0.2f) else SignalAmber.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = route.traction.displayName,
                                        color = if (route.traction == TractionType.ELECTRIC) Color(0xFF0284C7) else SignalAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = route.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = route.description,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Requirements Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Délka / spoje", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${route.distanceKm} km (${route.dailyTrips}x/den)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Min. kapacita", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${route.requiredCapacity} míst", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Nízkopodlažnost", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(if (route.requiresLowFloor) "Povinná ✓" else "Volitelná", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Nabídka dotace", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${route.subsidyPerVlKm.toInt()} Kč/vlkm", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SignalGreen)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Tender Button
                            if (isRoundLocked) {
                                Surface(
                                    color = SteelGray40.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Tento tendr bude vypsán v Kole ${route.availableFromRound}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onBidForRoute(route) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bid_route_${route.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857))
                                ) {
                                    Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Podat nabídku do výběrového řízení (Kauce 50 000 Kč)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Train Assignment Dialog
    routeToAssign?.let { route ->
        AlertDialog(
            onDismissRequest = { routeToAssign = null },
            title = { Text("Přiřazení soupravy na linku") },
            text = {
                Column {
                    Text(
                        text = "Vyberte vozidlo pro linku ${route.name} (min. ${route.requiredCapacity} míst, ${route.traction.displayName}):",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Option to unassign
                    OutlinedButton(
                        onClick = {
                            onAssignTrain(route.id, null)
                            routeToAssign = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Odebrat soupravu (zůstane bez vlaku)")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    state.ownedTrains.forEach { unit ->
                        val spec = TrainCatalog.getById(unit.specId)
                        val isCompatibleTraction = !(route.traction == TractionType.DIESEL && spec.traction == TractionType.ELECTRIC)
                        val hasSufficientCapacity = spec.seats >= route.requiredCapacity

                        Button(
                            onClick = {
                                onAssignTrain(route.id, unit.id)
                                routeToAssign = null
                            },
                            enabled = isCompatibleTraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (unit.assignedRouteId == route.id) SignalGreen else RailwayBlue40
                            )
                        ) {
                            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${unit.customName} (${spec.seats} míst, ${unit.conditionPercent} %)",
                                    fontWeight = FontWeight.Bold
                                )
                                if (unit.assignedRouteId != null && unit.assignedRouteId != route.id) {
                                    Text(
                                        text = "V současnosti nasazeno jinde (bude přesunuto)",
                                        fontSize = 10.sp,
                                        color = SignalAmberLight
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { routeToAssign = null }) {
                    Text("Zavřít")
                }
            }
        )
    }
}
