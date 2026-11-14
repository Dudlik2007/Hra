package com.example.dopravce.ui.screens

import androidx.compose.foundation.BorderStroke
import kotlin.math.roundToInt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import com.example.R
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
import com.example.dopravce.model.route.*
import com.example.dopravce.model.infrastructure.*
import com.example.dopravce.engine.economy.*
import com.example.dopravce.ui.components.TenderCompetitionArenaDialog
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutesScreen(
    state: GameState,
    onToggleTrainAssignment: (routeId: String, trainId: String) -> Unit,
    onBidForRoute: (RailwayRoute) -> Unit,
    onSubmitTenderBid: (tenderId: String, requestedCompensation: Long, ticketPrice: Double, proposedSpecIds: List<String>, proposedNames: List<String>, requestedCompensationPerVlKm: Double) -> Unit = { _, _, _, _, _, _ -> },
    onCancelContract: (routeId: String) -> Unit = {},
    onResolveTender: (RouteTender, TenderBid) -> Unit = { _, _ -> }
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    var selectedTab by remember { mutableStateOf(0) }
    var selectedCategoryFilter by remember { mutableStateOf<RouteCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var routeToManage by remember { mutableStateOf<RailwayRoute?>(null) }
    var tenderToBid by remember { mutableStateOf<RouteTender?>(null) }
    var tenderForArena by remember { mutableStateOf<RouteTender?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("routes_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Obrazový banner nádražního uzlu
            item(key = "routes_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_station_hub),
                        contentDescription = "Železniční nádražní uzel",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xFF0F172A).copy(alpha = 0.85f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Centrální železniční uzel & výběrová řízení",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF67E8F9)
                            )
                        )
                    }
                }
            }

            // Header
            item(key = "routes_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = "ŽELEZNIČNÍ SÍŤ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = ModuleRoutesColor,
                                letterSpacing = 1.1.sp
                            )
                        )
                        Text(
                            text = "Linky a výběrová řízení",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = ModuleRoutesColor,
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
            }

            // Tabs
            item(key = "routes_tabs") {
                val uncontractedCount = RouteCatalog.allRoutes.count { r -> state.activeContracts.none { it.routeId == r.id } }
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = ModuleRoutesColor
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
                        text = { Text("Soutěže ($uncontractedCount)") },
                        modifier = Modifier.testTag("tab_available_routes")
                    )
                }
            }

            if (selectedTab == 0) {
                // My Active Contracts
                if (state.activeContracts.isEmpty()) {
                    item(key = "empty_active_contracts") {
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
                                    "Přejděte na záložku 'Soutěže' a podejte nabídku do nového výběrového řízení na tratě S, R nebo Ex.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                    }
                } else {
                    items(state.activeContracts, key = { "active_${it.routeId}" }) { contract ->
                            val route = RouteCatalog.getById(contract.routeId)
                            val assignedTrains = state.ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
                            val totalSeats = assignedTrains.sumOf { it.getCompositionSeats(state.ownedTrains) }
                            val totalCars = assignedTrains.sumOf { it.getTotalVehicleCount() }
                            val crewStatus = state.getCrewStatusForContract(contract)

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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            Surface(
                                                color = when (route.category) {
                                                    RouteCategory.EXPRESS -> Color(0xFF581C87)
                                                    RouteCategory.FAST -> Color(0xFF0F766E)
                                                    RouteCategory.SUBURBAN -> RailwayBlue40
                                                },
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

                                            if (route.requiresEtcs) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = SignalAmber.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(Icons.Default.Shield, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(12.dp))
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text("ETCS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SignalAmber)
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Surface(
                                            color = when {
                                                assignedTrains.isEmpty() -> SignalRed.copy(alpha = 0.15f)
                                                crewStatus.driversAssigned < crewStatus.driversNeeded -> SignalRed.copy(alpha = 0.15f)
                                                !crewStatus.isCrewComplete -> SignalAmber.copy(alpha = 0.15f)
                                                else -> SignalGreen.copy(alpha = 0.15f)
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    assignedTrains.isEmpty() -> "Nevypraveno!"
                                                    crewStatus.driversAssigned < crewStatus.driversNeeded -> "⛔ Chybí strojvedoucí! Vlak nevyjede"
                                                    !crewStatus.isCrewComplete -> "⚠️ Chybí průvodčí"
                                                    else -> "OK (${assignedTrains.size} sp., $totalCars v.)"
                                                },
                                                color = when {
                                                    assignedTrains.isEmpty() || crewStatus.driversAssigned < crewStatus.driversNeeded -> SignalRed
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
                                    Text(
                                        text = "${route.fromStation} ↔ ${route.toStation} • ${route.distanceKm} km",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )

                                    if (contract.proposedVehicleNames.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.DirectionsTransit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Původní návrh v tendru: ${contract.proposedVehicleNames.joinToString(", ")}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    if (assignedTrains.isNotEmpty() && crewStatus.driversAssigned < crewStatus.driversNeeded) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Card(
                                            shape = RoundedCornerShape(8.dp),
                                            colors = CardDefaults.cardColors(containerColor = SignalRed.copy(alpha = 0.12f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Warning, contentDescription = null, tint = SignalRed, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Bez strojvedoucího vlak nesmí vyjet! Při spuštění kola neodveze žádné cestující a kraj udělí smluvní pokutu za neodjeté spoje.",
                                                    fontSize = 10.5.sp,
                                                    color = SignalRed,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    val reqCap = contract.requirements?.requiredCapacityPerTrain ?: route.requiredCapacity
                                    val minTrainSeats = if (assignedTrains.isNotEmpty()) assignedTrains.minOf { it.getCompositionSeats(state.ownedTrains) } else 0

                                    // Contract specs badge bar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.weight(1.3f)
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp)) {
                                                Text("Kapacita vlaku", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = if (assignedTrains.isNotEmpty()) "$minTrainSeats / $reqCap míst" else "0 / $reqCap míst",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = if (minTrainSeats >= reqCap && assignedTrains.isNotEmpty()) SignalGreen else SignalRed
                                                )
                                                Text(
                                                    text = "Flotila: ${assignedTrains.size} sp. ($totalSeats m.)",
                                                    fontSize = 9.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp)) {
                                                Text("Kompenzace", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = "${numberFormat.format(contract.agreedCompensationPerRound)} Kč",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp)) {
                                                Text("Smlouva", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = "ještě ${contract.contractRoundsLeft} / ${contract.contractRoundsTotal} kol",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }

                                    // Previous round result summary if available
                                    contract.lastRoundResult?.let { res ->
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "VÝSLEDEK MINULÉHO KOLA",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = "Dochvilnost: ${res.punctualityPercent} %",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (res.punctualityPercent >= 88) SignalGreen else SignalAmber
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Cestující: ${numberFormat.format(res.passengersCarried)}", fontSize = 11.sp)
                                                    Text("Tržby: +${numberFormat.format(res.ticketRevenue + res.compensationRevenue)} Kč", fontSize = 11.sp)
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Poplatek SŽ: -${numberFormat.format(res.trackInfrastructureFee)} Kč", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(
                                                        text = "Zisk: ${if (res.operatingProfitLoss >= 0) "+" else ""}${numberFormat.format(res.operatingProfitLoss)} Kč",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (res.operatingProfitLoss >= 0) SignalGreen else SignalRed
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Manage Vehicles Button
                                    Button(
                                        onClick = { routeToManage = route },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ModuleRoutesColor)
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
            } else {
                // Tenders & Available Routes
                val openTenders = state.availableTenders.filter { it.status == TenderStatus.OPEN }
                val uncontractedRoutes = RouteCatalog.allRoutes.filter { r ->
                    state.activeContracts.none { it.routeId == r.id }
                }

                // Filter chips for S, R, Ex
                item(key = "tenders_filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategoryFilter == null,
                            onClick = { selectedCategoryFilter = null },
                            label = { Text("Otevřené soutěže (${openTenders.size})", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedCategoryFilter == RouteCategory.SUBURBAN,
                            onClick = { selectedCategoryFilter = RouteCategory.SUBURBAN },
                            label = { Text("S – Příměstské", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedCategoryFilter == RouteCategory.FAST,
                            onClick = { selectedCategoryFilter = RouteCategory.FAST },
                            label = { Text("R – Rychlíky", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedCategoryFilter == RouteCategory.EXPRESS,
                            onClick = { selectedCategoryFilter = RouteCategory.EXPRESS },
                            label = { Text("Ex – Expresy", fontSize = 11.sp) }
                        )
                    }
                }

                // Search field
                item(key = "tenders_search_field") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Hledat linku (např. Ex1, R8, S1) nebo město...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Vymazat", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Zobrazujeme otevřené soutěže vyhlášené v herním stavu
                val displayTenders = openTenders.filter { tender ->
                    val route = RouteCatalog.getById(tender.routeId)
                    val matchesCategory = selectedCategoryFilter == null || route.category == selectedCategoryFilter
                    val matchesQuery = searchQuery.isBlank() ||
                            route.code.contains(searchQuery, ignoreCase = true) ||
                            route.name.contains(searchQuery, ignoreCase = true) ||
                            route.fromStation.contains(searchQuery, ignoreCase = true) ||
                            route.toStation.contains(searchQuery, ignoreCase = true) ||
                            tender.authorityName.contains(searchQuery, ignoreCase = true)
                    matchesCategory && matchesQuery
                }

                if (displayTenders.isEmpty()) {
                    item(key = "empty_tenders") {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.SearchOff, contentDescription = null, tint = SteelGray60, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Žádná soutěž neodpovídá zvolenému filtru.", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    items(displayTenders, key = { "tender_${it.id}" }) { tender ->
                            val route = RouteCatalog.getById(tender.routeId)
                            val isRoundLocked = state.currentRound < route.availableFromRound
                            val hasEtcsTrain = state.ownedTrains.any { it.hasEtcs }
                            val playerBid = state.submittedBids.find { it.tenderId == tender.id && it.isPlayerBid }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    // Header Badges
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            Surface(
                                                color = when (route.category) {
                                                    RouteCategory.EXPRESS -> Color(0xFF581C87)
                                                    RouteCategory.FAST -> Color(0xFF0F766E)
                                                    RouteCategory.SUBURBAN -> RailwayBlue40
                                                },
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "${route.category.code} • ${route.code}",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(6.dp))

                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = tender.authorityName,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Surface(
                                            color = SignalAmber.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "Uzávěrka: Kolo ${tender.roundDeadline}",
                                                color = SignalAmber,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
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

                                    // Tender Requirements (Responsive 3x2 grid)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Vlakové páry", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("${tender.requirements.dailyTrainPairs} párů/den (${tender.requirements.runsPerDay} spojů)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Požadovaná kapacita", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("${tender.requirements.requiredCapacityPerTrain} míst", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Délka smlouvy", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("${tender.requirements.contractRounds} kol (${tender.requirements.contractRounds * 30} dní)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Trakce a výbava", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = "${tender.requirements.requiredTraction.displayName}${if (tender.requirements.requiresEtcs) " • ETCS L2" else ""}${if (tender.requirements.requiresLowFloor) " • Nízkopodlažní" else ""}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Očekávaná obsazenost", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("${tender.marketConditions.minOccupancyPercent}–${tender.marketConditions.maxOccupancyPercent} %", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Min. dochvilnost", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("min. ${tender.requirements.minRequiredPunctualityPercent} %", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    if (tender.requirements.requiresEtcs && !hasEtcsTrain) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            color = SignalAmber.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Info, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Objednatel vyžaduje palubní ETCS L2. Lokomotivy lze dovybavit v Depu.",
                                                    fontSize = 11.sp,
                                                    color = SignalAmber,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Tender Bidding Action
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
                                    } else if (playerBid != null) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Surface(
                                                color = SignalGreen.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column {
                                                        Text("Vaše nabídka byla úspěšně podána", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = SignalGreen)
                                                        val runs = tender.requirements.runsPerRound
                                                        val vlkm = (runs * route.distanceKm).coerceAtLeast(1)
                                                        val perVlKm = if (playerBid.requestedCompensationPerVlKm > 0.0) {
                                                            playerBid.requestedCompensationPerVlKm
                                                        } else {
                                                            playerBid.requestedCompensationPerRound.toDouble() / vlkm
                                                        }
                                                        Text(
                                                            text = "Kompenzace: ${perVlKm.roundToInt()} Kč/vlkm (${numberFormat.format(playerBid.requestedCompensationPerRound)} Kč/kolo) • Jízdné: ${playerBid.ticketPrice.toInt()} Kč",
                                                            fontSize = 10.5.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Button(
                                                onClick = { tenderForArena = tender },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("watch_competition_btn_${tender.id}"),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                            ) {
                                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("🎬 Sledovat soutěž a nabídky konkurentů", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = { tenderToBid = tender },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("bid_tender_${tender.id}"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857))
                                        ) {
                                            Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Sestavit nabídku do soutěže (Kauce 50 000 Kč)", fontWeight = FontWeight.Bold)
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
                            text = "${route.code} • ${route.name} (Nasazeno ${assignedIds.size} souprav)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                text = {
                    Column {
                        Text(
                            text = "Vyberte soupravy, které budou obsluhovat tuto trať. Pro vysokou poptávku můžete nasadit více souprav:",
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 480.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(eligibleLeadUnits, key = { it.id }) { unit ->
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
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(unit.customName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    if (unit.hasEtcs) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            color = SignalGreen.copy(alpha = 0.2f),
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Text("ETCS ✓", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SignalGreen, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "Sedadla: $compSeats míst ($totalCars voz.) • stav ${unit.conditionPercent} %",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (isAssignedElsewhere) {
                                                    Text("Přesunout z jiné linky", fontSize = 10.sp, color = SignalAmber)
                                                }
                                                if (route.requiresEtcs && !unit.hasEtcs) {
                                                    Text("⚠ Chybí ETCS pro tuto trať!", fontSize = 10.sp, color = SignalRed, fontWeight = FontWeight.Bold)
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
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = {
                            onCancelContract(route.id)
                            routeToManage = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalRed)
                    ) {
                        Text("Vypovědět smlouvu", color = SignalRed, fontSize = 12.sp)
                    }
                }
            )
        }

        // Tender Bidding Dialog
        tenderToBid?.let { tender ->
            val route = RouteCatalog.getById(tender.routeId)
            TenderBiddingDialog(
                tender = tender,
                route = route,
                playerMoney = state.money,
                state = state,
                numberFormat = numberFormat,
                onDismiss = { tenderToBid = null },
                onSubmit = { tenderId, comp, price, specIds, names, compPerVlKm ->
                    onSubmitTenderBid(tenderId, comp, price, specIds, names, compPerVlKm)
                    tenderToBid = null
                    tenderForArena = tender
                }
            )
        }

        // Animated Tender Competition Arena Dialog
        tenderForArena?.let { tender ->
            val route = RouteCatalog.getById(tender.routeId)
            TenderCompetitionArenaDialog(
                tender = tender,
                route = route,
                state = state,
                numberFormat = numberFormat,
                onDismiss = { tenderForArena = null },
                onResolveTender = { wonTender, winningBid ->
                    onResolveTender(wonTender, winningBid)
                    if (winningBid.isPlayerBid) {
                        selectedTab = 0
                    }
                    tenderForArena = null
                }
            )
        }
    }
}

@Composable
fun TenderBiddingDialog(
    tender: RouteTender,
    route: RailwayRoute,
    playerMoney: Long,
    state: GameState,
    numberFormat: NumberFormat,
    onDismiss: () -> Unit,
    onSubmit: (tenderId: String, compensation: Long, ticketPrice: Double, proposedSpecIds: List<String>, proposedNames: List<String>, compensationPerVlKm: Double) -> Unit
) {
    var ticketPrice by remember(tender) { mutableStateOf(route.ticketPrice) }
    val vlkmPerRound = remember(tender, route) {
        val runs = tender.requirements.runsPerRound
        (runs * route.distanceKm).coerceAtLeast(1)
    }
    val defaultCompPerVlKm = remember(tender, route) {
        val base = if (route.subsidyPerVlKm > 10.0) route.subsidyPerVlKm else when (route.category) {
            RouteCategory.SUBURBAN -> 160.0
            RouteCategory.FAST -> 180.0
            RouteCategory.EXPRESS -> 210.0
        }
        base.coerceIn(40.0, 500.0)
    }
    var requestedCompensationPerVlKm by remember(tender) { mutableStateOf(defaultCompPerVlKm) }
    val requestedCompensation = (requestedCompensationPerVlKm * vlkmPerRound).toLong().coerceAtLeast(10_000L)
    var selectedVehicleSpecIds by remember(tender) { mutableStateOf<Set<String>>(emptySet()) }
    var selectedVehicleNames by remember(tender) { mutableStateOf<List<String>>(emptyList()) }

    val trainPlan = remember(tender, route) {
        TenderCostEstimateCalculator.calculateTrainPlan(route, tender.requirements)
    }
    val estimate = remember(tender, route, ticketPrice, requestedCompensation, selectedVehicleSpecIds, state.fuelPrices) {
        TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = tender.requirements,
            marketConditions = tender.marketConditions,
            bidTicketPrice = ticketPrice,
            bidCompensationPerRound = requestedCompensation,
            fuelPrices = state.fuelPrices,
            referenceTicketPrice = route.ticketPrice,
            proposedVehicleSpecIds = selectedVehicleSpecIds.toList()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Výběrové řízení na linku", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    text = "${route.code} • ${route.name}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Objednatel: ${tender.authorityName}",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Section 1: Inputs (Kč / vlkm)
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("1. Nabídková kompenzace za vlkm", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "${numberFormat.format(vlkmPerRound)} vlkm / měsíc",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "V železniční dopravě dopravce soutěží nabídkovou kompenzaci v Kč za vlakový kilometr (vl/km). Objednatel hradí výkon dle ujetých kilometrů.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${requestedCompensationPerVlKm.roundToInt()} Kč / vlkm",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "= ${numberFormat.format(requestedCompensation)} Kč / měsíc",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { requestedCompensationPerVlKm = (requestedCompensationPerVlKm - 25.0).coerceAtLeast(30.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("-25 Kč", fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = { requestedCompensationPerVlKm = (requestedCompensationPerVlKm - 5.0).coerceAtLeast(30.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("-5 Kč", fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = { requestedCompensationPerVlKm = (requestedCompensationPerVlKm + 5.0).coerceAtMost(600.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("+5 Kč", fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = { requestedCompensationPerVlKm = (requestedCompensationPerVlKm + 25.0).coerceAtMost(600.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("+25 Kč", fontSize = 10.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { requestedCompensationPerVlKm = (requestedCompensationPerVlKm - 1.0).coerceAtLeast(30.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("-1 Kč", fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = { requestedCompensationPerVlKm = (requestedCompensationPerVlKm + 1.0).coerceAtMost(600.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("+1 Kč", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("2. Vlastní jízdné pro cestující", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            Text("Cena jízdného ovlivňuje zájem cestujících (cenová elasticita).", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${ticketPrice.toInt()} Kč / cestující",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { ticketPrice = (ticketPrice - 10.0).coerceAtLeast(15.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("-10", fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = { ticketPrice = (ticketPrice - 2.0).coerceAtLeast(15.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("-2", fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = { ticketPrice = (ticketPrice + 2.0).coerceAtMost(500.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("+2", fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = { ticketPrice = (ticketPrice + 10.0).coerceAtMost(500.0) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Text("+10", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }

                // Section 3: Proposed Vehicles (Non-binding)
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DirectionsTransit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("3. Návrh vozidel pro linku (Nezávazné)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Nezávazný návrh pro posouzení nabídky. Výběr nic nekupuje, neblokuje vozidla v depu a po vítězství můžete nasadit libovolná vyhovující vozidla.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            val candidateOptions = remember(route, state.ownedTrains) {
                                val depotOptions = state.ownedTrains.filter { unit ->
                                    val spec = TrainCatalog.getById(unit.specId)
                                    spec.canLeadTrain
                                }.map { unit ->
                                    val spec = TrainCatalog.getById(unit.specId)
                                    Triple(spec.id, "${unit.customName} (${spec.modelName})", spec)
                                }
                                val catalogOptions = TrainCatalog.allSpecs.filter { spec ->
                                    spec.canLeadTrain && depotOptions.none { it.third.id == spec.id }
                                }.map { spec ->
                                    Triple(spec.id, "${spec.modelName} [Katalog]", spec)
                                }
                                depotOptions + catalogOptions
                            }

                            if (candidateOptions.isEmpty()) {
                                Text("V katalogu nejsou dostupná hnací vozidla.", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    candidateOptions.take(8).forEach { (specId, displayName, spec) ->
                                        val isSelected = selectedVehicleSpecIds.contains(specId)
                                        Surface(
                                            onClick = {
                                                if (isSelected) {
                                                    selectedVehicleSpecIds = selectedVehicleSpecIds - specId
                                                    selectedVehicleNames = selectedVehicleNames - displayName
                                                } else {
                                                    selectedVehicleSpecIds = selectedVehicleSpecIds + specId
                                                    selectedVehicleNames = selectedVehicleNames + displayName
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isSelected,
                                                    onCheckedChange = { checked ->
                                                        if (checked) {
                                                            selectedVehicleSpecIds = selectedVehicleSpecIds + specId
                                                            selectedVehicleNames = selectedVehicleNames + displayName
                                                        } else {
                                                            selectedVehicleSpecIds = selectedVehicleSpecIds - specId
                                                            selectedVehicleNames = selectedVehicleNames - displayName
                                                        }
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        text = "${spec.traction.displayName} • ${spec.seats} míst${if (spec.hasEtcsDefault) " • ETCS" else ""}",
                                                        fontSize = 9.5.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 4: Economics preview
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Předpokládaná ekonomika za 1 kolo (30 dní)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            Spacer(modifier = Modifier.height(4.dp))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Vlakové kilometry:", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${numberFormat.format(estimate.trainKilometersPerRound)} vlkm (${estimate.trainRunsPerRound} spojů)", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Odhad cestujících:", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${numberFormat.format(estimate.estimatedPassengers)} osob", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Tržby z jízdného:", fontSize = 10.5.sp, color = SignalGreen)
                                Text("+${numberFormat.format(estimate.ticketRevenue)} Kč", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SignalGreen)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Požadovaná kompenzace:", fontSize = 10.5.sp, color = SignalGreen)
                                Text("+${numberFormat.format(estimate.compensationRevenue)} Kč (${requestedCompensationPerVlKm.roundToInt()} Kč/vlkm)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SignalGreen)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Poplatek SŽ (2027 Příloha C):", fontSize = 10.5.sp, color = SignalRed)
                                Text("-${numberFormat.format(estimate.trackInfrastructureCost)} Kč", fontSize = 10.5.sp, color = SignalRed)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Trakční energie:", fontSize = 10.5.sp, color = SignalRed)
                                Text("-${numberFormat.format(estimate.fuelOrElectricityCost)} Kč", fontSize = 10.5.sp, color = SignalRed)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Personál a údržba:", fontSize = 10.5.sp, color = SignalRed)
                                Text("-${numberFormat.format(estimate.personnelCost + estimate.maintenanceCost)} Kč", fontSize = 10.5.sp, color = SignalRed)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Odhad zisku / ztráty:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${if (estimate.estimatedOperatingResult >= 0) "+" else ""}${numberFormat.format(estimate.estimatedOperatingResult)} Kč",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (estimate.estimatedOperatingResult >= 0) SignalGreen else SignalRed
                                )
                            }
                        }
                    }
                }

                // Section 5: Fleet requirement
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Plán potřebného vozového parku", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Potřeba ${trainPlan.neededSetsCount} souprav (po ${trainPlan.carsPerSet} vozech, celkem ${trainPlan.totalCarsNeeded} vozidel)",
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Plánovaná kapacita: ${trainPlan.plannedCapacityPerTrain} míst (požadováno: ${trainPlan.requiredCapacityPerTrain} míst)",
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Surface(
                        color = SignalAmber.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kauce za účast v soutěži činí 50 000 Kč. Objednatel vyhodnotí nabídky v Kole ${tender.roundDeadline}.",
                                fontSize = 10.sp,
                                color = SignalAmber,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(tender.id, requestedCompensation, ticketPrice, selectedVehicleSpecIds.toList(), selectedVehicleNames, requestedCompensationPerVlKm)
                    onDismiss()
                },
                enabled = playerMoney >= 50_000L,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857))
            ) {
                Text("Podat nabídku (Kauce 50 000 Kč)", fontSize = 11.sp)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Zrušit", fontSize = 11.sp)
            }
        }
    )
}

