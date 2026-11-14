package com.example.dopravce.engine.economy

import com.example.dopravce.model.RailwayRoute
import com.example.dopravce.model.infrastructure.InfrastructureTariff
import com.example.dopravce.model.infrastructure.RouteInfrastructureSegment

/**
 * Samostatný kalkulátor poplatku za použití železniční dopravní cesty Správy železnic
 * podle schváleného sazebníku 2027 (Příloha C).
 *
 * Celková cena: Cv = suma(Cs) + CPK
 * Cs = (L * ZRP) + (L * ZI * M * Px * kETCS)
 * CPK = suma(ZnPK * mPK * Nzn)
 */
object InfrastructureCostCalculator {

    /**
     * Vypočítá poplatek za 1 jízdu vlaku po dané trati v Kč.
     * @param route Trať, po které vlak jede
     * @param trainGrossWeightTons Hrubá hmotnost vlaku včetně kapacity cestujících (t)
     * @param tariff Sazebník infrastruktury (výchozí 2027)
     * @param segment Údaje o zastaveních a stanicích
     */
    fun calculateSingleRunCost(
        route: RailwayRoute,
        trainGrossWeightTons: Double,
        tariff: InfrastructureTariff = InfrastructureTariff.TARIFF_2027,
        segment: RouteInfrastructureSegment? = null
    ): Double {
        val distanceKm = route.distanceKm.toDouble()
        val m = trainGrossWeightTons.coerceAtLeast(15.0)

        // 1. Cena za podvlak (Cs)
        val cs = (distanceKm * tariff.zrp) + (distanceKm * tariff.zi * m * tariff.pxDefault * tariff.kEtcs)

        // 2. Cena za osobní přístup (CPK)
        val seg = segment ?: getDefaultSegmentForRoute(route)
        // Hmotnostní koeficient mPK (např. 1.0 pro běžné soupravy do 200 t, 1.2 pro těžké)
        val mPK = when {
            m <= 100.0 -> 0.85
            m <= 220.0 -> 1.00
            m <= 350.0 -> 1.15
            else -> 1.30
        }

        val cpk = (seg.stopsCountCat11 * tariff.stationCat11Rate * mPK) +
                (seg.stopsCountCat12 * tariff.stationCat12Rate * mPK) +
                (seg.stopsCountCat13 * tariff.stationCat13Rate * mPK) +
                (seg.stopsCountCat14 * tariff.stationCat14Rate * mPK) +
                (seg.stopsCountCat15 * tariff.stationCat15Rate * mPK)

        // Celkem za jednu jízdu
        return (cs + cpk).coerceAtLeast(10.0)
    }

    /**
     * Vypočítá celkový poplatek SŽ za celé herní kolo (1 měsíc = 30 provozních dní).
     */
    fun calculateRoundTrackCost(
        route: RailwayRoute,
        trainGrossWeightTons: Double,
        runsPerRound: Int,
        tariff: InfrastructureTariff = InfrastructureTariff.TARIFF_2027,
        segment: RouteInfrastructureSegment? = null
    ): Long {
        val perRun = calculateSingleRunCost(route, trainGrossWeightTons, tariff, segment)
        return (perRun * runsPerRound).toLong()
    }

    /** Vrátí hmotnost konkrétního vozidla z katalogu v tunách. */
    fun getEstimatedVehicleWeightTons(spec: com.example.dopravce.model.TrainSpecification): Double {
        return if (spec.weightTons > 0.0) {
            spec.weightTons
        } else {
            when (spec.kind) {
                com.example.dopravce.model.VehicleKind.LOCOMOTIVE -> 84.0
                com.example.dopravce.model.VehicleKind.UNIT -> when {
                    spec.seats > 200 -> 140.0
                    spec.seats > 100 -> 75.0
                    else -> 22.0
                }
                com.example.dopravce.model.VehicleKind.PASSENGER_CAR -> 40.0
            }
        }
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
        if (assignedUnits.isEmpty() || runsPerRound <= 0) return 0L
        val numberOfUnits = assignedUnits.size
        val baseRunsPerUnit = runsPerRound / numberOfUnits
        val remainderRuns = runsPerRound % numberOfUnits

        var totalTrackCost = 0.0
        assignedUnits.forEachIndexed { idx, unit ->
            val unitRuns = baseRunsPerUnit + if (idx < remainderRuns) 1 else 0
            if (unitRuns <= 0) return@forEachIndexed

            val leadSpec = com.example.dopravce.model.TrainCatalog.getById(unit.specId)
            var unitWeight = getEstimatedVehicleWeightTons(leadSpec)
            unit.attachedCarIds.forEach { carId ->
                allTrains.find { it.id == carId }?.let { car ->
                    val carSpec = com.example.dopravce.model.TrainCatalog.getById(car.specId)
                    unitWeight += getEstimatedVehicleWeightTons(carSpec)
                }
            }
            val unitSeats = unit.getCompositionSeats(allTrains)
            val trainGrossWeight = (unitWeight + (unitSeats * tariff.passengerWeightPerSeatTon)).coerceAtLeast(35.0)
            totalTrackCost += calculateSingleRunCost(route, trainGrossWeight, tariff) * unitRuns
        }
        return totalTrackCost.toLong()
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
