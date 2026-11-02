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
import androidx.compose.runtime.Composable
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
fun UsedMarketView(
    state: GameState,
    onBuyUsedTrain: (UsedTrainListing) -> Unit,
    onRefreshMarket: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("used_trains_market"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        usedMarketItems(
            state = state,
            contentModifier = Modifier.fillMaxWidth(),
            onBuyUsedTrain = onBuyUsedTrain,
            onRefreshMarket = onRefreshMarket
        )
    }
}

fun androidx.compose.foundation.lazy.LazyListScope.usedMarketItems(
    state: GameState,
    contentModifier: Modifier = Modifier,
    onBuyUsedTrain: (UsedTrainListing) -> Unit,
    onRefreshMarket: () -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    // Market Header Banner
    item(key = "used_market_header") {
        Box(modifier = contentModifier) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DispatchConsoleLed(isActive = true, color = DispatchAmber, size = 8.dp)
                        Text(
                            text = "BAZAR OJETÝCH VOZIDEL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                fontFamily = FontFamily.Monospace,
                                color = DispatchAmber
                            )
                        )
                    }
                    Text(
                        text = "Nabídka se kompletně obměňuje na začátku každého kola.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DispatchSubtext
                    )
                }

                OutlinedButton(
                    onClick = onRefreshMarket,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DispatchAmber),
                    border = BorderStroke(1.dp, DispatchAmber.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("refresh_market_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Obnovit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (state.usedMarketListings.isEmpty()) {
        item(key = "used_market_empty") {
            Box(modifier = contentModifier) {
                DispatchConsoleCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Aktuálně není na bazaru žádná nabídka.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DispatchSubtext
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onRefreshMarket,
                            colors = ButtonDefaults.buttonColors(containerColor = DispatchAmber),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Generovat nové nabídky", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Listings
    items(state.usedMarketListings, key = { "used_${it.id}" }) { listing ->
        val spec = TrainCatalog.getById(listing.specId)
        val canAfford = state.money >= listing.purchasePrice
        val discountPercent = if (spec.purchaseCost > 0) {
            (((spec.purchaseCost - listing.purchasePrice) / spec.purchaseCost.toDouble()) * 100).toInt()
        } else 0
        val condColor = if (listing.conditionPercent >= 75) DispatchGreen else if (listing.conditionPercent >= 60) DispatchAmber else DispatchRed

        Box(modifier = contentModifier) {
            DispatchConsoleCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("used_listing_${listing.id}")
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = listing.customName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = DispatchTextLight
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${spec.modelName} • ${spec.nickname} (${spec.powerSystemDisplay})",
                            style = MaterialTheme.typography.bodySmall,
                            color = DispatchSubtext
                        )
                    }

                    // Price Tag and Discount under it
                    Column(horizontalAlignment = Alignment.End) {
                        Surface(
                            color = DispatchNavy,
                            border = BorderStroke(1.dp, if (canAfford) DispatchTeal else DispatchRed.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${numberFormat.format(listing.purchasePrice)} Kč",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (canAfford) DispatchGreen else DispatchRed
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        if (discountPercent > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                color = DispatchGreen.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, DispatchGreen.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Sleva $discountPercent %",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DispatchGreen
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Condition bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TECHNICKÝ STAV: ${listing.conditionPercent} %",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = condColor
                        )
                    )
                    Text(
                        text = "Najeto: ${numberFormat.format(listing.mileageKm)} km",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = DispatchSubtext
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { listing.conditionPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = condColor,
                    trackColor = DispatchConsoleSurface
                )

                // Seller note
                if (listing.sellerNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = DispatchConsoleSurface,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = DispatchSubtext, modifier = Modifier.size(14.dp))
                            Text(
                                text = listing.sellerNote,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    color = DispatchSubtext,
                                    lineHeight = 15.sp
                                )
                            )
                        }
                    }
                }

                // Equipment badges (ETCS / Wi-Fi)
                if (listing.hasEtcs || listing.hasWifi) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (listing.hasEtcs) {
                            Surface(
                                color = DispatchGreen.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, DispatchGreen.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = DispatchGreen, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ETCS L2 osazeno", fontSize = 9.5.sp, color = DispatchGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (listing.hasWifi) {
                            Surface(
                                color = DispatchTeal.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Wifi, contentDescription = null, tint = DispatchTeal, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Wi-Fi funkční", fontSize = 9.5.sp, color = DispatchTeal, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Buy button
                Button(
                    onClick = { onBuyUsedTrain(listing) },
                    enabled = canAfford,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DispatchAmber,
                        contentColor = Color.Black,
                        disabledContainerColor = DispatchBorder.copy(alpha = 0.35f),
                        disabledContentColor = DispatchSubtext
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buy_used_${listing.id}")
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canAfford) "Koupit ojetinu za ${numberFormat.format(listing.purchasePrice)} Kč" else "Nedostatek financí (${numberFormat.format(listing.purchasePrice)} Kč)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
