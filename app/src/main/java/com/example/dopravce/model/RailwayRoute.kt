package com.example.dopravce.model

data class RailwayRoute(
    val id: String,
    val code: String,
    val name: String,
    val fromStation: String,
    val toStation: String,
    val distanceKm: Int,
    val dailyTrips: Int, // number of runs per round
    val traction: TractionType,
    val avgPassengerDemand: Int,
    val requiredCapacity: Int,
    val requiresLowFloor: Boolean,
    val subsidyPerVlKm: Double, // payment from Region (CZK/vlkm)
    val ticketPrice: Double, // average ticket revenue per passenger
    val description: String,
    val isStarterRoute: Boolean = false,
    val availableFromRound: Int = 1
) {
    // 1 game round represents an operating block (8 full operating days of regular timetable)
    val roundPeriodMultiplier: Int get() = 8
    val totalRoundTrips: Int get() = dailyTrips * roundPeriodMultiplier
    val roundVlKm: Int get() = distanceKm * totalRoundTrips
}

data class ActiveContract(
    val routeId: String,
    val assignedTrainUnitIds: List<String> = emptyList(),
    val contractRoundsLeft: Int = 5,
    val contractedSubsidyPerVlKm: Double,
    val qualityBonusPercent: Int = 0, // e.g. from complementary services
    val penaltyDeduction: Long = 0,
    val assignedConductorIds: List<String> = emptyList()
) {
    val assignedTrainUnitId: String? get() = assignedTrainUnitIds.firstOrNull()
}

object RouteCatalog {
    val ROUTE_STARTER = RailwayRoute(
        id = "route_162",
        code = "S57 / Trať 162",
        name = "Rakovník – Kralovice u Rakovníka",
        fromStation = "Rakovník",
        toStation = "Kralovice u Rakovníka",
        distanceKm = 27,
        dailyTrips = 4,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 38,
        requiredCapacity = 45,
        requiresLowFloor = false,
        subsidyPerVlKm = 88.0,
        ticketPrice = 46.0,
        description = "Klidná regionální lokálka v západních Čechách. Ideální pro motoráky řady 810. Přidělena Drážním úřadem do začátku.",
        isStarterRoute = true,
        availableFromRound = 0
    )

    val ROUTE_SVESTKA = RailwayRoute(
        id = "route_113",
        code = "U10 / Švestková dráha",
        name = "Litoměřice horní n. – Lovosice – Most",
        fromStation = "Litoměřice",
        toStation = "Most",
        distanceKm = 44,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 65,
        requiredCapacity = 70,
        requiresLowFloor = true,
        subsidyPerVlKm = 105.0,
        ticketPrice = 62.0,
        description = "Modernizovaná malebná trať v Českém středohoří. Kraj vyžaduje nízkopodlažní vozidla pro rodiny a turisty.",
        isStarterRoute = false,
        availableFromRound = 1
    )

    val ROUTE_POSAZAVI = RailwayRoute(
        id = "route_210",
        code = "S8 / Posázavský pacifik",
        name = "Praha hl.n. – Vrané nad Vltavou – Čerčany",
        fromStation = "Praha hl.n.",
        toStation = "Čerčany",
        distanceKm = 60,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 120,
        requiredCapacity = 110,
        requiresLowFloor = false,
        subsidyPerVlKm = 118.0,
        ticketPrice = 85.0,
        description = "Slavná výletní a rekreační trať podél Sázavy. Vysoká víkendová poptávka vyžaduje kapacitnější soupravy.",
        isStarterRoute = false,
        availableFromRound = 1
    )

    val ROUTE_SUMAVA = RailwayRoute(
        id = "route_183",
        code = "P11 / Klatovsko",
        name = "Plzeň hl.n. – Klatovy – Železná Ruda",
        fromStation = "Plzeň hl.n.",
        toStation = "Železná Ruda-Alžbětín",
        distanceKm = 94,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 135,
        requiredCapacity = 120,
        requiresLowFloor = true,
        subsidyPerVlKm = 130.0,
        ticketPrice = 145.0,
        description = "Klíčový horský koridor z krajského města na hranici s Bavorskem. Vysoké nároky na spolehlivost v zimním období.",
        isStarterRoute = false,
        availableFromRound = 2
    )

    val ROUTE_POLABI = RailwayRoute(
        id = "route_231",
        code = "S2 / Polabská linka",
        name = "Praha Masarykovo n. – Lysá nad Labem – Kolín",
        fromStation = "Praha Masarykovo n.",
        toStation = "Kolín",
        distanceKm = 73,
        dailyTrips = 10,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 240,
        requiredCapacity = 200,
        requiresLowFloor = true,
        subsidyPerVlKm = 142.0,
        ticketPrice = 98.0,
        description = "Extrémně vytížená elektrizovaná příměstská tepna. Nutnost nasazení elektrických jednotek s vysokou kapacitou.",
        isStarterRoute = false,
        availableFromRound = 2
    )

    val ROUTE_JIH = RailwayRoute(
        id = "route_ex7",
        code = "R17 / Jižní expres",
        name = "Praha hl.n. – Tábor – České Budějovice",
        fromStation = "Praha hl.n.",
        toStation = "České Budějovice",
        distanceKm = 169,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 190,
        requiredCapacity = 180,
        requiresLowFloor = false,
        subsidyPerVlKm = 165.0,
        ticketPrice = 240.0,
        description = "Rychlíková páteř 4. koridoru. Vysoká průměrná rychlost, prémiové služby a vysoké tržby z jízdného.",
        isStarterRoute = false,
        availableFromRound = 3
    )

    val allRoutes = listOf(
        ROUTE_STARTER,
        ROUTE_SVESTKA,
        ROUTE_POSAZAVI,
        ROUTE_SUMAVA,
        ROUTE_POLABI,
        ROUTE_JIH
    )

    fun getById(id: String): RailwayRoute =
        allRoutes.find { it.id == id } ?: ROUTE_STARTER
}
