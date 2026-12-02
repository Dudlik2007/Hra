package com.example.dopravce.ui.screens.depot

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.dopravce.ui.components.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun TrainFormationView(
    state: GameState,
    compositions: List<TrainCompositionSummary>,
    onAttachCarClick: (leadUnit: OwnedTrainUnit) -> Unit,
    onDetachCarClick: (leadUnitId: String, carUnitId: String) -> Unit,
    onDisassembleClick: (leadUnitId: String) -> Unit,
    onAssignRouteClick: (leadUnit: OwnedTrainUnit) -> Unit,
    onRenameClick: (unit: OwnedTrainUnit) -> Unit,
    onRepairTrain: (unit: OwnedTrainUnit) -> Unit,
    onNavigateToCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    val totalSeatsInFleet = compositions.sumOf { it.totalSeats }
    val assignedCount = compositions.count { it.assignedRouteId != null }
    val reserveCount = compositions.size - assignedCount

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("train_formation_terminal"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        trainFormationItems(
            state = state,
            compositions = compositions,
            contentModifier = Modifier.fillMaxWidth(),
            onAttachCarClick = onAttachCarClick,
            onDetachCarClick = onDetachCarClick,
            onDisassembleClick = onDisassembleClick,
            onAssignRouteClick = onAssignRouteClick,
            onRenameClick = onRenameClick,
            onRepairTrain = onRepairTrain,
            onNavigateToCatalog = onNavigateToCatalog
        )
    }
}

fun androidx.compose.foundation.lazy.LazyListScope.trainFormationItems(
    state: GameState,
    compositions: List<TrainCompositionSummary>,
    contentModifier: Modifier = Modifier,
    onAttachCarClick: (leadUnit: OwnedTrainUnit) -> Unit,
    onDetachCarClick: (leadUnitId: String, carUnitId: String) -> Unit,
    onDisassembleClick: (leadUnitId: String) -> Unit,
    onAssignRouteClick: (leadUnit: OwnedTrainUnit) -> Unit,
    onRenameClick: (unit: OwnedTrainUnit) -> Unit,
    onRepairTrain: (unit: OwnedTrainUnit) -> Unit,
    onNavigateToCatalog: () -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))


    // Empty state when player owns 0 lead vehicles
    if (compositions.isEmpty()) {
        item(key = "formation_empty_state") {
            Box(modifier = contentModifier) {
                DispatchConsoleCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("formation_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsTransit,
                            contentDescription = null,
                            tint = DispatchSubtext,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Žádná provozní souprava",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = DispatchTextLight
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ve vozovém parku se nenachází žádné hnací vozidlo (jednotka nebo lokomotiva). Pořiďte první vozidlo v Továrním katalogu nebo v Bazaru ojetin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DispatchSubtext,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onNavigateToCatalog,
                            colors = ButtonDefaults.buttonColors(containerColor = DispatchTeal),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("goto_catalog_button")
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Otevřít Tovární katalog", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // List of operational compositions
    items(compositions, key = { "comp_${it.id}" }) { composition ->
        Box(modifier = contentModifier) {
            CompositionCard(
                composition = composition,
                state = state,
                numberFormat = numberFormat,
                onAttachCarClick = { onAttachCarClick(composition.leadUnit) },
                onDetachCarClick = { carId -> onDetachCarClick(composition.leadUnit.id, carId) },
                onDisassembleClick = { onDisassembleClick(composition.leadUnit.id) },
                onAssignRouteClick = { onAssignRouteClick(composition.leadUnit) },
                onRenameClick = onRenameClick,
                onRepairTrain = onRepairTrain
            )
        }
    }
}

@Composable
private fun CompositionCard(
    composition: TrainCompositionSummary,
    state: GameState,
    numberFormat: NumberFormat,
    onAttachCarClick: () -> Unit,
    onDetachCarClick: (carId: String) -> Unit,
    onDisassembleClick: () -> Unit,
    onAssignRouteClick: () -> Unit,
    onRenameClick: (unit: OwnedTrainUnit) -> Unit,
    onRepairTrain: (unit: OwnedTrainUnit) -> Unit
) {
    val leadSpec = TrainCatalog.getById(composition.leadUnit.specId)
    val assignedRoute = composition.assignedRouteId?.let { state.resolveRoute(it) }

    DispatchConsoleCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("composition_card_${composition.id}")
    ) {
        // Consist Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = composition.customName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = DispatchTextLight
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(
                        onClick = { onRenameClick(composition.leadUnit) },
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("rename_composition_${composition.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Přejmenovat soupravu",
                            tint = DispatchSubtext,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Text(
                    text = "${leadSpec.modelName} • ${leadSpec.nickname}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchSubtext,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Kompaktní stavový štítek (krátký, nikdy nedeformuje levý sloupec)
            if (assignedRoute != null) {
                Surface(
                    color = DispatchGreen.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, DispatchGreen.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        DispatchConsoleLed(isActive = true, color = DispatchGreen, size = 6.dp)
                        Text(
                            text = "Linka ${assignedRoute.lineDesignation}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = DispatchGreen
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                Surface(
                    color = DispatchAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, DispatchAmber.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        DispatchConsoleLed(isActive = true, color = DispatchAmber, size = 6.dp)
                        Text(
                            text = "Záloha v depu",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = DispatchAmber
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Celý název přiřazené linky na samostatném řádku pod hlavičkou
        if (assignedRoute != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = DispatchGreen.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, DispatchGreen.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${assignedRoute.lineDesignation}: ${assignedRoute.name}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = DispatchGreen
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Vehicle Artwork / Image
        VehicleImage(
            spec = leadSpec,
            modifier = Modifier.fillMaxWidth(),
            height = 95
        )

        Spacer(modifier = Modifier.height(12.dp))

        // VISUAL CONSIST DIAGRAM (Hnací stroj ══ Vůz 1 ══ Vůz 2 ...)
        Text(
            text = "SCHÉMA ŘAZENÍ SOUPRAVY (${composition.totalVehicleCount} VOZIDEL):",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = DispatchTeal,
                letterSpacing = 1.sp
            )
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(DispatchConsoleSurface)
                .horizontalScroll(rememberScrollState())
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Lead Unit Block
            ConsistVehicleBlock(
                title = composition.leadUnit.customName,
                subtitle = "${leadSpec.modelName} (${composition.leadUnit.conditionPercent} %)",
                isLead = true,
                onRename = { onRenameClick(composition.leadUnit) },
                onRepair = { onRepairTrain(composition.leadUnit) },
                needsRepair = composition.leadUnit.conditionPercent < 100,
                onDetach = null
            )

            // Attached vehicles (cars and other units)
            composition.attachedCars.forEach { car ->
                val carSpec = TrainCatalog.getById(car.specId)
                ConsistCoupler()
                ConsistVehicleBlock(
                    title = car.customName,
                    subtitle = "${carSpec.modelName} (${car.conditionPercent} %)",
                    isLead = false,
                    onRename = { onRenameClick(car) },
                    onRepair = { onRepairTrain(car) },
                    needsRepair = car.conditionPercent < 100,
                    onDetach = { onDetachCarClick(car.id) }
                )
            }

            composition.attachedUnits.forEach { unit ->
                val unitSpec = TrainCatalog.getById(unit.specId)
                ConsistCoupler()
                ConsistVehicleBlock(
                    title = unit.customName,
                    subtitle = "${unitSpec.modelName} (${unit.conditionPercent} %)",
                    isLead = false,
                    onRename = { onRenameClick(unit) },
                    onRepair = { onRepairTrain(unit) },
                    needsRepair = unit.conditionPercent < 100,
                    onDetach = { onDetachCarClick(unit.id) }
                )
            }

            // Quick add connector
            ConsistCoupler()
            Surface(
                onClick = onAttachCarClick,
                color = DispatchDarkNavy,
                border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("attach_car_button_${composition.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.AddLink, contentDescription = "Připojit", tint = DispatchTeal, modifier = Modifier.size(16.dp))
                    Text("+ Připojit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DispatchTeal)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Telemetry Metrics Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetricChip(
                label = "KAPACITA",
                value = "${composition.totalSeats} míst",
                icon = Icons.Default.AirlineSeatReclineNormal,
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = "SPOTŘEBA",
                value = if (composition.traction == TractionType.DIESEL) {
                    "${composition.totalFuelPer100Km.toInt()} l/100"
                } else {
                    "${composition.totalFuelPer100Km.toInt()} kWh/100"
                },
                icon = Icons.Default.Speed,
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = "PRŮM. STAV",
                value = "${composition.avgCondition} %",
                icon = Icons.Default.Build,
                valueColor = if (composition.minCondition < 50) DispatchRed else if (composition.minCondition < 80) DispatchAmber else DispatchGreen,
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = "ETCS L2",
                value = if (composition.hasEtcs) "AKTIVNÍ" else "CHYBÍ",
                icon = Icons.Default.Security,
                valueColor = if (composition.hasEtcs) DispatchGreen else DispatchSubtext,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Total consist repair cost
        val vehiclesNeedingRepair = composition.allVehicles.filter { it.conditionPercent < 100 }
        val totalConsistRepairCost = vehiclesNeedingRepair.sumOf { v ->
            v.calculateRepairCost(TrainCatalog.getById(v.specId))
        }

        // Terminal Actions
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (vehiclesNeedingRepair.isNotEmpty()) {
                val canAffordConsistRepair = state.money >= totalConsistRepairCost
                Button(
                    onClick = {
                        vehiclesNeedingRepair.forEach { v ->
                            onRepairTrain(v)
                        }
                    },
                    enabled = canAffordConsistRepair,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DispatchTeal,
                        disabledContainerColor = DispatchBorder.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("repair_composition_${composition.id}")
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Opravit soupravu (${numberFormat.format(totalConsistRepairCost)} Kč)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Assign / Unassign route
                OutlinedButton(
                    onClick = onAssignRouteClick,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (assignedRoute != null) DispatchAmber else DispatchTeal
                    ),
                    border = BorderStroke(1.dp, if (assignedRoute != null) DispatchAmber else DispatchTeal),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("assign_route_composition_${composition.id}")
                ) {
                    Icon(
                        imageVector = if (assignedRoute != null) Icons.Default.SwapHoriz else Icons.Default.AltRoute,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (assignedRoute != null) "Změnit linku" else "Přiřadit linku",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Disassemble composition (only enabled if composition has attached cars/units)
                val hasAttached = composition.attachedCars.isNotEmpty() || composition.attachedUnits.isNotEmpty()
                Button(
                    onClick = onDisassembleClick,
                    enabled = hasAttached,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DispatchRed.copy(alpha = 0.85f),
                        disabledContainerColor = DispatchBorder.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("disassemble_composition_${composition.id}")
                ) {
                    Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Rozpustit",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsistCoupler() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(3.dp)
                .background(DispatchTeal.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun ConsistVehicleBlock(
    title: String,
    subtitle: String,
    isLead: Boolean,
    onRename: (() -> Unit)? = null,
    onRepair: (() -> Unit)? = null,
    needsRepair: Boolean = false,
    onDetach: (() -> Unit)? = null
) {
    Surface(
        color = if (isLead) DispatchNavy else DispatchDarkNavy,
        border = BorderStroke(1.dp, if (isLead) DispatchTeal else DispatchBorder),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isLead) Icons.Default.Train else Icons.Default.DirectionsTransit,
                contentDescription = null,
                tint = if (isLead) DispatchTeal else DispatchSubtext,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = DispatchTextLight,
                        fontSize = 10.5.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = DispatchSubtext,
                        fontSize = 9.sp
                    ),
                    maxLines = 1
                )
            }

            if (onRename != null) {
                IconButton(
                    onClick = onRename,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Přejmenovat",
                        tint = DispatchSubtext,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (onRepair != null && needsRepair) {
                IconButton(
                    onClick = onRepair,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = "Opravit vozidlo",
                        tint = DispatchAmber,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (onDetach != null) {
                IconButton(
                    onClick = onDetach,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Odpojit vůz",
                        tint = DispatchRed,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    valueColor: Color = DispatchTextLight
) {
    Surface(
        color = DispatchConsoleSurface,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(icon, contentDescription = null, tint = DispatchSubtext, modifier = Modifier.size(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = DispatchSubtext
                    )
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = valueColor
                ),
                maxLines = 1
            )
        }
    }
}
