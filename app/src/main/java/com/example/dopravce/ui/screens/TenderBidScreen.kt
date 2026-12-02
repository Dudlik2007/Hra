package com.example.dopravce.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.engine.economy.TenderCostEstimateCalculator
import com.example.dopravce.model.*
import com.example.dopravce.model.route.RouteTender
import com.example.dopravce.model.route.TenderRequirements
import com.example.dopravce.ui.components.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private enum class CatalogPickerMode {
    NONE,
    SELECT_LEAD,
    ATTACH_VEHICLE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenderBidScreen(
    tender: RouteTender,
    route: RailwayRoute,
    state: GameState,
    onBack: () -> Unit,
    onSubmit: (
        tenderId: String,
        compensation: Long,
        ticketPrice: Double,
        proposedSpecIds: List<String>,
        proposedNames: List<String>,
        compensationPerVlKm: Double,
        proposedConsists: List<List<String>>
    ) -> Unit
) {
    BackHandler { onBack() }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("cs", "CZ")) }
    val trainPlan = remember(tender, route) {
        TenderCostEstimateCalculator.calculateTrainPlan(route, tender.requirements)
    }
    val neededSets = trainPlan.neededSetsCount.coerceAtLeast(1)
    val vlkmPerRound = remember(tender, route) {
        (tender.requirements.runsPerRound * route.distanceKm).coerceAtLeast(1)
    }

    // Režim sestavování souprav: buď replikace jedné vzorové soupravy, nebo specifikace každé soupravy zvlášť
    var copySameConsist by remember(tender.id) { mutableStateOf(true) }
    var templateConsistSpecIds by remember(tender.id) {
        mutableStateOf(buildDefaultCatalogConsist(route, tender.requirements))
    }
    var individualConsistsSpecIds by remember(tender.id, neededSets) {
        mutableStateOf(List(neededSets) { templateConsistSpecIds })
    }
    var editingSlotIndex by remember { mutableIntStateOf(0) }
    var pickerMode by remember { mutableStateOf(CatalogPickerMode.NONE) }

    val effectiveConsistsSpecIds = remember(copySameConsist, templateConsistSpecIds, individualConsistsSpecIds, neededSets) {
        if (copySameConsist || neededSets <= 1) {
            List(neededSets) { templateConsistSpecIds }
        } else {
            individualConsistsSpecIds
        }
    }
    val representativeSpecIds = effectiveConsistsSpecIds.firstOrNull() ?: templateConsistSpecIds

    // Výpočet ekonomického odhadu před volbou ruční kompenzace pro doporučenou výchozí hodnotu
    val baselineEstimate = remember(tender, route, effectiveConsistsSpecIds, state.fuelPrices) {
        TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = tender.requirements,
            marketConditions = tender.marketConditions,
            bidCompensationPerRound = 0L,
            fuelPrices = state.fuelPrices,
            proposedVehicleSpecIds = representativeSpecIds,
            proposedConsists = effectiveConsistsSpecIds
        )
    }

    var hasManualCompEdit by remember(tender.id) { mutableStateOf(false) }
    var requestedCompensationPerVlKm by remember(tender.id) {
        mutableDoubleStateOf(baselineEstimate.recommendedCompensationPerVlKm.coerceIn(10.0, 600.0))
    }

    LaunchedEffect(baselineEstimate.recommendedCompensationPerVlKm, hasManualCompEdit) {
        if (!hasManualCompEdit) {
            requestedCompensationPerVlKm = baselineEstimate.recommendedCompensationPerVlKm
                .roundToInt()
                .toDouble()
                .coerceIn(10.0, 600.0)
        }
    }

    val requestedCompensation = remember(requestedCompensationPerVlKm, vlkmPerRound) {
        (requestedCompensationPerVlKm * vlkmPerRound).toLong().coerceAtLeast(1_000L)
    }

    val estimate = remember(tender, route, effectiveConsistsSpecIds, requestedCompensation, state.fuelPrices) {
        TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = tender.requirements,
            marketConditions = tender.marketConditions,
            bidCompensationPerRound = requestedCompensation,
            fuelPrices = state.fuelPrices,
            proposedVehicleSpecIds = representativeSpecIds,
            proposedConsists = effectiveConsistsSpecIds
        )
    }

    val consistSpecsPerSet = remember(effectiveConsistsSpecIds) {
        effectiveConsistsSpecIds.map { setIds -> setIds.map { TrainCatalog.getById(it) } }
    }
    val totalSeatsAllSets = consistSpecsPerSet.sumOf { set -> set.sumOf { it.seats } }
    val requiredTotalSeats = tender.requirements.requiredCapacityPerTrain * neededSets
    val totalWeightAllSetsTons = consistSpecsPerSet.sumOf { set -> set.sumOf { it.weightTons } }
    val avgWeightPerSetTons = if (neededSets > 0) totalWeightAllSetsTons / neededSets else totalWeightAllSetsTons
    val totalVehiclesAllSets = consistSpecsPerSet.sumOf { it.size }
    val driversNeeded = consistSpecsPerSet.size
    val vlakvedouciNeeded = consistSpecsPerSet.count { it.size > 1 }
    val pruvodciNeeded = consistSpecsPerSet.count { it.size >= 6 }

    val hasElectricLeadOnDieselRoute =
        tender.requirements.requiredTraction == TractionType.DIESEL &&
            consistSpecsPerSet.any { set -> set.any { it.canLeadTrain && it.traction == TractionType.ELECTRIC } }
    val isUnderCapacity = totalSeatsAllSets < requiredTotalSeats
    val needsEtcsMissing =
        tender.requirements.requiresEtcs &&
            consistSpecsPerSet.any { set -> set.none { it.hasEtcsDefault || it.canRetrofitEtcs } }
    val canAffordCaution = state.money >= 50_000L
    val canSubmit = canAffordCaution && !hasElectricLeadOnDieselRoute && totalSeatsAllSets > 0

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tender_bid_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Výběrové řízení • ${route.lineDesignation}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = route.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tender_bid_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zpět na seznam soutěží"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${requestedCompensationPerVlKm.roundToInt()} Kč/vlkm",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = "Bilance: ${if (estimate.estimatedOperatingResult >= 0) "+" else ""}${numberFormat.format(estimate.estimatedOperatingResult)} Kč/kolo",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (estimate.estimatedOperatingResult >= 0) SignalGreen else SignalRed
                                )
                            )
                        }

                        Button(
                            onClick = {
                                val groupedNames = formatMultiConsistVehicleNames(consistSpecsPerSet, copySameConsist)
                                onSubmit(
                                    tender.id,
                                    requestedCompensation,
                                    route.ticketPrice,
                                    representativeSpecIds,
                                    groupedNames,
                                    requestedCompensationPerVlKm,
                                    effectiveConsistsSpecIds
                                )
                            },
                            enabled = canSubmit,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModuleRoutesColor,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .testTag("submit_tender_bid_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gavel,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (!canAffordCaution) "Chybí kauce 50 tis." else "Podat nabídku (50 000 Kč)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. PŘEHLED LINKY A ZADÁVACÍCH PODMÍNEK
                item(key = "tender_overview") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = tender.authorityName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = SignalAmber.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Uzávěrka: Kolo ${tender.roundDeadline} • Smlouva ${tender.requirements.contractRounds} kol",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SignalAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OverviewMetricTile(
                                    label = "Požadavek souprav",
                                    value = "${trainPlan.neededSetsCount} souprav",
                                    sub = "${tender.requirements.dailyTrainPairs} párů/den",
                                    modifier = Modifier.weight(1f)
                                )
                                OverviewMetricTile(
                                    label = "Délka a výkon",
                                    value = "${route.distanceKm} km",
                                    sub = "${numberFormat.format(vlkmPerRound)} vlkm/kolo",
                                    modifier = Modifier.weight(1f)
                                )
                                OverviewMetricTile(
                                    label = if (neededSets > 1) "Min. kapacita (celkem)" else "Min. kapacita",
                                    value = if (neededSets > 1) "$requiredTotalSeats míst" else "${tender.requirements.requiredCapacityPerTrain} míst",
                                    sub = if (neededSets > 1) {
                                        "${tender.requirements.requiredCapacityPerTrain}/vlak • ${tender.marketConditions.minOccupancyPercent}–${tender.marketConditions.maxOccupancyPercent} %"
                                    } else {
                                        "${tender.marketConditions.minOccupancyPercent}–${tender.marketConditions.maxOccupancyPercent} % obsaz."
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RequirementBadge(
                                    text = tender.requirements.requiredTraction.displayName,
                                    highlighted = false
                                )
                                if (tender.requirements.requiresEtcs) {
                                    RequirementBadge(text = "Povinné ETCS L2", highlighted = true)
                                }
                                if (tender.requirements.requiresLowFloor) {
                                    RequirementBadge(text = "Nízkopodlažní", highlighted = false)
                                }
                            }
                        }
                    }
                }

                // 2. KONFIGURÁTOR SOUPRAV Z KATALOGU (KOPIE NEBO KAŽDÁ ZVLÁŠŤ)
                item(key = "catalog_consist_builder") {
                    DispatchConsoleCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tender_consist_builder_card")
                    ) {
                        Text(
                            text = if (neededSets > 1) {
                                "NÁVRH SOUPRAV Z KATALOGU ($neededSets SOUPRAV)"
                            } else {
                                "NÁVRH SOUPRAVY Z KATALOGU"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = DispatchTeal,
                                letterSpacing = 0.8.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                neededSets <= 1 -> "Naklikejte soupravu pro obsluhu linky:"
                                copySameConsist -> "Jedna vzorová souprava bude nasazena na všech $neededSets oběhů:"
                                else -> "Naklikejte složení pro každou ze $neededSets požadovaných souprav zvlášť:"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DispatchSubtext
                        )

                        if (neededSets > 1) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = DispatchConsoleSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DispatchBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            if (!copySameConsist) {
                                                templateConsistSpecIds = individualConsistsSpecIds.firstOrNull() ?: templateConsistSpecIds
                                                copySameConsist = true
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (copySameConsist) DispatchTeal.copy(alpha = 0.22f) else Color.Transparent,
                                        border = if (copySameConsist) BorderStroke(1.dp, DispatchTeal) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("mode_copy_same_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = null,
                                                tint = if (copySameConsist) DispatchTeal else DispatchSubtext,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Kopírovat stejnou",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (copySameConsist) DispatchTextLight else DispatchSubtext,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            if (copySameConsist) {
                                                individualConsistsSpecIds = List(neededSets) { templateConsistSpecIds }
                                                copySameConsist = false
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (!copySameConsist) DispatchTeal.copy(alpha = 0.22f) else Color.Transparent,
                                        border = if (!copySameConsist) BorderStroke(1.dp, DispatchTeal) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("mode_individual_sets_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = null,
                                                tint = if (!copySameConsist) DispatchTeal else DispatchSubtext,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Každá zvlášť ($neededSets)",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (!copySameConsist) DispatchTextLight else DispatchSubtext,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (copySameConsist || neededSets <= 1) {
                            val setSpecs = consistSpecsPerSet.first()
                            val setSeats = setSpecs.sumOf { it.seats }
                            val setCars = setSpecs.size

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (neededSets > 1) {
                                        "SCHÉMA VZOROVÉ SOUPRAVY ($setCars v. • $setSeats m. × $neededSets = $totalSeatsAllSets míst):"
                                    } else {
                                        "SCHÉMA ŘAZENÍ SOUPRAVY ($setCars VOZIDEL • $setSeats MÍST):"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = DispatchTeal,
                                        letterSpacing = 0.7.sp
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        editingSlotIndex = 0
                                        pickerMode = CatalogPickerMode.SELECT_LEAD
                                    },
                                    border = BorderStroke(1.dp, DispatchTeal),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DispatchTeal),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("change_lead_vehicle_btn")
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Hnací vozidlo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            ConsistTrackStrip(
                                setSpecs = setSpecs,
                                attachButtonTag = "tender_attach_car_btn",
                                onSelectLead = {
                                    editingSlotIndex = 0
                                    pickerMode = CatalogPickerMode.SELECT_LEAD
                                },
                                onRemoveAttachedAt = { removeIdx ->
                                    templateConsistSpecIds = templateConsistSpecIds.filterIndexed { i, _ -> i != removeIdx }
                                },
                                onAttachCar = {
                                    editingSlotIndex = 0
                                    pickerMode = CatalogPickerMode.ATTACH_VEHICLE
                                }
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                consistSpecsPerSet.forEachIndexed { slotIdx, setSpecs ->
                                    val setSeats = setSpecs.sumOf { it.seats }
                                    val setWeight = setSpecs.sumOf { it.weightTons }.toInt()
                                    Surface(
                                        color = DispatchConsoleSurface.copy(alpha = 0.75f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, DispatchBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tender_consist_slot_$slotIdx")
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "SOUPRAVA ${slotIdx + 1} z $neededSets",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.5.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Bold,
                                                            color = DispatchTeal
                                                        )
                                                    )
                                                    Text(
                                                        text = "${setSpecs.size} voz. • $setSeats míst • $setWeight t",
                                                        fontSize = 10.5.sp,
                                                        color = DispatchSubtext
                                                    )
                                                }

                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (slotIdx > 0) {
                                                        IconButton(
                                                            onClick = {
                                                                val firstSlot = individualConsistsSpecIds.firstOrNull() ?: return@IconButton
                                                                individualConsistsSpecIds = individualConsistsSpecIds.mapIndexed { i, curr ->
                                                                    if (i == slotIdx) firstSlot else curr
                                                                }
                                                            },
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .testTag("copy_slot_0_to_$slotIdx")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.ContentCopy,
                                                                contentDescription = "Zkopírovat složení ze soupravy 1",
                                                                tint = DispatchSubtext,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            editingSlotIndex = slotIdx
                                                            pickerMode = CatalogPickerMode.SELECT_LEAD
                                                        },
                                                        border = BorderStroke(1.dp, DispatchTeal),
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DispatchTeal),
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("change_lead_vehicle_btn_$slotIdx")
                                                    ) {
                                                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Hnací", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            ConsistTrackStrip(
                                                setSpecs = setSpecs,
                                                attachButtonTag = "tender_attach_car_btn_$slotIdx",
                                                onSelectLead = {
                                                    editingSlotIndex = slotIdx
                                                    pickerMode = CatalogPickerMode.SELECT_LEAD
                                                },
                                                onRemoveAttachedAt = { removeIdx ->
                                                    individualConsistsSpecIds = individualConsistsSpecIds.mapIndexed { idx, curr ->
                                                        if (idx == slotIdx) curr.filterIndexed { i, _ -> i != removeIdx } else curr
                                                    }
                                                },
                                                onAttachCar = {
                                                    editingSlotIndex = slotIdx
                                                    pickerMode = CatalogPickerMode.ATTACH_VEHICLE
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Souhrnná telemetrie všech sestavených souprav
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ConsistMetricPill(
                                label = if (neededSets > 1) "KAPACITA CELKEM" else "MÍSTA / VLAK",
                                value = if (neededSets > 1) "$totalSeatsAllSets / $requiredTotalSeats" else "$totalSeatsAllSets míst",
                                valueColor = if (isUnderCapacity) DispatchAmber else DispatchGreen,
                                modifier = Modifier.weight(1f)
                            )
                            ConsistMetricPill(
                                label = if (neededSets > 1) "PRŮM. HMOT." else "HMOTNOST",
                                value = "${avgWeightPerSetTons.toInt()} t",
                                modifier = Modifier.weight(1f)
                            )
                            ConsistMetricPill(
                                label = "SOUPRAVY",
                                value = "${neededSets}× ($totalVehiclesAllSets v.)",
                                modifier = Modifier.weight(1f)
                            )
                            ConsistMetricPill(
                                label = "ČETA CELKEM",
                                value = "${driversNeeded}str/${vlakvedouciNeeded}vv/${pruvodciNeeded}pr",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (hasElectricLeadOnDieselRoute) {
                            Spacer(modifier = Modifier.height(8.dp))
                            ConsistWarningBanner(
                                text = "Na neelektrifikovanou trať nelze nasadit elektrickou lokomotivu/jednotku. Zvolte motorové hnací vozidlo.",
                                color = DispatchRed
                            )
                        } else if (isUnderCapacity) {
                            Spacer(modifier = Modifier.height(8.dp))
                            ConsistWarningBanner(
                                text = if (neededSets > 1) {
                                    "Součet kapacity všech $neededSets souprav ($totalSeatsAllSets míst) je pod požadavkem (${requiredTotalSeats} míst = ${tender.requirements.requiredCapacityPerTrain} × $neededSets) – nižší technické skóre v tendru."
                                } else {
                                    "Kapacita soupravy ($totalSeatsAllSets míst) je pod požadavkem (${tender.requirements.requiredCapacityPerTrain} míst) – nižší technické skóre v tendru."
                                },
                                color = DispatchAmber
                            )
                        }
                        if (needsEtcsMissing) {
                            Spacer(modifier = Modifier.height(6.dp))
                            ConsistWarningBanner(
                                text = "Objednatel požaduje ETCS L2, některé z vybraných hnacích vozidel ho nelze dovybavit.",
                                color = DispatchAmber
                            )
                        }
                    }
                }

                // 3. PŘEPRAVNÍ VÝKON (OSKM) & TRŽBY Z JÍZDNÍCH DOKLADŮ (BEZ CENY JÍZDENKY)
                item(key = "oskm_revenue_card") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Přepravní výkon (oskm) a tržby",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Surface(
                                    color = SignalGreen.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = String.format(Locale("cs", "CZ"), "%.2f Kč / oskm", estimate.yieldPerOskm),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SignalGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Tržby vycházejí ze zkrácené kapacity naklikané soupravy dle předpokládané obsazenosti tratě, přepočtené přes osobokilometry (oskm). Reálná obsazenost v kolech může kolísat nad i mírně pod odhad.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                            EconomicRow(
                                label = if (neededSets > 1) "Součet kapacity ($neededSets souprav):" else "Maximální kapacita soupravy:",
                                value = if (neededSets > 1) {
                                    "${estimate.totalFleetSeats} míst (prům. ${estimate.plannedTrainSeats} m./spoj)"
                                } else {
                                    "${estimate.plannedTrainSeats} míst"
                                }
                            )
                            EconomicRow(
                                label = "Předpokládaná obsazenost tratě:",
                                value = "${estimate.avgOccupancyPercent.roundToInt()} % (${(estimate.plannedTrainSeats * estimate.avgOccupancyPercent / 100.0).roundToInt()} cest./spoj)"
                            )
                            EconomicRow(
                                label = "Roční počet cestujících (12 kol):",
                                value = "${numberFormat.format(estimate.annualPassengers)} cestujících"
                            )
                            EconomicRow(
                                label = "Přepravní výkon za rok (× ${route.distanceKm} km):",
                                value = "${numberFormat.format(estimate.annualOskm)} oskm"
                            )
                            EconomicRow(
                                label = "Přepravní výkon za 1 kolo (30 dní):",
                                value = "${numberFormat.format(estimate.monthlyOskm)} oskm"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            EconomicRow(
                                label = "Roční tržby z jízdních dokladů:",
                                value = "+${numberFormat.format(estimate.annualFareRevenue)} Kč / rok",
                                valueColor = SignalGreen,
                                bold = true
                            )
                            EconomicRow(
                                label = "Tržby z jízdních dokladů za 1 kolo:",
                                value = "+${numberFormat.format(estimate.ticketRevenue)} Kč / kolo",
                                valueColor = SignalGreen,
                                bold = true
                            )
                        }
                    }
                }

                // 4. NABÍDKOVÁ KOMPENZACE (KČ/VLKM) A BILANCE KOLA
                item(key = "compensation_and_balance") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nabídková kompenzace (Kč/vlkm)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                AssistChip(
                                    onClick = {
                                        hasManualCompEdit = false
                                        requestedCompensationPerVlKm = estimate.recommendedCompensationPerVlKm
                                            .roundToInt()
                                            .toDouble()
                                            .coerceIn(10.0, 600.0)
                                    },
                                    label = {
                                        Text(
                                            text = "Doporučeno: ${estimate.recommendedCompensationPerVlKm.roundToInt()} Kč/vlkm",
                                            fontSize = 11.sp
                                        )
                                    },
                                    modifier = Modifier.testTag("reset_recommended_comp_chip")
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${requestedCompensationPerVlKm.roundToInt()} Kč / vlkm",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "= ${numberFormat.format(requestedCompensation)} Kč / kolo",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CompStepButton(
                                    label = "-25",
                                    onClick = {
                                        hasManualCompEdit = true
                                        requestedCompensationPerVlKm = (requestedCompensationPerVlKm - 25.0).coerceAtLeast(5.0)
                                    },
                                    modifier = Modifier.weight(1f),
                                    tag = "comp_minus_25"
                                )
                                CompStepButton(
                                    label = "-5",
                                    onClick = {
                                        hasManualCompEdit = true
                                        requestedCompensationPerVlKm = (requestedCompensationPerVlKm - 5.0).coerceAtLeast(5.0)
                                    },
                                    modifier = Modifier.weight(1f),
                                    tag = "comp_minus_5"
                                )
                                CompStepButton(
                                    label = "-1",
                                    onClick = {
                                        hasManualCompEdit = true
                                        requestedCompensationPerVlKm = (requestedCompensationPerVlKm - 1.0).coerceAtLeast(5.0)
                                    },
                                    modifier = Modifier.weight(1f),
                                    tag = "comp_minus_1"
                                )
                                CompStepButton(
                                    label = "+1",
                                    onClick = {
                                        hasManualCompEdit = true
                                        requestedCompensationPerVlKm = (requestedCompensationPerVlKm + 1.0).coerceAtMost(800.0)
                                    },
                                    modifier = Modifier.weight(1f),
                                    tag = "comp_plus_1"
                                )
                                CompStepButton(
                                    label = "+5",
                                    onClick = {
                                        hasManualCompEdit = true
                                        requestedCompensationPerVlKm = (requestedCompensationPerVlKm + 5.0).coerceAtMost(800.0)
                                    },
                                    modifier = Modifier.weight(1f),
                                    tag = "comp_plus_5"
                                )
                                CompStepButton(
                                    label = "+25",
                                    onClick = {
                                        hasManualCompEdit = true
                                        requestedCompensationPerVlKm = (requestedCompensationPerVlKm + 25.0).coerceAtMost(800.0)
                                    },
                                    modifier = Modifier.weight(1f),
                                    tag = "comp_plus_25"
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Předpokládaná bilance 1 kola (30 dní)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            EconomicRow(
                                label = "Tržby z jízdních dokladů (oskm):",
                                value = "+${numberFormat.format(estimate.ticketRevenue)} Kč",
                                valueColor = SignalGreen,
                                bold = true
                            )
                            EconomicRow(
                                label = "Nabídková kompenzace objednatele:",
                                value = "+${numberFormat.format(estimate.compensationRevenue)} Kč",
                                valueColor = SignalGreen,
                                bold = true
                            )
                            EconomicRow(
                                label = "Poplatek SŽ (dle reálné hmotnosti):",
                                value = "-${numberFormat.format(estimate.trackInfrastructureCost)} Kč",
                                valueColor = SignalRed
                            )
                            EconomicRow(
                                label = "Trakční energie / nafta:",
                                value = "-${numberFormat.format(estimate.fuelOrElectricityCost)} Kč",
                                valueColor = SignalRed
                            )
                            EconomicRow(
                                label = "Personál ($driversNeeded str. / $vlakvedouciNeeded vv. / $pruvodciNeeded pr.) a údržba:",
                                value = "-${numberFormat.format(estimate.personnelCost + estimate.maintenanceCost)} Kč",
                                valueColor = SignalRed
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            EconomicRow(
                                label = "Odhadovaný zisk / ztráta za kolo:",
                                value = "${if (estimate.estimatedOperatingResult >= 0) "+" else ""}${numberFormat.format(estimate.estimatedOperatingResult)} Kč",
                                valueColor = if (estimate.estimatedOperatingResult >= 0) SignalGreen else SignalRed,
                                bold = true
                            )
                        }
                    }
                }

                item(key = "tender_bottom_spacer") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    // Výběr hnacího vozidla nebo připojení vozu z katalogu pro aktivní slot soupravy
    if (pickerMode != CatalogPickerMode.NONE) {
        val isSelectingLead = pickerMode == CatalogPickerMode.SELECT_LEAD
        val safeSlotIndex = if (copySameConsist || neededSets <= 1) 0 else editingSlotIndex.coerceIn(0, neededSets - 1)
        val activeSlotSpecIds = if (copySameConsist || neededSets <= 1) {
            templateConsistSpecIds
        } else {
            individualConsistsSpecIds.getOrElse(safeSlotIndex) { templateConsistSpecIds }
        }
        val activeSlotSpecs = activeSlotSpecIds.map { TrainCatalog.getById(it) }
        val activeLeadSpec = activeSlotSpecs.firstOrNull() ?: TrainCatalog.SPEC_810
        val activeAttachedSpecs = if (activeSlotSpecs.size > 1) activeSlotSpecs.drop(1) else emptyList()

        val options = remember(pickerMode, activeLeadSpec, route) {
            if (isSelectingLead) {
                TrainCatalog.allSpecs.filter { it.canLeadTrain }
            } else {
                TrainCatalog.allSpecs.filter { spec ->
                    spec.isPassengerCar || (spec.kind == VehicleKind.UNIT && spec.traction == activeLeadSpec.traction)
                }
            }
        }

        AlertDialog(
            onDismissRequest = { pickerMode = CatalogPickerMode.NONE },
            title = {
                val slotSuffix = if (!copySameConsist && neededSets > 1) " (Souprava ${safeSlotIndex + 1})" else ""
                Text(
                    text = (if (isSelectingLead) "Vybrat hnací vozidlo z katalogu" else "Připojit vůz / jednotku k soupravě") + slotSuffix,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(options.size, key = { options[it].id }) { idx ->
                        val spec = options[idx]
                        val incompatibleElectric = isSelectingLead &&
                            tender.requirements.requiredTraction == TractionType.DIESEL &&
                            spec.traction == TractionType.ELECTRIC

                        Surface(
                            onClick = {
                                val updatedSlotIds = if (isSelectingLead) {
                                    val keptAttached = activeAttachedSpecs.filter {
                                        it.isPassengerCar || (spec.kind == VehicleKind.UNIT && it.traction == spec.traction)
                                    }.map { it.id }
                                    listOf(spec.id) + keptAttached
                                } else if (activeSlotSpecIds.size < 8) {
                                    activeSlotSpecIds + spec.id
                                } else {
                                    activeSlotSpecIds
                                }

                                if (copySameConsist || neededSets <= 1) {
                                    templateConsistSpecIds = updatedSlotIds
                                } else {
                                    individualConsistsSpecIds = individualConsistsSpecIds.mapIndexed { i, curr ->
                                        if (i == safeSlotIndex) updatedSlotIds else curr
                                    }
                                }
                                pickerMode = CatalogPickerMode.NONE
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (incompatibleElectric) {
                                SignalRed.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (incompatibleElectric) SignalRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catalog_pick_${spec.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${spec.modelName} • ${spec.nickname}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${spec.traction.displayName} • ${spec.seats} míst • ${spec.weightTons.toInt()} t${if (spec.hasEtcsDefault) " • ETCS" else ""}${if (spec.isLowFloor) " • NP" else ""}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (incompatibleElectric) {
                                        Text(
                                            text = "Elektrická trakce nevhodná pro dieselovou trať",
                                            fontSize = 10.sp,
                                            color = SignalRed,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (isSelectingLead) Icons.Default.CheckCircleOutline else Icons.Default.AddCircleOutline,
                                    contentDescription = null,
                                    tint = if (incompatibleElectric) SignalRed else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickerMode = CatalogPickerMode.NONE }) {
                    Text("Zavřít")
                }
            }
        )
    }
}

@Composable
private fun OverviewMetricTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Text(text = sub, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun RequirementBadge(text: String, highlighted: Boolean) {
    Surface(
        color = if (highlighted) SignalAmber.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.dp,
            if (highlighted) SignalAmber.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) SignalAmber else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CatalogCoupler() {
    Box(
        modifier = Modifier
            .width(12.dp)
            .height(3.dp)
            .background(DispatchTeal.copy(alpha = 0.7f))
    )
}

@Composable
private fun CatalogConsistBlock(
    title: String,
    subtitle: String,
    isLead: Boolean,
    onClick: (() -> Unit)?,
    onRemove: (() -> Unit)?
) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        color = if (isLead) DispatchNavy else DispatchDarkNavy,
        border = BorderStroke(1.dp, if (isLead) DispatchTeal else DispatchBorder),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isLead) Icons.Default.Train else Icons.Default.DirectionsTransit,
                contentDescription = null,
                tint = if (isLead) DispatchTeal else DispatchSubtext,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = DispatchTextLight,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = DispatchSubtext,
                        fontSize = 9.5.sp
                    ),
                    maxLines = 1
                )
            }
            if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Odebrat vůz ze soupravy",
                        tint = DispatchRed,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsistMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = DispatchTextLight
) {
    Surface(
        color = DispatchConsoleSurface,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = DispatchSubtext
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = valueColor
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ConsistWarningBanner(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Text(text = text, fontSize = 11.sp, color = color, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun EconomicRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun CompStepButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text = label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Sestaví rozumnou výchozí katalogovou soupravu splňující trakci, ETCS, nízkopodlažnost i požadovanou kapacitu.
 */
fun buildDefaultCatalogConsist(
    route: RailwayRoute,
    requirements: TenderRequirements
): List<String> {
    val result = mutableListOf<String>()
    val lead = when {
        requirements.requiredTraction == TractionType.DIESEL -> {
            when {
                requirements.requiredCapacityPerTrain > 220 -> TrainCatalog.SPEC_754
                requirements.requiresLowFloor && requirements.requiredCapacityPerTrain <= 84 -> TrainCatalog.SPEC_814_2
                requirements.requiresLowFloor || route.category == RouteCategory.SUBURBAN -> TrainCatalog.SPEC_844
                else -> TrainCatalog.SPEC_754
            }
        }
        requirements.requiresEtcs -> {
            when (route.category) {
                RouteCategory.SUBURBAN -> TrainCatalog.SPEC_640P
                else -> TrainCatalog.SPEC_383
            }
        }
        route.category == RouteCategory.SUBURBAN && requirements.requiredCapacityPerTrain >= 250 -> TrainCatalog.SPEC_471
        route.category == RouteCategory.SUBURBAN -> TrainCatalog.SPEC_640P
        route.category == RouteCategory.EXPRESS -> TrainCatalog.SPEC_383
        else -> TrainCatalog.SPEC_362
    }
    result.add(lead.id)

    var totalSeats = lead.seats
    while (totalSeats < requirements.requiredCapacityPerTrain && result.size < 8) {
        val nextCar = when {
            lead.kind == VehicleKind.LOCOMOTIVE -> when {
                requirements.requiresLowFloor -> TrainCatalog.SPEC_BDMTEEO294
                route.category == RouteCategory.EXPRESS -> TrainCatalog.SPEC_BMZ
                else -> TrainCatalog.SPEC_BDMTEE
            }
            lead.id == TrainCatalog.SPEC_810.id -> TrainCatalog.SPEC_BTAX
            lead.id == TrainCatalog.SPEC_814_2.id -> TrainCatalog.SPEC_814_2
            else -> lead
        }
        result.add(nextCar.id)
        totalSeats += nextCar.seats
    }
    return result
}

private fun formatGroupedVehicleNames(specs: List<TrainSpecification>): List<String> {
    if (specs.isEmpty()) return emptyList()
    val counts = LinkedHashMap<String, Int>()
    specs.forEach { spec ->
        counts[spec.modelName] = (counts[spec.modelName] ?: 0) + 1
    }
    return counts.map { (model, count) -> "${count}× $model" }
}

private fun formatMultiConsistVehicleNames(
    consists: List<List<TrainSpecification>>,
    isCopiedSame: Boolean
): List<String> {
    if (consists.isEmpty()) return emptyList()
    if (consists.size == 1) return formatGroupedVehicleNames(consists.first())
    val allIdentical = isCopiedSame || consists.all { set -> set.map { it.id } == consists.first().map { it.id } }
    if (allIdentical) {
        return listOf("${consists.size}× (${formatGroupedVehicleNames(consists.first()).joinToString(" + ")})")
    }
    return consists.mapIndexed { idx, set ->
        "S${idx + 1}: ${formatGroupedVehicleNames(set).joinToString(" + ")}"
    }
}

@Composable
private fun ConsistTrackStrip(
    setSpecs: List<TrainSpecification>,
    attachButtonTag: String,
    onSelectLead: () -> Unit,
    onRemoveAttachedAt: (Int) -> Unit,
    onAttachCar: () -> Unit
) {
    val leadSpec = setSpecs.firstOrNull() ?: TrainCatalog.SPEC_810
    val attachedSpecs = if (setSpecs.size > 1) setSpecs.drop(1) else emptyList()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DispatchConsoleSurface)
            .horizontalScroll(rememberScrollState())
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CatalogConsistBlock(
            title = leadSpec.modelName,
            subtitle = "${leadSpec.seats} míst • ${leadSpec.traction.name.take(4)}",
            isLead = true,
            onClick = onSelectLead,
            onRemove = null
        )

        attachedSpecs.forEachIndexed { index, carSpec ->
            CatalogCoupler()
            CatalogConsistBlock(
                title = carSpec.modelName,
                subtitle = "${carSpec.seats} míst • ${carSpec.weightTons.toInt()} t",
                isLead = false,
                onClick = null,
                onRemove = { onRemoveAttachedAt(index + 1) }
            )
        }

        if (setSpecs.size < 8) {
            CatalogCoupler()
            Surface(
                onClick = onAttachCar,
                color = DispatchDarkNavy,
                border = BorderStroke(1.dp, DispatchTeal.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(attachButtonTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.AddLink, contentDescription = "Připojit vůz", tint = DispatchTeal, modifier = Modifier.size(18.dp))
                    Text("+ Připojit vůz", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = DispatchTeal)
                }
            }
        }
    }
}
