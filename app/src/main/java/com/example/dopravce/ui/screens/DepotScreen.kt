package com.example.dopravce.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.example.dopravce.ui.components.VehicleImage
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
    onRetrofitEtcs: (OwnedTrainUnit) -> Unit = {},
    onRetrofitWifi: (OwnedTrainUnit) -> Unit = {},
    onRenameTrain: (OwnedTrainUnit, String) -> Unit = { _, _ -> }
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    var selectedTab by remember { mutableStateOf(0) }
    var catalogFilter by remember { mutableStateOf<VehicleKind?>(null) }
    var trainToSell by remember { mutableStateOf<OwnedTrainUnit?>(null) }
    var trainToRename by remember { mutableStateOf<OwnedTrainUnit?>(null) }
    var renameInputText by remember { mutableStateOf("") }
    var leadUnitToAttachCar by remember { mutableStateOf<OwnedTrainUnit?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("depot_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(16.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "VOZOVÉ DEPO A SESTAVOVÁNÍ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = ModuleDepotColor,
                            letterSpacing = 1.1.sp
                        )
                    )
                    Text(
                        text = "Vozový park a soupravy",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Surface(
                    color = ModuleDepotColor,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${state.ownedTrains.size} vozidel v depu",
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
                contentColor = ModuleDepotColor
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Moje soupravy (${state.ownedTrains.size})", fontSize = 11.5.sp) },
                    modifier = Modifier.testTag("tab_my_trains")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Nová vozidla (${TrainCatalog.allSpecs.size})", fontSize = 11.5.sp) },
                    modifier = Modifier.testTag("tab_catalog_trains")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Bazar ojetin (${state.usedMarketListings.size})", fontSize = 11.5.sp) },
                    modifier = Modifier.testTag("tab_used_trains")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            // Find all vehicles that are already attached to some lead unit
            val attachedCarIds = state.ownedTrains.flatMap { it.attachedCarIds }.toSet()
            // Leading vehicles (units and locomotives)
            val leadUnits = state.ownedTrains.filter { unit ->
                val spec = TrainCatalog.getById(unit.specId)
                spec.canLeadTrain && !attachedCarIds.contains(unit.id)
            }
            // Standalone unattached passenger cars
            val unattachedCars = state.ownedTrains.filter { unit ->
                val spec = TrainCatalog.getById(unit.specId)
                spec.isPassengerCar && !attachedCarIds.contains(unit.id)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "Provozní soupravy a hnací vozidla (${leadUnits.size}):",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    )
                }

                if (leadUnits.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nemáte žádné hnací vozidlo (lokomotivu nebo motorový vůz). Zakupte je v katalogu.",
                                fontSize = 12.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                items(leadUnits, key = { it.id }) { unit ->
                    val spec = TrainCatalog.getById(unit.specId)
                    val assignedRoute = state.activeContracts.find { it.assignedTrainUnitIds.contains(unit.id) }?.let {
                        RouteCatalog.getById(it.routeId)
                    }
                    val totalSeats = unit.getCompositionSeats(state.ownedTrains)
                    val attachedCars = unit.attachedCarIds.mapNotNull { carId ->
                        state.ownedTrains.find { it.id == carId }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    ) {
                                        Text(
                                            text = unit.customName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        IconButton(
                                            onClick = {
                                                trainToRename = unit
                                                renameInputText = unit.customName
                                            },
                                            modifier = Modifier
                                                .size(24.dp)
                                                .testTag("rename_button_${unit.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Přejmenovat ${unit.customName}",
                                                tint = ModuleDepotColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${spec.modelName} • „${spec.nickname}“",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }

                                Surface(
                                    color = if (spec.traction == TractionType.ELECTRIC) Color(0xFF0284C7).copy(alpha = 0.2f) else SignalAmber.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = spec.traction.displayName,
                                        color = if (spec.traction == TractionType.ELECTRIC) Color(0xFF0284C7) else SignalAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            VehicleImage(spec = spec, height = 90)

                            Spacer(modifier = Modifier.height(8.dp))

                            // Parameters Grid (2 clean rows)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Kapacita: $totalSeats míst",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Spolehlivost: ${spec.baseReliability} %",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (spec.isLowFloor) "Nízkopodlažní ✓" else "Vysokopodlažní",
                                    fontSize = 11.sp,
                                    color = if (spec.isLowFloor) SignalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Trakce: ${spec.traction.displayName}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Attached Cars Section (Sestavování souprav)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Řazení soupravy (${unit.getTotalVehicleCount()} vozidel):",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        TextButton(
                                            onClick = { leadUnitToAttachCar = unit },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Připojit vůz", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // Lead vehicle entry
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.DirectionsTransit, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "1. ${spec.modelName} (hnací, ${spec.seats} míst)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Attached cars list
                                    attachedCars.forEachIndexed { cIdx, car ->
                                        val carSpec = TrainCatalog.getById(car.specId)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Train, contentDescription = null, tint = SteelGray80, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${cIdx + 2}. ${car.customName} (+${carSpec.seats} míst)",
                                                    fontSize = 11.sp
                                                )
                                            }

                                            IconButton(
                                                onClick = { onDetachCar(unit.id, car.id) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.LinkOff, contentDescription = "Odpojit", tint = SignalRed, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Condition Bar
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Technický stav vozidla:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "${unit.conditionPercent} %",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            unit.conditionPercent > 80 -> SignalGreen
                                            unit.conditionPercent > 40 -> SignalAmber
                                            else -> SignalRed
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { unit.conditionPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = when {
                                        unit.conditionPercent > 80 -> SignalGreen
                                        unit.conditionPercent > 40 -> SignalAmber
                                        else -> SignalRed
                                    },
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Assigned route notice
                            if (assignedRoute != null) {
                                Surface(
                                    color = SignalGreen.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.AltRoute, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Nasazeno na lince: ${assignedRoute.name}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = SignalGreen
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Vozidlo stojí v depu jako provozní záloha.",
                                    fontSize = 11.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Modernization & Retrofit (ETCS and Wi-Fi)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Palubní výbava a modernizace:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    // ETCS Status / Retrofit
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (unit.hasEtcs) Icons.Default.Shield else Icons.Default.GppBad,
                                                contentDescription = null,
                                                tint = if (unit.hasEtcs) SignalGreen else SteelGray60,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (unit.hasEtcs) "Zabezpečovač ETCS L2: Aktivní ✓" else "Zabezpečovač ETCS: Chybí",
                                                fontSize = 11.sp,
                                                fontWeight = if (unit.hasEtcs) FontWeight.Bold else FontWeight.Normal,
                                                color = if (unit.hasEtcs) SignalGreen else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = if (unit.hasEtcs) "Vozidlo smí jezdit na tratích pod výhradním provozem ETCS" else "Nutný pro koridory Ex a páteřní linky S1, S2, S7, S9",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 22.dp)
                                        )
                                        if (!unit.hasEtcs && spec.canRetrofitEtcs) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            FilledTonalButton(
                                                onClick = { onRetrofitEtcs(unit) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.padding(start = 22.dp)
                                            ) {
                                                Icon(Icons.Default.BuildCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Dovybavit ETCS (350 000 Kč)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Wi-Fi Status / Installation
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (unit.hasWifi) Icons.Default.Wifi else Icons.Default.WifiOff,
                                                contentDescription = null,
                                                tint = if (unit.hasWifi) ModuleDepotColor else SteelGray60,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (unit.hasWifi) "Palubní Wi-Fi: Aktivní ✓" else "Palubní Wi-Fi: Chybí",
                                                fontSize = 11.sp,
                                                fontWeight = if (unit.hasWifi) FontWeight.Bold else FontWeight.Normal,
                                                color = if (unit.hasWifi) ModuleDepotColor else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = if (unit.hasWifi) "+5 % ke spokojenosti a tržbám z jízdného" else "Zvyšuje tržby ze spojů",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 22.dp)
                                        )
                                        if (!unit.hasWifi) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            FilledTonalButton(
                                                onClick = { onRetrofitWifi(unit) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.padding(start = 22.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Instalovat Wi-Fi (60 000 Kč)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Action buttons: Repair & Resale
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (unit.conditionPercent < 100) {
                                    val repairCost = ((100 - unit.conditionPercent) * 1200L).coerceAtLeast(5000L)
                                    Button(
                                        onClick = { onRepairTrain(unit) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ModuleDepotColor),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Oprava (${numberFormat.format(repairCost)} Kč)", fontSize = 11.sp, maxLines = 1)
                                    }
                                }

                                val resale = (spec.minResaleValue * (unit.conditionPercent / 100.0)).toLong()
                                OutlinedButton(
                                    onClick = { trainToSell = unit },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalRed),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Prodat (${numberFormat.format(resale)} Kč)", fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Standalone unattached passenger cars section
                if (unattachedCars.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Odstavené přípojné a osobní vozy (${unattachedCars.size}):",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = SignalAmber)
                        )
                    }

                    items(unattachedCars, key = { it.id }) { car ->
                        val carSpec = TrainCatalog.getById(car.specId)
                        val resale = (carSpec.minResaleValue * (car.conditionPercent / 100.0)).toLong()

                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    ) {
                                        Text(text = car.customName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        IconButton(
                                            onClick = {
                                                trainToRename = car
                                                renameInputText = car.customName
                                            },
                                            modifier = Modifier
                                                .size(24.dp)
                                                .testTag("rename_button_${car.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Přejmenovat ${car.customName}",
                                                tint = ModuleDepotColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${carSpec.modelName} • ${carSpec.seats} míst • Stav: ${car.conditionPercent} %",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { trainToSell = car },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalRed)
                                    ) {
                                        Text("Prodat (${numberFormat.format(resale)} Kč)", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (selectedTab == 1) {
            // Catalog List
            Column(modifier = Modifier.fillMaxSize()) {
                // Filter chips (horizontally scrollable on narrow screens)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = catalogFilter == null,
                        onClick = { catalogFilter = null },
                        label = { Text("Vše", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = catalogFilter == VehicleKind.UNIT,
                        onClick = { catalogFilter = VehicleKind.UNIT },
                        label = { Text("Jednotky", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = catalogFilter == VehicleKind.LOCOMOTIVE,
                        onClick = { catalogFilter = VehicleKind.LOCOMOTIVE },
                        label = { Text("Lokomotivy", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = catalogFilter == VehicleKind.PASSENGER_CAR,
                        onClick = { catalogFilter = VehicleKind.PASSENGER_CAR },
                        label = { Text("Vozy", fontSize = 11.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val filteredCatalog = TrainCatalog.allSpecs.filter { spec ->
                    catalogFilter == null || spec.kind == catalogFilter
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredCatalog, key = { it.id }) { spec ->
                        val canAfford = state.money >= spec.purchaseCost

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
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = spec.modelName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "„${spec.nickname}“ • ${spec.kind.displayName}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary)
                                        )
                                    }

                                    Surface(
                                        color = if (spec.traction == TractionType.ELECTRIC) Color(0xFF0284C7) else SignalAmber,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = spec.traction.name,
                                            color = Color.Black,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = spec.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 18.sp
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                VehicleImage(spec = spec, height = 100)

                                Spacer(modifier = Modifier.height(10.dp))

                                // Specs Grid (Responsive 2x2)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        MetricBadge("Kapacita", "${spec.seats} míst")
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        MetricBadge("Spolehlivost", "${spec.baseReliability} %")
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        MetricBadge(
                                            "Spotřeba",
                                            if (spec.traction == TractionType.DIESEL) "${spec.fuelPer100Km.toInt()} l / 100km" else "${spec.fuelPer100Km.toInt()} kWh / 100km"
                                        )
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        MetricBadge("Nízkopodlažnost", if (spec.isLowFloor) "Ano ✓" else "Ne")
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Purchase Button & Price
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Pořizovací cena:",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${numberFormat.format(spec.purchaseCost)} Kč",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (canAfford) SignalGreen else SignalRed
                                            )
                                        )
                                    }

                                    Button(
                                        onClick = { onBuyTrain(spec) },
                                        enabled = canAfford,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                                        modifier = Modifier.testTag("buy_train_${spec.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingCart,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Koupit", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Tab 2: Bazar ojetých vozidel
            Column(modifier = Modifier.fillMaxSize()) {
                // Info banner
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = SignalAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bazar ojetých vozidel a výprodeje dep",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Ojetá vozidla jsou levnější, ale mají opotřebení. Pokud stav klesne pod 60 %, hrozí na trati technická porucha. Po nákupu je doporučeno provést dílenskou opravu!",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (state.usedMarketListings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Storefront,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Aktuálně nejsou v bazaru žádné nabídky.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onRefreshMarket,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Obnovit nabídky")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.usedMarketListings, key = { it.id }) { listing ->
                            val spec = TrainCatalog.getById(listing.specId)
                            val canAfford = state.money >= listing.purchasePrice
                            val discountPercent = (((spec.purchaseCost - listing.purchasePrice).toDouble() / spec.purchaseCost) * 100).toInt()

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = listing.customName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = SignalGreen.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "-$discountPercent %",
                                                        color = SignalGreen,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${spec.modelName} • ${spec.kind.displayName} • ${spec.traction.displayName}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        // Condition badge
                                        val conditionColor = when {
                                            listing.conditionPercent >= 70 -> SignalGreen
                                            listing.conditionPercent >= 60 -> SignalAmber
                                            else -> SignalRed
                                        }
                                        Surface(
                                            color = conditionColor.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (listing.conditionPercent < 60) Icons.Default.Warning else Icons.Default.Build,
                                                    contentDescription = null,
                                                    tint = conditionColor,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Stav: ${listing.conditionPercent} %",
                                                    color = conditionColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Vehicle preview banner
                                    VehicleImage(
                                        spec = spec,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(90.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Seller note
                                    if (listing.sellerNote.isNotEmpty()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "\"${listing.sellerNote}\"",
                                                fontSize = 11.sp,
                                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }

                                    // Metrics row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            MetricBadge("Kapacita", "${spec.seats} míst")
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            MetricBadge("Najeto", "${numberFormat.format(listing.mileageKm)} km")
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            MetricBadge("Nízkopodlažnost", if (spec.isLowFloor) "Ano ✓" else "Ne")
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Price & Buy button
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Cena v bazaru (nový: ${numberFormat.format(spec.purchaseCost)} Kč):",
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${numberFormat.format(listing.purchasePrice)} Kč",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (canAfford) SignalGreen else SignalRed
                                                )
                                            )
                                        }

                                        Button(
                                            onClick = { onBuyUsedTrain(listing) },
                                            enabled = canAfford,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                                            modifier = Modifier.testTag("buy_used_${listing.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ShoppingCart,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Koupit ojetinu", color = Color.Black, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Attach Car Modal Dialog
    leadUnitToAttachCar?.let { leadUnit ->
        val attachedCarIds = state.ownedTrains.flatMap { it.attachedCarIds }.toSet()
        val availableCars = state.ownedTrains.filter { car ->
            val spec = TrainCatalog.getById(car.specId)
            spec.isPassengerCar && !attachedCarIds.contains(car.id)
        }

        AlertDialog(
            onDismissRequest = { leadUnitToAttachCar = null },
            title = {
                Text("Připojit vůz k ${leadUnit.customName}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                if (availableCars.isEmpty()) {
                    Text(
                        text = "V depu nemáte žádný volný osobní ani přípojný vůz (např. Btax, Bdmtee, Bmz). Můžete si jej zakoupit v záložce Katalog.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Vyberte volný vůz z depa k připojení:", fontSize = 12.sp)
                        availableCars.forEach { car ->
                            val carSpec = TrainCatalog.getById(car.specId)
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = car.customName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(text = "${carSpec.modelName} (+${carSpec.seats} míst)", fontSize = 11.sp, color = SignalAmber)
                                    }

                                    Button(
                                        onClick = {
                                            onAttachCar(leadUnit.id, car.id)
                                            leadUnitToAttachCar = null
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SignalAmber)
                                    ) {
                                        Text("Připojit", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { leadUnitToAttachCar = null }) {
                    Text("Zavřít")
                }
            }
        )
    }

    // Confirmation dialog for selling train
    trainToSell?.let { unit ->
        val spec = TrainCatalog.getById(unit.specId)
        val resale = (spec.minResaleValue * (unit.conditionPercent / 100.0)).toLong()
        AlertDialog(
            onDismissRequest = { trainToSell = null },
            title = { Text("Prodej vozidla") },
            text = {
                Text("Opravdu chcete prodat vozidlo ${unit.customName} za částku ${numberFormat.format(resale)} Kč?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSellTrain(unit)
                        trainToSell = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalRed)
                ) {
                    Text("Prodat")
                }
            },
            dismissButton = {
                TextButton(onClick = { trainToSell = null }) {
                    Text("Zrušit")
                }
            }
        )
    }

    // Modal dialog for renaming train / vehicle
    trainToRename?.let { unit ->
        AlertDialog(
            onDismissRequest = { trainToRename = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = ModuleDepotColor, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Přejmenovat vozidlo", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Zadejte nové označení nebo jméno soupravy:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = renameInputText,
                        onValueChange = { renameInputText = it },
                        singleLine = true,
                        label = { Text("Název vozidla") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_train_input"),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameInputText.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameTrain(unit, trimmed)
                        }
                        trainToRename = null
                    },
                    enabled = renameInputText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ModuleDepotColor),
                    modifier = Modifier.testTag("rename_train_confirm_button")
                ) {
                    Text("Uložit", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { trainToRename = null },
                    modifier = Modifier.testTag("rename_train_cancel_button")
                ) {
                    Text("Zrušit")
                }
            }
        )
    }
}
}

@Composable
private fun MetricBadge(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
