package com.example.dopravce.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.AchievementCatalog
import com.example.dopravce.model.GameState
import com.example.dopravce.model.RouteCatalog
import com.example.dopravce.model.TrainCatalog
import com.example.dopravce.model.TractionType
import com.example.dopravce.viewmodel.AppScreen
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun DashboardScreen(
    state: GameState,
    onNavigate: (AppScreen) -> Unit,
    onRunRound: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onFinishEndlessMode: () -> Unit = {},
    onOpenTutorial: () -> Unit = {}
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    // Dispatch readiness calculations
    val isLicenseOk = state.hasSafetyCertificate && state.hasTransportLicense
    val hasActiveRoutes = state.activeContracts.isNotEmpty()
    val isFleetAssignedOk = hasActiveRoutes && state.activeContracts.all { it.assignedTrainUnitIds.isNotEmpty() }
    val totalAssignedUnits = state.activeContracts.sumOf { it.assignedTrainUnitIds.size }
    val requiredDrivers = totalAssignedUnits.coerceAtLeast(1)
    val isCrewOk = if (totalAssignedUnits == 0) true else state.drivers.size >= requiredDrivers

    val fuelReq = state.calculateFuelRequirement()
    val isFuelOk = fuelReq.isSufficient
    val requiredDieselLiters = fuelReq.requiredDieselLiters
    val requiredElectricMWh = fuelReq.requiredElectricityMWh
    val isAllReady = isLicenseOk && isFleetAssignedOk && isCrewOk && isFuelOk

    val fuelDetail = when {
        isFuelOk -> if (requiredDieselLiters > 0 || requiredElectricMWh > 0) {
            "Dostatek (${numberFormat.format(state.dieselLiters.toInt())} l / ${String.format(Locale.US, "%.1f", state.electricityMWh)} MWh)"
        } else {
            "Dostatečné zásoby"
        }
        fuelReq.missingDieselLiters > 0 && fuelReq.missingElectricityMWh > 0 -> {
            "Chybí nafta i proud"
        }
        fuelReq.missingDieselLiters > 0 -> {
            "Chybí ${numberFormat.format(fuelReq.missingDieselLiters.toInt())} l"
        }
        else -> {
            "Chybí ${String.format(Locale.US, "%.1f", fuelReq.missingElectricityMWh)} MWh"
        }
    }

    // Card expansion states (collapsible so data is not all dumped in one place)
    var isSemaforExpanded by remember { mutableStateOf(!isAllReady) }
    var isRoutesExpanded by remember { mutableStateOf(false) }
    var isEnergyExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTablet = maxWidth >= 720.dp
        val isNarrowPhone = maxWidth < 420.dp

        if (isTablet) {
            // Tablet: Two-panel side-by-side layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Panel (48% width): Cockpit, CTA, Semafor, Energies
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CockpitHeaderCard(
                        state = state,
                        numberFormat = numberFormat,
                        isNarrowPhone = false,
                        onNavigateAchievements = { onNavigate(AppScreen.ACHIEVEMENTS) }
                    )

                    MainRunRoundButton(
                        currentRound = state.currentRound,
                        onRunRound = onRunRound
                    )

                    if (state.isEndlessMode) {
                        EndlessModeBanner(
                            state = state,
                            numberFormat = numberFormat,
                            onFinishEndlessMode = onFinishEndlessMode
                        )
                    }

                    ExpandableSemaforCard(
                        isAllReady = isAllReady,
                        isLicenseOk = isLicenseOk,
                        isFleetAssignedOk = isFleetAssignedOk,
                        isCrewOk = isCrewOk,
                        isFuelOk = isFuelOk,
                        fuelDetail = fuelDetail,
                        hasActiveRoutes = hasActiveRoutes,
                        activeContractsCount = state.activeContracts.size,
                        assignedContractsCount = state.activeContracts.count { it.assignedTrainUnitIds.isNotEmpty() },
                        driversCount = state.drivers.size,
                        requiredDrivers = requiredDrivers,
                        isExpanded = isSemaforExpanded,
                        onToggleExpand = { isSemaforExpanded = !isSemaforExpanded },
                        isNarrowPhone = false,
                        onNavigate = onNavigate
                    )

                    ExpandableEnergyCard(
                        state = state,
                        requiredDiesel = requiredDieselLiters,
                        requiredElectricity = requiredElectricMWh,
                        numberFormat = numberFormat,
                        isExpanded = isEnergyExpanded,
                        onToggleExpand = { isEnergyExpanded = !isEnergyExpanded },
                        onNavigate = onNavigate
                    )
                }

                // Right Panel (52% width): Active routes, Modules grid, Tutorial & Privacy
                Column(
                    modifier = Modifier
                        .weight(0.52f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ExpandableRoutesCard(
                        state = state,
                        isExpanded = isRoutesExpanded,
                        onToggleExpand = { isRoutesExpanded = !isRoutesExpanded },
                        onNavigate = onNavigate
                    )

                    ModulesNavigationSection(
                        state = state,
                        isNarrowPhone = false,
                        onNavigate = onNavigate
                    )

                    TutorialLauncherBanner(onOpenTutorial = onOpenTutorial)

                    PrivacyPolicyFooterBanner(onOpenPrivacyPolicy = onOpenPrivacyPolicy)
                }
            }
        } else {
            // Phone: Single column with clean expandable cards
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(if (isNarrowPhone) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Hero Cockpit Header
                CockpitHeaderCard(
                    state = state,
                    numberFormat = numberFormat,
                    isNarrowPhone = isNarrowPhone,
                    onNavigateAchievements = { onNavigate(AppScreen.ACHIEVEMENTS) }
                )

                // 2. Main CTA Button
                MainRunRoundButton(
                    currentRound = state.currentRound,
                    onRunRound = onRunRound
                )

                // Endless mode banner
                if (state.isEndlessMode) {
                    EndlessModeBanner(
                        state = state,
                        numberFormat = numberFormat,
                        onFinishEndlessMode = onFinishEndlessMode
                    )
                }

                // 3. Expandable Card: Předodjezdový semafor
                ExpandableSemaforCard(
                    isAllReady = isAllReady,
                    isLicenseOk = isLicenseOk,
                    isFleetAssignedOk = isFleetAssignedOk,
                    isCrewOk = isCrewOk,
                    isFuelOk = isFuelOk,
                    fuelDetail = fuelDetail,
                    hasActiveRoutes = hasActiveRoutes,
                    activeContractsCount = state.activeContracts.size,
                    assignedContractsCount = state.activeContracts.count { it.assignedTrainUnitIds.isNotEmpty() },
                    driversCount = state.drivers.size,
                    requiredDrivers = requiredDrivers,
                    isExpanded = isSemaforExpanded,
                    onToggleExpand = { isSemaforExpanded = !isSemaforExpanded },
                    isNarrowPhone = isNarrowPhone,
                    onNavigate = onNavigate
                )

                // 4. Expandable Card: Aktivní linky & soupravy
                ExpandableRoutesCard(
                    state = state,
                    isExpanded = isRoutesExpanded,
                    onToggleExpand = { isRoutesExpanded = !isRoutesExpanded },
                    onNavigate = onNavigate
                )

                // 5. Expandable Card: Zásoby paliva a energií
                ExpandableEnergyCard(
                    state = state,
                    requiredDiesel = requiredDieselLiters,
                    requiredElectricity = requiredElectricMWh,
                    numberFormat = numberFormat,
                    isExpanded = isEnergyExpanded,
                    onToggleExpand = { isEnergyExpanded = !isEnergyExpanded },
                    onNavigate = onNavigate
                )

                // 6. Rychlá správa společnosti (Karty sekcí v barvách tutoriálu)
                ModulesNavigationSection(
                    state = state,
                    isNarrowPhone = isNarrowPhone,
                    onNavigate = onNavigate
                )

                // 7. Průvodce hrou banner
                TutorialLauncherBanner(onOpenTutorial = onOpenTutorial)

                // 8. Privacy policy banner
                PrivacyPolicyFooterBanner(onOpenPrivacyPolicy = onOpenPrivacyPolicy)

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CockpitHeaderCard(
    state: GameState,
    numberFormat: NumberFormat,
    isNarrowPhone: Boolean,
    onNavigateAchievements: () -> Unit = {}
) {
    val unlockedCount = state.unlockedAchievementIds.size
    val totalAchievements = AchievementCatalog.allAchievements.size

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(if (isNarrowPhone) 12.dp else 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = "DISPEČINK SPOLEČNOSTI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = ModuleDispatchColor,
                            letterSpacing = 1.sp,
                            fontSize = if (isNarrowPhone) 9.5.sp else 10.5.sp
                        )
                    )
                    Text(
                        text = state.companyName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isNarrowPhone) 15.sp else 18.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Reputation badge
                Surface(
                    color = SignalGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = ModuleDispatchColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${state.reputation} %",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SignalGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(10.dp))

            if (isNarrowPhone) {
                // Tier 1: Celkové jmění (Full width, clear and prominent)
                MetricChip(
                    label = "Celkové jmění společnosti",
                    value = "${numberFormat.format(state.totalCompanyWealth)} Kč",
                    icon = Icons.Default.AccountBalance,
                    iconTint = ModuleFinanceColor,
                    isNarrow = false
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Tier 2: Spokojenost & Vozový park side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        MetricChip(
                            label = "Spokojenost",
                            value = "${state.passengerSatisfaction} %",
                            icon = Icons.Default.SentimentSatisfiedAlt,
                            iconTint = SignalGreen,
                            isNarrow = false
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        MetricChip(
                            label = "Vozový park",
                            value = "${state.ownedTrains.size} souprav",
                            icon = Icons.Default.DirectionsTransit,
                            iconTint = ModuleDepotColor,
                            isNarrow = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Tier 3: Přepraveno cestujících & Úspěchy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1.1f)) {
                        MetricChip(
                            label = "Přepraveno celkem",
                            value = "${numberFormat.format(state.totalPassengersAllTime)} osob",
                            icon = Icons.Default.Groups,
                            iconTint = ModuleRoutesColor,
                            isNarrow = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigateAchievements() }
                    ) {
                        MetricChip(
                            label = "Úspěchy & trofeje",
                            value = "$unlockedCount / $totalAchievements",
                            icon = Icons.Default.EmojiEvents,
                            iconTint = ModuleLeaderboardColor,
                            isNarrow = false
                        )
                    }
                }
            } else {
                // 4 Key metrics for wider screens
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1.2f)) {
                        MetricChip(
                            label = "Celkové jmění",
                            value = "${numberFormat.format(state.totalCompanyWealth)} Kč",
                            icon = Icons.Default.AccountBalance,
                            iconTint = ModuleFinanceColor,
                            isNarrow = false
                        )
                    }
                    Box(modifier = Modifier.weight(0.9f)) {
                        MetricChip(
                            label = "Spokojenost",
                            value = "${state.passengerSatisfaction} %",
                            icon = Icons.Default.SentimentSatisfiedAlt,
                            iconTint = SignalGreen,
                            isNarrow = false
                        )
                    }
                    Box(modifier = Modifier.weight(0.9f)) {
                        MetricChip(
                            label = "Vozový park",
                            value = "${state.ownedTrains.size} souprav",
                            icon = Icons.Default.DirectionsTransit,
                            iconTint = ModuleDepotColor,
                            isNarrow = false
                        )
                    }
                    Box(modifier = Modifier.weight(1.1f)) {
                        MetricChip(
                            label = "Přepraveno",
                            value = "${numberFormat.format(state.totalPassengersAllTime)} osob",
                            icon = Icons.Default.Groups,
                            iconTint = ModuleRoutesColor,
                            isNarrow = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigateAchievements() }
                    ) {
                        MetricChip(
                            label = "Úspěchy",
                            value = "$unlockedCount / $totalAchievements",
                            icon = Icons.Default.EmojiEvents,
                            iconTint = ModuleLeaderboardColor,
                            isNarrow = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    isNarrow: Boolean
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(if (isNarrow) 11.dp else 13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                fontSize = if (isNarrow) 9.sp else 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            fontSize = if (isNarrow) 11.5.sp else 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MainRunRoundButton(
    currentRound: Int,
    onRunRound: () -> Unit
) {
    Button(
        onClick = onRunRound,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("run_round_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ModuleDispatchColor)
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "ZAHÁJIT PROVOZ V KOLE $currentRound",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                fontSize = 14.sp
            )
        )
    }
}

@Composable
private fun EndlessModeBanner(
    state: GameState,
    numberFormat: NumberFormat,
    onFinishEndlessMode: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SignalGreen.copy(alpha = 0.12f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, SignalGreen.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = SignalGreen.copy(alpha = 0.2f),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Default.AllInclusive,
                        contentDescription = null,
                        tint = SignalGreen,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Nekonečný režim", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SignalGreen)
                    Text("Kolo ${state.currentRound} • Skóre ${numberFormat.format(state.currentScore)} b.", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FilledTonalButton(
                onClick = onFinishEndlessMode,
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = SignalRed.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("Ukončit hru", color = SignalRed, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ExpandableSemaforCard(
    isAllReady: Boolean,
    isLicenseOk: Boolean,
    isFleetAssignedOk: Boolean,
    isCrewOk: Boolean,
    isFuelOk: Boolean,
    fuelDetail: String = if (isFuelOk) "Dostatečné zásoby" else "Nutno doplnit naftu/proud",
    hasActiveRoutes: Boolean,
    activeContractsCount: Int,
    assignedContractsCount: Int,
    driversCount: Int,
    requiredDrivers: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    isNarrowPhone: Boolean,
    onNavigate: (AppScreen) -> Unit
) {
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "chevron")

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAllReady) SignalGreen.copy(alpha = 0.08f) else ModuleDispatchColor.copy(alpha = 0.08f)
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isAllReady) SignalGreen.copy(alpha = 0.35f) else ModuleDispatchColor.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dispatch_readiness_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header Row (Clickable to expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        color = if (isAllReady) SignalGreen.copy(alpha = 0.2f) else ModuleDispatchColor.copy(alpha = 0.2f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = if (isAllReady) Icons.Default.CheckCircle else Icons.Default.Traffic,
                            contentDescription = null,
                            tint = if (isAllReady) SignalGreen else ModuleDispatchColor,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PŘEDODJEZDOVÁ KONTROLA",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp,
                                color = if (isAllReady) SignalGreen else ModuleDispatchColor
                            )
                        )
                        Text(
                            text = if (isAllReady) "Všechny linky i vlaky připraveny" else "Pozor: Nutno prověřit náležitosti",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (isAllReady) SignalGreen.copy(alpha = 0.15f) else ModuleDispatchColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isAllReady) "OK" else "POZOR",
                            color = if (isAllReady) SignalGreen else ModuleDispatchColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = "Rozbalit",
                        modifier = Modifier
                            .rotate(rotation)
                            .size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(10.dp))

                    if (isNarrowPhone) {
                        // Vertical stacking for narrow phones so text never squishes
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SemaforPill(
                                label = "Drážní úřad & Licence",
                                isOk = isLicenseOk,
                                detail = if (isLicenseOk) "JOB i Licence OK" else "Vyřiďte v Kole 0",
                                icon = Icons.Default.AccountBalance,
                                moduleColor = ModuleOfficeColor,
                                onClick = { onNavigate(AppScreen.STORY_OFFICE) }
                            )
                            SemaforPill(
                                label = "Vozidla na linkách",
                                isOk = isFleetAssignedOk,
                                detail = if (hasActiveRoutes) "$assignedContractsCount/$activeContractsCount linek obsazeno" else "Nemáte aktivní linku",
                                icon = Icons.Default.DirectionsTransit,
                                moduleColor = ModuleDepotColor,
                                onClick = { onNavigate(AppScreen.ROUTES) }
                            )
                            SemaforPill(
                                label = "Strojvedoucí",
                                isOk = isCrewOk,
                                detail = if (isCrewOk) "$driversCount strojvedoucích k dispozici" else "Chybí četa ($driversCount/$requiredDrivers)",
                                icon = Icons.Default.Group,
                                moduleColor = ModulePersonnelColor,
                                onClick = { onNavigate(AppScreen.PERSONNEL) }
                            )
                            SemaforPill(
                                label = "Palivo a elektřina",
                                isOk = isFuelOk,
                                detail = fuelDetail,
                                icon = Icons.Default.LocalGasStation,
                                moduleColor = ModuleFinanceColor,
                                onClick = { onNavigate(AppScreen.FINANCE) }
                            )
                        }
                    } else {
                        // 2x2 grid for standard screens
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SemaforPill(
                                label = "Licence DÚ",
                                isOk = isLicenseOk,
                                detail = if (isLicenseOk) "JOB i Licence OK" else "Vyřiďte v Kole 0",
                                icon = Icons.Default.AccountBalance,
                                moduleColor = ModuleOfficeColor,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(AppScreen.STORY_OFFICE) }
                            )
                            SemaforPill(
                                label = "Vozidla na linkách",
                                isOk = isFleetAssignedOk,
                                detail = if (hasActiveRoutes) "$assignedContractsCount/$activeContractsCount linek" else "Nemáte linku",
                                icon = Icons.Default.DirectionsTransit,
                                moduleColor = ModuleDepotColor,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(AppScreen.ROUTES) }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SemaforPill(
                                label = "Strojvedoucí",
                                isOk = isCrewOk,
                                detail = if (isCrewOk) "$driversCount OK" else "Chybí ($driversCount/$requiredDrivers)",
                                icon = Icons.Default.Group,
                                moduleColor = ModulePersonnelColor,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(AppScreen.PERSONNEL) }
                            )
                            SemaforPill(
                                label = "Palivo & Energie",
                                isOk = isFuelOk,
                                detail = fuelDetail,
                                icon = Icons.Default.LocalGasStation,
                                moduleColor = ModuleFinanceColor,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(AppScreen.FINANCE) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SemaforPill(
    label: String,
    isOk: Boolean,
    detail: String,
    icon: ImageVector,
    moduleColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isOk) SignalGreen.copy(alpha = 0.35f) else SignalAmber.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = moduleColor.copy(alpha = 0.15f),
                shape = CircleShape,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = moduleColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = detail,
                    fontSize = 9.sp,
                    color = if (isOk) SignalGreen else SignalAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (isOk) SignalGreen else SignalAmber,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ExpandableRoutesCard(
    state: GameState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "routesChevron")

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, ModuleRoutesColor.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        color = ModuleRoutesColor.copy(alpha = 0.15f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Default.AltRoute,
                            contentDescription = null,
                            tint = ModuleRoutesColor,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PROVOZOVANÉ LINKY (${state.activeContracts.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = ModuleRoutesColor,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            )
                        )
                        Text(
                            text = if (state.activeContracts.isNotEmpty()) "${state.activeContracts.size} krajských smluv v provozu" else "Zatím žádná vysoutěžená linka",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { onNavigate(AppScreen.ROUTES) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Spravovat", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = "Rozbalit",
                        modifier = Modifier
                            .rotate(rotation)
                            .size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(8.dp))

                    if (state.activeContracts.isEmpty()) {
                        Text(
                            text = "Dokončete Kolo 0 na Drážním úřadě nebo se přihlaste do krajského tendru v sekci Linky.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.activeContracts.forEach { contract ->
                                val route = RouteCatalog.getById(contract.routeId)
                                val assignedTrains = state.ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
                                val totalSeats = assignedTrains.sumOf { it.getCompositionSeats(state.ownedTrains) }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = route.code,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = ModuleRoutesColor
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = route.name,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "${route.distanceKm} km • ${assignedTrains.size} souprav • $totalSeats míst",
                                                fontSize = 9.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            color = if (assignedTrains.isNotEmpty()) SignalGreen.copy(alpha = 0.15f) else SignalRed.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (assignedTrains.isNotEmpty()) "Vypraveno" else "Chybí vlak!",
                                                color = if (assignedTrains.isNotEmpty()) SignalGreen else SignalRed,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableEnergyCard(
    state: GameState,
    requiredDiesel: Double,
    requiredElectricity: Double,
    numberFormat: NumberFormat,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "energyChevron")

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, ModuleFinanceColor.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        color = ModuleFinanceColor.copy(alpha = 0.15f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalGasStation,
                            contentDescription = null,
                            tint = ModuleFinanceColor,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "ZÁSOBY PALIVA A ENERGIE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = ModuleFinanceColor,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            )
                        )
                        Text(
                            text = "${numberFormat.format(state.dieselLiters.toInt())} l nafty • ${String.format(Locale.US, "%.1f", state.electricityMWh)} MWh",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { onNavigate(AppScreen.FINANCE) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Dokoupit", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = "Rozbalit",
                        modifier = Modifier
                            .rotate(rotation)
                            .size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isDieselSufficient = state.dieselLiters + 0.05 >= requiredDiesel
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isDieselSufficient) SignalGreen.copy(alpha = 0.3f) else SignalRed.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Motorová nafta", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (isDieselSufficient) "Dostatek" else "Chybí!",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDieselSufficient) SignalGreen else SignalRed
                                    )
                                }
                                Text("${numberFormat.format(state.dieselLiters.toInt())} l", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ModuleFinanceColor)
                                Text("Spotřeba v kole: ~${numberFormat.format(requiredDiesel.toInt())} l", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        val isElecSufficient = state.electricityMWh + 0.005 >= requiredElectricity
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isElecSufficient) SignalGreen.copy(alpha = 0.3f) else SignalRed.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Trakční proud", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (isElecSufficient) "Dostatek" else "Chybí!",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isElecSufficient) SignalGreen else SignalRed
                                    )
                                }
                                Text(String.format(Locale.US, "%.1f MWh", state.electricityMWh), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ModuleDepotColor)
                                Text("Spotřeba v kole: ~${String.format(Locale.US, "%.1f", requiredElectricity)} MWh", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModulesNavigationSection(
    state: GameState,
    isNarrowPhone: Boolean,
    onNavigate: (AppScreen) -> Unit
) {
    Column {
        Text(
            text = "Správa společnosti (Moduly):",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Row 1: Depo & Linky
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModuleNavCard(
                title = "Vozové depo",
                subtitle = "${state.ownedTrains.size} souprav",
                icon = Icons.Default.DirectionsTransit,
                brandColor = ModuleDepotColor,
                testTag = "nav_card_depot",
                modifier = Modifier.weight(1f),
                isNarrow = isNarrowPhone,
                onClick = { onNavigate(AppScreen.DEPOT) }
            )

            ModuleNavCard(
                title = "Linky a soutěže",
                subtitle = "${state.activeContracts.size} aktivních",
                icon = Icons.Default.AltRoute,
                brandColor = ModuleRoutesColor,
                testTag = "nav_card_routes",
                modifier = Modifier.weight(1f),
                isNarrow = isNarrowPhone,
                onClick = { onNavigate(AppScreen.ROUTES) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Row 2: Personál & Finance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModuleNavCard(
                title = "Personál & čety",
                subtitle = "${state.drivers.size} strojvedoucích",
                icon = Icons.Default.Group,
                brandColor = ModulePersonnelColor,
                testTag = "nav_card_personnel",
                modifier = Modifier.weight(1f),
                isNarrow = isNarrowPhone,
                onClick = { onNavigate(AppScreen.PERSONNEL) }
            )

            ModuleNavCard(
                title = "Finance a palivo",
                subtitle = "Energie & úvěry",
                icon = Icons.Default.LocalGasStation,
                brandColor = ModuleFinanceColor,
                testTag = "nav_card_finance",
                modifier = Modifier.weight(1f),
                isNarrow = isNarrowPhone,
                onClick = { onNavigate(AppScreen.FINANCE) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Row 3: Drážní úřad & Žebříček
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModuleNavCard(
                title = "Drážní úřad",
                subtitle = "JOB a licence",
                icon = Icons.Default.AccountBalance,
                brandColor = ModuleOfficeColor,
                testTag = "nav_card_office",
                modifier = Modifier.weight(1f),
                isNarrow = isNarrowPhone,
                onClick = { onNavigate(AppScreen.STORY_OFFICE) }
            )

            ModuleNavCard(
                title = "Žebříček dopravců",
                subtitle = "Liga ČR & Síň",
                icon = Icons.Default.EmojiEvents,
                brandColor = ModuleLeaderboardColor,
                testTag = "nav_card_leaderboard",
                modifier = Modifier.weight(1f),
                isNarrow = isNarrowPhone,
                onClick = { onNavigate(AppScreen.LEADERBOARD) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Row 4: Úspěchy a trofeje
        ModuleNavCard(
            title = "Úspěchy a trofeje",
            subtitle = "${state.unlockedAchievementIds.size} z ${AchievementCatalog.allAchievements.size} splněno • Hry Play",
            icon = Icons.Default.WorkspacePremium,
            brandColor = ModuleLeaderboardColor,
            testTag = "nav_card_achievements",
            modifier = Modifier.fillMaxWidth(),
            isNarrow = isNarrowPhone,
            onClick = { onNavigate(AppScreen.ACHIEVEMENTS) }
        )
    }
}

@Composable
private fun ModuleNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    brandColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    isNarrow: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = brandColor.copy(alpha = 0.22f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, brandColor.copy(alpha = 0.6f)),
        modifier = modifier
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(if (isNarrow) 10.dp else 12.dp)) {
            Surface(
                color = brandColor.copy(alpha = 0.35f),
                shape = CircleShape,
                modifier = Modifier.size(if (isNarrow) 28.dp else 32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (isNarrow) 15.dp else 18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = if (isNarrow) 11.5.sp else 13.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (isNarrow) 9.5.sp else 10.5.sp,
                    color = SteelGray80
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TutorialLauncherBanner(onOpenTutorial: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenTutorial() }
            .testTag("dashboard_tutorial_banner")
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
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Průvodce hrou & Pravidla železnice",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ilustrovaný návod od založení po vedení v lize",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FilledTonalButton(
                onClick = onOpenTutorial,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Otevřít", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PrivacyPolicyFooterBanner(onOpenPrivacyPolicy: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenPrivacyPolicy() }
            .testTag("dashboard_privacy_policy_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = SignalGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Zásady ochrany soukromí (100% offline, žádná data se nesbírají)",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
