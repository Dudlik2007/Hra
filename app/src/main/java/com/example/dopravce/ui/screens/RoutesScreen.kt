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
    onToggleTrainAssignment: (routeId: String, trainId: String) -> Unit,
    onBidForRoute: (RailwayRoute) -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    var selectedTab by remember { mutableStateOf(0) }
    var routeToManage by remember { mutableStateOf<RailwayRoute?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("routes_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(16.dp)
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
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                val availableCount = RouteCatalog.allRoutes.count { r -> state.activeContracts.none { it.routeId == r.id } }
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Soutěže ($availableCount)") },
                    modifier = Modifier.testTag("tab_available_routes")
                )
            }

        Spacer(modifier = Modifier.height(12.dp))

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
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.AltRoute, contentDescription = null, tint = SteelGray60, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(10.dp))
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.activeContracts, key = { it.routeId }) { contract ->
                        val route = RouteCatalog.getById(contract.routeId)
                        val assignedTrains = state.ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
                        val totalSeats = assignedTrains.sumOf { it.getCompositionSeats(state.ownedTrains) }
                        val totalCars = assignedTrains.sumOf { it.getTotalVehicleCount() }
                        val leadUnitsCount = assignedTrains.count { TrainCatalog.getById(it.specId).canLeadTrain }

                        val crewStatus = CrewRules.evaluateCrew(
                            carCount = totalCars,
                            driversCount = state.drivers.size,
                            vlakvedouciCount = state.conductors.count { it.role == ConductorRole.VLAKVEDOUCI },
                            pruvodciCount = state.conductors.count { it.role == ConductorRole.PRUVODCI }
                        )

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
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
                                        color = if (assignedTrains.isNotEmpty() && crewStatus.isCrewComplete) SignalGreen.copy(alpha = 0.15f)
                                        else if (assignedTrains.isEmpty()) SignalRed.copy(alpha = 0.15f)
                                        else SignalAmber.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                assignedTrains.isEmpty() -> "Nevypraveno!"
                                                !crewStatus.isCrewComplete -> "Chybí četa!"
                                                else -> "Soupravy OK (${assignedTrains.size} souprav, $totalCars voz.)"
                                            },
                                            color = when {
                                                assignedTrains.isEmpty() -> SignalRed
                                                !crewStatus.isCrewComplete -> SignalAmber
                                                else -> SignalGreen
                                            },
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
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${route.fromStation}  ⇄  ${route.toStation}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary)
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Contract parameters (Responsive 2x2 grid)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Délka & spoje", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${route.distanceKm} km • ${route.dailyTrips}x denně", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Kapacita spojů", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "$totalSeats / min. ${route.requiredCapacity}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (totalSeats >= route.requiredCapacity) SignalGreen else SignalAmber
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Dotace kraje", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${contract.contractedSubsidyPerVlKm.toInt()} Kč/vlkm", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SignalGreen)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Smlouva zbývá", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${contract.contractRoundsLeft} kol", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Assigned Vehicles List
                                if (assignedTrains.isNotEmpty()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "Nasazené soupravy (${assignedTrains.size} souprav na lince):",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            assignedTrains.forEachIndexed { sIdx, unit ->
                                                val spec = TrainCatalog.getById(unit.specId)
                                                val compSeats = unit.getCompositionSeats(state.ownedTrains)
                                                val attachedCars = unit.attachedCarIds.mapNotNull { carId ->
                                                    state.ownedTrains.find { it.id == carId }
                                                }

                                                Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Default.DirectionsTransit, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = "Souprava ${sIdx + 1}: ${unit.customName} ($compSeats míst)",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    if (attachedCars.isNotEmpty()) {
                                                        attachedCars.forEach { car ->
                                                            val carSpec = TrainCatalog.getById(car.specId)
                                                            Text(
                                                                text = "   └─ připojen ${car.customName} (+${carSpec.seats} míst)",
                                                                fontSize = 10.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = SignalRed.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Na linku není přiřazena žádná souprava!",
                                            color = SignalRed,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                // Crew info
                                Text(
                                    text = crewStatus.statusMessage,
                                    fontSize = 11.sp,
                                    color = if (crewStatus.isCrewComplete) MaterialTheme.colorScheme.onSurfaceVariant else SignalAmber,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Manage Vehicles Button
                                Button(
                                    onClick = { routeToManage = route },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RailwayBlue40)
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (assignedTrains.isEmpty()) "Přiřadit soupravy na linku" else "Spravovat soupravy (${assignedTrains.size} nasazeno)",
                                        fontSize = 12.sp
                                    )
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(uncontracted, key = { it.id }) { route ->
                    val isRoundLocked = state.currentRound < route.availableFromRound

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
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

                            // Requirements (Responsive 2x2 grid)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Délka / spoje", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${route.distanceKm} km (${route.dailyTrips}x/den)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Min. kapacita", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${route.requiredCapacity} míst", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Nízkopodlažnost", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(if (route.requiresLowFloor) "Povinná ✓" else "Volitelná", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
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

    // Multiple Compositions Management Dialog (až 10 souprav na linku)
    routeToManage?.let { route ->
        val contract = state.activeContracts.find { it.routeId == route.id }
        val assignedIds = contract?.assignedTrainUnitIds ?: emptyList()

        // Only leading units / locomotives can be assigned to contracts
        val attachedCarIds = state.ownedTrains.flatMap { it.attachedCarIds }.toSet()
        val eligibleLeadUnits = state.ownedTrains.filter { unit ->
            val spec = TrainCatalog.getById(unit.specId)
            spec.canLeadTrain && !attachedCarIds.contains(unit.id)
        }

        AlertDialog(
            onDismissRequest = { routeToManage = null },
            title = {
                Column {
                    Text("Přiřazení souprav na linku", fontWeight = FontWeight.Bold)
                    Text(
                        text = "${route.name} (Nasazeno ${assignedIds.size} / až 10 souprav)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "Vyberte soupravy, které budou obsluhovat tuto trať. Pro vysokou poptávku můžete nasadit 2, 3 nebo až 10 souprav současně:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (eligibleLeadUnits.isEmpty()) {
                        Text(
                            text = "V depu nemáte žádnou volnou provozní soupravu k nasazení.",
                            fontSize = 12.sp,
                            color = SignalAmber
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(eligibleLeadUnits, key = { it.id }) { unit ->
                                val spec = TrainCatalog.getById(unit.specId)
                                val isAssignedHere = assignedIds.contains(unit.id)
                                val isAssignedElsewhere = unit.assignedRouteId != null && unit.assignedRouteId != route.id
                                val compSeats = unit.getCompositionSeats(state.ownedTrains)
                                val totalCars = unit.getTotalVehicleCount()

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isAssignedHere) SignalGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isAssignedHere) SignalGreen else MaterialTheme.colorScheme.outlineVariant
                                    ),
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
                                            Text(unit.customName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(
                                                text = "Sedadla: $compSeats míst ($totalCars voz.) • stav ${unit.conditionPercent} %",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isAssignedElsewhere) {
                                                Text("Přesunout z jiné linky", fontSize = 10.sp, color = SignalAmber)
                                            }
                                        }

                                        Button(
                                            onClick = { onToggleTrainAssignment(route.id, unit.id) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isAssignedHere) SignalRed else SignalAmber
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (isAssignedHere) "Odebrat" else "+ Přidat",
                                                fontSize = 11.sp,
                                                color = if (isAssignedHere) Color.White else Color.Black,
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
            confirmButton = {
                Button(onClick = { routeToManage = null }) {
                    Text("Hotovo")
                }
            }
        )
    }
}
}
