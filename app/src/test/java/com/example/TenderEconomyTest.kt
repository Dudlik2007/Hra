package com.example

import com.example.dopravce.engine.economy.InfrastructureCostCalculator
import com.example.dopravce.engine.economy.TenderCostEstimateCalculator
import com.example.dopravce.engine.economy.TenderEvaluationEngine
import com.example.dopravce.model.*
import com.example.dopravce.model.infrastructure.InfrastructureTariff
import com.example.dopravce.model.route.*
import org.junit.Assert.*
import org.junit.Test

class TenderEconomyTest {

    @Test
    fun testTrainRunsAndKilometersCalculation() {
        val pairs = 8 // 8 párů denně
        val distanceKm = 45 // 45 km trasa
        val req = TenderRequirements(
            dailyTrainPairs = pairs,
            requiredCapacityPerTrain = 160,
            requiredTraction = TractionType.DIESEL
        )

        // 1 kolo = 1 měsíc (30 dní)
        // runsPerDay = 8 * 2 = 16
        // runsPerRound = 16 * 30 = 480
        assertEquals(16, req.runsPerDay)
        assertEquals(480, req.runsPerRound)

        val totalVlKm = req.runsPerRound * distanceKm
        assertEquals(21600, totalVlKm)
    }

    @Test
    fun testOskmRevenueScalingAndCategoryYields() {
        val suburbanRoute = RouteCatalog.ROUTE_S11
        val fastRoute = RouteCatalog.ROUTE_R16
        val expressRoute = RouteCatalog.ROUTE_EX1

        assertEquals(0.75, TenderCostEstimateCalculator.getPlayerOskmYield(RouteCategory.SUBURBAN), 0.001)
        assertEquals(0.80, TenderCostEstimateCalculator.getPlayerOskmYield(RouteCategory.FAST), 0.001)
        assertEquals(0.86, TenderCostEstimateCalculator.getPlayerOskmYield(RouteCategory.EXPRESS), 0.001)
        assertTrue(expressRoute.category.baseOskmYield > fastRoute.category.baseOskmYield)
        assertTrue(fastRoute.category.baseOskmYield > suburbanRoute.category.baseOskmYield)

        val req = TenderRequirements(
            dailyTrainPairs = 6,
            requiredCapacityPerTrain = 120,
            requiredTraction = TractionType.DIESEL
        )
        val lowOccCond = TenderMarketConditions(
            minOccupancyPercent = 24,
            maxOccupancyPercent = 34,
            basePunctualityPercent = 90,
            randomSeed = 42
        )
        val highOccCond = TenderMarketConditions(
            minOccupancyPercent = 42,
            maxOccupancyPercent = 48,
            basePunctualityPercent = 90,
            randomSeed = 42
        )

        val singleCarEstimate = TenderCostEstimateCalculator.calculateEstimate(
            route = suburbanRoute,
            requirements = req,
            marketConditions = highOccCond,
            bidCompensationPerRound = 120_000L,
            proposedVehicleSpecIds = listOf("spec_810") // 55 seats
        )
        val largerConsistEstimate = TenderCostEstimateCalculator.calculateEstimate(
            route = suburbanRoute,
            requirements = req,
            marketConditions = highOccCond,
            bidCompensationPerRound = 120_000L,
            proposedVehicleSpecIds = listOf("spec_810", "spec_btax") // 111 seats
        )
        val lowOccupancyEstimate = TenderCostEstimateCalculator.calculateEstimate(
            route = suburbanRoute,
            requirements = req,
            marketConditions = lowOccCond,
            bidCompensationPerRound = 120_000L,
            proposedVehicleSpecIds = listOf("spec_810", "spec_btax")
        )

        assertTrue("Větší kapacita soupravy musí generovat vyšší přepravní výkon (oskm)", largerConsistEstimate.annualOskm > singleCarEstimate.annualOskm)
        assertTrue("Vyšší průměrná obsazenost musí přinést vyšší tržby z oskm", largerConsistEstimate.ticketRevenue > lowOccupancyEstimate.ticketRevenue)
        assertEquals(largerConsistEstimate.monthlyOskm * 12L, largerConsistEstimate.annualOskm)

        // Ověření realistické průměrné obsazenosti 30–50 % (pod 50 %) podle druhu linky
        val subTender = TenderEvaluationEngine.generateTenderForRoute(suburbanRoute, 1)
        val fastTender = TenderEvaluationEngine.generateTenderForRoute(fastRoute, 1)
        val expTender = TenderEvaluationEngine.generateTenderForRoute(expressRoute, 1)

        val subAvg = (subTender.marketConditions.minOccupancyPercent + subTender.marketConditions.maxOccupancyPercent) / 2.0
        val fastAvg = (fastTender.marketConditions.minOccupancyPercent + fastTender.marketConditions.maxOccupancyPercent) / 2.0
        val expAvg = (expTender.marketConditions.minOccupancyPercent + expTender.marketConditions.maxOccupancyPercent) / 2.0

        assertTrue("Příměstská linka musí mít průměrnou obsazenost v 30..49 % ($subAvg)", subAvg in 30.0..49.9 && subAvg < 50.0)
        assertTrue("Rychlíková linka musí mít průměrnou obsazenost v 30..49 % ($fastAvg)", fastAvg in 30.0..49.9 && fastAvg < 50.0)
        assertTrue("Expresní linka musí mít průměrnou obsazenost v 30..49 % ($expAvg)", expAvg in 30.0..49.9 && expAvg < 50.0)
        assertTrue("Expresní linky mají vyšší obsazenost než rychlíky a ty vyšší než osobní/příměstské", subAvg < fastAvg && fastAvg < expAvg)

        RouteCatalog.allRoutes.forEach { route ->
            val t = TenderEvaluationEngine.generateTenderForRoute(route, 1)
            val mc = t.marketConditions
            val avg = (mc.minOccupancyPercent + mc.maxOccupancyPercent) / 2.0
            assertTrue("${route.code}: min (${mc.minOccupancyPercent}) >= 30", mc.minOccupancyPercent >= 30)
            assertTrue("${route.code}: max (${mc.maxOccupancyPercent}) <= 50", mc.maxOccupancyPercent <= 50)
            assertTrue("${route.code}: avg ($avg) < 50", avg < 50.0)
        }

        val legacyMc = TenderMarketConditions(minOccupancyPercent = 45, maxOccupancyPercent = 80, basePunctualityPercent = 91, randomSeed = 77)
        val normalizedMc = TenderEvaluationEngine.normalizeLegacyMarketConditions(fastRoute, legacyMc)
        assertTrue("Starý rozsah obsazenosti se musí znormalizovat do 30..50 %", normalizedMc.maxOccupancyPercent <= 50 && normalizedMc.minOccupancyPercent >= 30)
    }

    @Test
    fun testInfrastructureCostCalculatorSZ2027Tariff() {
        val route = RouteCatalog.ROUTE_S11
        // Single 810 railcar: weight approx 20 t, 55 seats
        val train810 = OwnedTrainUnit(
            id = "train_1",
            specId = "spec_810",
            customName = "810.001",
            conditionPercent = 90
        )
        val allTrains = listOf(train810)

        val trackCost = InfrastructureCostCalculator.calculateRoundTrackCost(
            route = route,
            assignedUnits = listOf(train810),
            allTrains = allTrains,
            runsPerRound = route.totalRoundTrips
        )

        // SŽ formula: Cv = Cs + CPK > 0
        assertTrue("Poplatek za dopravní cestu SŽ musí být kladný", trackCost > 0L)
        // With ZI = 0.08163, mass ~20t, 3456 km, expected cost is in realistic thousands of CZK
        assertTrue("Poplatek za dopravní cestu musí být v realistickém rozmezí", trackCost in 1_000L..50_000L)
    }

    @Test
    fun testTenderTrainPlanCalculation() {
        val route = RouteCatalog.ROUTE_S11
        val req = TenderRequirements(
            dailyTrainPairs = 8,
            requiredCapacityPerTrain = 150,
            requiredTraction = TractionType.DIESEL
        )

        val plan = TenderCostEstimateCalculator.calculateTrainPlan(route, req)
        assertTrue("Je potřeba alespoň 1 souprava", plan.neededSetsCount >= 1)
        assertTrue("Kapacita soupravy musí splnit nebo překročit požadavek", plan.plannedCapacityPerTrain >= req.requiredCapacityPerTrain)
        assertEquals(plan.neededSetsCount * plan.carsPerSet, plan.totalCarsNeeded)
    }

    @Test
    fun testTenderEvaluationEnginePicksBestBid() {
        val route = RouteCatalog.ROUTE_S11
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 1)

        val playerBid = TenderBid(
            id = "bid_player",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = "Test Rail",
            requestedCompensationPerRound = 90_000L,
            ticketPrice = 45.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = true
        )

        val expensiveAiBid = TenderBid(
            id = "bid_ai_expensive",
            tenderId = tender.id,
            carrierId = "rival_1",
            carrierName = "Národní dráhy",
            requestedCompensationPerRound = 250_000L,
            ticketPrice = 50.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = false
        )

        val state = GameState(
            hasTransportLicense = true,
            money = 500_000L,
            reputation = 85
        )

        val winner = TenderEvaluationEngine.evaluateTender(
            tender = tender,
            route = route,
            allBids = listOf(playerBid, expensiveAiBid),
            playerState = state
        )

        assertNotNull(winner)
        assertEquals("Hráč s nižší kompenzací a dobrou reputací by měl vyhrát", "player", winner?.carrierId)
    }

    @Test
    fun testTenderReplenishmentKeepsTargetCount() {
        val existingTenders = emptyList<RouteTender>()
        val activeRouteIds = setOf(RouteCatalog.ROUTE_S11.id)

        val replenished = TenderEvaluationEngine.replenishAvailableTenders(
            currentTenders = existingTenders,
            activeContractRouteIds = activeRouteIds,
            allRoutes = RouteCatalog.allRoutes,
            currentRound = 1,
            targetCount = 6
        )

        assertEquals("Musí být vygenerováno přesně 6 otevřených soutěží", 6, replenished.size)
        assertTrue("Žádná soutěž nesmí být na již provozovanou linku", replenished.none { activeRouteIds.contains(it.routeId) })
        assertTrue("Všechny nově doplněné soutěže mají stav OPEN", replenished.all { it.status == TenderStatus.OPEN })
    }

    @Test
    fun testElectricTrainCannotOperateDieselRouteInComprehensiveEvaluation() {
        val dieselRoute = RouteCatalog.ROUTE_S11 // Diesel route Rakovník - Kralovice
        val tender = TenderEvaluationEngine.generateTenderForRoute(dieselRoute, round = 1)

        val electricBid = TenderBid(
            id = "bid_electric_on_diesel",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = "Test Rail",
            requestedCompensationPerRound = 100_000L,
            ticketPrice = 40.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = true,
            proposedVehicleSpecIds = listOf("spec_471") // Electric unit (CityElefant) on diesel route!
        )

        val competitorBid = TenderBid(
            id = "bid_competitor",
            tenderId = tender.id,
            carrierId = "rival_1",
            carrierName = "Konkurent",
            requestedCompensationPerRound = 200_000L,
            ticketPrice = 45.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = false
        )

        val state = GameState(
            hasTransportLicense = true,
            money = 500_000L,
            reputation = 90
        )

        val evalResult = TenderEvaluationEngine.evaluateTenderComprehensively(
            tender = tender,
            route = dieselRoute,
            allBids = listOf(electricBid, competitorBid),
            playerState = state
        )

        assertTrue("Elektrická nabídka na dieselovou trať musí být v seznamu nezpůsobilých", evalResult.ineligibleBids.any { it.bid.id == electricBid.id })
        assertEquals("Vítězem nesmí být nezpůsobilá elektrická nabídka", "rival_1", evalResult.winningBid?.carrierId)
    }

    @Test
    fun testDieselVehicleCanOperateBothDieselAndElectricRoutes() {
        val electricRoute = RouteCatalog.ROUTE_S4 // Electrified route
        val tender = TenderEvaluationEngine.generateTenderForRoute(electricRoute, round = 1)

        val dieselBid = TenderBid(
            id = "bid_diesel_on_electric",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = "Test Rail",
            requestedCompensationPerRound = 120_000L,
            ticketPrice = 40.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = true,
            proposedVehicleSpecIds = listOf("spec_844") // Motorový vůz / jednotka (Diesel)
        )

        val state = GameState(
            hasTransportLicense = true,
            money = 500_000L,
            reputation = 90
        )

        val evalResult = TenderEvaluationEngine.evaluateTenderComprehensively(
            tender = tender,
            route = electricRoute,
            allBids = listOf(dieselBid),
            playerState = state
        )

        assertTrue("Motorová vozidla mohou jezdit na elektrifikované trati", evalResult.eligibleBids.any { it.bid.id == dieselBid.id })
    }

    @Test
    fun testCentralTenderEvaluationConsistency() {
        val route = RouteCatalog.ROUTE_S11
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 1)

        val playerBid = TenderBid(
            id = "bid_player",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = "Moje Společnost",
            requestedCompensationPerRound = 110_000L,
            ticketPrice = 40.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = true
        )
        val aiBid = TenderBid(
            id = "bid_ai",
            tenderId = tender.id,
            carrierId = "rival_1",
            carrierName = "Národní Dopravce",
            requestedCompensationPerRound = 130_000L,
            ticketPrice = 45.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = false
        )

        val state = GameState(hasTransportLicense = true, money = 1_000_000L, reputation = 80)

        val compResult = TenderEvaluationEngine.evaluateTenderComprehensively(tender, route, listOf(playerBid, aiBid), state)
        val simpleWinner = TenderEvaluationEngine.evaluateTender(tender, route, listOf(playerBid, aiBid), state)

        assertNotNull(compResult.winningBid)
        assertNotNull(simpleWinner)
        assertEquals("evaluateTender a evaluateTenderComprehensively musí vrátit stejného vítěze", compResult.winningBid?.id, simpleWinner?.id)
    }

    @Test
    fun testIneligibleBidderCannotWin() {
        val route = RouteCatalog.ROUTE_S11
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 1)

        val insolventPlayerBid = TenderBid(
            id = "bid_insolvent",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = "Zadlužený hráč",
            requestedCompensationPerRound = 10_000L, // Extremně levný
            ticketPrice = 30.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = true
        )
        val validAiBid = TenderBid(
            id = "bid_valid_ai",
            tenderId = tender.id,
            carrierId = "rival_1",
            carrierName = "Solventní konkurent",
            requestedCompensationPerRound = 180_000L,
            ticketPrice = 45.0,
            plannedTrainSetsCount = 2,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = false
        )

        // Hráč v insolvenci bez licence
        val insolventState = GameState(hasTransportLicense = false, money = -300_000L, reputation = 10)

        val evalResult = TenderEvaluationEngine.evaluateTenderComprehensively(
            tender = tender,
            route = route,
            allBids = listOf(insolventPlayerBid, validAiBid),
            playerState = insolventState
        )

        assertTrue("Zadlužený hráč bez licence musí být diskvalifikován", evalResult.ineligibleBids.any { it.bid.id == insolventPlayerBid.id })
        assertEquals("Vítězem se musí stát způsobilá AI", "rival_1", evalResult.winningBid?.carrierId)
    }

    @Test
    fun testMultiUnitTimetableRunAndKilometerDivision() {
        val totalRoundTrips = 100
        val distanceKm = 50
        val totalRouteKm = totalRoundTrips * distanceKm // 5000 km

        val numberOfUnits = 2
        val runsPerUnit1 = totalRoundTrips / numberOfUnits + (if (0 < totalRoundTrips % numberOfUnits) 1 else 0)
        val runsPerUnit2 = totalRoundTrips / numberOfUnits + (if (1 < totalRoundTrips % numberOfUnits) 1 else 0)

        assertEquals(50, runsPerUnit1)
        assertEquals(50, runsPerUnit2)
        assertEquals(totalRoundTrips, runsPerUnit1 + runsPerUnit2)

        val km1 = runsPerUnit1 * distanceKm
        val km2 = runsPerUnit2 * distanceKm
        assertEquals("Celkový součet ujetých kilometrů všech souprav musí přesně odpovídat grafikou tratě", totalRouteKm, km1 + km2)
    }

    @Test
    fun testResaleValuesOfVehicleCatalogSpecs() {
        val spec362 = TrainCatalog.getById("spec_362")
        val specAbmz = TrainCatalog.getById("spec_abmz346")

        assertEquals("SPEC_362 minResaleValue musí být 1 250 000 Kč", 1_250_000L, spec362.minResaleValue)
        assertEquals("SPEC_ABMZ346 minResaleValue musí být 200 000 Kč", 200_000L, specAbmz.minResaleValue)
    }

    @Test
    fun testMultiTrainsetIndividualConsistsSumCapacityAndCosts() {
        // Linka Ex3: 255 km, 6 párů/den -> calculateTrainPlan vyžaduje více souprav
        val route = RouteCatalog.ROUTE_EX3
        val req = TenderRequirements(
            dailyTrainPairs = 6,
            requiredCapacityPerTrain = 260,
            requiredTraction = TractionType.ELECTRIC,
            requiresEtcs = true
        )
        val plan = TenderCostEstimateCalculator.calculateTrainPlan(route, req)
        assertTrue("Linka Ex3 musí vyžadovat více než 1 soupravu", plan.neededSetsCount > 1)

        val smallSet = listOf(TrainCatalog.SPEC_640P.id) // 225 míst (pod 260/vlak)
        val largeSet = listOf(
            TrainCatalog.SPEC_383.id,
            TrainCatalog.SPEC_BMZ.id,
            TrainCatalog.SPEC_BMZ.id,
            TrainCatalog.SPEC_BMZ.id,
            TrainCatalog.SPEC_BDMTEEO294.id
        ) // 3*66 + 126 = 324 míst (spolu s 225 = 549 >= 520)

        val mixedConsists = List(plan.neededSetsCount) { idx ->
            if (idx == 0) smallSet else largeSet
        }
        val expectedSumSeats = mixedConsists.sumOf { set -> set.sumOf { TrainCatalog.getById(it).seats } }

        val cond = TenderMarketConditions(minOccupancyPercent = 40, maxOccupancyPercent = 48, basePunctualityPercent = 93, randomSeed = 1)
        val estimate = TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = req,
            marketConditions = cond,
            bidCompensationPerRound = 4_000_000L,
            proposedVehicleSpecIds = smallSet,
            proposedConsists = mixedConsists
        )

        assertEquals("totalFleetSeats musí přesně odpovídat součtu míst všech souprav", expectedSumSeats, estimate.totalFleetSeats)
        assertTrue("Průměrná kapacita na spoj u smíšených souprav musí být vyšší než kapacita menší soupravy", estimate.plannedTrainSeats > TrainCatalog.SPEC_640P.seats)

        // Vyhodnocení v TenderEvaluationEngine musí porovnat součet míst všech souprav oproti požadovaná kapacita * počet souprav
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 1).copy(requirements = req)
        val playerBidMixed = TenderBid(
            id = "bid_mixed",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = "Mixed Rail",
            requestedCompensationPerRound = 4_000_000L,
            ticketPrice = 270.0,
            plannedTrainSetsCount = plan.neededSetsCount,
            carsPerSet = 5,
            roundSubmitted = 1,
            isPlayerBid = true,
            proposedVehicleSpecIds = smallSet,
            proposedConsists = mixedConsists
        )
        val playerBidSmallOnly = playerBidMixed.copy(
            id = "bid_small",
            proposedConsists = List(plan.neededSetsCount) { smallSet }
        )
        val state = GameState(hasTransportLicense = true, money = 5_000_000L, reputation = 80)
        val eval = TenderEvaluationEngine.evaluateTenderComprehensively(
            tender = tender,
            route = route,
            allBids = listOf(playerBidMixed, playerBidSmallOnly),
            playerState = state
        )

        val mixedScore = eval.eligibleBids.first { it.bid.id == "bid_mixed" }
        val smallScore = eval.eligibleBids.first { it.bid.id == "bid_small" }
        assertTrue(
            "Smíšená flotila splňující součtem (kapacita × počet souprav) musí získat vyšší skóre kvality než podkapacitní flotila",
            mixedScore.qualityScore > smallScore.qualityScore
        )
    }

    @Test
    fun testDieselTenderRejectsMixedConsistContainingElectricSet() {
        val route = RouteCatalog.ROUTE_R11 // Diesel, 310 km -> 2 soupravy
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 1)
        val plan = TenderCostEstimateCalculator.calculateTrainPlan(route, tender.requirements)
        assertTrue(plan.neededSetsCount >= 2)

        val invalidMixed = List(plan.neededSetsCount) { idx ->
            if (idx == 0) listOf(TrainCatalog.SPEC_754.id, TrainCatalog.SPEC_BDMTEE.id)
            else listOf(TrainCatalog.SPEC_640P.id) // Elektrická na neelektrifikované trati!
        }

        val badBid = TenderBid(
            id = "bid_bad_mixed",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = "Bad Mixed Rail",
            requestedCompensationPerRound = 1_000_000L,
            ticketPrice = 200.0,
            plannedTrainSetsCount = plan.neededSetsCount,
            carsPerSet = 2,
            roundSubmitted = 1,
            isPlayerBid = true,
            proposedVehicleSpecIds = invalidMixed.first(),
            proposedConsists = invalidMixed
        )

        val state = GameState(hasTransportLicense = true, money = 2_000_000L, reputation = 80)
        val eval = TenderEvaluationEngine.evaluateTenderComprehensively(tender, route, listOf(badBid), state)
        assertTrue("Nabídka s elektrickou soupravou na dieselové trati musí být vyřazena", eval.ineligibleBids.any { it.bid.id == badBid.id })
    }
}
