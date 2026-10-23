package com.example.dopravce.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun FinanceScreen(
    state: GameState,
    onBuyDiesel: (Int) -> Unit,
    onBuyElectricity: (Double) -> Unit,
    onBuyCoffee: (Int) -> Unit,
    onActivateService: (ComplementaryServiceType, Boolean) -> Unit,
    onTakeLoan: (principal: Long, repayment: Long, rounds: Int, name: String) -> Unit,
    onRepayLoan: (BankLoan) -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("finance_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Header
            Column {
                Text(
                    text = "FINANCE & ZDROJE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = ModuleFinanceColor,
                        letterSpacing = 1.1.sp
                    )
                )
                Text(
                    text = "Palivo, služby a bankovní úvěry",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

        // Section 1: Fuel & Energy Purchases
        Text(
            text = "1. Nákup pohonných hmot a energií",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Diesel Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Motorová nafta (Diesel)", fontWeight = FontWeight.Bold)
                            Text("Skladem: ${numberFormat.format(state.dieselLiters.toInt())} l • ${state.fuelPrices.dieselPerLiter} Kč/l", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onBuyDiesel(500) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+500 l", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onBuyDiesel(1500) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+1 500 l", fontSize = 11.sp)
                    }
                    Button(
                        onClick = { onBuyDiesel(3000) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ModuleFinanceColor)
                    ) {
                        Text("+3 000 l", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(12.dp))

                // Electricity Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Trakční elektřina", fontWeight = FontWeight.Bold)
                            Text(
                                "Skladem: ${String.format(Locale.US, "%.1f", state.electricityMWh)} MWh • ${numberFormat.format(state.fuelPrices.electricityPerMWh.toInt())} Kč/MWh",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onBuyElectricity(5.0) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+5 MWh", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onBuyElectricity(15.0) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+15 MWh", fontSize = 11.sp)
                    }
                    Button(
                        onClick = { onBuyElectricity(30.0) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                    ) {
                        Text("+30 MWh", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(12.dp))

                // Coffee & Supplies
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Coffee, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Výběrová káva pro stevardy", fontWeight = FontWeight.Bold)
                            Text("Zásoba: ${state.coffeeBags} balení • 2 000 Kč/balení", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { onBuyCoffee(5) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF78350F)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Koupit 5 ks (10 000 Kč)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Section 2: Complementary Passenger Services
        Text(
            text = "2. Doplňkové služby pro cestující",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = "Zvyšují spokojenost cestujících a tržby z jízdného na všech aktivních linkách.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ComplementaryServiceType.values().forEach { serviceType ->
                val active = state.activeServices.find { it.type == serviceType }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (active != null) SignalGreen.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = serviceType.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (active != null) {
                                Surface(
                                    color = SignalGreen,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (active.isPermanent) "Trvalá služba ✓" else "Aktivní na toto kolo",
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = serviceType.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Bonus ke spokojenosti: +${serviceType.satisfactionBonus} %", fontSize = 11.sp, color = SignalGreen, fontWeight = FontWeight.SemiBold)
                            Text("Tržby: +${serviceType.revenueBonusPercent} %", fontSize = 11.sp, color = SignalAmber, fontWeight = FontWeight.SemiBold)
                        }

                        if (active == null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onActivateService(serviceType, false) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Na 1 kolo (${numberFormat.format(serviceType.oneRoundCost)} Kč)", fontSize = 10.sp)
                                }

                                Button(
                                    onClick = { onActivateService(serviceType, true) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ModuleFinanceColor)
                                ) {
                                    Text("Trvale (${numberFormat.format(serviceType.permanentCost)} Kč)", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Section 3: Bank Loans
        Text(
            text = "3. Bankovní financování a úvěry",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Active Loans
        if (state.activeLoans.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Aktivní bankovní úvěry:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    state.activeLoans.forEach { loan ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(loan.name, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text("Splátka: ${numberFormat.format(loan.roundRepayment)} Kč/kolo (zbývá ${loan.roundsRemaining} kol)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                onClick = { onRepayLoan(loan) },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Doplatit", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Available loan offers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LoanOfferCard(
                title = "Malý provozní úvěr",
                amount = 500_000L,
                repayment = 65_000L,
                rounds = 10,
                modifier = Modifier.weight(1f),
                onTake = { onTakeLoan(500_000L, 65_000L, 10, "Malý provozní úvěr") }
            )

            LoanOfferCard(
                title = "Investiční úvěr na vlaky",
                amount = 2_000_000L,
                repayment = 230_000L,
                rounds = 10,
                modifier = Modifier.weight(1f),
                onTake = { onTakeLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky") }
            )
        }
    }
}
}

@Composable
private fun LoanOfferCard(
    title: String,
    amount: Long,
    repayment: Long,
    rounds: Int,
    modifier: Modifier = Modifier,
    onTake: () -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text("${numberFormat.format(amount)} Kč", fontWeight = FontWeight.Bold, color = SignalAmber, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text("Splátka: ${numberFormat.format(repayment)} Kč / $rounds kol", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onTake,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ModuleFinanceColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Čerpat", fontSize = 11.sp)
            }
        }
    }
}
