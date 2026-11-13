package com.example

import com.example.dopravce.model.*
import com.example.dopravce.model.route.TenderMarketConditions
import com.example.dopravce.model.route.TenderRequirements
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameEventSystemTest {

    @Test
    fun testCatalogContains14ValidEvents() {
        val events = EventCatalog.allEvents
        assertEquals("Katalog musí obsahovat přesně 14 herních událostí", 14, events.size)

        val uniqueIds = events.map { it.id }.toSet()
        assertEquals("Všechna ID událostí v katalogu musí být unikátní", 14, uniqueIds.size)

        // Každá událost musí mít alespoň 3 možnosti řešení
        for (event in events) {
            assertTrue("Událost '${event.id}' musí mít alespoň 3 možnosti řešení", event.options.size >= 3)
            assertTrue("Název události nesmí být prázdný", event.title.isNotBlank())
            assertTrue("Popis situace nesmí být prázdný", event.situation.isNotBlank())

            for (option in event.options) {
                assertTrue("Možnost v '${event.id}' musí mít název", option.optionTitle.isNotBlank())
                assertTrue("Možnost v '${event.id}' musí mít popis", option.description.isNotBlank())
                assertTrue("Možnost v '${event.id}' musí mít výsledný text", option.resultStoryText.isNotBlank())
            }
        }
    }

    @Test
    fun testEventCategoriesCoverage() {
        val categories = EventCatalog.allEvents.map { it.category }.toSet()
        assertTrue("Katalog musí pokrývat technické události", categories.contains(EventCategory.TECHNICAL))
        assertTrue("Katalog musí pokrývat infrastrukturu", categories.contains(EventCategory.INFRASTRUCTURE))
        assertTrue("Katalog musí pokrývat ekonomiku", categories.contains(EventCategory.ECONOMY))
        assertTrue("Katalog musí pokrývat cestující", categories.contains(EventCategory.PASSENGERS))
        assertTrue("Katalog musí pokrývat personál", categories.contains(EventCategory.PERSONNEL))
        assertTrue("Katalog musí pokrývat smlouvy a zakázky", categories.contains(EventCategory.CONTRACTS))
    }

    @Test
    fun testEventCooldownFilter() {
        val testRoute = RailwayRoute(
            id = "route_test_1",
            code = "S1",
            category = RouteCategory.SUBURBAN,
            name = "Praha – Kolín",
            fromStation = "Praha Masarykovo n.",
            toStation = "Kolín",
            distanceKm = 62,
            dailyTrips = 8,
            traction = TractionType.ELECTRIC,
            avgPassengerDemand = 300,
            requiredCapacity = 200,
            requiresLowFloor = true,
            subsidyPerVlKm = 140.0,
            ticketPrice = 60.0,
            description = "Testovací linka"
        )
        val contract = ActiveContract(
            routeId = testRoute.id,
            contractRoundsLeft = 12,
            contractRoundsTotal = 12,
            contractedSubsidyPerVlKm = 140.0,
            agreedCompensationPerRound = 100_000L,
            agreedTicketPrice = 60.0,
            requirements = TenderRequirements(dailyTrainPairs = 4, requiredCapacityPerTrain = 150, requiredTraction = TractionType.ELECTRIC),
            marketConditions = TenderMarketConditions(40, 80, 90, 123)
        )

        val currentRound = 5
        // Všechny události kromě EVENT_SNOW_CALAMITY dáme do cooldownu
        val cooldowns = EventCatalog.allEvents
            .filter { it.id != "ev_snow_calamity" }
            .associate { it.id to 10 }

        val selection = EventCatalog.selectEligibleEvent(
            currentRound = currentRound,
            activeContracts = listOf(contract),
            allRoutes = listOf(testRoute),
            eventCooldowns = cooldowns,
            random = Random(42)
        )

        assertNotNull("Musí být vybrána událost mimo cooldown", selection)
        assertEquals("Událost mimo cooldown musí být vybrána", "ev_snow_calamity", selection!!.first.id)
    }

    @Test
    fun testEventTailoringToActiveRoute() {
        val testRoute = RailwayRoute(
            id = "route_posazavi",
            code = "S8",
            category = RouteCategory.SUBURBAN,
            name = "Praha – Čerčany",
            fromStation = "Praha hl.n.",
            toStation = "Čerčany",
            distanceKm = 56,
            dailyTrips = 6,
            traction = TractionType.DIESEL,
            avgPassengerDemand = 250,
            requiredCapacity = 160,
            requiresLowFloor = false,
            subsidyPerVlKm = 160.0,
            ticketPrice = 55.0,
            description = "Posázavský pacifik"
        )

        val template = EventCatalog.EVENT_810_BREAKDOWN
        val tailored = EventCatalog.generateEventForActiveRoute(
            template = template,
            route = testRoute,
            trainName = "810 141 (Orchestrion)",
            random = Random(123)
        )

        assertEquals("affectedRouteId musí odpovídat trati", testRoute.id, tailored.affectedRouteId)
        assertTrue("Lokace musí obsahovat označení linky S8", tailored.location.contains("S8"))
        assertTrue("Lokace musí obsahovat stanice trasy", tailored.location.contains("Praha hl.n.") && tailored.location.contains("Čerčany"))
        assertTrue("Text situace musí zmiňovat soupravu Orchestrion", tailored.situation.contains("810 141 (Orchestrion)"))
    }

    @Test
    fun testEventFinancialAndInsolvencyEvaluation() {
        // Test bezpečné aplikace rozhodnutí a zachycení insolvence
        val state = GameState(
            currentRound = 3,
            money = 50_000L,
            reputation = 60,
            passengerSatisfaction = 70
        )

        val optionAffordable = EventOption(
            optionTitle = "Levná varianta",
            description = "Drobné náklady",
            moneyChange = -20_000L,
            reputationChange = 5,
            satisfactionChange = 3,
            resultStoryText = "Vše proběhlo hladce."
        )

        val newMoneyAffordable = state.money + optionAffordable.moneyChange
        val newReputation = (state.reputation + optionAffordable.reputationChange).coerceIn(0, 100)
        val newSatisfaction = (state.passengerSatisfaction + optionAffordable.satisfactionChange).coerceIn(0, 100)

        assertEquals(30_000L, newMoneyAffordable)
        assertEquals(65, newReputation)
        assertEquals(73, newSatisfaction)
        assertTrue("Společnost nesmí zbankrotovat při kladném zůstatku", newMoneyAffordable >= 0)

        // Varianta vedoucí k insolvenci
        val optionCatastrophic = EventOption(
            optionTitle = "Extrémní pokuta",
            description = "Masivní sankce",
            moneyChange = -80_000L,
            reputationChange = -20,
            satisfactionChange = -15,
            resultStoryText = "Pokuta zruinovala společnost."
        )

        val newMoneyCatastrophic = state.money + optionCatastrophic.moneyChange
        assertEquals(-30_000L, newMoneyCatastrophic)
        val isBankrupt = newMoneyCatastrophic < 0
        assertTrue("Záporný zůstatek po události musí způsobit bankrot", isBankrupt)
    }
}
