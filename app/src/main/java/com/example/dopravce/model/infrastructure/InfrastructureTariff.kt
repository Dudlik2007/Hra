package com.example.dopravce.model.infrastructure

/**
 * Sazebník za použití železniční dopravní cesty Správy železnic (Příloha C).
 * Plně konfigurovatelný podle roku platnosti.
 */
data class InfrastructureTariff(
    val year: Int = 2027,
    val name: String = "Sazebník SŽ $year",
    // Cena za podvlak (Cs = L * ZRP + L * ZI * M * Px * kETCS)
    val zrp: Double = 0.0, // Základní sazba za vlakový kilometr (Kč/vlkm)
    val zi: Double = 0.08163, // Základní sazba za hrubý tunový kilometr (Kč/hrtkm)
    val pxDefault: Double = 1.00, // Součinitel produktu
    val kEtcs: Double = 1.00, // Koeficient ETCS dle sazebníku

    // Sazby za přístup do stanic podle kategorií (Kč na zastavení a jednotku)
    val stationCat11Rate: Double = 0.11, // Celostátní hlavní uzly
    val stationCat12Rate: Double = 0.06, // Krajská města a významné uzly
    val stationCat13Rate: Double = 0.05, // Ostatní rychlíkové stanice
    val stationCat14Rate: Double = 0.04, // Běžné regionální stanice
    val stationCat15Rate: Double = 0.06, // Specifické regionální tratě

    // Hmotnostní koeficienty mPK
    val passengerWeightPerSeatTon: Double = 0.08 // 80 kg na nabízené sedadlo
) {
    companion object {
        val TARIFF_2027 = InfrastructureTariff()
    }
}

/**
 * Segment železniční infrastruktury pro konkrétní linku.
 */
data class RouteInfrastructureSegment(
    val routeId: String,
    val totalDistanceKm: Int,
    val stopsCountCat11: Int = 0,
    val stopsCountCat12: Int = 0,
    val stopsCountCat13: Int = 0,
    val stopsCountCat14: Int = 0,
    val stopsCountCat15: Int = 0,
    val isRegionalSpecificTrať: Boolean = false // např. Milotice n.O. - Vrbno p.P. (Část A)
)
