package com.example.dopravce.model

data class RoundSummary(
    val roundNumber: Int,
    val ticketRevenue: Long,
    val subsidyRevenue: Long,
    val fuelCost: Long,
    val szTrackCost: Long,
    val maintenanceCost: Long,
    val personnelCost: Long = 0L,
    val loanRepayments: Long,
    val penalties: Long,
    val qualityBonuses: Long,
    val netProfit: Long,
    val passengersCarried: Int,
    val punctualityPercent: Int,
    val summaryNarrative: String,
    val dieselConsumedLiters: Double = 0.0,
    val electricityConsumedMWh: Double = 0.0,
    val groundedRoutesCount: Int = 0,
    val breakdownsCount: Int = 0,
    val groundedReasons: List<String> = emptyList()
)

data class GameState(
    val currentRound: Int = 0,
    val companyName: String = "RegioBohemia s.r.o.",
    val hasChosenInitialName: Boolean = false,
    val money: Long = 1_500_000L,
    val dieselLiters: Double = 0.0,
    val electricityMWh: Double = 0.0,
    val coffeeBags: Int = 5,
    val reputation: Int = 60, // 0..100
    val passengerSatisfaction: Int = 75, // 0..100
    val hasSafetyCertificate: Boolean = false, // JOB (Jednotné osvědčení o bezpečnosti)
    val hasTransportLicense: Boolean = false, // Licence k provozování drážní dopravy
    val ownedTrains: List<OwnedTrainUnit> = emptyList(), // Začátek s 0 vlaky na přání uživatele
    val activeContracts: List<ActiveContract> = emptyList(), // Začátek s 0 linkami
    val drivers: List<TrainDriver> = emptyList(), // Začátek s 0 strojvedoucími
    val conductors: List<TrainConductor> = emptyList(),
    val usedMarketListings: List<UsedTrainListing> = emptyList(), // Bazar ojetých vozidel
    val activeServices: List<ActiveService> = emptyList(),
    val activeLoans: List<BankLoan> = emptyList(),
    val currentDialogNodeId: String = "entry",
    val currentActiveEvent: GameEvent? = null,
    val lastEventOutcome: String? = null,
    val eventCooldowns: Map<String, Int> = emptyMap(),
    val roundsSinceLastEvent: Int = 0,
    val isResolvingEvent: Boolean = false,
    val lastRoundSummary: RoundSummary? = null,
    val fuelPrices: FuelPrices = FuelPrices(),
    val isGameOver: Boolean = false,
    val gameOverTitle: String? = null,
    val gameOverMessage: String? = null,
    val maxRounds: Int = 36,
    val isEndlessMode: Boolean = false,
    val gameModeRounds: Int = 36,
    val totalPassengersAllTime: Long = 0L,
    val hasSeenTutorial: Boolean = false,
    val unlockedAchievementIds: Set<String> = emptySet(),
    val hasBought810: Boolean = false,
    val hasBoughtElectricTrain: Boolean = false,
    // Modern tenders, bids, and round results
    val availableTenders: List<com.example.dopravce.model.route.RouteTender> = emptyList(),
    val submittedBids: List<com.example.dopravce.model.route.TenderBid> = emptyList(),
    val competitorContracts: List<com.example.dopravce.model.route.CompetitorContract> = emptyList(),
    val aiCarrierStates: Map<String, com.example.dopravce.model.route.AiCarrierState> = emptyMap(),
    val roundResultsHistory: List<com.example.dopravce.model.route.RouteRoundResult> = emptyList(),
    val customCommercialRoutes: List<RailwayRoute> = emptyList(),
    val lastSavedTimestamp: Long = System.currentTimeMillis()
) {
    fun resolveRoute(routeId: String): RailwayRoute {
        return customCommercialRoutes.find { it.id == routeId } ?: RouteCatalog.getById(routeId)
    }
    val totalFleetValue: Long
        get() = ownedTrains.sumOf { unit ->
            val spec = TrainCatalog.getById(unit.specId)
            (spec.purchaseCost * (unit.conditionPercent / 100.0)).toLong()
        }

    val totalDebt: Long
        get() = activeLoans.fold(0L) { acc, loan ->
            try {
                Math.addExact(acc, loan.remainingPrincipal.coerceAtLeast(0L))
            } catch (_: ArithmeticException) {
                Long.MAX_VALUE
            }
        }

    val totalCompanyWealth: Long
        get() {
            val grossAssets = try {
                Math.addExact(money, totalFleetValue)
            } catch (_: ArithmeticException) {
                if (money < 0L) Long.MIN_VALUE else Long.MAX_VALUE
            }
            val debt = totalDebt
            return try {
                Math.subtractExact(grossAssets, debt)
            } catch (_: ArithmeticException) {
                // Odečtení nezáporného dluhu může podtéct pouze do záporného nekonečna
                Long.MIN_VALUE
            }
        }

    val etcsUnitsCount: Int get() = ownedTrains.count { it.hasEtcs }
    val wifiUnitsCount: Int get() = ownedTrains.count { it.hasWifi }

    val currentScore: Long
        get() {
            val wealthPts = (totalCompanyWealth / 10_000L).coerceAtLeast(0L)
            val fleetPts = (ownedTrains.size * 150L) + (etcsUnitsCount * 200L) + (wifiUnitsCount * 100L)
            val routePts = activeContracts.size * 350L
            val repPts = (reputation * 25L) + (passengerSatisfaction * 25L)
            val passPts = (totalPassengersAllTime / 500L)
            return wealthPts + fleetPts + routePts + repPts + passPts
        }

    fun getFleetCrewCoverage(): FleetCrewCoverageSummary {
        return CrewDispatchEngine.evaluateFleetCoverage(this)
    }

    fun getCrewStatusForContract(contract: ActiveContract): CrewRequirementStatus {
        val coverage = CrewDispatchEngine.evaluateFleetCoverage(this)
            .routeCoverages
            .find { it.routeId == contract.routeId }
        if (coverage != null) {
            return CrewRules.evaluateCrew(
                carCount = coverage.totalCars,
                driversCount = coverage.driversAssigned,
                vlakvedouciCount = coverage.vlakvedouciAssigned,
                pruvodciCount = coverage.pruvodciAssigned,
                leadingUnitsCount = coverage.leadingUnitsCount
            )
        }
        val assignedUnits = ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
        val totalCars = assignedUnits.sumOf { it.getTotalVehicleCount() }
        val leadingUnits = assignedUnits.count { TrainCatalog.getById(it.specId).canLeadTrain }
        return CrewRules.evaluateCrew(
            carCount = totalCars,
            driversCount = 0,
            vlakvedouciCount = 0,
            pruvodciCount = 0,
            leadingUnitsCount = leadingUnits
        )
    }

    /**
     * Jednotná centrální kalkulace potřeby paliva a trakční energie pro všechny naplánované spoje.
     * Rozděluje spoje mezi nasazené soupravy stejně jako executeRound() a zabraňuje dvojímu započtení.
     */
    fun calculateFuelRequirement(): FuelRequirement {
        var totalDieselNeeded = 0.0
        var totalElecNeeded = 0.0

        activeContracts.forEach { contract ->
            val route = resolveRoute(contract.routeId)
            val assignedUnits = ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
            if (assignedUnits.isEmpty()) return@forEach

            val numberOfUnits = assignedUnits.size
            val baseRunsPerUnit = route.totalRoundTrips / numberOfUnits
            val remainderRuns = route.totalRoundTrips % numberOfUnits

            assignedUnits.forEachIndexed { idx, unit ->
                val unitRuns = baseRunsPerUnit + if (idx < remainderRuns) 1 else 0
                val unitKm = unitRuns * route.distanceKm

                val spec = TrainCatalog.getById(unit.specId)
                var trainFuelPer100 = spec.fuelPer100Km
                unit.attachedCarIds.forEach { carId ->
                    val car = ownedTrains.find { it.id == carId }
                    if (car != null) {
                        val carSpec = TrainCatalog.getById(car.specId)
                        trainFuelPer100 += carSpec.fuelPer100Km
                    }
                }

                if (spec.traction == TractionType.DIESEL) {
                    totalDieselNeeded += (unitKm / 100.0) * trainFuelPer100
                } else {
                    totalElecNeeded += ((unitKm / 100.0) * trainFuelPer100) / 1000.0
                }
            }
        }

        val missingDieselRaw = (totalDieselNeeded - dieselLiters).coerceAtLeast(0.0)
        val missingElecRaw = (totalElecNeeded - electricityMWh).coerceAtLeast(0.0)

        // Robustní epsilon tolerance: rozdíl menší než 0.05 l nebo 0.005 MWh se považuje za dostatečný
        val isDieselSufficient = missingDieselRaw <= 0.05
        val isElecSufficient = missingElecRaw <= 0.005

        val missingDiesel = if (isDieselSufficient) 0.0 else missingDieselRaw
        val missingElec = if (isElecSufficient) 0.0 else missingElecRaw

        val costDiesel = if (missingDiesel > 0.0) {
            (kotlin.math.ceil(missingDiesel) * fuelPrices.dieselPerLiter).toLong().coerceAtLeast(1L)
        } else 0L

        val costElec = if (missingElec > 0.0) {
            val roundedMWh = kotlin.math.ceil(missingElec * 100.0) / 100.0
            (roundedMWh * fuelPrices.electricityPerMWh).toLong().coerceAtLeast(1L)
        } else 0L

        return FuelRequirement(
            requiredDieselLiters = totalDieselNeeded,
            requiredElectricityMWh = totalElecNeeded,
            missingDieselLiters = missingDiesel,
            missingElectricityMWh = missingElec,
            costToRefuelMissing = costDiesel + costElec,
            isSufficient = isDieselSufficient && isElecSufficient
        )
    }
}

data class FuelRequirement(
    val requiredDieselLiters: Double,
    val requiredElectricityMWh: Double,
    val missingDieselLiters: Double,
    val missingElectricityMWh: Double,
    val costToRefuelMissing: Long,
    val isSufficient: Boolean
)
