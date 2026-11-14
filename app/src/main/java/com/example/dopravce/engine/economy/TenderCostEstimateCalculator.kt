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
        referenceTicketPrice: Double = route.ticketPrice,
        proposedVehicleSpecIds: List<String> = emptyList()
    ): TenderCostEstimate {
        val runsPerDay = requirements.runsPerDay
        val runsPerRound = requirements.runsPerRound
        val vlKmPerRound = runsPerRound * route.distanceKm

        val proposedSpecs = proposedVehicleSpecIds.map { TrainCatalog.getById(it) }
        val carsPerTrain = if (proposedSpecs.isNotEmpty()) {
            proposedSpecs.size.coerceAtLeast(1)
        } else {
            ceil(requirements.requiredCapacityPerTrain / 75.0).toInt().coerceIn(1, 6)
        }
        val plannedTrainSeats = if (proposedSpecs.isNotEmpty()) {
            proposedSpecs.sumOf { it.seats }.coerceAtLeast(requirements.requiredCapacityPerTrain)
        } else {
            requirements.requiredCapacityPerTrain
        }

        // Elasticita poptávky podle ceny jízdného ukotvená k přirozené poptávce linky
        val avgBaseOccupancy = (marketConditions.minOccupancyPercent + marketConditions.maxOccupancyPercent) / 2.0
        val effectiveRefPrice = referenceTicketPrice.coerceAtLeast(10.0)
        val priceRatio = bidTicketPrice / effectiveRefPrice
        val elasticityFactor = (1.0 - 0.45 * (priceRatio - 1.0)).coerceIn(0.4, 1.3)
        val effectiveOccupancyPercent = (avgBaseOccupancy * elasticityFactor).coerceIn(20.0, 98.0)

        val safeSeats = plannedTrainSeats.coerceAtLeast(0)
        val passengersPerRun = (route.avgPassengerDemand * (effectiveOccupancyPercent / 60.0))
            .roundToInt().coerceIn(minOf(5, safeSeats), safeSeats)
        val totalPassengers = passengersPerRun * runsPerRound
        val ticketRevenue = (totalPassengers * bidTicketPrice).toLong()

        // Hrubá hmotnost pro SŽ (t) dle reálných vozidel nebo normovaného odhadu
        val trainWeightTons = if (proposedSpecs.isNotEmpty()) {
            proposedSpecs.sumOf { InfrastructureCostCalculator.getEstimatedVehicleWeightTons(it) } +
                (plannedTrainSeats * 0.08)
        } else {
            (carsPerTrain * 38.0) + (requirements.requiredCapacityPerTrain * 0.08)
        }

        // Poplatek za dopravní cestu SŽ
        val szTrackCost = InfrastructureCostCalculator.calculateRoundTrackCost(
            route = route,
            trainGrossWeightTons = trainWeightTons,
            runsPerRound = runsPerRound
        )

        // Spotřeba paliva a elektřiny
        val isDieselOp = if (proposedSpecs.isNotEmpty()) {
            val lead = proposedSpecs.firstOrNull { it.canLeadTrain }
            lead?.traction == TractionType.DIESEL
        } else {
            requirements.requiredTraction == TractionType.DIESEL
        }
        val (fuelCost, elecCost) = if (isDieselOp) {
            val dieselPer100Km = if (proposedSpecs.isNotEmpty()) {
                proposedSpecs.sumOf { it.fuelPer100Km }
            } else {
                carsPerTrain * 42.0
            }
            val totalDieselLiters = (vlKmPerRound / 100.0) * dieselPer100Km
            val cost = (totalDieselLiters * fuelPrices.dieselPerLiter).toLong()
            Pair(cost, 0L)
        } else {
            val kwhPer100Km = if (proposedSpecs.isNotEmpty()) {
                proposedSpecs.sumOf { it.fuelPer100Km }
            } else {
                carsPerTrain * 180.0
            }
            val totalMWh = ((vlKmPerRound / 100.0) * kwhPer100Km) / 1000.0
            val cost = (totalMWh * fuelPrices.electricityPerMWh).toLong()
            Pair(0L, cost)
        }

        // Personál podle CrewRules (1 strojvedoucí / souprava, vlakvedoucí > 1 vůz, průvodčí >= 6 vozů)
        val plan = calculateTrainPlan(route, requirements)
        val driversNeeded = plan.neededSetsCount
        val vlakvedouciNeeded = if (carsPerTrain > 1) plan.neededSetsCount else 0
        val pruvodciNeeded = if (carsPerTrain >= 6) plan.neededSetsCount else 0
        val personnelCost = (driversNeeded * 38_000L) +
            (vlakvedouciNeeded * 35_000L) +
            (pruvodciNeeded * 28_000L)

        // Údržba vlaku dle nájezdu
        val maintRatePerKm = if (proposedSpecs.isNotEmpty()) {
            proposedSpecs.sumOf { it.maintenancePerKm }
        } else {
            carsPerTrain * 12.0
        }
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
