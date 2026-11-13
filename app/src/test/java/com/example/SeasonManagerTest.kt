package com.example

import com.example.dopravce.model.Season
import com.example.dopravce.model.SeasonDateMode
import com.example.dopravce.model.SeasonManager
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class SeasonManagerTest {

    @Test
    fun testRealDateAutumn() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 8)
        }
        val season = SeasonManager.determineSeason(SeasonDateMode.REAL_DATE, calendar = cal)
        assertEquals("Listopad musí být vyhodnocen jako Podzim (padající listí)", Season.AUTUMN, season)
    }

    @Test
    fun testRealDateWinter() {
        val calJanuary = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 15)
        }
        val seasonJan = SeasonManager.determineSeason(SeasonDateMode.REAL_DATE, calendar = calJanuary)
        assertEquals("Leden musí být vyhodnocen jako Zima (sněžení)", Season.WINTER, seasonJan)

        val calChristmas = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 24)
        }
        val seasonXmas = SeasonManager.determineSeason(SeasonDateMode.REAL_DATE, calendar = calChristmas)
        assertEquals("Štědrý den musí být vyhodnocen jako Zima", Season.WINTER, seasonXmas)
    }

    @Test
    fun testRealDateSpring() {
        val calMay = Calendar.getInstance().apply {
            set(2027, Calendar.MAY, 1)
        }
        val seasonMay = SeasonManager.determineSeason(SeasonDateMode.REAL_DATE, calendar = calMay)
        assertEquals("Květen musí být vyhodnocen jako Jaro (rozkvetlé kvítí)", Season.SPRING, seasonMay)
    }

    @Test
    fun testRealDateSummer() {
        val calJuly = Calendar.getInstance().apply {
            set(2027, Calendar.JULY, 20)
        }
        val seasonJuly = SeasonManager.determineSeason(SeasonDateMode.REAL_DATE, calendar = calJuly)
        assertEquals("Červenec musí být vyhodnocen jako Léto (sluneční třpyt)", Season.SUMMER, seasonJuly)
    }

    @Test
    fun testGameRoundSeasonMapping() {
        // Kolo 1 = Leden (Zima)
        assertEquals(Season.WINTER, SeasonManager.determineSeason(SeasonDateMode.GAME_ROUND, gameRound = 1))
        // Kolo 4 = Duben (Jaro)
        assertEquals(Season.SPRING, SeasonManager.determineSeason(SeasonDateMode.GAME_ROUND, gameRound = 4))
        // Kolo 7 = Červenec (Léto)
        assertEquals(Season.SUMMER, SeasonManager.determineSeason(SeasonDateMode.GAME_ROUND, gameRound = 7))
        // Kolo 10 = Říjen (Podzim)
        assertEquals(Season.AUTUMN, SeasonManager.determineSeason(SeasonDateMode.GAME_ROUND, gameRound = 10))
        // Kolo 13 = Leden 2. roku (Zima)
        assertEquals(Season.WINTER, SeasonManager.determineSeason(SeasonDateMode.GAME_ROUND, gameRound = 13))
    }

    @Test
    fun testFormattedSeasonDateLabels() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 8)
        }
        val realDateLabel = SeasonManager.getFormattedSeasonDate(SeasonDateMode.REAL_DATE, calendar = cal)
        assertEquals("8. listopadu", realDateLabel)

        val gameRoundLabel = SeasonManager.getFormattedSeasonDate(SeasonDateMode.GAME_ROUND, gameRound = 10)
        assertEquals("Herní kolo 10 (Říjen)", gameRoundLabel)
    }
}
