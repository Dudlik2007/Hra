package com.example.dopravce.engine.economy

import com.example.dopravce.model.*
import com.example.dopravce.model.route.TenderRequirements
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

data class CommercialRouteEstimate(
    val referenceTicketPrice: Double,
    val chosenTicketPrice: Double,
    val priceRatioPercent: Int, // 0..180
    val neededTrainSets: Int,
    val plannedSeatsPerTrain: Int,
    val expectedOccupancyPercent: Int,
    val expectedPassengersPerRound: Int,
    val estimatedTicketRevenue: Long,
    val estimatedTrackFee: Long,
    val estimatedEnergyCost: Long,
    val estimatedMaintenanceCost: Long,
    val estimatedPersonnelCost: Long,
    val estimatedNetProfit: Long
)

data class CommercialRoundOutcome(
    val actualOccupancyPercent: Int,
    val passengersCarried: Int,
    val ticketRevenue: Long
)

/**
 * Ekonomický a poptávkový model komerčních linek na vlastní podnikatelské riziko (0 Kč dotací).
 * Podporuje cenotvorbu od 0 % (0 Kč - promo/zdarma) do 180 % referenčního jízdného.
 */
object CommercialEconomyEngine {

    const val MIN_PRICE_PERCENT = 0
    const val MAX_PRICE_PERCENT = 180

    fun computePriceFromPercent(referencePrice: Double, pricePercent: Int): Double {
        val clamped = pricePercent.coerceIn(MIN_PRICE_PERCENT, MAX_PRICE_PERCENT)
        if (clamped == 0) return 0.0
        val raw = referencePrice.coerceAtLeast(10.0) * (clamped / 100.0)
        return raw.roundToInt().toDouble()
    }

    fun computePercentFromPrice(referencePrice: Double, price: Double): Int {
        if (price <= 0.0) return 0
        val ref = referencePrice.coerceAtLeast(10.0)
        return ((price / ref) * 100.0).roundToInt().coerceIn(MIN_PRICE_PERCENT, MAX_PRICE_PERCENT)
    }

    /**
     * Pružnost poptávky vůči ceně jízdenky (0 % .. 180 % referenční ceny).
     * - 0 Kč (0 %): silná propagační poptávka (až ~1,52× základ)
     * - 100 %: 1,00× základ
     * - 180 %: prudší pokles obsazenosti, zmírněný kvalitou a reputací dopravce
     */
    fun calculateElasticityMultiplier(
        priceRatio: Double,
        reputation: Int,
        passengerSatisfaction: Int,
        hasQualityServices: Boolean = false
    ): Double {
        val r = priceRatio.coerceIn(0.0, 1.80)
        val qualityAppeal = ((reputation + passengerSatisfaction) / 200.0 - 0.65).coerceIn(-0.15, 0.25)
        val serviceLift = if (hasQualityServices) 0.06 else 0.0

        val baseElasticity = when {
            r <= 0.001 -> 1.52
            r < 1.0 -> 1.0 + (1.0 - r) * 0.52
            else -> (1.0 / r.pow(1.42 - qualityAppeal * 0.6 - serviceLift)).coerceIn(0.18, 1.0)
        }

        val brandFactor = (1.0 + qualityAppeal * 0.45 + serviceLift).coerceIn(0.85, 1.25)
        return (baseElasticity * brandFactor).coerceIn(0.18, 1.65)
    }

    /**
     * Základní obsazenost koridoru při referenční ceně (100 %) podle potenciálu trasy a frekvence spojů.
     */
    fun calculateBaseOccupancyPercent(
        demandPotential: Int,
        dailyPairs: Int,
        category: RouteCategory
    ): Double {
        val potentialFactor = (demandPotential / 220.0).coerceIn(0.75, 1.30)
        // Příliš vysoká frekvence na slabší trati mírně ředí vytížení jednotlivého spoje
        val frequencyDilution = when {
            dailyPairs <= 4 -> 1.03
            dailyPairs <= 7 -> 0.98
            else -> 0.91
        }
        val catBase = when (category) {
            RouteCategory.SUBURBAN -> 44.0
            RouteCategory.FAST -> 52.0
            RouteCategory.EXPRESS -> 58.0
        }
        return (catBase * potentialFactor * frequencyDilution).coerceIn(30.0, 74.0)
    }

    fun estimateCommercialPlan(
        path: CommercialRoutePath,
        dailyPairs: Int,
        ticketPrice: Double,
        state: GameState
    ): CommercialRouteEstimate {
        val tempRoute = CzechCommercialNetwork.createCommercialRoute(
            path = path,
            routeId = "preview_commercial",
            code = "KM",
            customName = null,
            dailyPairs = dailyPairs,
            ticketPrice = ticketPrice
        )
        val req = TenderRequirements(
            dailyTrainPairs = dailyPairs.coerceIn(1, 10),
            requiredCapacityPerTrain = tempRoute.requiredCapacity,
            contractRounds = 999,
            requiresNewVehicles = false,
            requiredTraction = tempRoute.traction,
            requiresEtcs = tempRoute.requiresEtcs,
            requiresLowFloor = false
        )
        val trainPlan = TenderCostEstimateCalculator.calculateTrainPlan(tempRoute, req)
        val neededSets = trainPlan.neededSetsCount.coerceAtLeast(1)
        val carsPerSet = trainPlan.carsPerSet.coerceIn(1, 6)
        val seatsPerTrain = tempRoute.requiredCapacity

        val refPrice = path.referenceTicketPrice.coerceAtLeast(10.0)
        val cleanPrice = ticketPrice.coerceIn(0.0, refPrice * 1.8)
        val pricePercent = computePercentFromPrice(refPrice, cleanPrice)
        val ratio = cleanPrice / refPrice

        val hasQualityService = state.activeServices.isNotEmpty()
        val baseOcc = calculateBaseOccupancyPercent(path.demandPotential, dailyPairs, tempRoute.category)
        val elasticity = calculateElasticityMultiplier(
            priceRatio = ratio,
            reputation = state.reputation,
            passengerSatisfaction = state.passengerSatisfaction,
            hasQualityServices = hasQualityService
        )
        val effOccPercent = (baseOcc * elasticity).coerceIn(10.0, 96.0)
        val passengersPerRun = (seatsPerTrain * (effOccPercent / 100.0)).roundToInt().coerceIn(1, seatsPerTrain)
        val passengersPerRound = passengersPerRun * tempRoute.totalRoundTrips
        val estRevenue = (passengersPerRound.toDouble() * cleanPrice).roundToLong()

        val grossWeightTons = (carsPerSet * 38.0) + (seatsPerTrain * 0.08)
        val trackFee = InfrastructureCostCalculator.calculateRoundTrackCost(
            route = tempRoute,
            trainGrossWeightTons = grossWeightTons,
            runsPerRound = tempRoute.totalRoundTrips
        )

        val vlKm = tempRoute.roundVlKm
        val energyCost = if (tempRoute.traction == TractionType.DIESEL) {
            val liters = (vlKm / 100.0) * (carsPerSet * 42.0)
            (liters * state.fuelPrices.dieselPerLiter).roundToLong()
        } else {
            val mwh = ((vlKm / 100.0) * (carsPerSet * 180.0)) / 1000.0
            (mwh * state.fuelPrices.electricityPerMWh).roundToLong()
        }

        val maintRate = when (tempRoute.category) {
            RouteCategory.SUBURBAN -> 18.0
            RouteCategory.FAST -> 24.0
            RouteCategory.EXPRESS -> 30.0
        } * carsPerSet
        val maintCost = (vlKm * maintRate).roundToLong()

        val conductorsPerSet = when {
            carsPerSet >= 6 -> 2
            carsPerSet >= 2 -> 1
            else -> 0
        }
        val personnelCost = (neededSets * 38_000L) + (neededSets * conductorsPerSet * 32_000L)
        val netProfit = estRevenue - (trackFee + energyCost + maintCost + personnelCost)

        return CommercialRouteEstimate(
            referenceTicketPrice = refPrice,
            chosenTicketPrice = cleanPrice,
            priceRatioPercent = pricePercent,
            neededTrainSets = neededSets,
            plannedSeatsPerTrain = seatsPerTrain,
            expectedOccupancyPercent = effOccPercent.roundToInt(),
            expectedPassengersPerRound = passengersPerRound,
            estimatedTicketRevenue = estRevenue,
            estimatedTrackFee = trackFee,
            estimatedEnergyCost = energyCost,
            estimatedMaintenanceCost = maintCost,
            estimatedPersonnelCost = personnelCost,
            estimatedNetProfit = netProfit
        )
    }

    /**
     * Simulace jednoho kola na aktivní komerční lince podle skutečně nasazených souprav a ceny jízdenky.
     */
    fun simulateCommercialRound(
        route: RailwayRoute,
        contract: ActiveContract,
        avgSeatsPerTrain: Int,
        state: GameState,
        serviceBonusPercent: Int,
        serviceSatisfactionBonus: Int,
        conductorRevenueBonusPercent: Int
    ): CommercialRoundOutcome {
        val baseSeats = avgSeatsPerTrain.coerceAtLeast(0)
        if (baseSeats <= 0) {
            return CommercialRoundOutcome(0, 0, 0L)
        }

        val refPrice = CzechCommercialNetwork.calculateReferenceTicketPrice(route.distanceKm, route.category)
        val ticketPrice = contract.agreedTicketPrice.coerceAtLeast(0.0)
        val priceRatio = (ticketPrice / refPrice.coerceAtLeast(10.0)).coerceIn(0.0, 1.80)

        val baseOcc = calculateBaseOccupancyPercent(
            demandPotential = route.avgPassengerDemand,
            dailyPairs = (route.dailyTrips / 2).coerceAtLeast(1),
            category = route.category
        )
        val elasticity = calculateElasticityMultiplier(
            priceRatio = priceRatio,
            reputation = state.reputation,
            passengerSatisfaction = (state.passengerSatisfaction + serviceSatisfactionBonus).coerceIn(0, 100),
            hasQualityServices = state.activeServices.isNotEmpty()
        )

        val seed = (state.currentRound.toLong() * 6271L) xor (route.id.hashCode().toLong() * 197L)
        val rng = Random(seed)
        val delta = -3.0 + rng.nextDouble() * 7.5

        val effOccPercent = ((baseOcc * elasticity) + delta).coerceIn(10.0, 96.0)
        val paxPerTrip = (baseSeats * (effOccPercent / 100.0)).roundToInt().coerceIn(1, baseSeats)
        val totalPassengers = paxPerTrip * route.totalRoundTrips

        val bonusMultiplier = if (ticketPrice <= 0.0) {
            0.0
        } else {
            1.0 + ((serviceBonusPercent + conductorRevenueBonusPercent) / 100.0)
        }
        val ticketRevenue = if (ticketPrice <= 0.0) {
            0L
        } else {
            (totalPassengers.toDouble() * ticketPrice * bonusMultiplier).roundToLong()
        }

        return CommercialRoundOutcome(
            actualOccupancyPercent = effOccPercent.roundToInt(),
            passengersCarried = totalPassengers,
            ticketRevenue = ticketRevenue
        )
    }
}
