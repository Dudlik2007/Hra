package com.example.dopravce.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalGasStation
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
import com.example.dopravce.ui.screens.finance.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("cs-CZ")) }
    val fuelReq = remember(state.ownedTrains, state.activeContracts, state.dieselLiters, state.electricityMWh) {
        state.calculateFuelRequirement()
    }
    var selectedTab by remember { mutableStateOf(0) }
    var customDieselInput by remember { mutableStateOf("") }
    var customElecInput by remember { mutableStateOf("") }

    val activeServicesCount = state.activeServices.size
    val activeLoansCount = state.activeLoans.size
    val serviceTotalSat = state.activeServices.sumOf { it.type.satisfactionBonus }
    val serviceTotalRev = state.activeServices.sumOf { it.type.revenueBonusPercent }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("finance_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item(key = "finance_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FINANCE & ZDROJE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = ModuleFinanceColor,
                                letterSpacing = 1.1.sp
                            )
                        )
                        Text(
                            text = "Pokladna, energie a úvěry",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Surface(
                        color = if (fuelReq.isSufficient) SignalGreen else SignalAmber,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (fuelReq.isSufficient) "Palivo OK ✓" else "Chybí palivo",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Financial KPI Overview Banner
            item(key = "finance_summary_banner") {
                FinanceSummaryBanner(
                    state = state,
                    fuelIsSufficient = fuelReq.isSufficient,
                    numberFormat = numberFormat,
                    onJumpToFuel = { selectedTab = 0 }
                )
            }

            // 3 Clear Category Tabs
            item(key = "finance_tabs") {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = ModuleFinanceColor
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                text = if (fuelReq.isSufficient) "Palivo" else "Palivo (!)",
                                fontWeight = if (!fuelReq.isSufficient) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("finance_tab_fuel")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(if (activeServicesCount > 0) "Služby ($activeServicesCount)" else "Služby")
                        },
                        modifier = Modifier.testTag("finance_tab_services")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Text(if (activeLoansCount > 0) "Úvěry ($activeLoansCount/3)" else "Úvěry")
                        },
                        modifier = Modifier.testTag("finance_tab_loans")
                    )
                }
            }

            when (selectedTab) {
                // TAB 0: PALIVO & ENERGIE
                0 -> {
                    item(key = "fuel_readiness") {
                        FuelReadinessCard(
                            fuelReq = fuelReq,
                            hasActiveContracts = state.activeContracts.isNotEmpty(),
                            playerMoney = state.money,
                            numberFormat = numberFormat,
                            onRefuelMissing = onRefuelMissing
                        )
                    }

                    item(key = "diesel_purchase_card") {
                        EnergyPurchaseCard(
                            title = "Motorová nafta (Diesel)",
                            icon = Icons.Default.LocalGasStation,
                            accentColor = SignalAmber,
                            stockLabel = "${numberFormat.format(state.dieselLiters.toInt())} l",
                            unitPriceLabel = "${state.fuelPrices.dieselPerLiter} Kč/l",
                            requiredAmount = fuelReq.requiredDieselLiters,
                            currentStock = state.dieselLiters,
                            requiredLabel = "${numberFormat.format(fuelReq.requiredDieselLiters.toInt())} l",
                            packages = listOf(
                                "+250 l" to 250.0,
                                "+500 l" to 500.0,
                                "+1 500 l" to 1500.0,
                                "+3 000 l" to 3000.0
                            ),
                            unitPrice = state.fuelPrices.dieselPerLiter,
                            playerMoney = state.money,
                            customInput = customDieselInput,
                            onCustomInputChange = { customDieselInput = it },
                            customLabel = "Vlastní počet litrů",
                            customPlaceholder = "např. 100",
                            customInputTestTag = "custom_diesel_input",
                            customButtonTestTag = "buy_custom_diesel_button",
                            isDecimalInput = false,
                            numberFormat = numberFormat,
                            onBuyAmount = onBuyDiesel
                        )
                    }

                    item(key = "electricity_purchase_card") {
                        EnergyPurchaseCard(
                            title = "Trakční elektřina",
                            icon = Icons.Default.Bolt,
                            accentColor = Color(0xFF0284C7),
                            stockLabel = "${String.format(Locale.US, "%.1f", state.electricityMWh)} MWh",
                            unitPriceLabel = "${numberFormat.format(state.fuelPrices.electricityPerMWh.toInt())} Kč/MWh",
                            requiredAmount = fuelReq.requiredElectricityMWh,
                            currentStock = state.electricityMWh,
                            requiredLabel = "${String.format(Locale.US, "%.1f", fuelReq.requiredElectricityMWh)} MWh",
                            packages = listOf(
                                "+2 MWh" to 2.0,
                                "+5 MWh" to 5.0,
                                "+15 MWh" to 15.0,
                                "+30 MWh" to 30.0
                            ),
                            unitPrice = state.fuelPrices.electricityPerMWh,
                            playerMoney = state.money,
                            customInput = customElecInput,
                            onCustomInputChange = { customElecInput = it },
                            customLabel = "Vlastní množství MWh",
                            customPlaceholder = "např. 2.5",
                            customInputTestTag = "custom_electricity_input",
                            customButtonTestTag = "buy_custom_electricity_button",
                            isDecimalInput = true,
                            numberFormat = numberFormat,
                            onBuyAmount = onBuyElectricity
                        )
                    }
                }

                // TAB 1: SLUŽBY & CATERING
                1 -> {
                    item(key = "coffee_supply_card") {
                        CoffeeSupplyCard(
                            coffeeBags = state.coffeeBags,
                            playerMoney = state.money,
                            onBuyFiveBags = { onBuyCoffee(5) }
                        )
                    }

                    item(key = "services_header") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Doplňkové služby pro cestující",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (activeServicesCount > 0) {
                                    "Aktivní bonusy na všech linkách: +$serviceTotalSat % spokojenost • +$serviceTotalRev % tržby"
                                } else {
                                    "Zvyšují spokojenost cestujících a tržby z jízdného na všech aktivních linkách."
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (activeServicesCount > 0) SignalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }

                    items(ComplementaryServiceType.entries, key = { it.name }) { serviceType ->
                        val active = state.activeServices.find { it.type == serviceType }
                        ServiceOfferCard(
                            serviceType = serviceType,
                            active = active,
                            playerMoney = state.money,
                            numberFormat = numberFormat,
                            onActivate = { isPermanent -> onActivateService(serviceType, isPermanent) }
                        )
                    }
                }

                // TAB 2: ÚVĚRY & BANKA
                else -> {
                    item(key = "active_loans_header") {
                        Text(
                            text = "Aktivní úvěry (${state.activeLoans.size}/3)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    if (state.activeLoans.isEmpty()) {
                        item(key = "no_active_loans") {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = SignalGreen,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Společnost je bez bankovních úvěrů",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                        Text(
                                            text = "Veškerý provozní zisk zůstává firmě bez úrokových splátek.",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(state.activeLoans, key = { it.id }) { loan ->
                            ActiveLoanCard(
                                loan = loan,
                                playerMoney = state.money,
                                numberFormat = numberFormat,
                                onRepayEarly = { onRepayLoan(loan) }
                            )
                        }
                    }

                    item(key = "loan_offers_header") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Nabídka bankovního financování",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Okamžitá hotovost na nákup vozidel nebo pokrytí provozu (max. 3 aktivní úvěry).",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }

                    val malyUverDisabledReason = LoanOfferRules.getDisabledReason("Malý provozní úvěr", state.activeLoans)
                    val investicniUverDisabledReason = LoanOfferRules.getDisabledReason("Investiční úvěr na vlaky", state.activeLoans)

                    item(key = "loan_offer_maly") {
                        LoanOfferCard(
                            title = "Malý provozní úvěr",
                            amount = 500_000L,
                            repayment = 65_000L,
                            rounds = 10,
                            numberFormat = numberFormat,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = malyUverDisabledReason == null,
                            disabledReason = malyUverDisabledReason,
                            onTake = { onTakeLoan(500_000L, 65_000L, 10, "Malý provozní úvěr") }
                        )
                    }

                    item(key = "loan_offer_investicni") {
                        LoanOfferCard(
                            title = "Investiční úvěr na vlaky",
                            amount = 2_000_000L,
                            repayment = 230_000L,
                            rounds = 10,
                            numberFormat = numberFormat,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = investicniUverDisabledReason == null,
                            disabledReason = investicniUverDisabledReason,
                            onTake = { onTakeLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky") }
                        )
                    }
                }
            }

            item(key = "finance_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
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
