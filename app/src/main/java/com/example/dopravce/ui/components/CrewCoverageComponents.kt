package com.example.dopravce.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.ui.theme.*
import java.text.NumberFormat

@Composable
fun FleetCrewCoverageCard(
    coverage: FleetCrewCoverageSummary,
    hasActiveContracts: Boolean,
    onQuickHireDrivers: (count: Int, needsElectric: Boolean, needsEtcs: Boolean) -> Unit,
    onQuickHireConductors: (role: ConductorRole, count: Int) -> Unit
) {
    var expandedRoutes by remember { mutableStateOf(true) }
    val statusVariant = when {
        !hasActiveContracts -> DispatchBadgeVariant.INFO
        !coverage.isAllRoutesOperational -> DispatchBadgeVariant.CRITICAL
        !coverage.isAllCrewsComplete -> DispatchBadgeVariant.WARNING
        else -> DispatchBadgeVariant.POSITIVE
    }

    DispatchCard(
        testTag = "fleet_crew_coverage_card",
        borderColor = when (statusVariant) {
            DispatchBadgeVariant.CRITICAL -> SignalRed.copy(alpha = 0.6f)
            DispatchBadgeVariant.WARNING -> SignalAmber.copy(alpha = 0.55f)
            DispatchBadgeVariant.POSITIVE -> SignalGreen.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                DispatchStatusIndicator(variant = statusVariant)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "AUTOMATICKÝ DISPEČINK & POKRYTÍ LINEK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = when {
                            !hasActiveContracts -> "Zatím bez aktivních linek • posádky v záloze"
                            !coverage.isAllRoutesOperational -> "Kritický nedostatek strojvedoucích!"
                            !coverage.isAllCrewsComplete -> "Některým linkám chybí četa nebo kvalifikace"
                            else -> "Všechny aktivní linky plně obsazeny"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (coverage.routeCoverages.isNotEmpty()) {
                IconButton(
                    onClick = { expandedRoutes = !expandedRoutes },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toggle_coverage_details_button")
                ) {
                    Icon(
                        imageVector = if (expandedRoutes) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Rozbalit přehled pokrytí linek"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Semaforové štítky rolí
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DispatchBadge(
                text = "Strojvedoucí ${coverage.totalDriversAssigned}/${coverage.totalDriversNeeded}",
                variant = when {
                    coverage.missingDriversCount > 0 -> DispatchBadgeVariant.CRITICAL
                    coverage.missingElectricQualificationCount > 0 ||
                        coverage.missingDieselQualificationCount > 0 ||
                        coverage.missingEtcsQualificationCount > 0 -> DispatchBadgeVariant.WARNING
                    else -> DispatchBadgeVariant.POSITIVE
                },
                modifier = Modifier.weight(1f),
                testTag = "coverage_drivers_badge"
            )
            DispatchBadge(
                text = "Vlakved. ${coverage.totalVlakvedouciAssigned}/${coverage.totalVlakvedouciNeeded}",
                variant = if (coverage.missingVlakvedouciCount > 0) DispatchBadgeVariant.WARNING else DispatchBadgeVariant.POSITIVE,
                modifier = Modifier.weight(1f),
                testTag = "coverage_vlakvedouci_badge"
            )
            DispatchBadge(
                text = "Průvodčí ${coverage.totalPruvodciAssigned}/${coverage.totalPruvodciNeeded}",
                variant = if (coverage.missingPruvodciCount > 0) DispatchBadgeVariant.WARNING else DispatchBadgeVariant.POSITIVE,
                modifier = Modifier.weight(1f),
                testTag = "coverage_pruvodci_badge"
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Záloha v depu: ${coverage.reserveDriversCount} strojv. • ${coverage.reserveConductorsCount} četa",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            if (coverage.missingElectricQualificationCount > 0 || coverage.missingEtcsQualificationCount > 0) {
                Text(
                    text = buildString {
                        if (coverage.missingElectricQualificationCount > 0) {
                            append("Chybí El.: ${coverage.missingElectricQualificationCount} ")
                        }
                        if (coverage.missingEtcsQualificationCount > 0) {
                            append("Chybí ETCS: ${coverage.missingEtcsQualificationCount}")
                        }
                    }.trim(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SignalAmber,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Quick-action CTA buttons when shortages exist
        val hasShortage = coverage.missingDriversCount > 0 ||
            coverage.missingVlakvedouciCount > 0 ||
            coverage.missingPruvodciCount > 0
        if (hasShortage) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (coverage.missingDriversCount > 0) {
                    val needsElectric = coverage.routeCoverages.any { it.requiredTraction == TractionType.ELECTRIC && it.driversAssigned < it.driversNeeded }
                    val needsEtcs = coverage.routeCoverages.any { it.requiresEtcs && it.driversAssigned < it.driversNeeded }
                    Button(
                        onClick = {
                            onQuickHireDrivers(
                                coverage.missingDriversCount.coerceIn(1, 3),
                                needsElectric,
                                needsEtcs
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SignalRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quick_hire_missing_drivers_button")
                    ) {
                        Text(
                            text = "Přijmout ${coverage.missingDriversCount}× strojv.",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                if (coverage.missingVlakvedouciCount > 0) {
                    Button(
                        onClick = {
                            onQuickHireConductors(
                                ConductorRole.VLAKVEDOUCI,
                                coverage.missingVlakvedouciCount.coerceIn(1, 5)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RailwayBlue40),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quick_hire_missing_vlakvedouci_button")
                    ) {
                        Text(
                            text = "Doplnit ${coverage.missingVlakvedouciCount}× vlakved.",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                if (coverage.missingPruvodciCount > 0) {
                    Button(
                        onClick = {
                            onQuickHireConductors(
                                ConductorRole.PRUVODCI,
                                coverage.missingPruvodciCount.coerceIn(1, 5)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quick_hire_missing_pruvodci_button")
                    ) {
                        Text(
                            text = "Doplnit ${coverage.missingPruvodciCount}× prův.",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Per-route breakdown & warnings
        AnimatedVisibility(visible = expandedRoutes && coverage.routeCoverages.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                coverage.routeCoverages.forEach { rc ->
                    Surface(
                        color = if (rc.warningMessage == null) SignalGreen.copy(alpha = 0.08f)
                        else if (!rc.isOperational) SignalRed.copy(alpha = 0.12f)
                        else SignalAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (rc.warningMessage == null) SignalGreen.copy(alpha = 0.3f)
                            else if (!rc.isOperational) SignalRed.copy(alpha = 0.45f)
                            else SignalAmber.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${rc.routeCode} • ${rc.routeName}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${rc.assignedTrainCount} sp. (${rc.totalCars} v.)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (rc.warningMessage != null) {
                                Text(
                                    text = "⚠ ${rc.warningMessage}",
                                    fontSize = 11.sp,
                                    color = if (!rc.isOperational) SignalRed else SignalAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = "✓ Posádka automaticky nasazena a kvalifikována",
                                    fontSize = 10.5.sp,
                                    color = SignalGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverCard(
    driver: TrainDriver,
    assignedTrain: OwnedTrainUnit?,
    assignedRoute: RailwayRoute?,
    numberFormat: NumberFormat,
    onUpskillTraction: (TractionType) -> Unit,
    onUpskillEtcs: () -> Unit,
    onFire: () -> Unit
) {
    val tier = driver.careerTier
    val nextRounds = tier.roundsToNext(driver.experienceRounds)
    val progress = tier.progressToNext(driver.experienceRounds)

    val assignedSpec = assignedTrain?.let { TrainCatalog.getById(it.specId) }
    val hasTractionMismatch = assignedSpec != null &&
        assignedSpec.traction != TractionType.NONE &&
        !driver.qualifiedTractions.contains(assignedSpec.traction)
    val hasEtcsMismatch = assignedRoute != null &&
        assignedRoute.requiresEtcs &&
        !driver.hasEtcsQualification

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = if (hasTractionMismatch || hasEtcsMismatch) {
            BorderStroke(1.dp, SignalAmber.copy(alpha = 0.7f))
        } else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("driver_card_${driver.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(driver.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = "Licence: ${driver.licenseNumber}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                DispatchBadge(
                    text = tier.title,
                    variant = when (tier) {
                        CareerTier.INSTRUKTOR -> DispatchBadgeVariant.POSITIVE
                        CareerTier.SENIOR -> DispatchBadgeVariant.INFO
                        CareerTier.ZKUSENY -> DispatchBadgeVariant.WARNING
                        CareerTier.ZACVIK -> DispatchBadgeVariant.NEUTRAL
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Kvalifikace trakcí + ETCS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DispatchBadge(
                    text = "Diesel",
                    variant = if (driver.qualifiedTractions.contains(TractionType.DIESEL)) DispatchBadgeVariant.POSITIVE else DispatchBadgeVariant.NEUTRAL
                )
                DispatchBadge(
                    text = "Elektrická",
                    variant = if (driver.qualifiedTractions.contains(TractionType.ELECTRIC)) DispatchBadgeVariant.INFO else DispatchBadgeVariant.NEUTRAL
                )
                DispatchBadge(
                    text = if (driver.hasEtcsQualification) "ETCS ✓" else "Bez ETCS",
                    variant = if (driver.hasEtcsQualification) DispatchBadgeVariant.WARNING else DispatchBadgeVariant.NEUTRAL
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Zkušenosti a kariérní progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Praxe: ${driver.experienceRounds} kol" +
                        if (tier.punctualityBonusPercent > 0) " (+${tier.punctualityBonusPercent}% dochvilnost)" else "",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tier.nextTierRounds != null) {
                    Text(
                        text = "Do další úrovně: $nextRounds kol",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Max. hodnost",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SignalGreen
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp),
                color = ModulePersonnelColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Mzda a automatické nasazení
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mzda: ${numberFormat.format(driver.salaryPerRound)} Kč/kolo",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (assignedTrain != null) {
                    val routeLabel = assignedRoute?.let { " • ${it.code}" } ?: ""
                    Text(
                        text = "Auto-nasazen: ${assignedTrain.customName}$routeLabel",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (hasTractionMismatch || hasEtcsMismatch) SignalAmber else SignalGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                } else {
                    Text(
                        text = "Záloha v depu",
                        fontSize = 12.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (hasTractionMismatch || hasEtcsMismatch) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = buildString {
                        if (hasTractionMismatch) append("⚠ Nemá oprávnění na trakci soupravy (${assignedSpec?.traction?.displayName})! ")
                        if (hasEtcsMismatch) append("⚠ Chybí certifikace ETCS pro koridor!")
                    }.trim(),
                    fontSize = 11.sp,
                    color = SignalRed,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Rychlé doškolení chybějících kvalifikací + propuštění
            val missingElectric = !driver.qualifiedTractions.contains(TractionType.ELECTRIC)
            val missingDiesel = !driver.qualifiedTractions.contains(TractionType.DIESEL)
            val missingEtcs = !driver.hasEtcsQualification

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (missingElectric) {
                        OutlinedButton(
                            onClick = { onUpskillTraction(TractionType.ELECTRIC) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("upskill_electric_${driver.id}")
                        ) {
                            Text("+ Elektro (5 tis.)", fontSize = 11.sp)
                        }
                    }
                    if (missingDiesel) {
                        OutlinedButton(
                            onClick = { onUpskillTraction(TractionType.DIESEL) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("upskill_diesel_${driver.id}")
                        ) {
                            Text("+ Diesel (5 tis.)", fontSize = 11.sp)
                        }
                    }
                    if (missingEtcs) {
                        OutlinedButton(
                            onClick = onUpskillEtcs,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("upskill_etcs_${driver.id}")
                        ) {
                            Text("+ ETCS (8 tis.)", fontSize = 11.sp)
                        }
                    }
                }

                TextButton(
                    onClick = onFire,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("fire_driver_${driver.id}")
                ) {
                    Text("Propustit", color = SignalRed, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun ConductorCard(
    conductor: TrainConductor,
    assignedRoute: RailwayRoute?,
    numberFormat: NumberFormat,
    onFire: () -> Unit
) {
    val tier = conductor.careerTier
    val nextRounds = tier.roundsToNext(conductor.experienceRounds)
    val progress = tier.progressToNext(conductor.experienceRounds)

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("conductor_card_${conductor.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(conductor.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        DispatchBadge(
                            text = tier.title,
                            variant = when (tier) {
                                CareerTier.INSTRUKTOR -> DispatchBadgeVariant.POSITIVE
                                CareerTier.SENIOR -> DispatchBadgeVariant.INFO
                                CareerTier.ZKUSENY -> DispatchBadgeVariant.WARNING
                                CareerTier.ZACVIK -> DispatchBadgeVariant.NEUTRAL
                            }
                        )
                    }
                    Text(
                        text = "${conductor.role.displayName} • Mzda: ${numberFormat.format(conductor.salaryPerRound)} Kč/kolo",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onFire,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("fire_conductor_${conductor.id}")
                ) {
                    Text("Propustit", color = SignalRed, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Praxe: ${conductor.experienceRounds} kol" +
                        if (tier.satisfactionRevenueBonusPercent > 0) " (+${tier.satisfactionRevenueBonusPercent}% tržby)" else "",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (assignedRoute != null) {
                    Text(
                        text = "Auto-nasazen: ${assignedRoute.code}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SignalGreen
                    )
                } else {
                    Text(
                        text = if (tier.nextTierRounds != null) "Záloha • další úroveň za $nextRounds kol" else "Záloha v depu",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = if (conductor.role == ConductorRole.VLAKVEDOUCI) RailwayBlue40 else SignalGreen,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}
