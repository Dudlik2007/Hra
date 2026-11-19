package com.example.dopravce.model

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class AchievementCategory(val title: String) {
    FLEET("Vozový park"),
    PASSENGERS("Cestující"),
    FINANCE("Ekonomika"),
    OPERATION("Provoz a tratě"),
    CAREER("Kariéra a řízení")
}

enum class AchievementTier(val label: String, val points: Int) {
    BRONZE("Bronzová", 10),
    SILVER("Stříbrná", 25),
    GOLD("Zlatá", 50),
    PLATINUM("Platinová", 100)
}

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val tier: AchievementTier = AchievementTier.BRONZE,
    val rewardSatisfactionBonus: Int, // 0 = žádný bonus (prestižní trofej)
    val maxProgress: Long = 1L,
    val playGamesStringResId: Int = 0
)

object AchievementCatalog {

    // --- VOZOVÝ PARK (FLEET) ---

    val ACH_BUY_810 = Achievement(
        id = "ach_buy_810",
        title = "Legenda lokálek",
        description = "Aktivní nákup motorového vozu řady 810 v Depu.",
        category = AchievementCategory.FLEET,
        tier = AchievementTier.BRONZE,
        rewardSatisfactionBonus = 3,
        maxProgress = 1L,
        playGamesStringResId = R.string.achievement_ach_buy_810
    )

    val ACH_FLEET_5 = Achievement(
        id = "ach_fleet_5",
        title = "Rozjíždíme provoz",
        description = "Vlastnění alespoň 5 drážních vozidel ve vozovém parku současně.",
        category = AchievementCategory.FLEET,
        tier = AchievementTier.BRONZE,
        rewardSatisfactionBonus = 2,
        maxProgress = 5L,
        playGamesStringResId = R.string.achievement_ach_fleet_5
    )

    val ACH_COMPOSED_TRAIN = Achievement(
        id = "ach_composed_train",
        title = "Skládačka na kolejích",
        description = "Sestavení soupravy připojením alespoň 2 vozů či jednotek k vedoucímu stroji.",
        category = AchievementCategory.FLEET,
        tier = AchievementTier.BRONZE,
        rewardSatisfactionBonus = 2,
        maxProgress = 2L,
        playGamesStringResId = R.string.achievement_ach_composed_train
    )

    val ACH_ELECTRIC = Achievement(
        id = "ach_electric",
        title = "Zelená modernizace",
        description = "Nákup první elektrické soupravy nebo lokomotivy (např. RegioPanter či Peršing) v Depu.",
        category = AchievementCategory.FLEET,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 4,
        maxProgress = 1L,
        playGamesStringResId = R.string.achievement_ach_electric
    )

    val ACH_LOW_FLOOR_FLEET = Achievement(
        id = "ach_low_floor_fleet",
        title = "Bezbariérová železnice",
        description = "Vlastnění alespoň 3 nízkopodlažních vozidel ve vozovém parku.",
        category = AchievementCategory.FLEET,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 3,
        maxProgress = 3L,
        playGamesStringResId = R.string.achievement_ach_low_floor_fleet
    )

    val ACH_VECTRON_FLAGSHIP = Achievement(
        id = "ach_vectron_flagship",
        title = "Evropský expres",
        description = "Pořízení vlajkové moderní techniky: Vectron (383 / 193) nebo Pendolino (680).",
        category = AchievementCategory.FLEET,
        tier = AchievementTier.GOLD,
        rewardSatisfactionBonus = 3,
        maxProgress = 1L,
        playGamesStringResId = R.string.achievement_ach_vectron_flagship
    )

    val ACH_FLEET_12 = Achievement(
        id = "ach_fleet_12",
        title = "Železniční flotila",
        description = "Vybudování rozsáhlého depa s alespoň 12 drážními vozidly.",
        category = AchievementCategory.FLEET,
        tier = AchievementTier.GOLD,
        rewardSatisfactionBonus = 4,
        maxProgress = 12L,
        playGamesStringResId = R.string.achievement_ach_fleet_12
    )

    // --- CESTUJÍCÍ (PASSENGERS) ---

    val ACH_PASS_1K = Achievement(
        id = "ach_pass_1k",
        title = "Prvních 1 000 cestujících",
        description = "Přepravení celkem 1 000 cestujících na vašich linkách.",
        category = AchievementCategory.PASSENGERS,
        tier = AchievementTier.BRONZE,
        rewardSatisfactionBonus = 3,
        maxProgress = 1000L,
        playGamesStringResId = R.string.achievement_ach_pass_1k
    )

    val ACH_PASS_10K = Achievement(
        id = "ach_pass_10k",
        title = "Regionální páteř",
        description = "Přepravení celkem 10 000 cestujících na vašich linkách.",
        category = AchievementCategory.PASSENGERS,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 4,
        maxProgress = 10000L,
        playGamesStringResId = R.string.achievement_ach_pass_10k
    )

    val ACH_SATISFACTION_90 = Achievement(
        id = "ach_satisfaction_90",
        title = "Miláček cestujících",
        description = "Dosažení spokojenosti cestujících alespoň 90 %.",
        category = AchievementCategory.PASSENGERS,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 2,
        maxProgress = 90L,
        playGamesStringResId = R.string.achievement_ach_satisfaction_90
    )

    val ACH_PASS_50K = Achievement(
        id = "ach_pass_50k",
        title = "Krajský expres",
        description = "Přepravení celkem 50 000 cestujících v osobní dopravě.",
        category = AchievementCategory.PASSENGERS,
        tier = AchievementTier.GOLD,
        rewardSatisfactionBonus = 3,
        maxProgress = 50000L,
        playGamesStringResId = R.string.achievement_ach_pass_50k
    )

    val ACH_PASS_100K = Achievement(
        id = "ach_pass_100k",
        title = "Národní gigant",
        description = "Přepravení celkem 100 000 cestujících (Prestižní platinová trofej).",
        category = AchievementCategory.PASSENGERS,
        tier = AchievementTier.PLATINUM,
        rewardSatisfactionBonus = 0, // Bez bonusu na přání uživatele
        maxProgress = 100000L,
        playGamesStringResId = R.string.achievement_ach_pass_100k
    )

    // --- EKONOMIKA (FINANCE) ---

    val ACH_UNREACHABLE_PROFIT = Achievement(
        id = "ach_unreachable_profit",
        title = "Nedosažitelný zisk",
        description = "Dosažení čistého zisku alespoň 100 000 Kč za jedno jediné kolo.",
        category = AchievementCategory.FINANCE,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 4,
        maxProgress = 100000L,
        playGamesStringResId = R.string.achievement_ach_unreachable_profit
    )

    val ACH_MILLIONAIRES_CLUB = Achievement(
        id = "ach_millionaires_club",
        title = "Klub milionářů",
        description = "Dosažení celkového jmění společnosti (hotovost + depo − dluhy) alespoň 2 000 000 Kč.",
        category = AchievementCategory.FINANCE,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 3,
        maxProgress = 2000000L,
        playGamesStringResId = R.string.achievement_ach_millionaires_club
    )

    val ACH_PROFIT_300K = Achievement(
        id = "ach_profit_300k",
        title = "Zlatý jízdní řád",
        description = "Dosažení mimořádného čistého zisku alespoň 300 000 Kč v jednom kole.",
        category = AchievementCategory.FINANCE,
        tier = AchievementTier.GOLD,
        rewardSatisfactionBonus = 3,
        maxProgress = 300000L,
        playGamesStringResId = R.string.achievement_ach_profit_300k
    )

    val ACH_DEBT_FREE_BARON = Achievement(
        id = "ach_debt_free_baron",
        title = "Bez jediného dluhu",
        description = "Nahromadění alespoň 3 000 000 Kč v hotovosti při nulovém zadlužení.",
        category = AchievementCategory.FINANCE,
        tier = AchievementTier.GOLD,
        rewardSatisfactionBonus = 2,
        maxProgress = 3000000L,
        playGamesStringResId = R.string.achievement_ach_debt_free_baron
    )

    val ACH_WEALTH_10M = Achievement(
        id = "ach_wealth_10m",
        title = "Železniční magnát",
        description = "Dosažení celkového jmění společnosti alespoň 10 000 000 Kč (Prestižní platinová trofej).",
        category = AchievementCategory.FINANCE,
        tier = AchievementTier.PLATINUM,
        rewardSatisfactionBonus = 0,
        maxProgress = 10000000L,
        playGamesStringResId = R.string.achievement_ach_wealth_10m
    )

    // --- PROVOZ A TRATĚ (OPERATION) ---

    val ACH_WIFI = Achievement(
        id = "ach_wifi",
        title = "Digitální komfort",
        description = "Instalace palubní Wi-Fi sítě pro cestující do alespoň jednoho vlaku.",
        category = AchievementCategory.OPERATION,
        tier = AchievementTier.BRONZE,
        rewardSatisfactionBonus = 2,
        maxProgress = 1L,
        playGamesStringResId = R.string.achievement_ach_wifi
    )

    val ACH_ROUTE_TENDER = Achievement(
        id = "ach_route_tender",
        title = "Vítěz tendru",
        description = "Vítězství ve výběrovém řízení kraje na provozování nové linky.",
        category = AchievementCategory.OPERATION,
        tier = AchievementTier.BRONZE,
        rewardSatisfactionBonus = 3,
        maxProgress = 1L,
        playGamesStringResId = R.string.achievement_ach_route_tender
    )

    val ACH_ETCS = Achievement(
        id = "ach_etcs",
        title = "Bezpečnost na 1. místě",
        description = "Provozování nebo dovybavení alespoň jednoho vlaku systémem ETCS Level 2.",
        category = AchievementCategory.OPERATION,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 3,
        maxProgress = 1L,
        playGamesStringResId = R.string.achievement_ach_etcs
    )

    val ACH_WIFI_FLEET_5 = Achievement(
        id = "ach_wifi_fleet_5",
        title = "Připojená flotila",
        description = "Instalace palubní Wi-Fi do alespoň 5 vozidel vašeho vozového parku.",
        category = AchievementCategory.OPERATION,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 3,
        maxProgress = 5L,
        playGamesStringResId = R.string.achievement_ach_wifi_fleet_5
    )

    val ACH_ROUTES_3 = Achievement(
        id = "ach_routes_3",
        title = "Síťový dopravce",
        description = "Současné provozování alespoň 3 smluvních železničních linek.",
        category = AchievementCategory.OPERATION,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 3,
        maxProgress = 3L,
        playGamesStringResId = R.string.achievement_ach_routes_3
    )

    val ACH_ETCS_FLEET_5 = Achievement(
        id = "ach_etcs_fleet_5",
        title = "Koridorový standard",
        description = "Vybavení zabezpečovačem ETCS u alespoň 5 vozidel ve flotile.",
        category = AchievementCategory.OPERATION,
        tier = AchievementTier.GOLD,
        rewardSatisfactionBonus = 3,
        maxProgress = 5L,
        playGamesStringResId = R.string.achievement_ach_etcs_fleet_5
    )

    val ACH_ROUTES_6 = Achievement(
        id = "ach_routes_6",
        title = "Páteřní síť republiky",
        description = "Současné provozování alespoň 6 smluvních linek (Prestižní platinová trofej).",
        category = AchievementCategory.OPERATION,
        tier = AchievementTier.PLATINUM,
        rewardSatisfactionBonus = 0,
        maxProgress = 6L,
        playGamesStringResId = R.string.achievement_ach_routes_6
    )

    // --- KARIÉRA A ŘÍZENÍ (CAREER) ---

    val ACH_TRAIN_CREW = Achievement(
        id = "ach_train_crew",
        title = "Kompletní posádka",
        description = "Zaměstnání alespoň jednoho strojvedoucího i vlakvedoucího současně.",
        category = AchievementCategory.CAREER,
        tier = AchievementTier.BRONZE,
        rewardSatisfactionBonus = 2,
        maxProgress = 1L,
        playGamesStringResId = R.string.achievement_ach_train_crew
    )

    val ACH_CREW_10 = Achievement(
        id = "ach_crew_10",
        title = "Velký zaměstnavatel",
        description = "Zaměstnání celkem alespoň 10 členů vlakového a lokomotivního personálu.",
        category = AchievementCategory.CAREER,
        tier = AchievementTier.SILVER,
        rewardSatisfactionBonus = 2,
        maxProgress = 10L,
        playGamesStringResId = R.string.achievement_ach_crew_10
    )

    val ACH_VETERAN = Achievement(
        id = "ach_veteran",
        title = "Železniční veterán",
        description = "Úspěšné dokončení 36 kol (cca 3 let) manažerské kampaně bez bankrotu (Zlatá trofej).",
        category = AchievementCategory.CAREER,
        tier = AchievementTier.GOLD,
        rewardSatisfactionBonus = 0, // Bez bonusu (zlatá trofej)
        maxProgress = 36L,
        playGamesStringResId = R.string.achievement_ach_veteran
    )

    val ACH_ENDLESS_50 = Achievement(
        id = "ach_endless_50",
        title = "Nepřemožitelný ředitel",
        description = "Dosažení 50. kola v nekonečném režimu bez bankrotu (Prestižní platinová trofej).",
        category = AchievementCategory.CAREER,
        tier = AchievementTier.PLATINUM,
        rewardSatisfactionBonus = 0,
        maxProgress = 50L,
        playGamesStringResId = R.string.achievement_ach_endless_50
    )

    val allAchievements: List<Achievement> = listOf(
        // Vozový park
        ACH_BUY_810,
        ACH_FLEET_5,
        ACH_COMPOSED_TRAIN,
        ACH_ELECTRIC,
        ACH_LOW_FLOOR_FLEET,
        ACH_VECTRON_FLAGSHIP,
        ACH_FLEET_12,
        // Cestující
        ACH_PASS_1K,
        ACH_PASS_10K,
        ACH_SATISFACTION_90,
        ACH_PASS_50K,
        ACH_PASS_100K,
        // Ekonomika
        ACH_UNREACHABLE_PROFIT,
        ACH_MILLIONAIRES_CLUB,
        ACH_PROFIT_300K,
        ACH_DEBT_FREE_BARON,
        ACH_WEALTH_10M,
        // Provoz a tratě
        ACH_WIFI,
        ACH_ROUTE_TENDER,
        ACH_ETCS,
        ACH_WIFI_FLEET_5,
        ACH_ROUTES_3,
        ACH_ETCS_FLEET_5,
        ACH_ROUTES_6,
        // Kariéra a řízení
        ACH_TRAIN_CREW,
        ACH_CREW_10,
        ACH_VETERAN,
        ACH_ENDLESS_50
    )

    val flagshipSpecIds: Set<String> = setOf("spec_383", "spec_193", "spec_680")

    fun getById(id: String): Achievement? = allAchievements.find { it.id == id }

    fun getPlayGamesAchievementId(context: Context, internalId: String): String {
        val ach = getById(internalId) ?: return ""
        if (ach.playGamesStringResId == 0) return ""
        return try {
            context.getString(ach.playGamesStringResId).trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun calculateProgress(achievement: Achievement, state: GameState): Pair<Long, Long> {
        if (state.unlockedAchievementIds.contains(achievement.id)) {
            return Pair(achievement.maxProgress, achievement.maxProgress)
        }
        return when (achievement.id) {
            ACH_BUY_810.id -> Pair(
                if (state.hasBought810 || state.ownedTrains.any { it.specId == TrainCatalog.SPEC_810.id }) 1L else 0L,
                1L
            )
            ACH_FLEET_5.id -> Pair(state.ownedTrains.size.toLong(), 5L)
            ACH_COMPOSED_TRAIN.id -> Pair(
                (state.ownedTrains.maxOfOrNull { it.attachedCarIds.size } ?: 0).toLong(),
                2L
            )
            ACH_ELECTRIC.id -> Pair(
                if (state.hasBoughtElectricTrain || state.ownedTrains.any { TrainCatalog.getById(it.specId).traction == TractionType.ELECTRIC }) 1L else 0L,
                1L
            )
            ACH_LOW_FLOOR_FLEET.id -> Pair(
                state.ownedTrains.count { TrainCatalog.getById(it.specId).isLowFloor }.toLong(),
                3L
            )
            ACH_VECTRON_FLAGSHIP.id -> Pair(
                if (state.ownedTrains.any { it.specId in flagshipSpecIds }) 1L else 0L,
                1L
            )
            ACH_FLEET_12.id -> Pair(state.ownedTrains.size.toLong(), 12L)

            ACH_PASS_1K.id -> Pair(state.totalPassengersAllTime, 1000L)
            ACH_PASS_10K.id -> Pair(state.totalPassengersAllTime, 10000L)
            ACH_SATISFACTION_90.id -> Pair(state.passengerSatisfaction.toLong(), 90L)
            ACH_PASS_50K.id -> Pair(state.totalPassengersAllTime, 50000L)
            ACH_PASS_100K.id -> Pair(state.totalPassengersAllTime, 100000L)

            ACH_UNREACHABLE_PROFIT.id -> Pair((state.lastRoundSummary?.netProfit ?: 0L).coerceAtLeast(0L), 100000L)
            ACH_MILLIONAIRES_CLUB.id -> Pair(state.totalCompanyWealth.coerceAtLeast(0L), 2000000L)
            ACH_PROFIT_300K.id -> Pair((state.lastRoundSummary?.netProfit ?: 0L).coerceAtLeast(0L), 300000L)
            ACH_DEBT_FREE_BARON.id -> Pair(
                if (state.activeLoans.isEmpty()) state.money.coerceAtLeast(0L) else 0L,
                3000000L
            )
            ACH_WEALTH_10M.id -> Pair(state.totalCompanyWealth.coerceAtLeast(0L), 10000000L)

            ACH_WIFI.id -> Pair(state.wifiUnitsCount.toLong(), 1L)
            ACH_ROUTE_TENDER.id -> Pair(state.activeContracts.size.toLong(), 1L)
            ACH_ETCS.id -> Pair(state.etcsUnitsCount.toLong(), 1L)
            ACH_WIFI_FLEET_5.id -> Pair(state.wifiUnitsCount.toLong(), 5L)
            ACH_ROUTES_3.id -> Pair(state.activeContracts.size.toLong(), 3L)
            ACH_ETCS_FLEET_5.id -> Pair(state.etcsUnitsCount.toLong(), 5L)
            ACH_ROUTES_6.id -> Pair(state.activeContracts.size.toLong(), 6L)

            ACH_TRAIN_CREW.id -> Pair(if (state.drivers.isNotEmpty() && state.conductors.isNotEmpty()) 1L else 0L, 1L)
            ACH_CREW_10.id -> Pair((state.drivers.size + state.conductors.size).toLong(), 10L)
            ACH_VETERAN.id -> Pair(state.currentRound.toLong(), 36L)
            ACH_ENDLESS_50.id -> Pair(if (state.isEndlessMode) state.currentRound.toLong() else 0L, 50L)
            else -> Pair(0L, 1L)
        }
    }

    fun getIconForAchievement(id: String): ImageVector {
        return when (id) {
            ACH_BUY_810.id -> Icons.Default.DirectionsTransit
            ACH_FLEET_5.id -> Icons.Default.Train
            ACH_COMPOSED_TRAIN.id -> Icons.Default.AddLink
            ACH_ELECTRIC.id -> Icons.Default.Bolt
            ACH_LOW_FLOOR_FLEET.id -> Icons.Default.Accessible
            ACH_VECTRON_FLAGSHIP.id -> Icons.Default.Speed
            ACH_FLEET_12.id -> Icons.Default.PrecisionManufacturing

            ACH_PASS_1K.id -> Icons.Default.Groups
            ACH_PASS_10K.id -> Icons.Default.LocationCity
            ACH_SATISFACTION_90.id -> Icons.Default.SentimentVerySatisfied
            ACH_PASS_50K.id -> Icons.Default.Commute
            ACH_PASS_100K.id -> Icons.Default.Public

            ACH_UNREACHABLE_PROFIT.id -> Icons.Default.TrendingUp
            ACH_MILLIONAIRES_CLUB.id -> Icons.Default.AccountBalance
            ACH_PROFIT_300K.id -> Icons.Default.Paid
            ACH_DEBT_FREE_BARON.id -> Icons.Default.VerifiedUser
            ACH_WEALTH_10M.id -> Icons.Default.WorkspacePremium

            ACH_WIFI.id -> Icons.Default.Wifi
            ACH_ROUTE_TENDER.id -> Icons.Default.EmojiEvents
            ACH_ETCS.id -> Icons.Default.Security
            ACH_WIFI_FLEET_5.id -> Icons.Default.NetworkCheck
            ACH_ROUTES_3.id -> Icons.Default.AltRoute
            ACH_ETCS_FLEET_5.id -> Icons.Default.Shield
            ACH_ROUTES_6.id -> Icons.Default.Map

            ACH_TRAIN_CREW.id -> Icons.Default.Badge
            ACH_CREW_10.id -> Icons.Default.SupervisorAccount
            ACH_VETERAN.id -> Icons.Default.MilitaryTech
            ACH_ENDLESS_50.id -> Icons.Default.AllInclusive
            else -> Icons.Default.Star
        }
    }
}
