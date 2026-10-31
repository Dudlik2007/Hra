package com.example.dopravce.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun FinanceScreen(
    state: GameState,
    onBuyDiesel: (Double) -> Unit,
    onBuyElectricity: (Double) -> Unit,
    onBuyCoffee: (Int) -> Unit,
    onActivateService: (ComplementaryServiceType, Boolean) -> Unit,
    onTakeLoan: (principal: Long, repayment: Long, rounds: Int, name: String) -> Unit,
    onRepayLoan: (BankLoan) -> Unit,
    onRefuelMissing: () -> Unit = {}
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

        val fuelReq = remember(state.ownedTrains, state.activeContracts, state.dieselLiters, state.electricityMWh) {
            state.calculateFuelRequirement()
        }
        var customDieselInput by remember { mutableStateOf("") }
        var customElecInput by remember { mutableStateOf("") }

        // Section 1: Fuel & Energy Purchases
        Text(
            text = "1. Nákup pohonných hmot a energií",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Readiness & Fuel Shortage Overview Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (fuelReq.isSufficient) SignalGreen.copy(alpha = 0.08f) else SignalAmber.copy(alpha = 0.12f)
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (fuelReq.isSufficient) SignalGreen.copy(alpha = 0.4f) else SignalAmber.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth().testTag("fuel_readiness_card")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (fuelReq.isSufficient) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (fuelReq.isSufficient) SignalGreen else SignalAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (fuelReq.isSufficient) "Zásoby paliv a elektřiny jsou zajištěny" else "Pozor: Nedostatek paliva pro příští kolo!",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.activeContracts.isEmpty()) {
                                "Zatím nemáte v provozu žádné linky, spotřeba paliva je 0."
                            } else {
                                "Plánovaná spotřeba: ${numberFormat.format(fuelReq.requiredDieselLiters.toInt())} l nafty • ${String.format(Locale.US, "%.1f", fuelReq.requiredElectricityMWh)} MWh"
                            },
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!fuelReq.isSufficient) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (fuelReq.missingDieselLiters > 0.0) {
                            Surface(
                                color = SignalAmber.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Chybí nafta: -${numberFormat.format(fuelReq.missingDieselLiters.toInt())} l",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (fuelReq.missingElectricityMWh > 0.0) {
                            Surface(
                                color = SignalAmber.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Chybí proud: -${String.format(Locale.US, "%.2f", fuelReq.missingElectricityMWh)} MWh",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val canAffordRefuel = state.money >= fuelReq.costToRefuelMissing
                    Button(
                        onClick = onRefuelMissing,
                        enabled = canAffordRefuel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("finance_refuel_missing_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (canAffordRefuel) "Doplnit chybějící palivo (${numberFormat.format(fuelReq.costToRefuelMissing)} Kč)" else "Nedostatek hotovosti na doplnění (${numberFormat.format(fuelReq.costToRefuelMissing)} Kč)",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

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
                            Text(
                                text = "Skladem: ${numberFormat.format(state.dieselLiters.toInt())} l • ${state.fuelPrices.dieselPerLiter} Kč/l",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Quick Packages for Diesel
                val dieselPackages = listOf(250, 500, 1500, 3000)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dieselPackages.forEach { liters ->
                        val cost = (liters * state.fuelPrices.dieselPerLiter).toLong()
                        val canAfford = state.money >= cost
                        OutlinedButton(
                            onClick = { onBuyDiesel(liters.toDouble()) },
                            enabled = canAfford,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+${numberFormat.format(liters)} l", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("${numberFormat.format(cost)} Kč", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Custom Liters Input
                val customDieselLiters = customDieselInput.toDoubleOrNull() ?: 0.0
                val customDieselCost = (customDieselLiters * state.fuelPrices.dieselPerLiter).toLong()
                val canAffordCustomDiesel = customDieselLiters > 0.0 && state.money >= customDieselCost

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customDieselInput,
                        onValueChange = { input ->
                            customDieselInput = input.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("Vlastní počet litrů", fontSize = 11.sp) },
                        placeholder = { Text("např. 100", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("custom_diesel_input")
                    )

                    Button(
                        onClick = {
                            if (canAffordCustomDiesel) {
                                onBuyDiesel(customDieselLiters)
                                customDieselInput = ""
                            }
                        },
                        enabled = canAffordCustomDiesel,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(52.dp).testTag("buy_custom_diesel_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Koupit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (customDieselCost > 0) {
                                Text("${numberFormat.format(customDieselCost)} Kč", fontSize = 9.sp)
                            }
                        }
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
                Spacer(modifier = Modifier.height(10.dp))

                // Quick Packages for Electricity
                val elecPackages = listOf(2.0, 5.0, 15.0, 30.0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    elecPackages.forEach { mwh ->
                        val cost = (mwh * state.fuelPrices.electricityPerMWh).toLong()
                        val canAfford = state.money >= cost
                        OutlinedButton(
                            onClick = { onBuyElectricity(mwh) },
                            enabled = canAfford,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+${mwh.toInt()} MWh", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("${numberFormat.format(cost)} Kč", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Custom Electricity Input
                val customElecMWh = customElecInput.replace(',', '.').toDoubleOrNull() ?: 0.0
                val customElecCost = (customElecMWh * state.fuelPrices.electricityPerMWh).toLong()
                val canAffordCustomElec = customElecMWh > 0.0 && state.money >= customElecCost

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customElecInput,
                        onValueChange = { input ->
                            customElecInput = input.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
                        },
                        label = { Text("Vlastní množství MWh", fontSize = 11.sp) },
                        placeholder = { Text("např. 2.5", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("custom_electricity_input")
                    )

                    Button(
                        onClick = {
                            if (canAffordCustomElec) {
                                onBuyElectricity(customElecMWh)
                                customElecInput = ""
                            }
                        },
                        enabled = canAffordCustomElec,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(52.dp).testTag("buy_custom_electricity_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Koupit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (customElecCost > 0) {
                                Text("${numberFormat.format(customElecCost)} Kč", fontSize = 9.sp)
                            }
                        }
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
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(loan.name, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text("Jistina: ${numberFormat.format(loan.remainingPrincipal)} Kč | Splátka: ${numberFormat.format(loan.roundRepayment)} Kč (zbývá ${loan.roundsRemaining} kol)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

        val malyUverDisabledReason = LoanOfferRules.getDisabledReason("Malý provozní úvěr", state.activeLoans)
        val investicniUverDisabledReason = LoanOfferRules.getDisabledReason("Investiční úvěr na vlaky", state.activeLoans)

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
                enabled = malyUverDisabledReason == null,
                disabledReason = malyUverDisabledReason,
                onTake = { onTakeLoan(500_000L, 65_000L, 10, "Malý provozní úvěr") }
            )

            LoanOfferCard(
                title = "Investiční úvěr na vlaky",
                amount = 2_000_000L,
                repayment = 230_000L,
                rounds = 10,
                modifier = Modifier.weight(1f),
                enabled = investicniUverDisabledReason == null,
                disabledReason = investicniUverDisabledReason,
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
    enabled: Boolean = true,
    disabledReason: String? = null,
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
            Text(
                "${numberFormat.format(amount)} Kč",
                fontWeight = FontWeight.Bold,
                color = if (enabled) SignalAmber else SignalAmber.copy(alpha = 0.5f),
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "Splátka: ${numberFormat.format(repayment)} Kč / $rounds kol",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onTake,
                enabled = enabled,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModuleFinanceColor,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("loan_take_button_${if (title.contains("Malý")) "maly" else "investicni"}")
            ) {
                Text(if (enabled) "Čerpat" else "Nelze čerpat", fontSize = 11.sp)
            }
            if (disabledReason != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = disabledReason,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.error,
                    lineHeight = 12.sp
                )
            }
        }
    }
}

object LoanOfferRules {
    fun getDisabledReason(productTitle: String, activeLoans: List<BankLoan>): String? {
        val isAlreadyActive = activeLoans.any { it.name.trim().equals(productTitle.trim(), ignoreCase = true) }
        if (isAlreadyActive) return "Tento úvěr již máte sjednaný."
        if (activeLoans.size >= 3) return "Dosáhli jste limitu 3 aktivních úvěrů."
        return null
    }
}
