package com.example.dopravce.model

import kotlin.random.Random

/**
 * Pohlaví pro generování náhodných českých jmen personálu.
 */
enum class CrewGender(val displayName: String) {
    MALE("Muž"),
    FEMALE("Žena"),
    ANY("Mix")
}

/**
 * Kariérní postup lokomotivních a vlakových čet podle odjetých kol.
 */
enum class CareerTier(
    val title: String,
    val badgeShort: String,
    val minRounds: Int,
    val nextTierRounds: Int?,
    val punctualityBonusPercent: Int,
    val breakdownReductionPercent: Int,
    val satisfactionRevenueBonusPercent: Int
) {
    ZACVIK(
        title = "Zácvik",
        badgeShort = "Zácvik",
        minRounds = 0,
        nextTierRounds = 5,
        punctualityBonusPercent = 0,
        breakdownReductionPercent = 0,
        satisfactionRevenueBonusPercent = 0
    ),
    ZKUSENY(
        title = "Zkušený",
        badgeShort = "Zkušený",
        minRounds = 5,
        nextTierRounds = 12,
        punctualityBonusPercent = 1,
        breakdownReductionPercent = 2,
        satisfactionRevenueBonusPercent = 1
    ),
    SENIOR(
        title = "Senior",
        badgeShort = "Senior",
        minRounds = 12,
        nextTierRounds = 24,
        punctualityBonusPercent = 2,
        breakdownReductionPercent = 4,
        satisfactionRevenueBonusPercent = 2
    ),
    INSTRUKTOR(
        title = "Instruktor",
        badgeShort = "Instruktor",
        minRounds = 24,
        nextTierRounds = null,
        punctualityBonusPercent = 4,
        breakdownReductionPercent = 6,
        satisfactionRevenueBonusPercent = 3
    );

    fun progressToNext(experienceRounds: Int): Float {
        val next = nextTierRounds ?: return 1f
        val span = (next - minRounds).coerceAtLeast(1)
        val current = (experienceRounds - minRounds).coerceIn(0, span)
        return current.toFloat() / span.toFloat()
    }

    fun roundsToNext(experienceRounds: Int): Int {
        val next = nextTierRounds ?: return 0
        return (next - experienceRounds).coerceAtLeast(0)
    }

    companion object {
        fun fromRounds(experienceRounds: Int): CareerTier {
            return when {
                experienceRounds >= INSTRUKTOR.minRounds -> INSTRUKTOR
                experienceRounds >= SENIOR.minRounds -> SENIOR
                experienceRounds >= ZKUSENY.minRounds -> ZKUSENY
                else -> ZACVIK
            }
        }
    }
}

/**
 * Generátor přirozených českých jmen a příjmení se správným přechýlením.
 */
object CzechCrewNameGenerator {

    private val maleFirstNames = listOf(
        "Jan", "Petr", "Tomáš", "Lukáš", "Jakub", "Martin", "Ondřej", "Pavel",
        "Jiří", "Karel", "David", "Michal", "Marek", "Filip", "Adam", "Matěj",
        "Vojtěch", "Jaroslav", "Zdeněk", "František", "Radek", "Václav", "Roman",
        "Daniel", "Aleš", "Štěpán", "Milan", "Vladimír", "Stanislav", "Patrik",
        "Jindřich", "Antonín", "Josef", "Dominik", "Libor", "Miroslav"
    )

    private val femaleFirstNames = listOf(
        "Jana", "Petra", "Lucie", "Kateřina", "Tereza", "Hana", "Lenka", "Markéta",
        "Veronika", "Barbora", "Michaela", "Klára", "Eva", "Alena", "Anna", "Zuzana",
        "Martina", "Jitka", "Ivana", "Marie", "Nikola", "Kristýna", "Simona", "Andrea",
        "Pavlína", "Eliška", "Adéla", "Karolína", "Natálie", "Monika", "Helena", "Věra",
        "Šárka", "Dagmar", "Irena", "Denisa"
    )

    private val surnamePairs: List<Pair<String, String>> = listOf(
        "Novák" to "Nováková",
        "Svoboda" to "Svobodová",
        "Novotný" to "Novotná",
        "Dvořák" to "Dvořáková",
        "Černý" to "Černá",
        "Procházka" to "Procházková",
        "Kučera" to "Kučerová",
        "Veselý" to "Veselá",
        "Horák" to "Horáková",
        "Němec" to "Němcová",
        "Pokorný" to "Pokorná",
        "Marek" to "Marková",
        "Pospíšil" to "Pospíšilová",
        "Hájek" to "Hájková",
        "Jelínek" to "Jelínková",
        "Král" to "Králová",
        "Růžička" to "Růžičková",
        "Beneš" to "Benešová",
        "Fiala" to "Fialová",
        "Sedláček" to "Sedláčková",
        "Doležal" to "Doležalová",
        "Zeman" to "Zemanová",
        "Kolář" to "Kolářová",
        "Navrátil" to "Navrátilová",
        "Čermák" to "Čermáková",
        "Vaněk" to "Vaňková",
        "Urban" to "Urbanová",
        "Bláha" to "Bláhová",
        "Kříž" to "Křížová",
        "Kovář" to "Kovářová",
        "Kratochvíl" to "Kratochvílová",
        "Bartoš" to "Bartošová",
        "Vlček" to "Vlčková",
        "Polák" to "Poláková",
        "Konečný" to "Konečná",
        "Malý" to "Malá",
        "Šimek" to "Šimková",
        "Krejčí" to "Krejčí",
        "Šťastný" to "Šťastná",
        "Říha" to "Říhová",
        "Matějka" to "Matějková",
        "Kadlec" to "Kadlecová"
    )

    fun generateName(
        gender: CrewGender = CrewGender.ANY,
        existingNames: Set<String> = emptySet(),
        random: Random = Random.Default
    ): String {
        val normalizedExisting = existingNames.map { it.trim().lowercase() }.toSet()
        for (attempt in 0 until 80) {
            val useFemale = when (gender) {
                CrewGender.MALE -> false
                CrewGender.FEMALE -> true
                CrewGender.ANY -> random.nextBoolean()
            }
            val candidate = if (useFemale) {
                val first = femaleFirstNames[random.nextInt(femaleFirstNames.size)]
                val last = surnamePairs[random.nextInt(surnamePairs.size)].second
                "$first $last"
            } else {
                val first = maleFirstNames[random.nextInt(maleFirstNames.size)]
                val last = surnamePairs[random.nextInt(surnamePairs.size)].first
                "$first $last"
            }
            if (!normalizedExisting.contains(candidate.lowercase())) {
                return candidate
            }
        }
        // Bezpečný deterministický fallback pokud by bylo vyčerpáno celé kombinatorické pole
        val useFemale = gender == CrewGender.FEMALE
        val first = if (useFemale) femaleFirstNames.random(random) else maleFirstNames.random(random)
        val last = if (useFemale) surnamePairs.random(random).second else surnamePairs.random(random).first
        var suffix = 2
        while (normalizedExisting.contains("$first $last $suffix".lowercase())) {
            suffix++
        }
        return "$first $last $suffix"
    }

    fun generateNames(
        count: Int,
        gender: CrewGender = CrewGender.ANY,
        existingNames: Set<String> = emptySet(),
        random: Random = Random.Default
    ): List<String> {
        if (count <= 0) return emptyList()
        val used = existingNames.toMutableSet()
        val result = ArrayList<String>(count)
        repeat(count) {
            val generated = generateName(gender = gender, existingNames = used, random = random)
            used.add(generated)
            result.add(generated)
        }
        return result
    }
}

/**
 * Pokrytí jednotlivé aktivní linky posádkami a kvalifikacemi.
 */
data class RouteCrewCoverage(
    val contractId: String,
    val routeId: String,
    val routeCode: String,
    val routeName: String,
    val requiredTraction: TractionType,
    val requiresEtcs: Boolean,
    val assignedTrainCount: Int,
    val totalCars: Int,
    val leadingUnitsCount: Int,
    val driversNeeded: Int,
    val driversAssigned: Int,
    val qualifiedDriversAssigned: Int,
    val missingElectricDrivers: Int,
    val missingDieselDrivers: Int,
    val missingEtcsDrivers: Int,
    val vlakvedouciNeeded: Int,
    val vlakvedouciAssigned: Int,
    val pruvodciNeeded: Int,
    val pruvodciAssigned: Int,
    val isOperational: Boolean,
    val isCrewComplete: Boolean,
    val warningMessage: String?
)

/**
 * Souhrnný stav pokrytí všech aktivních linek lokomotivními a vlakovými četami.
 */
data class FleetCrewCoverageSummary(
    val routeCoverages: List<RouteCrewCoverage>,
    val totalDriversNeeded: Int,
    val totalDriversAssigned: Int,
    val totalDriversAvailable: Int,
    val totalQualifiedDriversAssigned: Int,
    val totalVlakvedouciNeeded: Int,
    val totalVlakvedouciAssigned: Int,
    val totalVlakvedouciAvailable: Int,
    val totalPruvodciNeeded: Int,
    val totalPruvodciAssigned: Int,
    val totalPruvodciAvailable: Int,
    val missingDriversCount: Int,
    val missingVlakvedouciCount: Int,
    val missingPruvodciCount: Int,
    val missingElectricQualificationCount: Int,
    val missingDieselQualificationCount: Int,
    val missingEtcsQualificationCount: Int,
    val reserveDriversCount: Int,
    val reserveConductorsCount: Int,
    val isAllRoutesOperational: Boolean,
    val isAllCrewsComplete: Boolean
)

data class AutoDispatchResult(
    val drivers: List<TrainDriver>,
    val conductors: List<TrainConductor>,
    val summary: FleetCrewCoverageSummary
)

/**
 * Automatický dispečink lokomotivních a vlakových čet bez nutnosti ručního přidělování.
 */
object CrewDispatchEngine {

    private data class ActiveLeadSlot(
        val contract: ActiveContract,
        val route: RailwayRoute,
        val unit: OwnedTrainUnit,
        val spec: TrainSpecification,
        val effectiveTraction: TractionType,
        val requiresEtcs: Boolean
    )

    fun autoAssignCrews(state: GameState): AutoDispatchResult {
        val activeContractsWithUnits = state.activeContracts.mapNotNull { contract ->
            val route = RouteCatalog.getById(contract.routeId)
            val units = state.ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }
            Triple(contract, route, units)
        }

        // 1. Vytvoříme sloty pro všechny hnací jednotky na aktivních linkách
        val leadSlots = mutableListOf<ActiveLeadSlot>()
        activeContractsWithUnits.forEach { (contract, route, units) ->
            units.forEach { unit ->
                val spec = TrainCatalog.getById(unit.specId)
                if (spec.canLeadTrain) {
                    val traction = if (spec.traction == TractionType.NONE) route.traction else spec.traction
                    leadSlots.add(
                        ActiveLeadSlot(
                            contract = contract,
                            route = route,
                            unit = unit,
                            spec = spec,
                            effectiveTraction = traction,
                            requiresEtcs = route.requiresEtcs
                        )
                    )
                }
            }
        }

        // Řazení strojvedoucích od nejzkušenějších
        val sortedDriverIndices = state.drivers.indices.sortedWith(
            compareByDescending<Int> { state.drivers[it].experienceRounds }
                .thenBy { state.drivers[it].id }
        )
        val remainingDriverIndices = sortedDriverIndices.toMutableList()
        val driverAssignments = mutableMapOf<Int, String>() // driverIndex -> trainUnitId
        val slotToDriver = mutableMapOf<String, TrainDriver>() // unitId -> TrainDriver

        // Průchod A: přesná shoda trakce + ETCS (koridory mají přednost při shodě ETCS)
        val prioritizedSlots = leadSlots.sortedWith(
            compareByDescending<ActiveLeadSlot> { it.requiresEtcs }
                .thenByDescending { it.effectiveTraction == TractionType.ELECTRIC }
                .thenBy { it.route.code }
        )
        prioritizedSlots.forEach { slot ->
            val matchIdx = remainingDriverIndices.firstOrNull { idx ->
                val d = state.drivers[idx]
                d.isQualifiedFor(slot.effectiveTraction, slot.requiresEtcs)
            }
            if (matchIdx != null) {
                remainingDriverIndices.remove(matchIdx)
                driverAssignments[matchIdx] = slot.unit.id
                slotToDriver[slot.unit.id] = state.drivers[matchIdx]
            }
        }

        // Průchod B: shoda trakce (chybí ETCS, ale trakčně způsobilý)
        prioritizedSlots.forEach { slot ->
            if (!slotToDriver.containsKey(slot.unit.id)) {
                val matchIdx = remainingDriverIndices.firstOrNull { idx ->
                    state.drivers[idx].qualifiedTractions.contains(slot.effectiveTraction)
                }
                if (matchIdx != null) {
                    remainingDriverIndices.remove(matchIdx)
                    driverAssignments[matchIdx] = slot.unit.id
                    slotToDriver[slot.unit.id] = state.drivers[matchIdx]
                }
            }
        }

        // Průchod C: nouzové přiřazení volného strojvedoucího (pro zobrazení varování chybějící kvalifikace)
        prioritizedSlots.forEach { slot ->
            if (!slotToDriver.containsKey(slot.unit.id)) {
                val matchIdx = remainingDriverIndices.firstOrNull()
                if (matchIdx != null) {
                    remainingDriverIndices.remove(matchIdx)
                    driverAssignments[matchIdx] = slot.unit.id
                    slotToDriver[slot.unit.id] = state.drivers[matchIdx]
                }
            }
        }

        val updatedDrivers = state.drivers.mapIndexed { idx, driver ->
            val assignedUnitId = driverAssignments[idx]
            if (driver.assignedTrainUnitId == assignedUnitId) driver
            else driver.copy(assignedTrainUnitId = assignedUnitId)
        }

        // 2. Automatické přidělení vlakových čet k aktivním linkám
        val sortedConductorIndices = state.conductors.indices.sortedWith(
            compareByDescending<Int> { state.conductors[it].experienceRounds }
                .thenBy { state.conductors[it].id }
        )
        val remainingVlakvedouci = sortedConductorIndices.filter {
            state.conductors[it].role == ConductorRole.VLAKVEDOUCI
        }.toMutableList()
        val remainingPruvodci = sortedConductorIndices.filter {
            state.conductors[it].role == ConductorRole.PRUVODCI
        }.toMutableList()

        val conductorAssignments = mutableMapOf<Int, String>() // conductorIndex -> routeId
        val contractAssignedVlakvedouci = mutableMapOf<String, Int>()
        val contractAssignedPruvodci = mutableMapOf<String, Int>()

        // Nejprve povinné obsazení vlakvedoucích (2+ vozů) a povinných průvodčích (6+ vozů)
        val routesOrderedByCars = activeContractsWithUnits
            .filter { (_, _, units) -> units.isNotEmpty() }
            .sortedByDescending { (_, _, units) -> units.sumOf { it.getTotalVehicleCount() } }

        routesOrderedByCars.forEach { (contract, _, units) ->
            val totalCars = units.sumOf { it.getTotalVehicleCount() }
            if (totalCars >= 2 && remainingVlakvedouci.isNotEmpty()) {
                val idx = remainingVlakvedouci.removeAt(0)
                conductorAssignments[idx] = contract.routeId
                contractAssignedVlakvedouci[contract.routeId] = (contractAssignedVlakvedouci[contract.routeId] ?: 0) + 1
            }
        }

        routesOrderedByCars.forEach { (contract, _, units) ->
            val totalCars = units.sumOf { it.getTotalVehicleCount() }
            if (totalCars >= 6 && remainingPruvodci.isNotEmpty()) {
                val idx = remainingPruvodci.removeAt(0)
                conductorAssignments[idx] = contract.routeId
                contractAssignedPruvodci[contract.routeId] = (contractAssignedPruvodci[contract.routeId] ?: 0) + 1
            }
        }

        // Volitelný posilový průvodčí pro 2–5 vozové soupravy (pouze pokud už mají vlakvedoucího)
        routesOrderedByCars.forEach { (contract, _, units) ->
            val totalCars = units.sumOf { it.getTotalVehicleCount() }
            val hasVlakvedouci = (contractAssignedVlakvedouci[contract.routeId] ?: 0) > 0
            val hasPruvodci = (contractAssignedPruvodci[contract.routeId] ?: 0) > 0
            if (totalCars in 2..5 && hasVlakvedouci && !hasPruvodci && remainingPruvodci.isNotEmpty()) {
                val idx = remainingPruvodci.removeAt(0)
                conductorAssignments[idx] = contract.routeId
                contractAssignedPruvodci[contract.routeId] = 1
            }
        }

        val updatedConductors = state.conductors.mapIndexed { idx, conductor ->
            val assignedRouteId = conductorAssignments[idx]
            if (conductor.assignedRouteId == assignedRouteId) conductor
            else conductor.copy(assignedRouteId = assignedRouteId)
        }

        // 3. Vyhodnocení pokrytí každé linky
        val routeCoverages = activeContractsWithUnits.map { (contract, route, units) ->
            val totalCars = units.sumOf { it.getTotalVehicleCount() }
            val leadUnits = units.filter { TrainCatalog.getById(it.specId).canLeadTrain }
            val leadingCount = leadUnits.size

            val crewEval = if (units.isEmpty()) {
                CrewRequirementStatus(0, 0, 0, 0, 0, 0, false, "Na linku nejsou přiřazena žádná vozidla.")
            } else {
                val assignedDrv = leadUnits.count { u -> updatedDrivers.any { it.assignedTrainUnitId == u.id } }
                val assignedVlak = contractAssignedVlakvedouci[contract.routeId] ?: 0
                val assignedPruv = contractAssignedPruvodci[contract.routeId] ?: 0
                CrewRules.evaluateCrew(
                    carCount = totalCars,
                    driversCount = assignedDrv,
                    vlakvedouciCount = assignedVlak,
                    pruvodciCount = assignedPruv,
                    leadingUnitsCount = leadingCount
                )
            }

            var qualifiedDriversCount = 0
            var missingElectric = 0
            var missingDiesel = 0
            var missingEtcs = 0

            leadUnits.forEach { u ->
                val spec = TrainCatalog.getById(u.specId)
                val driver = updatedDrivers.find { it.assignedTrainUnitId == u.id }
                if (driver != null) {
                    val traction = if (spec.traction == TractionType.NONE) route.traction else spec.traction
                    val tractionOk = driver.qualifiedTractions.contains(traction)
                    val etcsOk = !route.requiresEtcs || driver.hasEtcsQualification
                    if (tractionOk && etcsOk) {
                        qualifiedDriversCount++
                    } else {
                        if (!tractionOk && traction == TractionType.ELECTRIC) missingElectric++
                        if (!tractionOk && traction == TractionType.DIESEL) missingDiesel++
                        if (!etcsOk) missingEtcs++
                    }
                }
            }

            val hasTractionMismatch = route.traction == TractionType.DIESEL &&
                leadUnits.any { TrainCatalog.getById(it.specId).traction == TractionType.ELECTRIC }
            val isOperational = units.isNotEmpty() && !hasTractionMismatch &&
                crewEval.driversAssigned >= crewEval.driversNeeded
            val isFullyQualified = missingElectric == 0 && missingDiesel == 0 && missingEtcs == 0
            val isComplete = isOperational && crewEval.isCrewComplete && isFullyQualified

            val warning = when {
                units.isEmpty() -> "Na linku nejsou v Depu nasazena žádná vozidla."
                hasTractionMismatch -> "Elektrické vozidlo nemůže na nezatrolejovanou trať."
                crewEval.driversAssigned < crewEval.driversNeeded ->
                    "Chybí ${crewEval.driversNeeded - crewEval.driversAssigned} strojvedoucí – vlak nevyjede!"
                missingElectric > 0 ->
                    "Chybí oprávnění na elektrickou trakci u $missingElectric strojvedoucího!"
                missingDiesel > 0 ->
                    "Chybí oprávnění na dieselovou trakci u $missingDiesel strojvedoucího!"
                missingEtcs > 0 ->
                    "Chybí certifikace ETCS u $missingEtcs strojvedoucího pro koridorovou linku!"
                crewEval.vlakvedouciAssigned < crewEval.vlakvedouciNeeded ->
                    "Chybí povinný vlakvedoucí pro soupravu o $totalCars vozech."
                crewEval.pruvodciAssigned < crewEval.pruvodciNeeded ->
                    "Chybí povinný průvodčí pro dlouhou soupravu ($totalCars vozů)."
                else -> null
            }

            RouteCrewCoverage(
                contractId = contract.contractId,
                routeId = route.id,
                routeCode = route.code,
                routeName = route.name,
                requiredTraction = route.traction,
                requiresEtcs = route.requiresEtcs,
                assignedTrainCount = units.size,
                totalCars = totalCars,
                leadingUnitsCount = leadingCount,
                driversNeeded = crewEval.driversNeeded,
                driversAssigned = crewEval.driversAssigned,
                qualifiedDriversAssigned = qualifiedDriversCount,
                missingElectricDrivers = missingElectric,
                missingDieselDrivers = missingDiesel,
                missingEtcsDrivers = missingEtcs,
                vlakvedouciNeeded = crewEval.vlakvedouciNeeded,
                vlakvedouciAssigned = crewEval.vlakvedouciAssigned,
                pruvodciNeeded = crewEval.pruvodciNeeded,
                pruvodciAssigned = crewEval.pruvodciAssigned,
                isOperational = isOperational,
                isCrewComplete = isComplete,
                warningMessage = warning
            )
        }

        val totalDriversNeeded = routeCoverages.sumOf { it.driversNeeded }
        val totalDriversAssigned = routeCoverages.sumOf { it.driversAssigned }
        val totalQualifiedAssigned = routeCoverages.sumOf { it.qualifiedDriversAssigned }
        val totalVlakNeeded = routeCoverages.sumOf { it.vlakvedouciNeeded }
        val totalVlakAssigned = routeCoverages.sumOf { it.vlakvedouciAssigned }
        val totalPruvNeeded = routeCoverages.sumOf { it.pruvodciNeeded }
        val totalPruvAssigned = routeCoverages.sumOf { it.pruvodciAssigned }

        val summary = FleetCrewCoverageSummary(
            routeCoverages = routeCoverages,
            totalDriversNeeded = totalDriversNeeded,
            totalDriversAssigned = totalDriversAssigned,
            totalDriversAvailable = updatedDrivers.size,
            totalQualifiedDriversAssigned = totalQualifiedAssigned,
            totalVlakvedouciNeeded = totalVlakNeeded,
            totalVlakvedouciAssigned = totalVlakAssigned,
            totalVlakvedouciAvailable = updatedConductors.count { it.role == ConductorRole.VLAKVEDOUCI },
            totalPruvodciNeeded = totalPruvNeeded,
            totalPruvodciAssigned = totalPruvAssigned,
            totalPruvodciAvailable = updatedConductors.count { it.role == ConductorRole.PRUVODCI },
            missingDriversCount = (totalDriversNeeded - totalDriversAssigned).coerceAtLeast(0),
            missingVlakvedouciCount = (totalVlakNeeded - totalVlakAssigned).coerceAtLeast(0),
            missingPruvodciCount = (totalPruvNeeded - totalPruvAssigned).coerceAtLeast(0),
            missingElectricQualificationCount = routeCoverages.sumOf { it.missingElectricDrivers },
            missingDieselQualificationCount = routeCoverages.sumOf { it.missingDieselDrivers },
            missingEtcsQualificationCount = routeCoverages.sumOf { it.missingEtcsDrivers },
            reserveDriversCount = updatedDrivers.count { it.assignedTrainUnitId == null },
            reserveConductorsCount = updatedConductors.count { it.assignedRouteId == null },
            isAllRoutesOperational = routeCoverages.all { it.isOperational },
            isAllCrewsComplete = routeCoverages.all { it.isCrewComplete }
        )

        return AutoDispatchResult(
            drivers = updatedDrivers,
            conductors = updatedConductors,
            summary = summary
        )
    }

    fun evaluateFleetCoverage(state: GameState): FleetCrewCoverageSummary {
        return autoAssignCrews(state).summary
    }
}
