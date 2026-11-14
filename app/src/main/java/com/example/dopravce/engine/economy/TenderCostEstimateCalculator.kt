package com.example.dopravce.engine.economy

import com.example.dopravce.model.*
import com.example.dopravce.model.infrastructure.InfrastructureTariff
import com.example.dopravce.model.route.*
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class OskmRevenueBreakdown(
    val plannedTrainSeats: Int,
    val avgOccupancyPercent: Double,
    val passengersPerRun: Int,
    val passengersPerRound: Int,
    val annualPassengers: Long,
    val monthlyOskm: Long,
    val annualOskm: Long,
    val yieldPerOskm: Double,
    val roundFareRevenue: Long,
    val annualFareRevenue: Long
)

/**
 * Kalkulátor nabídky dopravce, plánu souprav a přepravního výkonu v osobokilometrech (oskm).
 * Všechny výpočty mají jasně definované jednotky a zaokrouhlování.
 */
object TenderCostEstimateCalculator {

    /**
     * Výnos na osobokilometr (Kč/oskm) mírně rozlišený podle kategorie linky kolem 0,80 Kč/oskm.
     */
    fun getPlayerOskmYield(category: RouteCategory): Double = category.baseOskmYield

    /**
     * Vypočítá přepravní výkon v osobokilometrech (oskm) a tržby z jízdních dokladů
     * na základě maximální kapacity soupravy zkrácené o průměrnou obsazenost.
     */
    fun calculateOskmRevenue(
        category: RouteCategory,
        distanceKm: Int,
        runsPerRound: Int,
        plannedTrainSeats: Int,
        minOccupancyPercent: Int,
        maxOccupancyPercent: Int,
        demandMultiplier: Double = 1.0,
        oskmYieldFactor: Double = 1.0
    ): OskmRevenueBreakdown {
        val safeSeats = plannedTrainSeats.coerceAtLeast(0)
        val baseOcc = (minOccupancyPercent + maxOccupancyPercent) / 2.0
        val avgOccPercent = (baseOcc * demandMultiplier).coerceIn(15.0, 95.0)
        val passengersPerRun = if (safeSeats > 0) {
            (safeSeats * (avgOccPercent / 100.0)).roundToInt().coerceIn(1, safeSeats)
        } else {
            0
        }
        val passengersPerRound = passengersPerRun * runsPerRound.coerceAtLeast(0)
        val annualPassengers = passengersPerRound.toLong() * 12L
        val safeDist = distanceKm.coerceAtLeast(1).toLong()
        val monthlyOskm = passengersPerRound.toLong() * safeDist
        val annualOskm = annualPassengers * safeDist
        val yieldPerOskm = getPlayerOskmYield(category) * oskmYieldFactor
        val annualFareRevenue = (annualOskm * yieldPerOskm).roundToLong()
        val roundFareRevenue = (monthlyOskm * yieldPerOskm).roundToLong()

        return OskmRevenueBreakdown(
            plannedTrainSeats = safeSeats,
            avgOccupancyPercent = avgOccPercent,
            passengersPerRun = passengersPerRun,
            passengersPerRound = passengersPerRound,
            annualPassengers = annualPassengers,
            monthlyOskm = monthlyOskm,
            annualOskm = annualOskm,
            yieldPerOskm = yieldPerOskm,
            roundFareRevenue = roundFareRevenue,
            annualFareRevenue = annualFareRevenue
        )
    }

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
     * Spočítá kompletní odhad nákladů, tržeb (oskm) a provozního výsledku pro hráče.
     */
    fun calculateEstimate(
        route: RailwayRoute,
        requirements: TenderRequirements,
        marketConditions: TenderMarketConditions,
        @Suppress("UNUSED_PARAMETER") bidTicketPrice: Double = 0.0,
        bidCompensationPerRound: Long,
        fuelPrices: FuelPrices = FuelPrices(),
        @Suppress("UNUSED_PARAMETER") referenceTicketPrice: Double = route.ticketPrice,
        proposedVehicleSpecIds: List<String> = emptyList(),
        demandMultiplier: Double = 1.0
    ): TenderCostEstimate {
        val runsPerDay = requirements.runsPerDay
        val runsPerRound = requirements.runsPerRound
        val vlKmPerRound = (runsPerRound * route.distanceKm).coerceAtLeast(1)

        val proposedSpecs = proposedVehicleSpecIds.map { TrainCatalog.getById(it) }
        val carsPerTrain = if (proposedSpecs.isNotEmpty()) {
            proposedSpecs.size.coerceAtLeast(1)
        } else {
            ceil(requirements.requiredCapacityPerTrain / 75.0).toInt().coerceIn(1, 6)
        }
        val plannedTrainSeats = if (proposedSpecs.isNotEmpty()) {
            proposedSpecs.sumOf { it.seats }
        } else {
            requirements.requiredCapacityPerTrain
        }

        val oskm = calculateOskmRevenue(
            category = route.category,
            distanceKm = route.distanceKm,
            runsPerRound = runsPerRound,
            plannedTrainSeats = plannedTrainSeats,
            minOccupancyPercent = marketConditions.minOccupancyPercent,
            maxOccupancyPercent = marketConditions.maxOccupancyPercent,
            demandMultiplier = demandMultiplier,
            oskmYieldFactor = 1.0
        )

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
        val estimatedOperatingResult = oskm.roundFareRevenue + bidCompensationPerRound - totalOperatingCosts

        // Orientační doporučená kompenzace vycházející z nákladů minus tržby z oskm + skromná marže
        val costRecoveryComp = (totalOperatingCosts * 1.07).roundToLong() - oskm.roundFareRevenue
        val benchmarkComp = (route.subsidyPerVlKm * vlKmPerRound).roundToLong()
        val blendedRecComp = maxOf(
            costRecoveryComp,
            ((totalOperatingCosts * 0.60 - oskm.roundFareRevenue * 0.40) + benchmarkComp * 0.35).roundToLong(),
            vlKmPerRound * 15L
        )
        val recPerVlKm = blendedRecComp.toDouble() / vlKmPerRound.toDouble()

        return TenderCostEstimate(
            runsPerDay = runsPerDay,
            runsPerRound = runsPerRound,
            vlKmPerRound = vlKmPerRound,
            estimatedPassengers = oskm.passengersPerRound,
            ticketRevenue = oskm.roundFareRevenue,
            fuelCost = fuelCost,
            electricityCost = elecCost,
            szTrackCost = szTrackCost,
            personnelCost = personnelCost,
            maintenanceCost = maintenanceCost,
            totalOperatingCosts = totalOperatingCosts,
            requestedCompensation = bidCompensationPerRound,
            estimatedOperatingResult = estimatedOperatingResult,
            plannedTrainSeats = oskm.plannedTrainSeats,
            avgOccupancyPercent = oskm.avgOccupancyPercent,
            annualPassengers = oskm.annualPassengers,
            monthlyOskm = oskm.monthlyOskm,
            annualOskm = oskm.annualOskm,
            yieldPerOskm = oskm.yieldPerOskm,
            annualFareRevenue = oskm.annualFareRevenue,
            recommendedCompensationPerRound = blendedRecComp,
            recommendedCompensationPerVlKm = recPerVlKm
        )
    }
}

