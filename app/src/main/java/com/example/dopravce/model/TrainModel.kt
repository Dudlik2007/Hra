package com.example.dopravce.model

import kotlin.random.Random

enum class TractionType(val displayName: String) {
    DIESEL("Motorová (Diesel)"),
    ELECTRIC("Elektrická"),
    NONE("Bez pohonu (vůz)")
}

enum class VehicleKind(val displayName: String) {
    UNIT("Jednotka / Motorový vůz"),
    LOCOMOTIVE("Lokomotiva"),
    PASSENGER_CAR("Osobní / Přípojný vůz")
}

data class TrainSpecification(
    val id: String,
    val modelName: String,
    val nickname: String,
    val kind: VehicleKind,
    val traction: TractionType,
    val seats: Int,
    val baseReliability: Int,
    val isLowFloor: Boolean,
    val purchaseCost: Long,
    val minResaleValue: Long,
    val fuelPer100Km: Double,
    val maintenancePerKm: Double,
    val description: String,
    val hasEtcsDefault: Boolean = false,
    val canRetrofitEtcs: Boolean = false,
    val weightTons: Double = 0.0,
    val powerSystemLabel: String = ""
) {
    val canLeadTrain: Boolean
        get() = kind == VehicleKind.UNIT || kind == VehicleKind.LOCOMOTIVE

    val isPassengerCar: Boolean
        get() = kind == VehicleKind.PASSENGER_CAR

    val powerSystemDisplay: String
        get() = powerSystemLabel.ifBlank {
            when (traction) {
                TractionType.DIESEL -> "Motorová (Nafta)"
                TractionType.ELECTRIC -> "Elektrická"
                TractionType.NONE -> "Bez pohonu"
            }
        }
}

data class OwnedTrainUnit(
    val id: String,
    val specId: String,
    val customName: String,
    val conditionPercent: Int = 100,
    val assignedRouteId: String? = null,
    val totalKilometers: Long = 0L,
    val attachedCarIds: List<String> = emptyList(),
    val hasEtcs: Boolean = false,
    val hasWifi: Boolean = false
) {
    fun getTotalVehicleCount(): Int = 1 + attachedCarIds.size

    fun getCompositionSeats(allTrains: List<OwnedTrainUnit>): Int {
        val leadSeats = TrainCatalog.getById(specId).seats
        val attachedSeats = attachedCarIds.sumOf { carId ->
            val car = allTrains.find { it.id == carId }
            if (car != null) TrainCatalog.getById(car.specId).seats else 0
        }
        return leadSeats + attachedSeats
    }

    fun isLowFloorComposition(allTrains: List<OwnedTrainUnit>): Boolean {
        if (TrainCatalog.getById(specId).isLowFloor) return true
        return attachedCarIds.any { carId ->
            val car = allTrains.find { it.id == carId }
            car != null && TrainCatalog.getById(car.specId).isLowFloor
        }
    }

    fun calculateRepairCost(spec: TrainSpecification): Long {
        val clampedCondition = conditionPercent.coerceIn(0, 100)
        val missingPercent = 100 - clampedCondition
        if (missingPercent <= 0) return 0L
        val perPercent = (spec.purchaseCost / 250.0).toLong().coerceAtLeast(1_000L)
        return (missingPercent * perPercent).coerceAtLeast(5_000L)
    }
}

data class UsedTrainListing(
    val id: String,
    val specId: String,
    val customName: String,
    val conditionPercent: Int,
    val purchasePrice: Long,
    val mileageKm: Long,
    val hasEtcs: Boolean = false,
    val hasWifi: Boolean = false,
    val sellerNote: String = ""
)

object TrainCatalog {

    // --- MOTOROVÉ JEDNOTKY A MOTOROVÉ VOZY ---

    val SPEC_810 = TrainSpecification(
        id = "spec_810", modelName = "810", nickname = "Orchestrion / Šukafon",
        kind = VehicleKind.UNIT, traction = TractionType.DIESEL, seats = 55,
        baseReliability = 70, isLowFloor = false, purchaseCost = 350000L,
        minResaleValue = 175000L, fuelPer100Km = 36.0, maintenancePerKm = 25.0,
        description = "Klasický dvounápravový motorový vůz pro vedlejší a lokální tratě.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 24.0
    )

    val SPEC_814_2 = TrainSpecification(
        id = "spec_814_2", modelName = "814 - 914", nickname = "Regionova",
        kind = VehicleKind.UNIT, traction = TractionType.DIESEL, seats = 84,
        baseReliability = 78, isLowFloor = true, purchaseCost = 850000L,
        minResaleValue = 425000L, fuelPer100Km = 50.0, maintenancePerKm = 30.0,
        description = "Částečně nízkopodlažní motorová jednotka vzniklá modernizací vozů 810 a 010.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 47.0
    )

    val SPEC_844 = TrainSpecification(
        id = "spec_844", modelName = "844", nickname = "RegioShark",
        kind = VehicleKind.UNIT, traction = TractionType.DIESEL, seats = 120,
        baseReliability = 90, isLowFloor = true, purchaseCost = 2200000L,
        minResaleValue = 1100000L, fuelPer100Km = 68.0, maintenancePerKm = 30.0,
        description = "Moderní dvoučlánková nízkopodlažní motorová jednotka PESA Link.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 96.0
    )

    // --- ELEKTRICKÉ JEDNOTKY ---

    val SPEC_640P = TrainSpecification(
        id = "spec_640p", modelName = "640.2 - pid", nickname = "RegioPanter",
        kind = VehicleKind.UNIT, traction = TractionType.ELECTRIC, seats = 225,
        baseReliability = 93, isLowFloor = true, purchaseCost = 2800000L,
        minResaleValue = 1400000L, fuelPer100Km = 380.0, maintenancePerKm = 22.0,
        description = "Moderní dvousystémová nízkopodlažní elektrická jednotka s ETCS v základu.",
        hasEtcsDefault = true, canRetrofitEtcs = true, weightTons = 170.0,
        powerSystemLabel = "3 kV DC / 25 kV AC"
    )

    val SPEC_471 = TrainSpecification(
        id = "spec_471", modelName = "471", nickname = "CityElefant",
        kind = VehicleKind.UNIT, traction = TractionType.ELECTRIC, seats = 310,
        baseReliability = 88, isLowFloor = true, purchaseCost = 4200000L,
        minResaleValue = 2100000L, fuelPer100Km = 380.0, maintenancePerKm = 36.0,
        description = "Patrová vysokokapacitní elektrická jednotka pro frekventované příměstské linky.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 180.0,
        powerSystemLabel = "3 kV DC"
    )

    // --- SAMOSTATNÉ LOKOMOTIVY ---

    val SPEC_749 = TrainSpecification(
        id = "spec_749", modelName = "749", nickname = "Bardotka",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.DIESEL, seats = 0,
        baseReliability = 76, isLowFloor = false, purchaseCost = 900000L,
        minResaleValue = 450000L, fuelPer100Km = 95.0, maintenancePerKm = 28.0,
        description = "Klasická motorová lokomotiva s charakteristickým zvukem motoru pro těžší soupravy.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 75.0
    )

    val SPEC_754 = TrainSpecification(
        id = "spec_754", modelName = "754", nickname = "Brejlovec",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.DIESEL, seats = 0,
        baseReliability = 84, isLowFloor = false, purchaseCost = 1350000L,
        minResaleValue = 675000L, fuelPer100Km = 85.0, maintenancePerKm = 22.0,
        description = "Spolehlivá dieselová rychlíková lokomotiva pro neelektrifikované hlavní tratě.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 75.0
    )

    val SPEC_163 = TrainSpecification(
        id = "spec_163", modelName = "163", nickname = "Peršing",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.ELECTRIC, seats = 0,
        baseReliability = 91, isLowFloor = false, purchaseCost = 1800000L,
        minResaleValue = 900000L, fuelPer100Km = 240.0, maintenancePerKm = 24.0,
        description = "Osvědčená stejnosměrná elektrická lokomotiva Škoda.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 84.0,
        powerSystemLabel = "3 kV DC"
    )

    val SPEC_362 = TrainSpecification(
        id = "spec_362", modelName = "362", nickname = "ESO",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.ELECTRIC, seats = 0,
        baseReliability = 80, isLowFloor = false, purchaseCost = 2500000L,
        minResaleValue = 1250000L, fuelPer100Km = 270.0, maintenancePerKm = 30.0,
        description = "Dvousystémová rychlíková elektrická lokomotiva pro hlavní vnitrostátní tratě.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 87.0,
        powerSystemLabel = "3 kV DC / 25 kV AC"
    )

    val SPEC_383 = TrainSpecification(
        id = "spec_383", modelName = "Lokomotiva 383", nickname = "Vectron",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.ELECTRIC, seats = 0,
        baseReliability = 97, isLowFloor = false, purchaseCost = 3800000L,
        minResaleValue = 2200000L, fuelPer100Km = 280.0, maintenancePerKm = 30.0,
        description = "Moderní vícesystémová lokomotiva Siemens Vectron se systémem ETCS v základu.",
        hasEtcsDefault = true, canRetrofitEtcs = true, weightTons = 87.0,
        powerSystemLabel = "3 kV DC / 25 kV AC"
    )

    val SPEC_191 = TrainSpecification(
        id = "spec_191", modelName = "191", nickname = "Vectron DC",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.ELECTRIC, seats = 0,
        baseReliability = 94, isLowFloor = false, purchaseCost = 3900000L,
        minResaleValue = 2200000L, fuelPer100Km = 280.0, maintenancePerKm = 31.0,
        description = "Stejnosměrná varianta platformy Vectron. Konkrétní výbava závisí na provozovateli.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 90.0
    )

    val SPEC_193 = TrainSpecification(
        id = "spec_193", modelName = "193", nickname = "Vectron MS",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.ELECTRIC, seats = 0,
        baseReliability = 97, isLowFloor = false, purchaseCost = 4100000L,
        minResaleValue = 2350000L, fuelPer100Km = 300.0, maintenancePerKm = 32.0,
        description = "Vícesystémová lokomotiva Vectron MS pro mezinárodní provoz. Řada 193 označuje konkrétní národní registraci/provedení.",
        hasEtcsDefault = true, canRetrofitEtcs = true, weightTons = 90.0
    )

    val SPEC_192 = TrainSpecification(
        id = "spec_192", modelName = "192", nickname = "Smartron",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.ELECTRIC, seats = 0,
        baseReliability = 93, isLowFloor = false, purchaseCost = 3500000L,
        minResaleValue = 1950000L, fuelPer100Km = 270.0, maintenancePerKm = 29.0,
        description = "Zjednodušená předkonfigurovaná elektrická lokomotiva odvozená od platformy Vectron. Herní parametry jsou orientační.",
        hasEtcsDefault = true, canRetrofitEtcs = true, weightTons = 90.0
    )

    // --- OSOBNÍ A PŘÍPOJNÉ VOZY ---

    val SPEC_BTAX = TrainSpecification(
        id = "spec_btax", modelName = "Přípojný vůz Btax", nickname = "Přívěs k 810",
        kind = VehicleKind.PASSENGER_CAR, traction = TractionType.NONE, seats = 56,
        baseReliability = 92, isLowFloor = false, purchaseCost = 240000L,
        minResaleValue = 120000L, fuelPer100Km = 0.0, maintenancePerKm = 6.0,
        description = "Lehký přípojný osobní vůz k motorovému vozu řady 810.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 20.0
    )

    val SPEC_BDMTEE = TrainSpecification(
        id = "spec_bdmtee", modelName = "Osobní vůz Bdmtee", nickname = "Velkoprostorový vůz",
        kind = VehicleKind.PASSENGER_CAR, traction = TractionType.NONE, seats = 82,
        baseReliability = 88, isLowFloor = false, purchaseCost = 390000L,
        minResaleValue = 200000L, fuelPer100Km = 0.0, maintenancePerKm = 9.0,
        description = "Čtyřnápravový prostorný osobní vůz vhodný za lokomotivy.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 40.0
    )

    val SPEC_BMZ = TrainSpecification(
        id = "spec_bmz", modelName = "Bmz232", nickname = "Bmz232",
        kind = VehicleKind.PASSENGER_CAR, traction = TractionType.NONE, seats = 66,
        baseReliability = 95, isLowFloor = false, purchaseCost = 650000L,
        minResaleValue = 350000L, fuelPer100Km = 0.0, maintenancePerKm = 12.0,
        description = "Klimatizovaný oddílový vůz pro dálkové expresy.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 53.0
    )

    val SPEC_BDMTEEO294 = TrainSpecification(
        id = "spec_bdmteeo294", modelName = "Bdmteeo294", nickname = "Patrový vůz",
        kind = VehicleKind.PASSENGER_CAR, traction = TractionType.NONE, seats = 126,
        baseReliability = 80, isLowFloor = true, purchaseCost = 450000L,
        minResaleValue = 200000L, fuelPer100Km = 0.0, maintenancePerKm = 8.0,
        description = "Patrový osobní vůz s vysokou kapacitou.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 56.0
    )

    val SPEC_ABMZ346 = TrainSpecification(
        id = "spec_abmz346", modelName = "ABmz346", nickname = "ABmz346",
        kind = VehicleKind.PASSENGER_CAR, traction = TractionType.NONE, seats = 60,
        baseReliability = 70, isLowFloor = false, purchaseCost = 400000L,
        minResaleValue = 200000L, fuelPer100Km = 0.0, maintenancePerKm = 10.0,
        description = "Oddílový osobní vůz první a druhé třídy.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 53.0
    )

    // --- DOPLNĚNÉ MOTOROVÉ JEDNOTKY ---
    // Technické hodnoty a ekonomika jsou herní odhady; konfigurace se liší podle provozovatele.

    val SPEC_842 = TrainSpecification(
        id = "spec_842", modelName = "842", nickname = "Kvatro",
        kind = VehicleKind.UNIT, traction = TractionType.DIESEL, seats = 66,
        baseReliability = 82, isLowFloor = false, purchaseCost = 1050000L,
        minResaleValue = 520000L, fuelPer100Km = 55.0, maintenancePerKm = 23.0,
        description = "Dvoudílně nepřipojený motorový vůz řady 842 s hydrodynamickým přenosem výkonu. Herní parametry jsou orientační.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 41.0
    )

    val SPEC_854 = TrainSpecification(
        id = "spec_854", modelName = "854", nickname = "Hydra",
        kind = VehicleKind.UNIT, traction = TractionType.DIESEL, seats = 56,
        baseReliability = 84, isLowFloor = false, purchaseCost = 1250000L,
        minResaleValue = 650000L, fuelPer100Km = 62.0, maintenancePerKm = 25.0,
        description = "Modernizovaný motorový vůz pro regionální a rychlíkovou dopravu, často provozovaný s přípojnými vozy. Herní parametry jsou orientační.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 50.0
    )

    val SPEC_847 = TrainSpecification(
        id = "spec_847", modelName = "847", nickname = "RegioFox",
        kind = VehicleKind.UNIT, traction = TractionType.DIESEL, seats = 115,
        baseReliability = 94, isLowFloor = true, purchaseCost = 3900000L,
        minResaleValue = 2200000L, fuelPer100Km = 72.0, maintenancePerKm = 34.0,
        description = "Moderní nízkopodlažní motorová jednotka PESA RegioFox pro regionální dopravu. Uvedené ekonomické parametry jsou herní odhady.",
        hasEtcsDefault = true, canRetrofitEtcs = true, weightTons = 83.0
    )

    val SPEC_840 = TrainSpecification(
        id = "spec_840", modelName = "840", nickname = "RegioSpider",
        kind = VehicleKind.UNIT, traction = TractionType.DIESEL, seats = 70,
        baseReliability = 88, isLowFloor = true, purchaseCost = 1800000L,
        minResaleValue = 950000L, fuelPer100Km = 42.0, maintenancePerKm = 24.0,
        description = "Jednodílný motorový vůz Stadler RS1 s nízkopodlažní částí pro regionální tratě. Herní parametry jsou orientační.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 40.0
    )

    // --- DOPLNĚNÉ ELEKTRICKÉ JEDNOTKY ---

    val SPEC_680 = TrainSpecification(
        id = "spec_680", modelName = "680", nickname = "Pendolino",
        kind = VehicleKind.UNIT, traction = TractionType.ELECTRIC, seats = 331,
        baseReliability = 91, isLowFloor = false, purchaseCost = 9500000L,
        minResaleValue = 4800000L, fuelPer100Km = 620.0, maintenancePerKm = 55.0,
        description = "Sedmivozová naklápěcí elektrická jednotka pro dálkovou dopravu, konstrukční rychlost až 230 km/h. Kapacita a ekonomika jsou herní aproximací.",
        hasEtcsDefault = true, canRetrofitEtcs = true, weightTons = 385.0
    )

    val SPEC_660 = TrainSpecification(
        id = "spec_660", modelName = "660", nickname = "InterPanter",
        kind = VehicleKind.UNIT, traction = TractionType.ELECTRIC, seats = 350,
        baseReliability = 93, isLowFloor = true, purchaseCost = 6200000L,
        minResaleValue = 3300000L, fuelPer100Km = 520.0, maintenancePerKm = 39.0,
        description = "Nízkopodlažní elektrická jednotka InterPanter pro regionální a meziregionální dopravu. Konkrétní kapacita závisí na délce soupravy.",
        hasEtcsDefault = true, canRetrofitEtcs = true, weightTons = 160.0
    )

    val SPEC_440 = TrainSpecification(
        id = "spec_440", modelName = "440", nickname = "RegioPanter",
        kind = VehicleKind.UNIT, traction = TractionType.ELECTRIC, seats = 241,
        baseReliability = 91, isLowFloor = true, purchaseCost = 4700000L,
        minResaleValue = 2500000L, fuelPer100Km = 430.0, maintenancePerKm = 34.0,
        description = "Třívozová nízkopodlažní elektrická jednotka RegioPanter první generace pro příměstskou a regionální dopravu.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 120.0
    )

    val SPEC_460 = TrainSpecification(
        id = "spec_460", modelName = "460", nickname = "Pantograf",
        kind = VehicleKind.UNIT, traction = TractionType.ELECTRIC, seats = 280,
        baseReliability = 72, isLowFloor = false, purchaseCost = 1350000L,
        minResaleValue = 650000L, fuelPer100Km = 390.0, maintenancePerKm = 32.0,
        description = "Starší elektrická jednotka pro příměstskou dopravu, obvykle sestavená z motorových a vložených vozů. Kapacita je herní odhad.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 160.0
    )

    val SPEC_451 = TrainSpecification(
        id = "spec_451", modelName = "451", nickname = "Žabotlam",
        kind = VehicleKind.UNIT, traction = TractionType.ELECTRIC, seats = 280,
        baseReliability = 65, isLowFloor = false, purchaseCost = 850000L,
        minResaleValue = 350000L, fuelPer100Km = 340.0, maintenancePerKm = 38.0,
        description = "Historická elektrická jednotka pro příměstský provoz. Vysoká kapacita, ale vyšší nároky na údržbu.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 150.0
    )

    // --- DOPLNĚNÉ MOTOROVÉ LOKOMOTIVY ---

    val SPEC_750_7 = TrainSpecification(
        id = "spec_750_7", modelName = "750.7", nickname = "Brejlovec po modernizaci",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.DIESEL, seats = 0,
        baseReliability = 88, isLowFloor = false, purchaseCost = 2200000L,
        minResaleValue = 1150000L, fuelPer100Km = 88.0, maintenancePerKm = 27.0,
        description = "Modernizovaná motorová lokomotiva řady 750.7 pro osobní dopravu. Herní provozní parametry jsou orientační.",
        hasEtcsDefault = false, canRetrofitEtcs = true, weightTons = 75.0
    )

    val SPEC_742 = TrainSpecification(
        id = "spec_742", modelName = "742", nickname = "Kocour",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.DIESEL, seats = 0,
        baseReliability = 80, isLowFloor = false, purchaseCost = 950000L,
        minResaleValue = 470000L, fuelPer100Km = 72.0, maintenancePerKm = 23.0,
        description = "Čtyřnápravová motorová lokomotiva ČKD využitelná pro lehčí osobní soupravy a posun. Herní parametry jsou orientační.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 64.0
    )

    val SPEC_750 = TrainSpecification(
        id = "spec_750", modelName = "750", nickname = "Brejlovec",
        kind = VehicleKind.LOCOMOTIVE, traction = TractionType.DIESEL, seats = 0,
        baseReliability = 78, isLowFloor = false, purchaseCost = 1150000L,
        minResaleValue = 570000L, fuelPer100Km = 92.0, maintenancePerKm = 28.0,
        description = "Klasická motorová lokomotiva řady 750 pro osobní i nákladní dopravu.",
        hasEtcsDefault = false, canRetrofitEtcs = false, weightTons = 75.0
    )

    // Zpětná kompatibilita pro starší testy a uložené pozice
    val SPEC_814: TrainSpecification = SPEC_814_2
    val SPEC_650: TrainSpecification = SPEC_640P

    val allSpecs: List<TrainSpecification> = listOf(
        // Motorové jednotky a vozy
        SPEC_810,
        SPEC_814_2,
        SPEC_842,
        SPEC_854,
        SPEC_840,
        SPEC_844,
        SPEC_847,
        // Elektrické jednotky
        SPEC_451,
        SPEC_460,
        SPEC_440,
        SPEC_640P,
        SPEC_471,
        SPEC_660,
        SPEC_680,
        // Motorové lokomotivy
        SPEC_742,
        SPEC_749,
        SPEC_750,
        SPEC_754,
        SPEC_750_7,
        // Elektrické lokomotivy
        SPEC_163,
        SPEC_362,
        SPEC_192,
        SPEC_383,
        SPEC_191,
        SPEC_193,
        // Osobní a přípojné vozy
        SPEC_BTAX,
        SPEC_BDMTEE,
        SPEC_BDMTEEO294,
        SPEC_ABMZ346,
        SPEC_BMZ
    )

    fun getById(id: String): TrainSpecification {
        val normalized = id.lowercase()
        return when (normalized) {
            "spec_814" -> SPEC_814_2
            "spec_650" -> SPEC_640P
            else -> allSpecs.find { it.id.equals(id, ignoreCase = true) } ?: SPEC_810
        }
    }

    private val sellerNotes = listOf(
        "Po pravidelné periodické prohlídce, připraveno ihned do provozu.",
        "Vyřazeno z flotily po modernizaci vozového parku v sousedním kraji.",
        "Dobrá kondice podvozku, interiér nese běžné známky provozu.",
        "Odprodej z přebytečné zálohy, kompletní technická dokumentace.",
        "Po částečné rekonstrukci elektrické výzbroje a interiéru.",
        "Původní lak, vhodné pro posílení špičkových spojů nebo jako záloha."
    )

    fun generateUsedMarketListings(seed: Int): List<UsedTrainListing> {
        val random = Random.Default
        val selectedSpecs = allSpecs.shuffled(random).take(6)

        return selectedSpecs.mapIndexed { idx, spec ->
            val condition = random.nextInt(40, 91)
            val priceMultiplier = (0.35 + ((condition - 40) / 50.0) * 0.45 + random.nextDouble(-0.04, 0.05))
                .coerceIn(0.35, 0.85)
            val price = ((spec.purchaseCost * priceMultiplier) / 1_000.0).toLong().coerceAtLeast(50L) * 1_000L
            val mileage = (180_000L + ((100 - condition) * 12_500L) + random.nextLong(0L, 95_000L))
            val hasEtcs = spec.hasEtcsDefault || (spec.canRetrofitEtcs && random.nextDouble() < 0.30)
            val hasWifi = random.nextDouble() < 0.35
            val note = sellerNotes[(seed + idx + random.nextInt(sellerNotes.size)) % sellerNotes.size]

            UsedTrainListing(
                id = "used_${seed}_${idx}_${random.nextInt(1000, 9999)}",
                specId = spec.id,
                customName = "${spec.modelName} (Bazar #${idx + 1})",
                conditionPercent = condition,
                purchasePrice = price,
                mileageKm = mileage,
                hasEtcs = hasEtcs,
                hasWifi = hasWifi,
                sellerNote = note
            )
        }
    }
}