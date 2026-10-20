package com.example.dopravce.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.GameState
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

        // Header Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "VYHODNOCENÍ KOLA ${summary.roundNumber}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = SignalAmber,
                                letterSpacing = 1.1.sp
                            )
                        )
                        Text(
                            text = "Finanční a provozní uzávěrka",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Surface(
                        color = if (summary.netProfit >= 0) SignalGreen.copy(alpha = 0.2f) else SignalRed.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (summary.netProfit >= 0) "V ZISKU" else "VE ZTRÁTĚ",
                            color = if (summary.netProfit >= 0) SignalGreen else SignalRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Narrative summary text
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = summary.summaryNarrative,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Key operational metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Přepraveno cestujících", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${numberFormat.format(summary.passengersCarried)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Dochvilnost vlaků", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${summary.punctualityPercent} %",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (summary.punctualityPercent >= 90) SignalGreen else SignalAmber
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Financial Breakdown Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Rozpad příjmů a nákladů:",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Incomes
                AccountingRow("Tržby z jízdenek od cestujících", summary.ticketRevenue, isIncome = true)
                AccountingRow("Dotace z rozpočtu kraje za vlkm", summary.subsidyRevenue, isIncome = true)
                if (summary.qualityBonuses > 0) {
                    AccountingRow("Bonusy za přesnost a standardy", summary.qualityBonuses, isIncome = true)
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(8.dp))

                // Expenses
                AccountingRow("Spotřeba pohonných hmot (nafta/elektřina)", summary.fuelCost, isIncome = false)
                AccountingRow("Poplatek Správě železnic za dopravní cestu", summary.szTrackCost, isIncome = false)
                AccountingRow("Běžná údržba a servis vozidel", summary.maintenanceCost, isIncome = false)
                if (summary.personnelCost > 0) {
                    AccountingRow("Mzdy personálu (strojvedoucí a vlakové čety)", summary.personnelCost, isIncome = false)
                }
                if (summary.penalties > 0) {
                    AccountingRow("Pokuty za zpoždění a výpadky", summary.penalties, isIncome = false)
                }
                if (summary.loanRepayments > 0) {
                    AccountingRow("Splátky bankovních úvěrů", summary.loanRepayments, isIncome = false)
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))

                // Net Profit Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VÝSLEDEK HOSPODAŘENÍ KOLA:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${if (summary.netProfit >= 0) "+" else ""}${numberFormat.format(summary.netProfit)} Kč",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (summary.netProfit >= 0) SignalGreen else SignalRed
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Continue Button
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
private fun AccountingRow(
    label: String,
    amount: Long,
    isIncome: Boolean
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        Text(
            text = "${if (isIncome) "+" else "-"}${numberFormat.format(amount)} Kč",
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                color = if (isIncome) SignalGreen else SignalRed
            )
        )
    }
}
