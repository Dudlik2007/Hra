package com.example

import com.example.dopravce.engine.economy.CommercialEconomyEngine
import com.example.dopravce.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommercialEconomyAndNetworkUnitTest {

    @Test
    fun `czech network pathfinder builds electrified ETCS corridor diesel branch and via route`() {
        val corridorPath = CzechCommercialNetwork.findRoutePath("praha_hl", "ostrava_hl")
        assertNotNull(corridorPath)
        assertTrue(corridorPath!!.isElectrified)
        assertTrue(corridorPath.requiresEtcs)
        assertEquals(TractionType.ELECTRIC, corridorPath.traction)
        assertTrue(corridorPath.totalDistanceKm in 320..420)
        assertTrue(corridorPath.nodeIds.contains("pardubice"))
        assertTrue(corridorPath.nodeIds.contains("olomouc"))

        val dieselBranch = CzechCommercialNetwork.findRoutePath("hradec", "trutnov")
        assertNotNull(dieselBranch)
        assertFalse(dieselBranch!!.isElectrified)
        assertFalse(dieselBranch.requiresEtcs)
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
    fun `czech network search finds authentic passenger stations and skips non-passenger noise`() {
        val ostrava = CzechCommercialNetwork.searchNodes("Ostrava")
        assertTrue(ostrava.any { it.name == "Ostrava hl.n." })
        assertTrue(ostrava.any { it.name == "Ostrava-Svinov" })
        assertFalse(ostrava.any { it.name.contains("vlečka", ignoreCase = true) })

        val sumperk = CzechCommercialNetwork.searchNodes("Šumperk")
        assertTrue(sumperk.any { it.name == "Šumperk" })

        val ceskyTesin = CzechCommercialNetwork.searchNodes("Český Těšín")
        assertTrue(ceskyTesin.any { it.name == "Český Těšín" })
    }

    @Test
    fun `commercial economy supports 0 to 180 percent pricing elasticity and zero-subsidy simulation`() {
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

        // Ověření vytvořené trasy a přímé simulace kola bez dotací
        val route = CzechCommercialNetwork.createCommercialRoute(
            path = path,
            routeId = "comm_test1234",
            code = "KM1",
            customName = "Moravský Express",
            dailyPairs = 4,
            ticketPrice = path.referenceTicketPrice
        )
        assertEquals(0.0, route.subsidyPerVlKm, 0.001)
        assertEquals(1, route.unlockRound)
        assertEquals(8, route.dailyTrips)

        val contract = ActiveContract(
            routeId = route.id,
            contractRoundsLeft = 999,
            contractedSubsidyPerVlKm = 0.0,
            agreedTicketPrice = path.referenceTicketPrice,
            agreedCompensationPerRound = 0L,
            isCommercial = true,
            commercialNodeIds = path.nodeIds
        )

        val stateWithCustom = state.copy(customCommercialRoutes = listOf(route))
        assertEquals("Moravský Express", stateWithCustom.resolveRoute(route.id).name)

        val outcomePaid = CommercialEconomyEngine.simulateCommercialRound(
            route = route,
            contract = contract,
            avgSeatsPerTrain = 200,
            state = stateWithCustom,
            serviceBonusPercent = 0,
            serviceSatisfactionBonus = 0,
            conductorRevenueBonusPercent = 0
        )
        assertTrue(outcomePaid.passengersCarried > 0)
        assertTrue(outcomePaid.ticketRevenue > 0L)

        val outcomeFree = CommercialEconomyEngine.simulateCommercialRound(
            route = route,
            contract = contract.copy(agreedTicketPrice = 0.0),
            avgSeatsPerTrain = 200,
            state = stateWithCustom,
            serviceBonusPercent = 15,
            serviceSatisfactionBonus = 5,
            conductorRevenueBonusPercent = 5
        )
        assertTrue(outcomeFree.passengersCarried >= outcomePaid.passengersCarried)
        assertEquals(0L, outcomeFree.ticketRevenue)
    }
}
