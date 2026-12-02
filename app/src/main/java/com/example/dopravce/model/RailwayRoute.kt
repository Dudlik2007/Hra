package com.example.dopravce.model

enum class RouteCategory(
    val code: String,
    val title: String,
    val baseOskmYield: Double
) {
    SUBURBAN("S", "Příměstské (S)", 0.75),
    FAST("R", "Rychlíky (R)", 0.80),
    EXPRESS("Ex", "Expresy (Ex)", 0.86)
}

data class RailwayRoute(
    val id: String,
    val code: String,
    val category: RouteCategory,
    val name: String,
    val fromStation: String,
    val toStation: String,
    val distanceKm: Int,
    val dailyTrips: Int, // number of runs per day
    val traction: TractionType,
    val avgPassengerDemand: Int,
    val requiredCapacity: Int,
    val requiresLowFloor: Boolean,
    val requiresEtcs: Boolean = false,
    val trackRentalCost: Double = 0.0, // Cena pronájmu tratě (CZK/vlkm)
    val subsidyPerVlKm: Double, // payment from Region / MDČR (CZK/vlkm)
    val ticketPrice: Double, // average ticket revenue per passenger
    val description: String,
    val difficulty: String = "Střední",
    val availableFromRound: Int = 1
) {
    // 1 game round represents an operating block (1 full calendar month = 30 operating days of regular timetable)
    val roundPeriodMultiplier: Int get() = 30
    val totalRoundTrips: Int get() = dailyTrips * roundPeriodMultiplier
    val roundVlKm: Int get() = distanceKm * totalRoundTrips

    /**
     * Standard passenger line code designation (e.g. "S2", "EX1", "R16", "S11").
     */
    val lineDesignation: String get() {
        val firstPart = code.split("/").first().trim()
        return if (firstPart.startsWith("Ex", ignoreCase = true)) {
            firstPart.uppercase()
        } else {
            firstPart
        }
    }

    /**
     * Kolo, od kterého je linka dostupná pro vypsání do soutěží (progresivní odemykání linek).
     */
    val unlockRound: Int get() {
        if (id.startsWith("comm_")) return 1
        if (availableFromRound > 1) return availableFromRound
        return when (category) {
            RouteCategory.SUBURBAN -> when {
                distanceKm <= 35 -> 1
                distanceKm <= 55 -> 2
                distanceKm <= 85 -> 3
                else -> 4
            }
            RouteCategory.FAST -> when {
                distanceKm <= 100 -> 4
                distanceKm <= 160 -> 6
                else -> 8
            }
            RouteCategory.EXPRESS -> when {
                distanceKm <= 200 -> 8
                distanceKm <= 300 -> 10
                else -> 12
            }
        }
    }
}

data class ActiveContract(
    val routeId: String,
    val assignedTrainUnitIds: List<String> = emptyList(),
    val contractRoundsLeft: Int = 5,
    val contractedSubsidyPerVlKm: Double = 0.0,
    val qualityBonusPercent: Int = 0, // e.g. from complementary services
    val penaltyDeduction: Long = 0,
    val assignedConductorIds: List<String> = emptyList(),
    // Modern tender fields with safe backwards-compatible defaults
    val contractId: String = "contract_" + routeId,
    val tenderId: String? = null,
    val winningCarrierId: String = "player",
    val contractRoundsTotal: Int = 5,
    val agreedCompensationPerRound: Long = (contractedSubsidyPerVlKm * 1000L).toLong().coerceAtLeast(60_000L),
    val agreedTicketPrice: Double = 50.0,
    val requirements: com.example.dopravce.model.route.TenderRequirements? = null,
    val marketConditions: com.example.dopravce.model.route.TenderMarketConditions? = null,
    val lastRoundResult: com.example.dopravce.model.route.RouteRoundResult? = null,
    val proposedVehicleNames: List<String> = emptyList(),
    val isCommercial: Boolean = false,
    val commercialNodeIds: List<String> = emptyList()
) {
    val assignedTrainUnitId: String? get() = assignedTrainUnitIds.firstOrNull()

    fun effectiveRequirements(
        route: RailwayRoute = RouteCatalog.getById(routeId)
    ): com.example.dopravce.model.route.TenderRequirements {
        return requirements ?: com.example.dopravce.model.route.TenderRequirements(
            dailyTrainPairs = (route.dailyTrips / 2).coerceAtLeast(1),
            requiredCapacityPerTrain = route.requiredCapacity,
            requiredTraction = route.traction,
            requiresEtcs = route.requiresEtcs,
            requiresLowFloor = route.requiresLowFloor
        )
    }

    fun getRequiredTrainSetsCount(
        route: RailwayRoute = RouteCatalog.getById(routeId)
    ): Int {
        return com.example.dopravce.engine.economy.TenderCostEstimateCalculator
            .calculateTrainPlan(route, effectiveRequirements(route))
            .neededSetsCount
            .coerceAtLeast(1)
    }
}

object RouteCatalog {
    // =========================================================================
    // EXPRESNÍ LINKY (Ex) - Dálkové páteřní koridory s ETCS
    // =========================================================================
    val ROUTE_EX1 = RailwayRoute(
        id = "route_ex1",
        code = "Ex1",
        category = RouteCategory.EXPRESS,
        name = "Praha – Pardubice – Ostrava – Bohumín (– Polsko / Slovensko)",
        fromStation = "Praha hl.n.",
        toStation = "Bohumín",
        distanceKm = 411,
        dailyTrips = 4,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 280,
        requiredCapacity = 270,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 236.19,
        subsidyPerVlKm = 195.0,
        ticketPrice = 360.0,
        description = "Vlajková koridorová trasa s mezinárodním přesahem. Přísný výhradní provoz ETCS, vysoká rychlost a prémiový servis.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_EX2 = RailwayRoute(
        id = "route_ex2",
        code = "Ex2",
        category = RouteCategory.EXPRESS,
        name = "Praha – Pardubice – Olomouc – Vsetín (– Slovensko)",
        fromStation = "Praha hl.n.",
        toStation = "Vsetín",
        distanceKm = 350,
        dailyTrips = 4,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 250,
        requiredCapacity = 240,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 198.50,
        subsidyPerVlKm = 185.0,
        ticketPrice = 320.0,
        description = "Valašský expres spojující metropoli s východní Moravou a Slovenskem po 2. a 3. koridoru.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_EX3 = RailwayRoute(
        id = "route_ex3",
        code = "Ex3",
        category = RouteCategory.EXPRESS,
        name = "Praha – Pardubice – Brno – Břeclav (– Rakousko / Slovensko)",
        fromStation = "Praha hl.n.",
        toStation = "Břeclav",
        distanceKm = 255,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 260,
        requiredCapacity = 250,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 185.00,
        subsidyPerVlKm = 180.0,
        ticketPrice = 270.0,
        description = "Klíčový jižní koridor Praha – Brno – Vídeň/Bratislava s vysokou frekvencí a vysokou poptávkou manažerů i turistů.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_EX4 = RailwayRoute(
        id = "route_ex4",
        code = "Ex4",
        category = RouteCategory.EXPRESS,
        name = "Rakousko / Slovensko – Břeclav – Otrokovice – Ostrava – Polsko",
        fromStation = "Břeclav",
        toStation = "Bohumín",
        distanceKm = 215,
        dailyTrips = 4,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 220,
        requiredCapacity = 210,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 175.00,
        subsidyPerVlKm = 175.0,
        ticketPrice = 240.0,
        description = "Transevropská tranzitní osa spojující Vídeň a Katovice přes Moravskou bránu pod zabezpečovačem ETCS.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_EX5 = RailwayRoute(
        id = "route_ex5",
        code = "Ex5",
        category = RouteCategory.EXPRESS,
        name = "Praha – Roudnice n.L. – Ústí nad Labem – Děčín (– Německo)",
        fromStation = "Praha hl.n.",
        toStation = "Děčín hl.n.",
        distanceKm = 158,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 230,
        requiredCapacity = 220,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 165.00,
        subsidyPerVlKm = 170.0,
        ticketPrice = 210.0,
        description = "Labský koridor směrem do Drážďan a Berlína. Rychlé spojení s vysokým podílem mezinárodních cestujících.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_EX6 = RailwayRoute(
        id = "route_ex6",
        code = "Ex6",
        category = RouteCategory.EXPRESS,
        name = "Praha – Plzeň – Domažlice / Cheb (– Německo)",
        fromStation = "Praha hl.n.",
        toStation = "Cheb",
        distanceKm = 220,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 210,
        requiredCapacity = 200,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 170.00,
        subsidyPerVlKm = 175.0,
        ticketPrice = 230.0,
        description = "Západní expres procházející Ejpovickým tunelem. Přísné nároky na trakci a přesnost jízdního řádu.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_EX7 = RailwayRoute(
        id = "route_ex7",
        code = "Ex7 / R17",
        category = RouteCategory.EXPRESS,
        name = "Praha – Tábor – České Budějovice (– Český Krumlov / Rakousko)",
        fromStation = "Praha hl.n.",
        toStation = "České Budějovice",
        distanceKm = 195,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 215,
        requiredCapacity = 200,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 178.00,
        subsidyPerVlKm = 180.0,
        ticketPrice = 240.0,
        description = "Jižní expres po zmodernizovaném 4. železničním koridoru s rychlostí 160–200 km/h.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    // =========================================================================
    // RYCHLÍKOVÉ LINKY (R) - Mezikrajská dálková doprava
    // =========================================================================
    val ROUTE_R8 = RailwayRoute(
        id = "route_r8",
        code = "R8",
        category = RouteCategory.FAST,
        name = "Brno – Přerov – Ostrava – Bohumín",
        fromStation = "Brno hl.n.",
        toStation = "Bohumín",
        distanceKm = 175,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 180,
        requiredCapacity = 170,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 42.00,
        subsidyPerVlKm = 160.0,
        ticketPrice = 190.0,
        description = "Významná meziměstská rychlíková linka propojující dvě největší moravské aglomerace.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R9 = RailwayRoute(
        id = "route_r9",
        code = "R9",
        category = RouteCategory.FAST,
        name = "Praha – Havlíčkův Brod – Brno / Jihlava",
        fromStation = "Praha hl.n.",
        toStation = "Brno hl.n.",
        distanceKm = 230,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 170,
        requiredCapacity = 160,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 38.00,
        subsidyPerVlKm = 155.0,
        ticketPrice = 210.0,
        description = "Vysočinský rychlík. Páteřní obsluha kraje Vysočina vedená přes Havlíčkův Brod.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R10 = RailwayRoute(
        id = "route_r10",
        code = "R10",
        category = RouteCategory.FAST,
        name = "Praha – Chlumec n.C. – Hradec Králové – Trutnov",
        fromStation = "Praha hl.n.",
        toStation = "Trutnov hl.n.",
        distanceKm = 160,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 165,
        requiredCapacity = 160,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 34.00,
        subsidyPerVlKm = 150.0,
        ticketPrice = 180.0,
        description = "Krakonoš. Rychlík z hlavního města do Podkrkonoší a Trutnova s motorovou trakcí v koncovém úseku.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R11 = RailwayRoute(
        id = "route_r11",
        code = "R11",
        category = RouteCategory.FAST,
        name = "Brno – Jihlava – České Budějovice – Plzeň",
        fromStation = "Brno hl.n.",
        toStation = "Plzeň hl.n.",
        distanceKm = 310,
        dailyTrips = 4,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 150,
        requiredCapacity = 140,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 32.00,
        subsidyPerVlKm = 165.0,
        ticketPrice = 260.0,
        description = "Rožmberk / Bezdrev. Dlouhá transverzální motorová linka napříč celou jižní polovinou republiky.",
        difficulty = "Náročná",
        availableFromRound = 1
    )

    val ROUTE_R12 = RailwayRoute(
        id = "route_r12",
        code = "R12",
        category = RouteCategory.FAST,
        name = "Brno – Prostějov – Olomouc – Šumperk",
        fromStation = "Brno hl.n.",
        toStation = "Šumperk",
        distanceKm = 145,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 160,
        requiredCapacity = 150,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 36.00,
        subsidyPerVlKm = 145.0,
        ticketPrice = 160.0,
        description = "Rychlík Bouzov obsluhující Hanou a pokračující do podhůří Jeseníků.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R13 = RailwayRoute(
        id = "route_r13",
        code = "R13",
        category = RouteCategory.FAST,
        name = "Brno – Břeclav – Hodonín – Otrokovice – Olomouc",
        fromStation = "Brno hl.n.",
        toStation = "Olomouc hl.n.",
        distanceKm = 170,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 165,
        requiredCapacity = 155,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 40.00,
        subsidyPerVlKm = 145.0,
        ticketPrice = 175.0,
        description = "Moravan. Okružní spojnice jihomoravských a zlínských měst s Olomoucí podél Moravy.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R14 = RailwayRoute(
        id = "route_r14",
        code = "R14",
        category = RouteCategory.FAST,
        name = "Pardubice – Hradec Králové – Liberec – Ústí nad Labem",
        fromStation = "Pardubice hl.n.",
        toStation = "Ústí nad Labem",
        distanceKm = 210,
        dailyTrips = 4,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 140,
        requiredCapacity = 130,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 30.00,
        subsidyPerVlKm = 155.0,
        ticketPrice = 200.0,
        description = "Severočeský a východočeský motorový rychlík spojující čtyři krajská města.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R15 = RailwayRoute(
        id = "route_r15",
        code = "R15",
        category = RouteCategory.FAST,
        name = "Praha – Ústí nad Labem – Karlovy Vary – Cheb",
        fromStation = "Praha hl.n.",
        toStation = "Cheb",
        distanceKm = 240,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 175,
        requiredCapacity = 165,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 45.00,
        subsidyPerVlKm = 160.0,
        ticketPrice = 220.0,
        description = "Krušnohor. Podkrušnohorská magistrála propojující Prahu, Ústí, Most, Chomutov a lázeňské Karlovy Vary.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R16 = RailwayRoute(
        id = "route_r16",
        code = "R16",
        category = RouteCategory.FAST,
        name = "Praha – Beroun – Zdice – Rokycany – Plzeň – Klatovy",
        fromStation = "Praha hl.n.",
        toStation = "Klatovy",
        distanceKm = 155,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 175,
        requiredCapacity = 160,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 42.00,
        subsidyPerVlKm = 150.0,
        ticketPrice = 180.0,
        description = "Berounka. Rychlík propojující hlavní město s Plzeňskem a bránou Šumavy v Klatovech.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R18 = RailwayRoute(
        id = "route_r18",
        code = "R18",
        category = RouteCategory.FAST,
        name = "Praha – Pardubice – Česká Třebová – Olomouc – Zlín / Luhačovice",
        fromStation = "Praha hl.n.",
        toStation = "Luhačovice",
        distanceKm = 280,
        dailyTrips = 4,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 190,
        requiredCapacity = 180,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 65.00,
        subsidyPerVlKm = 165.0,
        ticketPrice = 250.0,
        description = "Slovácký expres do lázní Luhačovice a Zlína. Vede z velké části po 1. a 2. koridoru s ETCS.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_R19 = RailwayRoute(
        id = "route_r19",
        code = "R19",
        category = RouteCategory.FAST,
        name = "Praha – Pardubice – Česká Třebová – Svitavy – Brno",
        fromStation = "Praha hl.n.",
        toStation = "Brno hl.n.",
        distanceKm = 255,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 185,
        requiredCapacity = 175,
        requiresLowFloor = false,
        requiresEtcs = true,
        trackRentalCost = 60.00,
        subsidyPerVlKm = 160.0,
        ticketPrice = 230.0,
        description = "Svitava. Tradiční rychlíkové spojení Čech a Moravy přes Českou Třebovou s plným ETCS dohledem.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_R20 = RailwayRoute(
        id = "route_r20",
        code = "R20",
        category = RouteCategory.FAST,
        name = "Praha – Roudnice nad Labem – Ústí nad Labem – Děčín",
        fromStation = "Praha Masarykovo n.",
        toStation = "Děčín hl.n.",
        distanceKm = 130,
        dailyTrips = 8,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 170,
        requiredCapacity = 160,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 36.00,
        subsidyPerVlKm = 145.0,
        ticketPrice = 160.0,
        description = "Labe. Rychlík doplňující expresy na trati Praha – Ústí s častějšími zastávkami v Polabí.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R21 = RailwayRoute(
        id = "route_r21",
        code = "R21",
        category = RouteCategory.FAST,
        name = "Praha – Mladá Boleslav – Turnov – Tanvald",
        fromStation = "Praha hl.n.",
        toStation = "Tanvald",
        distanceKm = 135,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 135,
        requiredCapacity = 130,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 28.00,
        subsidyPerVlKm = 140.0,
        ticketPrice = 160.0,
        description = "Jizera. Malebný motorový rychlík přes Český ráj do Jizerských hor.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R22 = RailwayRoute(
        id = "route_r22",
        code = "R22",
        category = RouteCategory.FAST,
        name = "Kolín – Mladá Boleslav – Česká Lípa – Rumburk",
        fromStation = "Kolín",
        toStation = "Rumburk",
        distanceKm = 155,
        dailyTrips = 4,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 130,
        requiredCapacity = 120,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 25.00,
        subsidyPerVlKm = 145.0,
        ticketPrice = 170.0,
        description = "Bezděz. Mezikrajský motorový rychlík ze středních Čech do Šluknovského výběžku.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R23 = RailwayRoute(
        id = "route_r23",
        code = "R23",
        category = RouteCategory.FAST,
        name = "Kolín – Lysá n.L. – Mělník – Litoměřice – Ústí nad Labem",
        fromStation = "Kolín",
        toStation = "Ústí nad Labem západ",
        distanceKm = 130,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 150,
        requiredCapacity = 140,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 35.00,
        subsidyPerVlKm = 140.0,
        ticketPrice = 150.0,
        description = "Střekov. Pravobřežní elektrizovaná spojnice Polabí a Severních Čech.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R24 = RailwayRoute(
        id = "route_r24",
        code = "R24",
        category = RouteCategory.FAST,
        name = "Praha – Kladno – Lužná u Rakovníka – Rakovník",
        fromStation = "Praha Masarykovo n.",
        toStation = "Rakovník",
        distanceKm = 72,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 120,
        requiredCapacity = 110,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 22.00,
        subsidyPerVlKm = 130.0,
        ticketPrice = 95.0,
        description = "Rakovnický rychlík. Spolehlivé motorové spojení přes největší středočeské město Kladno.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_R25 = RailwayRoute(
        id = "route_r25",
        code = "R25",
        category = RouteCategory.FAST,
        name = "Plzeň – Žatec – Chomutov – Most",
        fromStation = "Plzeň hl.n.",
        toStation = "Most",
        distanceKm = 120,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 125,
        requiredCapacity = 115,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 24.00,
        subsidyPerVlKm = 135.0,
        ticketPrice = 140.0,
        description = "Žatecký rychlík přes chmelařskou oblast propojující Plzeňsko s pánevní oblastí Mostecka.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R26 = RailwayRoute(
        id = "route_r26",
        code = "R26",
        category = RouteCategory.FAST,
        name = "Praha – Beroun – Příbram – Písek – České Budějovice",
        fromStation = "Praha hl.n.",
        toStation = "České Budějovice",
        distanceKm = 185,
        dailyTrips = 4,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 140,
        requiredCapacity = 130,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 28.00,
        subsidyPerVlKm = 150.0,
        ticketPrice = 190.0,
        description = "Otava. Nezatrolejovaný jižní tah podél Brd a řeky Otavy přes královský Písek.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R27 = RailwayRoute(
        id = "route_r27",
        code = "R27",
        category = RouteCategory.FAST,
        name = "Ostrava – Opava – Krnov – Olomouc",
        fromStation = "Ostrava střed",
        toStation = "Olomouc hl.n.",
        distanceKm = 130,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 130,
        requiredCapacity = 120,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 25.00,
        subsidyPerVlKm = 140.0,
        ticketPrice = 150.0,
        description = "Praděd. Pestrý horský motorový rychlík z Ostravska přes Slezsko a Krnovsko na Hanou.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_R29 = RailwayRoute(
        id = "route_r29",
        code = "R29",
        category = RouteCategory.FAST,
        name = "Cheb – Schirnding – Marktredwitz (– Německo)",
        fromStation = "Cheb",
        toStation = "Marktredwitz",
        distanceKm = 45,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 100,
        requiredCapacity = 90,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 22.00,
        subsidyPerVlKm = 135.0,
        ticketPrice = 90.0,
        description = "Přeshraniční motorový spěšný spoj propojující západní Čechy s bavorskou železniční sítí.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    // =========================================================================
    // PŘÍMĚSTSKÉ A REGIONÁLNÍ LINKY (S) - Páteřní aglomerace a malebné lokálky
    // =========================================================================
    val ROUTE_S1 = RailwayRoute(
        id = "route_s1",
        code = "S1",
        category = RouteCategory.SUBURBAN,
        name = "Praha Masarykovo n. – Český Brod – Poříčany – Pečky – Kolín",
        fromStation = "Praha Masarykovo n.",
        toStation = "Kolín",
        distanceKm = 62,
        dailyTrips = 10,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 240,
        requiredCapacity = 230,
        requiresLowFloor = true,
        requiresEtcs = true,
        trackRentalCost = 6.11,
        subsidyPerVlKm = 140.0,
        ticketPrice = 78.0,
        description = "Nejvytíženější středočeská příměstská linka po 1. koridoru pod dohledem ETCS. Vyžaduje kapacitní nízkopodlažní jednotky.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_S2 = RailwayRoute(
        id = "route_s2",
        code = "S2",
        category = RouteCategory.SUBURBAN,
        name = "Praha Masarykovo n. – Čelákovice – Lysá n.L. – Nymburk – Kolín",
        fromStation = "Praha Masarykovo n.",
        toStation = "Kolín",
        distanceKm = 74,
        dailyTrips = 10,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 220,
        requiredCapacity = 200,
        requiresLowFloor = true,
        requiresEtcs = true,
        trackRentalCost = 7.03,
        subsidyPerVlKm = 138.0,
        ticketPrice = 82.0,
        description = "Pravobřežní polabská linka s velkým návalem dojíždějících žáků a pracujících do Prahy.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_S3 = RailwayRoute(
        id = "route_s3",
        code = "S3",
        category = RouteCategory.SUBURBAN,
        name = "Praha – Neratovice – Všetaty – Mladá Boleslav / Mělník",
        fromStation = "Praha hl.n.",
        toStation = "Mladá Boleslav",
        distanceKm = 87,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 130,
        requiredCapacity = 120,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 7.93,
        subsidyPerVlKm = 128.0,
        ticketPrice = 88.0,
        description = "Důležitá motorová tangenta spojující Prahu s automobilovým městem Mladá Boleslav.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_S4 = RailwayRoute(
        id = "route_s4",
        code = "S4",
        category = RouteCategory.SUBURBAN,
        name = "Praha Masarykovo n. – Kralupy nad Vltavou – Vraňany – Hněvice",
        fromStation = "Praha Masarykovo n.",
        toStation = "Hněvice",
        distanceKm = 57,
        dailyTrips = 8,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 180,
        requiredCapacity = 170,
        requiresLowFloor = true,
        requiresEtcs = true,
        trackRentalCost = 5.74,
        subsidyPerVlKm = 135.0,
        ticketPrice = 72.0,
        description = "Severní podřipská linka podél Vltavy a Labe na koridoru s ETCS.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_S5 = RailwayRoute(
        id = "route_s5",
        code = "S5",
        category = RouteCategory.SUBURBAN,
        name = "Praha – Hostivice – Kladno",
        fromStation = "Praha Masarykovo n.",
        toStation = "Kladno",
        distanceKm = 32,
        dailyTrips = 12,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 145,
        requiredCapacity = 135,
        requiresLowFloor = true,
        requiresEtcs = false,
        trackRentalCost = 3.09,
        subsidyPerVlKm = 125.0,
        ticketPrice = 52.0,
        description = "Intenzivní taktová linka do největšího města kraje. Požadována vysoká spolehlivost souprav.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S6 = RailwayRoute(
        id = "route_s6",
        code = "S6",
        category = RouteCategory.SUBURBAN,
        name = "Praha Smíchov – Rudná u Prahy – Beroun",
        fromStation = "Praha Smíchov",
        toStation = "Beroun",
        distanceKm = 33,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 95,
        requiredCapacity = 85,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.40,
        subsidyPerVlKm = 115.0,
        ticketPrice = 50.0,
        description = "Hrbatá. Skalnatá trať přes Prokopské údolí a Rudnou vhodná pro motorové soupravy.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S7 = RailwayRoute(
        id = "route_s7",
        code = "S7",
        category = RouteCategory.SUBURBAN,
        name = "Praha hl.n. – Praha Radotín – Karlštejn – Beroun",
        fromStation = "Praha hl.n.",
        toStation = "Beroun",
        distanceKm = 43,
        dailyTrips = 12,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 260,
        requiredCapacity = 250,
        requiresLowFloor = true,
        requiresEtcs = true,
        trackRentalCost = 4.24,
        subsidyPerVlKm = 145.0,
        ticketPrice = 65.0,
        description = "Královská trať údolím Berounky pod hrad Karlštejn s obrovským objemem cestujících a plným ETCS.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_S8 = RailwayRoute(
        id = "route_s8",
        code = "S8 / Posázavský pacifik",
        category = RouteCategory.SUBURBAN,
        name = "Praha hl.n. – Vrané nad Vltavou – Jílové u Prahy – Čerčany",
        fromStation = "Praha hl.n.",
        toStation = "Čerčany",
        distanceKm = 59,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 120,
        requiredCapacity = 110,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 6.00,
        subsidyPerVlKm = 120.0,
        ticketPrice = 85.0,
        description = "Slavný Posázavský pacifik. Legendární trampská a výletní trať přes Žampach a kaňon Sázavy.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S9 = RailwayRoute(
        id = "route_s9",
        code = "S9",
        category = RouteCategory.SUBURBAN,
        name = "Milovice – Lysá n.L. – Praha – Říčany – Strančice – Benešov u Prahy",
        fromStation = "Milovice",
        toStation = "Benešov u Prahy",
        distanceKm = 92,
        dailyTrips = 10,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 250,
        requiredCapacity = 240,
        requiresLowFloor = true,
        requiresEtcs = true,
        trackRentalCost = 9.14,
        subsidyPerVlKm = 148.0,
        ticketPrice = 95.0,
        description = "Severojižní elektrická osa procházející celou Prahou. Vysoká hustota spojů a vysoké nároky na kapacitu.",
        difficulty = "Koridorová (ETCS)",
        availableFromRound = 1
    )

    val ROUTE_S10 = RailwayRoute(
        id = "route_s10",
        code = "S10",
        category = RouteCategory.SUBURBAN,
        name = "Kolín – Týnec nad Labem – Přelouč",
        fromStation = "Kolín",
        toStation = "Přelouč",
        distanceKm = 30,
        dailyTrips = 8,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 110,
        requiredCapacity = 100,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 4.80,
        subsidyPerVlKm = 110.0,
        ticketPrice = 45.0,
        description = "Klidné polabské příměstské zastávkové spojení Kolínska a Přeloučska.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S11 = RailwayRoute(
        id = "route_s11",
        code = "S11",
        category = RouteCategory.SUBURBAN,
        name = "Pečky – Bošice – Kouřim",
        fromStation = "Pečky",
        toStation = "Kouřim",
        distanceKm = 17,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 42,
        requiredCapacity = 45,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.20,
        subsidyPerVlKm = 95.0,
        ticketPrice = 35.0,
        description = "Kouřimka. Romantická zemědělská lokálka ideální pro sólo motorový vůz řady 810.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S12 = RailwayRoute(
        id = "route_s12",
        code = "S12",
        category = RouteCategory.SUBURBAN,
        name = "Poříčany – Sadská – Nymburk hl.n.",
        fromStation = "Poříčany",
        toStation = "Nymburk hl.n.",
        distanceKm = 15,
        dailyTrips = 8,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 90,
        requiredCapacity = 85,
        requiresLowFloor = true,
        requiresEtcs = false,
        trackRentalCost = 4.10,
        subsidyPerVlKm = 110.0,
        ticketPrice = 35.0,
        description = "Krátká elektrizovaná spojka mezi dvěma hlavními polabskými tratěmi.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S18 = RailwayRoute(
        id = "route_s18",
        code = "S18",
        category = RouteCategory.SUBURBAN,
        name = "Kolín – Bečváry – Uhlířské Janovice – Ledečko – Sázava",
        fromStation = "Kolín",
        toStation = "Sázava",
        distanceKm = 42,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 50,
        requiredCapacity = 48,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.60,
        subsidyPerVlKm = 100.0,
        ticketPrice = 55.0,
        description = "Středočeská venkovská lokálka přes Uhlířskojanovicko až k řece Sázavě.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S20 = RailwayRoute(
        id = "route_s20",
        code = "S20",
        category = RouteCategory.SUBURBAN,
        name = "Kolín – Kutná Hora hl.n. – Čáslav – Světlá nad Sázavou",
        fromStation = "Kolín",
        toStation = "Světlá nad Sázavou",
        distanceKm = 52,
        dailyTrips = 8,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 125,
        requiredCapacity = 115,
        requiresLowFloor = true,
        requiresEtcs = false,
        trackRentalCost = 5.20,
        subsidyPerVlKm = 125.0,
        ticketPrice = 68.0,
        description = "Elektrizovaná spojnice Polabí s historickou Kutnou Horou a Vysočinou.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_S21 = RailwayRoute(
        id = "route_s21",
        code = "S21",
        category = RouteCategory.SUBURBAN,
        name = "Nymburk – Křinec – Kopidlno – Jičín",
        fromStation = "Nymburk hl.n.",
        toStation = "Jičín",
        distanceKm = 43,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 60,
        requiredCapacity = 55,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.80,
        subsidyPerVlKm = 105.0,
        ticketPrice = 55.0,
        description = "Venkovská motorová linka do pohádkového města Jičína v Českém ráji.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S22 = RailwayRoute(
        id = "route_s22",
        code = "S22",
        category = RouteCategory.SUBURBAN,
        name = "Praha Masarykovo n. – Lysá nad Labem – Milovice",
        fromStation = "Praha Masarykovo n.",
        toStation = "Milovice",
        distanceKm = 40,
        dailyTrips = 10,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 185,
        requiredCapacity = 175,
        requiresLowFloor = true,
        requiresEtcs = false,
        trackRentalCost = 6.20,
        subsidyPerVlKm = 135.0,
        ticketPrice = 58.0,
        description = "Přímé elektrické spojení rychle rostoucího města Milovice s centrem metropole.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_S23 = RailwayRoute(
        id = "route_s23",
        code = "S23",
        category = RouteCategory.SUBURBAN,
        name = "Čelákovice – Brandýs nad Labem – Neratovice",
        fromStation = "Čelákovice",
        toStation = "Neratovice",
        distanceKm = 24,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 52,
        requiredCapacity = 48,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.30,
        subsidyPerVlKm = 100.0,
        ticketPrice = 40.0,
        description = "Místní motorová dráha propojující města podél Labe severovýchodně od Prahy.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S27 = RailwayRoute(
        id = "route_s27",
        code = "S27",
        category = RouteCategory.SUBURBAN,
        name = "Čáslav – Žleby – Třemošnice",
        fromStation = "Čáslav",
        toStation = "Třemošnice",
        distanceKm = 17,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 44,
        requiredCapacity = 45,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.10,
        subsidyPerVlKm = 92.0,
        ticketPrice = 35.0,
        description = "Malebná podhorská lokálka pod zříceninu hradu Lichnice a Železné hory. Doména řady 810.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S28 = RailwayRoute(
        id = "route_s28",
        code = "S28",
        category = RouteCategory.SUBURBAN,
        name = "Kutná Hora hl.n. – Zbraslavice – Zruč nad Sázavou",
        fromStation = "Kutná Hora hl.n.",
        toStation = "Zruč nad Sázavou",
        distanceKm = 36,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 52,
        requiredCapacity = 50,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.50,
        subsidyPerVlKm = 98.0,
        ticketPrice = 50.0,
        description = "Kutnohorská lokálka šplhající do pahorkatiny Posázaví.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S30 = RailwayRoute(
        id = "route_s30",
        code = "S30",
        category = RouteCategory.SUBURBAN,
        name = "Mladá Boleslav hl.n. – Bakov nad Jizerou – Turnov",
        fromStation = "Mladá Boleslav hl.n.",
        toStation = "Turnov",
        distanceKm = 45,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 72,
        requiredCapacity = 68,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.90,
        subsidyPerVlKm = 110.0,
        ticketPrice = 60.0,
        description = "Krásná Pojizerská dráha spojující průmyslovou Boleslav se srdcem Českého ráje v Turnově.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_S33 = RailwayRoute(
        id = "route_s33",
        code = "S33",
        category = RouteCategory.SUBURBAN,
        name = "Mělník – Mšeno – Dolní Bousov – Mladá Boleslav",
        fromStation = "Mělník",
        toStation = "Mladá Boleslav hl.n.",
        distanceKm = 48,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 52,
        requiredCapacity = 48,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.40,
        subsidyPerVlKm = 105.0,
        ticketPrice = 62.0,
        description = "Kokořínská lokálka. Oblíbená turistická trať vedoucí pískovcovým skalním městem a roklemi.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S34 = RailwayRoute(
        id = "route_s34",
        code = "S34",
        category = RouteCategory.SUBURBAN,
        name = "Praha Masarykovo n. – Praha Vysočany – Praha-Čakovice",
        fromStation = "Praha Masarykovo n.",
        toStation = "Praha-Čakovice",
        distanceKm = 19,
        dailyTrips = 12,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 80,
        requiredCapacity = 75,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 4.20,
        subsidyPerVlKm = 115.0,
        ticketPrice = 38.0,
        description = "Městská železniční linka obsluhující severovýchodní pražské čtvrti. Legendární nasazením vozů 810.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S40 = RailwayRoute(
        id = "route_s40",
        code = "S40",
        category = RouteCategory.SUBURBAN,
        name = "Kralupy nad Vltavou – Podlešín – Slaný",
        fromStation = "Kralupy nad Vltavou",
        toStation = "Slaný",
        distanceKm = 21,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 50,
        requiredCapacity = 48,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.20,
        subsidyPerVlKm = 98.0,
        ticketPrice = 38.0,
        description = "Slánská lokálka propojující vltavský uzel Kralupy s královským městem Slaný.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S43 = RailwayRoute(
        id = "route_s43",
        code = "S43",
        category = RouteCategory.SUBURBAN,
        name = "Neratovice – Chvatěruby – Kralupy nad Vltavou",
        fromStation = "Neratovice",
        toStation = "Kralupy nad Vltavou",
        distanceKm = 23,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 46,
        requiredCapacity = 45,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.10,
        subsidyPerVlKm = 95.0,
        ticketPrice = 38.0,
        description = "Spojka mezi polabskou a vltavskou tratí. Nenáročný provoz motoráků.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S44 = RailwayRoute(
        id = "route_s44",
        code = "S44",
        category = RouteCategory.SUBURBAN,
        name = "Kralupy nad Vltavou – Velvary",
        fromStation = "Kralupy nad Vltavou",
        toStation = "Velvary",
        distanceKm = 10,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 42,
        requiredCapacity = 45,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 2.80,
        subsidyPerVlKm = 90.0,
        ticketPrice = 25.0,
        description = "Krátká odbočná lokálka do Velvar. Nejjednodušší obrat pro sólový motorák 810.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S45 = RailwayRoute(
        id = "route_s45",
        code = "S45",
        category = RouteCategory.SUBURBAN,
        name = "Kladno – Brandýsek – Zákolany – Kralupy nad Vltavou",
        fromStation = "Kladno",
        toStation = "Kralupy nad Vltavou",
        distanceKm = 25,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 65,
        requiredCapacity = 60,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.40,
        subsidyPerVlKm = 100.0,
        ticketPrice = 40.0,
        description = "Bývalá uhelná buštěhradská spojka vedoucí kolem zříceniny hradu Okoř a Památníku Lidice.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S49 = RailwayRoute(
        id = "route_s49",
        code = "S49",
        category = RouteCategory.SUBURBAN,
        name = "Praha Hostivař – Praha Libeň – Roztoky u Prahy",
        fromStation = "Praha Hostivař",
        toStation = "Roztoky u Prahy",
        distanceKm = 21,
        dailyTrips = 10,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 140,
        requiredCapacity = 135,
        requiresLowFloor = true,
        requiresEtcs = false,
        trackRentalCost = 5.50,
        subsidyPerVlKm = 130.0,
        ticketPrice = 42.0,
        description = "Městská železniční linka spojující jihovýchod a sever Prahy s oblíbeným městem Roztoky.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_S50 = RailwayRoute(
        id = "route_s50",
        code = "S50",
        category = RouteCategory.SUBURBAN,
        name = "Kladno – Stochov – Lužná u Rakovníka – Rakovník",
        fromStation = "Kladno",
        toStation = "Rakovník",
        distanceKm = 42,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 80,
        requiredCapacity = 75,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.60,
        subsidyPerVlKm = 110.0,
        ticketPrice = 58.0,
        description = "Zastávkové spojení procházející kolem železničního muzea ČD v Lužné u Rakovníka.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S54 = RailwayRoute(
        id = "route_s54",
        code = "S54",
        category = RouteCategory.SUBURBAN,
        name = "Hostivice – Středokluky – Noutonice – Podlešín",
        fromStation = "Hostivice",
        toStation = "Podlešín",
        distanceKm = 27,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 45,
        requiredCapacity = 45,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.20,
        subsidyPerVlKm = 95.0,
        ticketPrice = 42.0,
        description = "Klidná trať míjející letiště a zříceninu hradu Okoř.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S57 = RailwayRoute(
        id = "route_s57",
        code = "S57",
        category = RouteCategory.SUBURBAN,
        name = "Rakovník – Blatno u Jesenice – Žlutice",
        fromStation = "Rakovník",
        toStation = "Žlutice",
        distanceKm = 49,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 50,
        requiredCapacity = 48,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.40,
        subsidyPerVlKm = 105.0,
        ticketPrice = 65.0,
        description = "Prodloužení tratě 161 směrem do Karlovarského kraje a údolí řeky Střely.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S60 = RailwayRoute(
        id = "route_s60",
        code = "S60",
        category = RouteCategory.SUBURBAN,
        name = "Beroun – Zdice – Lochovice – Příbram – Březnice – Blatná",
        fromStation = "Beroun",
        toStation = "Blatná",
        distanceKm = 78,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 95,
        requiredCapacity = 90,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 4.20,
        subsidyPerVlKm = 120.0,
        ticketPrice = 95.0,
        description = "Podbrdská motorová linka spojující hornickou Příbram a jihočeskou Blatnou.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_S65 = RailwayRoute(
        id = "route_s65",
        code = "S65 / Pražský Semmering",
        category = RouteCategory.SUBURBAN,
        name = "Praha hl.n. – Praha Smíchov sev.n. – Hostivice – Rudná u Prahy",
        fromStation = "Praha hl.n.",
        toStation = "Rudná u Prahy",
        distanceKm = 26,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 65,
        requiredCapacity = 60,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 4.00,
        subsidyPerVlKm = 105.0,
        ticketPrice = 42.0,
        description = "Slavný Pražský Semmering po vysokých viaduktech nad Hlubočepy s výhledem na celou metropoli.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S66 = RailwayRoute(
        id = "route_s66",
        code = "S66",
        category = RouteCategory.SUBURBAN,
        name = "Březnice – Čimelice – Písek",
        fromStation = "Březnice",
        toStation = "Písek",
        distanceKm = 43,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 55,
        requiredCapacity = 52,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.30,
        subsidyPerVlKm = 100.0,
        ticketPrice = 55.0,
        description = "Jihočeská motorová spojka přes Čimelice podél Otavy.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S70 = RailwayRoute(
        id = "route_s70",
        code = "S70",
        category = RouteCategory.SUBURBAN,
        name = "Beroun – Zdice – Hořovice – Kařez",
        fromStation = "Beroun",
        toStation = "Kařez",
        distanceKm = 25,
        dailyTrips = 8,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 120,
        requiredCapacity = 110,
        requiresLowFloor = true,
        requiresEtcs = false,
        trackRentalCost = 4.50,
        subsidyPerVlKm = 120.0,
        ticketPrice = 45.0,
        description = "Elektrizovaná podbrdská zastávková linka směrem na Plzeň.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_S75 = RailwayRoute(
        id = "route_s75",
        code = "S75",
        category = RouteCategory.SUBURBAN,
        name = "Beroun – Hýskov – Křivoklát – Rakovník",
        fromStation = "Beroun",
        toStation = "Rakovník",
        distanceKm = 44,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 75,
        requiredCapacity = 70,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.70,
        subsidyPerVlKm = 110.0,
        ticketPrice = 60.0,
        description = "Křivoklátská trať podél Berounky a lesů CHKO Křivoklátsko. Velmi oblíbená vodáky i turisty.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S76 = RailwayRoute(
        id = "route_s76",
        code = "S76",
        category = RouteCategory.SUBURBAN,
        name = "Zadní Třebaň – Liteň – Lochovice",
        fromStation = "Zadní Třebaň",
        toStation = "Lochovice",
        distanceKm = 27,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 44,
        requiredCapacity = 45,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.10,
        subsidyPerVlKm = 92.0,
        ticketPrice = 44.0,
        description = "Liteňská lokálka pod hřebenem Brd. Klidná romantická odbočka ze Zadní Třebaně.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S80 = RailwayRoute(
        id = "route_s80",
        code = "S80",
        category = RouteCategory.SUBURBAN,
        name = "Čerčany – Sázava – Ledečko – Zruč nad Sázavou",
        fromStation = "Čerčany",
        toStation = "Zruč nad Sázavou",
        distanceKm = 51,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 65,
        requiredCapacity = 60,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.70,
        subsidyPerVlKm = 105.0,
        ticketPrice = 68.0,
        description = "Horní Posázavský pacifik s četnými mosty a tunely podél meandrů řeky Sázavy.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S88 = RailwayRoute(
        id = "route_s88",
        code = "S88",
        category = RouteCategory.SUBURBAN,
        name = "Praha hl.n. – Vrané nad Vltavou – Měchenice – Dobříš",
        fromStation = "Praha hl.n.",
        toStation = "Dobříš",
        distanceKm = 53,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 90,
        requiredCapacity = 85,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.90,
        subsidyPerVlKm = 115.0,
        ticketPrice = 72.0,
        description = "Dobříšská větev Posázavského pacifiku stoupající z údolí Vltavy do brdských lesů.",
        difficulty = "Snadná",
        availableFromRound = 1
    )

    val ROUTE_S90 = RailwayRoute(
        id = "route_s90",
        code = "S90",
        category = RouteCategory.SUBURBAN,
        name = "Olbramovice – Sedlec-Prčice – Heřmaničky – Tábor",
        fromStation = "Olbramovice",
        toStation = "Tábor",
        distanceKm = 42,
        dailyTrips = 6,
        traction = TractionType.ELECTRIC,
        avgPassengerDemand = 105,
        requiredCapacity = 95,
        requiresLowFloor = true,
        requiresEtcs = false,
        trackRentalCost = 4.60,
        subsidyPerVlKm = 118.0,
        ticketPrice = 60.0,
        description = "Elektrizované zastávkové spojení přes Českou Sibiř do husitského Tábora.",
        difficulty = "Střední",
        availableFromRound = 1
    )

    val ROUTE_S98 = RailwayRoute(
        id = "route_s98",
        code = "S98",
        category = RouteCategory.SUBURBAN,
        name = "Benešov u Prahy – Olbramovice – Vrchotovy Janovice – Sedlčany",
        fromStation = "Benešov u Prahy",
        toStation = "Sedlčany",
        distanceKm = 33,
        dailyTrips = 6,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 50,
        requiredCapacity = 48,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.20,
        subsidyPerVlKm = 98.0,
        ticketPrice = 48.0,
        description = "Sedlčanka. Tradiční středočeská motorová dráha do rodiště známého hermelínu.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    val ROUTE_S99 = RailwayRoute(
        id = "route_s99",
        code = "S99",
        category = RouteCategory.SUBURBAN,
        name = "Benešov u Prahy – Postupice – Vlašim",
        fromStation = "Benešov u Prahy",
        toStation = "Vlašim",
        distanceKm = 19,
        dailyTrips = 8,
        traction = TractionType.DIESEL,
        avgPassengerDemand = 55,
        requiredCapacity = 50,
        requiresLowFloor = false,
        requiresEtcs = false,
        trackRentalCost = 3.10,
        subsidyPerVlKm = 92.0,
        ticketPrice = 35.0,
        description = "Klidná podblanická lokálka do Vlašimi pod horu Blaník.",
        difficulty = "Snadná (pro 810)",
        availableFromRound = 1
    )

    // Complete catalog of all routes
    val allRoutes = listOf(
        // Expresy
        ROUTE_EX1,
        ROUTE_EX2,
        ROUTE_EX3,
        ROUTE_EX4,
        ROUTE_EX5,
        ROUTE_EX6,
        ROUTE_EX7,
        // Rychlíky
        ROUTE_R8,
        ROUTE_R9,
        ROUTE_R10,
        ROUTE_R11,
        ROUTE_R12,
        ROUTE_R13,
        ROUTE_R14,
        ROUTE_R15,
        ROUTE_R16,
        ROUTE_R18,
        ROUTE_R19,
        ROUTE_R20,
        ROUTE_R21,
        ROUTE_R22,
        ROUTE_R23,
        ROUTE_R24,
        ROUTE_R25,
        ROUTE_R26,
        ROUTE_R27,
        ROUTE_R29,
        // Příměstské a regionální
        ROUTE_S1,
        ROUTE_S2,
        ROUTE_S3,
        ROUTE_S4,
        ROUTE_S5,
        ROUTE_S6,
        ROUTE_S7,
        ROUTE_S8,
        ROUTE_S9,
        ROUTE_S10,
        ROUTE_S11,
        ROUTE_S12,
        ROUTE_S18,
        ROUTE_S20,
        ROUTE_S21,
        ROUTE_S22,
        ROUTE_S23,
        ROUTE_S27,
        ROUTE_S28,
        ROUTE_S30,
        ROUTE_S33,
        ROUTE_S34,
        ROUTE_S40,
        ROUTE_S43,
        ROUTE_S44,
        ROUTE_S45,
        ROUTE_S49,
        ROUTE_S50,
        ROUTE_S54,
        ROUTE_S57,
        ROUTE_S60,
        ROUTE_S65,
        ROUTE_S66,
        ROUTE_S70,
        ROUTE_S75,
        ROUTE_S76,
        ROUTE_S80,
        ROUTE_S88,
        ROUTE_S90,
        ROUTE_S98,
        ROUTE_S99
    )

    fun getById(id: String): RailwayRoute =
        allRoutes.find { it.id == id } ?: ROUTE_S11

    fun getById(id: String, customRoutes: List<RailwayRoute>): RailwayRoute =
        customRoutes.find { it.id == id } ?: allRoutes.find { it.id == id } ?: ROUTE_S11
}
