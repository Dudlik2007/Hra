package com.example.dopravce.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.GameState
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hlavní horní lišta aplikace (FinancialTopBar)
 * Umístění v kódu:
 * - Komponenta: app/src/main/java/com/example/dopravce/ui/components/FinancialTopBar.kt
 * - Použití v layoutu: app/src/main/java/com/example/MainActivity.kt (v bloku Scaffold: topBar = { FinancialTopBar(...) })
 */
@Composable
fun FinancialTopBar(
    state: GameState,
    onTitleClick: () -> Unit = {},
    onManualSave: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onOpenOffice: () -> Unit = {}
) {
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("cs-CZ")) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("cs-CZ")) }
    val savedTimeStr = remember(state.lastSavedTimestamp) {
        if (state.lastSavedTimestamp > 0) timeFormat.format(Date(state.lastSavedTimestamp)) else "Nové"
    }

    var showOverflowMenu by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .testTag("financial_top_bar")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Hlavní řádek: Identita společnosti + Stav kola + Rychlé akce
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vlevo: Logo + Název společnosti + Kolo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onTitleClick() }
                        .padding(vertical = 2.dp, horizontal = 2.dp)
                ) {
                    // Stylová ikona dopravce
                    Surface(
                        color = ModuleDispatchColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DirectionsTransit,
                                contentDescription = "Logo společnosti",
                                tint = ModuleDispatchColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = state.companyName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Odznak kola
                        val roundBadgeColor = when {
                            state.currentRound == 0 -> ModuleDispatchColor
                            state.isEndlessMode -> SignalGreen
                            else -> ModuleDepotColor
                        }

                        Surface(
                            color = roundBadgeColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, roundBadgeColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = when {
                                    state.currentRound == 0 -> "KOLO 0 • PŘÍPRAVA"
                                    state.isEndlessMode -> "∞ KOLO ${state.currentRound}"
                                    else -> "KOLO ${state.currentRound} / ${state.maxRounds}"
                                },
                                color = roundBadgeColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Vpravo: Zvýrazněná pokladna & Rychlá tlačítka
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Hlavní finanční ukazatel v přehledné pilulce
                    Surface(
                        color = if (state.money >= 0) SignalGreen.copy(alpha = 0.12f) else SignalRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = if (state.money >= 0) SignalGreen.copy(alpha = 0.4f) else SignalRed.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = "Finance",
                                tint = if (state.money >= 0) SignalGreen else SignalRed,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${numberFormat.format(state.money)} Kč",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.money >= 0) SignalGreen else SignalRed
                            )
                        }
                    }

                    // Tlačítko rychlého uložení
                    IconButton(
                        onClick = onManualSave,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("manual_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Uložit hru ($savedTimeStr)",
                            tint = SignalGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Tlačítko Žebříček
                    IconButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("top_bar_leaderboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Žebříček",
                            tint = ModuleLeaderboardColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Tlačítko Tutoriál / Nápověda
                    IconButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("top_bar_tutorial_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Nápověda a tutoriál",
                            tint = ModuleDispatchColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Více možností (Úřad, Zásady soukromí) přes kompaktní rozbalovací menu
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("top_bar_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Další možnosti",
                                tint = SteelGray60,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Drážní úřad", fontSize = 13.sp) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenOffice()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = ModuleOfficeColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("menu_item_office")
                            )

                            HorizontalDivider()

                            DropdownMenuItem(
                                text = { Text("Zásady soukromí", fontSize = 13.sp) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenPrivacyPolicy()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Security,
                                        contentDescription = null,
                                        tint = SteelGray60,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("menu_item_privacy")
                            )
                        }
                    }
                }
            }

            // Jemný oddělovač mezi hlavičkou a provozními ukazateli
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                thickness = 0.8.dp
            )

            // Spodní pásek provozních zdrojů (palivo, elektřina, catering, vozidla, linky)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Nafta (Diesel)
                ResourcePill(
                    icon = Icons.Default.LocalGasStation,
                    iconTint = ModuleFinanceColor,
                    label = "Nafta",
                    value = "${numberFormat.format(state.dieselLiters.toInt())} l",
                    isWarning = state.dieselLiters < 300.0
                )

                // Elektřina
                ResourcePill(
                    icon = Icons.Default.Bolt,
                    iconTint = Color(0xFF0284C7),
                    label = "Proud",
                    value = String.format(Locale.US, "%.1f MWh", state.electricityMWh),
                    isWarning = state.electricityMWh < 1.0
                )

                // Káva & Catering
                ResourcePill(
                    icon = Icons.Default.Coffee,
                    iconTint = Color(0xFFD97706),
                    label = "Káva",
                    value = "${state.coffeeBags} ks",
                    isWarning = state.coffeeBags == 0
                )

                // Počet vlaků ve flotile
                ResourcePill(
                    icon = Icons.Default.DirectionsTransit,
                    iconTint = ModuleDepotColor,
                    label = "Vozidla",
                    value = "${state.ownedTrains.size} ks",
                    isWarning = state.ownedTrains.isEmpty() && state.currentRound > 0
                )

                // Aktivní linky
                ResourcePill(
                    icon = Icons.AutoMirrored.Filled.AltRoute,
                    iconTint = ModuleRoutesColor,
                    label = "Linky",
                    value = "${state.activeContracts.size}",
                    isWarning = state.activeContracts.isEmpty() && state.currentRound > 0
                )
            }
        }
    }
}

@Composable
private fun ResourcePill(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    isWarning: Boolean
) {
    Surface(
        color = if (isWarning) SignalRed.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isWarning) SignalRed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isWarning) SignalRed else iconTint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$label: ",
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = value,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isWarning) SignalRed else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

