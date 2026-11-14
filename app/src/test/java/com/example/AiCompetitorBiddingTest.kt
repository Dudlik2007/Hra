package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.data.GameRepository
import com.example.dopravce.engine.economy.AiBidDecision
import com.example.dopravce.engine.economy.AiCarrierBiddingEngine
import com.example.dopravce.engine.economy.InfrastructureCostCalculator
import com.example.dopravce.engine.economy.TenderEvaluationEngine
import com.example.dopravce.model.*
import com.example.dopravce.model.route.*
import com.example.dopravce.viewmodel.GameViewModel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AiCompetitorBiddingTest {

    private fun defaultStates() = AiCarrierProfileCatalog.createInitialAiStates()

    @Test
    fun testA_ProfitableContractProducesCompetitiveRationalBids() {
        val route = RouteCatalog.ROUTE_S11
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 1)
        val decisions = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
            tender = tender,
            route = route,
            aiStates = defaultStates()
        )
        val accepted = decisions.filterIsInstance<AiBidDecision.Accepted>()
        assertTrue("Na výnosnou regionální linku musí podat nabídku více AI dopravců", accepted.size >= 3)

        accepted.forEach { d ->
            assertTrue("Čistý očekávaný zisk AI ${d.bid.carrierName} musí být kladný", d.breakdown.expectedNetProfit > 0L)
            assertTrue("Požadovaná kompenzace musí pokrýt minimální hotovostní dno", d.breakdown.requestedCompensation >= 25_000L)
            assertTrue("Náklady musí obsahovat SŽ, energie, četu, údržbu, odpisy i prázdné km",
                d.breakdown.trackCost > 0 && d.breakdown.energyCost > 0 &&
                    d.breakdown.crewCost > 0 && d.breakdown.maintenanceCost > 0 &&
                    d.breakdown.depreciationCost > 0 && d.breakdown.emptyKmCost > 0
            )
        }
    }

    @Test
    fun testB_LossMakingContractIsRejectedByRationalAIs() {
        // Uměle ztrátová zakázka: nízká poptávka, nízký dotační strop objednatele, dlouhá neekonomická trať s velkou kapacitou
        val lossRoute = RailwayRoute(
            id = "route_loss_test",
            code = "S99",
            category = RouteCategory.SUBURBAN,
            name = "Odlehlá horská lokálka (Ztrátová)",
            fromStation = "Horní Lhota",
            toStation = "Dolní Dvůr",
            distanceKm = 95,
            dailyTrips = 8,
            traction = TractionType.DIESEL,
            avgPassengerDemand = 10,
            requiredCapacity = 160,
            requiresLowFloor = false,
            requiresEtcs = false,
            subsidyPerVlKm = 18.0, // Objednatel nabízí nereálně nízkou dotaci ~18 Kč/vlkm
            ticketPrice = 30.0,
            description = "Testovací ztrátová zakázka"
        )
        val tender = TenderEvaluationEngine.generateTenderForRoute(lossRoute, round = 2).let {
            it.copy(
                marketConditions = it.marketConditions.copy(
                    minOccupancyPercent = 8,
                    maxOccupancyPercent = 16
                )
            )
        }
        val decisions = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
            tender = tender,
            route = lossRoute,
            aiStates = defaultStates()
        )
        val accepted = decisions.filterIsInstance<AiBidDecision.Accepted>()
        val rejected = decisions.filterIsInstance<AiBidDecision.Rejected>()

        assertEquals("Racionální AI dopravci nesmí podat nabídku na hluboce ztrátovou zakázku", 0, accepted.size)
        assertEquals("Všichni dopravci musí zakázku odmítnout", CarrierCatalog.FICTIONAL_COMPETITORS.size, rejected.size)
    }

    @Test
    fun testC_StrongCompetitionReducesMarginWithoutDumping() {
        val route = RouteCatalog.ROUTE_R16
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 6)

        val lowComp = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
            tender = tender,
            route = route,
            aiStates = defaultStates(),
            market = AiMarketEnvironment(strongCompetitionBias = 0.0)
        ).filterIsInstance<AiBidDecision.Accepted>().associateBy { it.bid.carrierId }

        val highComp = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
            tender = tender,
            route = route,
            aiStates = defaultStates(),
            market = AiMarketEnvironment(strongCompetitionBias = 1.0)
        ).filterIsInstance<AiBidDecision.Accepted>().associateBy { it.bid.carrierId }

        assertTrue("Musí být porovnatelní uchazeči", lowComp.isNotEmpty() && highComp.isNotEmpty())
        highComp.forEach { (id, highDec) ->
            val lowDec = lowComp[id]
            if (lowDec != null) {
                val profile = AiCarrierProfileCatalog.getProfile(id)!!
                assertTrue(
                    "Silná konkurence nesmí zvýšit marži oproti klidnému trhu ($id)",
                    highDec.breakdown.chosenMargin <= lowDec.breakdown.chosenMargin + 1e-6
                )
                assertTrue(
                    "Ani při silné konkurenci nesmí marže klesnout pod racionální minimum ($id)",
                    highDec.breakdown.chosenMargin >= profile.minMargin - 1e-6
                )
                val grossRev = highDec.breakdown.estimatedTicketRevenue + highDec.breakdown.requestedCompensation
                assertTrue(
                    "Tržby + dotace musí krýt mezní hotovostní náklady ($id)",
                    grossRev >= highDec.breakdown.marginalCashCost
                )
            }
        }
    }

    @Test
    fun testD_CapacityShortageRaisesPricesOrCausesRejection() {
        val route = RouteCatalog.ROUTE_S20
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 3)
        val states = defaultStates()
        val bjCarrier = CarrierCatalog.FICTIONAL_COMPETITORS.first { it.id == "carrier_bj" }
        val bjProfile = AiCarrierProfileCatalog.getProfile("carrier_bj")!!

        // Dostatečná kapacita
        val ampleState = states["carrier_bj"]!!.copy(fleetSize = 40, cash = 35_000_000L)
        val ampleDecision = AiCarrierBiddingEngine.evaluateCarrierBid(
            bjCarrier, bjProfile, ampleState, tender, route, AiMarketEnvironment()
        ) as AiBidDecision.Accepted

        // Napjatá kapacita: vyžaduje pořízení posil a naráží na vytížení flotily
        val tightState = states["carrier_bj"]!!.copy(fleetSize = 18, cash = 35_000_000L)
        val tightDecision = AiCarrierBiddingEngine.evaluateCarrierBid(
            bjCarrier, bjProfile, tightState, tender, route, AiMarketEnvironment()
        ) as AiBidDecision.Accepted

        assertTrue(
            "Při nedostatku volné kapacity musí být požadovaná kompenzace vyšší než při přebytku souprav",
            tightDecision.breakdown.requestedCompensation > ampleDecision.breakdown.requestedCompensation
        )
        assertTrue(
            "Při nedostatku kapacity musí růst i cílená marže",
            tightDecision.breakdown.chosenMargin > ampleDecision.breakdown.chosenMargin
        )

        // Kritický nedostatek vozidel + omezená hotovost -> AI musí tendr odmítnout
        val severeShortageDecision = AiCarrierBiddingEngine.evaluateCarrierBid(
            bjCarrier,
            bjProfile,
            states["carrier_bj"]!!.copy(fleetSize = 10, cash = 1_000_000L),
            tender,
            route,
            AiMarketEnvironment(fleetCapacityMultiplier = 0.50)
        )
        assertTrue(
            "Při kritickém nedostatku vozidel a peněz na posily musí AI zakázku odmítnout",
            severeShortageDecision is AiBidDecision.Rejected
        )
    }

    @Test
    fun testE_FinancialTroublesAndBankruptcyRules() {
        val route = RouteCatalog.ROUTE_R8
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 5)
        val carrier = CarrierCatalog.FICTIONAL_COMPETITORS.first { it.id == "carrier_bj" }
        val profile = AiCarrierProfileCatalog.getProfile("carrier_bj")!!
        val healthy = defaultStates()["carrier_bj"]!!

        val healthyDec = AiCarrierBiddingEngine.evaluateCarrierBid(
            carrier, profile, healthy, tender, route
        ) as AiBidDecision.Accepted

        // Finanční tíseň: 3 ztrátová kola za sebou, nízká hotovost
        val distressed = healthy.copy(cash = 4_800_000L, consecutiveLossRounds = 3)
        val distressedDec = AiCarrierBiddingEngine.evaluateCarrierBid(
            carrier, profile, distressed, tender, route, AiMarketEnvironment(priceWarIntensity = 0.8)
        )
        if (distressedDec is AiBidDecision.Accepted) {
            assertTrue(
                "AI ve finančních problémech nesmí podstřelit bezpečnou obrannou marži",
                distressedDec.breakdown.chosenMargin > healthyDec.breakdown.chosenMargin
            )
        } else {
            assertTrue(distressedDec is AiBidDecision.Rejected)
        }

        // Bankrot AI -> odmítnuto při podání i vyřazeno komisí
        val bankrupt = healthy.copy(cash = -300_000L, isBankrupt = true)
        val bankruptDec = AiCarrierBiddingEngine.evaluateCarrierBid(carrier, profile, bankrupt, tender, route)
        assertTrue("Bankrotující AI nesmí soutěžit", bankruptDec is AiBidDecision.Rejected)

        val fakeBankruptBid = TenderBid(
            id = "b_bankrupt", tenderId = tender.id, carrierId = carrier.id, carrierName = carrier.name,
            requestedCompensationPerRound = 100_000L, ticketPrice = 150.0, plannedTrainSetsCount = 2, carsPerSet = 3,
            roundSubmitted = 5, isPlayerBid = false
        )
        val eval = TenderEvaluationEngine.evaluateTenderComprehensively(
            tender = tender,
            route = route,
            allBids = listOf(fakeBankruptBid),
            playerState = GameState(hasTransportLicense = true, money = 2_000_000L),
            aiStates = mapOf(carrier.id to bankrupt)
        )
        assertTrue("Insolventní AI nabídka musí být symetricky vyřazena", eval.ineligibleBids.any { it.bid.id == fakeBankruptBid.id })
    }

    @Test
    fun testF_LongDistanceEmptyKmAndCycleBurden() {
        val shortRoute = RouteCatalog.ROUTE_S11
        val longRoute = RouteCatalog.ROUTE_EX1
        val shortTender = TenderEvaluationEngine.generateTenderForRoute(shortRoute, round = 1)
        val longTender = TenderEvaluationEngine.generateTenderForRoute(longRoute, round = 10)
        val carrier = CarrierCatalog.FICTIONAL_COMPETITORS.first { it.id == "carrier_nd" }
        val profile = AiCarrierProfileCatalog.getProfile("carrier_nd")!!
        val ndState = defaultStates()["carrier_nd"]!!

        val shortDec = AiCarrierBiddingEngine.evaluateCarrierBid(carrier, profile, ndState, shortTender, shortRoute) as AiBidDecision.Accepted
        val longDec = AiCarrierBiddingEngine.evaluateCarrierBid(carrier, profile, ndState, longTender, longRoute) as AiBidDecision.Accepted

        assertTrue("Dálková trať musí mít delší oběhový čas", longDec.breakdown.cycleMinutes > shortDec.breakdown.cycleMinutes)
        assertTrue("Dálková trať musí mít více prázdných přístavných km", longDec.breakdown.emptyKm > shortDec.breakdown.emptyKm)
        assertTrue("Dálková trať musí mít nenulovou časovou rezervu oběhu", longDec.breakdown.cycleBurdenCost > shortDec.breakdown.cycleBurdenCost)
        assertTrue("Malý regionální dopravce HŠD musí dálkovou trať Ex1 odmítnout",
            AiCarrierBiddingEngine.evaluateCarrierBid(
                CarrierCatalog.FICTIONAL_COMPETITORS.first { it.id == "carrier_hsd" },
                AiCarrierProfileCatalog.getProfile("carrier_hsd")!!,
                defaultStates()["carrier_hsd"]!!,
                longTender,
                longRoute
            ) is AiBidDecision.Rejected
        )
    }

    @Test
    fun testG_PriceWarPreservesRationalFloorAndDifferentiatesPersonalities() {
        val route = RouteCatalog.ROUTE_S10
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 4)
        val priceWarEnv = AiMarketEnvironment(priceWarIntensity = 0.95, strongCompetitionBias = 0.85)

        val decisions = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
            tender = tender,
            route = route,
            aiStates = defaultStates(),
            market = priceWarEnv
        ).filterIsInstance<AiBidDecision.Accepted>()

        assertTrue("V cenové válce na S10 musí zůstat alespoň 3 uchazeči", decisions.size >= 3)
        val slz = decisions.find { it.bid.carrierId == "carrier_slz" }
        val lri = decisions.find { it.bid.carrierId == "carrier_lri" }
        assertNotNull(slz)
        assertNotNull(lri)
        assertTrue(
            "Nízkonákladový vyzyvatel SLŽ musí v cenové válce nabídnout nižší marži než prémiový LRI",
            slz!!.breakdown.chosenMargin < lri!!.breakdown.chosenMargin
        )

        decisions.forEach { d ->
            val profile = AiCarrierProfileCatalog.getProfile(d.bid.carrierId)!!
            val totalGross = d.breakdown.estimatedTicketRevenue + d.breakdown.requestedCompensation
            assertTrue(
                "Ani v cenové válce nesmí ${d.bid.carrierName} nabízet pod mezními hotovostními náklady * faktor",
                totalGross >= (d.breakdown.marginalCashCost * profile.minMarginalCashFactor).toLong()
            )
            assertTrue("Čistý očekávaný zisk musí zůstat kladný", d.breakdown.expectedNetProfit > 0L)
        }
    }

    @Test
    fun testH_RepeatedMultiRoundContractsAndPersonalityDivergence() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = GameViewModel(app)
        vm.startNewGame("Testovací Dopravce", rounds = 25, isEndless = false)
        vm.advanceStory(com.example.dopravce.story.DrazniUradScript.nodes.getValue("entry").options.first())
        // Posuneme přes licenční uzel do kola 1
        while (vm.gameState.value.currentRound == 0) {
            val node = com.example.dopravce.story.DrazniUradScript.nodes.getValue(vm.gameState.value.currentDialogNodeId)
            val opt = node.options.firstOrNull { it.feeRequired <= vm.gameState.value.money } ?: node.options.first()
            vm.advanceStory(opt)
        }

        repeat(20) {
            vm.executeRound(allowFuelShortage = true)
        }

        val finalState = vm.gameState.value
        assertEquals(21, finalState.currentRound)
        assertEquals(6, finalState.aiCarrierStates.size)

        val totalParticipated = finalState.aiCarrierStates.values.sumOf { it.tendersParticipated }
        val totalWon = finalState.aiCarrierStates.values.sumOf { it.tendersWon }
        assertTrue("Za 20 kol se AI dopravci musí účastnit tendrů", totalParticipated > 15)
        assertTrue("AI dopravci musí vyhrávat tendry", totalWon > 0)
        finalState.aiCarrierStates.values.forEach { ai ->
            assertTrue("tendersWon <= tendersParticipated pro ${ai.carrierId}", ai.tendersWon <= ai.tendersParticipated)
        }
        assertTrue("Žebříček musí využít živé AI stavy", vm.getLeaderboard().size == 7)
    }

    @Test
    fun antiCheat_NoGodKnowledgeAndNoTake3OrderBias() {
        val route = RouteCatalog.ROUTE_S4
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 2)

        // Stejná soutěž, jednou simulovaná v kole 2, podruhé v kole 9 -> RNG nesmí driftovat!
        val bidsRound2 = TenderEvaluationEngine.generateAiBids(tender, route, currentRound = 2)
        val bidsRound9 = TenderEvaluationEngine.generateAiBids(tender, route, currentRound = 9)
        assertEquals("AI nabídky se nesmí měnit podle aktuálního kola otevření dialogu", bidsRound2, bidsRound9)

        // Zkontrolujme, že žádný způsobilý dopravce z konce katalogu (např. SLŽ) není trvale odstřihnut pevným .take(3)
        val tender2 = TenderEvaluationEngine.generateTenderForRoute(RouteCatalog.ROUTE_S10, round = 3)
        val allBids = TenderEvaluationEngine.generateAiBids(tender2, RouteCatalog.ROUTE_S10, currentRound = 3, maxBidders = 6)
        assertTrue("SLŽ nesmí být odstřižena pevným order biasem", allBids.any { it.carrierId == "carrier_slz" })
    }

    @Test
    fun bugFix_MultiUnitSzTrackAndFuelDoNotDoubleCount() {
        val route = RouteCatalog.ROUTE_S11
        val unit1 = OwnedTrainUnit(id = "u1", specId = TrainCatalog.SPEC_810.id, customName = "810 #1")
        val unit2 = OwnedTrainUnit(id = "u2", specId = TrainCatalog.SPEC_810.id, customName = "810 #2")

        val singleTrackCost = InfrastructureCostCalculator.calculateRoundTrackCost(
            route = route,
            assignedUnits = listOf(unit1),
            allTrains = listOf(unit1, unit2),
            runsPerRound = route.totalRoundTrips
        )
        val splitTrackCost = InfrastructureCostCalculator.calculateRoundTrackCost(
            route = route,
            assignedUnits = listOf(unit1, unit2),
            allTrains = listOf(unit1, unit2),
            runsPerRound = route.totalRoundTrips
        )
        assertEquals("Dvě stejné jednotky dělící si oběhy nesmí platit dvojitou hmotnost SŽ", singleTrackCost, splitTrackCost)

        val stateOneUnit = GameState(
            ownedTrains = listOf(unit1, unit2),
            activeContracts = listOf(ActiveContract(routeId = route.id, assignedTrainUnitIds = listOf("u1")))
        )
        val stateTwoUnits = GameState(
            ownedTrains = listOf(unit1, unit2),
            activeContracts = listOf(ActiveContract(routeId = route.id, assignedTrainUnitIds = listOf("u1", "u2")))
        )
        val req1 = stateOneUnit.calculateFuelRequirement()
        val req2 = stateTwoUnits.calculateFuelRequirement()
        assertEquals(
            "Dvě stejné jednotky na jedné lince nesmí zdvojnásobit potřebu nafty",
            req1.requiredDieselLiters,
            req2.requiredDieselLiters,
            0.01
        )
    }

    @Test
    fun bugFix_DuplicateResolveGuardAndRepositoryRoundTrip() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = GameViewModel(app)
        vm.startNewGame("Férová Železnice", rounds = 25, isEndless = false)
        while (vm.gameState.value.currentRound == 0) {
            val node = com.example.dopravce.story.DrazniUradScript.nodes.getValue(vm.gameState.value.currentDialogNodeId)
            val opt = node.options.firstOrNull { it.feeRequired <= vm.gameState.value.money } ?: node.options.first()
            vm.advanceStory(opt)
        }

        val tender = vm.gameState.value.availableTenders.first()
        val playerBid = TenderBid(
            id = "p_bid", tenderId = tender.id, carrierId = "player", carrierName = "Férová Železnice",
            requestedCompensationPerRound = 120_000L, ticketPrice = 42.0, plannedTrainSetsCount = 1, carsPerSet = 1,
            roundSubmitted = 1, isPlayerBid = true, proposedVehicleSpecIds = listOf("spec_810"), proposedVehicleNames = listOf("810")
        )
        vm.resolveTenderEvaluation(tender, playerBid)
        val contractsAfterFirst = vm.gameState.value.activeContracts.size
        vm.resolveTenderEvaluation(tender, playerBid)
        assertEquals("Opakované volání resolveTenderEvaluation nesmí zdvojit smlouvu", contractsAfterFirst, vm.gameState.value.activeContracts.size)

        // Repository round-trip fidelity
        val repo = GameRepository(app)
        val sampleResult = RouteRoundResult(
            contractId = "c_1", routeId = RouteCatalog.ROUTE_S11.id, roundNumber = 1,
            plannedRuns = 120, actualRuns = 120, trainKm = 3240, passengersCarried = 3500,
            punctualityPercent = 94, ticketRevenue = 147_000L, compensationRevenue = 95_000L,
            trackInfrastructureFee = 7_500L, dieselLitersConsumed = 1166.4, fuelCost = 44_900L,
            personnelCost = 38_000L, maintenanceCost = 81_000L, qualityBonuses = 20_000L,
            totalOperatingCosts = 171_400L, operatingProfitLoss = 90_600L
        )
        val richState = vm.gameState.value.copy(
            roundResultsHistory = listOf(sampleResult),
            submittedBids = listOf(playerBid)
        )
        repo.saveGameState(richState)
        val loaded = repo.loadGameState()
        assertNotNull(loaded)
        assertEquals(6, loaded!!.aiCarrierStates.size)
        assertEquals(1, loaded.roundResultsHistory.size)
        assertEquals(7_500L, loaded.roundResultsHistory.first().trackInfrastructureFee)
        assertEquals(81_000L, loaded.roundResultsHistory.first().maintenanceCost)
        assertEquals(listOf("spec_810"), loaded.submittedBids.first().proposedVehicleSpecIds)
    }

    @Test
    fun oskm_AiHasLowerOskmYieldAndOrganicDiversifiedCompWithoutHardFloor() {
        val route = RouteCatalog.ROUTE_S4
        val tender = TenderEvaluationEngine.generateTenderForRoute(route, round = 3)
        val decisions = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
            tender = tender,
            route = route,
            aiStates = defaultStates()
        ).filterIsInstance<AiBidDecision.Accepted>()

        assertTrue("AI dopravci musí podat nabídky", decisions.size >= 3)
        val distinctVlKmPrices = decisions.map { it.bid.requestedCompensationPerVlKm.toInt() }.toSet()
        assertTrue("Nabídky AI dopravců se musí přirozeně diverzifikovat", distinctVlKmPrices.size >= 2)

        decisions.forEach { dec ->
            val profile = AiCarrierProfileCatalog.getProfile(dec.bid.carrierId)!!
            assertTrue("AI profil ${profile.carrierId} musí mít nižší výnos na oskm než hráč", profile.oskmYieldFactor < 1.0)
            val leadSeats = TrainCatalog.getById(dec.bid.proposedVehicleSpecIds.first()).seats
            val carSeats = if (dec.bid.proposedVehicleSpecIds.size > 1) {
                TrainCatalog.getById(dec.bid.proposedVehicleSpecIds[1]).seats * (dec.bid.carsPerSet - 1)
            } else 0
            val consistSeats = leadSeats + carSeats
            val playerEquivOskm = com.example.dopravce.engine.economy.TenderCostEstimateCalculator.calculateOskmRevenue(
                category = route.category,
                distanceKm = route.distanceKm,
                runsPerRound = tender.requirements.runsPerRound,
                plannedTrainSeats = consistSeats,
                minOccupancyPercent = tender.marketConditions.minOccupancyPercent,
                maxOccupancyPercent = tender.marketConditions.maxOccupancyPercent,
                oskmYieldFactor = 1.0
            )
            assertTrue(
                "Tržby AI z oskm (${dec.breakdown.estimatedTicketRevenue}) musí být nižší než ekvivalent hráče (${playerEquivOskm.roundFareRevenue})",
                dec.breakdown.estimatedTicketRevenue < playerEquivOskm.roundFareRevenue
            )
        }
    }
}
