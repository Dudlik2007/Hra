package com.example.dopravce.model

/**
 * Logická reprezentace vlakové soupravy (Consist).
 * Souprava nesmí vytvářet duplikáty fyzických vozidel.
 * Sdružuje reference na existující vlastněná vozidla (leadUnit a připojená vozidla).
 */
data class TrainCompositionSummary(
    val id: String, // ID vedoucího vozidla
    val customName: String,
    val leadUnit: OwnedTrainUnit,
    val attachedUnits: List<OwnedTrainUnit>,
    val attachedCars: List<OwnedTrainUnit>,
    val allVehicles: List<OwnedTrainUnit>,
    val totalSeats: Int,
    val totalVehicleCount: Int,
    val avgCondition: Int,
    val minCondition: Int,
    val hasEtcs: Boolean,
    val hasWifi: Boolean,
    val traction: TractionType,
    val totalFuelPer100Km: Double,
    val assignedRouteId: String?,
    val isLowFloor: Boolean
) {
    val isLocomotiveAlone: Boolean
        get() {
            val leadSpec = TrainCatalog.getById(leadUnit.specId)
            return leadSpec.kind == VehicleKind.LOCOMOTIVE && attachedCars.isEmpty() && attachedUnits.isEmpty()
        }
}

object TrainCompositionHelper {

    /**
     * Zrekonstruuje všechny aktivní provozní soupravy z fyzického inventáře ownedTrains.
     * Každé vozidlo je fyzicky uloženo pouze jednou v state.ownedTrains.
     */
    fun buildCompositions(
        ownedTrains: List<OwnedTrainUnit>,
        activeContracts: List<ActiveContract> = emptyList()
    ): List<TrainCompositionSummary> {
        val attachedVehicleIds = ownedTrains.flatMap { it.attachedCarIds }.toSet()

        // Hnací stroje (jednotky a lokomotivy), které nejsou zapojeny jako vagon pod jiným strojem
        val leadUnits = ownedTrains.filter { unit ->
            val spec = TrainCatalog.getById(unit.specId)
            spec.canLeadTrain && !attachedVehicleIds.contains(unit.id)
        }

        return leadUnits.map { lead ->
            val leadSpec = TrainCatalog.getById(lead.specId)
            val attachedVehicles = lead.attachedCarIds.mapNotNull { carId ->
                ownedTrains.find { it.id == carId }
            }

            val attachedUnits = attachedVehicles.filter {
                TrainCatalog.getById(it.specId).kind == VehicleKind.UNIT
            }
            val attachedCars = attachedVehicles.filter {
                TrainCatalog.getById(it.specId).kind == VehicleKind.PASSENGER_CAR
            }
            val allVehicles = listOf(lead) + attachedVehicles

            val totalSeats = allVehicles.sumOf { TrainCatalog.getById(it.specId).seats }
            val avgCond = if (allVehicles.isNotEmpty()) allVehicles.map { it.conditionPercent }.average().toInt() else 100
            val minCond = allVehicles.minOfOrNull { it.conditionPercent } ?: 100
            val totalFuel = allVehicles.sumOf { TrainCatalog.getById(it.specId).fuelPer100Km }
            val isLowFloor = allVehicles.any { TrainCatalog.getById(it.specId).isLowFloor }
            val hasWifi = allVehicles.any { it.hasWifi }
            val assignedRoute = lead.assignedRouteId ?: activeContracts.find { it.assignedTrainUnitIds.contains(lead.id) }?.routeId

            TrainCompositionSummary(
                id = lead.id,
                customName = lead.customName,
                leadUnit = lead,
                attachedUnits = attachedUnits,
                attachedCars = attachedCars,
                allVehicles = allVehicles,
                totalSeats = totalSeats,
                totalVehicleCount = allVehicles.size,
                avgCondition = avgCond,
                minCondition = minCond,
                hasEtcs = lead.hasEtcs,
                hasWifi = hasWifi,
                traction = leadSpec.traction,
                totalFuelPer100Km = totalFuel,
                assignedRouteId = assignedRoute,
                isLowFloor = isLowFloor
            )
        }
    }

    /**
     * Vrátí vozidla, která lze připojit k danému vedoucímu vozidlu:
     * - Osobní / přípojné vozy
     * - Další motorové jednotky (např. 2x 810 nebo 810 + 814)
     * Nesmí jít o samotné vedoucí vozidlo, vozidlo již k němu připojené, ani vozidlo zapojené v jiné soupravě.
     */
    fun getAvailableVehiclesToAttach(
        lead: OwnedTrainUnit,
        ownedTrains: List<OwnedTrainUnit>
    ): List<OwnedTrainUnit> {
        val allAttachedIds = ownedTrains.flatMap { it.attachedCarIds }.toSet()
        return ownedTrains.filter { candidate ->
            candidate.id != lead.id &&
            !lead.attachedCarIds.contains(candidate.id) &&
            !allAttachedIds.contains(candidate.id)
        }
    }
}
