package com.example

import com.example.dopravce.engine.economy.AiBidDecision
import com.example.dopravce.engine.economy.AiCarrierBiddingEngine
import com.example.dopravce.engine.economy.AiContractRoundOutcome
import com.example.dopravce.engine.economy.AiFleetSelection
import com.example.dopravce.engine.economy.InfrastructureCostCalculator
import com.example.dopravce.engine.economy.TenderCostEstimateCalculator
import com.example.dopravce.engine.economy.TenderEvaluationEngine
import com.example.dopravce.model.*
import com.example.dopravce.model.route.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Komplexní automatizovaná ekonomická simulace a auditní sada:
 * - 8 povinných 100kolových tržních a stresových scénářů
 * - Test citlivosti na seed a počáteční podmínky
 * - Dlouhodobá 500kolová stabilizační simulace
 * - Vyhodnocení všech 14 ekonomických ukazatelů pro všech 6 AI dopravců i hráče
 */
class FullEconomyAuditSimulationTest {

    data class EntityMetrics(
        val id: String,
        val name: String,
        val shortCode: String,
        val totalRevenue: Long,
        val totalCosts: Long,
        val netProfit: Long,
        val profitMarginPercent: Double,
        val avgBidCompensation: Long,
        val avgPricePerKm: Double,
        val avgCostPerKm: Double,
        val bidWinRatePercent: Double,
        val contractsWon: Int,
        val tendersRejected: Int,
        val avgFleetUtilizationPercent: Double,
        val lossMakingContracts: Int,
        val endingCash: Long,
        val endingWealth: Long,
        val endingDebt: Long,
        val wealthHistory: List<Long>,
        val cashHistory: List<Long>,
        val isBankrupt: Boolean
    )

    data class ScenarioReport(
        val scenarioName: String,
        val rounds: Int,
        val seed: Long,
        val entities: List<EntityMetrics>,
        val totalTendersResolved: Int,
        val totalCancelledTenders: Int,
        val checkpointRounds: List<Int>
    )

    private data class MutableAccumulator(
        val id: String,
        val name: String,
        val shortCode: String,
        var totalRevenue: Long = 0L,
        var totalCosts: Long = 0L,
        var operatedVlKm: Long = 0L,
        var bidsSubmitted: Int = 0,
        var bidCompSum: Long = 0L,
        var bidVlKmSum: Long = 0L,
        var wins: Int = 0,
        var rejected: Int = 0,
        var utilizationSum: Double = 0.0,
        var utilizationSamples: Int = 0,
        var lossMakingContracts: Int = 0,
        val wealthHistory: MutableList<Long> = mutableListOf(),
        val cashHistory: MutableList<Long> = mutableListOf()
    )

    private data class SimPlayerUnit(
        val id: String,
        val specId: String,
        var conditionPercent: Int = 100,
        var assignedRouteId: String? = null,
        val attachedCarSpecIds: List<String> = emptyList(),
        val hasEtcs: Boolean = false
    ) {
        fun capex(): Long {
            val lead = TrainCatalog.getById(specId)
            val cars = attachedCarSpecIds.sumOf { TrainCatalog.getById(it).purchaseCost }
            return lead.purchaseCost + cars + if (hasEtcs && !lead.hasEtcsDefault) 350_000L else 0L
        }

        fun bookValue(): Long {
            return (capex() * (conditionPercent / 100.0)).roundToLong()
        }

        fun seats(): Int {
            return TrainCatalog.getById(specId).seats + attachedCarSpecIds.sumOf { TrainCatalog.getById(it).seats }
        }

        fun grossWeightTons(): Double {
            val leadSpec = TrainCatalog.getById(specId)
            val carSpecs = attachedCarSpecIds.map { TrainCatalog.getById(it) }
            val empty = InfrastructureCostCalculator.getEstimatedVehicleWeightTons(leadSpec) +
                carSpecs.sumOf { InfrastructureCostCalculator.getEstimatedVehicleWeightTons(it) }
            return empty + seats() * 0.08
        }

        fun fuelPer100Km(): Double {
            return TrainCatalog.getById(specId).fuelPer100Km + attachedCarSpecIds.sumOf { TrainCatalog.getById(it).fuelPer100Km }
        }

        fun maintPerKm(): Double {
            return TrainCatalog.getById(specId).maintenancePerKm + attachedCarSpecIds.sumOf { TrainCatalog.getById(it).maintenancePerKm }
        }

        fun isLowFloor(): Boolean {
            return TrainCatalog.getById(specId).isLowFloor || attachedCarSpecIds.any { TrainCatalog.getById(it).isLowFloor }
        }

        fun carsCount(): Int = 1 + attachedCarSpecIds.size
    }

    private fun runEconomicScenario(
        scenarioName: String,
        rounds: Int,
        seed: Long,
        baseMarket: AiMarketEnvironment,
        initialCashScale: Double = 1.0,
        aiDistressOverride: Map<String, AiCarrierState> = emptyMap(),
        dynamicCycle: Boolean = false
    ): ScenarioReport {
        val rng = Random(seed)

        // Inicializace 6 AI dopravců
        val aiStates = AiCarrierProfileCatalog.createInitialAiStates().toMutableMap()
        if (initialCashScale != 1.0) {
            aiStates.keys.toList().forEach { id ->
                val s = aiStates[id]!!
                aiStates[id] = s.copy(cash = (s.cash * initialCashScale).roundToLong().coerceAtLeast(300_000L))
            }
        }
        aiDistressOverride.forEach { (id, overrideState) ->
            aiStates[id] = overrideState
        }

        // Inicializace realistického hráčského agenta
        var playerCash = (4_500_000L * initialCashScale).roundToLong().coerceAtLeast(1_500_000L)
        var playerReputation = 72
        var playerSatisfaction = 75
        var playerBankrupt = false
        val playerUnits = mutableListOf(
            SimPlayerUnit("pu_1", TrainCatalog.SPEC_810.id, conditionPercent = 100),
            SimPlayerUnit("pu_2", TrainCatalog.SPEC_810.id, conditionPercent = 100),
            SimPlayerUnit("pu_3", TrainCatalog.SPEC_844.id, conditionPercent = 100, hasEtcs = true)
        )
        var nextUnitSeq = 4
        var playerDriversCount = 3
        var playerVlakvedouciCount = 1
        var playerPruvodciCount = 0
        val playerLoans = mutableListOf<BankLoan>()
        val playerContracts = mutableListOf<ActiveContract>()
        var competitorContracts = mutableListOf<CompetitorContract>()

        // Sledování metrik pro všech 7 subjektů
        val accumulators = linkedMapOf<String, MutableAccumulator>()
        accumulators["player"] = MutableAccumulator("player", "Hráč (Simulace)", "HRÁČ")
        CarrierCatalog.FICTIONAL_COMPETITORS.forEach { c ->
            accumulators[c.id] = MutableAccumulator(c.id, c.name, c.shortCode)
        }

        val checkpointInterval = if (rounds >= 400) 50 else 20
        val checkpoints = mutableListOf(0)
        // Zápis výchozího bodu (kolo 0)
        accumulators["player"]!!.apply {
            val initWealth = playerCash + playerUnits.sumOf { it.bookValue() } - playerLoans.sumOf { it.remainingPrincipal }
            cashHistory.add(playerCash)
            wealthHistory.add(initWealth)
        }
        aiStates.forEach { (id, s) ->
            accumulators[id]!!.apply {
                cashHistory.add(s.cash)
                wealthHistory.add(s.totalWealth)
            }
        }

        var openTenders = TenderEvaluationEngine.replenishAvailableTenders(
            currentTenders = emptyList(),
            activeContractRouteIds = emptySet(),
            allRoutes = RouteCatalog.allRoutes,
            currentRound = 1,
            targetCount = 6
        )

        var totalTendersResolved = 0
        var totalCancelledTenders = 0

        for (round in 1..rounds) {
            val market = if (!dynamicCycle) {
                baseMarket
            } else {
                // Dlouhodobá cyklická dynamika trhu (konjunktura / nákladový šok / cenová válka / ochlazení)
                val phase = ((round - 1) / 50) % 4
                when (phase) {
                    1 -> baseMarket.copy(demandMultiplier = 1.22, strongCompetitionBias = 0.45)
                    2 -> baseMarket.copy(
                        operatingCostMultiplier = 1.28,
                        fuelPrices = FuelPrices(dieselPerLiter = 47.0, electricityPerMWh = 5200.0)
                    )
                    3 -> baseMarket.copy(demandMultiplier = 0.85, priceWarIntensity = 0.65, strongCompetitionBias = 0.70)
                    else -> baseMarket
                }
            }

            // 1. Vyhodnocení uzavírek tendrů v tomto kole
            val newlyAwardedPlayer = mutableListOf<ActiveContract>()
            val newlyAwardedAi = mutableListOf<CompetitorContract>()

            val evaluatedTenders = openTenders.map { tender ->
                if (tender.status == TenderStatus.OPEN && round >= tender.roundDeadline) {
                    totalTendersResolved++
                    val route = RouteCatalog.getById(tender.routeId)
                    val allBids = mutableListOf<TenderBid>()

                    // 1a. Rozhodnutí hráče (symetrická ekonomická kalkulace bez čtení cizích nabídek)
                    if (!playerBankrupt && playerContracts.size < 12) {
                        val playerBidDecision = evaluateSimulatedPlayerBid(
                            tender = tender,
                            route = route,
                            round = round,
                            playerCash = playerCash,
                            playerLoans = playerLoans,
                            playerUnits = playerUnits,
                            playerContracts = playerContracts,
                            market = market,
                            rng = rng
                        )
                        if (playerBidDecision == null) {
                            accumulators["player"]!!.rejected++
                        } else {
                            allBids.add(playerBidDecision.first)
                            accumulators["player"]!!.apply {
                                bidsSubmitted++
                                bidCompSum += playerBidDecision.first.requestedCompensationPerRound
                                bidVlKmSum += (tender.requirements.runsPerRound * route.distanceKm).coerceAtLeast(1)
                            }
                        }
                    }

                    // 1b. Rozhodnutí všech 6 AI dopravců
                    val aiDecisions = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
                        tender = tender,
                        route = route,
                        aiStates = aiStates,
                        market = market,
                        activeCompetitorContracts = competitorContracts
                    )
                    aiDecisions.filterIsInstance<AiBidDecision.Rejected>().forEach { rej ->
                        accumulators[rej.carrierId]?.let { acc -> acc.rejected++ }
                        aiStates[rej.carrierId]?.let { st ->
                            aiStates[rej.carrierId] = st.copy(tendersRejected = st.tendersRejected + 1)
                        }
                    }
                    val acceptedAi = aiDecisions.filterIsInstance<AiBidDecision.Accepted>()
                    val stableRng = Random((tender.marketConditions.randomSeed.toLong() * 31L) + tender.roundAnnounced.toLong())
                    val participatingAi = if (acceptedAi.size <= 4) acceptedAi else acceptedAi.shuffled(stableRng).take(4)

                    participatingAi.forEach { accDec ->
                        allBids.add(accDec.bid)
                        accumulators[accDec.bid.carrierId]?.let { acc ->
                            acc.bidsSubmitted++
                            acc.bidCompSum += accDec.bid.requestedCompensationPerRound
                            acc.bidVlKmSum += accDec.breakdown.vlKmPerRound.toLong()
                        }
                        aiStates[accDec.bid.carrierId]?.let { st ->
                            aiStates[accDec.bid.carrierId] = st.copy(tendersParticipated = st.tendersParticipated + 1)
                        }
                    }

                    // 1c. Vyhodnocení komisí (stejný TenderEvaluationEngine jako v produkci)
                    val evalPlayerState = GameState(
                        companyName = "Hráč",
                        money = playerCash,
                        reputation = playerReputation,
                        hasTransportLicense = true,
                        ownedTrains = playerUnits.map {
                            OwnedTrainUnit(it.id, it.specId, it.id, it.conditionPercent, it.assignedRouteId, hasEtcs = it.hasEtcs)
                        }
                    )
                    val evalResult = TenderEvaluationEngine.evaluateTenderComprehensively(
                        tender = tender,
                        route = route,
                        allBids = allBids,
                        playerState = evalPlayerState,
                        aiStates = aiStates
                    )
                    val winner = evalResult.winner?.bid
                    if (winner != null) {
                        if (winner.isPlayerBid) {
                            accumulators["player"]!!.wins++
                            // Pořízení/přiřazení potřebných souprav a personálu pro vyhranou zakázku
                            val specId = winner.proposedVehicleSpecIds.firstOrNull() ?: TrainCatalog.SPEC_810.id
                            val carSpecId = winner.proposedVehicleSpecIds.getOrNull(1)
                            val carCount = (winner.carsPerSet - 1).coerceAtLeast(0)
                            val freeMatching = playerUnits.filter {
                                it.assignedRouteId == null && it.specId == specId &&
                                    (!tender.requirements.requiresEtcs || it.hasEtcs)
                            }.toMutableList()
                            val assignedIds = mutableListOf<String>()
                            val setsNeeded = winner.plannedTrainSetsCount.coerceIn(1, 6)
                            for (i in 0 until setsNeeded) {
                                val free = freeMatching.removeFirstOrNull()
                                if (free != null) {
                                    free.assignedRouteId = tender.routeId
                                    assignedIds.add(free.id)
                                } else {
                                    val newUnit = SimPlayerUnit(
                                        id = "pu_${nextUnitSeq++}",
                                        specId = specId,
                                        conditionPercent = 100,
                                        assignedRouteId = tender.routeId,
                                        attachedCarSpecIds = if (carSpecId != null) List(carCount) { carSpecId } else emptyList(),
                                        hasEtcs = tender.requirements.requiresEtcs || TrainCatalog.getById(specId).hasEtcsDefault
                                    )
                                    val cost = newUnit.capex()
                                    if (playerCash - cost < 250_000L && playerLoans.size < 3) {
                                        val neededPrincipal = (cost - playerCash + 600_000L).coerceIn(500_000L, 2_500_000L)
                                        val currentDebt = playerLoans.sumOf { it.roundRepayment * it.roundsRemaining }
                                        if (currentDebt + neededPrincipal <= 5_200_000L) {
                                            val repay = ((neededPrincipal * 1.12) / 10.0).roundToLong()
                                            playerLoans.add(
                                                BankLoan(
                                                    id = "loan_${round}_${nextUnitSeq}",
                                                    principal = neededPrincipal,
                                                    roundRepayment = repay,
                                                    roundsRemaining = 10,
                                                    name = "Investiční úvěr $round",
                                                    initialRounds = 10,
                                                    remainingPrincipal = neededPrincipal
                                                )
                                            )
                                            playerCash += neededPrincipal
                                        }
                                    }
                                    playerCash -= cost
                                    playerUnits.add(newUnit)
                                    assignedIds.add(newUnit.id)
                                }
                            }

                            // Zajištění personálu
                            val reqDrivers = playerContracts.sumOf { c -> c.assignedTrainUnitIds.size.coerceAtLeast(1) } + assignedIds.size
                            while (playerDriversCount < reqDrivers) {
                                playerCash -= 15_000L
                                playerDriversCount++
                            }
                            val reqVlakvedouci = playerContracts.count { c ->
                                val u = playerUnits.filter { it.id in c.assignedTrainUnitIds }
                                u.sumOf { it.carsCount() } > 1
                            } + if (assignedIds.sumOf { id -> playerUnits.first { it.id == id }.carsCount() } > 1) 1 else 0
                            if (playerVlakvedouciCount < reqVlakvedouci) {
                                playerVlakvedouciCount = reqVlakvedouci
                            }

                            newlyAwardedPlayer.add(
                                ActiveContract(
                                    routeId = tender.routeId,
                                    assignedTrainUnitIds = assignedIds,
                                    contractRoundsLeft = tender.requirements.contractRounds,
                                    contractRoundsTotal = tender.requirements.contractRounds,
                                    contractedSubsidyPerVlKm = winner.requestedCompensationPerVlKm,
                                    agreedCompensationPerRound = winner.requestedCompensationPerRound,
                                    agreedTicketPrice = winner.ticketPrice,
                                    requirements = tender.requirements,
                                    marketConditions = tender.marketConditions,
                                    contractId = "pc_${tender.id}",
                                    tenderId = tender.id,
                                    winningCarrierId = "player",
                                    proposedVehicleNames = winner.proposedVehicleNames
                                )
                            )
                        } else {
                            accumulators[winner.carrierId]?.let { it.wins++ }
                            aiStates[winner.carrierId]?.let { st ->
                                aiStates[winner.carrierId] = st.copy(tendersWon = st.tendersWon + 1)
                            }
                            newlyAwardedAi.add(
                                CompetitorContract(
                                    id = "cc_${tender.id}",
                                    routeId = tender.routeId,
                                    carrierId = winner.carrierId,
                                    carrierName = winner.carrierName,
                                    contractRoundsLeft = tender.requirements.contractRounds,
                                    contractRoundsTotal = tender.requirements.contractRounds,
                                    agreedCompensationPerRound = winner.requestedCompensationPerRound,
                                    roundAwarded = round
                                )
                            )
                        }
                        tender.copy(status = TenderStatus.AWARDED, winningBidId = winner.id)
                    } else {
                        totalCancelledTenders++
                        tender.copy(status = TenderStatus.CANCELLED)
                    }
                } else {
                    tender
                }
            }

            playerContracts.addAll(newlyAwardedPlayer)
            competitorContracts.addAll(newlyAwardedAi)

            // 2. Provoz aktivních smluv hráče v tomto kole
            val costMult = market.operatingCostMultiplier.coerceAtLeast(0.4)
            var playerRoundRev = 0L
            var playerRoundCashCost = 0L
            var playerRoundMaintAndWear = 0L
            var playerRoundVlKm = 0L
            val activeDriversNeeded = playerContracts.sumOf { it.assignedTrainUnitIds.size.coerceAtLeast(1) }
            val activeVlakvedouciNeeded = playerContracts.count { c ->
                playerUnits.filter { it.id in c.assignedTrainUnitIds }.sumOf { it.carsCount() } > 1
            }
            val playerPersonnelTotal = ((max(playerDriversCount, activeDriversNeeded) * 38_000L +
                max(playerVlakvedouciCount, activeVlakvedouciNeeded) * 35_000L +
                playerPruvodciCount * 28_000L) * costMult).roundToLong()

            val remainingPlayerContracts = mutableListOf<ActiveContract>()
            val contractsDivisor = playerContracts.size.coerceAtLeast(1)

            playerContracts.forEach { contract ->
                val route = RouteCatalog.getById(contract.routeId)
                val units = playerUnits.filter { it.id in contract.assignedTrainUnitIds }
                val baseSeats = units.map { it.seats() }.average().takeIf { !it.isNaN() }?.roundToInt()?.coerceAtLeast(1) ?: 55
                val minOcc = contract.marketConditions?.minOccupancyPercent ?: 30
                val maxOcc = contract.marketConditions?.maxOccupancyPercent ?: 46
                val satMod = (1.0 + (playerSatisfaction - 50) / 100.0)
                val oskmRev = TenderCostEstimateCalculator.calculateOskmRevenue(
                    category = route.category,
                    distanceKm = route.distanceKm,
                    runsPerRound = route.totalRoundTrips,
                    plannedTrainSeats = baseSeats,
                    minOccupancyPercent = minOcc,
                    maxOccupancyPercent = maxOcc,
                    demandMultiplier = market.demandMultiplier * satMod,
                    oskmYieldFactor = 1.0
                )
                val ticketRev = oskmRev.roundFareRevenue
                val compRev = contract.agreedCompensationPerRound

                // SŽ poplatek rozdělený mezi soupravy
                val nUnits = units.size.coerceAtLeast(1)
                val baseRuns = route.totalRoundTrips / nUnits
                val remRuns = route.totalRoundTrips % nUnits
                var trackFeeDouble = 0.0
                var fuelCost = 0L
                var maintCost = 0L
                units.forEachIndexed { idx, u ->
                    val uRuns = baseRuns + if (idx < remRuns) 1 else 0
                    val uKm = uRuns * route.distanceKm
                    trackFeeDouble += InfrastructureCostCalculator.calculateSingleRunCost(route, u.grossWeightTons()) * uRuns
                    maintCost += (uKm * u.maintPerKm() * costMult).roundToLong()
                    val isDiesel = TrainCatalog.getById(u.specId).traction == TractionType.DIESEL
                    fuelCost += if (isDiesel) {
                        ((uKm / 100.0) * u.fuelPer100Km() * market.fuelPrices.dieselPerLiter * costMult).roundToLong()
                    } else {
                        ((((uKm / 100.0) * u.fuelPer100Km()) / 1000.0) * market.fuelPrices.electricityPerMWh * costMult).roundToLong()
                    }
                    val wearDrop = (uKm / 400.0).toInt().coerceIn(1, 4)
                    u.conditionPercent = (u.conditionPercent - wearDrop).coerceAtLeast(10)
                    if (u.conditionPercent < 65 && playerCash > 200_000L) {
                        val repairCost = ((100 - u.conditionPercent) * max((u.capex() / 250.0).toLong(), 1_000L)).coerceAtLeast(5_000L)
                        if (playerCash > repairCost + 100_000L) {
                            playerCash -= repairCost
                            playerRoundMaintAndWear += repairCost
                            u.conditionPercent = 100
                        }
                    }
                }
                val trackFee = (trackFeeDouble * costMult).roundToLong()
                val basePunct = contract.marketConditions?.basePunctualityPercent ?: 90
                val punctuality = (basePunct + rng.nextInt(-4, 5)).coerceIn(65, 100)
                var bonuses = 0L
                var penalties = 0L
                if (!route.requiresLowFloor || units.any { it.isLowFloor() }) {
                    bonuses += when (route.category) {
                        RouteCategory.EXPRESS -> 25_000L
                        RouteCategory.FAST -> 15_000L
                        RouteCategory.SUBURBAN -> 8_000L
                    }
                }
                if (punctuality >= 90) bonuses += route.roundVlKm * 4L

                val sharePersonnel = playerPersonnelTotal / contractsDivisor
                val contractRev = ticketRev + compRev + bonuses
                val contractCost = trackFee + fuelCost + maintCost + penalties + sharePersonnel
                if (contractRev - contractCost < 0L) {
                    accumulators["player"]!!.lossMakingContracts++
                }
                playerRoundRev += contractRev
                playerRoundCashCost += (trackFee + fuelCost + maintCost + penalties)
                playerRoundVlKm += route.roundVlKm

                val left = contract.contractRoundsLeft - 1
                if (left > 0) {
                    remainingPlayerContracts.add(contract.copy(contractRoundsLeft = left))
                } else {
                    units.forEach { it.assignedRouteId = null }
                }
            }
            playerContracts.clear()
            playerContracts.addAll(remainingPlayerContracts)

            // Úvěry hráče (rozdělení úmoru jistiny a úroku pro přesnou ekonomiku majetku)
            var loanInterestCost = 0L
            val nextPlayerLoans = mutableListOf<BankLoan>()
            playerLoans.forEach { l ->
                val repay = l.roundRepayment
                val nominalAmort = if (l.roundsRemaining == 1) l.remainingPrincipal else (l.principal / l.initialRounds.coerceAtLeast(1)).coerceAtMost(l.remainingPrincipal)
                val interest = (repay - nominalAmort).coerceAtLeast(0L)
                loanInterestCost += interest
                playerCash -= repay
                if (l.roundsRemaining > 1) {
                    nextPlayerLoans.add(l.copy(roundsRemaining = l.roundsRemaining - 1, remainingPrincipal = (l.remainingPrincipal - nominalAmort).coerceAtLeast(0L)))
                }
            }
            playerLoans.clear()
            playerLoans.addAll(nextPlayerLoans)

            // Provozní režie flotily / fixní mzdy i v kole bez zakázek
            val fixedPlayerCost = if (playerContracts.isEmpty()) playerPersonnelTotal else 0L
            val totalPlayerRoundCost = playerRoundCashCost + playerPersonnelTotal + playerRoundMaintAndWear + loanInterestCost
            playerCash += (playerRoundRev - playerRoundCashCost - playerPersonnelTotal)
            if (playerCash < -250_000L) playerBankrupt = true
            if (playerContracts.isNotEmpty()) {
                playerSatisfaction = (playerSatisfaction + if (rng.nextInt(100) < 40) 1 else 0).coerceIn(30, 98)
                if (round % 3 == 0) {
                    playerReputation = (playerReputation + 1).coerceIn(45, 92)
                }
            }

            val playerAssignedUnits = playerUnits.count { it.assignedRouteId != null }
            val playerUtilPct = (playerAssignedUnits.toDouble() / playerUnits.size.coerceAtLeast(1)) * 100.0
            accumulators["player"]!!.apply {
                totalRevenue += playerRoundRev
                totalCosts += totalPlayerRoundCost
                operatedVlKm += playerRoundVlKm
                utilizationSum += playerUtilPct
                utilizationSamples++
            }

            // 3. Simulace aktivních smluv všech 6 AI dopravců
            val roundAiOutcomes = mutableMapOf<String, MutableList<AiContractRoundOutcome>>()
            val nextCompetitorContracts = mutableListOf<CompetitorContract>()
            competitorContracts.forEach { comp ->
                val aiState = aiStates[comp.carrierId]
                val route = RouteCatalog.getById(comp.routeId)
                if (aiState != null) {
                    val outcome = AiCarrierBiddingEngine.simulateContractRound(
                        contract = comp,
                        route = route,
                        aiState = aiState,
                        roundNumber = round,
                        market = market
                    )
                    roundAiOutcomes.getOrPut(comp.carrierId) { mutableListOf() }.add(outcome)
                    accumulators[comp.carrierId]?.let { acc ->
                        acc.operatedVlKm += route.roundVlKm
                    }
                }
                val left = comp.contractRoundsLeft - 1
                if (left > 0) {
                    nextCompetitorContracts.add(comp.copy(contractRoundsLeft = left))
                }
            }
            competitorContracts = nextCompetitorContracts

            aiStates.keys.toList().forEach { carrierId ->
                val currentAi = aiStates[carrierId] ?: return@forEach
                val profile = AiCarrierProfileCatalog.getProfile(carrierId) ?: return@forEach
                val outcomes = roundAiOutcomes[carrierId].orEmpty()
                val roundPax = outcomes.sumOf { it.passengersCarried.toLong() }
                val roundRev = outcomes.sumOf { it.ticketRevenue + it.compensationRevenue + it.bonuses }
                val roundCost = outcomes.sumOf { it.trackCost + it.energyCost + it.crewCost + it.maintenanceCost + it.emptyKmCost + it.penalties + it.depreciationCost }
                val roundCashNet = outcomes.sumOf { it.cashNetProfit }
                val roundEconNet = outcomes.sumOf { it.economicNetProfit }
                val roundDep = outcomes.sumOf { it.depreciationCost }
                val lossesInRound = outcomes.count { it.economicNetProfit < 0L }

                // Obsluha stávajícího dluhu AI (scénář Finanční problémy AI)
                var debtRepayPrincipal = 0L
                var debtInterest = 0L
                if (currentAi.debt > 0L && !currentAi.isBankrupt) {
                    debtRepayPrincipal = (currentAi.debt * 0.04).roundToLong().coerceAtLeast(150_000L).coerceAtMost(currentAi.debt)
                    debtInterest = (currentAi.debt * 0.012).roundToLong()
                }

                // Bazální regionální výkony mimo hlavní celostátní tendry (pokud není nákladová krize)
                val bgRevScale = if (market.operatingCostMultiplier > 1.3 || market.demandMultiplier < 0.75) 0.35 else 1.0
                val bgCashGain = if (!currentAi.isBankrupt) {
                    ((profile.initialCommittedSets * 12_000L) * bgRevScale *
                        (if (currentAi.consecutiveLossRounds > 0) 0.5 else 1.0)).toLong()
                } else 0L

                var updatedCash = currentAi.cash + roundCashNet + bgCashGain - debtRepayPrincipal - debtInterest
                val updatedDebt = (currentAi.debt - debtRepayPrincipal).coerceAtLeast(0L)
                var updatedFleetBook = (currentAi.fleetBookValue - roundDep).coerceAtLeast(500_000L)
                var updatedFleetSize = currentAi.fleetSize

                val activeSets = competitorContracts.filter { it.carrierId == carrierId }.sumOf { comp ->
                    val r = RouteCatalog.getById(comp.routeId)
                    TenderCostEstimateCalculator.calculateTrainPlan(
                        r,
                        TenderRequirements((r.dailyTrips / 2).coerceAtLeast(1), r.requiredCapacity, requiredTraction = r.traction)
                    ).neededSetsCount
                }
                val committedTotal = profile.initialCommittedSets + activeSets
                val effectiveFleet = max(1, (updatedFleetSize * market.fleetCapacityMultiplier).roundToInt())
                val utilPct = ((committedTotal.toDouble() / effectiveFleet) * 100.0).coerceAtMost(135.0)

                val baseFleet = CarrierCatalog.FICTIONAL_COMPETITORS.find { it.id == carrierId }?.baseTrains ?: 12
                val maxOrganicFleet = (baseFleet * 1.85).roundToInt().coerceAtLeast(baseFleet + 8)
                if (!currentAi.isBankrupt && round % 3 == 0 && updatedFleetSize < maxOrganicFleet &&
                    updatedCash > 8_500_000L && committedTotal >= (effectiveFleet * 0.85)) {
                    updatedCash -= 2_200_000L
                    updatedFleetBook += 2_200_000L
                    updatedFleetSize += 1
                }

                val newLossStreak = if ((roundEconNet - debtInterest) < 0L) currentAi.consecutiveLossRounds + 1 else 0
                val repShift = when {
                    outcomes.isEmpty() -> 0
                    outcomes.all { it.punctualityPercent >= 91 } -> 1
                    outcomes.any { it.punctualityPercent < 78 } -> -1
                    else -> 0
                }
                val newState = currentAi.copy(
                    cash = updatedCash,
                    fleetBookValue = updatedFleetBook,
                    debt = updatedDebt,
                    fleetSize = updatedFleetSize,
                    committedBaseSets = committedTotal,
                    reputation = (currentAi.reputation + repShift).coerceIn(25, 99),
                    totalPassengersCarried = currentAi.totalPassengersCarried + roundPax,
                    totalRevenue = currentAi.totalRevenue + roundRev,
                    totalCosts = currentAi.totalCosts + roundCost + debtInterest,
                    netProfitAllTime = currentAi.netProfitAllTime + roundEconNet - debtInterest,
                    lossMakingContracts = currentAi.lossMakingContracts + lossesInRound,
                    consecutiveLossRounds = newLossStreak,
                    isBankrupt = updatedCash < -250_000L
                )
                aiStates[carrierId] = newState

                accumulators[carrierId]!!.apply {
                    totalRevenue += roundRev
                    totalCosts += (roundCost + debtInterest)
                    lossMakingContracts += lossesInRound
                    utilizationSum += utilPct
                    utilizationSamples++
                }
            }

            // 4. Doplnění nových tendrů pro další kolo
            val occupied = (playerContracts.map { it.routeId } + competitorContracts.map { it.routeId }).toSet()
            openTenders = TenderEvaluationEngine.replenishAvailableTenders(
                currentTenders = evaluatedTenders,
                activeContractRouteIds = occupied,
                allRoutes = RouteCatalog.allRoutes,
                currentRound = round + 1,
                targetCount = 6
            )

            // 5. Záznam časové řady hotovosti a majetku
            if (round % checkpointInterval == 0 || round == rounds) {
                checkpoints.add(round)
                val pWealth = playerCash + playerUnits.sumOf { it.bookValue() } - playerLoans.sumOf { it.remainingPrincipal }
                accumulators["player"]!!.cashHistory.add(playerCash)
                accumulators["player"]!!.wealthHistory.add(pWealth)
                aiStates.forEach { (id, s) ->
                    accumulators[id]!!.cashHistory.add(s.cash)
                    accumulators[id]!!.wealthHistory.add(s.totalWealth)
                }
            }
        }

        // Kompilace 14 ukazatelů pro každý subjekt
        val entityList = mutableListOf<EntityMetrics>()
        val pAcc = accumulators["player"]!!
        val pWealth = playerCash + playerUnits.sumOf { it.bookValue() } - playerLoans.sumOf { it.remainingPrincipal }
        val pDebt = playerLoans.sumOf { it.remainingPrincipal }
        val pNet = pAcc.totalRevenue - pAcc.totalCosts
        entityList.add(
            EntityMetrics(
                id = "player",
                name = pAcc.name,
                shortCode = pAcc.shortCode,
                totalRevenue = pAcc.totalRevenue,
                totalCosts = pAcc.totalCosts,
                netProfit = pNet,
                profitMarginPercent = if (pAcc.totalRevenue > 0L) (pNet.toDouble() / pAcc.totalRevenue) * 100.0 else 0.0,
                avgBidCompensation = if (pAcc.bidsSubmitted > 0) pAcc.bidCompSum / pAcc.bidsSubmitted else 0L,
                avgPricePerKm = if (pAcc.bidVlKmSum > 0L) pAcc.bidCompSum.toDouble() / pAcc.bidVlKmSum else 0.0,
                avgCostPerKm = if (pAcc.operatedVlKm > 0L) pAcc.totalCosts.toDouble() / pAcc.operatedVlKm else 0.0,
                bidWinRatePercent = if (pAcc.bidsSubmitted > 0) (pAcc.wins.toDouble() / pAcc.bidsSubmitted) * 100.0 else 0.0,
                contractsWon = pAcc.wins,
                tendersRejected = pAcc.rejected,
                avgFleetUtilizationPercent = if (pAcc.utilizationSamples > 0) pAcc.utilizationSum / pAcc.utilizationSamples else 0.0,
                lossMakingContracts = pAcc.lossMakingContracts,
                endingCash = playerCash,
                endingWealth = pWealth,
                endingDebt = pDebt,
                wealthHistory = pAcc.wealthHistory.toList(),
                cashHistory = pAcc.cashHistory.toList(),
                isBankrupt = playerBankrupt
            )
        )

        CarrierCatalog.FICTIONAL_COMPETITORS.forEach { c ->
            val st = aiStates[c.id]!!
            val acc = accumulators[c.id]!!
            val net = acc.totalRevenue - acc.totalCosts
            entityList.add(
                EntityMetrics(
                    id = c.id,
                    name = c.name,
                    shortCode = c.shortCode,
                    totalRevenue = acc.totalRevenue,
                    totalCosts = acc.totalCosts,
                    netProfit = net,
                    profitMarginPercent = if (acc.totalRevenue > 0L) (net.toDouble() / acc.totalRevenue) * 100.0 else 0.0,
                    avgBidCompensation = if (acc.bidsSubmitted > 0) acc.bidCompSum / acc.bidsSubmitted else 0L,
                    avgPricePerKm = if (acc.bidVlKmSum > 0L) acc.bidCompSum.toDouble() / acc.bidVlKmSum else 0.0,
                    avgCostPerKm = if (acc.operatedVlKm > 0L) acc.totalCosts.toDouble() / acc.operatedVlKm else 0.0,
                    bidWinRatePercent = if (acc.bidsSubmitted > 0) (acc.wins.toDouble() / acc.bidsSubmitted) * 100.0 else 0.0,
                    contractsWon = acc.wins,
                    tendersRejected = acc.rejected,
                    avgFleetUtilizationPercent = if (acc.utilizationSamples > 0) acc.utilizationSum / acc.utilizationSamples else 0.0,
                    lossMakingContracts = acc.lossMakingContracts,
                    endingCash = st.cash,
                    endingWealth = st.totalWealth,
                    endingDebt = st.debt,
                    wealthHistory = acc.wealthHistory.toList(),
                    cashHistory = acc.cashHistory.toList(),
                    isBankrupt = st.isBankrupt
                )
            )
        }

        return ScenarioReport(
            scenarioName = scenarioName,
            rounds = rounds,
            seed = seed,
            entities = entityList,
            totalTendersResolved = totalTendersResolved,
            totalCancelledTenders = totalCancelledTenders,
            checkpointRounds = checkpoints
        )
    }

    private fun evaluateSimulatedPlayerBid(
        tender: RouteTender,
        route: RailwayRoute,
        round: Int,
        playerCash: Long,
        playerLoans: List<BankLoan>,
        playerUnits: List<SimPlayerUnit>,
        playerContracts: List<ActiveContract>,
        market: AiMarketEnvironment,
        rng: Random
    ): Pair<TenderBid, Int>? {
        if (playerCash < 60_000L) return null
        if (playerContracts.size >= 12) return null // Rozumné operační maximum středního dopravce

        // Výběr ekonomické soupravy z katalogu pro danou trať
        val req = tender.requirements
        val leadCandidates = TrainCatalog.allSpecs.filter {
            it.canLeadTrain &&
                (req.requiredTraction == TractionType.ELECTRIC || it.traction == TractionType.DIESEL) &&
                (!req.requiresEtcs || it.hasEtcsDefault || it.canRetrofitEtcs)
        }
        val chosenSpecs = selectBestSpecsForPlayer(leadCandidates, route, req) ?: return null
        val plan = TenderCostEstimateCalculator.calculateTrainPlan(route, req)
        val leadSpec = chosenSpecs.first()
        val freeMatchingCount = playerUnits.count {
            it.assignedRouteId == null && it.specId == leadSpec.id && (!req.requiresEtcs || it.hasEtcs)
        }
        val toBuy = (plan.neededSetsCount - freeMatchingCount).coerceAtLeast(0)
        val unitCapex = chosenSpecs.sumOf { it.purchaseCost } +
            if (req.requiresEtcs && !leadSpec.hasEtcsDefault && leadSpec.canRetrofitEtcs) 350_000L else 0L
        val neededCapex = toBuy * unitCapex
        val loanHeadroom = if (playerLoans.size < 3) {
            (5_200_000L - playerLoans.sumOf { it.roundRepayment * it.roundsRemaining }).coerceAtLeast(0L)
        } else 0L
        if (neededCapex > (playerCash - 150_000L) + loanHeadroom) {
            return null
        }

        val est = TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = req,
            marketConditions = tender.marketConditions,
            bidCompensationPerRound = (route.subsidyPerVlKm * route.roundVlKm).toLong(),
            fuelPrices = market.fuelPrices,
            proposedVehicleSpecIds = chosenSpecs.map { it.id },
            demandMultiplier = market.demandMultiplier
        )

        val scaledCost = (est.totalOperatingCosts * market.operatingCostMultiplier).roundToLong() +
            ((plan.neededSetsCount * unitCapex) / 48.0).roundToLong()
        val marginTarget = (0.058 - (market.priceWarIntensity * 0.025) - (market.strongCompetitionBias * 0.015) +
            rng.nextDouble(-0.008, 0.008)).coerceIn(0.025, 0.12)
        val scaledTicketRev = est.ticketRevenue
        val targetGross = (scaledCost * (1.0 + marginTarget)).roundToLong()
        val benchmarkComp = (route.subsidyPerVlKm * est.vlKmPerRound).coerceAtLeast(35_000.0)
        val costRecoveryNeed = targetGross - (scaledTicketRev * 0.94).roundToLong()
        val costAnchor = (scaledCost * (0.58 + marginTarget * 2.2) - scaledTicketRev * 0.40)
            .coerceAtLeast(est.vlKmPerRound * 8.0)
        val psoShare = (0.78 + (marginTarget * 2.0) - (market.strongCompetitionBias * 0.08) - (market.priceWarIntensity * 0.14))
            .coerceIn(0.60, 1.30)
        val commercialPsoComp = ((costAnchor * 0.55) + (benchmarkComp * psoShare * 0.45)).roundToLong()
        val minComp = max((est.vlKmPerRound * 2.0).roundToLong(), 1_000L)
        val reqComp = maxOf(costRecoveryNeed, commercialPsoComp, minComp)

        val authorityMax = (benchmarkComp * market.maxAuthoritySubsidyMultiplier).roundToLong()
        if (reqComp > authorityMax) return null

        val bid = TenderBid(
            id = "bid_${tender.id}_player",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = "Hráč",
            requestedCompensationPerRound = reqComp,
            ticketPrice = route.ticketPrice,
            plannedTrainSetsCount = plan.neededSetsCount,
            carsPerSet = chosenSpecs.size,
            roundSubmitted = round,
            isPlayerBid = true,
            proposedVehicleSpecIds = if (chosenSpecs.size > 1) listOf(chosenSpecs.first().id, chosenSpecs[1].id) else listOf(chosenSpecs.first().id),
            proposedVehicleNames = listOf(chosenSpecs.first().modelName),
            requestedCompensationPerVlKm = reqComp.toDouble() / est.vlKmPerRound.coerceAtLeast(1)
        )
        return Pair(bid, plan.neededSetsCount)
    }

    private fun selectBestSpecsForPlayer(
        leads: List<TrainSpecification>,
        route: RailwayRoute,
        req: TenderRequirements
    ): List<TrainSpecification>? {
        val cars = TrainCatalog.allSpecs.filter { it.isPassengerCar }
        var best: List<TrainSpecification>? = null
        var bestScore = Double.MAX_VALUE
        for (lead in leads) {
            if (lead.kind == VehicleKind.UNIT) {
                if (lead.seats >= req.requiredCapacityPerTrain && (!req.requiresLowFloor || lead.isLowFloor)) {
                    val s = lead.purchaseCost / 48.0 + lead.maintenancePerKm * route.distanceKm
                    if (s < bestScore) {
                        bestScore = s
                        best = listOf(lead)
                    }
                } else if (lead.traction == TractionType.DIESEL) {
                    val btax = cars.firstOrNull { it.id == "spec_btax" }
                    if (btax != null && lead.seats + btax.seats >= req.requiredCapacityPerTrain && (!req.requiresLowFloor || lead.isLowFloor)) {
                        val specs = listOf(lead, btax)
                        val s = specs.sumOf { it.purchaseCost } / 48.0 + specs.sumOf { it.maintenancePerKm } * route.distanceKm
                        if (s < bestScore) {
                            bestScore = s
                            best = specs
                        }
                    }
                }
            } else {
                for (car in cars) {
                    val n = ceil(req.requiredCapacityPerTrain.toDouble() / car.seats.coerceAtLeast(1)).toInt().coerceIn(1, 5)
                    if (n * car.seats >= req.requiredCapacityPerTrain && (!req.requiresLowFloor || car.isLowFloor)) {
                        val specs = listOf(lead) + List(n) { car }
                        val s = specs.sumOf { it.purchaseCost } / 48.0 + specs.sumOf { it.maintenancePerKm } * route.distanceKm
                        if (s < bestScore) {
                            bestScore = s
                            best = specs
                        }
                    }
                }
            }
        }
        return best
    }

    private fun printScenarioReport(report: ScenarioReport) {
        println()
        println("================================================================================================================")
        println("SCÉNÁŘ: ${report.scenarioName} | Kol: ${report.rounds} | Seed: ${report.seed} | Uzavřeno tendrů: ${report.totalTendersResolved} (Zrušeno: ${report.totalCancelledTenders})")
        println("================================================================================================================")
        println(
            String.format(
                Locale.US,
                "%-6s | %11s | %11s | %10s | %6s | %9s | %6s | %6s | %6s | %4s | %4s | %6s | %4s | %11s | %11s | %9s",
                "Kód", "Tržby(kKč)", "Nákl(kKč)", "Zisk(kKč)", "Marže%", "PrůmNab(k)", "Kč/km", "Nák/km", "Úsp%", "Vyhr", "Odm", "Vytíž%", "Ztrát", "Hotov(kKč)", "Majet(kKč)", "Dluh(kKč)"
            )
        )
        println("-".repeat(156))
        report.entities.forEach { e ->
            println(
                String.format(
                    Locale.US,
                    "%-6s | %11d | %11d | %10d | %6.1f | %9d | %6.1f | %6.1f | %6.1f | %4d | %4d | %6.1f | %4d | %11d | %11d | %9d",
                    e.shortCode,
                    e.totalRevenue / 1_000L,
                    e.totalCosts / 1_000L,
                    e.netProfit / 1_000L,
                    e.profitMarginPercent,
                    e.avgBidCompensation / 1_000L,
                    e.avgPricePerKm,
                    e.avgCostPerKm,
                    e.bidWinRatePercent,
                    e.contractsWon,
                    e.tendersRejected,
                    e.avgFleetUtilizationPercent,
                    e.lossMakingContracts,
                    e.endingCash / 1_000L,
                    e.endingWealth / 1_000L,
                    e.endingDebt / 1_000L
                )
            )
        }
        println()
        println("Vývoj majetku (mil. Kč) v uzlech kol ${report.checkpointRounds.joinToString(", ")}:")
        val maxWealth = report.entities.flatMap { it.wealthHistory }.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        report.entities.forEach { e ->
            val lastW = e.wealthHistory.lastOrNull() ?: 0L
            val bars = ((lastW.coerceAtLeast(0L).toDouble() / maxWealth) * 24).roundToInt().coerceIn(0, 24)
            val barStr = "#".repeat(bars).padEnd(24, '.')
            val seriesStr = e.wealthHistory.joinToString(" -> ") { String.format(Locale.US, "%.1fM", it / 1_000_000.0) }
            println(String.format(Locale.US, "  %-5s [%s] %s", e.shortCode, barStr, seriesStr))
        }
    }

    @Test
    fun scenario01To08_Mandatory100RoundSimulations() {
        val distressMap = mapOf(
            "carrier_bj" to AiCarrierProfileCatalog.createInitialAiStates()["carrier_bj"]!!.copy(
                cash = 2_400_000L,
                debt = 14_000_000L,
                consecutiveLossRounds = 3
            ),
            "carrier_vmv" to AiCarrierProfileCatalog.createInitialAiStates()["carrier_vmv"]!!.copy(
                cash = 1_600_000L,
                debt = 10_500_000L,
                consecutiveLossRounds = 3
            )
        )

        val scenarios = listOf(
            runEconomicScenario("1. Běžná ekonomická situace", 100, 1001L, AiMarketEnvironment()),
            runEconomicScenario("2. Silná konkurence", 100, 1002L, AiMarketEnvironment(strongCompetitionBias = 0.95)),
            runEconomicScenario("3. Nízká poptávka", 100, 1003L, AiMarketEnvironment(demandMultiplier = 0.65)),
            runEconomicScenario("4. Vysoká poptávka", 100, 1004L, AiMarketEnvironment(demandMultiplier = 1.35)),
            runEconomicScenario("5. Nedostatek vozidel", 100, 1005L, AiMarketEnvironment(fleetCapacityMultiplier = 0.55)),
            runEconomicScenario(
                "6. Růst provozních nákladů",
                100,
                1006L,
                AiMarketEnvironment(
                    operatingCostMultiplier = 1.85,
                    fuelPrices = FuelPrices(dieselPerLiter = 68.0, electricityPerMWh = 7800.0)
                )
            ),
            runEconomicScenario(
                "7. Finanční problémy AI",
                100,
                1007L,
                AiMarketEnvironment(),
                aiDistressOverride = distressMap
            ),
            runEconomicScenario(
                "8. Agresivní cenová válka",
                100,
                1008L,
                AiMarketEnvironment(priceWarIntensity = 0.90, strongCompetitionBias = 0.85)
            )
        )

        scenarios.forEach { report ->
            printScenarioReport(report)
            assertEquals(7, report.entities.size)
            assertTrue("Scénář ${report.scenarioName} musí vyřešit tendry", report.totalTendersResolved >= 70)
            report.entities.forEach { e ->
                assertFalse("Žádné NaN v marži (${e.shortCode})", e.profitMarginPercent.isNaN())
                assertFalse("Žádné NaN v Kč/km (${e.shortCode})", e.avgPricePerKm.isNaN())
                assertTrue("Žádný celočíselný přetok majetku (${e.shortCode})", e.endingWealth < 50_000_000_000L)
            }
        }

        val normal = scenarios[0]
        val highComp = scenarios[1]
        val lowDemand = scenarios[2]
        val highDemand = scenarios[3]
        val shortage = scenarios[4]
        val costSpike = scenarios[5]
        val priceWar = scenarios[7]

        // Strukturální ekonomické invarianty
        val totalRejectedNormal = normal.entities.sumOf { it.tendersRejected }
        val totalRejectedCostSpike = costSpike.entities.sumOf { it.tendersRejected }
        val totalRejectedShortage = shortage.entities.sumOf { it.tendersRejected }
        assertTrue(
            "Při růstu provozních nákladů musí AI častěji odmítat zakázky ($totalRejectedCostSpike vs $totalRejectedNormal)",
            totalRejectedCostSpike > totalRejectedNormal
        )
        assertTrue(
            "Při nedostatku vozidel musí růst počet odmítnutých tendrů ($totalRejectedShortage vs $totalRejectedNormal)",
            totalRejectedShortage > totalRejectedNormal
        )

        val avgMarginNormalAi = normal.entities.filter { it.id != "player" }.map { it.profitMarginPercent }.average()
        val avgMarginWarAi = priceWar.entities.filter { it.id != "player" }.map { it.profitMarginPercent }.average()
        assertTrue(
            "Cenová válka musí stlačit průměrnou marži AI oproti běžné situaci ($avgMarginWarAi vs $avgMarginNormalAi)",
            avgMarginWarAi < avgMarginNormalAi
        )

        val playerNormal = normal.entities.first { it.id == "player" }
        assertTrue("Hráč nesmí vyhrát 100 % ani 0 % tendrů", playerNormal.contractsWon in 5..(normal.totalTendersResolved - 20))
        assertTrue("Vysoká poptávka musí přinést vyšší celkové tržby než nízká poptávka",
            highDemand.entities.sumOf { it.totalRevenue } > lowDemand.entities.sumOf { it.totalRevenue }
        )
        val avgMarginHighComp = highComp.entities.filter { it.id != "player" }.map { it.profitMarginPercent }.average()
        assertTrue("Silná konkurence nesmí vést k záporné agregované ziskovosti AI", avgMarginHighComp > 0.0)
    }

    @Test
    fun scenario09_MultiSeedAndInitialConditionsSensitivity() {
        val seeds = listOf(42L, 1337L, 9001L)
        val reports = seeds.map { s ->
            runEconomicScenario("Citlivost Seed=$s (Běžný trh)", 100, s, AiMarketEnvironment())
        } + listOf(
            runEconomicScenario("Citlivost Nižší kapitál (0.5x)", 100, 42L, AiMarketEnvironment(), initialCashScale = 0.5),
            runEconomicScenario("Citlivost Vyšší kapitál (1.6x)", 100, 42L, AiMarketEnvironment(), initialCashScale = 1.6)
        )

        reports.forEach { r ->
            printScenarioReport(r)
            val totalWon = r.entities.sumOf { it.contractsWon }
            assertTrue("V každém seedu musí být rozděleny zakázky", totalWon > 50)
        }
    }

    @Test
    fun scenario10_LongTerm500RoundEnduranceSimulation() {
        val endurance = runEconomicScenario(
            scenarioName = "10. Dlouhodobá 500kolová stabilizační simulace (s tržními cykly)",
            rounds = 500,
            seed = 2027L,
            baseMarket = AiMarketEnvironment(),
            dynamicCycle = true
        )
        printScenarioReport(endurance)

        assertTrue("V 500kolech musí proběhnout > 400 soutěží", endurance.totalTendersResolved >= 400)
        val activeCarriers = endurance.entities.count { !it.isBankrupt && it.contractsWon > 0 }
        assertTrue("Po 500 kolech musí přežít a soutěžit minimálně 5 ze 7 dopravců", activeCarriers >= 5)

        val nd = endurance.entities.first { it.id == "carrier_nd" }
        val slz = endurance.entities.first { it.id == "carrier_slz" }
        val lri = endurance.entities.first { it.id == "carrier_lri" }
        assertTrue("Osobnosti si musí zachovat odlišné průměrné nabídkové ceny na km",
            nd.avgPricePerKm != lri.avgPricePerKm || slz.avgPricePerKm != lri.avgPricePerKm
        )
    }
}
