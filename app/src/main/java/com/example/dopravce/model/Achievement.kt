package com.example.dopravce.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class AchievementCategory(val title: String) {
    FLEET("Vozový park"),
    PASSENGERS("Cestující"),
    FINANCE("Ekonomika"),
    OPERATION("Provoz a tratě")
}

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val rewardSatisfactionBonus: Int, // 0 = žádný bonus (prestižní trofej)
    val maxProgress: Long = 1L,
    val playGamesId: String = ""
)

object AchievementCatalog {
    val ACH_BUY_810 = Achievement(
        id = "ach_buy_810",
        title = "Legenda lokálek",
        description = "Aktivní nákup motorového vozu řady 810 v Depu",
        category = AchievementCategory.FLEET,
        rewardSatisfactionBonus = 3,
        maxProgress = 1L
    )

    val ACH_PASS_1K = Achievement(
        id = "ach_pass_1k",
        title = "Prvních 1 000 cestujících",
        description = "Přepravení celkem 1 000 cestujících na vašich linkách",
        category = AchievementCategory.PASSENGERS,
        rewardSatisfactionBonus = 3,
        maxProgress = 1000L
    )

    val ACH_PASS_10K = Achievement(
        id = "ach_pass_10k",
        title = "Regionální páteř",
        description = "Přepravení celkem 10 000 cestujících na vašich linkách",
        category = AchievementCategory.PASSENGERS,
        rewardSatisfactionBonus = 4,
        maxProgress = 10000L
    )

    val ACH_PASS_100K = Achievement(
        id = "ach_pass_100k",
        title = "Národní gigant",
        description = "Přepravení celkem 100 000 cestujících (Prestižní odznak)",
        category = AchievementCategory.PASSENGERS,
        rewardSatisfactionBonus = 0, // Bez bonusu na přání uživatele
        maxProgress = 100000L
    )

    val ACH_UNREACHABLE_PROFIT = Achievement(
        id = "ach_unreachable_profit",
        title = "Nedosažitelný zisk",
        description = "Dosažení čistého zisku alespoň 100 000 Kč za jedno jediné kolo",
        category = AchievementCategory.FINANCE,
        rewardSatisfactionBonus = 4,
        maxProgress = 100000L
    )

    val ACH_MILLIONAIRES_CLUB = Achievement(
        id = "ach_millionaires_club",
        title = "Klub milionářů",
        description = "Dosažení celkového jmění společnosti (hotovost + depo) alespoň 2 000 000 Kč",
        category = AchievementCategory.FINANCE,
        rewardSatisfactionBonus = 3,
        maxProgress = 2000000L
    )

    val ACH_ELECTRIC = Achievement(
        id = "ach_electric",
        title = "Zelená modernizace",
        description = "Nákup první elektrické soupravy (např. RegioPanter) v Depu",
        category = AchievementCategory.FLEET,
        rewardSatisfactionBonus = 4,
        maxProgress = 1L
    )

    val ACH_ETCS = Achievement(
        id = "ach_etcs",
        title = "Bezpečnost na 1. místě",
        description = "Vybavení alespoň jednoho vlaku palubním zabezpečovačem ETCS",
        category = AchievementCategory.OPERATION,
        rewardSatisfactionBonus = 3,
        maxProgress = 1L
    )

    val ACH_WIFI = Achievement(
        id = "ach_wifi",
        title = "Digitální komfort",
        description = "Instalace palubní Wi-Fi sítě pro cestující do vlaku",
        category = AchievementCategory.OPERATION,
        rewardSatisfactionBonus = 2,
        maxProgress = 1L
    )

    val ACH_ROUTE_TENDER = Achievement(
        id = "ach_route_tender",
        title = "Vítěz tendru",
        description = "Vítězství ve výběrovém řízení kraje na provozování nové linky",
        category = AchievementCategory.OPERATION,
        rewardSatisfactionBonus = 3,
        maxProgress = 1L
    )

    val ACH_TRAIN_CREW = Achievement(
        id = "ach_train_crew",
        title = "Kompletní posádka",
        description = "Zaměstnání strojvedoucího i vlakvedoucího současně",
        category = AchievementCategory.OPERATION,
        rewardSatisfactionBonus = 2,
        maxProgress = 1L
    )

    val ACH_VETERAN = Achievement(
        id = "ach_veteran",
        title = "Železniční veterán",
        description = "Úspěšné dokončení 25 kol manažerské kampaně bez bankrotu",
        category = AchievementCategory.FINANCE,
        rewardSatisfactionBonus = 0, // Bez bonusu (zlatá trofej)
        maxProgress = 25L
    )

    val allAchievements: List<Achievement> = listOf(
        ACH_BUY_810,
        ACH_PASS_1K,
        ACH_PASS_10K,
        ACH_PASS_100K,
        ACH_UNREACHABLE_PROFIT,
        ACH_MILLIONAIRES_CLUB,
        ACH_ELECTRIC,
        ACH_ETCS,
        ACH_WIFI,
        ACH_ROUTE_TENDER,
        ACH_TRAIN_CREW,
        ACH_VETERAN
    )

    fun getIconForAchievement(id: String): ImageVector {
        return when (id) {
            ACH_BUY_810.id -> Icons.Default.DirectionsTransit
            ACH_PASS_1K.id -> Icons.Default.Groups
            ACH_PASS_10K.id -> Icons.Default.LocationCity
            ACH_PASS_100K.id -> Icons.Default.Public
            ACH_UNREACHABLE_PROFIT.id -> Icons.Default.TrendingUp
            ACH_MILLIONAIRES_CLUB.id -> Icons.Default.AccountBalance
            ACH_ELECTRIC.id -> Icons.Default.Bolt
            ACH_ETCS.id -> Icons.Default.Security
            ACH_WIFI.id -> Icons.Default.Wifi
            ACH_ROUTE_TENDER.id -> Icons.Default.EmojiEvents
            ACH_TRAIN_CREW.id -> Icons.Default.Badge
            ACH_VETERAN.id -> Icons.Default.MilitaryTech
            else -> Icons.Default.Star
        }
    }
}
