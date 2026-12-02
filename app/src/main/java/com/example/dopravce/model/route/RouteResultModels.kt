package com.example.dopravce.model.route

/**
 * Neměnný historický záznam výsledku provozu linky za jedno konkrétní herní kolo.
 * Neobsahuje dynamické reference a nesmí být zpětně přepočítáván.
 */
data class RouteRoundResult(
    val contractId: String = "",
    val routeId: String = "",
    val roundNumber: Int = 0,
    val plannedRuns: Int = 0,
    val actualRuns: Int = 0,
    val trainKm: Int = 0,
    val actualOccupancyPercent: Int = 0,
    val passengersCarried: Int = 0,
    val punctualityPercent: Int = 100,
    val actualPunctualityPercent: Int = punctualityPercent,
    val scheduledRunsCount: Int = plannedRuns,
    val cancelledRunsCount: Int = (plannedRuns - actualRuns).coerceAtLeast(0),
    val ticketRevenue: Long = 0L,
    val compensationRevenue: Long = 0L,
    val trackInfrastructureFee: Long = 0L,
    val szTrackCost: Long = trackInfrastructureFee,
    val dieselLitersConsumed: Double = 0.0,
    val electricityMWhConsumed: Double = 0.0,
    val fuelCost: Long = 0L,
    val electricityCost: Long = 0L,
    val personnelCost: Long = 0L,
    val maintenanceCost: Long = 0L,
    val penalties: Long = 0L,
    val qualityBonuses: Long = 0L,
    val totalOperatingCosts: Long = 0L,
    val operatingProfitLoss: Long = 0L,
    val operatingResult: Long = operatingProfitLoss,
    val passengerSatisfaction: Int = 75,
    val groundedReason: String? = null
)

/**
 * Odhad nákladů a tržeb připravený pro dopravce před podáním nabídky.
 */
data class TenderCostEstimate(
    val runsPerDay: Int,
    val runsPerRound: Int,
    val vlKmPerRound: Int,
    val estimatedPassengers: Int,
    val ticketRevenue: Long,
    val fuelCost: Long,
    val electricityCost: Long,
    val szTrackCost: Long,
    val personnelCost: Long,
    val maintenanceCost: Long,
    val totalOperatingCosts: Long,
    val requestedCompensation: Long,
    val estimatedOperatingResult: Long, // ticketRevenue + requestedCompensation - totalOperatingCosts
    val plannedTrainSeats: Int = 0,
    val avgOccupancyPercent: Double = 38.0,
    val annualPassengers: Long = estimatedPassengers.toLong() * 12L,
    val monthlyOskm: Long = 0L,
    val annualOskm: Long = monthlyOskm * 12L,
    val yieldPerOskm: Double = 0.80,
    val annualFareRevenue: Long = ticketRevenue * 12L,
    val recommendedCompensationPerRound: Long = requestedCompensation,
    val recommendedCompensationPerVlKm: Double = 0.0,
    val totalFleetSeats: Int = plannedTrainSeats
) {
    val trainRunsPerRound: Int get() = runsPerRound
    val trainKilometersPerRound: Int get() = vlKmPerRound
    val compensationRevenue: Long get() = requestedCompensation
    val trackInfrastructureCost: Long get() = szTrackCost
    val fuelOrElectricityCost: Long get() = fuelCost + electricityCost
}
