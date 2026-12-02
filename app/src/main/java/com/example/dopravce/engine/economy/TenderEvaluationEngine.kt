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
     * Nezpůsobilá nabídka vyřazená z výběrového řízení pro nesplnění kvalifikačních podmínek.
     */
    data class IneligibleBid(
        val bid: TenderBid,
        val carrierShortCode: String,
        val brandColorHex: Long,
        val reason: String
    )

    /**
     * Kompletní výsledek vyhodnocení výběrového řízení objednatelem.
     */
    data class TenderEvaluationResult(
        val eligibleBids: List<DetailedScoredBid>,
        val ineligibleBids: List<IneligibleBid>,
        val winner: DetailedScoredBid?
    ) {
        val winningBid: TenderBid? get() = winner?.bid
    }

    /**
     * Vygeneruje racionální nabídky AI dopravců podle ekonomiky zakázky a stavu dopravců.
     * Zachovává původní signaturu pro zpětnou kompatibilitu.
     */
    fun generateAiBids(
        tender: RouteTender,
        route: RailwayRoute,
        currentRound: Int
    ): List<TenderBid> {
        return generateAiBids(
            tender = tender,
            route = route,
            currentRound = currentRound,
            aiStates = emptyMap(),
            market = AiMarketEnvironment(),
            activeCompetitorContracts = emptyList()
        )
    }

    /**
     * Plná verze generátoru AI nabídek zohledňující dynamický stav dopravců a tržní prostředí.
     * Vybírá nabídky bez zkreslení pořadím v katalogu (žádné pevné .take(3)) a bez driftu RNG podle aktuálního kola.
     */
    fun generateAiBids(
        tender: RouteTender,
        route: RailwayRoute,
        @Suppress("UNUSED_PARAMETER") currentRound: Int,
        aiStates: Map<String, AiCarrierState> = emptyMap(),
        market: AiMarketEnvironment = AiMarketEnvironment(),
        activeCompetitorContracts: List<CompetitorContract> = emptyList(),
        maxBidders: Int = 4
    ): List<TenderBid> {
        val decisions = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
            tender = tender,
            route = route,
            aiStates = aiStates,
            market = market,
            activeCompetitorContracts = activeCompetitorContracts
        )
        val acceptedBids = decisions.filterIsInstance<AiBidDecision.Accepted>().map { it.bid }
        if (acceptedBids.size <= maxBidders) return acceptedBids

        // Deterministický výběr podle seedu vyhlášení tendru (nikdy nezávisí na tom, kdy UI dialog otevřeme)
        val stableRng = kotlin.random.Random((tender.marketConditions.randomSeed.toLong() * 31L) + tender.roundAnnounced.toLong())
        return acceptedBids.shuffled(stableRng).take(maxBidders)
    }

    /**
     * Centrální vícekriteriální engine hodnocení výběrových řízení.
     * Posuzuje hráče i AI dopravce symetricky a vrací seznam způsobilých i nezpůsobilých nabídek.
     */
    fun evaluateTenderComprehensively(
        tender: RouteTender,
        route: RailwayRoute,
        allBids: List<TenderBid>,
        playerState: GameState,
        weights: EvaluationWeights = EvaluationWeights(),
        aiStates: Map<String, AiCarrierState> = playerState.aiCarrierStates
    ): TenderEvaluationResult {
        val ineligibleBids = mutableListOf<IneligibleBid>()
        val candidateBids = mutableListOf<TenderBid>()

        for (bid in allBids) {
            val (carrierCode, brandColor) = if (bid.isPlayerBid) {
                Pair(
                    playerState.companyName.take(3).uppercase().ifEmpty { "VÁS" },
                    0xFF059669L
                )
            } else {
                val carrier = CarrierCatalog.FICTIONAL_COMPETITORS.find { it.id == bid.carrierId }
                Pair(
                    carrier?.shortCode ?: "AI",
                    carrier?.brandColorHex ?: 0xFF475569L
                )
            }

            if (bid.isPlayerBid) {
                // 1. Kontrola Licence k provozování drážní dopravy od Drážního úřadu
                if (!playerState.hasTransportLicense) {
                    ineligibleBids.add(
                        IneligibleBid(
                            bid = bid,
                            carrierShortCode = carrierCode,
                            brandColorHex = brandColor,
                            reason = "Dopravce nemá platnou Licenci od Drážního úřadu."
                        )
                    )
                    continue
                }

                // 2. Kontrola solventnosti dopravce (nesmí mít záporný zůstatek)
                if (playerState.money < 0) {
                    ineligibleBids.add(
                        IneligibleBid(
                            bid = bid,
                            carrierShortCode = carrierCode,
                            brandColorHex = brandColor,
                            reason = "Dopravce je v platební neschopnosti (záporný účet)."
                        )
                    )
                    continue
                }

                // 3. Kontrola technické způsobilosti a trakce napříč všemi navrženými soupravami
                val playerConsists = bid.resolveConsists()
                if (playerConsists.isNotEmpty()) {
                    val isNonElectrifiedRoute = route.traction == TractionType.DIESEL
                    val hasIncompatibleSet = playerConsists.any { setSpecIds ->
                        val setSpecs = setSpecIds.map { TrainCatalog.getById(it) }
                        val leadSpecs = setSpecs.filter { it.canLeadTrain }
                        leadSpecs.isNotEmpty() && leadSpecs.all { it.traction == TractionType.ELECTRIC }
                    }

                    if (isNonElectrifiedRoute && hasIncompatibleSet) {
                        ineligibleBids.add(
                            IneligibleBid(
                                bid = bid,
                                carrierShortCode = carrierCode,
                                brandColorHex = brandColor,
                                reason = "Elektrická vozidla nemohou jezdit na neelektrifikované trati."
                            )
                        )
                        continue
                    }
                } else {
                    val hasMatchingTraction = playerState.ownedTrains.any { t ->
                        val spec = TrainCatalog.getById(t.specId)
                        spec.canLeadTrain && (route.traction == TractionType.ELECTRIC || spec.traction == TractionType.DIESEL)
                    }
                    val canAfford = playerState.money >= 500_000L || playerState.ownedTrains.isEmpty()
                    if (!hasMatchingTraction && !canAfford) {
                        ineligibleBids.add(
                            IneligibleBid(
                                bid = bid,
                                carrierShortCode = carrierCode,
                                brandColorHex = brandColor,
                                reason = "V depu není vozidlo odpovídající trakce a chybí finance na pořízení."
                            )
                        )
                        continue
                    }
                }

                candidateBids.add(bid)
            } else {
                // Symetrická kontrola solventnosti a technické trakce i pro AI dopravce
                val aiRuntime = aiStates[bid.carrierId]
                if (aiRuntime != null && (aiRuntime.isBankrupt || aiRuntime.cash < 0L)) {
                    ineligibleBids.add(
                        IneligibleBid(
                            bid = bid,
                            carrierShortCode = carrierCode,
                            brandColorHex = brandColor,
                            reason = "Dopravce je v platební neschopnosti (záporný účet)."
                        )
                    )
                    continue
                }

                val aiConsists = bid.resolveConsists()
                if (aiConsists.isNotEmpty()) {
                    val isNonElectrifiedRoute = route.traction == TractionType.DIESEL
                    val hasIncompatibleSet = aiConsists.any { setSpecIds ->
                        val setSpecs = setSpecIds.map { TrainCatalog.getById(it) }
                        val leadSpecs = setSpecs.filter { it.canLeadTrain }
                        leadSpecs.isNotEmpty() && leadSpecs.all { it.traction == TractionType.ELECTRIC }
                    }
                    if (isNonElectrifiedRoute && hasIncompatibleSet) {
                        ineligibleBids.add(
                            IneligibleBid(
                                bid = bid,
                                carrierShortCode = carrierCode,
                                brandColorHex = brandColor,
                                reason = "Elektrická vozidla nemohou jezdit na neelektrifikované trati."
                            )
                        )
                        continue
                    }
                }

                candidateBids.add(bid)
            }
        }

        if (candidateBids.isEmpty()) {
            return TenderEvaluationResult(
                eligibleBids = emptyList(),
                ineligibleBids = ineligibleBids,
                winner = null
            )
        }

        val minCompensation = candidateBids.minOf { it.requestedCompensationPerRound }.coerceAtLeast(1L)

        val scored = candidateBids.map { bid ->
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
                val liveReputation = aiStates[bid.carrierId]?.reputation ?: carrier?.baseReputation ?: 70
                Triple(
                    carrier?.shortCode ?: "AI",
                    carrier?.brandColorHex ?: 0xFF475569L,
                    liveReputation.toDouble()
                )
            }

            var qualityScore = if (bid.plannedTrainSetsCount >= 2) 85.0 else 75.0
            val bidConsists = bid.resolveConsists()
            if (bidConsists.isNotEmpty()) {
                val consistSpecs = bidConsists.map { setIds -> setIds.map { TrainCatalog.getById(it) } }
                val totalBidSeats = consistSpecs.sumOf { set -> set.sumOf { it.seats } }
                val setCount = consistSpecs.size.coerceAtLeast(1)
                val totalRequiredSeats = tender.requirements.requiredCapacityPerTrain * setCount
                if (totalBidSeats >= totalRequiredSeats) qualityScore += 10.0
                val lowFloorRatio = consistSpecs.count { set -> set.any { it.isLowFloor } }.toDouble() / setCount
                val etcsRatio = consistSpecs.count { set -> set.any { it.hasEtcsDefault } }.toDouble() / setCount
                qualityScore += 5.0 * lowFloorRatio
                qualityScore += 5.0 * etcsRatio
            }
            qualityScore = qualityScore.coerceIn(50.0, 100.0)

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

        val rankedList = scored.mapIndexed { index, item ->
            item.copy(rank = index + 1)
        }

        return TenderEvaluationResult(
            eligibleBids = rankedList,
            ineligibleBids = ineligibleBids,
            winner = rankedList.firstOrNull()
        )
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
        return evaluateTenderComprehensively(tender, route, allBids, playerState, weights).winner?.bid
    }

    /**
     * Vrátí kompletní seřazený žebříček všech způsobilých nabídek včetně detailního rozpadu bodů pro animaci v UI.
     */
    fun getDetailedScoredBids(
        tender: RouteTender,
        route: RailwayRoute,
        allBids: List<TenderBid>,
        playerState: GameState,
        weights: EvaluationWeights = EvaluationWeights()
    ): List<DetailedScoredBid> {
        return evaluateTenderComprehensively(tender, route, allBids, playerState, weights).eligibleBids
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
     * Realistická očekávaná průměrná obsazenost v tendru v rozmezí 30–50 % (průměr vždy pod 50 %)
     * podle druhu linky a základní poptávky tratě.
     */
    fun expectedOccupancyRange(route: RailwayRoute): Pair<Int, Int> {
        return when (route.category) {
            RouteCategory.EXPRESS -> if (route.avgPassengerDemand >= 245) 44 to 50 else 42 to 48
            RouteCategory.FAST -> if (route.avgPassengerDemand >= 150) 38 to 44 else 36 to 42
            RouteCategory.SUBURBAN -> if (route.avgPassengerDemand >= 140) 32 to 38 else 30 to 34
        }
    }

    /**
     * Aktualizuje starší uložené podmínky trhu (> 52 % max / >= 50 % průměr) na nový model 30–50 %.
     */
    fun normalizeLegacyMarketConditions(route: RailwayRoute, mc: TenderMarketConditions): TenderMarketConditions {
        val avg = (mc.minOccupancyPercent + mc.maxOccupancyPercent) / 2.0
        return if (avg >= 50.0 || mc.maxOccupancyPercent > 52) {
            val (minOcc, maxOcc) = expectedOccupancyRange(route)
            mc.copy(minOccupancyPercent = minOcc, maxOccupancyPercent = maxOcc)
        } else {
            mc
        }
    }

    /**
     * Vytvoří novou instanci soutěže pro zadanou linku a kolo.
     */
    fun generateTenderForRoute(route: RailwayRoute, round: Int): RouteTender {
        val pairs = (route.dailyTrips / 2).coerceAtLeast(1)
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
        val (minOcc, maxOcc) = expectedOccupancyRange(route)
        val cond = TenderMarketConditions(
            minOccupancyPercent = minOcc,
            maxOccupancyPercent = maxOcc,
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

