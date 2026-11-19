package com.example.dopravce.ui.screens.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun FinanceSummaryBanner(
    state: GameState,
    fuelIsSufficient: Boolean,
    numberFormat: NumberFormat,
    onJumpToFuel: () -> Unit
) {
    val dispatchColors = LocalDispatchColors.current
    val roundInstallments = state.activeLoans.sumOf { it.roundRepayment }
    val lastProfit = state.lastRoundSummary?.netProfit

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, dispatchColors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ModuleFinanceColor.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FinanceKpiCell(
                        label = "HOTOVOST",
                        value = "${numberFormat.format(state.money)} Kč",
                        valueColor = if (state.money >= 0L) SignalGreen else SignalRed,
                        modifier = Modifier.weight(1f)
                    )
                    FinanceKpiCell(
                        label = "ČISTÉ JMĚNÍ",
                        value = "${numberFormat.format(state.totalCompanyWealth)} Kč",
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FinanceKpiCell(
                        label = "CELKOVÝ DLUH",
                        value = if (state.totalDebt > 0L) "${numberFormat.format(state.totalDebt)} Kč" else "Bez dluhů",
                        subtitle = if (roundInstallments > 0L) "Splátka ${numberFormat.format(roundInstallments)} Kč/kolo" else null,
                        valueColor = if (state.totalDebt > 0L) SignalAmber else SignalGreen,
                        modifier = Modifier.weight(1f)
                    )
                    FinanceKpiCell(
                        label = if (lastProfit != null) "MINULÉ KOLO" else "PALIVO NA KOLO",
                        value = if (lastProfit != null) {
                            val sign = if (lastProfit >= 0L) "+" else ""
                            "$sign${numberFormat.format(lastProfit)} Kč"
                        } else {
                            if (fuelIsSufficient) "Připraveno" else "Chybí palivo"
                        },
                        subtitle = if (lastProfit != null) {
                            if (fuelIsSufficient) "Palivo zajištěno" else "Nutno doplnit palivo"
                        } else null,
                        valueColor = when {
                            lastProfit != null -> if (lastProfit >= 0L) SignalGreen else SignalRed
                            fuelIsSufficient -> SignalGreen
                            else -> SignalAmber
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!fuelIsSufficient) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = onJumpToFuel,
                        shape = RoundedCornerShape(10.dp),
                        color = SignalAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = SignalAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Zásoby paliva nestačí pro příští kolo",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Doplnit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ModuleFinanceColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceKpiCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun FuelReadinessCard(
    fuelReq: FuelRequirement,
    hasActiveContracts: Boolean,
    playerMoney: Long,
    numberFormat: NumberFormat,
    onRefuelMissing: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (fuelReq.isSufficient) SignalGreen.copy(alpha = 0.08f) else SignalAmber.copy(alpha = 0.12f)
        ),
        border = BorderStroke(
            1.dp,
            if (fuelReq.isSufficient) SignalGreen.copy(alpha = 0.4f) else SignalAmber.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fuel_readiness_card")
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
                        text = if (!hasActiveContracts) {
                            "Zatím nemáte v provozu žádné linky, plánovaná spotřeba je 0."
                        } else {
                            "Potřeba na kolo: ${numberFormat.format(fuelReq.requiredDieselLiters.toInt())} l nafty • ${String.format(Locale.US, "%.1f", fuelReq.requiredElectricityMWh)} MWh"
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val canAffordRefuel = playerMoney >= fuelReq.costToRefuelMissing
                Button(
                    onClick = onRefuelMissing,
                    enabled = canAffordRefuel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("finance_refuel_missing_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (canAffordRefuel) {
                            "Doplnit chybějící palivo (${numberFormat.format(fuelReq.costToRefuelMissing)} Kč)"
                        } else {
                            "Nedostatek hotovosti (${numberFormat.format(fuelReq.costToRefuelMissing)} Kč)"
                        },
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@Composable
internal fun EnergyPurchaseCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    stockLabel: String,
    unitPriceLabel: String,
    requiredAmount: Double,
    currentStock: Double,
    requiredLabel: String,
    packages: List<Pair<String, Double>>,
    unitPrice: Double,
    playerMoney: Long,
    customInput: String,
    onCustomInputChange: (String) -> Unit,
    customLabel: String,
    customPlaceholder: String,
    customInputTestTag: String,
    customButtonTestTag: String,
    isDecimalInput: Boolean,
    numberFormat: NumberFormat,
    onBuyAmount: (Double) -> Unit
) {
    val parsedCustom = (if (isDecimalInput) customInput.replace(',', '.') else customInput).toDoubleOrNull() ?: 0.0
    val customCost = (parsedCustom * unitPrice).toLong()
    val canAffordCustom = parsedCustom > 0.0 && playerMoney >= customCost

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = "Skladem: $stockLabel",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = unitPriceLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (requiredAmount > 0.0) {
                Spacer(modifier = Modifier.height(10.dp))
                val ratio = (currentStock / requiredAmount).toFloat().coerceIn(0f, 1f)
                val barColor = if (currentStock >= requiredAmount) SignalGreen else SignalAmber
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Pokrytí příštího kola",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$stockLabel / $requiredLabel",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = barColor
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2x2 quick packages for generous 48dp touch targets and legible text
            packages.chunked(2).forEachIndexed { rowIdx, rowPackages ->
                if (rowIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPackages.forEach { (pkgLabel, amount) ->
                        val cost = (amount * unitPrice).toLong()
                        val canAfford = playerMoney >= cost
                        OutlinedButton(
                            onClick = { onBuyAmount(amount) },
                            enabled = canAfford,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(pkgLabel, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${numberFormat.format(cost)} Kč",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { input ->
                        val filtered = if (isDecimalInput) {
                            input.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
                        } else {
                            input.filter { it.isDigit() }.take(6)
                        }
                        onCustomInputChange(filtered)
                    },
                    label = { Text(customLabel, fontSize = 11.5.sp) },
                    placeholder = { Text(customPlaceholder, fontSize = 11.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isDecimalInput) KeyboardType.Decimal else KeyboardType.Number
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(customInputTestTag)
                )

                Button(
                    onClick = {
                        if (canAffordCustom) {
                            onBuyAmount(parsedCustom)
                            onCustomInputChange("")
                        }
                    },
                    enabled = canAffordCustom,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag(customButtonTestTag)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Koupit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        if (customCost > 0) {
                            Text("${numberFormat.format(customCost)} Kč", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CoffeeSupplyCard(
    coffeeBags: Int,
    playerMoney: Long,
    onBuyFiveBags: () -> Unit
) {
    val canAfford = playerMoney >= 10_000L
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFFD97706).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Coffee, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Výběrová káva pro stevardy", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        text = "Zásoba: $coffeeBags balení • 2 000 Kč/balení",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onBuyFiveBags,
                enabled = canAfford,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF78350F)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Koupit 5 balení (10 000 Kč)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
internal fun ServiceOfferCard(
    serviceType: ComplementaryServiceType,
    active: ActiveService?,
    playerMoney: Long,
    numberFormat: NumberFormat,
    onActivate: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (active != null) SignalGreen.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
        ),
        border = if (active != null) BorderStroke(1.dp, SignalGreen.copy(alpha = 0.4f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = serviceType.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    modifier = Modifier.weight(1f)
                )
                if (active != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = SignalGreen,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (active.isPermanent) "Trvalá ✓" else "Aktivní na kolo",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = serviceType.description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = SignalGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Spokojenost +${serviceType.satisfactionBonus} %",
                        fontSize = 11.sp,
                        color = SignalGreen,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = SignalAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Tržby +${serviceType.revenueBonusPercent} %",
                        fontSize = 11.sp,
                        color = SignalAmber,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (active == null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onActivate(false) },
                        enabled = playerMoney >= serviceType.oneRoundCost,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Na 1 kolo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text("${numberFormat.format(serviceType.oneRoundCost)} Kč", fontSize = 10.sp)
                        }
                    }

                    Button(
                        onClick = { onActivate(true) },
                        enabled = playerMoney >= serviceType.permanentCost,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ModuleFinanceColor),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Trvale", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text("${numberFormat.format(serviceType.permanentCost)} Kč", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActiveLoanCard(
    loan: BankLoan,
    playerMoney: Long,
    numberFormat: NumberFormat,
    onRepayEarly: () -> Unit
) {
    val totalRounds = loan.initialRounds.coerceAtLeast(loan.roundsRemaining).coerceAtLeast(1)
    val paidRounds = (totalRounds - loan.roundsRemaining).coerceAtLeast(0)
    val progress = (paidRounds.toFloat() / totalRounds.toFloat()).coerceIn(0f, 1f)
    val canRepay = playerMoney >= loan.remainingPrincipal

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(loan.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
                Surface(
                    color = SignalAmber.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Zbývá ${loan.roundsRemaining} z $totalRounds kol",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SignalAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = SignalAmber,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("Zbývající jistina", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${numberFormat.format(loan.remainingPrincipal)} Kč", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("Splátka za kolo", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${numberFormat.format(loan.roundRepayment)} Kč", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRepayEarly,
                enabled = canRepay,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = if (canRepay) {
                        "Předčasně doplatit jistinu (${numberFormat.format(loan.remainingPrincipal)} Kč)"
                    } else {
                        "Nedostatek hotovosti pro předčasné splacení"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun LoanOfferCard(
    title: String,
    amount: Long,
    repayment: Long,
    rounds: Int,
    numberFormat: NumberFormat,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledReason: String? = null,
    onTake: () -> Unit
) {
    val totalRepayment = repayment * rounds
    val totalInterest = (totalRepayment - amount).coerceAtLeast(0L)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(
                    text = "${numberFormat.format(amount)} Kč",
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) SignalAmber else SignalAmber.copy(alpha = 0.5f),
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Splátka / kolo", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${numberFormat.format(repayment)} Kč", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Doba splácení", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$rounds kol", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Celkový úrok", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("+${numberFormat.format(totalInterest)} Kč", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (disabledReason != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = disabledReason,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onTake,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModuleFinanceColor,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("loan_take_button_${if (title.contains("Malý")) "maly" else "investicni"}")
            ) {
                Text(
                    text = if (enabled) "Sjednat a čerpat ${numberFormat.format(amount)} Kč" else "Nelze čerpat",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
