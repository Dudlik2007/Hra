package com.example.dopravce.model

enum class TractionType(val displayName: String) {
    DIESEL("Motorová (Nafta)"),
    ELECTRIC("Elektrická (Trakce)"),
    NONE("Bez vlastního pohonu")
}

enum class VehicleKind(val displayName: String) {
    UNIT("Jednotka / Motorový vůz"),
    LOCOMOTIVE("Samostatná lokomotiva"),
    PASSENGER_CAR("Osobní / Přípojný vůz")
}

data class TrainSpecification(
    val id: String,
    val modelName: String,
    val nickname: String,
    val kind: VehicleKind,
    val traction: TractionType,
    val seats: Int,
    val baseReliability: Int, // in % (e.g. 70 for 810)
    val isLowFloor: Boolean,
    val purchaseCost: Long, // in CZK
    val minResaleValue: Long, // in CZK
    val fuelPer100Km: Double, // liters diesel or kWh
    val maintenancePerKm: Double, // CZK per km
    val description: String,
    val hasEtcsDefault: Boolean = false,
    val canRetrofitEtcs: Boolean = true,
    /** Hmotnost samotného vozidla / celé jednotky v tunách. */
    val weightTons: Double = 0.0
) {
    val category: VehicleKind get() = kind
    val canLeadTrain: Boolean get() = kind == VehicleKind.UNIT || kind == VehicleKind.LOCOMOTIVE
    val isPassengerCar: Boolean get() = kind == VehicleKind.PASSENGER_CAR

    /**
     * Determines power supply system based on Czech railway numbering rules:
     * - Diesel: Diesel
     * - Passenger car: Bez pohonu
     * - Electric:
     *   - Starts with 1: 3 kV DC (Stejnosměrná)
     *   - Starts with 2: 25 kV AC (Střídavá)
     *   - Starts with 3: 3 kV DC / 25 kV AC (Vícesystémová)
     *   - Exception: Vectron 193 is vícesystémový (3 kV DC / 25 kV AC)
     *   - Electric units: 4xx is 3 kV DC (Stejnosměrná), 5xx is 25 kV AC (Střídavá), 6xx is 3 kV DC / 25 kV AC (Vícesystémová)
     */
    val powerSystemDisplay: String
        get() {
            if (kind == VehicleKind.PASSENGER_CAR) return "Bez pohonu"
            if (traction == TractionType.DIESEL) return "Diesel"

            // Check Vectron exception (řada 193 / 383 Vectron)
            if (modelName.contains("193") || nickname.contains("Vectron", ignoreCase = true) || modelName.contains("Vectron", ignoreCase = true)) {
                return "3 kV DC / 25 kV AC (Vícesystémová)"
            }

            // Extract 3-digit number from modelName (e.g. "Lokomotiva 163" -> "163", "Řada 471" -> "471")
            val numberMatch = Regex("""\b(\d{3})\b""").find(modelName)?.groupValues?.get(1)
                ?: Regex("""\b(\d{3})\b""").find(nickname)?.groupValues?.get(1)

            val firstDigit = numberMatch?.firstOrNull()
            return when (firstDigit) {
                '1', '4' -> "3 kV DC (Stejnosměrná)"
                '2', '5' -> "25 kV AC (Střídavá)"
                '3', '6' -> "3 kV DC / 25 kV AC (Vícesystémová)"
                else -> {
                    if (modelName.contains("163") || modelName.contains("150") || modelName.contains("151") || modelName.contains("111") || modelName.contains("141") || modelName.contains("471")) {
                        "3 kV DC (Stejnosměrná)"
                    } else if (modelName.contains("242") || modelName.contains("230") || modelName.contains("240") || modelName.contains("560")) {
                        "25 kV AC (Střídavá)"
                    } else {
                        "3 kV DC / 25 kV AC (Vícesystémová)"
                    }
                }
            }
        }
}

data class OwnedTrainUnit(
    val id: String,
    val specId: String,
    val customName: String,
    val conditionPercent: Int = 100,
    val assignedRouteId: String? = null,
    val totalKilometers: Long = 0,
    val attachedCarIds: List<String> = emptyList(), // For locomotives or motor cars with attached cars
    val hasEtcs: Boolean = false,
    val hasWifi: Boolean = false
) {
    fun getCompositionSeats(allUnits: List<OwnedTrainUnit>): Int {
        val leadSpec = TrainCatalog.getById(specId)
        val carSeats = attachedCarIds.sumOf { carId ->
            val car = allUnits.find { it.id == carId }
            if (car != null) TrainCatalog.getById(car.specId).seats else 0
        }
        return leadSpec.seats + carSeats
    }

    fun getTotalVehicleCount(): Int = 1 + attachedCarIds.size

    fun isLowFloorComposition(allUnits: List<OwnedTrainUnit>): Boolean {
        val leadSpec = TrainCatalog.getById(specId)
        if (leadSpec.isLowFloor) return true
        return attachedCarIds.any { carId ->
            val car = allUnits.find { it.id == carId }
            car != null && TrainCatalog.getById(car.specId).isLowFloor
        }
    }

    fun calculateRepairCost(spec: TrainSpecification): Long {
        val clampedCondition = conditionPercent.coerceIn(0, 100)
        if (clampedCondition >= 100) return 0L
        val perPercent = (spec.purchaseCost / 250.0).toLong().coerceAtLeast(1_000L)
        return ((100 - clampedCondition) * perPercent).coerceAtLeast(5_000L)
    }
}

data class UsedTrainListing(
    val id: String,
    val specId: String,
    val customName: String,
    val conditionPercent: Int, // 50..75%
    val purchasePrice: Long,
    val mileageKm: Long,
    val hasEtcs: Boolean = false,
    val hasWifi: Boolean = false,
    val sellerNote: String = ""
)

object TrainCatalog {
    // --- UNITS & MOTOR CARS ---
    val SPEC_810 = TrainSpecification(
        id = "spec_810",
        modelName = "810",
        nickname = "Orchestrion / Šukafon",
        kind = VehicleKind.UNIT,
        traction = TractionType.DIESEL,
        seats = 55,
        weightTons = 24.0,
        baseReliability = 70,
        isLowFloor = false,
        purchaseCost = 350000L,
        minResaleValue = 180000L,
        fuelPer100Km = 36.0,
        maintenancePerKm = 25.0,
        description = "Legendární dvounápravový motorový vůz. Spolehlivý dříč českých lokálek.",
        hasEtcsDefault = false,
        canRetrofitEtcs = false
    )

    val SPEC_814 = TrainSpecification(
        id = "spec_814",
        modelName = "Řada 814/914",
        nickname = "Regionova",
        kind = VehicleKind.UNIT,
        traction = TractionType.DIESEL,
        seats = 84,
        baseReliability = 78,
        isLowFloor = true,
        purchaseCost = 850_000L,
        minResaleValue = 420_000L,
        fuelPer100Km = 48.0,
        maintenancePerKm = 20.0,
        description = "Dvouvozová částečně nízkopodlažní motorová jednotka s bezbariérovým oddílem a vakuovým WC.",
        weightTons = 44.0
    )

    val SPEC_844 = TrainSpecification(
        id = "spec_844",
        modelName = "844",
        nickname = "RegioShark",
        kind = VehicleKind.UNIT,
        traction = TractionType.DIESEL,
        seats = 120,
        weightTons = 96.0,
        baseReliability = 90,
        isLowFloor = true,
        purchaseCost = 2200000L,
        minResaleValue = 1200000L,
        fuelPer100Km = 68.0,
        maintenancePerKm = 30.0,
        description = "Moderní a tichá motorová jednotka s vysokým zrychlením a klimatizací pro krajské páteřní tratě.",
        hasEtcsDefault = false,
        canRetrofitEtcs = true
    )

    val SPEC_650 = TrainSpecification(
        id = "spec_650",
        modelName = "Řada 650",
        nickname = "RegioPanter",
        kind = VehicleKind.UNIT,
        traction = TractionType.ELECTRIC,
        seats = 140,
        baseReliability = 93,
        isLowFloor = true,
        purchaseCost = 2_800_000L,
        minResaleValue = 1_500_000L,
        fuelPer100Km = 210.0, // kWh
        maintenancePerKm = 22.0,
        description = "Dvousystémová nízkopodlažní elektrická jednotka. Špičkový standard pro elektrizované regionální tratě.",
        hasEtcsDefault = true,
        weightTons = 80.0
    )

    val SPEC_471 = TrainSpecification(
        id = "spec_471",
        modelName = "471",
        nickname = "CityElefant",
        kind = VehicleKind.UNIT,
        traction = TractionType.ELECTRIC,
        seats = 310,
        weightTons = 180.0,
        baseReliability = 88,
        isLowFloor = true,
        purchaseCost = 4200000L,
        minResaleValue = 2300000L,
        fuelPer100Km = 380.0,
        maintenancePerKm = 36.0,
        description = "Dvoupodlažní elektrická jednotka s obrovskou přepravní kapacitou pro husté příměstské linky.",
        hasEtcsDefault = false,
        canRetrofitEtcs = true
    )

    // --- STANDALONE LOCOMOTIVES ---
    val SPEC_749 = TrainSpecification(
        id = "spec_749",
        modelName = "749",
        nickname = "Bardotka",
        kind = VehicleKind.LOCOMOTIVE,
        traction = TractionType.DIESEL,
        seats = 0,
        weightTons = 75.0,
        baseReliability = 76,
        isLowFloor = false,
        purchaseCost = 900000L,
        minResaleValue = 450000L,
        fuelPer100Km = 95.0,
        maintenancePerKm = 28.0,
        description = "Klasická motorová lokomotiva ČKD s bublavým šestiválcem.",
        hasEtcsDefault = false,
        canRetrofitEtcs = false
    )

    val SPEC_754 = TrainSpecification(
        id = "spec_754",
        modelName = "754",
        nickname = "Brejlovec",
        kind = VehicleKind.LOCOMOTIVE,
        traction = TractionType.DIESEL,
        seats = 0,
        weightTons = 75.0,
        baseReliability = 84,
        isLowFloor = false,
        purchaseCost = 1350000L,
        minResaleValue = 700000L,
        fuelPer100Km = 85.0,
        maintenancePerKm = 22.0,
        description = "Osvědčená motorová lokomotiva s elektrickým vytápěním vlaku. ",
        hasEtcsDefault = false,
        canRetrofitEtcs = true
    )

    val SPEC_163 = TrainSpecification(
        id = "spec_163",
        modelName = "163",
        nickname = "Peršing",
        kind = VehicleKind.LOCOMOTIVE,
        traction = TractionType.ELECTRIC,
        seats = 0,
        weightTons = 84.0,
        baseReliability = 91,
        isLowFloor = false,
        purchaseCost = 1800000L,
        minResaleValue = 950000L,
        fuelPer100Km = 240.0,
        maintenancePerKm = 24.0,
        description = "Klasická stejnosměrná elektrická lokomotiva Škoda. Spolehlivá, rychlá a nenáročná na údržbu.",
        hasEtcsDefault = false,
        canRetrofitEtcs = true
    )

    val SPEC_383 = TrainSpecification(
        id = "spec_383",
        modelName = "Lokomotiva 383",
        nickname = "Vectron",
        kind = VehicleKind.LOCOMOTIVE,
        traction = TractionType.ELECTRIC,
        seats = 0,
        weightTons = 87.0,
        baseReliability = 97,
        isLowFloor = false,
        purchaseCost = 3800000L,
        minResaleValue = 2200000L,
        fuelPer100Km = 280.0,
        maintenancePerKm = 30.0,
        description = "Moderní vícesystémová lokomotiva s výkonem 6 400 kW. Dokáže tahat těžké expresy rychlostí až 200 km/h.",
        hasEtcsDefault = true,
        canRetrofitEtcs = true
    )

    // --- PASSENGER & TRAILER CARS ---
    val SPEC_BTAX = TrainSpecification(
        id = "spec_btax",
        modelName = "Přípojný vůz Btax",
        nickname = "Přívěs k 810",
        kind = VehicleKind.PASSENGER_CAR,
        traction = TractionType.NONE,
        seats = 56,
        weightTons = 20.0,
        baseReliability = 92,
        isLowFloor = false,
        purchaseCost = 240000L,
        minResaleValue = 120000L,
        fuelPer100Km = 8.0,
        maintenancePerKm = 6.0,
        description = "Lehký přípojný osobní vůz k motorovému vozu řady 810. Okamžitě navýší kapacitu spoje o 56 míst k sezení.",
        hasEtcsDefault = false,
        canRetrofitEtcs = false
    )

    val SPEC_BDMTEE = TrainSpecification(
        id = "spec_bdmtee",
        modelName = "Osobní vůz Bdmtee",
        nickname = "Velkoprostorový vůz",
        kind = VehicleKind.PASSENGER_CAR,
        traction = TractionType.NONE,
        seats = 82,
        weightTons = 40.0,
        baseReliability = 88,
        isLowFloor = false,
        purchaseCost = 390000L,
        minResaleValue = 200000L,
        fuelPer100Km = 14.0,
        maintenancePerKm = 9.0,
        description = "Čtyřnápravový prostorný osobní vůz vhodný za lokomotivy 749, 754 i 163 pro vysokou kapacitu.",
        hasEtcsDefault = false,
        canRetrofitEtcs = false
    )

    val SPEC_BMZ = TrainSpecification(
        id = "spec_bmz",
        modelName = "Dálkový vůz Bmz",
        nickname = "Klimatizovaný expresní vůz",
        kind = VehicleKind.PASSENGER_CAR,
        traction = TractionType.NONE,
        seats = 66,
        weightTons = 40.0,
        baseReliability = 95,
        isLowFloor = false,
        purchaseCost = 650000L,
        minResaleValue = 350000L,
        fuelPer100Km = 18.0,
        maintenancePerKm = 12.0,
        description = "Klimatizovaný oddílový vůz pro dálkové expresy se zásuvkami a tichým chodem až do 200 km/h.",
        hasEtcsDefault = false,
        canRetrofitEtcs = false
    )

    val SPEC_814_2 = TrainSpecification(
        id = "spec_814_2",
        modelName = "814 - 914",
        nickname = "Regionova",
        kind = VehicleKind.UNIT,
        traction = TractionType.DIESEL,
        seats = 84,
        weightTons = 47.0,
        baseReliability = 78,
        isLowFloor = true,
        purchaseCost = 850000L,
        minResaleValue = 420000L,
        fuelPer100Km = 50.0,
        maintenancePerKm = 30.0,
        description = "Dvouvozová částečně nízkopodlažní motorová jednotka s bezbariérovým oddílem a vakuovým WC.",
        hasEtcsDefault = false,
        canRetrofitEtcs = false
    )

    val SPEC_640P = TrainSpecification(
        id = "spec_640p",
        modelName = "640.2 - pid",
        nickname = "RegioPanter",
        kind = VehicleKind.UNIT,
        traction = TractionType.ELECTRIC,
        seats = 225,
        weightTons = 170.0,
        baseReliability = 93,
        isLowFloor = true,
        purchaseCost = 2800000L,
        minResaleValue = 1500000L,
        fuelPer100Km = 380.0,
        maintenancePerKm = 22.0,
        description = "Dvousystémová nízkopodlažní elektrická jednotka. Špičkový standard pro elektrizované regionální tratě. 3 vozy",
        hasEtcsDefault = true,
        canRetrofitEtcs = true
    )

    val SPEC_BDMTEEO294 = TrainSpecification(
        id = "spec_Bdmteeo294",
        modelName = "Bdmteeo294",
        nickname = "Bdmteeo",
        kind = VehicleKind.PASSENGER_CAR,
        traction = TractionType.NONE,
        seats = 126,
        weightTons = 56.0,
        baseReliability = 80,
        isLowFloor = true,
        purchaseCost = 450000L,
        minResaleValue = 200000L,
        fuelPer100Km = 10.0,
        maintenancePerKm = 8.0,
        description = "patro",
        hasEtcsDefault = false,
        canRetrofitEtcs = false
    )

    val allSpecs = listOf(
        SPEC_810,
        SPEC_814_2,
        SPEC_844,
        SPEC_640P,
        SPEC_471,
        SPEC_749,
        SPEC_754,
        SPEC_163,
        SPEC_383,
        SPEC_BTAX,
        SPEC_BDMTEE,
        SPEC_BMZ,
        SPEC_BDMTEEO294
    )

    fun getById(id: String): TrainSpecification =
        allSpecs.find { it.id == id } ?: SPEC_810

    fun generateUsedMarketListings(seed: Int): List<UsedTrainListing> {
        val random = java.util.Random((seed * 7919 + 42).toLong())
        return listOf(
            UsedTrainListing(
                id = "used_${seed}_1",
                specId = SPEC_810.id,
                customName = "810 ${random.nextInt(100, 700)}-${random.nextInt(1, 9)} (Bazar)",
                conditionPercent = random.nextInt(54, 72),
                purchasePrice = (SPEC_810.purchaseCost * (random.nextInt(48, 60) / 100.0)).toLong(),
                mileageKm = random.nextInt(320_000, 780_000).toLong(),
                sellerNote = "Pojízdný motorový vůz z lokálky, spolehlivý motor LIAZ ML634, interiér původní."
            ),
            UsedTrainListing(
                id = "used_${seed}_2",
                specId = SPEC_810.id,
                customName = "810 ${random.nextInt(100, 700)}-${random.nextInt(1, 9)} (Depo výprodej)",
                conditionPercent = random.nextInt(65, 80),
                purchasePrice = (SPEC_810.purchaseCost * (random.nextInt(58, 68) / 100.0)).toLong(),
                mileageKm = random.nextInt(220_000, 490_000).toLong(),
                sellerNote = "Po lehké dílenské údržbě, zachovalé čalounění, vhodné k okamžitému nasazení."
            ),
            UsedTrainListing(
                id = "used_${seed}_3",
                specId = SPEC_BTAX.id,
                customName = "010 / Btax (Přívěs)",
                conditionPercent = random.nextInt(50, 72),
                purchasePrice = (SPEC_BTAX.purchaseCost * (random.nextInt(48, 58) / 100.0)).toLong(),
                mileageKm = random.nextInt(380_000, 850_000).toLong(),
                sellerNote = "Přípojný vůz pro posílení kapacity motoráku 810 na frekventovaných spojích."
            ),
            UsedTrainListing(
                id = "used_${seed}_4",
                specId = SPEC_814.id,
                customName = "814/914 Regionova (Z krajského depa)",
                conditionPercent = random.nextInt(58, 75),
                purchasePrice = (SPEC_814.purchaseCost * (random.nextInt(52, 64) / 100.0)).toLong(),
                mileageKm = random.nextInt(450_000, 880_000).toLong(),
                hasWifi = random.nextBoolean(),
                sellerNote = "Dvouvozová jednotka s nízkopodlažním oddílem a vakuovým WC, po revizi podvozků."
            ),
            UsedTrainListing(
                id = "used_${seed}_5",
                specId = SPEC_749.id,
                customName = "749 ${random.nextInt(100, 260)}-${random.nextInt(1, 9)} (Bardotka)",
                conditionPercent = random.nextInt(52, 70),
                purchasePrice = (SPEC_749.purchaseCost * (random.nextInt(45, 58) / 100.0)).toLong(),
                mileageKm = random.nextInt(750_000, 1_400_000).toLong(),
                sellerNote = "Legendární šestiválec ČKD s nezaměnitelným zvukem. Vhodná pro nostalgii i nákladní zálohu."
            ),
            UsedTrainListing(
                id = "used_${seed}_6",
                specId = SPEC_754.id,
                customName = "754 ${random.nextInt(10, 80)}-${random.nextInt(1, 9)} (Brejlovec)",
                conditionPercent = random.nextInt(60, 76),
                purchasePrice = (SPEC_754.purchaseCost * (random.nextInt(55, 68) / 100.0)).toLong(),
                mileageKm = random.nextInt(600_000, 1_200_000).toLong(),
                sellerNote = "Silná dieselhydraulická lokomotiva po střední opravě motoru K 12 V 230 DR."
            ),
            UsedTrainListing(
                id = "used_${seed}_7",
                specId = SPEC_BDMTEE.id,
                customName = "Bdmtee (Honecker)",
                conditionPercent = random.nextInt(55, 75),
                purchasePrice = (SPEC_BDMTEE.purchaseCost * (random.nextInt(48, 62) / 100.0)).toLong(),
                mileageKm = random.nextInt(500_000, 1_100_000).toLong(),
                sellerNote = "Vysokokapacitní příměstský vůz (84 míst), dvousložkové vytápění, robustní stavba."
            ),
            UsedTrainListing(
                id = "used_${seed}_8",
                specId = SPEC_163.id,
                customName = "163 ${random.nextInt(10, 110)}-${random.nextInt(1, 9)} (Peršing)",
                conditionPercent = random.nextInt(62, 78),
                purchasePrice = (SPEC_163.purchaseCost * (random.nextInt(56, 68) / 100.0)).toLong(),
                mileageKm = random.nextInt(700_000, 1_500_000).toLong(),
                hasEtcs = random.nextInt(100) < 35,
                sellerNote = "Spolehlivá stejnosměrná lokomotiva 3 kV s pulsní tyristorovou regulací výkonu."
            ),
            UsedTrainListing(
                id = "used_${seed}_9",
                specId = SPEC_BMZ.id,
                customName = "Bmz 21-91 (Eurofima dálkový)",
                conditionPercent = random.nextInt(68, 85),
                purchasePrice = (SPEC_BMZ.purchaseCost * (random.nextInt(62, 74) / 100.0)).toLong(),
                mileageKm = random.nextInt(400_000, 900_000).toLong(),
                sellerNote = "Klimatizovaný oddílový vůz RIC na 200 km/h, zásuvky 230V, velmi zachovalý interiér."
            ),
            UsedTrainListing(
                id = "used_${seed}_10",
                specId = SPEC_844.id,
                customName = "844 RegioShark (Pesa Link)",
                conditionPercent = random.nextInt(68, 82),
                purchasePrice = (SPEC_844.purchaseCost * (random.nextInt(62, 72) / 100.0)).toLong(),
                mileageKm = random.nextInt(350_000, 700_000).toLong(),
                hasEtcs = true,
                hasWifi = true,
                sellerNote = "Moderní dvoudílná jednotka s motory MTU, kompletní klimatizace, vakuové WC, ETCS L2."
            )
        )
    }
}
