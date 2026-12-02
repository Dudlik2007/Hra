package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.data.GameRepository
import com.example.dopravce.engine.economy.CommercialEconomyEngine
import com.example.dopravce.model.*
import com.example.dopravce.story.StoryDialogOption
import com.example.dopravce.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CommercialRoutesTest {

    @Test
    fun `czech network pathfinder builds electrified ETCS corridor and mixed diesel path`() {
        val corridorPath = CzechCommercialNetwork.findRoutePath("praha_hl", "ostrava_hl")
        assertNotNull(corridorPath)
        assertTrue(corridorPath!!.isElectrified)
        assertTrue(corridorPath.requiresEtcs)
        assertEquals(TractionType.ELECTRIC, corridorPath.traction)
        assertTrue(corridorPath.totalDistanceKm in 320..420)
        assertTrue(corridorPath.nodeIds.contains("pardubice"))
        assertTrue(corridorPath.nodeIds.contains("olomouc"))

        val dieselBranch = CzechCommercialNetwork.findRoutePath("praha_hl", "trutnov")
        assertNotNull(dieselBranch)
        assertFalse(dieselBranch!!.isElectrified)
        assertEquals(TractionType.DIESEL, dieselBranch.traction)

        val viaVysocina = CzechCommercialNetwork.findRoutePath(
            startNodeId = "praha_hl",
            endNodeId = "brno",
            viaNodeIds = listOf("havlickuv_brod")
        )
        assertNotNull(viaVysocina)
        assertTrue(viaVysocina!!.nodeIds.contains("havlickuv_brod"))
    }

    @Test
    fun `czech network search finds authentic stations from dataset`() {
        val ostrava = CzechCommercialNetwork.searchNodes("Ostrava")
        assertTrue(ostrava.any { it.name == "Ostrava hl.n." })
        assertTrue(ostrava.any { it.name == "Ostrava-Svinov" })

        val sumperk = CzechCommercialNetwork.searchNodes("Šumperk")
        assertTrue(sumperk.any { it.name == "Šumperk" })

        val ceskyTesin = CzechCommercialNetwork.searchNodes("Český Těšín")
        assertTrue(ceskyTesin.any { it.name == "Český Těšín" })
    }

    @Test
    fun `commercial economy supports 0 to 180 percent pricing and elasticity`() {
        val path = CzechCommercialNetwork.findRoutePath("praha_hl", "brno")!!
        val state = GameState(currentRound = 1, reputation = 70, passengerSatisfaction = 80)

        val freePrice = CommercialEconomyEngine.computePriceFromPercent(path.referenceTicketPrice, 0)
        assertEquals(0.0, freePrice, 0.001)

        val highPrice = CommercialEconomyEngine.computePriceFromPercent(path.referenceTicketPrice, 180)
        assertTrue(highPrice > path.referenceTicketPrice)

        val estFree = CommercialEconomyEngine.estimateCommercialPlan(path, dailyPairs = 4, ticketPrice = 0.0, state = state)
        val estMarket = CommercialEconomyEngine.estimateCommercialPlan(path, dailyPairs = 4, ticketPrice = path.referenceTicketPrice, state = state)
        val estHigh = CommercialEconomyEngine.estimateCommercialPlan(path, dailyPairs = 4, ticketPrice = highPrice, state = state)

        assertEquals(0, estFree.priceRatioPercent)
        assertEquals(0L, estFree.estimatedTicketRevenue)
        assertTrue(estFree.expectedOccupancyPercent >= estMarket.expectedOccupancyPercent)
        assertTrue(estMarket.expectedOccupancyPercent > estHigh.expectedOccupancyPercent)
        assertEquals(180, estHigh.priceRatioPercent)
        assertTrue(estMarket.estimatedTicketRevenue > 0L)
    }

    @Test
    fun `commercial route launches from round 1 runs without subsidies and cancels free of charge`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = GameRepository(app)
        repo.clearSavedGame()

        val vm = GameViewModel(app)
        vm.startNewGame("Komerční Dopravce s.r.o.", rounds = 20, isEndless = false)
        // Dokončení Kola 0 na Drážním úřadě
        vm.advanceStory(
            StoryDialogOption(
                text = "Převzít licenci a vstoupit na trh",
                nextNodeId = "completed",
                grantsSafetyCert = true,
                grantsLicense = true,
                completesRound0 = true
            )
        )
        assertEquals(1, vm.gameState.value.currentRound)

        val path = CzechCommercialNetwork.findRoutePath("hradec", "trutnov")!!
        val moneyBeforeLaunch = vm.gameState.value.money

        val routeId = vm.launchCommercialRoute(
            path = path,
            customName = "Krkonošský Express",
            dailyPairs = 4,
            ticketPrice = path.referenceTicketPrice
        )
        assertNotNull(routeId)
        assertEquals(moneyBeforeLaunch, vm.gameState.value.money) // Žádná kauce

        val createdContract = vm.gameState.value.activeContracts.find { it.routeId == routeId }
        assertNotNull(createdContract)
        assertTrue(createdContract!!.isCommercial)
        assertEquals(0.0, createdContract.contractedSubsidyPerVlKm, 0.001)
        assertEquals(0L, createdContract.agreedCompensationPerRound)

        // Koupě motorové soupravy 814-914 a nábor strojvedoucího
        vm.buyTrain(TrainCatalog.SPEC_814_2)
        val trainId = vm.gameState.value.ownedTrains.first().id
        vm.hireDriver(
            DriverLicenseApplication(
                applicantName = "Jan Novák",
                ageOver20 = true,
                medicalCheckPassed = true,
                psychologicalExamPassed = true,
                technicalEducation = true,
                answeredQuestions = emptyMap(),
                qualifiedTractions = setOf(TractionType.DIESEL, TractionType.ELECTRIC),
                hasEtcsQualification = true
            )
        )
        vm.buyDiesel(500.0)
        vm.toggleTrainAssignment(routeId!!, trainId)

        // Spuštění kola -> ověření 0 Kč dotace a tržeb z jízdného
        vm.executeRound()
        val summary = vm.gameState.value.lastRoundSummary
        assertNotNull(summary)
        assertEquals(0L, summary!!.subsidyRevenue)
        assertTrue(summary.ticketRevenue > 0L)
        assertTrue(summary.passengersCarried > 0)
        assertTrue(vm.gameState.value.activeContracts.any { it.routeId == routeId })

        // Úprava ceny na 0 Kč (0 %) a ověření nulových tržeb v dalším kole
        vm.updateCommercialRoute(routeId, dailyPairs = 3, ticketPrice = 0.0)
        val updated = vm.gameState.value.activeContracts.find { it.routeId == routeId }!!
        assertEquals(0.0, updated.agreedTicketPrice, 0.001)
        assertEquals(6, vm.gameState.value.resolveRoute(routeId).dailyTrips)

        vm.executeRound()
        val freeSummary = vm.gameState.value.lastRoundSummary!!
        assertEquals(0L, freeSummary.subsidyRevenue)
        assertEquals(0L, freeSummary.ticketRevenue)
        assertTrue(freeSummary.passengersCarried > 0)

        // Persistence round-trip
        val loaded = repo.loadGameState()
        assertNotNull(loaded)
        assertTrue(loaded!!.customCommercialRoutes.any { it.id == routeId && it.name == "Krkonošský Express" })
        assertTrue(loaded.activeContracts.any { it.routeId == routeId && it.isCommercial && it.commercialNodeIds == path.nodeIds })

        // Bezplatné ukončení bez pokuty a ztráty reputace
        val moneyBeforeCancel = vm.gameState.value.money
        val repBeforeCancel = vm.gameState.value.reputation
        vm.cancelContract(routeId)

        assertEquals(moneyBeforeCancel, vm.gameState.value.money)
        assertEquals(repBeforeCancel, vm.gameState.value.reputation)
        assertNull(vm.gameState.value.activeContracts.find { it.routeId == routeId })
        assertFalse(vm.gameState.value.customCommercialRoutes.any { it.id == routeId })
    }
}
