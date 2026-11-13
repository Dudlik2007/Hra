package com.example.dopravce.model

import java.util.Calendar

/**
 * Čtyři roční období s odpovídajícími sezónními prvky.
 */
enum class Season(val displayName: String, val emoji: String, val subtitle: String) {
    SPRING("Jaro", "🌸", "Rozkvetlé kvítí a jarní vánek"),
    SUMMER("Léto", "☀️", "Sluneční třpyt a letní pohoda"),
    AUTUMN("Podzim", "🍂", "Padající pestrobarevné listí"),
    WINTER("Zima", "❄️", "Tiché sněžení a mrazivé dny")
}

/**
 * Režim určování ročního období:
 * - REAL_DATE: Podle aktuálního systémového data na zařízení hráče.
 * - GAME_ROUND: Podle odehraného herního kola (1 kolo = 1 měsíc).
 */
enum class SeasonDateMode(val displayName: String) {
    REAL_DATE("Podle reálného data"),
    GAME_ROUND("Podle herního kola")
}

object SeasonManager {

    /**
     * Vypočítá aktuální roční období.
     * @param mode Zda se počítá dle reálného kalendáře zařízení nebo dle herního kola.
     * @param gameRound Číslo herního kola (1 kolo = 1 měsíc).
     * @param calendar Volitelný kalendář pro testování či specifický datum.
     */
    fun determineSeason(
        mode: SeasonDateMode = SeasonDateMode.REAL_DATE,
        gameRound: Int = 1,
        calendar: Calendar = Calendar.getInstance()
    ): Season {
        return when (mode) {
            SeasonDateMode.REAL_DATE -> {
                val month = calendar.get(Calendar.MONTH) // 0-based: 0 = Leden, 11 = Prosinec
                val day = calendar.get(Calendar.DAY_OF_MONTH)
                when (month) {
                    Calendar.MARCH -> if (day >= 21) Season.SPRING else Season.WINTER
                    Calendar.APRIL, Calendar.MAY -> Season.SPRING
                    Calendar.JUNE -> if (day >= 21) Season.SUMMER else Season.SPRING
                    Calendar.JULY, Calendar.AUGUST -> Season.SUMMER
                    Calendar.SEPTEMBER -> if (day >= 23) Season.AUTUMN else Season.SUMMER
                    Calendar.OCTOBER, Calendar.NOVEMBER -> Season.AUTUMN
                    Calendar.DECEMBER -> if (day >= 21) Season.WINTER else Season.AUTUMN
                    Calendar.JANUARY, Calendar.FEBRUARY -> Season.WINTER
                    else -> Season.AUTUMN
                }
            }
            SeasonDateMode.GAME_ROUND -> {
                // 1 herní kolo = 1 měsíc v roce:
                // Kolo 1 = Leden (Zima), Kolo 4 = Duben (Jaro), Kolo 7 = Červenec (Léto), Kolo 10 = Říjen (Podzim)
                val monthInYear = ((gameRound - 1) % 12) + 1
                when (monthInYear) {
                    3, 4, 5 -> Season.SPRING
                    6, 7, 8 -> Season.SUMMER
                    9, 10, 11 -> Season.AUTUMN
                    else -> Season.WINTER
                }
            }
        }
    }

    /**
     * Zformátuje lidsky čitelný popis data a období.
     */
    fun getFormattedSeasonDate(
        mode: SeasonDateMode = SeasonDateMode.REAL_DATE,
        gameRound: Int = 1,
        calendar: Calendar = Calendar.getInstance()
    ): String {
        return if (mode == SeasonDateMode.REAL_DATE) {
            val day = calendar.get(Calendar.DAY_OF_MONTH)
            val monthName = when (calendar.get(Calendar.MONTH)) {
                Calendar.JANUARY -> "ledna"
                Calendar.FEBRUARY -> "února"
                Calendar.MARCH -> "března"
                Calendar.APRIL -> "dubna"
                Calendar.MAY -> "května"
                Calendar.JUNE -> "června"
                Calendar.JULY -> "července"
                Calendar.AUGUST -> "srpna"
                Calendar.SEPTEMBER -> "září"
                Calendar.OCTOBER -> "října"
                Calendar.NOVEMBER -> "listopadu"
                Calendar.DECEMBER -> "prosince"
                else -> ""
            }
            "$day. $monthName"
        } else {
            val monthInYear = ((gameRound - 1) % 12) + 1
            val monthName = when (monthInYear) {
                1 -> "Leden"
                2 -> "Únor"
                3 -> "Březen"
                4 -> "Duben"
                5 -> "Květen"
                6 -> "Červen"
                7 -> "Červenec"
                8 -> "Srpen"
                9 -> "Září"
                10 -> "Říjen"
                11 -> "Listopad"
                12 -> "Prosinec"
                else -> ""
            }
            "Herní kolo $gameRound ($monthName)"
        }
    }
}
