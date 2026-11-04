package com.example.dopravce.engine.economy

import com.example.dopravce.model.*
import com.example.dopravce.model.route.*
import java.util.Random

/**
 * Engine pro vyhodnocování výběrových řízení na linky.
 * Hráč soutěží s AI dopravci ze žebříčku (CarrierCatalog).
 */
object TenderEvaluationEngine {

    /**
     * Konfigurace hodnoticích vah objednatele.
     */
    data class EvaluationWeights(
        val compensationWeight: Double = 0.50, // 50 % váha ekonomické výhodnosti pro objednatele
        val qualityAndFleetWeight: Double = 0.20, // 20 % kvalita a kapacita vozidel
        val reputationWeight: Double = 0.15, // 15 % reputace a reference dopravce
        val punctualityCommitmentWeight: Double = 0.15 // 15 % provozní spolehlivost
    )

    /**
     * Detailně ohodnocená nabídka pro animované zobrazení průběhu soutěže.
     */
    data class DetailedScoredBid(
        val bid: TenderBid,
        val carrierShortCode: String,
        val brandColorHex: Long,
        val totalScore: Double,
        val compScore: Double,
        val qualityScore: Double,
        val reputationScore: Double,
        val rank: Int = 1
    )

    /**
     * Vygeneruje realistické nabídky AI dopravců ze žebříčku.
     */
    fun generateAiBids(
        tender: RouteTender,
        route: RailwayRoute,
        currentRound: Int
    ): List<TenderBid> {
        val random = Random((tender.marketConditions.randomSeed * 31 + currentRound).toLong())
        val plan = TenderCostEstimateCalculator.calculateTrainPlan(route, tender.requirements)
        val estimate = TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = tender.requirements,
            marketConditions = tender.marketConditions,
            bidTicketPrice = 60.0,
            bidCompensationPerRound = 150_000L
        )

        // Vybereme 2 až 4 konkurenty z CarrierCatalog podle typu trati
        val candidateCarriers = CarrierCatalog.FICTIONAL_COMPETITORS.filter { carrier ->
            when (route.category) {
                RouteCategory.EXPRESS -> carrier.shortCode in listOf("ND", "BJ", "LRI")
                RouteCategory.FAST -> carrier.shortCode in listOf("ND", "BJ", "VMV", "LRI")
                RouteCategory.SUBURBAN -> carrier.shortCode in listOf("ND", "VMV", "HŠD", "SLŽ")
            }
        }.ifEmpty { CarrierCatalog.FICTIONAL_COMPETITORS.take(2) }

        return candidateCarriers.take(3).map { carrier ->
            // AI marže od 3% do 12%
            val profitMargin = random.nextDouble(0.03, 0.12)
            val baseTicketPrice = when (route.category) {
                RouteCategory.EXPRESS -> random.nextDouble(180.0, 320.0)
                RouteCategory.FAST -> random.nextDouble(90.0, 160.0)
                RouteCategory.SUBURBAN -> random.nextDouble(35.0, 75.0)
            }
            // Objednatel požaduje kompenzaci na pokrytí provozních nákladů minus odhad tržeb
            val estimatedTicketRev = estimate.estimatedPassengers * baseTicketPrice
            val targetGrossRevenue = estimate.totalOperatingCosts * (1.0 + profitMargin)
            val aiCompensation = (targetGrossRevenue - estimatedTicketRev).toLong().coerceAtLeast(30_000L)

            TenderBid(
                id = "bid_${tender.id}_${carrier.id}",
                tenderId = tender.id,
                carrierId = carrier.id,
                carrierName = carrier.name,
                requestedCompensationPerRound = aiCompensation,
                ticketPrice = baseTicketPrice,
                plannedTrainSetsCount = plan.neededSetsCount,
                carsPerSet = plan.carsPerSet,
                roundSubmitted = tender.roundAnnounced,
                isPlayerBid = false
            )
        }
    }

    /**
     * Vyhodnotí všechny podané nabídky a určí vítěze soutěže.
     * Vrací vítěznou nabídku nebo null, pokud nikdo nesplnil podmínky.
     */
    fun evaluateTender(
        tender: RouteTender,
        route: RailwayRoute,
        allBids: List<TenderBid>,
        playerState: GameState,
        weights: EvaluationWeights = EvaluationWeights()
    ): TenderBid? {
        val validBids = allBids.filter { bid ->
            if (bid.isPlayerBid) {
                // Kontrola technické způsobilosti hráče:
                // Má licenci od Drážního úřadu?
                if (!playerState.hasTransportLicense) return@filter false
                // Má hráč finance na případnou kauci?
                if (playerState.money < 0) return@filter false
                // Zda má v depu alespoň 1 vozidlo odpovídající trakce (nebo možnost nakoupit)
                val matchingTraction = playerState.ownedTrains.any { t ->
                    val spec = TrainCatalog.getById(t.specId)
                    spec.canLeadTrain && (tender.requirements.requiredTraction == TractionType.DIESEL || spec.traction == TractionType.ELECTRIC)
                }
                matchingTraction || playerState.ownedTrains.isEmpty() || playerState.money >= 500_000L
            } else {
                true // AI splňuje výchozí předpoklady
            }
        }

        if (validBids.isEmpty()) return null

        val minCompensation = validBids.minOf { it.requestedCompensationPerRound }.coerceAtLeast(1L)

        // Skórování nabídek
        val scoredBids = validBids.map { bid ->
            // 1. Finanční skóre (čím nižší kompenzace, tím vyšší body): 0..100
            val compRatio = minCompensation.toDouble() / bid.requestedCompensationPerRound.coerceAtLeast(1L).toDouble()
            val compScore = (compRatio * 100.0).coerceIn(0.0, 100.0)

            // 2. Reputace dopravce
            val reputation = if (bid.isPlayerBid) {
                playerState.reputation.toDouble()
            } else {
                val carrier = CarrierCatalog.FICTIONAL_COMPETITORS.find { it.id == bid.carrierId }
                carrier?.baseReputation?.toDouble() ?: 70.0
            }

            // 3. Kvalita plánu a kapacita
            val qualityScore = if (bid.plannedTrainSetsCount >= 2) 90.0 else 75.0

            // 4. Dochvilnost
            val punctualityScore = tender.marketConditions.basePunctualityPercent.toDouble()

            val totalScore = (compScore * weights.compensationWeight) +
                    (qualityScore * weights.qualityAndFleetWeight) +
                    (reputation * weights.reputationWeight) +
                    (punctualityScore * weights.punctualityCommitmentWeight)

            Pair(bid, totalScore)
        }

        return scoredBids.maxByOrNull { it.second }?.first
    }

    /**
     * Vrátí kompletní seřazený žebříček všech nabídek včetně detailního rozpadu bodů pro animaci v UI.
     */
    fun getDetailedScoredBids(
        tender: RouteTender,
        route: RailwayRoute,
        allBids: List<TenderBid>,
        playerState: GameState,
        weights: EvaluationWeights = EvaluationWeights()
    ): List<DetailedScoredBid> {
        val validBids = allBids.filter { bid ->
            if (bid.isPlayerBid) {
                if (!playerState.hasTransportLicense) return@filter false
                if (playerState.money < 0) return@filter false
                true
            } else {
                true
            }
        }
        if (validBids.isEmpty()) return emptyList()

        val minCompensation = validBids.minOf { it.requestedCompensationPerRound }.coerceAtLeast(1L)
        val list = validBids.map { bid ->
            val compRatio = minCompensation.toDouble() / bid.requestedCompensationPerRound.coerceAtLeast(1L).toDouble()
            val compScore = (compRatio * 100.0).coerceIn(0.0, 100.0)

            val (carrierCode, brandColor, reputation) = if (bid.isPlayerBid) {
                Triple(
                    playerState.companyName.take(3).uppercase().ifEmpty { "VÁS" },
                    0xFF059669L,
                    playerState.reputation.toDouble()
                )
            } else {
                val carrier = CarrierCatalog.FICTIONAL_COMPETITORS.find { it.id == bid.carrierId }
                Triple(
                    carrier?.shortCode ?: "AI",
                    carrier?.brandColorHex ?: 0xFF475569L,
                    carrier?.baseReputation?.toDouble() ?: 70.0
                )
            }

            val qualityScore = if (bid.plannedTrainSetsCount >= 2) 90.0 else 75.0
            val punctualityScore = tender.marketConditions.basePunctualityPercent.toDouble()

            val totalScore = (compScore * weights.compensationWeight) +
                    (qualityScore * weights.qualityAndFleetWeight) +
                    (reputation * weights.reputationWeight) +
                    (punctualityScore * weights.punctualityCommitmentWeight)

            DetailedScoredBid(
                bid = bid,
                carrierShortCode = carrierCode,
                brandColorHex = brandColor,
                totalScore = totalScore,
                compScore = compScore,
                qualityScore = qualityScore,
                reputationScore = reputation
            )
        }.sortedByDescending { it.totalScore }

        return list.mapIndexed { index, item ->
            item.copy(rank = index + 1)
        }
    }

    /**
     * Určí příslušného objednatele (kraj nebo MD ČR) podle kategorie a trasy linky.
     */
    fun determineAuthority(route: RailwayRoute): String {
        return when (route.category) {
            RouteCategory.EXPRESS, RouteCategory.FAST -> "Ministerstvo dopravy ČR"
            RouteCategory.SUBURBAN -> {
                val fullText = "${route.code} ${route.name} ${route.fromStation} ${route.toStation}"
                when {
                    listOf("Praha", "Středočesk", "Kralupy", "Benešov", "Beroun", "Kladno", "Rakovník", "Kolín", "Nymburk", "Kutná Hora", "Čáslav", "Poděbrady", "Všetaty", "Mělník", "Turnov", "Mladá Boleslav").any { fullText.contains(it, ignoreCase = true) } -> "Středočeský kraj (IDSK)"
                    listOf("Brno", "Znojmo", "Břeclav", "Hodonín", "Kyjov", "Tišnov", "Vyškov", "Blansko", "Křenovice", "Židlochovice").any { fullText.contains(it, ignoreCase = true) } -> "Jihomoravský kraj (IDS JMK)"
                    listOf("Ostrava", "Opava", "Karviná", "Havířov", "Frýdek", "Třinec", "Bohumín", "Krnov", "Jeseník", "Studénka", "Mošnov").any { fullText.contains(it, ignoreCase = true) } -> "Moravskoslezský kraj (ODIS)"
                    listOf("Plzeň", "Klatovy", "Domažlice", "Tachov", "Rokycany", "Železná Ruda", "Horažďovice", "Sušice").any { fullText.contains(it, ignoreCase = true) } -> "Plzeňský kraj (IDPK)"
                    listOf("Ústí", "Děčín", "Teplice", "Most", "Chomutov", "Louny", "Litoměřice", "Lovosice", "Žatec", "Roudnice").any { fullText.contains(it, ignoreCase = true) } -> "Ústecký kraj (DÚK)"
                    listOf("Hradec", "Pardubice", "Trutnov", "Náchod", "Jičín", "Chrudim", "Letohrad", "Ústí nad Orlicí").any { fullText.contains(it, ignoreCase = true) } -> "Královéhradecký a Pardubický kraj (IREDO)"
                    listOf("Liberec", "Česká Lípa", "Jablonec", "Tanvald", "Semily", "Harrachov").any { fullText.contains(it, ignoreCase = true) } -> "Liberecký kraj (IDOL)"
                    listOf("České Budějovice", "Tábor", "Písek", "Strakonice", "Jindřichův Hradec", "Vimperk", "Volary").any { fullText.contains(it, ignoreCase = true) } -> "Jihočeský kraj (JIKORD)"
                    listOf("Olomouc", "Prostějov", "Přerov", "Šumperk", "Zábřeh", "Uničov", "Hanušovice").any { fullText.contains(it, ignoreCase = true) } -> "Olomoucký kraj (IDSOK)"
                    listOf("Zlín", "Kroměříž", "Uherské Hradiště", "Vsetín", "Valašské Meziříčí", "Bylnice").any { fullText.contains(it, ignoreCase = true) } -> "Zlínský kraj (IDZK)"
                    listOf("Jihlava", "Havlíčkův Brod", "Třebíč", "Žďár", "Nové Město", "Pelhřimov").any { fullText.contains(it, ignoreCase = true) } -> "Kraj Vysočina (VDV)"
                    else -> "Krajský úřad dopravy"
                }
            }
        }
    }

    /**
     * Vytvoří novou instanci soutěže pro zadanou linku a kolo.
     */
    fun generateTenderForRoute(route: RailwayRoute, round: Int): RouteTender {
        val pairs = (route.dailyTrips / 2).coerceIn(4, 16)
        val contractRounds = when (route.category) {
            RouteCategory.SUBURBAN -> 5
            RouteCategory.FAST -> 6
            RouteCategory.EXPRESS -> 7
        }
        val req = TenderRequirements(
            dailyTrainPairs = pairs,
            requiredCapacityPerTrain = route.requiredCapacity,
            contractRounds = contractRounds,
            requiresNewVehicles = route.requiresLowFloor && round >= 4,
            requiredTraction = route.traction,
            requiresEtcs = route.requiresEtcs,
            requiresLowFloor = route.requiresLowFloor,
            minRequiredPunctualityPercent = when (route.category) {
                RouteCategory.EXPRESS -> 88
                RouteCategory.FAST -> 85
                RouteCategory.SUBURBAN -> 82
            }
        )
        val seed = (route.id.hashCode() * 31 + round)
        val cond = TenderMarketConditions(
            minOccupancyPercent = when (route.category) {
                RouteCategory.EXPRESS -> 50
                RouteCategory.FAST -> 45
                RouteCategory.SUBURBAN -> 40
            },
            maxOccupancyPercent = when (route.category) {
                RouteCategory.EXPRESS -> 85
                RouteCategory.FAST -> 80
                RouteCategory.SUBURBAN -> 75
            },
            basePunctualityPercent = when (route.category) {
                RouteCategory.EXPRESS -> 93
                RouteCategory.FAST -> 91
                RouteCategory.SUBURBAN -> 89
            },
            randomSeed = seed
        )
        return RouteTender(
            id = "tender_${route.id}_r${round}",
            routeId = route.id,
            authorityName = determineAuthority(route),
            requirements = req,
            marketConditions = cond,
            tariffYear = 2027,
            status = TenderStatus.OPEN,
            roundAnnounced = round,
            roundDeadline = round + 1
        )
    }

    /**
     * Doplní nabídku otevřených soutěží až do limitu targetCount (výchozí 6).
     */
    fun replenishAvailableTenders(
        currentTenders: List<RouteTender>,
        activeContractRouteIds: Set<String>,
        allRoutes: List<RailwayRoute>,
        currentRound: Int,
        targetCount: Int = 6,
        competitorContractRouteIds: Set<String> = emptySet()
    ): List<RouteTender> {
        val openTenders = currentTenders.filter { it.status == TenderStatus.OPEN }
        if (openTenders.size >= targetCount) {
            return openTenders.take(targetCount)
        }
        val needed = targetCount - openTenders.size
        val existingRouteIds = (openTenders.map { it.routeId } + activeContractRouteIds + competitorContractRouteIds).toSet()

        val candidateRoutes = allRoutes.filter { r ->
            !existingRouteIds.contains(r.id) && currentRound >= r.unlockRound
        }

        val sRoutes = candidateRoutes.filter { it.category == RouteCategory.SUBURBAN }
        val rRoutes = candidateRoutes.filter { it.category == RouteCategory.FAST }
        val exRoutes = candidateRoutes.filter { it.category == RouteCategory.EXPRESS }

        val picked = mutableListOf<RailwayRoute>()
        val roundRandom = kotlin.random.Random(currentRound * 1009 + currentTenders.size)

        val pools = listOf(sRoutes, rRoutes, exRoutes).filter { it.isNotEmpty() }
        var poolIdx = 0
        while (picked.size < needed && pools.isNotEmpty() && poolIdx < 40) {
            val pool = pools[poolIdx % pools.size].filter { r -> !picked.contains(r) }
            if (pool.isNotEmpty()) {
                val chosen = pool[roundRandom.nextInt(pool.size)]
                picked.add(chosen)
            }
            poolIdx++
        }

        val newTenders = picked.map { route ->
            generateTenderForRoute(route, currentRound)
        }

        return openTenders + newTenders
    }
}

