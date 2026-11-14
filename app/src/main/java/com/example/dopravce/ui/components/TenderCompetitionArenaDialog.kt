package com.example.dopravce.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import kotlin.math.roundToInt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dopravce.engine.economy.TenderEvaluationEngine
import com.example.dopravce.model.GameState
import com.example.dopravce.model.RailwayRoute
import com.example.dopravce.model.route.RouteTender
import com.example.dopravce.model.route.TenderBid
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.NumberFormat

/**
 * Animovaný dialog otevírání obálek a souboje nabídek dopravců ve výběrovém řízení.
 * Názorně demonstruje reálnou soutěž mezi hráčem a AI konkurenty ze žebříčku.
 */
@Composable
fun TenderCompetitionArenaDialog(
    tender: RouteTender,
    route: RailwayRoute,
    state: GameState,
    numberFormat: NumberFormat,
    onDismiss: () -> Unit,
    onResolveTender: (tender: RouteTender, winningBid: TenderBid) -> Unit
) {
    // Shromáždíme všechny nabídky pro tento tendr (hráč + konkurenti)
    val existingBids = state.submittedBids.filter { it.tenderId == tender.id }
    val allBids = remember(tender.id, state.submittedBids) {
        val playerBids = existingBids.filter { it.isPlayerBid }
        val aiBids = existingBids.filter { !it.isPlayerBid }.ifEmpty {
            TenderEvaluationEngine.generateAiBids(
                tender = tender,
                route = route,
                currentRound = tender.roundAnnounced,
                aiStates = state.aiCarrierStates,
                market = com.example.dopravce.model.route.AiMarketEnvironment(fuelPrices = state.fuelPrices),
                activeCompetitorContracts = state.competitorContracts
            )
        }
        playerBids + aiBids
    }

    // Detailní hodnocení všech nabídek centrálním hodnoticím enginem
    val evaluationResult = remember(tender, allBids) {
        TenderEvaluationEngine.evaluateTenderComprehensively(
            tender = tender,
            route = route,
            allBids = allBids,
            playerState = state,
            aiStates = state.aiCarrierStates
        )
    }
    val scoredBids = evaluationResult.eligibleBids
    val ineligibleBids = evaluationResult.ineligibleBids

    val winner = evaluationResult.winner
    val isPlayerWinner = winner?.bid?.isPlayerBid == true
    val playerScoredBid = scoredBids.find { it.bid.isPlayerBid }
    val authorityName = remember(route) { TenderEvaluationEngine.determineAuthority(route) }

    // Fáze animace (0: Start, 1..N: Příjezd jednotlivých obálek, N+1: Hodnocení komise, N+2: Výsledky)
    var currentStep by remember { mutableIntStateOf(0) }
    var isSkipped by remember { mutableStateOf(false) }
    var evalProgress by remember { mutableFloatStateOf(0f) }
    var replayTrigger by remember { mutableIntStateOf(0) }
    var hasAutoEvaluated by remember(tender.id) { mutableStateOf(false) }

    val evalStep = (scoredBids.size + 1)
    val resultStep = (scoredBids.size + 2)

    fun triggerResolution() {
        if (!hasAutoEvaluated) {
            hasAutoEvaluated = true
            winner?.bid?.let { winningBid ->
                onResolveTender(tender, winningBid)
            }
        }
    }

    LaunchedEffect(tender.id, replayTrigger) {
        if (!isSkipped) {
            currentStep = 0
            evalProgress = 0f
            delay(500)

            // Postupné podávání nabídek firmami
            for (i in 1..scoredBids.size) {
                currentStep = i
                delay(1000)
            }

            // Fáze hodnocení komise
            currentStep = evalStep
            val evalStartTime = System.currentTimeMillis()
            while (System.currentTimeMillis() - evalStartTime < 1400) {
                evalProgress = ((System.currentTimeMillis() - evalStartTime) / 1400f).coerceIn(0f, 1f)
                delay(30)
            }
            evalProgress = 1f
            delay(350)

            // Odhalení vítěze a okamžité vyhodnocení kontraktu
            currentStep = resultStep
            triggerResolution()
        } else {
            currentStep = resultStep
            evalProgress = 1f
            triggerResolution()
        }
    }

    Dialog(
        onDismissRequest = {
            triggerResolution()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // --- 1. HEADER SOUTĚŽE ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Gavel,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = route.lineDesignation,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Výběrové řízení na linku",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = route.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            triggerResolution()
                            onDismiss()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Zavřít", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Authority & Route requirements chips
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = authorityName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${tender.requirements.dailyTrainPairs} párů/den • ${tender.requirements.contractRounds} kol • min. ${tender.requirements.requiredCapacityPerTrain} míst",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // --- 2. STATUS BANNER S FÁZÍ SOUTĚŽE ---
                Surface(
                    color = when {
                        currentStep >= resultStep && isPlayerWinner -> SignalGreen.copy(alpha = 0.16f)
                        currentStep >= resultStep -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        currentStep == evalStep -> SignalAmber.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = when {
                            currentStep >= resultStep && isPlayerWinner -> SignalGreen
                            currentStep >= resultStep -> MaterialTheme.colorScheme.primary
                            currentStep == evalStep -> SignalAmber
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = when {
                                        currentStep >= resultStep && isPlayerWinner -> Icons.Default.EmojiEvents
                                        currentStep >= resultStep -> Icons.Default.CheckCircle
                                        currentStep == evalStep -> Icons.Default.Analytics
                                        else -> Icons.Default.HourglassTop
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        currentStep >= resultStep && isPlayerWinner -> SignalGreen
                                        currentStep >= resultStep -> MaterialTheme.colorScheme.primary
                                        currentStep == evalStep -> SignalAmber
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        currentStep >= resultStep && isPlayerWinner -> "VÝSLEDEK: VAŠE SPOLEČNOST ZVÍTĚZILA!"
                                        currentStep >= resultStep -> "VÝSLEDEK: SOUTĚŽ BYLA VYHODNOCENA"
                                        currentStep == evalStep -> "HODNOCENÍ KOMISE KRAJE PROBÍHÁ..."
                                        currentStep > 0 -> "PŘÍJEM OBÁLEK: ${currentStep} z ${scoredBids.size} dopravců podalo nabídku"
                                        else -> "Příprava otevírání obálek..."
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = when {
                                        currentStep >= resultStep && isPlayerWinner -> SignalGreen
                                        currentStep >= resultStep -> MaterialTheme.colorScheme.primary
                                        currentStep == evalStep -> SignalAmber
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }

                            if (currentStep < resultStep) {
                                TextButton(
                                    onClick = {
                                        isSkipped = true
                                        currentStep = resultStep
                                        evalProgress = 1f
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Přeskočit animaci", fontSize = 11.sp)
                                }
                            }
                        }

                        if (currentStep == evalStep) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { evalProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = SignalAmber,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Kritéria hodnocení: 50 % Cena kompenzace • 20 % Kvalita flotily • 15 % Reference • 15 % Dochvilnost",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // --- 3. SEZNAM NABÍDEK JEDNOTLIVÝCH DOPRAVCŮ S ANIMACEMI ---
                Text(
                    text = "Podané nabídky dopravců do výběrového řízení:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(scoredBids) { index, scoredItem ->
                        val isVisible = currentStep > index || isSkipped

                        AnimatedVisibility(
                            visible = isVisible,
                            enter = slideInVertically(
                                initialOffsetY = { 60 },
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                            ) + fadeIn(animationSpec = tween(400)) + expandVertically()
                        ) {
                            val isWinnerCard = currentStep >= resultStep && scoredItem.rank == 1
                            val isPlayerCard = scoredItem.bid.isPlayerBid

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bid_card_${scoredItem.bid.carrierId}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = when {
                                        isWinnerCard && isPlayerCard -> Color(0xFF065F46).copy(alpha = 0.15f)
                                        isWinnerCard -> Color(0xFF1E3A8A).copy(alpha = 0.12f)
                                        isPlayerCard -> SignalGreen.copy(alpha = 0.08f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isWinnerCard) 2.dp else if (isPlayerCard) 1.5.dp else 1.dp,
                                    color = when {
                                        isWinnerCard && isPlayerCard -> SignalGreen
                                        isWinnerCard -> Color(0xFF2563EB)
                                        isPlayerCard -> SignalGreen.copy(alpha = 0.6f)
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    }
                                )
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            // Carrier Badge Icon
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(scoredItem.brandColorHex),
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = scoredItem.carrierShortCode,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = scoredItem.bid.carrierName,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = if (isPlayerCard) SignalGreen else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (isPlayerCard) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            color = SignalGreen,
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Text(
                                                                text = "VÁŠ TÝM",
                                                                color = Color.White,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "Soupravy: ${scoredItem.bid.plannedTrainSetsCount}x (${scoredItem.bid.carsPerSet} vozů) • Jízdné: ${scoredItem.bid.ticketPrice.toInt()} Kč",
                                                    fontSize = 10.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        // Status badge / Medal
                                        if (currentStep >= resultStep) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = when (scoredItem.rank) {
                                                    1 -> Color(0xFFF59E0B) // Zlato
                                                    2 -> Color(0xFF94A3B8) // Stříbro
                                                    3 -> Color(0xFFB45309) // Bronz
                                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = when (scoredItem.rank) {
                                                            1 -> "🥇 1. Místo"
                                                            2 -> "🥈 2. Místo"
                                                            3 -> "🥉 3. Místo"
                                                            else -> "${scoredItem.rank}. Místo"
                                                        },
                                                        color = if (scoredItem.rank in 1..3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }
                                        } else {
                                            Surface(
                                                color = SignalGreen.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(12.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "Přijato",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SignalGreen
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Finanční a bodové srovnání
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Požadovaná kompenzace:",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            val runs = tender.requirements.runsPerRound
                                            val vlkm = (runs * route.distanceKm).coerceAtLeast(1)
                                            val compPerVlKm = if (scoredItem.bid.requestedCompensationPerVlKm > 0.0) {
                                                scoredItem.bid.requestedCompensationPerVlKm
                                            } else {
                                                scoredItem.bid.requestedCompensationPerRound.toDouble() / vlkm
                                            }
                                            Text(
                                                text = "${compPerVlKm.roundToInt()} Kč / vlkm",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isWinnerCard) SignalGreen else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "(${numberFormat.format(scoredItem.bid.requestedCompensationPerRound)} Kč / kolo)",
                                                fontSize = 9.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        if (currentStep >= resultStep) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "Celkové skóre:",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "${String.format("%.1f", scoredItem.totalScore)} bodů",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isWinnerCard) SignalGreen else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // --- 4. ZÁVĚREČNÉ AKCE A ROZHODNUTÍ ---
                if (currentStep >= resultStep) {
                    if (isPlayerWinner) {
                        Surface(
                            color = Color(0xFF065F46),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "🎉 Vítězství ve výběrovém řízení!",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Vaše nabídka zvítězila! Smlouva na ${tender.requirements.contractRounds} kol byla uzavřena a linka byla zařazena do vašeho provozu.",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        triggerResolution()
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("claim_tender_contract_btn"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Přejít k provozu linky", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Soutěž vyhrál dopravce ${winner?.bid?.carrierName ?: "konkurence"}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Soutěž byla ukončena a zakázku získal soupeř. Vaše nabídka skončila na ${playerScoredBid?.rank ?: 2}. místě.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                isSkipped = false
                                replayTrigger++
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Přehrát animaci znovu", fontSize = 11.5.sp)
                        }

                        Button(
                            onClick = {
                                triggerResolution()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Rozumím / Zavřít", fontSize = 11.5.sp)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                triggerResolution()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Zavřít okno", fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}
