package com.example.dopravce.ui.screens.depot

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
fun NewVehiclesView(
    state: GameState,
    onBuyTrain: (TrainSpecification) -> Unit,
    modifier: Modifier = Modifier
) {
    var categoryFilter by remember { mutableStateOf<VehicleKind?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("new_vehicles_catalog"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        newVehiclesItems(
            state = state,
            categoryFilter = categoryFilter,
            onCategoryFilterChange = { categoryFilter = it },
            contentModifier = Modifier.fillMaxWidth(),
            onBuyTrain = onBuyTrain
        )
    }
}

fun androidx.compose.foundation.lazy.LazyListScope.newVehiclesItems(
    state: GameState,
    categoryFilter: VehicleKind?,
    onCategoryFilterChange: (VehicleKind?) -> Unit,
    contentModifier: Modifier = Modifier,
    onBuyTrain: (TrainSpecification) -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    val filteredSpecs = if (categoryFilter == null) TrainCatalog.allSpecs
    else TrainCatalog.allSpecs.filter { it.kind == categoryFilter }

    // Filter Chips Row
    item(key = "catalog_filter_chips") {
        Box(modifier = contentModifier) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_filter_chips"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = categoryFilter == null,
                        onClick = { onCategoryFilterChange(null) },
                        label = { Text("Všechny (${TrainCatalog.allSpecs.size})", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DispatchTeal,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = categoryFilter == VehicleKind.UNIT,
                        onClick = { onCategoryFilterChange(VehicleKind.UNIT) },
                        label = { Text("Jednotky", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DispatchTeal,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = categoryFilter == VehicleKind.LOCOMOTIVE,
                        onClick = { onCategoryFilterChange(VehicleKind.LOCOMOTIVE) },
                        label = { Text("Lokomotivy", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DispatchTeal,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = categoryFilter == VehicleKind.PASSENGER_CAR,
                        onClick = { onCategoryFilterChange(VehicleKind.PASSENGER_CAR) },
                        label = { Text("Osobní vozy", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DispatchTeal,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
            }
        }
    }

    // Catalog items list
    items(filteredSpecs, key = { "spec_${it.id}" }) { spec ->
        val canAfford = state.money >= spec.purchaseCost

        Box(modifier = contentModifier) {
            DispatchConsoleCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_item_${spec.id}")
            ) {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = spec.modelName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = DispatchTextLight
                                    )
                                )
                                Surface(
                                    color = if (spec.traction == TractionType.ELECTRIC) DispatchTeal.copy(alpha = 0.15f) else DispatchAmber.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, if (spec.traction == TractionType.ELECTRIC) DispatchTeal.copy(alpha = 0.5f) else DispatchAmber.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = spec.powerSystemDisplay,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (spec.traction == TractionType.ELECTRIC) DispatchTeal else DispatchAmber
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${spec.nickname} • ${spec.kind.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DispatchSubtext
                            )
                        }

                        // Purchase Price Tag
                        Surface(
                            color = DispatchNavy,
                            border = BorderStroke(1.dp, if (canAfford) DispatchTeal else DispatchRed.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${numberFormat.format(spec.purchaseCost)} Kč",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (canAfford) DispatchGreen else DispatchRed
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Vehicle artwork / image
                    VehicleImage(
                        spec = spec,
                        modifier = Modifier.fillMaxWidth(),
                        height = 105
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = DispatchSubtext,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Specs Badges Responsive Grid (never wraps letters into awkward new lines)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isWide = maxWidth >= 520.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CatalogSpecBadge(title = "KAPACITA", value = "${spec.seats} míst", valueColor = DispatchTextLight, modifier = Modifier.weight(1f))
                                CatalogSpecBadge(title = "SPOLEHLIVOST", value = "${spec.baseReliability} %", valueColor = DispatchGreen, modifier = Modifier.weight(1f))
                                CatalogSpecBadge(title = "NÍZKOPODLAŽNÍ", value = if (spec.isLowFloor) "ANO" else "NE", valueColor = if (spec.isLowFloor) DispatchTeal else DispatchSubtext, modifier = Modifier.weight(1f))
                                CatalogSpecBadge(title = "ETCS L2", value = if (spec.hasEtcsDefault) "V ZÁKLADU" else if (spec.canRetrofitEtcs) "DOVYBAVIT" else "NELZE", valueColor = if (spec.hasEtcsDefault) DispatchGreen else DispatchAmber, modifier = Modifier.weight(1f))
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CatalogSpecBadge(title = "KAPACITA", value = "${spec.seats} míst", valueColor = DispatchTextLight, modifier = Modifier.weight(1f))
                                    CatalogSpecBadge(title = "SPOLEHLIVOST", value = "${spec.baseReliability} %", valueColor = DispatchGreen, modifier = Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CatalogSpecBadge(title = "NÍZKOPODLAŽNÍ", value = if (spec.isLowFloor) "ANO" else "NE", valueColor = if (spec.isLowFloor) DispatchTeal else DispatchSubtext, modifier = Modifier.weight(1f))
                                    CatalogSpecBadge(title = "ETCS L2", value = if (spec.hasEtcsDefault) "V ZÁKLADU" else if (spec.canRetrofitEtcs) "DOVYBAVIT" else "NELZE", valueColor = if (spec.hasEtcsDefault) DispatchGreen else DispatchAmber, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Purchase Action Button
                    Button(
                        onClick = { onBuyTrain(spec) },
                        enabled = canAfford,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DispatchTeal,
                            disabledContainerColor = DispatchBorder.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buy_spec_${spec.id}")
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (canAfford) "Koupit nové vozidlo za ${numberFormat.format(spec.purchaseCost)} Kč" else "Nedostatek financí (${numberFormat.format(spec.purchaseCost)} Kč)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

@Composable
private fun CatalogSpecBadge(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DispatchConsoleSurface,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace,
                color = DispatchSubtext,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

