package com.example.dopravce.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.GameState
import com.example.dopravce.ui.components.AnimatedTrainRunner
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SummaryScreen(
    state: GameState,
    onContinue: () -> Unit
) {
    val summary = state.lastRoundSummary
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("summary_screen")
    ) {
        if (summary == null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Zatím neproběhlo žádné vyhodnocení kola.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onContinue) {
                        Text("Zpět na dispečink")
                    }
                }
            }
            return
        }

        val isProfit = summary.netProfit >= 0
        val totalIncomes = summary.ticketRevenue + summary.subsidyRevenue + summary.qualityBonuses
        val totalExpenses = summary.szTrackCost + summary.maintenanceCost + summary.personnelCost +
                summary.penalties + summary.fuelCost + summary.loanRepayments

        // 1. HERO CARD (Dark twilight gradient with decoupled status badge & operational highlights)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1A2D)),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF14243B),
                                    Color(0xFF0B1424)
                                )
                            )
                        )
                    }
                    .padding(18.dp)
            ) {
                Column {
                    // Top row: Left title & status pill; Right decoupled independent fixed badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "VYHODNOCENÍ KOLA ${summary.roundNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SignalAmber,
                                    letterSpacing = 1.2.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Finanční a provozní uzávěrka",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            // Status pill
                            Surface(
                                color = if (isProfit) SignalGreen.copy(alpha = 0.15f) else SignalRed.copy(alpha = 0.15f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isProfit) SignalGreen.copy(alpha = 0.45f) else SignalRed.copy(alpha = 0.45f)
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isProfit) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (isProfit) SignalGreen else SignalRed,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isProfit) "Kolo úspěšně dokončeno" else "Kolo skončilo ve ztrátě",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isProfit) SignalGreen else SignalRed
                                    )
                                }
                            }
                        }

                        // Right badge: Completely decoupled, fixed width & height (no stretch/flattening)
                        Surface(
                            modifier = Modifier
                                .width(74.dp)
                                .height(84.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isProfit) Color(0xFF063A2D) else Color(0xFF381016),
                            border = BorderStroke(
                                1.5.dp,
                                if (isProfit) Color(0xFF10B981) else Color(0xFFEF4444)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isProfit) "V" else "VE",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isProfit) Color(0xFF34D399) else Color(0xFFF87171)
                                )
                                Text(
                                    text = if (isProfit) "ZISKU" else "ZTRÁTĚ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = if (isProfit) Color(0xFF34D399) else Color(0xFFF87171)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Icon(
                                    imageVector = if (isProfit) Icons.Default.BarChart else Icons.Default.TrendingDown,
                                    contentDescription = null,
                                    tint = if (isProfit) Color(0xFF34D399) else Color(0xFFF87171),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Highlight card with big net profit and arrow
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0C1B33),
                        border = BorderStroke(
                            1.dp,
                            if (isProfit) Color(0xFF10B981).copy(alpha = 0.35f) else Color(0xFFEF4444).copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isProfit) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFEF4444).copy(alpha = 0.2f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isProfit) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                        contentDescription = null,
                                        tint = if (isProfit) Color(0xFF10B981) else Color(0xFFEF4444),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = if (isProfit) "Kolo ${summary.roundNumber} skončilo se ziskem" else "Kolo ${summary.roundNumber} skončilo se ztrátou",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${if (isProfit) "+" else ""}${numberFormat.format(summary.netProfit)} Kč",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        color = if (isProfit) SignalGreen else SignalRed
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Přepraveno ${numberFormat.format(summary.passengersCarried)} cestujících s dochvilností ${summary.punctualityPercent} %.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Živá animace projetého kola
                    AnimatedTrainRunner(
                        isAccelerated = true,
                        trainLabel = "Kolo ${summary.roundNumber}"
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3-Column Operational Metrics Row with vertical dividers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Column 1: Passengers
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Přepraveno", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = numberFormat.format(summary.passengersCarried),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                            )
                        }

                        VerticalDivider(
                            modifier = Modifier.height(30.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )

                        // Column 2: Punctuality
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Dochvilnost", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "${summary.punctualityPercent} %",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (summary.punctualityPercent >= 90) SignalGreen else SignalAmber
                                )
                            )
                        }

                        VerticalDivider(
                            modifier = Modifier.height(30.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )

                        // Column 3: Ticket Revenue
                        Column(
                            modifier = Modifier.weight(1.2f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tržby za jízdné", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "+${numberFormat.format(summary.ticketRevenue)} Kč",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                            )
                        }
                    }

                    // Fuel Consumption info pill (if fuel used)
                    if (summary.dieselConsumedLiters > 0 || summary.electricityConsumedMWh > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val fuelParts = mutableListOf<String>()
                                if (summary.dieselConsumedLiters > 0) {
                                    fuelParts.add(String.format(Locale("cs", "CZ"), "%.1f l nafty", summary.dieselConsumedLiters))
                                }
                                if (summary.electricityConsumedMWh > 0) {
                                    fuelParts.add(String.format(Locale("cs", "CZ"), "%.2f MWh elektřiny", summary.electricityConsumedMWh))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (summary.dieselConsumedLiters > 0 && summary.electricityConsumedMWh > 0) Icons.Default.ElectricBolt else if (summary.dieselConsumedLiters > 0) Icons.Default.LocalGasStation else Icons.Default.FlashOn,
                                        contentDescription = null,
                                        tint = SignalAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Spotřeba ze skladu: ${fuelParts.joinToString(" • ")}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Warnings for grounded routes or breakdowns
                    if (summary.groundedRoutesCount > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = SignalRed.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = SignalRed, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Pozor: ${summary.groundedRoutesCount} linka/linky nevyjely! Objednatel vyměřil sankce.",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SignalRed
                                    )
                                }
                                if (summary.groundedReasons.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    summary.groundedReasons.forEach { reason ->
                                        Text(
                                            text = "• $reason",
                                            fontSize = 11.sp,
                                            color = SignalRed.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (summary.breakdownsCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = SignalAmber.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Zaznamenáno ${summary.breakdownsCount} technických poruch na starších vlacích. Doporučujeme revizi v Depu.",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SignalAmber
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. ROZPOČET KOLA (Section Header & Structured Cards)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Rozpočet kola",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2A. PŘÍJMY CARD (Green Container)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF04241B),
            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Incomes Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SignalGreen.copy(alpha = 0.2f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Příjmy",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = Color.White)
                        )
                    }
                    Text(
                        text = "+${numberFormat.format(totalIncomes)} Kč",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = SignalGreen)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFF10B981).copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(8.dp))

                // Breakdown items
                BudgetItemRow(icon = Icons.Default.ConfirmationNumber, label = "Tržby z jízdenek od cestujících", amount = summary.ticketRevenue, isIncome = true)
                BudgetItemRow(icon = Icons.Default.AccountBalance, label = "Dotace z rozpočtu kraje za vlkm", amount = summary.subsidyRevenue, isIncome = true)
                if (summary.qualityBonuses > 0) {
                    BudgetItemRow(icon = Icons.Default.Verified, label = "Bonusy za přesnost a standardy", amount = summary.qualityBonuses, isIncome = true)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2B. VÝDAJE CARD (Red Container)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF2B0A11),
            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Expenses Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SignalRed.copy(alpha = 0.2f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = SignalRed, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Výdaje",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = Color.White)
                        )
                    }
                    Text(
                        text = "-${numberFormat.format(totalExpenses)} Kč",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = SignalRed)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFFEF4444).copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(8.dp))

                // Breakdown items
                BudgetItemRow(icon = Icons.Default.AltRoute, label = "Poplatek Správě železnic za dopravní cestu", amount = summary.szTrackCost, isIncome = false)
                BudgetItemRow(icon = Icons.Default.Build, label = "Běžná údržba a servis vozidel", amount = summary.maintenanceCost, isIncome = false)
                if (summary.personnelCost > 0) {
                    BudgetItemRow(icon = Icons.Default.Groups, label = "Mzdy personálu (strojvedoucí a vlakové čety)", amount = summary.personnelCost, isIncome = false)
                }
                if (summary.penalties > 0) {
                    BudgetItemRow(icon = Icons.Default.Gavel, label = "Smluvní pokuty za výluky a zpoždění", amount = summary.penalties, isIncome = false)
                }
                if (summary.fuelCost > 0) {
                    BudgetItemRow(icon = Icons.Default.LocalGasStation, label = "Nouzový nákup paliva", amount = summary.fuelCost, isIncome = false)
                }
                if (summary.loanRepayments > 0) {
                    BudgetItemRow(icon = Icons.Default.CreditCard, label = "Splátky bankovních úvěrů", amount = summary.loanRepayments, isIncome = false)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. VÝSLEDEK HOSPODAŘENÍ KOLA (Bottom Highlight Pill)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isProfit) Color(0xFF04241B) else Color(0xFF2B0A11),
            border = BorderStroke(
                1.5.dp,
                if (isProfit) Color(0xFF10B981) else Color(0xFFEF4444)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isProfit) SignalGreen.copy(alpha = 0.2f) else SignalRed.copy(alpha = 0.2f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isProfit) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                contentDescription = null,
                                tint = if (isProfit) SignalGreen else SignalRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Výsledek hospodaření kola",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = Color.White)
                    )
                }

                Text(
                    text = "${if (isProfit) "+" else ""}${numberFormat.format(summary.netProfit)} Kč",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isProfit) SignalGreen else SignalRed
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 4. CONTINUE BUTTON
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("continue_to_next_round_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SignalAmber)
        ) {
            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "POKRAČOVAT DO KOLA ${state.currentRound}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.Black)
            )
        }
    }
}

@Composable
private fun BudgetItemRow(
    icon: ImageVector,
    label: String,
    amount: Long,
    isIncome: Boolean
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isIncome) Color(0xFF10B981).copy(alpha = 0.75f) else Color(0xFFEF4444).copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )
            )
        }
        Text(
            text = "${if (isIncome) "+" else "-"}${numberFormat.format(amount)} Kč",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                color = if (isIncome) SignalGreen else SignalRed,
                fontSize = 13.sp
            )
        )
    }
}
