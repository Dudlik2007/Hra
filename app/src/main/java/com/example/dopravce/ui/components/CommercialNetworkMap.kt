package com.example.dopravce.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.engine.economy.CommercialEconomyEngine
import com.example.dopravce.model.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class NodeSelectionMode {
    ENDPOINTS,
    ADD_VIA
}

@Composable
fun CommercialNetworkPlanner(
    state: GameState,
    onLaunchCommercialRoute: (
        path: CommercialRoutePath,
        customName: String?,
        dailyPairs: Int,
        ticketPrice: Double
    ) -> Unit,
    onManageRouteTrains: (RailwayRoute) -> Unit,
    onEditCommercialRoute: (ActiveContract, RailwayRoute) -> Unit
) {
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("cs", "CZ")) }
    val colors = LocalDispatchColors.current

    var startNodeId by remember { mutableStateOf<String?>("praha_hl") }
    var endNodeId by remember { mutableStateOf<String?>("brno") }
    var viaNodeIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectionMode by remember { mutableStateOf(NodeSelectionMode.ENDPOINTS) }

    var customName by remember { mutableStateOf("") }
    var dailyPairs by remember { mutableIntStateOf(4) }
    var pricePercent by remember { mutableIntStateOf(100) }
    var showStationPickerFor by remember { mutableStateOf<String?>(null) } // "start" | "end" | "via" | null

    val computedPath = remember(startNodeId, endNodeId, viaNodeIds) {
        val s = startNodeId
        val e = endNodeId
        if (s != null && e != null && s != e) {
            CzechCommercialNetwork.findRoutePath(s, e, viaNodeIds)
        } else null
    }

    // Reset default custom name suggestion only when user clears it or changes route endpoints
    LaunchedEffect(startNodeId, endNodeId) {
        val s = startNodeId?.let { CzechCommercialNetwork.getNode(it) }
        val e = endNodeId?.let { CzechCommercialNetwork.getNode(it) }
        if (s != null && e != null && s.id != e.id) {
            customName = "${s.shortLabel} – ${e.shortLabel}"
        } else {
            customName = ""
        }
    }

    val ticketPrice = remember(computedPath, pricePercent) {
        val ref = computedPath?.referenceTicketPrice ?: 120.0
        CommercialEconomyEngine.computePriceFromPercent(ref, pricePercent)
    }

    val estimate = remember(computedPath, dailyPairs, ticketPrice, state.reputation, state.passengerSatisfaction, state.fuelPrices, state.activeServices) {
        computedPath?.let {
            CommercialEconomyEngine.estimateCommercialPlan(
                path = it,
                dailyPairs = dailyPairs,
                ticketPrice = ticketPrice,
                state = state
            )
        }
    }

    val activeCommercialContracts = remember(state.activeContracts) {
        state.activeContracts.filter { it.isCommercial }
    }

    val isRoundZeroLocked = state.currentRound < 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("commercial_network_planner"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Úvodní informační karta (používá sémantické barvy tématu)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, colors.info.copy(alpha = 0.35f)),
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null,
                            tint = colors.info,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Komerční síť ČR (na vlastní riziko)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Surface(
                        color = colors.positive.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, colors.positive.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "KOMERČNÍ",
                            color = colors.positive,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Klikněte na stanice na mapě a naplánujte vlastní trasu bez výběrového řízení a bez krajské dotace. Příjem tvoří výhradně tržby z jízdného, linku můžete kdykoli zdarma ukončit.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp
                    )
                )
            }
        }

        // Mapa dopravních bodů ČR
        CzechRailSchematicMapCard(
            startNodeId = startNodeId,
            endNodeId = endNodeId,
            viaNodeIds = viaNodeIds,
            plannedPath = computedPath,
            activeCommercialContracts = activeCommercialContracts,
            selectionMode = selectionMode,
            onToggleSelectionMode = { mode -> selectionMode = mode },
            onNodeTapped = { tappedId ->
                when (selectionMode) {
                    NodeSelectionMode.ADD_VIA -> {
                        if (tappedId != startNodeId && tappedId != endNodeId) {
                            viaNodeIds = if (viaNodeIds.contains(tappedId)) {
                                viaNodeIds.filter { it != tappedId }
                            } else {
                                viaNodeIds + tappedId
                            }
                        }
                    }
                    NodeSelectionMode.ENDPOINTS -> {
                        when {
                            startNodeId == null -> {
                                startNodeId = tappedId
                                viaNodeIds = emptyList()
                            }
                            startNodeId == tappedId -> {
                                startNodeId = null
                                viaNodeIds = emptyList()
                            }
                            endNodeId == null -> {
                                endNodeId = tappedId
                            }
                            endNodeId == tappedId -> {
                                endNodeId = null
                                viaNodeIds = emptyList()
                            }
                            else -> {
                                startNodeId = endNodeId
                                endNodeId = tappedId
                                viaNodeIds = emptyList()
                            }
                        }
                    }
                }
            },
            onOpenStationSearch = { showStationPickerFor = if (startNodeId == null) "start" else "end" },
            onResetSelection = {
                startNodeId = null
                endNodeId = null
                viaNodeIds = emptyList()
                selectionMode = NodeSelectionMode.ENDPOINTS
            }
        )

        // Ovládací lišta vybraných bodů (Start -> Průjezdní -> Cíl)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "TRASA KOMERČNÍ LINKY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val startNode = startNodeId?.let { CzechCommercialNetwork.getNode(it) }
                    val endNode = endNodeId?.let { CzechCommercialNetwork.getNode(it) }

                    OutlinedButton(
                        onClick = { showStationPickerFor = "start" },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pick_start_node_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Výchozí stanice", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = startNode?.name ?: "Vybrat stanici...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val tmp = startNodeId
                            startNodeId = endNodeId
                            endNodeId = tmp
                            viaNodeIds = viaNodeIds.reversed()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("swap_commercial_endpoints_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Prohodit směr",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = { showStationPickerFor = "end" },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pick_end_node_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Cílová stanice", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = endNode?.name ?: "Vybrat stanici...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Průjezdní body
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val viaNames = viaNodeIds.mapNotNull { CzechCommercialNetwork.getNode(it)?.shortLabel }
                    Text(
                        text = if (viaNames.isEmpty()) {
                            "Nejkratší cesta po síti (lze přidat průjezdní bod)"
                        } else {
                            "Přes: ${viaNames.joinToString(" → ")}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showStationPickerFor = "via" },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_via_node_button")
                    ) {
                        Icon(Icons.Default.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Průjezdní bod", fontSize = 11.5.sp)
                    }
                }

                if (viaNodeIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        viaNodeIds.forEach { vid ->
                            val node = CzechCommercialNetwork.getNode(vid) ?: return@forEach
                            InputChip(
                                selected = true,
                                onClick = { viaNodeIds = viaNodeIds.filter { it != vid } },
                                label = { Text(node.shortLabel, fontSize = 11.sp) },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Odebrat průjezdní bod", modifier = Modifier.size(14.dp))
                                }
                            )
                        }
                    }
                }

                if (computedPath == null || estimate == null) {
                    Surface(
                        color = colors.warningSubtle,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Vyberte na mapě nebo ze seznamu výchozí a cílovou stanici pro výpočet trasy a ekonomiky linky.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Shrnutí nalezené trasy
                    Text(
                        text = computedPath.nodes.joinToString(" → ") { it.shortLabel },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricMiniChip(
                            label = "Vzdálenost",
                            value = "${computedPath.totalDistanceKm} km",
                            modifier = Modifier.weight(1f)
                        )
                        MetricMiniChip(
                            label = "Trakce",
                            value = computedPath.traction.displayName,
                            modifier = Modifier.weight(1f)
                        )
                        MetricMiniChip(
                            label = "Kategorie",
                            value = computedPath.suggestedCategory.code,
                            modifier = Modifier.weight(0.75f)
                        )
                    }

                    if (computedPath.requiresEtcs) {
                        Surface(
                            color = SignalAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Trasa vede přes koridory s ETCS – souprava i strojvedoucí musí mít aktivní ETCS.",
                                    fontSize = 11.sp,
                                    color = SignalAmber,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Název linky
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Název komerční linky") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("commercial_route_name_input")
                    )

                    // Frekvence spojů
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Frekvence spojů za den",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "$dailyPairs párů/den (${dailyPairs * 2} spojů • ${numberFormat.format(computedPath.totalDistanceKm * dailyPairs * 2 * 30)} vlkm/kolo)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        Slider(
                            value = dailyPairs.toFloat(),
                            onValueChange = { dailyPairs = it.roundToInt().coerceIn(1, 10) },
                            valueRange = 1f..10f,
                            steps = 8,
                            modifier = Modifier.testTag("commercial_pairs_slider")
                        )
                    }

                    // Cena jízdenky: 0 % až 180 %
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cena jízdenky (0–180 %)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "${numberFormat.format(estimate.chosenTicketPrice.roundToInt())} Kč (${estimate.priceRatioPercent} % trhu)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (estimate.priceRatioPercent == 0) SignalAmber else colors.positive
                                )
                            )
                        }
                        Slider(
                            value = pricePercent.toFloat(),
                            onValueChange = {
                                pricePercent = it.roundToInt().coerceIn(
                                    CommercialEconomyEngine.MIN_PRICE_PERCENT,
                                    CommercialEconomyEngine.MAX_PRICE_PERCENT
                                )
                            },
                            valueRange = CommercialEconomyEngine.MIN_PRICE_PERCENT.toFloat()..CommercialEconomyEngine.MAX_PRICE_PERCENT.toFloat(),
                            modifier = Modifier.testTag("commercial_price_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "0 Kč (0 % promo)",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Tržní základ: ${numberFormat.format(estimate.referenceTicketPrice.roundToInt())} Kč (100 %)",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${numberFormat.format((estimate.referenceTicketPrice * 1.8).roundToInt())} Kč (180 %)",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (estimate.priceRatioPercent == 0) {
                            Text(
                                text = "Jízdenka za 0 Kč maximalizuje poptávku, ale nevytváří žádné tržby z jízdného.",
                                fontSize = 11.sp,
                                color = SignalAmber
                            )
                        }
                    }

                    // Živá ekonomická projekce
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "ODHAD EKONOMIKY ZA KOLO (${estimate.neededTrainSets} souprav • ${estimate.plannedSeatsPerTrain} míst/vlak)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            ProjectionRow(
                                label = "Poptávka a obsazenost",
                                value = "${numberFormat.format(estimate.expectedPassengersPerRound)} cest. (${estimate.expectedOccupancyPercent} %)"
                            )
                            ProjectionRow(
                                label = "Tržby z jízdného",
                                value = "+${numberFormat.format(estimate.estimatedTicketRevenue)} Kč",
                                valueColor = colors.positive
                            )
                            ProjectionRow(
                                label = "Poplatek SŽ za trať",
                                value = "-${numberFormat.format(estimate.estimatedTrackFee)} Kč",
                                valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ProjectionRow(
                                label = "Energie, údržba a čety (odhad)",
                                value = "-${numberFormat.format(estimate.estimatedEnergyCost + estimate.estimatedMaintenanceCost + estimate.estimatedPersonnelCost)} Kč",
                                valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ProjectionRow(
                                label = "Odhadovaný výsledek kola",
                                value = "${if (estimate.estimatedNetProfit >= 0) "+" else ""}${numberFormat.format(estimate.estimatedNetProfit)} Kč",
                                valueColor = if (estimate.estimatedNetProfit >= 0) colors.positive else colors.critical,
                                bold = true
                            )
                        }
                    }

                    val hasCompatibleLeadTrain = state.ownedTrains.any { unit ->
                        val spec = TrainCatalog.getById(unit.specId)
                        spec.canLeadTrain &&
                            (computedPath.traction == TractionType.ELECTRIC || spec.traction != TractionType.ELECTRIC) &&
                            (!computedPath.requiresEtcs || unit.hasEtcs)
                    }
                    if (!hasCompatibleLeadTrain) {
                        Text(
                            text = if (computedPath.requiresEtcs) {
                                "Poznámka: V depu zatím nemáte soupravu s ETCS. Linku lze založit nyní a soupravu dokoupit či dovybavit před spuštěním kola."
                            } else {
                                "Poznámka: V depu zatím nemáte kompatibilní soupravu. Linku můžete založit a vlak dokoupit ve Vozovém parku."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            onLaunchCommercialRoute(
                                computedPath,
                                customName.trim().ifBlank { null },
                                dailyPairs,
                                estimate.chosenTicketPrice
                            )
                        },
                        enabled = !isRoundZeroLocked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("launch_commercial_route_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ModuleRoutesColor)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.AltRoute, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Spustit komerční linku (bez kauce)",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Přehled již provozovaných komerčních linek
        if (activeCommercialContracts.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "AKTIVNÍ KOMERČNÍ LINKY (${activeCommercialContracts.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.positive
                        )
                    )
                    activeCommercialContracts.forEach { contract ->
                        val route = state.resolveRoute(contract.routeId)
                        val assignedCount = contract.assignedTrainUnitIds.size
                        val reqSets = contract.getRequiredTrainSetsCount(route)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.positive.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${route.code} • ${route.name}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "${route.distanceKm} km • ${contract.agreedTicketPrice.roundToInt()} Kč • ${route.dailyTrips / 2} párů/den • $assignedCount/$reqSets souprav",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onEditCommercialRoute(contract, route) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("edit_commercial_btn_${route.id}"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Cena / spoje", fontSize = 11.5.sp)
                                    }
                                    Button(
                                        onClick = { onManageRouteTrains(route) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("assign_commercial_trains_btn_${route.id}"),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ModuleRoutesColor)
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Soupravy", fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog pro vyhledání dopravního bodu ze seznamu
    showStationPickerFor?.let { target ->
        TransportNodePickerDialog(
            title = when (target) {
                "start" -> "Vyberte výchozí dopravní bod"
                "via" -> "Přidat průjezdní dopravní bod"
                else -> "Vyberte cílový dopravní bod"
            },
            excludedIds = when (target) {
                "via" -> setOfNotNull(startNodeId, endNodeId)
                else -> emptySet()
            },
            onSelect = { node ->
                when (target) {
                    "start" -> {
                        startNodeId = node.id
                        if (endNodeId == node.id) endNodeId = null
                    }
                    "end" -> {
                        endNodeId = node.id
                        if (startNodeId == node.id) startNodeId = null
                    }
                    "via" -> {
                        if (!viaNodeIds.contains(node.id)) {
                            viaNodeIds = viaNodeIds + node.id
                        }
                    }
                }
                showStationPickerFor = null
            },
            onDismiss = { showStationPickerFor = null }
        )
    }
}

@Composable
private fun CzechRailSchematicMapCard(
    startNodeId: String?,
    endNodeId: String?,
    viaNodeIds: List<String>,
    plannedPath: CommercialRoutePath?,
    activeCommercialContracts: List<ActiveContract>,
    selectionMode: NodeSelectionMode,
    onToggleSelectionMode: (NodeSelectionMode) -> Unit,
    onNodeTapped: (String) -> Unit,
    onOpenStationSearch: () -> Unit,
    onResetSelection: () -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val borderPath = remember { Path() }
    val borderStroke = remember { Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }

    val plannedEdgeKeys = remember(plannedPath) {
        plannedPath?.segments?.map { edgeKey(it.fromNodeId, it.toNodeId) }?.toSet().orEmpty()
    }
    val activeEdgeKeys = remember(activeCommercialContracts) {
        buildSet {
            activeCommercialContracts.forEach { c ->
                val ids = c.commercialNodeIds
                for (i in 0 until ids.lastIndex) {
                    add(edgeKey(ids[i], ids[i + 1]))
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1424)),
        border = BorderStroke(1.dp, Color(0xFF253754)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MAPA DOPRAVNÍCH BODŮ ČR",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF67E8F9),
                        letterSpacing = 0.8.sp
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenStationSearch,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("map_search_station_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Vyhledat stanici", tint = Color(0xFFCBD5E1))
                    }
                    IconButton(
                        onClick = { zoom = (zoom + 0.4f).coerceAtMost(3.2f) },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("map_zoom_in")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Přiblížit mapu", tint = Color(0xFFCBD5E1))
                    }
                    IconButton(
                        onClick = {
                            zoom = (zoom - 0.4f).coerceAtLeast(1f)
                            if (zoom <= 1.02f) panOffset = Offset.Zero
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("map_zoom_out")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Oddálit mapu", tint = Color(0xFFCBD5E1))
                    }
                    IconButton(
                        onClick = {
                            zoom = 1f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("map_zoom_reset")
                    ) {
                        Icon(Icons.Default.CenterFocusStrong, contentDescription = "Vycentrovat mapu", tint = Color(0xFFCBD5E1))
                    }
                }
            }

            // Režim výběru na mapě
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectionMode == NodeSelectionMode.ENDPOINTS,
                    onClick = { onToggleSelectionMode(NodeSelectionMode.ENDPOINTS) },
                    label = { Text("Start / Cíl", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        labelColor = Color(0xFFCBD5E1),
                        selectedLabelColor = Color.White,
                        selectedContainerColor = Color(0xFF0284C7)
                    ),
                    modifier = Modifier.testTag("map_mode_endpoints_chip")
                )
                FilterChip(
                    selected = selectionMode == NodeSelectionMode.ADD_VIA,
                    onClick = { onToggleSelectionMode(NodeSelectionMode.ADD_VIA) },
                    label = { Text("Průjezdní bod", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        labelColor = Color(0xFFCBD5E1),
                        selectedLabelColor = Color.White,
                        selectedContainerColor = Color(0xFF059669)
                    ),
                    modifier = Modifier.testTag("map_mode_via_chip")
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onResetSelection,
                    modifier = Modifier.testTag("map_clear_route_button")
                ) {
                    Text("Vymazat", fontSize = 11.sp, color = Color(0xFFFCA5A5))
                }
            }

            // Interaktivní plátno mapy
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.48f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF070F1C))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            val newZoom = (zoom * zoomChange).coerceIn(1f, 3.2f)
                            val maxPanX = (canvasSize.width * (newZoom - 1f)) * 0.55f
                            val maxPanY = (canvasSize.height * (newZoom - 1f)) * 0.55f
                            val newPan = if (newZoom <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                    y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                )
                            }
                            zoom = newZoom
                            panOffset = newPan
                        }
                    }
                    .pointerInput(startNodeId, endNodeId, viaNodeIds, selectionMode, zoom, panOffset, canvasSize) {
                        detectTapGestures { tapOffset ->
                            if (canvasSize.width <= 0 || canvasSize.height <= 0) return@detectTapGestures
                            val hitRadiusPx = with(density) { 26.dp.toPx() }
                            var bestNode: TransportNode? = null
                            var bestDist = Float.MAX_VALUE
                            CzechCommercialNetwork.nodes.forEach { node ->
                                val pt = mapToScreen(node.x, node.y, canvasSize.width.toFloat(), canvasSize.height.toFloat(), zoom, panOffset)
                                val d = hypot(pt.x - tapOffset.x, pt.y - tapOffset.y)
                                if (d <= hitRadiusPx && d < bestDist) {
                                    bestDist = d
                                    bestNode = node
                                }
                            }
                            bestNode?.let { onNodeTapped(it.id) }
                        }
                    }
                    .testTag("commercial_network_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Jemná souřadnicová mřížka
                    val gridStep = w / 8f
                    var gx = gridStep
                    while (gx < w) {
                        drawLine(Color(0x1664748B), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                        gx += gridStep
                    }
                    var gy = h / 6f
                    while (gy < h) {
                        drawLine(Color(0x1664748B), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                        gy += h / 6f
                    }

                    // Obrys České republiky
                    val borderPoints = listOf(
                        0.03f to 0.36f, 0.08f to 0.28f, 0.17f to 0.22f, 0.30f to 0.12f,
                        0.38f to 0.09f, 0.45f to 0.09f, 0.56f to 0.15f, 0.65f to 0.23f,
                        0.72f to 0.27f, 0.81f to 0.27f, 0.94f to 0.33f, 0.99f to 0.48f,
                        0.93f to 0.63f, 0.88f to 0.78f, 0.76f to 0.90f, 0.65f to 0.90f,
                        0.54f to 0.87f, 0.44f to 0.93f, 0.34f to 0.92f, 0.27f to 0.83f,
                        0.17f to 0.72f, 0.08f to 0.62f, 0.05f to 0.48f
                    )
                    borderPath.reset()
                    borderPoints.forEachIndexed { idx, (bx, by) ->
                        val p = mapToScreen(bx, by, w, h, zoom, panOffset)
                        if (idx == 0) borderPath.moveTo(p.x, p.y) else borderPath.lineTo(p.x, p.y)
                    }
                    borderPath.close()
                    drawPath(borderPath, color = Color(0xFF102038))
                    drawPath(
                        borderPath,
                        color = Color(0xFF2B4368),
                        style = borderStroke
                    )

                    // Základní síť tratí
                    CzechCommercialNetwork.segments.forEach { seg ->
                        val n1 = CzechCommercialNetwork.getNode(seg.fromNodeId) ?: return@forEach
                        val n2 = CzechCommercialNetwork.getNode(seg.toNodeId) ?: return@forEach
                        val p1 = mapToScreen(n1.x, n1.y, w, h, zoom, panOffset)
                        val p2 = mapToScreen(n2.x, n2.y, w, h, zoom, panOffset)
                        val k = edgeKey(seg.fromNodeId, seg.toNodeId)

                        when {
                            plannedEdgeKeys.contains(k) -> {
                                // Plánovaná trasa se vykreslí navrchu v dalším průchodu
                            }
                            activeEdgeKeys.contains(k) -> {
                                drawLine(Color(0xFF10B981), p1, p2, strokeWidth = 4.5f, cap = StrokeCap.Round)
                            }
                            seg.hasEtcs -> {
                                drawLine(Color(0x40F59E0B), p1, p2, strokeWidth = 5.5f, cap = StrokeCap.Round)
                                drawLine(Color(0xFFF59E0B), p1, p2, strokeWidth = 2.5f, cap = StrokeCap.Round)
                            }
                            seg.isElectrified -> {
                                drawLine(Color(0xFF38BDF8).copy(alpha = 0.7f), p1, p2, strokeWidth = 2.2f, cap = StrokeCap.Round)
                            }
                            else -> {
                                drawLine(
                                    color = Color(0xFF64748B).copy(alpha = 0.7f),
                                    start = p1,
                                    end = p2,
                                    strokeWidth = 1.8f,
                                    cap = StrokeCap.Round,
                                    pathEffect = dashEffect
                                )
                            }
                        }
                    }

                    // Zvýrazněná naplánovaná trasa
                    plannedPath?.segments?.forEach { seg ->
                        val n1 = CzechCommercialNetwork.getNode(seg.fromNodeId) ?: return@forEach
                        val n2 = CzechCommercialNetwork.getNode(seg.toNodeId) ?: return@forEach
                        val p1 = mapToScreen(n1.x, n1.y, w, h, zoom, panOffset)
                        val p2 = mapToScreen(n2.x, n2.y, w, h, zoom, panOffset)
                        drawLine(Color(0x5522D3EE), p1, p2, strokeWidth = 11f, cap = StrokeCap.Round)
                        drawLine(Color(0xFF22D3EE), p1, p2, strokeWidth = 4.8f, cap = StrokeCap.Round)
                    }

                    // Dopravní body a popisky
                    val plannedSet = plannedPath?.nodeIds?.toSet().orEmpty()
                    CzechCommercialNetwork.nodes.forEach { node ->
                        val pt = mapToScreen(node.x, node.y, w, h, zoom, panOffset)
                        if (pt.x < -40f || pt.x > w + 40f || pt.y < -40f || pt.y > h + 40f) return@forEach

                        val isStart = node.id == startNodeId
                        val isEnd = node.id == endNodeId
                        val isVia = viaNodeIds.contains(node.id)
                        val isOnPlan = plannedSet.contains(node.id)

                        val baseRadius = when (node.tier) {
                            NodeTier.HUB -> 6.8f
                            NodeTier.REGIONAL -> 4.8f
                            NodeTier.JUNCTION -> 3.6f
                        }

                        if (isStart || isEnd || isVia) {
                            val ringColor = when {
                                isStart -> Color(0xFF10B981)
                                isEnd -> Color(0xFFF43F5E)
                                else -> Color(0xFFF59E0B)
                            }
                            drawCircle(ringColor.copy(alpha = 0.35f), radius = baseRadius + 9f, center = pt)
                            drawCircle(Color.White, radius = baseRadius + 3.5f, center = pt)
                            drawCircle(ringColor, radius = baseRadius + 1.5f, center = pt)
                        } else if (isOnPlan) {
                            drawCircle(Color(0xFF22D3EE), radius = baseRadius + 2.5f, center = pt)
                            drawCircle(Color(0xFF070F1C), radius = baseRadius, center = pt)
                        } else {
                            val fill = when (node.tier) {
                                NodeTier.HUB -> Color(0xFFF8FAFC)
                                NodeTier.REGIONAL -> Color(0xFFCBD5E1)
                                NodeTier.JUNCTION -> Color(0xFF94A3B8)
                            }
                            drawCircle(fill, radius = baseRadius, center = pt)
                        }

                        val shouldShowLabel = isStart || isEnd || isVia || isOnPlan ||
                            node.tier == NodeTier.HUB ||
                            (zoom >= 1.4f && node.tier == NodeTier.REGIONAL) ||
                            (zoom >= 2.0f)

                        if (shouldShowLabel) {
                            drawNodeLabel(
                                textMeasurer = textMeasurer,
                                label = node.shortLabel,
                                nodeCenter = pt,
                                radius = baseRadius,
                                canvasWidth = w,
                                isHighlighted = isStart || isEnd || isVia
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Legenda (včetně přesného popisku "koridory s ETCS")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(color = Color(0xFFF59E0B), label = "koridory s ETCS", modifier = Modifier.weight(1f))
                LegendItem(color = Color(0xFF38BDF8), label = "Elektrifikované", modifier = Modifier.weight(1f))
                LegendItem(color = Color(0xFF64748B), label = "Motorové", modifier = Modifier.weight(0.9f))
                LegendItem(color = Color(0xFF10B981), label = "Aktivní", modifier = Modifier.weight(0.75f))
            }
        }
    }
}

private fun edgeKey(a: String, b: String): String =
    if (a <= b) "${a}__$b" else "${b}__$a"

private fun mapToScreen(
    nx: Float,
    ny: Float,
    width: Float,
    height: Float,
    zoom: Float,
    panOffset: Offset
): Offset {
    val cx = width * 0.5f
    val cy = height * 0.5f
    val padX = width * 0.04f
    val padY = height * 0.06f
    val baseX = padX + nx * (width - 2f * padX)
    val baseY = padY + ny * (height - 2f * padY)
    return Offset(
        x = cx + (baseX - cx) * zoom + panOffset.x,
        y = cy + (baseY - cy) * zoom + panOffset.y
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNodeLabel(
    textMeasurer: TextMeasurer,
    label: String,
    nodeCenter: Offset,
    radius: Float,
    canvasWidth: Float,
    isHighlighted: Boolean
) {
    val style = TextStyle(
        color = if (isHighlighted) Color.White else Color(0xFFE2E8F0),
        fontSize = if (isHighlighted) 10.sp else 8.8.sp,
        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium
    )
    val measured = textMeasurer.measure(label, style)
    val textW = measured.size.width.toFloat()
    val x = (nodeCenter.x - textW / 2f).coerceIn(4f, (canvasWidth - textW - 4f).coerceAtLeast(4f))
    val y = (nodeCenter.y - radius - measured.size.height - 3f).coerceAtLeast(2f)
    drawText(measured, topLeft = Offset(x, y))
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 12.dp, height = 4.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = Color(0xFFCBD5E1),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MetricMiniChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ProjectionRow(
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
            fontSize = if (bold) 12.sp else 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = if (bold) 12.5.sp else 11.sp,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun TransportNodePickerDialog(
    title: String,
    excludedIds: Set<String>,
    onSelect: (TransportNode) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredNodes = remember(query, excludedIds) {
        CzechCommercialNetwork.searchNodes(query).filter { !excludedIds.contains(it.id) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Hledat stanici nebo kraj...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("station_picker_search_input")
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredNodes, key = { it.id }) { node ->
                        Surface(
                            onClick = { onSelect(node) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("station_pick_item_${node.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(node.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "${node.region} • ${node.tier.label}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Zavřít")
            }
        }
    )
}
