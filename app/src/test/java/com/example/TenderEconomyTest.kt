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
    fun testTicketPriceElasticityOnDemand() {
        val route = RouteCatalog.ROUTE_162 // Rakovník – Kralovice, distance 27km, ticketPrice 45.0
        val req = TenderRequirements(
            dailyTrainPairs = 6,
            requiredCapacityPerTrain = 120,
            requiredTraction = TractionType.DIESEL
        )
        val cond = TenderMarketConditions(
            minOccupancyPercent = 50,
            maxOccupancyPercent = 70,
            basePunctualityPercent = 90,
            randomSeed = 42
        )

        // Baseline price: 45 Kč
        val baselineEstimate = TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = req,
            marketConditions = cond,
            bidTicketPrice = 45.0,
            bidCompensationPerRound = 120_000L
        )

        // Expensive price: 90 Kč (2x price)
        val expensiveEstimate = TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = req,
            marketConditions = cond,
            bidTicketPrice = 90.0,
            bidCompensationPerRound = 120_000L
        )

        // Cheap price: 25 Kč (discounted)
        val cheapEstimate = TenderCostEstimateCalculator.calculateEstimate(
            route = route,
            requirements = req,
            marketConditions = cond,
            bidTicketPrice = 25.0,
            bidCompensationPerRound = 120_000L
        )

        // Elasticity property: Cheap price attracts more passengers, expensive price repels passengers
        assertTrue("Levnější jízdné musí přilákat více cestujících než standardní", cheapEstimate.estimatedPassengers > baselineEstimate.estimatedPassengers)
        assertTrue("Dražší jízdné musí odradit část cestujících", expensiveEstimate.estimatedPassengers < baselineEstimate.estimatedPassengers)
    }

    @Test
    fun testInfrastructureCostCalculatorSZ2027Tariff() {
        val route = RouteCatalog.ROUTE_162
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
        val route = RouteCatalog.ROUTE_162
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
        val route = RouteCatalog.ROUTE_162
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
        val activeRouteIds = setOf(RouteCatalog.ROUTE_162.id)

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
        val dieselRoute = RouteCatalog.ROUTE_162 // Diesel route Rakovník - Kralovice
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
        val route = RouteCatalog.ROUTE_162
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
        val route = RouteCatalog.ROUTE_162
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
}
