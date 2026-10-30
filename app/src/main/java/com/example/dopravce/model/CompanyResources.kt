package com.example.dopravce.model

enum class ComplementaryServiceType(
    val title: String,
    val iconName: String,
    val description: String,
    val oneRoundCost: Long,
    val permanentCost: Long,
    val satisfactionBonus: Int, // %
    val revenueBonusPercent: Int // %
) {
    MINIBAR_COFFEE(
        title = "Pojízdný minibar a káva",
        iconName = "Coffee",
        description = "Kvalitní káva a drobné občerstvení od stevarda přímo k sedadlu.",
        oneRoundCost = 25_000L,
        permanentCost = 160_000L,
        satisfactionBonus = 12,
        revenueBonusPercent = 14
    ),
    FREE_WIFI(
        title = "Palubní Wi-Fi internet",
        iconName = "Wifi",
        description = "Vysokorychlostní internetové připojení pro práci i zábavu cestujících.",
        oneRoundCost = 30_000L,
        permanentCost = 190_000L,
        satisfactionBonus = 10,
        revenueBonusPercent = 8
    ),
    AIR_CONDITIONING(
        title = "Klimatizace v oddílech",
        iconName = "Air",
        description = "Příjemné klima i v letních vedrech. Zabraňuje vlně stížností na sociálních sítích.",
        oneRoundCost = 35_000L,
        permanentCost = 220_000L,
        satisfactionBonus = 15,
        revenueBonusPercent = 10
    ),
    POWER_SOCKETS(
        title = "Zásuvky 230V a USB porty",
        iconName = "Bolt",
        description = "Možnost dobíjení notebooků a telefonů během cesty.",
        oneRoundCost = 15_000L,
        permanentCost = 110_000L,
        satisfactionBonus = 8,
        revenueBonusPercent = 6
    ),
    BIKE_COMPARTMENT(
        title = "Rozšířený prostor pro jízdní kola",
        iconName = "PedalBike",
        description = "Ideální pro cykloturistiku v Česku, obzvláště na Posázavském pacifiku a Šumavě.",
        oneRoundCost = 20_000L,
        permanentCost = 130_000L,
        satisfactionBonus = 12,
        revenueBonusPercent = 12
    )
}

data class ActiveService(
    val type: ComplementaryServiceType,
    val isPermanent: Boolean,
    val roundsRemaining: Int // 1 if temporary, -1 if permanent
)

data class BankLoan(
    val id: String,
    val principal: Long,
    val roundRepayment: Long,
    val roundsRemaining: Int,
    val name: String,
    val initialRounds: Int = roundsRemaining,
    val remainingPrincipal: Long = principal
)

data class FuelPrices(
    val dieselPerLiter: Double = 38.5,
    val electricityPerMWh: Double = 4200.0,
    val szTrackFeePerVlKm: Double = 22.0 // Poplatek Správě železnic za použití dopravní cesty
)
