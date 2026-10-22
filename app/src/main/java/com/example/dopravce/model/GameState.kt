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
    val summaryNarrative: String
)

data class GameState(
    val currentRound: Int = 0,
    val companyName: String = "RegioBohemia s.r.o.",
    val hasChosenInitialName: Boolean = false,
    val money: Long = 1_000_000L,
    val dieselLiters: Double = 1_500.0,
    val electricityMWh: Double = 0.0,
    val coffeeBags: Int = 5,
    val reputation: Int = 60, // 0..100
    val passengerSatisfaction: Int = 75, // 0..100
    val hasSafetyCertificate: Boolean = false, // JOB (Jednotné osvědčení o bezpečnosti)
    val hasTransportLicense: Boolean = false, // Licence k provozování drážní dopravy
    val ownedTrains: List<OwnedTrainUnit> = listOf(
        OwnedTrainUnit(
            id = "unit_810_1",
            specId = TrainCatalog.SPEC_810.id,
            customName = "810 141-8 (Rakovník)",
            conditionPercent = 85
        ),
        OwnedTrainUnit(
            id = "unit_810_2",
            specId = TrainCatalog.SPEC_810.id,
            customName = "810 280-4 (Kralovice)",
            conditionPercent = 90
        )
    ),
    val activeContracts: List<ActiveContract> = emptyList(),
    val drivers: List<TrainDriver> = listOf(
        TrainDriver(
            id = "driver_1",
            name = "Karel Procházka",
            licenseNumber = "CZ/DU-2018/01942",
            salaryPerRound = 38_000L,
            assignedTrainUnitId = "unit_810_1",
            experienceRounds = 5
        ),
        TrainDriver(
            id = "driver_2",
            name = "Miroslav Novotný",
            licenseNumber = "CZ/DU-2020/03108",
            salaryPerRound = 38_000L,
            assignedTrainUnitId = "unit_810_2",
            experienceRounds = 3
        )
    ),
    val conductors: List<TrainConductor> = emptyList(),
    val activeServices: List<ActiveService> = emptyList(),
    val activeLoans: List<BankLoan> = emptyList(),
    val currentDialogNodeId: String = "entry",
    val currentActiveEvent: GameEvent? = null,
    val lastEventOutcome: String? = null,
    val lastRoundSummary: RoundSummary? = null,
    val fuelPrices: FuelPrices = FuelPrices(),
    val isGameOver: Boolean = false,
    val gameOverTitle: String? = null,
    val gameOverMessage: String? = null,
    val maxRounds: Int = 25,
    val isEndlessMode: Boolean = false,
    val gameModeRounds: Int = 25,
    val totalPassengersAllTime: Long = 0L,
    val hasSeenTutorial: Boolean = false,
    val lastSavedTimestamp: Long = System.currentTimeMillis()
) {
    val totalFleetValue: Long
        get() = ownedTrains.sumOf { unit ->
            val spec = TrainCatalog.getById(unit.specId)
            (spec.purchaseCost * (unit.conditionPercent / 100.0)).toLong()
        }

    val totalCompanyWealth: Long
        get() = money + totalFleetValue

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

    fun getCrewStatusForContract(contract: ActiveContract): CrewRequirementStatus {
        val assignedUnits = ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
        val totalCars = assignedUnits.sumOf { it.getTotalVehicleCount() }
        val assignedDrivers = drivers.count { d -> assignedUnits.any { it.id == d.assignedTrainUnitId } }
        val assignedVlakvedouci = conductors.count { it.assignedRouteId == contract.routeId && it.role == ConductorRole.VLAKVEDOUCI }
        val assignedPruvodci = conductors.count { it.assignedRouteId == contract.routeId && it.role == ConductorRole.PRUVODCI }

        return CrewRules.evaluateCrew(
            carCount = totalCars,
            driversCount = if (assignedDrivers > 0) assignedDrivers else drivers.size.coerceAtMost(assignedUnits.size),
            vlakvedouciCount = if (assignedVlakvedouci > 0) assignedVlakvedouci else conductors.count { it.role == ConductorRole.VLAKVEDOUCI },
            pruvodciCount = if (assignedPruvodci > 0) assignedPruvodci else conductors.count { it.role == ConductorRole.PRUVODCI }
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
