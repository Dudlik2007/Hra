package com.example.dopravce.ui.screens.depot

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.dopravce.ui.components.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MyVehiclesView(
    state: GameState,
    compositions: List<TrainCompositionSummary>,
    onRepairTrain: (OwnedTrainUnit) -> Unit,
    onRetrofitEtcs: (OwnedTrainUnit) -> Unit,
    onRetrofitWifi: (OwnedTrainUnit) -> Unit,
    onSellClick: (OwnedTrainUnit) -> Unit,
    onRenameClick: (OwnedTrainUnit) -> Unit,
    onSwitchToFormationTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subCategoryTab by remember { mutableStateOf(0) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("my_vehicles_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        myVehiclesItems(
            state = state,
            compositions = compositions,
            subCategoryTab = subCategoryTab,
            onSubCategoryTabChange = { subCategoryTab = it },
            contentModifier = Modifier.fillMaxWidth(),
            onRepairTrain = onRepairTrain,
            onRetrofitEtcs = onRetrofitEtcs,
            onRetrofitWifi = onRetrofitWifi,
            onSellClick = onSellClick,
            onRenameClick = onRenameClick,
            onSwitchToFormationTab = onSwitchToFormationTab
        )
    }
}

fun androidx.compose.foundation.lazy.LazyListScope.myVehiclesItems(
    state: GameState,
    compositions: List<TrainCompositionSummary>,
    subCategoryTab: Int,
    onSubCategoryTabChange: (Int) -> Unit,
    contentModifier: Modifier = Modifier,
    onRepairTrain: (OwnedTrainUnit) -> Unit,
    onRetrofitEtcs: (OwnedTrainUnit) -> Unit,
    onRetrofitWifi: (OwnedTrainUnit) -> Unit,
    onSellClick: (OwnedTrainUnit) -> Unit,
    onRenameClick: (OwnedTrainUnit) -> Unit,
    onSwitchToFormationTab: () -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    // Map which vehicle is attached to which lead
    val attachedToMap = mutableMapOf<String, String>()
    state.ownedTrains.forEach { lead ->
        lead.attachedCarIds.forEach { childId ->
            attachedToMap[childId] = lead.customName
        }
    }

    val physicalUnits = state.ownedTrains.filter { TrainCatalog.getById(it.specId).kind == VehicleKind.UNIT }
    val physicalLocomotives = state.ownedTrains.filter { TrainCatalog.getById(it.specId).kind == VehicleKind.LOCOMOTIVE }
    val physicalCars = state.ownedTrains.filter { TrainCatalog.getById(it.specId).kind == VehicleKind.PASSENGER_CAR }

    // Sub-category Selector
    item(key = "my_vehicles_subcategory_tabs") {
        Box(modifier = contentModifier) {
            ScrollableTabRow(
                selectedTabIndex = subCategoryTab,
                containerColor = DispatchNavy,
                contentColor = DispatchTeal,
                edgePadding = 0.dp,
                divider = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .testTag("my_vehicles_subcategory_tabs")
            ) {
                Tab(
                    selected = subCategoryTab == 0,
                    onClick = { onSubCategoryTabChange(0) },
                    text = { Text("Soupravy (${compositions.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("subtab_compositions")
                )
                Tab(
                    selected = subCategoryTab == 1,
                    onClick = { onSubCategoryTabChange(1) },
                    text = { Text("Jednotky (${physicalUnits.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("subtab_units")
                )
                Tab(
                    selected = subCategoryTab == 2,
                    onClick = { onSubCategoryTabChange(2) },
                    text = { Text("Lokomotivy (${physicalLocomotives.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("subtab_locomotives")
                )
                Tab(
                    selected = subCategoryTab == 3,
                    onClick = { onSubCategoryTabChange(3) },
                    text = { Text("Vozy (${physicalCars.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("subtab_cars")
                )
            }
        }
    }

    when (subCategoryTab) {
        0 -> {
            // SOUSEDÍCÍ PŘEHLED SESTAV
            item(key = "compositions_overview_header") {
                Box(modifier = contentModifier) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Soupravy sdružují vlastněná vozidla (bez duplikace)",
                            style = MaterialTheme.typography.bodySmall,
                            color = DispatchSubtext
                        )
                        OutlinedButton(
                            onClick = onSwitchToFormationTab,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DispatchTeal),
                            border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("overview_goto_formation")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sestavování", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (compositions.isEmpty()) {
                item(key = "compositions_overview_empty") {
                    Box(modifier = contentModifier) {
                        DispatchConsoleCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Dosud nebyla sestavena žádná souprava.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DispatchSubtext,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }

            items(compositions, key = { "my_comp_${it.id}" }) { comp ->
                val leadSpec = TrainCatalog.getById(comp.leadUnit.specId)
                val assignedRoute = comp.assignedRouteId?.let { RouteCatalog.getById(it) }

                Box(modifier = contentModifier) {
                    DispatchConsoleCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DispatchConsoleLed(
                                        isActive = true,
                                        color = if (comp.minCondition < 50) DispatchRed else if (comp.minCondition < 80) DispatchAmber else DispatchGreen,
                                        size = 8.dp
                                    )
                                    Text(
                                        text = comp.customName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = DispatchTextLight
                                        )
                                    )
                                }
                                Text(
                                    text = "${leadSpec.modelName} • ${comp.totalVehicleCount} vozidel • ${comp.totalSeats} míst",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DispatchSubtext
                                )
                            }

                            if (assignedRoute != null) {
                                Text(
                                    text = assignedRoute.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = DispatchGreen
                                    )
                                )
                            } else {
                                Text(
                                    text = "V depu (Záloha)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = DispatchAmber
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        1 -> {
            emitPhysicalVehicles(
                vehicles = physicalUnits,
                attachedToMap = attachedToMap,
                state = state,
                numberFormat = numberFormat,
                categoryTitle = "Elektrické a motorové jednotky",
                contentModifier = contentModifier,
                onRepairTrain = onRepairTrain,
                onRetrofitEtcs = onRetrofitEtcs,
                onRetrofitWifi = onRetrofitWifi,
                onSellClick = onSellClick,
                onRenameClick = onRenameClick
            )
        }
        2 -> {
            emitPhysicalVehicles(
                vehicles = physicalLocomotives,
                attachedToMap = attachedToMap,
                state = state,
                numberFormat = numberFormat,
                categoryTitle = "Nezávislé lokomotivy",
                contentModifier = contentModifier,
                onRepairTrain = onRepairTrain,
                onRetrofitEtcs = onRetrofitEtcs,
                onRetrofitWifi = onRetrofitWifi,
                onSellClick = onSellClick,
                onRenameClick = onRenameClick
            )
        }
        3 -> {
            emitPhysicalVehicles(
                vehicles = physicalCars,
                attachedToMap = attachedToMap,
                state = state,
                numberFormat = numberFormat,
                categoryTitle = "Přípojné a osobní vozy",
                contentModifier = contentModifier,
                onRepairTrain = onRepairTrain,
                onRetrofitEtcs = onRetrofitEtcs,
                onRetrofitWifi = onRetrofitWifi,
                onSellClick = onSellClick,
                onRenameClick = onRenameClick
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.emitPhysicalVehicles(
    vehicles: List<OwnedTrainUnit>,
    attachedToMap: Map<String, String>,
    state: GameState,
    numberFormat: NumberFormat,
    categoryTitle: String,
    contentModifier: Modifier,
    onRepairTrain: (OwnedTrainUnit) -> Unit,
    onRetrofitEtcs: (OwnedTrainUnit) -> Unit,
    onRetrofitWifi: (OwnedTrainUnit) -> Unit,
    onSellClick: (OwnedTrainUnit) -> Unit,
    onRenameClick: (OwnedTrainUnit) -> Unit
) {
    if (vehicles.isEmpty()) {
        item(key = "empty_$categoryTitle") {
            Box(modifier = contentModifier) {
                DispatchConsoleCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "V kategorii \"$categoryTitle\" nevlastníte žádné vozidlo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DispatchSubtext,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }

    items(vehicles, key = { "my_veh_${it.id}" }) { unit ->
        Box(modifier = contentModifier) {
            PhysicalVehicleCard(
                unit = unit,
                attachedToMap = attachedToMap,
                state = state,
                numberFormat = numberFormat,
                onRepairTrain = onRepairTrain,
                onRetrofitEtcs = onRetrofitEtcs,
                onRetrofitWifi = onRetrofitWifi,
                onSellClick = onSellClick,
                onRenameClick = onRenameClick
            )
        }
    }
}

@Composable
private fun PhysicalVehicleCard(
    unit: OwnedTrainUnit,
    attachedToMap: Map<String, String>,
    state: GameState,
    numberFormat: NumberFormat,
    onRepairTrain: (OwnedTrainUnit) -> Unit,
    onRetrofitEtcs: (OwnedTrainUnit) -> Unit,
    onRetrofitWifi: (OwnedTrainUnit) -> Unit,
    onSellClick: (OwnedTrainUnit) -> Unit,
    onRenameClick: (OwnedTrainUnit) -> Unit
) {
    val spec = TrainCatalog.getById(unit.specId)
    val attachedInLead = attachedToMap[unit.id]
    val isAssignedToRoute = state.activeContracts.any { it.assignedTrainUnitIds.contains(unit.id) }
    val hasAttachedChildren = unit.attachedCarIds.isNotEmpty()

    // A vehicle is locked from selling if attached to another lead, or assigned to a route, or has attached cars
    val canSell = !isAssignedToRoute && attachedInLead == null && !hasAttachedChildren && state.ownedTrains.size > 1
    val repairCost = unit.calculateRepairCost(spec)

    DispatchConsoleCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vehicle_card_${unit.id}")
    ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = unit.customName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = DispatchTextLight
                                )
                            )
                            IconButton(
                                onClick = { onRenameClick(unit) },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Přejmenovat", tint = DispatchSubtext, modifier = Modifier.size(12.dp))
                            }
                        }
                        Text(
                            text = "${spec.modelName} • ${spec.nickname} (${spec.powerSystemDisplay})",
                            style = MaterialTheme.typography.bodySmall,
                            color = DispatchSubtext
                        )
                    }

                    // Operational status tag
                    if (attachedInLead != null) {
                        Surface(
                            color = DispatchTeal.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "V sestavě: $attachedInLead",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = DispatchTeal, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    } else if (isAssignedToRoute) {
                        Surface(
                            color = DispatchGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, DispatchGreen.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Na lince (Aktivní)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = DispatchGreen, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Surface(
                            color = DispatchAmber.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, DispatchAmber.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Volné v depu",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = DispatchAmber, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Condition bar
                val condColor = if (unit.conditionPercent >= 80) DispatchGreen else if (unit.conditionPercent >= 50) DispatchAmber else DispatchRed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TECHNICKÝ STAV: ${unit.conditionPercent} %",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = condColor
                        )
                    )
                    Text(
                        text = "Nájezd: ${numberFormat.format(unit.totalKilometers)} km",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = DispatchSubtext
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { unit.conditionPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = condColor,
                    trackColor = DispatchConsoleSurface
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Equipment & Retrofit Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // ETCS status / button
                    if (unit.hasEtcs) {
                        Surface(
                            color = DispatchGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, DispatchGreen.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = DispatchGreen, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ETCS L2", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DispatchGreen)
                            }
                        }
                    } else if (spec.canRetrofitEtcs) {
                        OutlinedButton(
                            onClick = { onRetrofitEtcs(unit) },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DispatchTeal),
                            border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("retrofit_etcs_${unit.id}")
                        ) {
                            Text("+ ETCS (350k)", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Wi-Fi status / button
                    if (unit.hasWifi) {
                        Surface(
                            color = DispatchGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, DispatchGreen.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = DispatchGreen, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wi-Fi OK", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DispatchGreen)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onRetrofitWifi(unit) },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DispatchTeal),
                            border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("retrofit_wifi_${unit.id}")
                        ) {
                            Text("+ Wi-Fi (60k)", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Actions: Repair & Sell
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Repair button
                    val needsRepair = unit.conditionPercent < 100
                    Button(
                        onClick = { onRepairTrain(unit) },
                        enabled = needsRepair && state.money >= repairCost,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DispatchTeal,
                            disabledContainerColor = DispatchBorder.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("repair_train_${unit.id}")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (needsRepair) "Opravit (${numberFormat.format(repairCost)} Kč)" else "100 % stav",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Sell button
                    val resalePrice = (spec.minResaleValue * (unit.conditionPercent / 100.0)).toLong()
                    OutlinedButton(
                        onClick = { onSellClick(unit) },
                        enabled = canSell,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DispatchRed,
                            disabledContentColor = DispatchSubtext.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, if (canSell) DispatchRed else DispatchBorder),
                        modifier = Modifier.testTag("sell_train_${unit.id}")
                    ) {
                        Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Prodat (${numberFormat.format(resalePrice)} Kč)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
    }
}

