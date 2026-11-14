package com.example.dopravce.model.route

import com.example.dopravce.model.CarrierCatalog
import com.example.dopravce.model.FuelPrices
import com.example.dopravce.model.RouteCategory
import com.example.dopravce.model.TractionType

/**
 * Strategický archetyp konkurenčního železničního dopravce.
 */
enum class AiPersonalityArchetype(val label: String) {
    LARGE_NETWORK("Velký síťový dopravce"),
    AGILE_CHALLENGER("Agilní soukromý konkurent"),
    PREMIUM_SPECIALIST("Prémiový elektrický dopravce"),
    CONSERVATIVE_REGIONAL("Konzervativní regionální dopravce"),
    SMALL_LOCAL("Malý regionální specialista"),
    LOW_COST_ATTACKER("Nízkonákladový dravý vyzyvatel")
}

/**
 * Ekonomický a strategický profil AI dopravce navázaný na existující CarrierCatalog.
 */
data class AiCarrierProfile(
    val carrierId: String,
    val archetype: AiPersonalityArchetype,
    val allowedCategories: Set<RouteCategory>,
    val allowedTractions: Set<TractionType>,
    val supportsEtcs: Boolean,
    val supportsLowFloor: Boolean,
    val maxRouteDistanceKm: Int,
    val maxRequiredCapacityPerTrain: Int,
    val minMargin: Double,
    val targetMargin: Double,
    val maxMargin: Double,
    val allowsStrategicDiscount: Boolean,
    val minMarginalCashFactor: Double,
    val overheadFactor: Double,
    val energyEfficiencyFactor: Double,
    val maintenanceFactor: Double,
    val capitalCostFactor: Double,
    val ticketPriceFactor: Double,
    val emptyKmBaseRate: Double,
    val scarcitySensitivity: Double,
    val riskTolerance: Double,
    val economicLifeRounds: Int = 48,
    val preferredSpecIds: List<String> = emptyList(),
    val initialCommittedSets: Int = 0,
    val oskmYieldFactor: Double = 0.88
)

/**
 * Dynamický runtime stav AI dopravce sledovaný napříč koly hry.
 */
data class AiCarrierState(
    val carrierId: String,
    val cash: Long,
    val fleetBookValue: Long,
    val debt: Long = 0L,
    val fleetSize: Int,
    val committedBaseSets: Int = 0,
    val reputation: Int,
    val totalPassengersCarried: Long = 0L,
    val totalRevenue: Long = 0L,
    val totalCosts: Long = 0L,
    val netProfitAllTime: Long = 0L,
    val tendersParticipated: Int = 0,
    val tendersWon: Int = 0,
    val tendersRejected: Int = 0,
    val lossMakingContracts: Int = 0,
    val consecutiveLossRounds: Int = 0,
    val isBankrupt: Boolean = false
) {
    val totalWealth: Long
        get() = cash + fleetBookValue - debt

    val winRatePercent: Double
        get() = if (tendersParticipated > 0) (tendersWon.toDouble() / tendersParticipated) * 100.0 else 0.0
}

/**
 * Tržní a scénářové parametry pro vyhodnocování AI nabídek (normální hra i stresové simulace).
 */
data class AiMarketEnvironment(
    val fuelPrices: FuelPrices = FuelPrices(),
    val demandMultiplier: Double = 1.0,
    val operatingCostMultiplier: Double = 1.0,
    val fleetCapacityMultiplier: Double = 1.0,
    val priceWarIntensity: Double = 0.0,
    val strongCompetitionBias: Double = 0.0,
    val maxAuthoritySubsidyMultiplier: Double = 1.38,
    val maxTotalRoundsForContracts: Int = 1000
)

/**
 * Katalog osobností a výchozích stavů pro všech 6 dopravců v CarrierCatalog.
 */
object AiCarrierProfileCatalog {

    val PROFILES: Map<String, AiCarrierProfile> = mapOf(
        "carrier_nd" to AiCarrierProfile(
            carrierId = "carrier_nd",
            archetype = AiPersonalityArchetype.LARGE_NETWORK,
            allowedCategories = setOf(RouteCategory.SUBURBAN, RouteCategory.FAST, RouteCategory.EXPRESS),
            allowedTractions = setOf(TractionType.DIESEL, TractionType.ELECTRIC),
            supportsEtcs = true,
            supportsLowFloor = true,
            maxRouteDistanceKm = 500,
            maxRequiredCapacityPerTrain = 400,
            minMargin = 0.03,
            targetMargin = 0.060,
            maxMargin = 0.14,
            allowsStrategicDiscount = false,
            minMarginalCashFactor = 1.03,
            overheadFactor = 1.02, // režie velkého síťového dopravce vyvážená úsporami z rozsahu
            energyEfficiencyFactor = 0.95, // množstevní sleva na energie
            maintenanceFactor = 1.00,
            capitalCostFactor = 0.92,
            ticketPriceFactor = 1.00,
            emptyKmBaseRate = 0.042,
            scarcitySensitivity = 0.65,
            riskTolerance = 0.65,
            preferredSpecIds = listOf("spec_810", "spec_814_2", "spec_844", "spec_640p", "spec_471", "spec_163", "spec_362", "spec_383", "spec_754", "spec_bdmtee", "spec_bmz"),
            initialCommittedSets = 24,
            oskmYieldFactor = 0.90
        ),
        "carrier_bj" to AiCarrierProfile(
            carrierId = "carrier_bj",
            archetype = AiPersonalityArchetype.AGILE_CHALLENGER,
            allowedCategories = setOf(RouteCategory.FAST, RouteCategory.EXPRESS, RouteCategory.SUBURBAN),
            allowedTractions = setOf(TractionType.ELECTRIC, TractionType.DIESEL),
            supportsEtcs = true,
            supportsLowFloor = true,
            maxRouteDistanceKm = 500,
            maxRequiredCapacityPerTrain = 350,
            minMargin = 0.025,
            targetMargin = 0.068,
            maxMargin = 0.14,
            allowsStrategicDiscount = true,
            minMarginalCashFactor = 1.02, // nikdy nepodstřelí hotovostní náklady
            overheadFactor = 0.95, // štíhlá soukromá administrativa
            energyEfficiencyFactor = 0.95,
            maintenanceFactor = 0.96,
            capitalCostFactor = 1.02,
            ticketPriceFactor = 1.04, // prémiový palubní servis a silná značka
            emptyKmBaseRate = 0.055,
            scarcitySensitivity = 0.90,
            riskTolerance = 0.75,
            preferredSpecIds = listOf("spec_383", "spec_362", "spec_640p", "spec_844", "spec_bmz", "spec_abmz346"),
            initialCommittedSets = 16,
            oskmYieldFactor = 0.93
        ),
        "carrier_lri" to AiCarrierProfile(
            carrierId = "carrier_lri",
            archetype = AiPersonalityArchetype.PREMIUM_SPECIALIST,
            allowedCategories = setOf(RouteCategory.EXPRESS, RouteCategory.FAST, RouteCategory.SUBURBAN),
            allowedTractions = setOf(TractionType.ELECTRIC), // čistě elektrický dopravce
            supportsEtcs = true,
            supportsLowFloor = true,
            maxRouteDistanceKm = 500,
            maxRequiredCapacityPerTrain = 350,
            minMargin = 0.045,
            targetMargin = 0.078,
            maxMargin = 0.16,
            allowsStrategicDiscount = false,
            minMarginalCashFactor = 1.04,
            overheadFactor = 0.98,
            energyEfficiencyFactor = 0.92, // moderní rekuperace
            maintenanceFactor = 0.95,
            capitalCostFactor = 1.02, // moderní vozový park
            ticketPriceFactor = 1.08, // prémiová kvalita
            emptyKmBaseRate = 0.04,
            scarcitySensitivity = 0.95,
            riskTolerance = 0.45,
            preferredSpecIds = listOf("spec_383", "spec_640p", "spec_471", "spec_bmz", "spec_abmz346"),
            initialCommittedSets = 10,
            oskmYieldFactor = 0.92
        ),
        "carrier_vmv" to AiCarrierProfile(
            carrierId = "carrier_vmv",
            archetype = AiPersonalityArchetype.CONSERVATIVE_REGIONAL,
            allowedCategories = setOf(RouteCategory.SUBURBAN, RouteCategory.FAST),
            allowedTractions = setOf(TractionType.DIESEL, TractionType.ELECTRIC),
            supportsEtcs = true,
            supportsLowFloor = true,
            maxRouteDistanceKm = 220,
            maxRequiredCapacityPerTrain = 240,
            minMargin = 0.035,
            targetMargin = 0.062,
            maxMargin = 0.14,
            allowsStrategicDiscount = false,
            minMarginalCashFactor = 1.03,
            overheadFactor = 0.95,
            energyEfficiencyFactor = 0.98,
            maintenanceFactor = 0.97,
            capitalCostFactor = 0.96,
            ticketPriceFactor = 0.98,
            emptyKmBaseRate = 0.038,
            scarcitySensitivity = 0.90,
            riskTolerance = 0.35,
            preferredSpecIds = listOf("spec_814_2", "spec_844", "spec_640p", "spec_754", "spec_163", "spec_bdmtee", "spec_btax"),
            initialCommittedSets = 9,
            oskmYieldFactor = 0.89
        ),
        "carrier_hsd" to AiCarrierProfile(
            carrierId = "carrier_hsd",
            archetype = AiPersonalityArchetype.SMALL_LOCAL,
            allowedCategories = setOf(RouteCategory.SUBURBAN),
            allowedTractions = setOf(TractionType.DIESEL), // lokálkový diesel
            supportsEtcs = false,
            supportsLowFloor = true,
            maxRouteDistanceKm = 110,
            maxRequiredCapacityPerTrain = 135,
            minMargin = 0.030,
            targetMargin = 0.058,
            maxMargin = 0.13,
            allowsStrategicDiscount = false,
            minMarginalCashFactor = 1.025,
            overheadFactor = 0.93, // štíhlý lokální provoz bez centrální byrokracie
            energyEfficiencyFactor = 1.00,
            maintenanceFactor = 0.99,
            capitalCostFactor = 0.93,
            ticketPriceFactor = 0.97,
            emptyKmBaseRate = 0.025, // lokální základna přímo u tratě -> nižší přístavné jízdy
            scarcitySensitivity = 1.05,
            riskTolerance = 0.30,
            preferredSpecIds = listOf("spec_814_2", "spec_810", "spec_btax"),
            initialCommittedSets = 6,
            oskmYieldFactor = 0.86
        ),
        "carrier_slz" to AiCarrierProfile(
            carrierId = "carrier_slz",
            archetype = AiPersonalityArchetype.LOW_COST_ATTACKER,
            allowedCategories = setOf(RouteCategory.SUBURBAN, RouteCategory.FAST),
            allowedTractions = setOf(TractionType.DIESEL, TractionType.ELECTRIC),
            supportsEtcs = true,
            supportsLowFloor = true,
            maxRouteDistanceKm = 180,
            maxRequiredCapacityPerTrain = 210,
            minMargin = 0.02,
            targetMargin = 0.055,
            maxMargin = 0.12,
            allowsStrategicDiscount = true,
            minMarginalCashFactor = 1.015,
            overheadFactor = 0.91, // nízká režie dravého vyzývatele
            energyEfficiencyFactor = 0.97,
            maintenanceFactor = 0.96,
            capitalCostFactor = 0.97,
            ticketPriceFactor = 0.92, // nižší jízdné k přilákání cestujících
            emptyKmBaseRate = 0.045,
            scarcitySensitivity = 1.35, // malá flotila rychle naráží na kapacitní strop
            riskTolerance = 0.80,
            preferredSpecIds = listOf("spec_810", "spec_814_2", "spec_844", "spec_640p", "spec_btax"),
            initialCommittedSets = 4,
            oskmYieldFactor = 0.88
        )
    )

    fun getProfile(carrierId: String): AiCarrierProfile? = PROFILES[carrierId]

    fun createInitialAiStates(): Map<String, AiCarrierState> {
        return CarrierCatalog.FICTIONAL_COMPETITORS.associate { carrier ->
            val profile = PROFILES[carrier.id]
            val initialCash = (carrier.baseWealth * 0.30).toLong().coerceAtLeast(1_500_000L)
            val initialFleetBook = (carrier.baseWealth - initialCash).coerceAtLeast(1_000_000L)
            carrier.id to AiCarrierState(
                carrierId = carrier.id,
                cash = initialCash,
                fleetBookValue = initialFleetBook,
                debt = 0L,
                fleetSize = carrier.baseTrains,
                committedBaseSets = profile?.initialCommittedSets ?: carrier.baseRoutes,
                reputation = carrier.baseReputation
            )
        }
    }
}
