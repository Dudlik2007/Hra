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
import com.example.dopravce.ui.components.CommercialNetworkPlanner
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
    onOpenTenderPage: (RouteTender) -> Unit = {},
    pendingArenaTender: RouteTender? = null,
    onClearPendingArenaTender: () -> Unit = {},
    onCancelContract: (routeId: String) -> Unit = {},
    onResolveTender: (RouteTender, TenderBid) -> Unit = { _, _ -> },
    onLaunchCommercialRoute: (
        path: CommercialRoutePath,
        customName: String?,
        dailyPairs: Int,
        ticketPrice: Double
    ) -> Unit = { _, _, _, _ -> },
    onUpdateCommercialRoute: (routeId: String, dailyPairs: Int, ticketPrice: Double) -> Unit = { _, _, _ -> }
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    var selectedTab by remember { mutableStateOf(0) }
    var selectedCategoryFilter by remember { mutableStateOf<RouteCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var routeToManage by remember { mutableStateOf<RailwayRoute?>(null) }
    var commercialToEdit by remember { mutableStateOf<Pair<ActiveContract, RailwayRoute>?>(null) }
    var tenderForArena by remember { mutableStateOf<RouteTender?>(null) }

    LaunchedEffect(pendingArenaTender) {
        if (pendingArenaTender != null) {
            tenderForArena = pendingArenaTender
            onClearPendingArenaTender()
        }
    }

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
                        text = { Text("Moje linky (${state.activeContracts.size})", maxLines = 1, fontSize = 12.sp) },
                        modifier = Modifier.testTag("tab_my_routes")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Soutěže ($uncontractedCount)", maxLines = 1, fontSize = 12.sp) },
                        modifier = Modifier.testTag("tab_available_routes")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Komerční", maxLines = 1, fontSize = 12.sp) },
                        modifier = Modifier.testTag("tab_commercial_routes")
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
                                    "Přejděte na záložku 'Soutěže' pro krajské zakázky nebo otevřete záložku 'Komerční' a naklikejte si vlastní trať na mapě.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                    }
                } else {
                    items(state.activeContracts, key = { "active_${it.routeId}" }) { contract ->
                            val route = state.resolveRoute(contract.routeId)
                            val assignedTrains = state.ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
                            val totalSeats = assignedTrains.sumOf { it.getCompositionSeats(state.ownedTrains) }
                            val totalCars = assignedTrains.sumOf { it.getTotalVehicleCount() }
                            val reqSets = contract.getRequiredTrainSetsCount(route)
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

                                            if (contract.isCommercial) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = Color(0xFF0284C7).copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.45f))
                                                ) {
                                                    Text(
                                                        text = "KOMERČNÍ",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF38BDF8),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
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
                                                    else -> "OK (${assignedTrains.size}/$reqSets sp., $totalCars v.)"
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

                                    val reqCapPerTrain = contract.requirements?.requiredCapacityPerTrain ?: route.requiredCapacity
                                    val totalRequiredSeats = reqCapPerTrain * reqSets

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
                                                Text(
                                                    text = if (reqSets > 1) "Kapacita ($reqSets sp.)" else "Kapacita vlaku",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "$totalSeats / $totalRequiredSeats míst",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = if (totalSeats >= totalRequiredSeats && assignedTrains.isNotEmpty()) SignalGreen else SignalRed
                                                )
                                                Text(
                                                    text = "Nasazeno ${assignedTrains.size} / $reqSets sp. ($totalCars v.)",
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
                                                Text(
                                                    text = if (contract.isCommercial) "Jízdné" else "Kompenzace",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = if (contract.isCommercial) {
                                                        "${numberFormat.format(contract.agreedTicketPrice.roundToInt())} Kč (${route.dailyTrips / 2} p.)"
                                                    } else {
                                                        "${numberFormat.format(contract.agreedCompensationPerRound)} Kč"
                                                    },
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
                                                Text(
                                                    text = if (contract.isCommercial) "Režim" else "Smlouva",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = if (contract.isCommercial) "Bez dotace" else "ještě ${contract.contractRoundsLeft} / ${contract.contractRoundsTotal} kol",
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
                                                    val occSuffix = if (res.actualOccupancyPercent > 0) {
                                                        val expectedText = contract.marketConditions?.let { mc ->
                                                            " / oč. ${((mc.minOccupancyPercent + mc.maxOccupancyPercent) / 2.0).roundToInt()} %"
                                                        } ?: ""
                                                        " (${res.actualOccupancyPercent} %$expectedText)"
                                                    } else ""
                                                    Text("Cestující: ${numberFormat.format(res.passengersCarried)}$occSuffix", fontSize = 11.sp)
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

                                    // Manage Vehicles & Commercial Settings Buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (contract.isCommercial) {
                                            OutlinedButton(
                                                onClick = { commercialToEdit = contract to route },
                                                modifier = Modifier
                                                    .weight(0.95f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("edit_commercial_contract_${route.id}"),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Cena / spoje", fontSize = 11.5.sp)
                                            }
                                        }
                                        Button(
                                            onClick = { routeToManage = route },
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("manage_route_trains_${route.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = ModuleRoutesColor)
                                        ) {
                                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (assignedTrains.isEmpty()) {
                                                    "Přiřadit soupravy (0/$reqSets)"
                                                } else {
                                                    "Soupravy (${assignedTrains.size}/$reqSets)"
                                                },
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
            } else if (selectedTab == 1) {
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
                            val tenderPlan = remember(tender, route) {
                                TenderCostEstimateCalculator.calculateTrainPlan(route, tender.requirements)
                            }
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
                                            Text(
                                                text = if (tenderPlan.neededSetsCount > 1) {
                                                    "${tender.requirements.requiredCapacityPerTrain} / vlak (${tenderPlan.neededSetsCount}× = ${tender.requirements.requiredCapacityPerTrain * tenderPlan.neededSetsCount} míst)"
                                                } else {
                                                    "${tender.requirements.requiredCapacityPerTrain} míst (1 souprava)"
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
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
                                                            text = "Kompenzace: ${perVlKm.roundToInt()} Kč/vlkm (${numberFormat.format(playerBid.requestedCompensationPerRound)} Kč/kolo) • ${playerBid.plannedTrainSetsCount}× souprava (${playerBid.carsPerSet} voz.)",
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
                                            onClick = { onOpenTenderPage(tender) },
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
            } else {
                item(key = "commercial_network_planner_item") {
                    CommercialNetworkPlanner(
                        state = state,
                        onLaunchCommercialRoute = { path, customName, dailyPairs, ticketPrice ->
                            onLaunchCommercialRoute(path, customName, dailyPairs, ticketPrice)
                            selectedTab = 0
                        },
                        onManageRouteTrains = { route -> routeToManage = route },
                        onEditCommercialRoute = { contract, route -> commercialToEdit = contract to route }
                    )
                }
            }
        }

        // Compositions Management Dialog (omezeno na požadovaný počet souprav smlouvy)
        routeToManage?.let { route ->
            val contract = state.activeContracts.find { it.routeId == route.id }
            val assignedIds = contract?.assignedTrainUnitIds ?: emptyList()
            val requiredSets = contract?.getRequiredTrainSetsCount(route)
                ?: TenderCostEstimateCalculator.calculateTrainPlan(
                    route,
                    TenderRequirements(
                        dailyTrainPairs = (route.dailyTrips / 2).coerceAtLeast(1),
                        requiredCapacityPerTrain = route.requiredCapacity,
                        requiredTraction = route.traction,
                        requiresEtcs = route.requiresEtcs,
                        requiresLowFloor = route.requiresLowFloor
                    )
                ).neededSetsCount.coerceAtLeast(1)
            val isAtTrainSetLimit = assignedIds.size >= requiredSets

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
                            text = "${route.code} • ${route.name} (Nasazeno ${assignedIds.size} / $requiredSets souprav)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                text = {
                    Column {
                        Text(
                            text = if (requiredSets <= 1) {
                                "Tato linka požaduje přesně 1 soupravu. Vyberte vozidlo z depa:"
                            } else {
                                "Tato linka požaduje nejvýše $requiredSets souprav. Vyberte vozidla z depa:"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isAtTrainSetLimit) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = SignalAmber.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (requiredSets <= 1) {
                                            "Linka vyžaduje pouze 1 soupravu a limit je naplněn. Chcete-li nasadit jinou, nejprve stávající odeberte."
                                        } else {
                                            "Dosažen maximální počet souprav ($requiredSets/$requiredSets). Pro změnu nejprve některou odeberte."
                                        },
                                        fontSize = 11.sp,
                                        color = SignalAmber,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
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
                                    val canToggle = isAssignedHere || !isAtTrainSetLimit

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isAssignedHere) SignalGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        border = BorderStroke(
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
                                                enabled = canToggle,
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isAssignedHere) SignalRed else SignalAmber,
                                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("toggle_train_assignment_${unit.id}")
                                            ) {
                                                Text(
                                                    text = when {
                                                        isAssignedHere -> "Odebrat"
                                                        isAtTrainSetLimit -> "Limit"
                                                        else -> "+ Přidat"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = when {
                                                        isAssignedHere -> Color.White
                                                        isAtTrainSetLimit -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        else -> Color.Black
                                                    },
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
                    val isCommercialContract = contract?.isCommercial == true
                    OutlinedButton(
                        onClick = {
                            onCancelContract(route.id)
                            routeToManage = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalRed)
                    ) {
                        Text(
                            text = if (isCommercialContract) "Ukončit provoz (bez sankce)" else "Vypovědět smlouvu",
                            color = SignalRed,
                            fontSize = 12.sp
                        )
                    }
                }
            )
        }

        // Dialog pro úpravu komerční linky (jízdenky 0..180 % a denní páry 1..10)
        commercialToEdit?.let { (contract, route) ->
            val refFare = remember(route.id) {
                CzechCommercialNetwork.calculateReferenceTicketPrice(route.distanceKm, route.category)
            }
            var pairs by remember(contract.routeId) { mutableIntStateOf((route.dailyTrips / 2).coerceIn(1, 10)) }
            var pct by remember(contract.routeId) {
                mutableIntStateOf(CommercialEconomyEngine.computePercentFromPrice(refFare, contract.agreedTicketPrice))
            }
            val currentPrice = CommercialEconomyEngine.computePriceFromPercent(refFare, pct)

            AlertDialog(
                onDismissRequest = { commercialToEdit = null },
                title = {
                    Column {
                        Text("Upravit komerční linku", fontWeight = FontWeight.Bold)
                        Text("${route.code} • ${route.name}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Frekvence spojů", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("$pairs párů/den (${pairs * 2} spojů)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = pairs.toFloat(),
                            onValueChange = { pairs = it.roundToInt().coerceIn(1, 10) },
                            valueRange = 1f..10f,
                            steps = 8,
                            modifier = Modifier.testTag("edit_commercial_pairs_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Cena jízdenky (0–180 %)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("${numberFormat.format(currentPrice.roundToInt())} Kč ($pct %)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (pct == 0) SignalAmber else SignalGreen)
                        }
                        Slider(
                            value = pct.toFloat(),
                            onValueChange = { pct = it.roundToInt().coerceIn(0, 180) },
                            valueRange = 0f..180f,
                            modifier = Modifier.testTag("edit_commercial_price_slider")
                        )
                        Text(
                            text = "Tržní základ: ${numberFormat.format(refFare.roundToInt())} Kč • Rozsah od 0 Kč (0 %) po ${numberFormat.format((refFare * 1.8).roundToInt())} Kč (180 %)",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onUpdateCommercialRoute(route.id, pairs, currentPrice)
                            commercialToEdit = null
                        },
                        modifier = Modifier.testTag("save_commercial_edit_button")
                    ) {
                        Text("Uložit změny")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { commercialToEdit = null }) {
                        Text("Zrušit")
                    }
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


