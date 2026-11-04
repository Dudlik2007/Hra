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
        val route = RouteCatalog.ROUTE_STARTER // Rakovník – Kralovice, distance 27km, ticketPrice 45.0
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
        val route = RouteCatalog.ROUTE_STARTER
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
        val route = RouteCatalog.ROUTE_STARTER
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
        val route = RouteCatalog.ROUTE_STARTER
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
        val activeRouteIds = setOf(RouteCatalog.ROUTE_STARTER.id)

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
}
