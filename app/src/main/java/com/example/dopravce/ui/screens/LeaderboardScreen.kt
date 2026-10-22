package com.example.dopravce.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.GameState
import com.example.dopravce.model.HallOfFameRecord
import com.example.dopravce.model.LeaderboardEntry
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    state: GameState,
    leaderboardEntries: List<LeaderboardEntry>,
    hallOfFameRecords: List<HallOfFameRecord>,
    onBack: () -> Unit,
    onFinishEndlessMode: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showFormulaDialog by remember { mutableStateOf(false) }
    var showEndlessConfirmDialog by remember { mutableStateOf(false) }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("cs", "CZ")) }
    val dateFormat = remember { SimpleDateFormat("d. M. yyyy HH:mm", Locale("cs", "CZ")) }

    val playerRank = leaderboardEntries.find { it.isPlayer }?.rank ?: 1

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Žebříček českých dopravců",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (state.isEndlessMode) "Nekonečný režim (Kolo ${state.currentRound})" else "Kolo ${state.currentRound} z ${state.maxRounds}",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zpět")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showFormulaDialog = true },
                        modifier = Modifier.testTag("score_formula_button")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Vysvětlení výpočtu skóre", tint = RailwayBlue40)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Selector
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = SignalAmber
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Leaderboard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Liga dopravců ČR", fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Síň slávy (${hallOfFameRecords.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            if (selectedTab == 0) {
                // League View
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        // Player Standings Banner
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(SignalAmber),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#$playerRank",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            color = Color.Black
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = state.companyName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "${numberFormat.format(state.currentScore)} bodů • ${playerRank}. místo v ČR",
                                            fontSize = 12.sp,
                                            color = SignalAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (state.isEndlessMode) {
                                    FilledTonalButton(
                                        onClick = { showEndlessConfirmDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = SignalRed.copy(alpha = 0.15f))
                                    ) {
                                        Text("Ukončit hru", color = SignalRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    items(leaderboardEntries, key = { it.id }) { entry ->
                        CarrierCard(
                            entry = entry,
                            numberFormat = numberFormat
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            } else {
                // Hall of Fame View
                if (hallOfFameRecords.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SteelGray60, modifier = Modifier.size(54.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Síň slávy je zatím prázdná", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Dokončete kampaň nebo ukončete nekonečný režim a váš dosažený výsledek se navždy zapíše mezi legendy české železnice!",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(hallOfFameRecords, key = { it.id }) { record ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(record.companyName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        }
                                        Surface(
                                            color = SignalAmber.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "${numberFormat.format(record.totalScore)} bodů",
                                                fontWeight = FontWeight.ExtraBold,
                                                color = SignalAmber,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (record.isEndless) "Nekonečný režim (${record.roundsCompleted} kol)" else "Kampaň (${record.roundsCompleted} kol)",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = dateFormat.format(Date(record.achievedAtTimestamp)),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Text("Jmění: ${numberFormat.format(record.finalWealth)} Kč", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Flotila: ${record.fleetSize} vozidel", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Linky: ${record.routesCount}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Formula explanation dialog
    if (showFormulaDialog) {
        AlertDialog(
            onDismissRequest = { showFormulaDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Calculate, contentDescription = null, tint = RailwayBlue40)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Jak se počítá skóre?", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bodové skóre určuje celkovou prestiž a sílu vašeho dopravce na českém železničním trhu:",
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ScoreCriterionRow("Čisté jmění", "+1 bod za každých 10 000 Kč")
                    ScoreCriterionRow("Vozový park", "+150 bodů za každé vozidlo")
                    ScoreCriterionRow("Zabezpečovač ETCS", "+200 bodů za každé vozidlo s ETCS L2")
                    ScoreCriterionRow("Palubní Wi-Fi", "+100 bodů za instalované Wi-Fi")
                    ScoreCriterionRow("Provozované linky", "+350 bodů za každou aktivní smlouvu")
                    ScoreCriterionRow("Reputace & Spokojenost", "+25 bodů za každé procento (max. 5 000 bodů)")
                    ScoreCriterionRow("Přepravení cestující", "+1 bod za každých 500 přepravených lidí")
                }
            },
            confirmButton = {
                Button(onClick = { showFormulaDialog = false }) {
                    Text("Rozumím")
                }
            }
        )
    }

    // Confirmation dialog for ending endless mode
    if (showEndlessConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showEndlessConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = SignalAmber)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ukončit nekonečnou hru?", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    text = "Opravdu si přejete uzavřít provoz v nekonečném režimu? Vaše aktuální bilance (kolo ${state.currentRound}, jmění ${numberFormat.format(state.totalCompanyWealth)} Kč a skóre ${numberFormat.format(state.currentScore)} bodů) se slavnostně zapíše do Síně slávy.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndlessConfirmDialog = false
                        onFinishEndlessMode()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalAmber)
                ) {
                    Text("Ano, zapsat do Síně slávy", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndlessConfirmDialog = false }) {
                    Text("Zrušit")
                }
            }
        )
    }
}

@Composable
private fun CarrierCard(
    entry: LeaderboardEntry,
    numberFormat: NumberFormat
) {
    val brandColor = Color(entry.brandColorHex)

    val cardBorder = when (entry.rank) {
        1 -> androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFEAB308)) // Gold
        2 -> androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF94A3B8)) // Silver
        3 -> androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFB45309)) // Bronze
        else -> if (entry.isPlayer) androidx.compose.foundation.BorderStroke(1.5.dp, SignalAmber) else null
    }

    val cardBg = if (entry.isPlayer) {
        SignalAmber.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = if (entry.isPlayer || entry.rank <= 3) 3.dp else 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Rank badge, Name, Score
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Rank badge
                    RankBadge(rank = entry.rank)

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = entry.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            if (entry.isPlayer) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = SignalAmber,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "VY",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp,
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = entry.description,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${numberFormat.format(entry.totalScore)} b.",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = if (entry.isPlayer) SignalAmber else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${entry.reputation} % reputace",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Metrics row: Wealth, Fleet, Routes, Passengers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricPill(
                    icon = Icons.Default.Payments,
                    label = "Jmění",
                    value = "${numberFormat.format(entry.wealth / 1_000_000L)} mil. Kč"
                )
                MetricPill(
                    icon = Icons.Default.DirectionsTransit,
                    label = "Vozidla",
                    value = "${entry.fleetSize} ks"
                )
                MetricPill(
                    icon = Icons.Default.AltRoute,
                    label = "Linky",
                    value = "${entry.routesCount} tratí"
                )
                MetricPill(
                    icon = Icons.Default.Group,
                    label = "Cestující",
                    value = "${numberFormat.format(entry.passengersCarried / 1_000L)} tis."
                )
            }
        }
    }
}

@Composable
private fun RankBadge(rank: Int) {
    val (bg, fg) = when (rank) {
        1 -> Color(0xFFEAB308) to Color.Black // Gold
        2 -> Color(0xFF94A3B8) to Color.Black // Silver
        3 -> Color(0xFFB45309) to Color.White // Bronze
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$rank",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = fg
        )
    }
}

@Composable
private fun MetricPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(11.dp), tint = SteelGray60)
            Spacer(modifier = Modifier.width(3.dp))
            Text(label, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(value, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ScoreCriterionRow(title: String, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Text(desc, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
