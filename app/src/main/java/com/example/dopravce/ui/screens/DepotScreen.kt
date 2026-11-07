package com.example.dopravce.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.dopravce.ui.components.*
import com.example.dopravce.ui.screens.depot.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepotScreen(
    state: GameState,
    onBuyTrain: (TrainSpecification) -> Unit,
    onBuyUsedTrain: (UsedTrainListing) -> Unit = {},
    onRefreshMarket: () -> Unit = {},
    onSellTrain: (OwnedTrainUnit) -> Unit,
    onRepairTrain: (OwnedTrainUnit) -> Unit,
    onAttachCar: (leadUnitId: String, carUnitId: String) -> Unit = { _, _ -> },
    onDetachCar: (leadUnitId: String, carUnitId: String) -> Unit = { _, _ -> },
    onDisassembleComposition: (leadUnitId: String) -> Unit = {},
    onToggleTrainAssignment: (routeId: String, trainUnitId: String) -> Unit = { _, _ -> },
    onRetrofitEtcs: (OwnedTrainUnit) -> Unit = {},
    onRetrofitWifi: (OwnedTrainUnit) -> Unit = {},
    onRenameTrain: (OwnedTrainUnit, String) -> Unit = { _, _ -> }
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    var selectedTab by remember { mutableStateOf(0) }
    var myVehiclesSubCategoryTab by remember { mutableStateOf(0) }
    var catalogCategoryFilter by remember { mutableStateOf<VehicleKind?>(null) }

    // Dialog state holders
    var leadUnitToAttach by remember { mutableStateOf<OwnedTrainUnit?>(null) }
    var leadUnitToAssignRoute by remember { mutableStateOf<OwnedTrainUnit?>(null) }
    var vehicleToSell by remember { mutableStateOf<OwnedTrainUnit?>(null) }
    var vehicleToRename by remember { mutableStateOf<OwnedTrainUnit?>(null) }

    // Build logical compositions from physical owned trains with zero duplication
    val compositions = remember(state.ownedTrains, state.activeContracts) {
        TrainCompositionHelper.buildCompositions(state.ownedTrains, state.activeContracts)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DispatchBackground)
            .testTag("depot_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 720.dp
        val contentModifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = if (isTablet) 24.dp else 12.dp,
                vertical = 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // OCC SCADA TOP CONSOLE HEADER
            item(key = "depot_top_header") {
                Box(modifier = contentModifier) {
                    DispatchConsoleCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Obrazový hero banner depa
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(105.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_depot_workshop),
                                    contentDescription = "Železniční depo a dílny",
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
                                                    DispatchNavy.copy(alpha = 0.85f)
                                                )
                                            )
                                        )
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DispatchConsoleLed(isActive = true, color = DispatchTeal, size = 8.dp)
                                Text(
                                    text = "VOZOVÝ PARK",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = DispatchTeal,
                                        letterSpacing = 1.2.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Správa drážních vozidel a řazení souprav",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = DispatchTextLight
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Rámeček s počtem vozidel umístěný pod textem
                            Surface(
                                color = DispatchNavy,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, DispatchBorder)
                            ) {
                                Text(
                                    text = "${state.ownedTrains.size} vlastněných vozidel (${compositions.size} souprav)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = DispatchTeal
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Informace o aktivní kartě zobrazené NAD voličem obrazovek
                            when (selectedTab) {
                                0 -> {
                                    val totalSeatsInFleet = compositions.sumOf { it.totalSeats }
                                    val assignedCount = compositions.count { it.assignedRouteId != null }
                                    val reserveCount = compositions.size - assignedCount
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(DispatchConsoleSurface)
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("KAPACITA SOUPRAV", fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = DispatchSubtext)
                                            Text("${numberFormat.format(totalSeatsInFleet)} míst", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = DispatchTextLight)
                                        }
                                        Box(modifier = Modifier.width(1.dp).height(22.dp).background(DispatchBorder))
                                        Column {
                                            Text("NA LINKÁCH", fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = DispatchSubtext)
                                            Text("$assignedCount v provozu", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = DispatchGreen)
                                        }
                                        Box(modifier = Modifier.width(1.dp).height(22.dp).background(DispatchBorder))
                                        Column {
                                            Text("ZÁLOHA", fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = DispatchSubtext)
                                            Text("$reserveCount v depu", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = DispatchAmber)
                                        }
                                    }
                                }
                                1 -> {
                                    val units = state.ownedTrains.count { TrainCatalog.getById(it.specId).kind == VehicleKind.UNIT }
                                    val locos = state.ownedTrains.count { TrainCatalog.getById(it.specId).kind == VehicleKind.LOCOMOTIVE }
                                    val cars = state.ownedTrains.count { TrainCatalog.getById(it.specId).kind == VehicleKind.PASSENGER_CAR }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(DispatchConsoleSurface)
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("JEDNOTKY", fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = DispatchSubtext)
                                            Text("$units ks", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = DispatchTeal)
                                        }
                                        Box(modifier = Modifier.width(1.dp).height(22.dp).background(DispatchBorder))
                                        Column {
                                            Text("LOKOMOTIVY", fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = DispatchSubtext)
                                            Text("$locos ks", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = DispatchTeal)
                                        }
                                        Box(modifier = Modifier.width(1.dp).height(22.dp).background(DispatchBorder))
                                        Column {
                                            Text("PŘÍPOJNÉ VOZY", fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, color = DispatchSubtext)
                                            Text("$cars ks", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = DispatchTeal)
                                        }
                                    }
                                }
                                2 -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(DispatchConsoleSurface)
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = DispatchGreen, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "Tovární katalog • ${TrainCatalog.allSpecs.size} modelů s garancí 100 % stavu a nulového nájezdu",
                                            fontSize = 11.sp,
                                            color = DispatchSubtext
                                        )
                                    }
                                }
                                3 -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(DispatchConsoleSurface)
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Storefront, contentDescription = null, tint = DispatchAmber, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "${state.usedMarketListings.size} nabídek ojetých vozidel • Kompletní obměna každé kolo",
                                            fontSize = 11.sp,
                                            color = DispatchSubtext
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4 PRIMARY CONSOLE TABS (Volič obrazovek)
            item(key = "depot_primary_tabs") {
                Box(modifier = contentModifier) {
                    PrimaryTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = DispatchNavy,
                        contentColor = DispatchTeal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .testTag("depot_primary_tabs")
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Text(
                                    text = "Soupravy (${compositions.size})",
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("tab_formation")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Text(
                                    text = "Vozidla (${state.ownedTrains.size})",
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("tab_my_trains")
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = {
                                Text(
                                    text = "Nová vozidla",
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("tab_catalog_trains")
                        )
                        Tab(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            text = {
                                Text(
                                    text = "Bazar (${state.usedMarketListings.size})",
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("tab_used_trains")
                        )
                    }
                }
            }

            // ACTIVE WINDOW CONTENT (Directly inside root scroll container)
            when (selectedTab) {
                0 -> {
                    trainFormationItems(
                        state = state,
                        compositions = compositions,
                        contentModifier = contentModifier,
                        onAttachCarClick = { lead -> leadUnitToAttach = lead },
                        onDetachCarClick = { leadId, carId -> onDetachCar(leadId, carId) },
                        onDisassembleClick = { leadId -> onDisassembleComposition(leadId) },
                        onAssignRouteClick = { lead -> leadUnitToAssignRoute = lead },
                        onRenameClick = { unit -> vehicleToRename = unit },
                        onRepairTrain = onRepairTrain,
                        onNavigateToCatalog = { selectedTab = 2 }
                    )
                }
                1 -> {
                    myVehiclesItems(
                        state = state,
                        compositions = compositions,
                        subCategoryTab = myVehiclesSubCategoryTab,
                        onSubCategoryTabChange = { myVehiclesSubCategoryTab = it },
                        contentModifier = contentModifier,
                        onRepairTrain = onRepairTrain,
                        onRetrofitEtcs = onRetrofitEtcs,
                        onRetrofitWifi = onRetrofitWifi,
                        onSellClick = { unit -> vehicleToSell = unit },
                        onRenameClick = { unit -> vehicleToRename = unit },
                        onSwitchToFormationTab = { selectedTab = 0 }
                    )
                }
                2 -> {
                    newVehiclesItems(
                        state = state,
                        categoryFilter = catalogCategoryFilter,
                        onCategoryFilterChange = { catalogCategoryFilter = it },
                        contentModifier = contentModifier,
                        onBuyTrain = onBuyTrain
                    )
                }
                3 -> {
                    usedMarketItems(
                        state = state,
                        contentModifier = contentModifier,
                        onBuyUsedTrain = onBuyUsedTrain,
                        onRefreshMarket = onRefreshMarket
                    )
                }
            }

            // Bottom safe breathing room
            item(key = "depot_bottom_spacing") {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        // DIALOGS
        leadUnitToAttach?.let { lead ->
            AttachVehicleDialog(
                leadUnit = lead,
                state = state,
                onAttach = { carUnitId ->
                    onAttachCar(lead.id, carUnitId)
                    leadUnitToAttach = null
                },
                onDismiss = { leadUnitToAttach = null }
            )
        }

        leadUnitToAssignRoute?.let { lead ->
            AssignRouteDialog(
                leadUnit = lead,
                state = state,
                onToggleAssignment = { routeId ->
                    onToggleTrainAssignment(routeId, lead.id)
                    leadUnitToAssignRoute = null
                },
                onDismiss = { leadUnitToAssignRoute = null }
            )
        }

        vehicleToSell?.let { unit ->
            SellVehicleDialog(
                unit = unit,
                numberFormat = numberFormat,
                onConfirmSell = {
                    onSellTrain(unit)
                    vehicleToSell = null
                },
                onDismiss = { vehicleToSell = null }
            )
        }

        vehicleToRename?.let { unit ->
            RenameVehicleDialog(
                unit = unit,
                onConfirmRename = { newName ->
                    onRenameTrain(unit, newName)
                    vehicleToRename = null
                },
                onDismiss = { vehicleToRename = null }
            )
        }
    }
}
