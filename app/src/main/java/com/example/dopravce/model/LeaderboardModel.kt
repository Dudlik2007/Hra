package com.example.dopravce.model

data class FictionalCarrier(
    val id: String,
    val name: String,
    val shortCode: String,
    val brandColorHex: Long,
    val badgeColorHex: Long,
    val description: String,
    val baseWealth: Long,
    val baseTrains: Int,
    val baseRoutes: Int,
    val baseReputation: Int,
    val growthRate: Double
)

data class LeaderboardEntry(
    val id: String,
    val rank: Int,
    val name: String,
    val shortCode: String,
    val isPlayer: Boolean,
    val totalScore: Long,
    val wealth: Long,
    val fleetSize: Int,
    val routesCount: Int,
    val reputation: Int,
    val passengersCarried: Long,
    val brandColorHex: Long,
    val description: String
)

data class HallOfFameRecord(
    val id: String,
    val companyName: String,
    val roundsCompleted: Int,
    val isEndless: Boolean,
    val finalWealth: Long,
    val fleetSize: Int,
    val routesCount: Int,
    val totalScore: Long,
    val achievedAtTimestamp: Long
)

object CarrierCatalog {
    val FICTIONAL_COMPETITORS = listOf(
        FictionalCarrier(
            id = "carrier_nd",
            name = "Národní dráhy a.s.",
            shortCode = "ND",
            brandColorHex = 0xFF0284C7, // Sky Blue
            badgeColorHex = 0xFF0369A1,
            description = "Tradiční síťový dopravce s nejrozsáhlejší flotilou v celé republice.",
            baseWealth = 145_000_000L,
            baseTrains = 42,
            baseRoutes = 18,
            baseReputation = 72,
            growthRate = 1.025
        ),
        FictionalCarrier(
            id = "carrier_bj",
            name = "Bohemia Jet a.s.",
            shortCode = "BJ",
            brandColorHex = 0xFFEAB308, // Gold / Amber
            badgeColorHex = 0xFFCA8A04,
            description = "Agilní soukromý dopravce známý moderními expresy a servisem na palubě.",
            baseWealth = 98_000_000L,
            baseTrains = 28,
            baseRoutes = 11,
            baseReputation = 88,
            growthRate = 1.040
        ),
        FictionalCarrier(
            id = "carrier_lri",
            name = "Lynx Rail International s.r.o.",
            shortCode = "LRI",
            brandColorHex = 0xFF475569, // Slate / Dark Gold
            badgeColorHex = 0xFF334155,
            description = "Prémiový dopravce s tichými elektrickými jednotkami na páteřních tazích.",
            baseWealth = 72_000_000L,
            baseTrains = 19,
            baseRoutes = 7,
            baseReputation = 85,
            growthRate = 1.035
        ),
        FictionalCarrier(
            id = "carrier_vmv",
            name = "Vistula & Moravia Vlaky s.r.o.",
            shortCode = "VMV",
            brandColorHex = 0xFF0D9488, // Teal
            badgeColorHex = 0xFF0F766E,
            description = "Významný nadnárodní dopravce provozující motorové linky v několika krajích.",
            baseWealth = 56_000_000L,
            baseTrains = 16,
            baseRoutes = 6,
            baseReputation = 76,
            growthRate = 1.028
        ),
        FictionalCarrier(
            id = "carrier_hsd",
            name = "Horácko-Šumavská dráha a.s.",
            shortCode = "HŠD",
            brandColorHex = 0xFF16A34A, // Forest Green
            badgeColorHex = 0xFF15803D,
            description = "Regionální dopravce specializující se na malebné lokálky a venkovské spoje.",
            baseWealth = 34_000_000L,
            baseTrains = 11,
            baseRoutes = 4,
            baseReputation = 81,
            growthRate = 1.020
        ),
        FictionalCarrier(
            id = "carrier_slz",
            name = "Slezsko-Lužická železnice a.s.",
            shortCode = "SLŽ",
            brandColorHex = 0xFF7C3AED, // Violet
            badgeColorHex = 0xFF6D28D9,
            description = "Příhraniční operátor spojující severní a východní regiony s moderními jednotkami.",
            baseWealth = 24_000_000L,
            baseTrains = 8,
            baseRoutes = 3,
            baseReputation = 79,
            growthRate = 1.022
        )
    )

    fun calculateCompetitorEntry(carrier: FictionalCarrier, currentRound: Int): LeaderboardEntry {
        val roundFactor = Math.pow(carrier.growthRate, currentRound.coerceAtLeast(0).toDouble())
        val currentWealth = (carrier.baseWealth * roundFactor).toLong()
        val currentTrains = (carrier.baseTrains + (currentRound * 0.4)).toInt()
        val currentRoutes = (carrier.baseRoutes + (currentRound * 0.2)).toInt()
        val currentPassengers = (currentWealth / 32L) + (currentRound * 15_000L)
        val score = (currentWealth / 10_000L) +
                (currentTrains * 220L) +
                (currentRoutes * 380L) +
                (carrier.baseReputation * 45L) +
                (currentPassengers / 500L)

        return LeaderboardEntry(
            id = carrier.id,
            rank = 0, // will be assigned after sorting
            name = carrier.name,
            shortCode = carrier.shortCode,
            isPlayer = false,
            totalScore = score,
            wealth = currentWealth,
            fleetSize = currentTrains,
            routesCount = currentRoutes,
            reputation = carrier.baseReputation,
            passengersCarried = currentPassengers,
            brandColorHex = carrier.brandColorHex,
            description = carrier.description
        )
    }

    fun toLeaderboardEntry(
        carrier: FictionalCarrier,
        aiState: com.example.dopravce.model.route.AiCarrierState,
        activeContractsCount: Int
    ): LeaderboardEntry {
        val currentWealth = aiState.totalWealth
        val routesCount = carrier.baseRoutes + activeContractsCount
        val score = (currentWealth / 10_000L).coerceAtLeast(0L) +
            (aiState.fleetSize * 150L) +
            (routesCount * 350L) +
            (aiState.reputation * 45L) +
            (aiState.totalPassengersCarried / 500L)

        return LeaderboardEntry(
            id = carrier.id,
            rank = 0,
            name = carrier.name,
            shortCode = carrier.shortCode,
            isPlayer = false,
            totalScore = score,
            wealth = currentWealth,
            fleetSize = aiState.fleetSize,
            routesCount = routesCount,
            reputation = aiState.reputation,
            passengersCarried = aiState.totalPassengersCarried,
            brandColorHex = carrier.brandColorHex,
            description = carrier.description
        )
    }
}
