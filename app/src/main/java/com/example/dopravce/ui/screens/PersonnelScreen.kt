package com.example.dopravce.ui.screens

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonnelScreen(
    state: GameState,
    onHireDriver: (DriverLicenseApplication) -> Unit,
    onFireDriver: (TrainDriver) -> Unit,
    onUpskillDriverTraction: (String, TractionType) -> Unit,
    onUpskillDriverEtcs: (String) -> Unit,
    onHireConductors: (List<String>, ConductorRole) -> Unit,
    onFireConductor: (TrainConductor) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showDriverLicenseForm by remember { mutableStateOf(false) }
    var driverDialogInitialCount by remember { mutableStateOf(1) }
    var driverDialogInitialTractions by remember { mutableStateOf(setOf(TractionType.DIESEL)) }
    var driverDialogInitialEtcs by remember { mutableStateOf(false) }

    var showHireConductorDialog by remember { mutableStateOf<ConductorRole?>(null) }
    var conductorDialogInitialCount by remember { mutableStateOf(1) }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("cs", "CZ")) }
    val coverage = remember(state.drivers, state.conductors, state.ownedTrains, state.activeContracts) {
        state.getFleetCrewCoverage()
    }
    val existingStaffNames = remember(state.drivers, state.conductors) {
        (state.drivers.map { it.name } + state.conductors.map { it.name }).toSet()
    }
    val totalSalaryPerRound = remember(state.drivers, state.conductors) {
        state.drivers.sumOf { it.salaryPerRound } + state.conductors.sumOf { it.salaryPerRound }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("personnel_screen"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PERSONÁL & POSÁDKY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = ModulePersonnelColor,
                            letterSpacing = 1.1.sp
                        )
                    )
                    Text(
                        text = "Lokomotivní a vlakové čety",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Surface(
                    color = ModulePersonnelColor,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${state.drivers.size} strojv. • ${state.conductors.size} četa",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${numberFormat.format(totalSalaryPerRound)} Kč/kolo",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Přehled obsazenosti linek & varování nedostatku čety
            FleetCrewCoverageCard(
                coverage = coverage,
                hasActiveContracts = state.activeContracts.isNotEmpty(),
                onQuickHireDrivers = { count, needsElectric, needsEtcs ->
                    driverDialogInitialCount = count
                    driverDialogInitialTractions = if (needsElectric) {
                        setOf(TractionType.DIESEL, TractionType.ELECTRIC)
                    } else {
                        setOf(TractionType.DIESEL)
                    }
                    driverDialogInitialEtcs = needsEtcs
                    selectedTab = 0
                    showDriverLicenseForm = true
                },
                onQuickHireConductors = { role, count ->
                    conductorDialogInitialCount = count
                    selectedTab = 1
                    showHireConductorDialog = role
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Tabs
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = ModulePersonnelColor
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Strojvedoucí (${state.drivers.size})") },
                    modifier = Modifier.testTag("tab_drivers")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Vlakové čety (${state.conductors.size})") },
                    modifier = Modifier.testTag("tab_conductors")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedTab == 0) {
                // DRIVERS (Lokomotivní čety)
                Column(modifier = Modifier.fillMaxSize()) {
                    Button(
                        onClick = {
                            driverDialogInitialCount = 1
                            val fleetNeedsElec = state.ownedTrains.any { TrainCatalog.getById(it.specId).traction == TractionType.ELECTRIC }
                            val fleetNeedsEtcs = state.activeContracts.any { RouteCatalog.getById(it.routeId).requiresEtcs }
                            driverDialogInitialTractions = if (fleetNeedsElec) {
                                setOf(TractionType.DIESEL, TractionType.ELECTRIC)
                            } else {
                                setOf(TractionType.DIESEL)
                            }
                            driverDialogInitialEtcs = fleetNeedsEtcs
                            showDriverLicenseForm = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("open_driver_license_form_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ModulePersonnelColor)
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Nábor & Žádost o licenci strojvedoucího (DÚ)",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (state.drivers.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Zatím nemáte žádné strojvedoucí.", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Jména se při náboru generují automaticky, stačí zvolit kvalifikaci a složit zkoušku D1.",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.drivers, key = { it.id }) { driver ->
                                val assignedTrain = state.ownedTrains.find { it.id == driver.assignedTrainUnitId }
                                val assignedRoute = assignedTrain?.let { unit ->
                                    state.activeContracts
                                        .find { it.assignedTrainUnitIds.contains(unit.id) }
                                        ?.let { RouteCatalog.getById(it.routeId) }
                                }
                                DriverCard(
                                    driver = driver,
                                    assignedTrain = assignedTrain,
                                    assignedRoute = assignedRoute,
                                    numberFormat = numberFormat,
                                    onUpskillTraction = { traction -> onUpskillDriverTraction(driver.id, traction) },
                                    onUpskillEtcs = { onUpskillDriverEtcs(driver.id) },
                                    onFire = { onFireDriver(driver) }
                                )
                            }
                        }
                    }
                }
            } else {
                // CONDUCTORS (Vlakové čety)
                Column(modifier = Modifier.fillMaxSize()) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = RailwayBlue40.copy(alpha = 0.18f)),
                        border = BorderStroke(1.dp, RailwayBlue40.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Automatické obsazování vlakových čet:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("• Sólo motorák (1 vůz): Vlaková četa není nutná (stačí strojvedoucí).", fontSize = 11.sp)
                            Text("• 2–5 vozů v soupravě: Povinný vlakvedoucí (volný průvodčí se nasadí automaticky pro vyšší tržby).", fontSize = 11.sp)
                            Text("• 6 a více vozů: Povinný vlakvedoucí i průvodčí.", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                conductorDialogInitialCount = coverage.missingVlakvedouciCount.coerceIn(1, 5)
                                showHireConductorDialog = ConductorRole.VLAKVEDOUCI
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_hire_vlakvedouci_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RailwayBlue40)
                        ) {
                            Text("Nábor vlakvedoucího", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                conductorDialogInitialCount = coverage.missingPruvodciCount.coerceIn(1, 5)
                                showHireConductorDialog = ConductorRole.PRUVODCI
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_hire_pruvodci_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857))
                        ) {
                            Text("Nábor průvodčího", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (state.conductors.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Zatím nemáte žádné vlakvedoucí ani průvodčí.", fontSize = 12.sp)
                                Text(
                                    text = "Pro sólo motoráky 810 nejsou potřeba, pro delší soupravy je hromadně naberte výše.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.conductors, key = { it.id }) { conductor ->
                                val assignedRoute = conductor.assignedRouteId?.let { RouteCatalog.getById(it) }
                                ConductorCard(
                                    conductor = conductor,
                                    assignedRoute = assignedRoute,
                                    numberFormat = numberFormat,
                                    onFire = { onFireConductor(conductor) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Driver License Application Dialog
    if (showDriverLicenseForm) {
        DriverLicenseDialog(
            currentMoney = state.money,
            existingStaffNames = existingStaffNames,
            initialCandidateCount = driverDialogInitialCount,
            initialTractions = driverDialogInitialTractions,
            initialEtcs = driverDialogInitialEtcs,
            onDismiss = { showDriverLicenseForm = false },
            onSubmitApplication = { application ->
                onHireDriver(application)
                showDriverLicenseForm = false
            }
        )
    }

    // Bulk & Random-Name Conductor Hire Dialog
    showHireConductorDialog?.let { role ->
        ConductorHireDialog(
            role = role,
            existingStaffNames = existingStaffNames,
            initialCount = conductorDialogInitialCount,
            onDismiss = { showHireConductorDialog = null },
            onConfirmHire = { names, chosenRole ->
                onHireConductors(names, chosenRole)
                showHireConductorDialog = null
            }
        )
    }
}
