package com.example.dopravce.engine.economy

import com.example.dopravce.model.*
import com.example.dopravce.model.infrastructure.InfrastructureTariff
import com.example.dopravce.model.route.*
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Kalkulátor nabídky dopravce a plánu souprav.
 * Všechny výpočty mají jasně definované jednotky a zaokrouhlování.
 */
object TenderCostEstimateCalculator {

    /**
     * Vypočítá potřebný počet souprav na základě vlakových párů a obratu.
     */
    fun calculateTrainPlan(
        route: RailwayRoute,
        requirements: TenderRequirements
    ): TenderTrainPlan {
        // Doba jízdy tam i zpět + obraty
        // Průměrná rychlost regionální/příměstské ~ 55 km/h, rychlík ~ 80 km/h, expres ~ 110 km/h
        val avgSpeed = when (route.category) {
            RouteCategory.SUBURBAN -> 55.0
            RouteCategory.FAST -> 80.0
            RouteCategory.EXPRESS -> 110.0
        }
        val oneWayMinutes = ((route.distanceKm / avgSpeed) * 60.0).roundToInt().coerceAtLeast(20)
        val turnAroundMinutes = 20
        val fullCycleMinutes = (oneWayMinutes * 2) + (turnAroundMinutes * 2)

        // Rozložení spojů v provozním dni (cca 16 hodin provozu denně)
        val operatingMinutesPerDay = 16 * 60
        val intervalMinutes = if (requirements.dailyTrainPairs > 0) {
            (operatingMinutesPerDay / requirements.dailyTrainPairs).coerceAtLeast(30)
        } else 120

        // Počet potřebných souprav na pokrytí grafikonu
        val neededSets = ceil(fullCycleMinutes.toDouble() / intervalMinutes.toDouble()).toInt().coerceIn(1, 8)

        // Odhad vozů v soupravě podle kapacity (např. 1 vůz/jednotka cca 60-90 míst)
        val carsPerSet = ceil(requirements.requiredCapacityPerTrain / 75.0).toInt().coerceIn(1, 7)
        val plannedCapacity = carsPerSet * 75

        return TenderTrainPlan(
            neededSetsCount = neededSets,
            carsPerSet = carsPerSet,
            totalCarsNeeded = neededSets * carsPerSet,
            requiredCapacityPerTrain = requirements.requiredCapacityPerTrain,
            plannedCapacityPerTrain = plannedCapacity
        )
    }

    /**
     * Spočítá kompletní odhad nákladů, tržeb a provozního výsledku pro hráče.
     */
    fun calculateEstimate(
        route: RailwayRoute,
        requirements: TenderRequirements,
        marketConditions: TenderMarketConditions,
        bidTicketPrice: Double,
        bidCompensationPerRound: Long,
        fuelPrices: FuelPrices = FuelPrices(),
        referenceTicketPrice: Double = 50.0
    ): TenderCostEstimate {
        val runsPerDay = requirements.runsPerDay
        val runsPerRound = requirements.runsPerRound
        val vlKmPerRound = runsPerRound * route.distanceKm

        // Elasticita poptávky podle ceny jízdného:
        // Vyšší jízdné snižuje obsazenost, nižší jízdné přiláká cestující
        val avgBaseOccupancy = (marketConditions.minOccupancyPercent + marketConditions.maxOccupancyPercent) / 2.0
        val priceRatio = if (referenceTicketPrice > 0.0) bidTicketPrice / referenceTicketPrice else 1.0
        val elasticityFactor = (1.0 - 0.45 * (priceRatio - 1.0)).coerceIn(0.4, 1.3)
        val effectiveOccupancyPercent = (avgBaseOccupancy * elasticityFactor).coerceIn(20.0, 98.0)

        val passengersPerRun = (requirements.requiredCapacityPerTrain * (effectiveOccupancyPercent / 100.0)).roundToInt().coerceAtLeast(5)
        val totalPassengers = passengersPerRun * runsPerRound
        val ticketRevenue = (totalPassengers * bidTicketPrice).toLong()

        // Hrubá hmotnost pro SŽ (t): souprava cca 35 tun na vůz + cestující
        val carsPerTrain = ceil(requirements.requiredCapacityPerTrain / 75.0).toInt().coerceIn(1, 6)
        val trainWeightTons = (carsPerTrain * 38.0) + (requirements.requiredCapacityPerTrain * 0.08)

        // Poplatek za dopravní cestu SŽ
        val szTrackCost = InfrastructureCostCalculator.calculateRoundTrackCost(
            route = route,
            trainGrossWeightTons = trainWeightTons,
            runsPerRound = runsPerRound
        )

        // Odhad spotřeby paliva a elektřiny
        val (fuelCost, elecCost) = if (requirements.requiredTraction == TractionType.DIESEL) {
            // cca 35-50 litrů / 100 km na vůz/jednotku
            val dieselPer100Km = carsPerTrain * 42.0
            val totalDieselLiters = (vlKmPerRound / 100.0) * dieselPer100Km
            val cost = (totalDieselLiters * fuelPrices.dieselPerLiter).toLong()
            Pair(cost, 0L)
        } else {
            // cca 150-250 kWh / 100 km na vůz/jednotku
            val kwhPer100Km = carsPerTrain * 180.0
            val totalMWh = ((vlKmPerRound / 100.0) * kwhPer100Km) / 1000.0
            val cost = (totalMWh * fuelPrices.electricityPerMWh).toLong()
            Pair(0L, cost)
        }

        // Odhad personálu (1 strojvedoucí + 1 průvodčí při větších vlacích)
        val plan = calculateTrainPlan(route, requirements)
        val driversNeeded = plan.neededSetsCount
        val conductorsNeeded = if (carsPerTrain > 1) plan.neededSetsCount else 0
        val personnelCost = (driversNeeded * 38_000L) + (conductorsNeeded * 28_000L)

        // Údržba vlaku dle nájezdu
        val maintRatePerKm = carsPerTrain * 12.0
        val maintenanceCost = (vlKmPerRound * maintRatePerKm).toLong()

        val totalOperatingCosts = fuelCost + elecCost + szTrackCost + personnelCost + maintenanceCost
        val estimatedOperatingResult = ticketRevenue + bidCompensationPerRound - totalOperatingCosts

        return TenderCostEstimate(
            runsPerDay = runsPerDay,
            runsPerRound = runsPerRound,
            vlKmPerRound = vlKmPerRound,
            estimatedPassengers = totalPassengers,
            ticketRevenue = ticketRevenue,
            fuelCost = fuelCost,
            electricityCost = elecCost,
            szTrackCost = szTrackCost,
            personnelCost = personnelCost,
            maintenanceCost = maintenanceCost,
            totalOperatingCosts = totalOperatingCosts,
            requestedCompensation = bidCompensationPerRound,
            estimatedOperatingResult = estimatedOperatingResult
        )
    }
}
