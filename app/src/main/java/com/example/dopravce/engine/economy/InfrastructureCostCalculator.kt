package com.example.dopravce.engine.economy

import com.example.dopravce.model.RailwayRoute
import com.example.dopravce.model.infrastructure.InfrastructureTariff
import com.example.dopravce.model.infrastructure.RouteInfrastructureSegment

/** Vrátí hmotnost konkrétního vozidla z katalogu v tunách. */
    fun getEstimatedVehicleWeightTons(spec: com.example.dopravce.model.TrainSpecification): Double {
        return spec.weightTons.coerceAtLeast(0.0)
    }

    /**
     * Pohodlné přetížení počítající hrubou hmotnost přímo z nasazených souprav hráče.
     */
    fun calculateRoundTrackCost(
        route: RailwayRoute,
        assignedUnits: List<com.example.dopravce.model.OwnedTrainUnit>,
        allTrains: List<com.example.dopravce.model.OwnedTrainUnit>,
        runsPerRound: Int,
        tariff: InfrastructureTariff = InfrastructureTariff.TARIFF_2027
    ): Long {
        var totalWeight = 0.0
        assignedUnits.forEach { unit ->
            val leadSpec = com.example.dopravce.model.TrainCatalog.getById(unit.specId)
            totalWeight += getEstimatedVehicleWeightTons(leadSpec)
            unit.attachedCarIds.forEach { carId ->
                allTrains.find { it.id == carId }?.let { car ->
                    val carSpec = com.example.dopravce.model.TrainCatalog.getById(car.specId)
                    totalWeight += getEstimatedVehicleWeightTons(carSpec)
                }
            }
        }
        val totalSeats = assignedUnits.sumOf { it.getCompositionSeats(allTrains) }
        val trainGrossWeight = totalWeight + (totalSeats * 0.08)

        return calculateRoundTrackCost(
            route = route,
            trainGrossWeightTons = trainGrossWeight.coerceAtLeast(35.0),
            runsPerRound = runsPerRound,
            tariff = tariff
        )
    }

    /**
     * Odhadne zastávky a stanice pro existující tratě podle kategorie a délky,
     * pokud nebyly specificky nadefinovány.
     */
    fun getDefaultSegmentForRoute(route: RailwayRoute): RouteInfrastructureSegment {
        val totalKm = route.distanceKm
        return when (route.category) {
            com.example.dopravce.model.RouteCategory.EXPRESS -> {
                // Dálkové expresy staví jen v klíčových uzlech
                RouteInfrastructureSegment(
                    routeId = route.id,
                    totalDistanceKm = totalKm,
                    stopsCountCat11 = (totalKm / 120).coerceIn(1, 4),
                    stopsCountCat12 = (totalKm / 80).coerceIn(1, 5),
                    stopsCountCat13 = (totalKm / 100).coerceIn(0, 3),
                    stopsCountCat14 = 0,
                    stopsCountCat15 = 0
                )
            }
            com.example.dopravce.model.RouteCategory.FAST -> {
                // Rychlíky
                RouteInfrastructureSegment(
                    routeId = route.id,
                    totalDistanceKm = totalKm,
                    stopsCountCat11 = (totalKm / 150).coerceIn(0, 2),
                    stopsCountCat12 = (totalKm / 60).coerceIn(1, 4),
                    stopsCountCat13 = (totalKm / 35).coerceIn(2, 8),
                    stopsCountCat14 = (totalKm / 50).coerceIn(1, 4),
                    stopsCountCat15 = 0
                )
            }
            com.example.dopravce.model.RouteCategory.SUBURBAN -> {
                // Příměstské a regionální osobní vlaky staví hustě
                RouteInfrastructureSegment(
                    routeId = route.id,
                    totalDistanceKm = totalKm,
                    stopsCountCat11 = if (totalKm > 40) 1 else 0,
                    stopsCountCat12 = (totalKm / 30).coerceIn(0, 2),
                    stopsCountCat13 = (totalKm / 20).coerceIn(1, 3),
                    stopsCountCat14 = (totalKm / 6).coerceIn(3, 18),
                    stopsCountCat15 = 0,
                    isRegionalSpecificTrať = false
                )
            }
        }
    }
}
