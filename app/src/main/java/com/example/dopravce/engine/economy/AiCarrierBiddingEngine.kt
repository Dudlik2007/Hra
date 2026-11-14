package com.example.dopravce.engine.economy

import com.example.dopravce.model.*
import com.example.dopravce.model.route.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Konkrétní sestava vozidel navržená AI dopravcem pro vyhodnocovaný tendr.
 */
data class AiFleetSelection(
    val leadSpec: TrainSpecification,
    val carSpec: TrainSpecification?,
    val carsPerSet: Int,
    val consistSpecs: List<TrainSpecification>,
    val totalSeatsPerTrain: Int,
    val grossWeightTons: Double,
    val trainCapexPerSet: Long,
    val hasEtcs: Boolean,
    val isLowFloor: Boolean
) {
    val proposedSpecIds: List<String>
        get() = if (carSpec != null && carsPerSet > 1) {
            listOf(leadSpec.id, carSpec.id)
        } else {
            listOf(leadSpec.id)
        }

    val proposedNames: List<String>
        get() = if (carSpec != null && carsPerSet > 1) {
            listOf(leadSpec.modelName, "${carsPerSet - 1}x ${carSpec.modelName}")
        } else {
            listOf(leadSpec.modelName)
        }
}

/**
 * Detailní rozpad ekonomické kalkulace AI dopravce pro danou zakázku (10 povinných faktorů).
 */
data class AiCostBreakdown(
    val vlKmPerRound: Int,
    val neededSets: Int,
    val carsPerSet: Int,
    val cycleMinutes: Int,
    val emptyKm: Int,
    val trackCost: Long,
    val energyCost: Long,
    val crewCost: Long,
    val maintenanceCost: Long,
    val depreciationCost: Long,
    val emptyKmCost: Long,
    val cycleBurdenCost: Long,
    val capacityScarcityPenalty: Long,
    val marginalCashCost: Long,
    val totalEconomicCost: Long,
    val estimatedPassengers: Int,
    val estimatedTicketRevenue: Long,
    val chosenMargin: Double,
    val requestedCompensation: Long,
    val expectedNetProfit: Long,
    val fleetUtilizationAfter: Double
)

/**
 * Výsledek rozhodování AI dopravce o účasti v soutěži a tvorbě ceny.
 */
sealed class AiBidDecision {
    data class Accepted(
        val bid: TenderBid,
        val breakdown: AiCostBreakdown,
        val notes: String
    ) : AiBidDecision()

    data class Rejected(
        val carrierId: String,
        val carrierName: String,
        val reason: String,
        val breakdown: AiCostBreakdown? = null
    ) : AiBidDecision()
}

/**
 * Výsledek provozu jedné konkurenční smlouvy v jednom herním kole.
 */
data class AiContractRoundOutcome(
    val carrierId: String,
    val routeId: String,
    val passengersCarried: Int,
    val ticketRevenue: Long,
    val compensationRevenue: Long,
    val bonuses: Long,
    val trackCost: Long,
    val energyCost: Long,
    val crewCost: Long,
    val maintenanceCost: Long,
    val emptyKmCost: Long,
    val depreciationCost: Long,
    val penalties: Long,
    val cashNetProfit: Long,
    val economicNetProfit: Long,
    val punctualityPercent: Int
)

/**
 * Centrální ekonomický a strategický engine pro konkurenční AI dopravce.
 *
 * Pravidla návrhu:
 * - AI nikdy nečte nabídky ostatních AI ani nabídku hráče (nulový podvod).
 * - Cena nabídky vychází ze skutečných provozních nákladů souprav z TrainCatalog,
 *   sazebníku SŽ 2027, cen energií, mezd čety, údržby, odpisů, přístavných prázdných km,
 *   časové náročnosti oběhu, kapacitního vytížení flotily, finančního zdraví a konkurenčního tlaku.
 */
object AiCarrierBiddingEngine {

    /**
     * Vybere pro profil AI dopravce reálně nasaditelnou soupravu splňující technické parametry trati.
     */
    fun selectConsistForRoute(
        profile: AiCarrierProfile,
        route: RailwayRoute,
        requirements: TenderRequirements
    ): AiFleetSelection? {
        val requiredTraction = requirements.requiredTraction
        val requiredSeats = requirements.requiredCapacityPerTrain

        val candidateLeads = buildList {
            profile.preferredSpecIds
                .map { TrainCatalog.getById(it) }
                .filter { it.canLeadTrain }
                .forEach { add(it) }
            TrainCatalog.allSpecs
                .filter { it.canLeadTrain && !contains(it) }
                .forEach { add(it) }
        }.filter { lead ->
            lead.traction in profile.allowedTractions &&
                (requiredTraction == TractionType.ELECTRIC || lead.traction == TractionType.DIESEL) &&
                (!requirements.requiresEtcs || lead.hasEtcsDefault || lead.canRetrofitEtcs)
        }

        if (candidateLeads.isEmpty()) return null

        val candidateCars = TrainCatalog.allSpecs.filter { it.isPassengerCar }
            .sortedByDescending { spec ->
                val prefIndex = profile.preferredSpecIds.indexOf(spec.id)
                if (prefIndex >= 0) 100 - prefIndex else 0
            }

        var bestSelection: AiFleetSelection? = null
        var bestScore = Double.MAX_VALUE

        for (lead in candidateLeads) {
            if (lead.kind == VehicleKind.UNIT) {
                val unitsCoupled = ceil(requiredSeats.toDouble() / lead.seats.coerceAtLeast(1)).toInt().coerceIn(1, 3)
                if (unitsCoupled == 1) {
                    val seats = lead.seats
                    val lowFloorOk = !requirements.requiresLowFloor || lead.isLowFloor
                    if (seats >= requiredSeats && lowFloorOk) {
                        val specs = listOf(lead)
                        val selection = buildSelection(lead, null, 1, specs, seats, requirements.requiresEtcs)
                        val score = scoreConsistCandidate(selection, route, profile)
                        if (score < bestScore) {
                            bestScore = score
                            bestSelection = selection
                        }
                    }
                }
                // Možnost připojit přípojný vůz k motorovému vozu (např. 810 + Btax)
                if (lead.traction == TractionType.DIESEL && lead.seats < requiredSeats) {
                    val compatibleCar = candidateCars.firstOrNull { it.id == "spec_btax" || it.id == "spec_bdmtee" }
                    if (compatibleCar != null) {
                        val extraCars = ceil((requiredSeats - lead.seats).toDouble() / compatibleCar.seats.coerceAtLeast(1))
                            .toInt().coerceIn(1, 3)
                        val totalSeats = lead.seats + extraCars * compatibleCar.seats
                        val lowFloorOk = !requirements.requiresLowFloor || lead.isLowFloor || compatibleCar.isLowFloor
                        if (totalSeats >= requiredSeats && lowFloorOk) {
                            val specs = listOf(lead) + List(extraCars) { compatibleCar }
                            val selection = buildSelection(lead, compatibleCar, 1 + extraCars, specs, totalSeats, requirements.requiresEtcs)
                            val score = scoreConsistCandidate(selection, route, profile)
                            if (score < bestScore) {
                                bestScore = score
                                bestSelection = selection
                            }
                        }
                    }
                }
            } else if (lead.kind == VehicleKind.LOCOMOTIVE) {
                for (car in candidateCars) {
                    if (car.id == "spec_btax" && route.category == RouteCategory.EXPRESS) continue
                    val carsNeeded = ceil(requiredSeats.toDouble() / car.seats.coerceAtLeast(1)).toInt().coerceIn(1, 6)
                    val totalSeats = carsNeeded * car.seats
                    val lowFloorOk = !requirements.requiresLowFloor || car.isLowFloor
                    if (totalSeats >= requiredSeats && lowFloorOk) {
                        val specs = listOf(lead) + List(carsNeeded) { car }
                        val selection = buildSelection(lead, car, 1 + carsNeeded, specs, totalSeats, requirements.requiresEtcs)
                        val score = scoreConsistCandidate(selection, route, profile)
                        if (score < bestScore) {
                            bestScore = score
                            bestSelection = selection
                        }
                    }
                }
            }
        }

        return bestSelection
    }

    private fun buildSelection(
        lead: TrainSpecification,
        car: TrainSpecification?,
        carsPerSet: Int,
        specs: List<TrainSpecification>,
        totalSeats: Int,
        routeRequiresEtcs: Boolean
    ): AiFleetSelection {
        val emptyWeight = specs.sumOf { InfrastructureCostCalculator.getEstimatedVehicleWeightTons(it) }
        val grossWeight = emptyWeight + (totalSeats * 0.08)
        val needsRetrofit = routeRequiresEtcs && !lead.hasEtcsDefault && lead.canRetrofitEtcs
        val capex = specs.sumOf { it.purchaseCost } + (if (needsRetrofit) 350_000L else 0L)
        val hasEtcs = lead.hasEtcsDefault || needsRetrofit
        val isLowFloor = specs.any { it.isLowFloor }
        return AiFleetSelection(
            leadSpec = lead,
            carSpec = car,
            carsPerSet = carsPerSet,
            consistSpecs = specs,
            totalSeatsPerTrain = totalSeats,
            grossWeightTons = grossWeight,
            trainCapexPerSet = capex,
            hasEtcs = hasEtcs,
            isLowFloor = isLowFloor
        )
    }

    private fun scoreConsistCandidate(
        selection: AiFleetSelection,
        route: RailwayRoute,
        profile: AiCarrierProfile
    ): Double {
        val prefBonus = if (selection.leadSpec.id in profile.preferredSpecIds) 0.85 else 1.15
        val estVarCost = (selection.consistSpecs.sumOf { it.maintenancePerKm } * route.distanceKm) +
            (selection.grossWeightTons * 0.12 * route.distanceKm)
        val capexAmort = selection.trainCapexPerSet / profile.economicLifeRounds.toDouble() / 120.0
        return (estVarCost + capexAmort) * prefBonus
    }

    /**
     * Hlavní rozhodovací funkce: vyhodnotí všech 10 ekonomických faktorů a buď vytvoří nabídku, nebo zakázku odmítne.
     */
    fun evaluateCarrierBid(
        carrier: FictionalCarrier,
        profile: AiCarrierProfile,
        aiState: AiCarrierState,
        tender: RouteTender,
        route: RailwayRoute,
        market: AiMarketEnvironment = AiMarketEnvironment(),
        activeCompetitorContracts: List<CompetitorContract> = emptyList()
    ): AiBidDecision {
        // 0. Základní technická a provozní způsobilost dopravce pro typ trati
        if (aiState.isBankrupt || aiState.cash < 50_000L) {
            return AiBidDecision.Rejected(carrier.id, carrier.name, "Nedostatek hotovosti na kauci či insolvence dopravce.")
        }
        if (route.category !in profile.allowedCategories) {
            return AiBidDecision.Rejected(carrier.id, carrier.name, "Kategorie linky ${route.category.title} nespadá do strategie dopravce.")
        }
        if (route.traction !in profile.allowedTractions) {
            return AiBidDecision.Rejected(carrier.id, carrier.name, "Dopravce neprovozuje trakci ${route.traction.displayName}.")
        }
        if (route.distanceKm > profile.maxRouteDistanceKm) {
            return AiBidDecision.Rejected(carrier.id, carrier.name, "Vzdálenost linky (${route.distanceKm} km) překračuje operační rádius dopravce.")
        }
        if (tender.requirements.requiredCapacityPerTrain > profile.maxRequiredCapacityPerTrain) {
            return AiBidDecision.Rejected(carrier.id, carrier.name, "Požadovaná kapacita přesahuje možnosti souprav dopravce.")
        }
        if (tender.requirements.requiresEtcs && !profile.supportsEtcs) {
            return AiBidDecision.Rejected(carrier.id, carrier.name, "Dopravce nedisponuje vozidly s ETCS.")
        }
        if (tender.requirements.requiresLowFloor && !profile.supportsLowFloor) {
            return AiBidDecision.Rejected(carrier.id, carrier.name, "Dopravce nedisponuje nízkopodlažními vozidly.")
        }

        val fleetSelection = selectConsistForRoute(profile, route, tender.requirements)
            ?: return AiBidDecision.Rejected(carrier.id, carrier.name, "V katalogu není vhodná souprava odpovídající profilu dopravce.")

        // 6. Časová náročnost zakázky a potřebný počet souprav v oběhu
        val avgSpeed = when (route.category) {
            RouteCategory.SUBURBAN -> 55.0
            RouteCategory.FAST -> 80.0
            RouteCategory.EXPRESS -> 110.0
        }
        val oneWayMinutes = ((route.distanceKm / avgSpeed) * 60.0).roundToInt().coerceAtLeast(20)
        val fullCycleMinutes = (oneWayMinutes * 2) + 40
        val intervalMinutes = if (tender.requirements.dailyTrainPairs > 0) {
            (960 / tender.requirements.dailyTrainPairs).coerceAtLeast(30)
        } else 120
        val neededSets = ceil(fullCycleMinutes.toDouble() / intervalMinutes.toDouble()).toInt().coerceIn(1, 8)

        // 7. Dostupná kapacita vozového parku
        val effectiveFleetSets = max(1, (aiState.fleetSize * market.fleetCapacityMultiplier).roundToInt())
        val activeContractSets = activeCompetitorContracts
            .filter { it.carrierId == carrier.id }
            .sumOf { comp ->
                val r = RouteCatalog.getById(comp.routeId)
                val req = TenderRequirements(
                    dailyTrainPairs = (r.dailyTrips / 2).coerceAtLeast(1),
                    requiredCapacityPerTrain = r.requiredCapacity,
                    requiredTraction = r.traction
                )
                TenderCostEstimateCalculator.calculateTrainPlan(r, req).neededSetsCount
            }
        val currentCommittedSets = profile.initialCommittedSets + activeContractSets
        val availableSets = (effectiveFleetSets - currentCommittedSets).coerceAtLeast(0)
        val shortageSets = (neededSets - availableSets).coerceAtLeast(0)
        val postUtilization = (currentCommittedSets + neededSets).toDouble() / effectiveFleetSets.coerceAtLeast(1)

        val maxAllowedUtilization = if (market.fleetCapacityMultiplier <= 0.70) 1.18 else 1.28
        if (postUtilization > maxAllowedUtilization) {
            return AiBidDecision.Rejected(
                carrier.id,
                carrier.name,
                "Kritický nedostatek vozových kapacit (vytížení ${(postUtilization * 100).roundToInt()} %)."
            )
        }

        // 1–5. Kalkulace přímých provozních nákladů, energií, mezd, údržby, odpisů a prázdných km
        val runsPerRound = tender.requirements.runsPerRound
        val vlKmPerRound = (runsPerRound * route.distanceKm).coerceAtLeast(1)
        val costMultiplier = market.operatingCostMultiplier.coerceAtLeast(0.4)

        val trackCost = (InfrastructureCostCalculator.calculateRoundTrackCost(
            route = route,
            trainGrossWeightTons = fleetSelection.grossWeightTons,
            runsPerRound = runsPerRound
        ) * costMultiplier).roundToLong()

        val consistEnergyPer100 = fleetSelection.consistSpecs.sumOf { it.fuelPer100Km }
        val energyCost = if (fleetSelection.leadSpec.traction == TractionType.DIESEL) {
            val liters = (vlKmPerRound / 100.0) * consistEnergyPer100
            (liters * market.fuelPrices.dieselPerLiter * profile.energyEfficiencyFactor * costMultiplier).roundToLong()
        } else {
            val mwh = ((vlKmPerRound / 100.0) * consistEnergyPer100) / 1000.0
            (mwh * market.fuelPrices.electricityPerMWh * profile.energyEfficiencyFactor * costMultiplier).roundToLong()
        }

        val perSetMonthlyWage = 38_000L +
            (if (fleetSelection.carsPerSet > 1) 35_000L else 0L) +
            (if (fleetSelection.carsPerSet >= 6) 28_000L else 0L)
        val crewCost = (neededSets * perSetMonthlyWage * profile.overheadFactor * costMultiplier).roundToLong()

        val maintPerKm = fleetSelection.consistSpecs.sumOf { it.maintenancePerKm }
        val maintenanceCost = (vlKmPerRound * maintPerKm * profile.maintenanceFactor * costMultiplier).roundToLong()

        val depreciationCost = ((neededSets * fleetSelection.trainCapexPerSet * profile.capitalCostFactor) /
            profile.economicLifeRounds.coerceAtLeast(12).toDouble()).roundToLong()

        // Prázdné přístavné a manipulační jízdy (návoz/odvoz z depa)
        val emptyKmRate = profile.emptyKmBaseRate +
            (if (route.distanceKm > 120) 0.015 else 0.0) +
            (if (shortageSets > 0) 0.020 else 0.0)
        val emptyKm = (vlKmPerRound * emptyKmRate).roundToInt()
        val emptyKmCost = ((trackCost + energyCost + maintenanceCost) * emptyKmRate).roundToLong()

        // Časová náročnost obratu a provozní rezerva při vysokém nájezdu / těsném taktu
        val cycleTightness = (fullCycleMinutes.toDouble() / (intervalMinutes * neededSets).coerceAtLeast(1)).coerceIn(0.3, 1.5)
        val cycleBurdenFactor = ((route.distanceKm / 1200.0) * 0.25 + (cycleTightness - 0.55).coerceAtLeast(0.0) * 0.08)
            .coerceIn(0.0, 0.09)
        val cycleBurdenCost = ((crewCost + energyCost) * cycleBurdenFactor).roundToLong()

        // Náklad při kapacitním napětí / pronájmu posilových vozidel
        val capacityScarcityPenalty = if (shortageSets > 0) {
            (shortageSets * fleetSelection.trainCapexPerSet * 0.018).roundToLong()
        } else 0L

        val marginalCashCost = trackCost + energyCost + crewCost + maintenanceCost + emptyKmCost + cycleBurdenCost
        val totalEconomicCost = marginalCashCost + depreciationCost + capacityScarcityPenalty

        // 8. Kontrola finanční situace a likviditního polštáře před vstupem do tendru
        val isInDistress = aiState.consecutiveLossRounds >= 2 ||
            aiState.cash < (totalEconomicCost * 1.15).roundToLong() ||
            aiState.debt > ((aiState.cash + aiState.fleetBookValue).coerceAtLeast(1L) * 0.60)

        val requiredInitialCapexOutlay = (shortageSets * fleetSelection.trainCapexPerSet * 0.45).roundToLong()
        val workingCapitalBuffer = (marginalCashCost * if (isInDistress) 0.50 else 0.20).roundToLong()
        if (aiState.cash < 50_000L + requiredInitialCapexOutlay + workingCapitalBuffer) {
            return AiBidDecision.Rejected(
                carrier.id,
                carrier.name,
                "Finanční situace neumožňuje pokrýt kauci, pořízení souprav a provozní rezervu."
            )
        }
        if (shortageSets > 0 && isInDistress) {
            return AiBidDecision.Rejected(
                carrier.id,
                carrier.name,
                "Dopravce ve finančních obtížích nemůže rozšiřovat flotilu pro novou linku."
            )
        }

        // Očekávané tržby z jízdného (bez jakéhokoli čtení cizích nabídek!)
        val bidTicketPrice = (route.ticketPrice * profile.ticketPriceFactor).coerceIn(15.0, 500.0)
        val avgOcc = (tender.marketConditions.minOccupancyPercent + tender.marketConditions.maxOccupancyPercent) / 2.0
        val priceRatio = bidTicketPrice / route.ticketPrice.coerceAtLeast(10.0)
        val elasticity = (1.0 - 0.45 * (priceRatio - 1.0)).coerceIn(0.4, 1.3)
        val effOcc = (avgOcc * elasticity).coerceIn(20.0, 98.0)
        val maxSeats = fleetSelection.totalSeatsPerTrain.coerceAtLeast(0)
        val paxPerRun = (route.avgPassengerDemand * market.demandMultiplier * (effOcc / 60.0))
            .roundToInt().coerceIn(minOf(5, maxSeats), maxSeats)
        val estPassengers = paxPerRun * runsPerRound
        val estTicketRevenue = (estPassengers * bidTicketPrice).roundToLong()

        // 10. Konkurenční tlak odhadnutý čistě ze struktury trhu a počtu vhodných soupeřů v oboru
        val structuralRivalsCount = AiCarrierProfileCatalog.PROFILES.values.count { other ->
            route.category in other.allowedCategories &&
                route.traction in other.allowedTractions &&
                route.distanceKm <= other.maxRouteDistanceKm &&
                tender.requirements.requiredCapacityPerTrain <= other.maxRequiredCapacityPerTrain
        } + 1 // potenciální hráč
        val competitionPressure = (((structuralRivalsCount - 1).coerceIn(0, 5) / 5.0) * 0.65 +
            market.strongCompetitionBias.coerceIn(0.0, 1.0) * 0.35).coerceIn(0.0, 1.0)

        // 9. Výpočet racionální ziskové marže
        val scarcityMarginBoost = if (postUtilization > 0.60) {
            ((postUtilization - 0.60) * 0.12 * profile.scarcitySensitivity)
        } else 0.0

        val distressMarginBoost = if (isInDistress) {
            0.035 + (0.012 * aiState.consecutiveLossRounds.coerceAtMost(4))
        } else 0.0

        val distanceRiskBoost = if (route.distanceKm >= 180) 0.015 else 0.0

        val competitiveCut = if (isInDistress) {
            0.0 // v tísni dopravce nezlevňuje pod tlakem
        } else {
            competitionPressure * (0.030 + if (profile.allowsStrategicDiscount) 0.020 else 0.0)
        }

        val priceWarCut = if (!isInDistress && market.priceWarIntensity > 0.0) {
            val strength = if (profile.allowsStrategicDiscount) 0.055 else 0.022
            market.priceWarIntensity.coerceIn(0.0, 1.0) * strength
        } else 0.0

        val deterministicRng = Random(
            (tender.marketConditions.randomSeed.toLong() * 131L) +
                carrier.id.hashCode().toLong() +
                tender.roundAnnounced.toLong() * 17L
        )
        val minorVariance = deterministicRng.nextDouble(-0.008, 0.008)

        val effectiveMinMargin = if (isInDistress) {
            max(profile.minMargin, 0.055)
        } else if (profile.allowsStrategicDiscount && market.priceWarIntensity > 0.35 && aiState.cash > totalEconomicCost * 3L) {
            0.015
        } else {
            profile.minMargin
        }

        val chosenMargin = (profile.targetMargin + scarcityMarginBoost + distressMarginBoost +
            distanceRiskBoost - competitiveCut - priceWarCut + minorVariance)
            .coerceIn(effectiveMinMargin, profile.maxMargin)

        val targetGrossRevenue = (totalEconomicCost * (1.0 + chosenMargin)).roundToLong()

        // Racionální odhad výnosů z jízdného s opatrnostním diskontem pro čistý tendr
        val ticketConfidenceFactor = if (isInDistress) 0.84 else 0.92
        val prudentTicketRev = (estTicketRevenue * ticketConfidenceFactor).roundToLong()

        // Objednatelův orientační dotační rozpočet podle kategorie a délky linky
        val benchmarkComp = (route.subsidyPerVlKm * vlKmPerRound).coerceAtLeast(35_000.0)

        // Komerčně-nákladová kotva pro tratě s vysokými tržbami z jízdného (dopravce nejezdí za symbolických 16 Kč/vlkm,
        // nýbrž promítá své skutečné ekonomické náklady, riziko poptávky, marži a tržní konkurenci).
        val costRecoveryNeed = targetGrossRevenue - prudentTicketRev
        val costAnchor = totalEconomicCost * (0.50 + chosenMargin * 2.5)
        val marketBidShare = (0.55 + (chosenMargin * 2.4) + (scarcityMarginBoost * 1.6) +
            (distressMarginBoost * 1.4) - (competitiveCut * 2.2) - (priceWarCut * 3.0)).coerceIn(0.24, 1.45)
        val psoAnchor = benchmarkComp * marketBidShare
        val commercialPsoComp = ((costAnchor * 0.55) + (psoAnchor * 0.45)).roundToLong()

        // Minimální smysluplná kompenzace za vypravení spojů + tvrdá racionální podlaha (zohledňuje i kapacitní vzácnost)
        val baseSensibleComp = max((vlKmPerRound * 16.0).roundToLong(), 25_000L)
        val minSensibleComp = (baseSensibleComp * (1.0 + scarcityMarginBoost * 3.0)).roundToLong() +
            (capacityScarcityPenalty * 0.35).roundToLong()
        val rawNeededComp = max(costRecoveryNeed, max(commercialPsoComp, minSensibleComp))

        // Tvrdé ekonomické dno: nikdy nepodstřelit hotovostní náklady ani celkové ekonomické náklady s min. marží
        val minEconomicGross = max(
            (marginalCashCost * profile.minMarginalCashFactor).roundToLong(),
            (totalEconomicCost * (1.0 + effectiveMinMargin)).roundToLong()
        )
        val minAllowedComp = (minEconomicGross - estTicketRevenue).coerceAtLeast(minSensibleComp)
        val requestedCompensation = max(rawNeededComp, minAllowedComp)
        val compPerVlKm = requestedCompensation.toDouble() / vlKmPerRound.toDouble()

        val expectedNetProfit = estTicketRevenue + requestedCompensation - totalEconomicCost

        val breakdown = AiCostBreakdown(
            vlKmPerRound = vlKmPerRound,
            neededSets = neededSets,
            carsPerSet = fleetSelection.carsPerSet,
            cycleMinutes = fullCycleMinutes,
            emptyKm = emptyKm,
            trackCost = trackCost,
            energyCost = energyCost,
            crewCost = crewCost,
            maintenanceCost = maintenanceCost,
            depreciationCost = depreciationCost,
            emptyKmCost = emptyKmCost,
            cycleBurdenCost = cycleBurdenCost,
            capacityScarcityPenalty = capacityScarcityPenalty,
            marginalCashCost = marginalCashCost,
            totalEconomicCost = totalEconomicCost,
            estimatedPassengers = estPassengers,
            estimatedTicketRevenue = estTicketRevenue,
            chosenMargin = chosenMargin,
            requestedCompensation = requestedCompensation,
            expectedNetProfit = expectedNetProfit,
            fleetUtilizationAfter = postUtilization
        )

        // Racionální strop objednatele: pokud ekonomicky nutná dotace převyšuje rozpočet kraje/MDČR,
        // dopravce vyhodnotí soutěž jako nefinancovatelnou / ztrátovou a nabídku nepodá.
        val authorityMaxSubsidy = (benchmarkComp * market.maxAuthoritySubsidyMultiplier).roundToLong()
        if (requestedCompensation > authorityMaxSubsidy) {
            return AiBidDecision.Rejected(
                carrier.id,
                carrier.name,
                "Požadovaná kompenzace ($requestedCompensation Kč) převyšuje rozpočtový strop objednatele ($authorityMaxSubsidy Kč) – zakázka je ekonomicky nerentabilní.",
                breakdown
            )
        }

        if (expectedNetProfit <= 0L) {
            return AiBidDecision.Rejected(
                carrier.id,
                carrier.name,
                "Očekávaný výsledek zakázky je ztrátový ($expectedNetProfit Kč).",
                breakdown
            )
        }

        val bid = TenderBid(
            id = "bid_${tender.id}_${carrier.id}",
            tenderId = tender.id,
            carrierId = carrier.id,
            carrierName = carrier.name,
            requestedCompensationPerRound = requestedCompensation,
            ticketPrice = bidTicketPrice,
            plannedTrainSetsCount = neededSets,
            carsPerSet = fleetSelection.carsPerSet,
            roundSubmitted = tender.roundAnnounced,
            isPlayerBid = false,
            proposedVehicleSpecIds = fleetSelection.proposedSpecIds,
            proposedVehicleNames = fleetSelection.proposedNames,
            requestedCompensationPerVlKm = compPerVlKm
        )

        return AiBidDecision.Accepted(
            bid = bid,
            breakdown = breakdown,
            notes = "${profile.archetype.label} • souprava: ${fleetSelection.proposedNames.joinToString("+")} • marže ${(chosenMargin * 100).roundToInt()} %"
        )
    }

    /**
     * Vyhodnotí všechny konkurenční AI dopravce pro daný tendr a vrátí kompletní mapu rozhodnutí.
     */
    fun evaluateAllCarriersForTender(
        tender: RouteTender,
        route: RailwayRoute,
        aiStates: Map<String, AiCarrierState> = emptyMap(),
        market: AiMarketEnvironment = AiMarketEnvironment(),
        activeCompetitorContracts: List<CompetitorContract> = emptyList()
    ): List<AiBidDecision> {
        val defaultStates = if (aiStates.isEmpty()) AiCarrierProfileCatalog.createInitialAiStates() else aiStates
        return CarrierCatalog.FICTIONAL_COMPETITORS.mapNotNull { carrier ->
            val profile = AiCarrierProfileCatalog.getProfile(carrier.id) ?: return@mapNotNull null
            val state = defaultStates[carrier.id] ?: AiCarrierProfileCatalog.createInitialAiStates()[carrier.id]
                ?: return@mapNotNull null
            evaluateCarrierBid(
                carrier = carrier,
                profile = profile,
                aiState = state,
                tender = tender,
                route = route,
                market = market,
                activeCompetitorContracts = activeCompetitorContracts
            )
        }
    }

    /**
     * Simuluje 1 kolo provozu aktivní smlouvy AI dopravce se stejnými reálnými náklady jako hráč.
     */
    fun simulateContractRound(
        contract: CompetitorContract,
        route: RailwayRoute,
        aiState: AiCarrierState,
        roundNumber: Int,
        market: AiMarketEnvironment = AiMarketEnvironment()
    ): AiContractRoundOutcome {
        val profile = AiCarrierProfileCatalog.getProfile(contract.carrierId)
            ?: AiCarrierProfileCatalog.PROFILES.values.first()
        val req = TenderRequirements(
            dailyTrainPairs = (route.dailyTrips / 2).coerceAtLeast(1),
            requiredCapacityPerTrain = route.requiredCapacity,
            contractRounds = contract.contractRoundsTotal,
            requiredTraction = route.traction,
            requiresEtcs = route.requiresEtcs,
            requiresLowFloor = route.requiresLowFloor
        )
        val fleet = selectConsistForRoute(profile, route, req)
            ?: AiFleetSelection(
                leadSpec = TrainCatalog.SPEC_810,
                carSpec = null,
                carsPerSet = 1,
                consistSpecs = listOf(TrainCatalog.SPEC_810),
                totalSeatsPerTrain = TrainCatalog.SPEC_810.seats,
                grossWeightTons = TrainCatalog.SPEC_810.weightTons + 4.0,
                trainCapexPerSet = TrainCatalog.SPEC_810.purchaseCost,
                hasEtcs = false,
                isLowFloor = false
            )

        val avgSpeed = when (route.category) {
            RouteCategory.SUBURBAN -> 55.0
            RouteCategory.FAST -> 80.0
            RouteCategory.EXPRESS -> 110.0
        }
        val oneWayMin = ((route.distanceKm / avgSpeed) * 60.0).roundToInt().coerceAtLeast(20)
        val cycleMin = (oneWayMin * 2) + 40
        val intervalMin = if (req.dailyTrainPairs > 0) (960 / req.dailyTrainPairs).coerceAtLeast(30) else 120
        val neededSets = ceil(cycleMin.toDouble() / intervalMin.toDouble()).toInt().coerceIn(1, 8)

        val runsPerRound = route.totalRoundTrips
        val vlKmPerRound = route.roundVlKm.coerceAtLeast(1)
        val costMult = market.operatingCostMultiplier.coerceAtLeast(0.4)

        val rng = Random((contract.id.hashCode().toLong() * 31L) + roundNumber * 97L)
        val baseOcc = when (route.category) {
            RouteCategory.EXPRESS -> rng.nextInt(50, 86)
            RouteCategory.FAST -> rng.nextInt(45, 81)
            RouteCategory.SUBURBAN -> rng.nextInt(40, 76)
        }
        val ticketPrice = (route.ticketPrice * profile.ticketPriceFactor).coerceIn(15.0, 500.0)
        val priceRatio = ticketPrice / route.ticketPrice.coerceAtLeast(10.0)
        val elasticity = (1.0 - 0.45 * (priceRatio - 1.0)).coerceIn(0.4, 1.3)
        val repMod = (1.0 + (aiState.reputation - 60) / 250.0).coerceIn(0.85, 1.15)
        val maxSeats = fleet.totalSeatsPerTrain.coerceAtLeast(0)
        val paxPerTrip = (route.avgPassengerDemand * market.demandMultiplier * (baseOcc / 60.0) * elasticity * repMod)
            .roundToInt().coerceIn(minOf(5, maxSeats), maxSeats)
        val passengersCarried = paxPerTrip * runsPerRound
        val ticketRevenue = (passengersCarried * ticketPrice).roundToLong()

        val trackCost = (InfrastructureCostCalculator.calculateRoundTrackCost(
            route = route,
            trainGrossWeightTons = fleet.grossWeightTons,
            runsPerRound = runsPerRound
        ) * costMult).roundToLong()

        val energyPer100 = fleet.consistSpecs.sumOf { it.fuelPer100Km }
        val energyCost = if (fleet.leadSpec.traction == TractionType.DIESEL) {
            (((vlKmPerRound / 100.0) * energyPer100) * market.fuelPrices.dieselPerLiter * profile.energyEfficiencyFactor * costMult).roundToLong()
        } else {
            ((((vlKmPerRound / 100.0) * energyPer100) / 1000.0) * market.fuelPrices.electricityPerMWh * profile.energyEfficiencyFactor * costMult).roundToLong()
        }

        val perSetWage = 38_000L +
            (if (fleet.carsPerSet > 1) 35_000L else 0L) +
            (if (fleet.carsPerSet >= 6) 28_000L else 0L)
        val crewCost = (neededSets * perSetWage * profile.overheadFactor * costMult).roundToLong()

        val maintPerKm = fleet.consistSpecs.sumOf { it.maintenancePerKm }
        val maintenanceCost = (vlKmPerRound * maintPerKm * profile.maintenanceFactor * costMult).roundToLong()

        val emptyKmRate = profile.emptyKmBaseRate + (if (route.distanceKm > 120) 0.015 else 0.0)
        val emptyKmCost = ((trackCost + energyCost + maintenanceCost) * emptyKmRate).roundToLong()
        val depreciationCost = ((neededSets * fleet.trainCapexPerSet * profile.capitalCostFactor) /
            profile.economicLifeRounds.coerceAtLeast(12).toDouble()).roundToLong()

        val basePunct = when (route.category) {
            RouteCategory.EXPRESS -> 93
            RouteCategory.FAST -> 91
            RouteCategory.SUBURBAN -> 89
        }
        val punctuality = (basePunct + rng.nextInt(-4, 5)).coerceIn(65, 100)
        var bonuses = 0L
        var penalties = 0L
        if (fleet.isLowFloor || !route.requiresLowFloor) {
            bonuses += when (route.category) {
                RouteCategory.EXPRESS -> 20_000L
                RouteCategory.FAST -> 12_000L
                RouteCategory.SUBURBAN -> 6_000L
            }
        }
        if (punctuality >= 90) {
            bonuses += (vlKmPerRound * 4L)
        } else if (punctuality < 75) {
            val delayed = ((1.0 - punctuality / 100.0) * runsPerRound).roundToInt().coerceAtLeast(2)
            penalties += (delayed * 8_000L)
        }
        if (rng.nextInt(100) < 4) {
            penalties += 25_000L
        }

        val totalCashCost = trackCost + energyCost + crewCost + maintenanceCost + emptyKmCost + penalties
        val totalRev = ticketRevenue + contract.agreedCompensationPerRound + bonuses
        val cashNet = totalRev - totalCashCost
        val economicNet = cashNet - depreciationCost

        return AiContractRoundOutcome(
            carrierId = contract.carrierId,
            routeId = contract.routeId,
            passengersCarried = passengersCarried,
            ticketRevenue = ticketRevenue,
            compensationRevenue = contract.agreedCompensationPerRound,
            bonuses = bonuses,
            trackCost = trackCost,
            energyCost = energyCost,
            crewCost = crewCost,
            maintenanceCost = maintenanceCost,
            emptyKmCost = emptyKmCost,
            depreciationCost = depreciationCost,
            penalties = penalties,
            cashNetProfit = cashNet,
            economicNetProfit = economicNet,
            punctualityPercent = punctuality
        )
    }
}
