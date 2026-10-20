package com.example.dopravce.model

enum class TractionType(val displayName: String) {
    DIESEL("Motorová (Nafta)"),
    ELECTRIC("Elektrická (Trakce)")
}

enum class TrainCategory(val displayName: String) {
    MOTOR_CAR("Motorový vůz"),
    MOTOR_UNIT("Motorová jednotka"),
    ELECTRIC_UNIT("Elektrická jednotka"),
    LOCO_TRAIN("Vlak s lokomotivou")
}

data class TrainSpecification(
    val id: String,
    val modelName: String,
    val nickname: String,
    val category: TrainCategory,
    val traction: TractionType,
    val seats: Int,
    val baseReliability: Int, // in % (e.g. 70 for 810)
    val isLowFloor: Boolean,
    val purchaseCost: Long, // in CZK
    val minResaleValue: Long, // in CZK
    val fuelPer100Km: Double, // liters diesel or kWh
    val maintenancePerKm: Double, // CZK per km
    val description: String
)

data class OwnedTrainUnit(
    val id: String,
    val specId: String,
    val customName: String,
    val conditionPercent: Int = 100,
    val assignedRouteId: String? = null,
    val totalKilometers: Long = 0
)

object TrainCatalog {
    val SPEC_810 = TrainSpecification(
        id = "spec_810",
        modelName = "Řada 810",
        nickname = "Orchestrion / Šukafon",
        category = TrainCategory.MOTOR_CAR,
        traction = TractionType.DIESEL,
        seats = 48,
        baseReliability = 70,
        isLowFloor = false,
        purchaseCost = 450_000L,
        minResaleValue = 200_000L,
        fuelPer100Km = 42.0,
        maintenancePerKm = 18.0,
        description = "Legendární dvounápravový motorový vůz českých lokálek. Nenáročný, ale starší s nižší spolehlivostí a bez nízkopodlažnosti."
    )

    val SPEC_814 = TrainSpecification(
        id = "spec_814",
        modelName = "Řada 814/914",
        nickname = "Regionova",
        category = TrainCategory.MOTOR_UNIT,
        traction = TractionType.DIESEL,
        seats = 84,
        baseReliability = 78,
        isLowFloor = true,
        purchaseCost = 980_000L,
        minResaleValue = 450_000L,
        fuelPer100Km = 58.0,
        maintenancePerKm = 24.0,
        description = "Modernizovaná částečně nízkopodlažní jednotka. Vhodná pro krajské tratě s požadavkem na bezbariérovost."
    )

    val SPEC_844 = TrainSpecification(
        id = "spec_844",
        modelName = "Řada 844",
        nickname = "RegioShark",
        category = TrainCategory.MOTOR_UNIT,
        traction = TractionType.DIESEL,
        seats = 120,
        baseReliability = 90,
        isLowFloor = true,
        purchaseCost = 2_800_000L,
        minResaleValue = 1_500_000L,
        fuelPer100Km = 78.0,
        maintenancePerKm = 32.0,
        description = "Moderní a pohodlná motorová jednotka s vysokým zrychlením, klimatizací a spolehlivým provozem."
    )

    val SPEC_650 = TrainSpecification(
        id = "spec_650",
        modelName = "Řada 650",
        nickname = "RegioPanter",
        category = TrainCategory.ELECTRIC_UNIT,
        traction = TractionType.ELECTRIC,
        seats = 140,
        baseReliability = 93,
        isLowFloor = true,
        purchaseCost = 3_400_000L,
        minResaleValue = 1_900_000L,
        fuelPer100Km = 260.0, // kWh
        maintenancePerKm = 28.0,
        description = "Tichá a úsporná elektrická jednotka pro elektrizované tratě. Velmi oblíbená u cestujících."
    )

    val SPEC_471 = TrainSpecification(
        id = "spec_471",
        modelName = "Řada 471",
        nickname = "CityElefant",
        category = TrainCategory.ELECTRIC_UNIT,
        traction = TractionType.ELECTRIC,
        seats = 310,
        baseReliability = 88,
        isLowFloor = true,
        purchaseCost = 5_200_000L,
        minResaleValue = 2_800_000L,
        fuelPer100Km = 480.0, // kWh
        maintenancePerKm = 45.0,
        description = "Patrová elektrická souprava s obří kapacitou pro vytížené příměstské linky velkých aglomerací."
    )

    val SPEC_749 = TrainSpecification(
        id = "spec_749",
        modelName = "Řada 749 + Bdmtee",
        nickname = "Bardotka s vozy",
        category = TrainCategory.LOCO_TRAIN,
        traction = TractionType.DIESEL,
        seats = 160,
        baseReliability = 76,
        isLowFloor = false,
        purchaseCost = 1_850_000L,
        minResaleValue = 900_000L,
        fuelPer100Km = 125.0,
        maintenancePerKm = 38.0,
        description = "Klasická motorová lokomotiva s nezaměnitelným zvukem a dvěma osobními vozy. Vhodná na víkendové špičky."
    )

    val SPEC_383 = TrainSpecification(
        id = "spec_383",
        modelName = "Vectron + 3x Bmz",
        nickname = "InterCity Express",
        category = TrainCategory.LOCO_TRAIN,
        traction = TractionType.ELECTRIC,
        seats = 210,
        baseReliability = 96,
        isLowFloor = false,
        purchaseCost = 6_800_000L,
        minResaleValue = 4_000_000L,
        fuelPer100Km = 340.0, // kWh
        maintenancePerKm = 40.0,
        description = "Špičková interoperabilní elektrická lokomotiva s dálkovými klimatizovanými vozy pro mezikrajské expresy."
    )

    val allSpecs = listOf(
        SPEC_810,
        SPEC_814,
        SPEC_844,
        SPEC_650,
        SPEC_471,
        SPEC_749,
        SPEC_383
    )

    fun getById(id: String): TrainSpecification =
        allSpecs.find { it.id == id } ?: SPEC_810
}
