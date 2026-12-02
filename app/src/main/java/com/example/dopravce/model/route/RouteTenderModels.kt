package com.example.dopravce.model.route

import com.example.dopravce.model.TractionType

/**
 * Požadavky na vozidla a provoz stanovené objednatelem v tendru.
 */
data class TenderRequirements(
    val dailyTrainPairs: Int, // Počet vlakových párů denně (pevně zadané)
    val requiredCapacityPerTrain: Int, // Požadovaná kapacita jednoho vlaku (míst k sezení)
    val contractRounds: Int = 12, // Délka smlouvy v kolech (1 kolo = 1 měsíc)
    val requiresNewVehicles: Boolean = false, // Zda objednatel vyžaduje nová vozidla
    val requiredTraction: TractionType,
    val requiresEtcs: Boolean = false,
    val requiresLowFloor: Boolean = false,
    val minRequiredPunctualityPercent: Int = 85 // Minimální požadovaná dochvilnost
) {
    // 1 herní kolo = 1 měsíc (30 provozních dní)
    val runsPerDay: Int get() = dailyTrainPairs * 2
    val runsPerRound: Int get() = runsPerDay * 30
}

/**
 * Deterministicky vygenerované podmínky trhu pro danou soutěž.
 * Generují se jednou při vyhlášení soutěže a ukládají se.
 */
data class TenderMarketConditions(
    val minOccupancyPercent: Int, // e.g. 27%
    val maxOccupancyPercent: Int, // e.g. 47%
    val basePunctualityPercent: Int, // e.g. 92%
    val randomSeed: Int
)

/**
 * Plán souprav odvozený z obratů, jízdních dob a počtu vlakových párů.
 */
data class TenderTrainPlan(
    val neededSetsCount: Int, // Počet potřebných provozních souprav
    val carsPerSet: Int, // Počet vozů / vozidel v jedné soupravě
    val totalCarsNeeded: Int, // neededSetsCount * carsPerSet
    val requiredCapacityPerTrain: Int,
    val plannedCapacityPerTrain: Int
)

/**
 * Nabídka dopravce v rámci výběrového řízení.
 */
data class TenderBid(
    val id: String,
    val tenderId: String,
    val carrierId: String, // ID dopravce (např. hráč "player" nebo AI z CarrierCatalog)
    val carrierName: String,
    val requestedCompensationPerRound: Long, // Požadovaná kompenzace za 1 herní kolo (Kč)
    val ticketPrice: Double, // Vlastní cena jízdného stanovená dopravcem
    val plannedTrainSetsCount: Int,
    val carsPerSet: Int,
    val roundSubmitted: Int,
    val isPlayerBid: Boolean = false,
    val proposedVehicleSpecIds: List<String> = emptyList(),
    val proposedVehicleNames: List<String> = emptyList(),
    val requestedCompensationPerVlKm: Double = 0.0,
    val proposedConsists: List<List<String>> = emptyList()
) {
    /**
     * Vrátí konkrétní složení všech nasazených souprav nabídky.
     * Zachovává zpětnou kompatibilitu se staršími nabídkami a AI nabídkami, které vyplňují jen proposedVehicleSpecIds.
     */
    fun resolveConsists(): List<List<String>> {
        val explicit = proposedConsists.filter { it.isNotEmpty() }
        if (explicit.isNotEmpty()) return explicit
        if (proposedVehicleSpecIds.isNotEmpty()) {
            return List(plannedTrainSetsCount.coerceAtLeast(1)) { proposedVehicleSpecIds }
        }
        return emptyList()
    }
}

/**
 * Stav výběrového řízení na železniční linku.
 */
enum class TenderStatus {
    OPEN, // Otevřené pro podávání nabídek
    EVALUATED, // Vyhodnoceno objednatelem
    AWARDED, // Vítěz podepsal smlouvu
    CANCELLED // Zrušeno
}

/**
 * Samostatná entita výběrového řízení (Soutěž o linku).
 */
data class RouteTender(
    val id: String,
    val routeId: String,
    val authorityName: String, // Objednatel (např. "Středočeský kraj", "MDČR", "Jihomoravský kraj")
    val requirements: TenderRequirements,
    val marketConditions: TenderMarketConditions,
    val tariffYear: Int = 2027,
    val status: TenderStatus = TenderStatus.OPEN,
    val roundAnnounced: Int,
    val roundDeadline: Int, // Kolo, kdy dochází k uzávěrce a vyhodnocení
    val winningBidId: String? = null
)

/**
 * Provozní smlouva získaná konkurenčním dopravcem z výběrového řízení.
 * Linka je po dobu smlouvy přiřazena tomuto dopravci a nelze ji znovu soutěžit.
 */
data class CompetitorContract(
    val id: String,
    val routeId: String,
    val carrierId: String,
    val carrierName: String,
    val contractRoundsLeft: Int,
    val contractRoundsTotal: Int,
    val agreedCompensationPerRound: Long,
    val roundAwarded: Int = 1
)
