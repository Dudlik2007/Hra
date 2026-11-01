package com.example.dopravce.ui.components

import androidx.compose.foundation.background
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
    onOpenOffice: () -> Unit = {},
    onOpenAchievements: () -> Unit = {},
    onOpenMainMenu: () -> Unit = {}
) {
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("cs-CZ")) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("cs-CZ")) }
    val savedTimeStr = remember(state.lastSavedTimestamp) {
        if (state.lastSavedTimestamp > 0) timeFormat.format(Date(state.lastSavedTimestamp)) else "Nové"
    }
    var showOverflowMenu by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("financial_top_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Identita dopravce a aktuální kolo
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTitleClick() }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ModuleDispatchColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsTransit,
                            contentDescription = "Logo společnosti",
                            tint = ModuleDispatchColor,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = state.companyName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        val roundColor = when {
                            state.currentRound == 0 -> ModuleDispatchColor
                            state.isEndlessMode -> SignalGreen
                            else -> ModuleDepotColor
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(roundColor)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = when {
                                    state.currentRound == 0 -> "PŘÍPRAVA"
                                    state.isEndlessMode -> "NEKONEČNÝ REŽIM · KOLO ${state.currentRound}"
                                    else -> "KOLO ${state.currentRound} / ${state.maxRounds}"
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Pokladna je zvýrazněná, ale nezabírá zbytečně mnoho místa.
                Surface(
                    color = if (state.money >= 0) SignalGreen.copy(alpha = 0.10f)
                    else SignalRed.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "POKLADNA",
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${numberFormat.format(state.money)} Kč",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.money >= 0) SignalGreen else SignalRed,
                            maxLines = 1
                        )
                    }
                }

                // Méně ikon v hlavičce = přehlednější horní lišta.
                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.size(40.dp).testTag("top_bar_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Další možnosti",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Uložit hru · $savedTimeStr") },
                            onClick = { showOverflowMenu = false; onManualSave() },
                            leadingIcon = { Icon(Icons.Default.Save, contentDescription = null) },
                            modifier = Modifier.testTag("manual_save_button")
                        )
                        DropdownMenuItem(
                            text = { Text("Žebříček") },
                            onClick = { showOverflowMenu = false; onOpenLeaderboard() },
                            leadingIcon = { Icon(Icons.Default.EmojiEvents, contentDescription = null) },
                            modifier = Modifier.testTag("top_bar_leaderboard_button")
                        )
                        DropdownMenuItem(
                            text = { Text("Úspěchy a trofeje") },
                            onClick = { showOverflowMenu = false; onOpenAchievements() },
                            leadingIcon = { Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = ModuleLeaderboardColor) },
                            modifier = Modifier.testTag("top_bar_achievements_button")
                        )
                        DropdownMenuItem(
                            text = { Text("Nápověda a tutoriál") },
                            onClick = { showOverflowMenu = false; onOpenTutorial() },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null) },
                            modifier = Modifier.testTag("top_bar_tutorial_button")
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Drážní úřad") },
                            onClick = { showOverflowMenu = false; onOpenOffice() },
                            leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null, tint = ModuleOfficeColor) },
                            modifier = Modifier.testTag("menu_item_office")
                        )
                        DropdownMenuItem(
                            text = { Text("Zásady soukromí") },
                            onClick = { showOverflowMenu = false; onOpenPrivacyPolicy() },
                            leadingIcon = { Icon(Icons.Default.Security, contentDescription = null) },
                            modifier = Modifier.testTag("menu_item_privacy")
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Hlavní menu") },
                            onClick = { showOverflowMenu = false; onOpenMainMenu() },
                            leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, tint = ModuleDispatchColor) },
                            modifier = Modifier.testTag("menu_item_main_menu")
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 1.dp
            )

            // Přehled zdrojů je vizuálně oddělený, ale bez těžkého barevného pozadí
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResourcePill(
                    icon = Icons.Default.LocalGasStation,
                    iconTint = ModuleFinanceColor,
                    label = "Nafta",
                    value = "${numberFormat.format(state.dieselLiters.toInt())} l",
                    isWarning = state.dieselLiters < 300.0
                )
                ResourcePill(
                    icon = Icons.Default.Bolt,
                    iconTint = Color(0xFF0284C7),
                    label = "Proud",
                    value = String.format(Locale.US, "%.1f MWh", state.electricityMWh),
                    isWarning = state.electricityMWh < 1.0
                )
                ResourcePill(
                    icon = Icons.Default.DirectionsTransit,
                    iconTint = ModuleDepotColor,
                    label = "Vozidla",
                    value = "${state.ownedTrains.size} ks",
                    isWarning = state.ownedTrains.isEmpty() && state.currentRound > 0
                )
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
    val foreground = if (isWarning) SignalRed else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (isWarning) SignalRed.copy(alpha = 0.08f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
            )
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isWarning) SignalRed else iconTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = label,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                color = foreground
            )
            Text(
                text = value,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isWarning) SignalRed else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}