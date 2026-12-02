package com.example

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.games.PlayGamesManager
import com.example.dopravce.model.*
import com.example.dopravce.viewmodel.GameViewModel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AchievementsAndPlayGamesTest {

    @Test
    fun `all 28 achievements have unique ids, play games resources and valid metadata`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val all = AchievementCatalog.allAchievements

        assertEquals(28, all.size)
        assertEquals(all.size, all.map { it.id }.distinct().size)

        all.forEach { ach ->
            assertTrue("Title nesmí být prázdný pro ${ach.id}", ach.title.isNotBlank())
            assertTrue("Description nesmí být prázdný pro ${ach.id}", ach.description.isNotBlank())
            assertTrue("Play Games string res ID musí existovat pro ${ach.id}", ach.playGamesStringResId != 0)
            // Verify resource resolves cleanly in Android resources without throwing
            val resolved = context.getString(ach.playGamesStringResId)
            assertNotNull(resolved)
            assertNotNull(AchievementCatalog.getIconForAchievement(ach.id))
        }
    }

    @Test
    fun `new fleet, operation, finance and career achievements unlock correctly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as Application)

        val trains = listOf(
            OwnedTrainUnit(
                id = "u1", specId = TrainCatalog.SPEC_193.id, customName = "Vectron MS",
                attachedCarIds = listOf("u2", "u3"), hasEtcs = true, hasWifi = true
            ),
            OwnedTrainUnit(id = "u2", specId = TrainCatalog.SPEC_BDMTEEO294.id, customName = "Patro 1", hasWifi = true),
            OwnedTrainUnit(id = "u3", specId = TrainCatalog.SPEC_BMZ.id, customName = "Bmz 1", hasWifi = true),
            OwnedTrainUnit(id = "u4", specId = TrainCatalog.SPEC_640P.id, customName = "Panter 1", hasEtcs = true, hasWifi = true),
            OwnedTrainUnit(id = "u5", specId = TrainCatalog.SPEC_847.id, customName = "Fox 1", hasEtcs = true, hasWifi = true),
            OwnedTrainUnit(id = "u6", specId = TrainCatalog.SPEC_192.id, customName = "Smartron 1", hasEtcs = true),
            OwnedTrainUnit(id = "u7", specId = TrainCatalog.SPEC_383.id, customName = "Vectron 383", hasEtcs = true)
        )

        val drivers = (1..6).map {
            TrainDriver(
                id = "d$it",
                name = "Strojvedoucí $it",
                licenseNumber = "CZ-DRV-$it",
                salaryPerRound = 15000L,
                qualifiedTractions = setOf(TractionType.DIESEL, TractionType.ELECTRIC),
                hasEtcsQualification = true
            )
        }
        val conductors = (1..4).map {
            TrainConductor(id = "c$it", name = "Vlakvedoucí $it", salaryPerRound = 9000L, role = ConductorRole.VLAKVEDOUCI)
        }

        val contracts = (1..6).map { idx ->
            ActiveContract(
                routeId = RouteCatalog.allRoutes[idx % RouteCatalog.allRoutes.size].id,
                assignedTrainUnitIds = emptyList(),
                contractRoundsLeft = 5,
                contractRoundsTotal = 5,
                contractedSubsidyPerVlKm = 80.0
            )
        }

        val state = GameState(
            currentRound = 50,
            isEndlessMode = true,
            money = 3_500_000L,
            passengerSatisfaction = 91,
            totalPassengersAllTime = 55_000L,
            ownedTrains = trains,
            drivers = drivers,
            conductors = conductors,
            activeContracts = contracts,
            activeLoans = emptyList(),
            lastRoundSummary = RoundSummary(
                roundNumber = 50,
                ticketRevenue = 600_000L,
                subsidyRevenue = 200_000L,
                fuelCost = 100_000L,
                szTrackCost = 80_000L,
                maintenanceCost = 50_000L,
                personnelCost = 120_000L,
                loanRepayments = 0L,
                penalties = 0L,
                qualityBonuses = 0L,
                netProfit = 350_000L,
                passengersCarried = 4000,
                punctualityPercent = 98,
                summaryNarrative = "Skvělé kolo"
            )
        )

        val evaluated = vm.checkAchievements(state)
        val unlocked = evaluated.unlockedAchievementIds

        assertTrue(unlocked.contains(AchievementCatalog.ACH_FLEET_5.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_COMPOSED_TRAIN.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_ELECTRIC.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_LOW_FLOOR_FLEET.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_VECTRON_FLAGSHIP.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_PASS_50K.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_SATISFACTION_90.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_PROFIT_300K.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_DEBT_FREE_BARON.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_WEALTH_10M.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_WIFI_FLEET_5.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_ETCS_FLEET_5.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_ROUTES_3.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_ROUTES_6.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_CREW_10.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_VETERAN.id))
        assertTrue(unlocked.contains(AchievementCatalog.ACH_ENDLESS_50.id))
        assertEquals(100, evaluated.passengerSatisfaction) // capped cleanly at 100
    }

    @Test
    fun `progress calculation reports max when already unlocked even if conditions later change`() {
        val state = GameState(
            passengerSatisfaction = 60,
            unlockedAchievementIds = setOf(AchievementCatalog.ACH_SATISFACTION_90.id)
        )
        val progress = AchievementCatalog.calculateProgress(AchievementCatalog.ACH_SATISFACTION_90, state)
        assertEquals(90L, progress.first)
        assertEquals(90L, progress.second)
    }

    @Test
    fun `play games manager handles configured project id safely in offline robolectric runtime`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        PlayGamesManager.initialize(context)
        assertTrue(PlayGamesManager.isConfigured.value)
        assertFalse(PlayGamesManager.isSdkAvailable.value)
        assertFalse(PlayGamesManager.isSignedIn.value)
        PlayGamesManager.checkAuthentication(activity, setOf(AchievementCatalog.ACH_BUY_810.id))
        assertFalse(PlayGamesManager.isSignedIn.value)

        var fallbackMessage: String? = null
        PlayGamesManager.launchAchievementsUi(
            activity = activity,
            onIntentReady = { fail("Nemělo by spustit Intent bez přihlášení hráče") },
            onFallback = { fallbackMessage = it }
        )
        assertNotNull(fallbackMessage)
        assertEquals(0, PlayGamesManager.syncUnlockedAchievements(activity, setOf(AchievementCatalog.ACH_BUY_810.id)))
    }

    @Test
    fun `veteran achievement aligns with 36 round standard campaign`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as Application)

        val midState = GameState(currentRound = 26, maxRounds = 36, money = 500_000L, isGameOver = false)
        assertFalse(vm.checkAchievements(midState).unlockedAchievementIds.contains(AchievementCatalog.ACH_VETERAN.id))

        val completedStandardState = GameState(
            currentRound = 37,
            maxRounds = 36,
            gameModeRounds = 36,
            money = 500_000L,
            isGameOver = true
        )
        assertTrue(vm.checkAchievements(completedStandardState).unlockedAchievementIds.contains(AchievementCatalog.ACH_VETERAN.id))
    }
}
