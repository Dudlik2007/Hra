package com.example

import com.example.dopravce.model.*
import com.example.dopravce.model.route.TenderMarketConditions
import com.example.dopravce.model.route.TenderRequirements
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameEventSystemTest {

    @Test
    fun testCatalogContains18ValidEvents() {
        val events = EventCatalog.allEvents
        assertEquals("Katalog musí obsahovat přesně 18 herních událostí", 18, events.size)

        val uniqueIds = events.map { it.id }.toSet()
        assertEquals("Všechna ID událostí v katalogu musí být unikátní", 18, uniqueIds.size)

        for (event in events) {
            assertTrue("Událost '${event.id}' musí mít alespoň 3 možnosti řešení", event.options.size >= 3)
            assertTrue("Název události nesmí být prázdný", event.title.isNotBlank())
            assertTrue("Popis situace nesmí být prázdný", event.situation.isNotBlank())

            for (option in event.options) {
                assertTrue("Možnost v '${event.id}' musí mít název", option.optionTitle.isNotBlank())
                assertTrue("Možnost v '${event.id}' musí mít popis", option.description.isNotBlank())
                assertTrue("Možnost v '${event.id}' musí mít výsledný text", option.resultStoryText.isNotBlank())
                if (option.minigameType != null) {
                    assertNotNull(
                        "Možnost s minihrou v '${event.id}' musí mít definovaný failureOutcome",
                        option.failureOutcome
                    )
                    assertTrue(
                        "failureOutcome v '${event.id}' musí mít neprázdný text",
                        option.failureOutcome!!.resultStoryText.isNotBlank()
                    )
                }
            }
        }
    }

    @Test
    fun testAll5MinigameTypesAreWiredIntoEvents() {
        val wiredTypes = EventCatalog.allEvents
            .flatMap { it.options }
            .mapNotNull { it.minigameType }
            .toSet()

        assertEquals(
            "Všech 5 typů miniher musí být napojeno na možnosti v katalogu událostí",
            MinigameType.entries.toSet(),
            wiredTypes
        )
    }

    @Test
    fun testElectricTractionEventsAndFiltering() {
        val electricEvents = EventCatalog.allEvents.filter { it.requiredTraction == TractionType.ELECTRIC }
        assertEquals("Katalog musí obsahovat 4 události specifické pro elektrickou trakci", 4, electricEvents.size)

        val dieselRoute = RailwayRoute(
            id = "route_diesel_only",
            code = "Os 1",
            category = RouteCategory.SUBURBAN,
            name = "Lokálka",
            fromStation = "A",
            toStation = "B",
            distanceKm = 25,
            dailyTrips = 6,
            traction = TractionType.DIESEL,
            avgPassengerDemand = 100,
            requiredCapacity = 60,
            requiresLowFloor = false,
            subsidyPerVlKm = 120.0,
            ticketPrice = 35.0,
            description = "Diesel"
        )
        val dieselContract = ActiveContract(
            routeId = dieselRoute.id,
            contractRoundsLeft = 10,
            contractRoundsTotal = 10,
            contractedSubsidyPerVlKm = 120.0,
            agreedCompensationPerRound = 50_000L,
            agreedTicketPrice = 35.0,
            requirements = TenderRequirements(dailyTrainPairs = 3, requiredCapacityPerTrain = 60, requiredTraction = TractionType.DIESEL),
            marketConditions = TenderMarketConditions(40, 80, 90, 1)
        )

        // Zkusíme 30krát vybrat událost pouze s dieselovým kontraktem -> nikdy nesmí padnout elektrická
        repeat(30) { seed ->
            val selection = EventCatalog.selectEligibleEvent(
                currentRound = 10 + seed,
                activeContracts = listOf(dieselContract),
                allRoutes = listOf(dieselRoute),
                eventCooldowns = emptyMap(),
                random = Random(seed)
            )
            assertNotNull(selection)
            assertNotEquals(
                "Dieselový dopravce nesmí dostat čistě elektrickou událost",
                TractionType.ELECTRIC,
                selection!!.first.requiredTraction
            )
        }
    }

    @Test
    fun testAdaptiveTriggerProbabilityIncreasesWithDryStreakAndContracts() {
        val pDry0 = EventCatalog.calculateAdaptiveTriggerProbability(roundsSinceLastEvent = 0, activeContractsCount = 1)
        val pDry1 = EventCatalog.calculateAdaptiveTriggerProbability(roundsSinceLastEvent = 1, activeContractsCount = 1)
        val pDry2 = EventCatalog.calculateAdaptiveTriggerProbability(roundsSinceLastEvent = 2, activeContractsCount = 1)
        val pDry5 = EventCatalog.calculateAdaptiveTriggerProbability(roundsSinceLastEvent = 5, activeContractsCount = 4)

        assertTrue(pDry0 in 10..95)
        assertTrue("Pravděpodobnost musí růst po kole bez události", pDry1 > pDry0)
        assertTrue("Pravděpodobnost musí dále růst", pDry2 > pDry1)
        assertTrue("Maximální strop nesmí přesáhnout 95 %", pDry5 <= 95)
    }

    @Test
    fun testEventOptionResolveOutcomeSuccessAndFailure() {
        val option = EventOption(
            optionTitle = "Zásah minihrou",
            description = "Popis",
            moneyChange = 25_000L,
            reputationChange = 4,
            satisfactionChange = 5,
            resultStoryText = "Úspěšný text",
            minigameType = MinigameType.SHUNTING_PUZZLE,
            failureOutcome = EventOutcome(
                moneyChange = -60_000L,
                reputationChange = -6,
                satisfactionChange = -7,
                resultStoryText = "Neúspěšný text"
            )
        )

        val success = option.resolveOutcome(minigameSucceeded = true)
        assertEquals(25_000L, success.moneyChange)
        assertEquals(4, success.reputationChange)
        assertEquals(5, success.satisfactionChange)
        assertEquals("Úspěšný text", success.resultStoryText)

        val failure = option.resolveOutcome(minigameSucceeded = false)
        assertEquals(-60_000L, failure.moneyChange)
        assertEquals(-6, failure.reputationChange)
        assertEquals(-7, failure.satisfactionChange)
        assertEquals("Neúspěšný text", failure.resultStoryText)
    }

    @Test
    fun testShuntingPuzzleScenariosAreSolvableWithinMoveLimit() {
        // Scénář 1: ev_pantograph_tear (trackA=[bad,2,3], trackB=[4], trackC=[])
        var p1 = MinigameScenarios.createShuntingPuzzle("ev_pantograph_tear")
        p1 = p1.pullToHeadshunt(ShuntingTrack.TRACK_A)
            .pullToHeadshunt(ShuntingTrack.TRACK_A)
            .pushFromHeadshunt(ShuntingTrack.TRACK_B)
            .pushFromHeadshunt(ShuntingTrack.TRACK_B)
            .pullToHeadshunt(ShuntingTrack.TRACK_A)
            .pushFromHeadshunt(ShuntingTrack.TRACK_C)
        assertTrue("Pantograph shunting musí být vyřešen", p1.isSolved)
        assertFalse(p1.isOutOfMoves)

        // Scénář 3: ev_810_breakdown (trackA=[bad,2], trackB=[3,4], trackC=[])
        var p3 = MinigameScenarios.createShuntingPuzzle("ev_810_breakdown")
        p3 = p3.pullToHeadshunt(ShuntingTrack.TRACK_A)
            .pushFromHeadshunt(ShuntingTrack.TRACK_B)
            .pullToHeadshunt(ShuntingTrack.TRACK_A)
            .pushFromHeadshunt(ShuntingTrack.TRACK_C)
        assertTrue("810 shunting musí být vyřešen", p3.isSolved)
        assertFalse(p3.isOutOfMoves)
    }

    @Test
    fun testRoutingAndDiagnosticsAndCompositionEngines() {
        // 1. Routing: ev_voltage_diversion cílí na Kolej 4 (index 3): V1=DIV, V3=DIV, V4=STR
        val routing = MinigameScenarios.createRoutingScenario("ev_voltage_diversion")
        assertFalse(routing.isPathValidAndSafe)
        val solvedRouting = routing.copy(
            switches = routing.switches.map {
                when (it.id) {
                    "V1" -> it.copy(position = SwitchPosition.DIVERGING)
                    "V3" -> it.copy(position = SwitchPosition.DIVERGING)
                    "V4" -> it.copy(position = SwitchPosition.STRAIGHT)
                    else -> it
                }
            }
        )
        assertTrue("Odklon přes výhybky na K4 musí být platný", solvedRouting.isPathValidAndSafe)

        // 2. Diagnostics: všechny vyžadované kroky musí být v actionChoices a existuje přesně 1 vadný uzel
        listOf("ev_substation_outage", "ev_converter_fault", "ev_spare_parts_shortage").forEach { id ->
            val diag = MinigameScenarios.createDiagnosticsScenario(id)
            assertEquals(1, diag.subsystems.count { it.isFaulty })
            assertTrue(diag.actionChoices.containsAll(diag.requiredSequence))
        }

        // 3. Composition: ověření kapacity, trakce i neplatných kombinací
        val comp = MinigameScenarios.createCompositionScenario("ev_festival_rush", route = null)
        // Default při route == null je DIESEL (min 220 míst)
        assertFalse(comp.evaluateConsist(emptyList()).first)
        // Pouze vůz bez lokomotivy -> chyba
        assertFalse(comp.evaluateConsist(listOf(TrainCatalog.SPEC_BDMTEEO294.id)).first)
        // Elektrická lokomotiva na dieselovém scénáři -> chyba
        assertFalse(comp.evaluateConsist(listOf(TrainCatalog.SPEC_193.id, TrainCatalog.SPEC_BDMTEE.id)).first)
        // 754 (0) + 2x Bdmtee 294 (136 + 136 = 272 >= 220) -> úspěch!
        assertTrue(
            comp.evaluateConsist(
                listOf(TrainCatalog.SPEC_754.id, TrainCatalog.SPEC_BDMTEEO294.id, TrainCatalog.SPEC_BDMTEEO294.id)
            ).first
        )

        // 4. Braking aspects
        val braking = MinigameScenarios.createBrakingScenario("ev_snow_calamity")
        assertEquals(SignalAspect.GREEN, braking.aspectAtDistance(10f))
        assertEquals(SignalAspect.YELLOW, braking.aspectAtDistance(100f))
        assertEquals(SignalAspect.LIMIT_40, braking.aspectAtDistance(220f))
        assertEquals(SignalAspect.RED, braking.aspectAtDistance(340f))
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
