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
fun DepotScreen(
    state: GameState,
    onBuyTrain: (TrainSpecification) -> Unit,
    onSellTrain: (OwnedTrainUnit) -> Unit,
    onRepairTrain: (OwnedTrainUnit) -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    var selectedTab by remember { mutableStateOf(0) }
    var trainToSell by remember { mutableStateOf<OwnedTrainUnit?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("depot_screen")
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "VOZOVÉ DEPO A NÁKUP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = SignalAmber,
                        letterSpacing = 1.1.sp
                    )
                )
                Text(
                    text = "Správa vozového parku",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Surface(
                color = RailwayBlue40,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "${state.ownedTrains.size} souprav",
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
                text = { Text("Moje vozidla (${state.ownedTrains.size})") },
                modifier = Modifier.testTag("tab_my_trains")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Katalog k prodeji (${TrainCatalog.allSpecs.size})") },
                modifier = Modifier.testTag("tab_catalog_trains")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedTab == 0) {
            // My Trains List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.ownedTrains, key = { it.id }) { unit ->
                    val spec = TrainCatalog.getById(unit.specId)
                    val assignedRoute = state.activeContracts.find { it.assignedTrainUnitId == unit.id }?.let {
                        RouteCatalog.getById(it.routeId)
                    }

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
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = unit.customName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Parameters Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Kapacita: ${spec.seats} míst",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Spolehlivost: ${spec.baseReliability} %",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (spec.isLowFloor) "Nízkopodlažní ✓" else "Vysokopodlažní",
                                    fontSize = 12.sp,
                                    color = if (spec.isLowFloor) SignalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Condition Bar
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Technický stav soupravy:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.AltRoute, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Nasazeno na: ${assignedRoute.name}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = SignalGreen
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Vozidlo stojí v depu jako provozní záloha.",
                                    fontSize = 12.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(10.dp))

                            // Action buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Repair Button
                                if (unit.conditionPercent < 100) {
                                    val repairCost = ((100 - unit.conditionPercent) * 1200L).coerceAtLeast(5000L)
                                    Button(
                                        onClick = { onRepairTrain(unit) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = RailwayBlue40)
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Servis (${numberFormat.format(repairCost)} Kč)", fontSize = 12.sp)
                                    }
                                }

                                // Sell Button
                                val resale = (spec.minResaleValue * (unit.conditionPercent / 100.0)).toLong()
                                OutlinedButton(
                                    onClick = { trainToSell = unit },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalRed)
                                ) {
                                    Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Prodat (${numberFormat.format(resale)} Kč)", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Catalog List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(TrainCatalog.allSpecs, key = { it.id }) { spec ->
                    val canAfford = state.money >= spec.purchaseCost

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
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = spec.modelName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "„${spec.nickname}“ • ${spec.category.displayName}",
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

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = spec.description,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Specs Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MetricBadge("Kapacita", "${spec.seats} míst")
                                MetricBadge("Spolehlivost", "${spec.baseReliability} %")
                                MetricBadge(
                                    "Spotřeba/100km",
                                    if (spec.traction == TractionType.DIESEL) "${spec.fuelPer100Km.toInt()} l nafty" else "${spec.fuelPer100Km.toInt()} kWh"
                                )
                                MetricBadge("Nízkopodlažnost", if (spec.isLowFloor) "Ano" else "Ne")
                            }

                            Spacer(modifier = Modifier.height(14.dp))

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
    }

    // Confirmation dialog for selling train
    trainToSell?.let { unit ->
        val spec = TrainCatalog.getById(unit.specId)
        val resale = (spec.minResaleValue * (unit.conditionPercent / 100.0)).toLong()
        AlertDialog(
            onDismissRequest = { trainToSell = null },
            title = { Text("Prodej vozidla") },
            text = {
                Text("Opravdu chcete prodat soupravu ${unit.customName} za částku ${numberFormat.format(resale)} Kč?")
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
}

@Composable
private fun MetricBadge(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
