package com.example.dopravce.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import com.example.R
import androidx.compose.material.icons.automirrored.filled.AltRoute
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
import com.example.dopravce.model.*
import com.example.dopravce.ui.components.*
import com.example.dopravce.viewmodel.AppScreen
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

/**
 * Modernizovaný Železniční Dispečink (Railway OCC / SCADA Telemetry Console)
 *
 * Profesionální operační velín dopravní společnosti:
 * - Tmavý vzhled operační konzole (grafit, břidlice, antracit)
 * - Návaznost na horní stavovou lištu (AppBar) bez duplicit
 * - Operační návěstidlo (Předodjezdová kontrola) s LED indikátory
 * - Taktilní hlavní dispečerský spínač (Zahájení kola / výprava)
 * - 4-kvadrantová finanční rozvaha a majetková telemetrie
 * - Matice vozového parku a sítě linek
 * - Responzivní pultové rozvržení pro telefon i tablet
 */
@Composable
fun DashboardScreen(
    state: GameState,
    onNavigate: (AppScreen) -> Unit,
    onRunRound: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onFinishEndlessMode: () -> Unit = {},
    onOpenTutorial: () -> Unit = {}
) {
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("cs-CZ")) }

    // Provozní a licenční kontroly
    val isLicenseOk = state.hasSafetyCertificate && state.hasTransportLicense
    val hasActiveRoutes = state.activeContracts.isNotEmpty()
    val isFleetAssignedOk = if (!hasActiveRoutes) true else state.activeContracts.all { it.assignedTrainUnitIds.isNotEmpty() }
    val assignedContractsCount = state.activeContracts.count { it.assignedTrainUnitIds.isNotEmpty() }
    val totalAssignedUnits = state.activeContracts.sumOf { it.assignedTrainUnitIds.size }
    val requiredDrivers = if (totalAssignedUnits == 0) 0 else totalAssignedUnits.coerceAtLeast(1)
    val isCrewOk = if (requiredDrivers == 0) true else state.drivers.size >= requiredDrivers

    // Palivová a energetická bilance
    val fuelReq = remember(state.activeContracts, state.ownedTrains, state.dieselLiters, state.electricityMWh) {
        state.calculateFuelRequirement()
    }
    val isFuelOk = fuelReq.isSufficient

    // Celková provozní připravenost
    val isAllReady = isLicenseOk && isFleetAssignedOk && isCrewOk && isFuelOk

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DispatchDarkBase)
            .testTag("dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 720.dp
        val isNarrowPhone = maxWidth < 400.dp

        if (isTablet) {
            // TABLET: Dvoupultové rozložení (vlevo řízení provozu, vpravo telemetrie)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Levý pult (46 %): Velínský ribbon, operační návěstidlo, hlavní spínač, zápatí
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    CompanyCockpitCard(
                        state = state,
                        numberFormat = numberFormat,
                        onNavigate = onNavigate,
                        onFinishEndlessMode = onFinishEndlessMode
                    )

                    ReadinessCheckCard(
                        state = state,
                        isLicenseOk = isLicenseOk,
                        isFleetAssignedOk = isFleetAssignedOk,
                        assignedContractsCount = assignedContractsCount,
                        totalContractsCount = state.activeContracts.size,
                        isCrewOk = isCrewOk,
                        driversCount = state.drivers.size,
                        requiredDrivers = requiredDrivers,
                        fuelReq = fuelReq,
                        numberFormat = numberFormat,
                        isAllReady = isAllReady,
                        onNavigate = onNavigate
                    )

                    MainRunRoundButton(
                        currentRound = state.currentRound,
                        isAllReady = isAllReady,
                        onRunRound = onRunRound
                    )

                    TutorialLauncherBanner(onOpenTutorial = onOpenTutorial)
                    PrivacyPolicyFooterBanner(onOpenPrivacyPolicy = onOpenPrivacyPolicy)
                }

                // Pravý pult (54 %): Finanční rozvaha, monitor depa, monitor linek
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    FinancialMonitorCard(
                        state = state,
                        numberFormat = numberFormat,
                        isNarrowPhone = false,
                        onNavigate = onNavigate
                    )

                    FleetMonitorCard(
                        state = state,
                        isNarrowPhone = false,
                        onNavigate = onNavigate
                    )

                    RoutesMonitorCard(
                        state = state,
                        numberFormat = numberFormat,
                        onNavigate = onNavigate
                    )
                }
            }
        } else {
            // MOBIL: Jeden přehledný vertikální proud velínu
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(if (isNarrowPhone) Spacing.sm else Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // 1. Velínská stavová lišta
                CompanyCockpitCard(
                    state = state,
                    numberFormat = numberFormat,
                    onNavigate = onNavigate,
                    onFinishEndlessMode = onFinishEndlessMode
                )

                // 2. Operační návěstidlo (Předodjezdová kontrola)
                ReadinessCheckCard(
                    state = state,
                    isLicenseOk = isLicenseOk,
                    isFleetAssignedOk = isFleetAssignedOk,
                    assignedContractsCount = assignedContractsCount,
                    totalContractsCount = state.activeContracts.size,
                    isCrewOk = isCrewOk,
                    driversCount = state.drivers.size,
                    requiredDrivers = requiredDrivers,
                    fuelReq = fuelReq,
                    numberFormat = numberFormat,
                    isAllReady = isAllReady,
                    onNavigate = onNavigate
                )

                // 3. Hlavní dispečerský spínač kola
                MainRunRoundButton(
                    currentRound = state.currentRound,
                    isAllReady = isAllReady,
                    onRunRound = onRunRound
                )

                // 4. Finanční monitoring a rozvaha
                FinancialMonitorCard(
                    state = state,
                    numberFormat = numberFormat,
                    isNarrowPhone = isNarrowPhone,
                    onNavigate = onNavigate
                )

                // 5. Monitor vozového parku
                FleetMonitorCard(
                    state = state,
                    isNarrowPhone = isNarrowPhone,
                    onNavigate = onNavigate
                )

                // 6. Monitor linek a provozu
                RoutesMonitorCard(
                    state = state,
                    numberFormat = numberFormat,
                    onNavigate = onNavigate
                )

                // 7. Průvodce hrou & Zásady ochrany soukromí
                TutorialLauncherBanner(onOpenTutorial = onOpenTutorial)
                PrivacyPolicyFooterBanner(onOpenPrivacyPolicy = onOpenPrivacyPolicy)

                Spacer(modifier = Modifier.height(Spacing.xs))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 1. SEKCE: VELÍNSKÁ STAVOVÁ LIŠTA (COCKPIT STATUS RIBBON)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CompanyCockpitCard(
    state: GameState,
    numberFormat: NumberFormat,
    onNavigate: (AppScreen) -> Unit,
    onFinishEndlessMode: () -> Unit
) {
    val operationalModeText = when {
        state.currentRound == 0 -> "KOLO 0 · LICENCE DÚ"
        state.isEndlessMode -> "NEKONEČNÝ REŽIM"
        else -> "PLNÝ PROVOZ"
    }

    val operationalVariant = when {
        state.currentRound == 0 -> DispatchBadgeVariant.WARNING
        state.isEndlessMode -> DispatchBadgeVariant.INFO
        else -> DispatchBadgeVariant.POSITIVE
    }

    DispatchConsoleCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripColor = DispatchTeal
    ) {
        // Obrazový hero banner s českou železnicí
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(115.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_railway),
                contentDescription = "Česká železniční trať",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                DispatchNavy.copy(alpha = 0.55f),
                                DispatchNavy.copy(alpha = 0.95f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = state.companyName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${state.activeContracts.size} aktivních linek • ${state.ownedTrains.size} vozidel v parku",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = DispatchTeal,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        // Živá animace jedoucího vlaku s elektrickou trakcí a návěstidlem
        AnimatedTrainRunner(
            isAccelerated = false,
            trainLabel = state.companyName
        )

        Spacer(modifier = Modifier.height(Spacing.sm))

        // Horní velínský pruh: Označení stanoviště a operační režim
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(DispatchTeal)
                )
                Text(
                    text = "DISPEČINK SPOLEČNOSTI",
                    style = MaterialTheme.typography.labelSmall,
                    color = DispatchTeal,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }

            DispatchBadge(
                text = operationalModeText,
                variant = operationalVariant
            )
        }

        Spacer(modifier = Modifier.height(Spacing.sm))
        HorizontalDivider(color = DispatchBorder, thickness = DispatchDimensions.BorderThin)
        Spacer(modifier = Modifier.height(Spacing.sm))

        // Řada telemetrických ukazatelů: Reputace, Spokojenost, Úspěchy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Reputace
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = DispatchStatusWarning,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Reputace: ${state.reputation} %",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Spokojenost cestujících
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Default.SentimentSatisfiedAlt,
                    contentDescription = null,
                    tint = DispatchStatusPositive,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Spokojenost: ${state.passengerSatisfaction} %",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Úspěchy / trofeje
            Surface(
                onClick = { onNavigate(AppScreen.ACHIEVEMENTS) },
                shape = Shapes.small,
                color = DispatchCardElevated,
                border = BorderStroke(1.dp, DispatchBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Úspěchy",
                        tint = DispatchTeal,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${state.unlockedAchievementIds.size} / ${AchievementCatalog.allAchievements.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DispatchTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Informace a volba pro nekonečný režim
        if (state.isEndlessMode) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Shapes.small)
                    .background(DispatchStatusCritical.copy(alpha = 0.12f))
                    .padding(horizontal = Spacing.md, vertical = Spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Skóre v nekonečném režimu: ${numberFormat.format(state.currentScore)} b.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchTextPrimary
                )
                DispatchOutlinedButton(
                    onClick = onFinishEndlessMode,
                    contentPadding = PaddingValues(horizontal = Spacing.sm, vertical = 2.dp),
                    border = BorderStroke(1.dp, DispatchStatusCritical.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Ukončit kariéru",
                        style = MaterialTheme.typography.labelSmall,
                        color = DispatchStatusCritical,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. SEKCE: OPERAČNÍ NÁVĚSTIDLO (PŘEDODJEZDOVÁ KONTROLA)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ReadinessCheckCard(
    state: GameState,
    isLicenseOk: Boolean,
    isFleetAssignedOk: Boolean,
    assignedContractsCount: Int,
    totalContractsCount: Int,
    isCrewOk: Boolean,
    driversCount: Int,
    requiredDrivers: Int,
    fuelReq: FuelRequirement,
    numberFormat: NumberFormat,
    isAllReady: Boolean,
    onNavigate: (AppScreen) -> Unit
) {
    val isFuelOk = fuelReq.isSufficient
    val unassignedContractsCount = totalContractsCount - assignedContractsCount

    DispatchConsoleCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dispatch_readiness_card"),
        accentStripColor = if (isAllReady) DispatchStatusPositive else DispatchStatusWarning
    ) {
        // Hlavička návěstidla s celkovým provozním statusem
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.FactCheck,
                    contentDescription = null,
                    tint = if (isAllReady) DispatchStatusPositive else DispatchStatusWarning,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "PŘEDODJEZDOVÁ PROVOZNÍ KONTROLA",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = DispatchTextPrimary
                )
            }

            DispatchBadge(
                text = if (isAllReady) "VOLNO · PŘIPRAVENO" else "VÝSTRAHA · BLOKOVÁNO",
                variant = if (isAllReady) DispatchBadgeVariant.POSITIVE else DispatchBadgeVariant.WARNING,
                showIndicator = true
            )
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        // 4 povinné podmínky s technickým LED indikátorem
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            // 1. Licence Drážního úřadu
            ConsoleConditionRow(
                label = "Licence a osvědčení Drážního úřadu",
                statusText = if (isLicenseOk) "Platné (JOB i Licence uděleny)" else "Vyžadováno dokončení rozhovoru v Kole 0",
                isOk = isLicenseOk,
                onClick = { onNavigate(AppScreen.STORY_OFFICE) }
            )

            // 2. Obsazení linek vlaky
            ConsoleConditionRow(
                label = "Vozidla pro aktivní linky",
                statusText = when {
                    totalContractsCount == 0 -> "Zatím žádné aktivní linky (v pořádku pro začátek)"
                    isFleetAssignedOk -> "Všechny linky obsazeny ($assignedContractsCount/$totalContractsCount)"
                    else -> "Pozor: $unassignedContractsCount smluv nemá přiřazený vlak"
                },
                isOk = isFleetAssignedOk,
                onClick = { onNavigate(AppScreen.ROUTES) }
            )

            // 3. Strojvedoucí a vlakové čety
            ConsoleConditionRow(
                label = "Strojvedoucí pro provozované vlaky",
                statusText = when {
                    requiredDrivers == 0 -> "K dispozici $driversCount strojvedoucích (žádný vlak v provozu)"
                    isCrewOk -> "$driversCount strojvedoucích pro $requiredDrivers souprav"
                    else -> "Chybí strojvedoucí (máte $driversCount, potřeba $requiredDrivers)"
                },
                isOk = isCrewOk,
                onClick = { onNavigate(AppScreen.PERSONNEL) }
            )

            // 4. Palivo a trakční elektřina
            val fuelStatusText = when {
                isFuelOk -> "Zásoby postačují (${numberFormat.format(state.dieselLiters.toInt())} l / ${String.format(Locale.US, "%.1f", state.electricityMWh)} MWh)"
                fuelReq.missingDieselLiters > 0 && fuelReq.missingElectricityMWh > 0 -> {
                    "Chybí ${numberFormat.format(fuelReq.missingDieselLiters.toInt())} l nafty a ${String.format(Locale.US, "%.1f", fuelReq.missingElectricityMWh)} MWh"
                }
                fuelReq.missingDieselLiters > 0 -> "Chybí ${numberFormat.format(fuelReq.missingDieselLiters.toInt())} l motorové nafty"
                else -> "Chybí ${String.format(Locale.US, "%.1f", fuelReq.missingElectricityMWh)} MWh trakčního proudu"
            }
            ConsoleConditionRow(
                label = "Zásoby paliva a trakční energie",
                statusText = fuelStatusText,
                isOk = isFuelOk,
                onClick = { onNavigate(AppScreen.FINANCE) }
            )
        }

        // Doporučení dispečinku (neblokující provoz)
        val wornUnitsCount = state.ownedTrains.count { it.conditionPercent < 60 }
        val expiringContractsCount = state.activeContracts.count { it.contractRoundsLeft <= 1 }
        val freeTrainsCount = state.ownedTrains.count { unit ->
            TrainCatalog.getById(unit.specId).canLeadTrain && state.activeContracts.none { it.assignedTrainUnitIds.contains(unit.id) }
        }

        if (wornUnitsCount > 0 || expiringContractsCount > 0 || freeTrainsCount > 0) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            HorizontalDivider(color = DispatchBorder, thickness = DispatchDimensions.BorderThin)
            Spacer(modifier = Modifier.height(Spacing.xs))

            Text(
                text = "Provozní doporučení dispečinku:",
                style = MaterialTheme.typography.labelSmall,
                color = DispatchTextMuted,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))

            if (wornUnitsCount > 0) {
                RecommendationNotice(
                    text = "$wornUnitsCount vozidel vykazuje vyšší opotřebení (pod 60 %). Zvažte servis v Depu.",
                    icon = Icons.Default.Build,
                    tint = DispatchStatusWarning
                )
            }
            if (expiringContractsCount > 0) {
                RecommendationNotice(
                    text = "$expiringContractsCount krajským smlouvám zbývá poslední kolo. Připravte se na tendry.",
                    icon = Icons.Default.Timer,
                    tint = DispatchStatusWarning
                )
            }
            if (freeTrainsCount > 0) {
                RecommendationNotice(
                    text = "V depu máte $freeTrainsCount volných souprav připravených k nasazení nebo záloze.",
                    icon = Icons.Default.Info,
                    tint = DispatchTeal
                )
            }
        }
    }
}

@Composable
private fun ConsoleConditionRow(
    label: String,
    statusText: String,
    isOk: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = Shapes.small,
        color = DispatchCardElevated.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            if (isOk) DispatchStatusPositive.copy(alpha = 0.35f) else DispatchStatusWarning.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                DispatchConsoleLed(
                    isActive = true,
                    color = if (isOk) DispatchStatusPositive else DispatchStatusWarning,
                    size = 10.dp
                )
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DispatchTextPrimary
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = if (isOk) DispatchStatusPositive else DispatchStatusWarning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = DispatchTextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun RecommendationNotice(
    text: String,
    icon: ImageVector,
    tint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.sp,
            color = DispatchTextSecondary
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. SEKCE: HLAVNÍ DISPEČERSKÝ SPÍNAČ (MASTER DISPATCH ACTION)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MainRunRoundButton(
    currentRound: Int,
    isAllReady: Boolean,
    onRunRound: () -> Unit
) {
    val actionColor = if (isAllReady) DispatchStatusPositive else DispatchStatusWarning
    val buttonText = if (currentRound == 0) {
        "VSTOUPIT NA DRÁŽNÍ ÚŘAD (KOLO 0)"
    } else {
        "ZAHÁJIT PROVOZ V KOLE $currentRound"
    }

    DispatchButton(
        onClick = onRunRound,
        testTag = "run_round_button",
        colors = ButtonDefaults.buttonColors(
            containerColor = actionColor,
            contentColor = Color.Black
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isAllReady) Color.White else Color(0xFFFFD54F))
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = buttonText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.width(Spacing.xs))
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. SEKCE: FINANČNÍ MONITORING & ROZVAHA
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FinancialMonitorCard(
    state: GameState,
    numberFormat: NumberFormat,
    isNarrowPhone: Boolean,
    onNavigate: (AppScreen) -> Unit
) {
    val totalDebt = state.totalDebt
    val netWorth = state.totalCompanyWealth
    val fleetValue = state.totalFleetValue
    val activeLoansCount = state.activeLoans.size
    val roundRepayments = state.activeLoans.sumOf { it.roundRepayment }

    DispatchConsoleCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripColor = DispatchTeal
    ) {
        // Hlavička sekce s tlačítkem navigace do Financí
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = DispatchTeal,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "FINANČNÍ ROZVAHA SPOLEČNOSTI",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = DispatchTextPrimary
                )
            }

            DispatchOutlinedButton(
                onClick = { onNavigate(AppScreen.FINANCE) },
                contentPadding = PaddingValues(horizontal = Spacing.sm, vertical = 2.dp),
                border = BorderStroke(1.dp, DispatchBorder)
            ) {
                Text(
                    text = "Finance & úvěry",
                    style = MaterialTheme.typography.labelSmall,
                    color = DispatchTeal,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        // 4-kvadrantová telemetrie rozvahy
        if (isNarrowPhone) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                DispatchConsoleMetricSegment(
                    label = "Hotovost (Pokladna)",
                    value = "${numberFormat.format(state.money)} Kč",
                    valueColor = if (state.money >= 0) DispatchStatusPositive else DispatchStatusCritical,
                    icon = Icons.Default.Payments,
                    iconTint = if (state.money >= 0) DispatchStatusPositive else DispatchStatusCritical
                )
                DispatchConsoleMetricSegment(
                    label = "Hodnota vozového parku",
                    value = "${numberFormat.format(fleetValue)} Kč",
                    valueColor = DispatchTextPrimary,
                    icon = Icons.Default.DirectionsTransit,
                    iconTint = DispatchTeal
                )
                DispatchConsoleMetricSegment(
                    label = "Nesplacený dluh",
                    value = if (totalDebt > 0L) "-${numberFormat.format(totalDebt)} Kč" else "0 Kč",
                    valueColor = if (totalDebt > 0L) DispatchStatusWarning else DispatchStatusPositive,
                    icon = Icons.Default.ReceiptLong,
                    iconTint = if (totalDebt > 0L) DispatchStatusWarning else DispatchStatusPositive,
                    badgeText = if (activeLoansCount > 0) "$activeLoansCount úvěry" else "Bez dluhu",
                    badgeColor = if (totalDebt > 0L) DispatchStatusWarning else DispatchStatusPositive
                )
                DispatchConsoleMetricSegment(
                    label = "Čisté jmění",
                    value = "${numberFormat.format(netWorth)} Kč",
                    valueColor = if (netWorth >= 0) DispatchTeal else DispatchStatusCritical,
                    icon = Icons.Default.Savings,
                    iconTint = DispatchTeal,
                    badgeText = "Vlastní kapitál",
                    badgeColor = DispatchTeal
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    DispatchConsoleMetricSegment(
                        label = "Pokladna",
                        value = "${numberFormat.format(state.money)} Kč",
                        valueColor = if (state.money >= 0) DispatchStatusPositive else DispatchStatusCritical,
                        icon = Icons.Default.Payments,
                        iconTint = if (state.money >= 0) DispatchStatusPositive else DispatchStatusCritical
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    DispatchConsoleMetricSegment(
                        label = "Vozový park",
                        value = "${numberFormat.format(fleetValue)} Kč",
                        valueColor = DispatchTextPrimary,
                        icon = Icons.Default.DirectionsTransit,
                        iconTint = DispatchTeal
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    DispatchConsoleMetricSegment(
                        label = "Nesplacený dluh",
                        value = if (totalDebt > 0L) "-${numberFormat.format(totalDebt)} Kč" else "0 Kč",
                        valueColor = if (totalDebt > 0L) DispatchStatusWarning else DispatchStatusPositive,
                        icon = Icons.Default.ReceiptLong,
                        iconTint = if (totalDebt > 0L) DispatchStatusWarning else DispatchStatusPositive,
                        badgeText = if (activeLoansCount > 0) "$activeLoansCount úvěry" else "Bez dluhu",
                        badgeColor = if (totalDebt > 0L) DispatchStatusWarning else DispatchStatusPositive
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    DispatchConsoleMetricSegment(
                        label = "Čisté jmění",
                        value = "${numberFormat.format(netWorth)} Kč",
                        valueColor = if (netWorth >= 0) DispatchTeal else DispatchStatusCritical,
                        icon = Icons.Default.Savings,
                        iconTint = DispatchTeal,
                        badgeText = "Vlastní kapitál",
                        badgeColor = DispatchTeal
                    )
                }
            }
        }

        // Pomocná telemetrie o plánované anuitní splátce
        if (totalDebt > 0L) {
            Spacer(modifier = Modifier.height(Spacing.xs))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Plánovaná splátka v příštím kole:",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchTextMuted
                )
                Text(
                    text = "${numberFormat.format(roundRepayments)} Kč",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = DispatchTextPrimary
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 5. SEKCE: MONITOR VOZOVÉHO PARKU (DEPO)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FleetMonitorCard(
    state: GameState,
    isNarrowPhone: Boolean,
    onNavigate: (AppScreen) -> Unit
) {
    val leadUnits = state.ownedTrains.filter { TrainCatalog.getById(it.specId).canLeadTrain }
    val totalCompositions = leadUnits.size
    val assignedUnits = state.activeContracts.flatMap { it.assignedTrainUnitIds }.distinct()
    val assignedCompositionsCount = leadUnits.count { assignedUnits.contains(it.id) }
    val freeCompositionsCount = totalCompositions - assignedCompositionsCount

    val motorUnitsCount = state.ownedTrains.count { TrainCatalog.getById(it.specId).kind == VehicleKind.UNIT }
    val locomotivesCount = state.ownedTrains.count { TrainCatalog.getById(it.specId).kind == VehicleKind.LOCOMOTIVE }
    val passengerCarsCount = state.ownedTrains.count { TrainCatalog.getById(it.specId).kind == VehicleKind.PASSENGER_CAR }

    val avgCondition = if (state.ownedTrains.isNotEmpty()) {
        state.ownedTrains.map { it.conditionPercent }.average().toInt()
    } else 100

    val needsMaintenanceCount = state.ownedTrains.count { it.conditionPercent < 100 }

    DispatchConsoleCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripColor = DispatchTeal
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsTransit,
                    contentDescription = null,
                    tint = DispatchTeal,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "VOZOVÝ PARK (${state.ownedTrains.size} vozidel)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = DispatchTextPrimary
                )
            }

            DispatchOutlinedButton(
                onClick = { onNavigate(AppScreen.DEPOT) },
                contentPadding = PaddingValues(horizontal = Spacing.sm, vertical = 2.dp),
                border = BorderStroke(1.dp, DispatchBorder)
            ) {
                Text(
                    text = "Vozové depo",
                    style = MaterialTheme.typography.labelSmall,
                    color = DispatchTeal,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        // 4 kategorie vozového parku
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            CategoryTile(
                title = "Soupravy",
                count = "$totalCompositions",
                subText = "$assignedCompositionsCount na linkách",
                modifier = Modifier.weight(1f)
            )
            CategoryTile(
                title = "Motorové jednotky",
                count = "$motorUnitsCount",
                subText = "Řady 810 / 814",
                modifier = Modifier.weight(1f)
            )
            CategoryTile(
                title = "Lokomotivy",
                count = "$locomotivesCount",
                subText = "Traťové stroje",
                modifier = Modifier.weight(1f)
            )
            CategoryTile(
                title = "Vagony",
                count = "$passengerCarsCount",
                subText = "Přípojné vozy",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(Spacing.xs))
        HorizontalDivider(color = DispatchBorder, thickness = DispatchDimensions.BorderThin)
        Spacer(modifier = Modifier.height(Spacing.xs))

        // Technický stav a údržba
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Průměrná technická kondice: $avgCondition %",
                style = MaterialTheme.typography.bodySmall,
                color = if (avgCondition >= 80) DispatchStatusPositive else DispatchStatusWarning,
                fontWeight = FontWeight.SemiBold
            )

            if (needsMaintenanceCount > 0) {
                Text(
                    text = "$needsMaintenanceCount vozidel k údržbě",
                    style = MaterialTheme.typography.labelSmall,
                    color = DispatchStatusWarning
                )
            } else {
                Text(
                    text = "Vozidla v 100% stavu",
                    style = MaterialTheme.typography.labelSmall,
                    color = DispatchStatusPositive
                )
            }
        }

        // Výbava ETCS a Wi-Fi
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Text(
                text = "ETCS: ${state.etcsUnitsCount} vozidel",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = DispatchTextSecondary
            )
            Text(
                text = "Palubní Wi-Fi: ${state.wifiUnitsCount} vozidel",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = DispatchTextSecondary
            )
            if (freeCompositionsCount > 0) {
                Text(
                    text = "Rezerva: $freeCompositionsCount souprav v depu",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = DispatchTeal
                )
            }
        }
    }
}

@Composable
private fun CategoryTile(
    title: String,
    count: String,
    subText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = Shapes.small,
        color = DispatchCardElevated.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, DispatchBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(Spacing.xs)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = DispatchTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DispatchTextPrimary
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 8.5.sp,
                color = DispatchTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 6. SEKCE: MONITOR LINEK A PROVOZU
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun RoutesMonitorCard(
    state: GameState,
    numberFormat: NumberFormat,
    onNavigate: (AppScreen) -> Unit
) {
    val totalVlKm = state.activeContracts.sumOf { state.resolveRoute(it.routeId).roundVlKm }

    DispatchConsoleCard(
        modifier = Modifier.fillMaxWidth(),
        accentStripColor = DispatchTeal
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.AltRoute,
                    contentDescription = null,
                    tint = DispatchTeal,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "LINKY A PROVOZ (${state.activeContracts.size} smluv)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = DispatchTextPrimary
                )
            }

            DispatchOutlinedButton(
                onClick = { onNavigate(AppScreen.ROUTES) },
                contentPadding = PaddingValues(horizontal = Spacing.sm, vertical = 2.dp),
                border = BorderStroke(1.dp, DispatchBorder)
            ) {
                Text(
                    text = "Linky & tendry",
                    style = MaterialTheme.typography.labelSmall,
                    color = DispatchTeal,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        if (state.activeContracts.isEmpty()) {
            Surface(
                shape = Shapes.small,
                color = DispatchCardElevated.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, DispatchBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.xs)
            ) {
                Text(
                    text = "Zatím nemáte vysoutěženou žádnou trať. Po dokončení Kola 0 se můžete přihlásit do krajských soutěží.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DispatchTextMuted,
                    modifier = Modifier.padding(Spacing.sm)
                )
            }
        } else {
            Text(
                text = "Plánovaný dopravní výkon: ${numberFormat.format(totalVlKm)} vlkm za kolo",
                style = MaterialTheme.typography.bodySmall,
                color = DispatchTextSecondary
            )

            Spacer(modifier = Modifier.height(Spacing.xs))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.activeContracts.forEach { contract ->
                    val route = state.resolveRoute(contract.routeId)
                    val assignedTrains = state.ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
                    val totalSeats = assignedTrains.sumOf { it.getCompositionSeats(state.ownedTrains) }
                    val isExpiring = !contract.isCommercial && contract.contractRoundsLeft <= 1

                    Surface(
                        shape = Shapes.small,
                        color = DispatchCardElevated.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (isExpiring) DispatchStatusWarning.copy(alpha = 0.5f) else DispatchBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = route.code,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = DispatchTeal
                                    )
                                    Text(
                                        text = route.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = DispatchTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${route.distanceKm} km • ${assignedTrains.size} souprav • $totalSeats míst",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DispatchTextMuted
                                )
                            }

                            DispatchBadge(
                                text = when {
                                    contract.isCommercial -> "KOMERČNÍ"
                                    isExpiring -> "POSLEDNÍ KOLO"
                                    else -> "Zbývá ${contract.contractRoundsLeft} kol"
                                },
                                variant = when {
                                    contract.isCommercial -> DispatchBadgeVariant.INFO
                                    isExpiring -> DispatchBadgeVariant.WARNING
                                    else -> DispatchBadgeVariant.NEUTRAL
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 7. SEKCE: ZÁPATÍ (PRŮVODCE HROU & ZÁSADY OCHRANY SOUKROMÍ)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TutorialLauncherBanner(onOpenTutorial: () -> Unit) {
    Surface(
        onClick = onOpenTutorial,
        shape = Shapes.small,
        color = DispatchCardElevated.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_tutorial_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = DispatchTeal,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Průvodce hrou & Pravidla železnice",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DispatchTextPrimary
                    )
                    Text(
                        text = "Ilustrovaný návod od založení po vedení v lize",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = DispatchTextSecondary
                    )
                }
            }
            DispatchOutlinedButton(
                onClick = onOpenTutorial,
                contentPadding = PaddingValues(horizontal = Spacing.sm, vertical = 2.dp),
                border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Otevřít",
                    style = MaterialTheme.typography.labelSmall,
                    color = DispatchTeal,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PrivacyPolicyFooterBanner(onOpenPrivacyPolicy: () -> Unit) {
    Surface(
        onClick = onOpenPrivacyPolicy,
        shape = Shapes.small,
        color = DispatchCardElevated.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, DispatchBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_privacy_policy_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = DispatchStatusPositive,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Zásady ochrany soukromí (bez reklam, lokální data)",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = DispatchTextSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = DispatchTextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
