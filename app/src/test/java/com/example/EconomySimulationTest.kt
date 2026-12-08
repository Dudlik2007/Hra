package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.data.GameRepository
import com.example.dopravce.model.*
import com.example.dopravce.story.DrazniUradScript
import com.example.dopravce.ui.screens.LoanOfferRules
import com.example.dopravce.viewmodel.AppScreen
import com.example.dopravce.viewmodel.GameViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

data class SimulationResult(
    val strategyName: String,
    val seed: Int,
    val roundsPlanned: Int,
    val roundsCompleted: Int,
    val isBankrupt: Boolean,
    val finalCash: Long,
    val finalFleetValue: Long,
    val finalTotalWealth: Long,
    val totalTicketsEarned: Long,
    val totalSubsidiesEarned: Long,
    val totalTrackPaid: Long,
    val totalMaintPaid: Long,
    val totalPersonnelPaid: Long,
    val totalFuelPaid: Long,
    val totalPenaltiesPaid: Long,
    val totalLoanRepaymentsPaid: Long,
    val totalNetProfitSum: Long,
    val medianRoundNetProfit: Long,
    val minRoundNetProfit: Long,
    val maxRoundNetProfit: Long,
    val finalTrainsCount: Int,
    val finalContractsCount: Int,
    val finalReputation: Int,
    val finalSatisfaction: Int
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EconomySimulationTest {

    private fun setupKolo0(vm: GameViewModel) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        GameRepository(context).clearGameState()
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = GameState(
            companyName = "Test Rail",
            hasSafetyCertificate = true,
            hasTransportLicense = true,
            currentRound = 1,
            maxRounds = 25,
            isEndlessMode = false,
            money = 1_475_000L,
            reputation = 50,
            passengerSatisfaction = 50,
            dieselLiters = 0.0,
            electricityMWh = 0.0,
            ownedTrains = emptyList(),
            activeContracts = emptyList(),
            drivers = emptyList(),
            conductors = emptyList(),
            activeLoans = emptyList(),
            isGameOver = false,
            gameOverTitle = null,
            gameOverMessage = null,
            usedMarketListings = TrainCatalog.generateUsedMarketListings(1)
        )
    }

    private fun newDriverApp(name: String) = DriverLicenseApplication(
        applicantName = name,
        ageOver20 = true,
        medicalCheckPassed = true,
        psychologicalExamPassed = true,
        technicalEducation = true,
        answeredQuestions = emptyMap()
    )

    // =========================================================================
    // 1. DETERMINISTIC REPRODUCIBILITY TESTS
    // =========================================================================

    @Test
    fun `verifyStrictDeterminismWithIdenticalSeed`() {
        val seed = 4242
        val run1 = runAdverseEvents(targetRounds = 25, seed = seed)
        val run2 = runAdverseEvents(targetRounds = 25, seed = seed)

        assertEquals("Same seed must complete identical rounds", run1.roundsCompleted, run2.roundsCompleted)
        assertEquals("Same seed must yield identical final cash", run1.finalCash, run2.finalCash)
        assertEquals("Same seed must yield identical fleet value", run1.finalFleetValue, run2.finalFleetValue)
        assertEquals("Same seed must yield identical total wealth", run1.finalTotalWealth, run2.finalTotalWealth)
        assertEquals("Same seed must yield identical net profit sum", run1.totalNetProfitSum, run2.totalNetProfitSum)
        assertEquals("Same seed must yield identical median round profit", run1.medianRoundNetProfit, run2.medianRoundNetProfit)
        assertEquals("Same seed must yield identical min round profit", run1.minRoundNetProfit, run2.minRoundNetProfit)
        assertEquals("Same seed must yield identical max round profit", run1.maxRoundNetProfit, run2.maxRoundNetProfit)
        assertEquals("Same seed must yield identical penalties", run1.totalPenaltiesPaid, run2.totalPenaltiesPaid)
        assertEquals("Same seed must yield identical final reputation", run1.finalReputation, run2.finalReputation)
        assertEquals("Same seed must yield identical final satisfaction", run1.finalSatisfaction, run2.finalSatisfaction)
        assertEquals("Same seed must yield identical bankruptcy outcome", run1.isBankrupt, run2.isBankrupt)
    }

    @Test
    fun `verifyDifferentSeedsProduceDifferentOutcomes`() {
        // Runs adverse events where random event occurrence, breakdown risk, and punctuality rolls occur
        val runA = runAdverseEvents(targetRounds = 25, seed = 11111)
        val runB = runAdverseEvents(targetRounds = 25, seed = 99999)

        assertFalse("Both should complete 25 rounds", runA.isBankrupt || runB.isBankrupt)
        // With distinct pseudo-random seeds, the trajectory of events or delay rolls should naturally differ
        val areIdentical = (runA.finalCash == runB.finalCash && runA.totalPenaltiesPaid == runB.totalPenaltiesPaid && runA.totalNetProfitSum == runB.totalNetProfitSum)
        assertFalse("Different seeds in randomized adverse scenario must not produce identical exact results", areIdentical)
    }

    // =========================================================================
    // 2. BANK LOAN PROTECTION & VALIDATION TESTS
    // =========================================================================

    @Test
    fun `verifyLoanZeroAndNegativeParametersRejected`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val initialMoney = vm.gameState.value.money
        val initialLoans = vm.gameState.value.activeLoans.size

        // Zero principal
        vm.takeBankLoan(0L, 10_000L, 5, "Nulová jistina")
        assertEquals(initialLoans, vm.gameState.value.activeLoans.size)
        assertEquals(initialMoney, vm.gameState.value.money)
        assertTrue(vm.userMessage.value!!.contains("jistina musí být větší než 0"))

        // Negative principal
        vm.takeBankLoan(-100_000L, 10_000L, 5, "Záporná jistina")
        assertEquals(initialLoans, vm.gameState.value.activeLoans.size)
        assertEquals(initialMoney, vm.gameState.value.money)

        // Zero repayment
        vm.takeBankLoan(100_000L, 0L, 5, "Bez splátky")
        assertEquals(initialLoans, vm.gameState.value.activeLoans.size)
        assertEquals(initialMoney, vm.gameState.value.money)
        assertTrue(vm.userMessage.value!!.contains("splátka musí být větší než 0"))

        // Negative repayment
        vm.takeBankLoan(100_000L, -5_000L, 5, "Záporná splátka")
        assertEquals(initialLoans, vm.gameState.value.activeLoans.size)
        assertEquals(initialMoney, vm.gameState.value.money)

        // Zero rounds
        vm.takeBankLoan(100_000L, 25_000L, 0, "Nula kol")
        assertEquals(initialLoans, vm.gameState.value.activeLoans.size)
        assertEquals(initialMoney, vm.gameState.value.money)
        assertTrue(vm.userMessage.value!!.contains("počet kol musí být alespoň 1"))

        // Negative rounds
        vm.takeBankLoan(100_000L, 25_000L, -3, "Záporná kola")
        assertEquals(initialLoans, vm.gameState.value.activeLoans.size)
        assertEquals(initialMoney, vm.gameState.value.money)
    }

    @Test
    fun `verifyLoanBlankNameRejected`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        vm.takeBankLoan(100_000L, 25_000L, 5, "   ")
        assertEquals(0, vm.gameState.value.activeLoans.size)
        assertTrue(vm.userMessage.value!!.contains("Neplatný název"))
    }

    @Test
    fun `verifyLoanRepaymentLowerThanPrincipalRejected`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        // Principal 500k, repayment 10k * 10 rounds = 100k (less than principal!)
        vm.takeBankLoan(500_000L, 10_000L, 10, "Ztrátový úvěr pro banku")
        assertEquals(0, vm.gameState.value.activeLoans.size)
        assertTrue(vm.userMessage.value!!.contains("nesmí být nižší než jistina"))
    }

    @Test
    fun `verifyLoanDuplicateAndLimitRejected`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val loanName = "Provozní úvěr ČSOB"
        vm.takeBankLoan(250_000L, 30_000L, 10, loanName)
        assertEquals(1, vm.gameState.value.activeLoans.size)

        // Duplicate loan attempt with same product name (case-insensitive & trimmed)
        vm.takeBankLoan(250_000L, 30_000L, 10, "  provozní úvěr čsob  ")
        assertEquals("Duplicate loan must be rejected", 1, vm.gameState.value.activeLoans.size)
        assertTrue(vm.userMessage.value!!.contains("již máte aktivně sjednán"))

        // Take 2 more distinct loans
        vm.takeBankLoan(500_000L, 58_000L, 10, "Investiční úvěr KB")
        vm.takeBankLoan(1_000_000L, 110_000L, 10, "Rozvojový úvěr ČS")
        assertEquals(3, vm.gameState.value.activeLoans.size)

        // 4th loan should be blocked by 3-loan ceiling
        vm.takeBankLoan(500_000L, 60_000L, 10, "Čtvrtý úvěr")
        assertEquals("Maximum 3 active loans allowed", 3, vm.gameState.value.activeLoans.size)
        assertTrue(vm.userMessage.value!!.contains("více než 3"))
    }

    @Test
    fun `verifyLoanMaxDebtCeilingEnforced`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        // Huge loan with 6.5M repayment exceeding 6M debt ceiling
        vm.takeBankLoan(4_000_000L, 650_000L, 10, "Obří syndikátní úvěr")
        assertEquals(0, vm.gameState.value.activeLoans.size)
        assertTrue(vm.userMessage.value!!.contains("překročilo limit společnosti"))
    }

    // =========================================================================
    // 3. VEHICLE REPAIR & USED MARKET ARBITRAGE TESTS
    // =========================================================================

    @Test
    fun `verifyRepairCostMatrixForDifferentModelsAndConditions`() {
        val spec810 = TrainCatalog.SPEC_810       // 350k
        val spec814 = TrainCatalog.SPEC_814       // 850k
        val spec650 = TrainCatalog.SPEC_650       // 2.4M
        val spec383 = TrainCatalog.SPEC_383       // 3.8M
        val specBtax = TrainCatalog.SPEC_BTAX     // 240k

        val models = listOf(spec810, spec814, spec650, spec383, specBtax)

        for (spec in models) {
            // At 100%: repair cost must be exactly 0
            val unit100 = OwnedTrainUnit(id = "u100", specId = spec.id, customName = "100%", conditionPercent = 100)
            assertEquals("Condition 100% must cost 0 Kč to repair", 0L, unit100.calculateRepairCost(spec))

            // At 105% (overflow): repair cost must be 0
            val unit105 = OwnedTrainUnit(id = "u105", specId = spec.id, customName = "105%", conditionPercent = 105)
            assertEquals("Condition >100% must cost 0 Kč", 0L, unit105.calculateRepairCost(spec))

            // At 50%: repair cost must strictly scale with purchaseCost
            val unit50 = OwnedTrainUnit(id = "u50", specId = spec.id, customName = "50%", conditionPercent = 50)
            val cost50 = unit50.calculateRepairCost(spec)
            val expectedPerPercent = (spec.purchaseCost / 250.0).toLong().coerceAtLeast(1_000L)
            val expectedCost50 = (50 * expectedPerPercent).coerceAtLeast(5_000L)
            assertEquals("Cost at 50% must equal formula for ${spec.modelName}", expectedCost50, cost50)
            assertTrue("Repair cost must be positive", cost50 > 0L)

            // At 0% (wreck): repair cost is 100 * perPercent
            val unit0 = OwnedTrainUnit(id = "u0", specId = spec.id, customName = "0%", conditionPercent = 0)
            val cost0 = unit0.calculateRepairCost(spec)
            assertTrue("Repair at 0% must be strictly greater than at 50%", cost0 > cost50)

            // At -10% (underflow clamped to 0%): must equal 0% cost
            val unitNegative = OwnedTrainUnit(id = "uneg", specId = spec.id, customName = "-10%", conditionPercent = -10)
            assertEquals("Condition < 0% must be clamped to 0%", cost0, unitNegative.calculateRepairCost(spec))
        }
    }

    @Test
    fun `verifyVehicleRepairAt100PercentIsRejected`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        vm.buyTrain(TrainCatalog.SPEC_810)
        val train = vm.gameState.value.ownedTrains.first()
        assertEquals(100, train.conditionPercent)

        val moneyBefore = vm.gameState.value.money
        vm.repairTrain(train)

        assertEquals("Money must not change when repairing pristine 100% vehicle", moneyBefore, vm.gameState.value.money)
        assertTrue(vm.userMessage.value!!.contains("100%"))
    }

    @Test
    fun `verifyRepairAndSellArbitrageIsUnprofitable`() {
        // Test Vectron 383: purchaseCost = 3.8M, minResaleValue = 2.2M
        // Resale value at condition C is minResaleValue * (C / 100.0)
        val spec = TrainCatalog.SPEC_383
        val unit50 = OwnedTrainUnit(id = "u_vec50", specId = spec.id, customName = "Vectron", conditionPercent = 50)

        val resaleAt50 = (spec.minResaleValue * 0.50).toLong() // 1 100 000 Kč
        val resaleAt100 = spec.minResaleValue                  // 2 200 000 Kč
        val resaleGain = resaleAt100 - resaleAt50              // +1 100 000 Kč

        val repairCost = unit50.calculateRepairCost(spec)       // 760 000 Kč
        // Bazar purchase price for a 50% Vectron in market: typically ~1.9M to 2.2M
        val typicalUsedPurchase = (spec.purchaseCost * 0.55).toLong() // ~2 090 000 Kč
        val totalOutlay = typicalUsedPurchase + repairCost           // ~2 850 000 Kč

        // Selling the repaired unit brings 2 200 000 Kč
        val netGain = resaleAt100 - totalOutlay
        assertTrue("Buying used, repairing, and immediately selling must be unprofitable (net loss)", netGain < 0)
        assertTrue("Repair cost must absorb majority of resale differential", repairCost > (resaleGain * 0.65))
    }

    // =========================================================================
    // 4. TRACTION COMPATIBILITY TESTS
    // =========================================================================

    @Test
    fun `verifyElectricTrainOnDieselRouteAssignmentRejected`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 5_000_000L)

        vm.tenderForRoute(RouteCatalog.ROUTE_S11) // Route 162 is DIESEL
        vm.buyTrain(TrainCatalog.SPEC_650)            // RegioPanter is ELECTRIC
        val panter = vm.gameState.value.ownedTrains.first { it.specId == TrainCatalog.SPEC_650.id }

        // Attempt assignment
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, panter.id)
        val contract = vm.gameState.value.activeContracts.first { it.routeId == RouteCatalog.ROUTE_S11.id }
        assertFalse("Electric train must NOT be assigned to diesel route", contract.assignedTrainUnitIds.contains(panter.id))
        assertTrue(vm.userMessage.value!!.contains("nelze nasadit na nezatrolejovanou"))
    }

    @Test
    fun `verifyElectricTrainOnDieselRouteGroundedWithPenaltyInSimulation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 5_000_000L)

        // Force an electric train into active contracts (simulating legacy corrupted save)
        val unitElectric = OwnedTrainUnit(id = "electric_panter", specId = TrainCatalog.SPEC_650.id, customName = "Panter 650")
        val contract = ActiveContract(
            routeId = RouteCatalog.ROUTE_S11.id, // DIESEL route
            assignedTrainUnitIds = listOf(unitElectric.id),
            contractedSubsidyPerVlKm = 48.0
        )
        flow.value = flow.value.copy(
            ownedTrains = listOf(unitElectric),
            activeContracts = listOf(contract),
            drivers = listOf(TrainDriver(id = "d1", name = "Test", licenseNumber = "123", salaryPerRound = 38_000L))
        )

        vm.executeRound()

        val summary = vm.gameState.value.lastRoundSummary
        assertNotNull(summary)
        assertEquals("Route must be grounded due to traction mismatch", 1, summary!!.groundedRoutesCount)
        assertTrue("Penalty must be levied for non-operation", summary.penalties > 0L)
        assertEquals("No passengers carried on grounded route", 0, summary.passengersCarried)
        assertEquals("No electricity consumed on diesel route", 0.0, summary.electricityConsumedMWh, 0.001)
    }

    @Test
    fun `verifyDieselTrainOnElectricRouteAllowed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        // Route S20 is ELECTRIC (Praha - Beroun)
        val routeS20 = RouteCatalog.ROUTE_S20
        vm.tenderForRoute(routeS20)
        vm.buyTrain(TrainCatalog.SPEC_810) // DIESEL
        val t810 = vm.gameState.value.ownedTrains.first()

        vm.toggleTrainAssignment(routeS20.id, t810.id)
        val contract = vm.gameState.value.activeContracts.first { it.routeId == routeS20.id }
        assertTrue("Diesel train CAN physically run under catenary", contract.assignedTrainUnitIds.contains(t810.id))
    }

    @Test
    fun `verifyElectricTrainOnElectricRouteRunsSuccessfully`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 5_000_000L)

        val routeS20 = RouteCatalog.ROUTE_S20
        vm.tenderForRoute(routeS20)
        vm.buyTrain(TrainCatalog.SPEC_650)
        val panter = vm.gameState.value.ownedTrains.first { it.specId == TrainCatalog.SPEC_650.id }
        vm.hireDriver(newDriverApp("Panterista"))

        vm.toggleTrainAssignment(routeS20.id, panter.id)
        val req = vm.calculateFuelRequirement()
        if (!req.isSufficient) vm.quickRefuelMissingFuel(req)

        vm.executeRound()
        val summary = vm.gameState.value.lastRoundSummary
        assertNotNull(summary)
        assertEquals("Must not be grounded", 0, summary!!.groundedRoutesCount)
        assertTrue("Must consume electricity MWh", summary.electricityConsumedMWh > 0.0)
        assertEquals("Must consume 0 diesel", 0.0, summary.dieselConsumedLiters, 0.001)
        assertTrue("Must carry passengers", summary.passengersCarried > 0)
    }

    @Test
    fun `verifyPassengerCarsInMultiCarCompositionDoNotCauseTractionMismatch`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 3_000_000L)

        // Locomotive 754 (Diesel) + Bdmtee (Car)
        vm.buyTrain(TrainCatalog.SPEC_754)
        vm.buyTrain(TrainCatalog.SPEC_BDMTEE)

        val loco = vm.gameState.value.ownedTrains.find { it.specId == TrainCatalog.SPEC_754.id }!!
        val car = vm.gameState.value.ownedTrains.find { it.specId == TrainCatalog.SPEC_BDMTEE.id }!!
        vm.attachCarToTrain(loco.id, car.id)

        vm.tenderForRoute(RouteCatalog.ROUTE_S11)
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, loco.id)

        val contract = vm.gameState.value.activeContracts.first { it.routeId == RouteCatalog.ROUTE_S11.id }
        assertTrue("Diesel loco with passenger car must be assigned cleanly", contract.assignedTrainUnitIds.contains(loco.id))
    }

    // =========================================================================
    // 5. CONTRACT CANCELLATION & GAME OVER TESTS
    // =========================================================================

    @Test
    fun `verifyCancelNonExistentContractSafe`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val moneyBefore = vm.gameState.value.money
        val repBefore = vm.gameState.value.reputation

        vm.cancelContract("non_existent_route_id")

        assertEquals(moneyBefore, vm.gameState.value.money)
        assertEquals(repBefore, vm.gameState.value.reputation)
        assertTrue(vm.userMessage.value!!.contains("nemáte v aktivních smlouvách"))
    }

    @Test
    fun `verifyCancelContractTwiceDoesNotDoubleCharge`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        vm.buyTrain(TrainCatalog.SPEC_810)
        val train = vm.gameState.value.ownedTrains.first()
        vm.tenderForRoute(RouteCatalog.ROUTE_S11)
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, train.id)

        // First cancel
        vm.cancelContract(RouteCatalog.ROUTE_S11.id)
        val moneyAfterFirst = vm.gameState.value.money
        val repAfterFirst = vm.gameState.value.reputation

        // Second cancel attempt
        vm.cancelContract(RouteCatalog.ROUTE_S11.id)
        assertEquals("Money must not change on duplicate cancel", moneyAfterFirst, vm.gameState.value.money)
        assertEquals("Reputation must not change on duplicate cancel", repAfterFirst, vm.gameState.value.reputation)
    }

    @Test
    fun `verifyCancelContractTriggersGameOverOnInsolvency`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        // Tender while solvent
        vm.tenderForRoute(RouteCatalog.ROUTE_S11)

        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        // Set cash near bankruptcy threshold: -200 000 Kč
        flow.value = flow.value.copy(money = -200_000L)

        // Cancelling triggers penalty of at least 75 000 Kč, pushing cash to -275 000 Kč
        vm.cancelContract(RouteCatalog.ROUTE_S11.id)

        val stateAfter = vm.gameState.value
        assertTrue("Must trigger game over on insolvency", stateAfter.isGameOver)
        assertTrue(stateAfter.money < -250_000L)
        assertNotNull(stateAfter.gameOverTitle)
    }

    @Test
    fun `verifyExecuteRoundNoOpAfterGameOver`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(isGameOver = true, currentRound = 5, money = -300_000L)

        val stateBefore = vm.gameState.value
        vm.executeRound()

        val stateAfter = vm.gameState.value
        assertEquals("Round must not advance", stateBefore.currentRound, stateAfter.currentRound)
        assertEquals("Money must not change", stateBefore.money, stateAfter.money)
        assertEquals("Active contracts must not change", stateBefore.activeContracts.size, stateAfter.activeContracts.size)
        assertTrue(vm.userMessage.value!!.contains("Hra již skončila"))
    }

    @Test
    fun `verifyAllMutationsBlockedAfterGameOver`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        // Setup an initial fleet, driver, conductor, and loan before game over
        vm.buyTrain(TrainCatalog.SPEC_810)
        val initialTrain = vm.gameState.value.ownedTrains.first()
        vm.hireDriver(newDriverApp("Karel"))
        val initialDriver = vm.gameState.value.drivers.first()
        vm.hireConductor("Jan", ConductorRole.PRUVODCI)
        val initialConductor = vm.gameState.value.conductors.first()
        vm.takeBankLoan(250_000L, 30_000L, 10, "Předbankrotový úvěr")
        val initialLoan = vm.gameState.value.activeLoans.first()

        // Trigger Game Over
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(
            isGameOver = true,
            gameOverTitle = "Konec hry",
            gameOverMessage = "Firma v insolvenci"
        )

        val frozenState = vm.gameState.value
        assertTrue("Game must be marked as over", frozenState.isGameOver)

        // 1. Vehicle purchases & used market
        vm.buyTrain(TrainCatalog.SPEC_814)
        assertEquals("Fleet size must not increase", frozenState.ownedTrains.size, vm.gameState.value.ownedTrains.size)
        assertEquals("Money must not decrease on buyTrain", frozenState.money, vm.gameState.value.money)

        val usedListing = frozenState.usedMarketListings.firstOrNull()
        if (usedListing != null) {
            vm.buyUsedTrain(usedListing)
            assertEquals("Fleet size must not increase on buyUsedTrain", frozenState.ownedTrains.size, vm.gameState.value.ownedTrains.size)
        }
        vm.refreshUsedMarket()
        assertEquals("Used market must not change after game over", frozenState.usedMarketListings, vm.gameState.value.usedMarketListings)

        // 2. Train modifications, renaming, repairs & retrofits
        vm.sellTrain(initialTrain)
        assertEquals("Cannot sell train after game over", frozenState.ownedTrains.size, vm.gameState.value.ownedTrains.size)

        vm.renameTrain(initialTrain.id, "Zakázané Jméno")
        assertEquals("Cannot rename train after game over", initialTrain.customName, vm.gameState.value.ownedTrains.first().customName)

        vm.repairTrain(initialTrain)
        assertEquals("Cannot repair train after game over", frozenState.money, vm.gameState.value.money)

        vm.retrofitTrainEtcs(initialTrain)
        assertFalse("Cannot retrofit ETCS after game over", vm.gameState.value.ownedTrains.first().hasEtcs)

        vm.retrofitTrainWifi(initialTrain)
        assertFalse("Cannot retrofit Wi-Fi after game over", vm.gameState.value.ownedTrains.first().hasWifi)

        // 3. Personnel management
        vm.hireDriver(newDriverApp("Další"))
        assertEquals("Driver count must not increase", frozenState.drivers.size, vm.gameState.value.drivers.size)

        vm.fireDriver(initialDriver)
        assertEquals("Driver must not be fired after game over", frozenState.drivers.size, vm.gameState.value.drivers.size)

        vm.hireConductor("Petr", ConductorRole.VLAKVEDOUCI)
        assertEquals("Conductor count must not increase", frozenState.conductors.size, vm.gameState.value.conductors.size)

        vm.fireConductor(initialConductor)
        assertEquals("Conductor must not be fired after game over", frozenState.conductors.size, vm.gameState.value.conductors.size)

        // 4. Routes and tenders
        vm.tenderForRoute(RouteCatalog.ROUTE_S11)
        assertEquals("Cannot bid for routes after game over", frozenState.activeContracts.size, vm.gameState.value.activeContracts.size)

        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, initialTrain.id)
        assertEquals("Train route assignment cannot change", frozenState.ownedTrains.first().assignedRouteId, vm.gameState.value.ownedTrains.first().assignedRouteId)

        // 5. Fuel, coffee, and services
        vm.buyDiesel(500.0)
        assertEquals("Diesel must not change", frozenState.dieselLiters, vm.gameState.value.dieselLiters, 0.001)

        vm.buyElectricity(5.0)
        assertEquals("Electricity must not change", frozenState.electricityMWh, vm.gameState.value.electricityMWh, 0.001)

        vm.buyCoffeeBags(5)
        assertEquals("Coffee bags must not change", frozenState.coffeeBags, vm.gameState.value.coffeeBags)

        vm.activateService(ComplementaryServiceType.FREE_WIFI, false)
        assertEquals("Services must not change", frozenState.activeServices.size, vm.gameState.value.activeServices.size)

        assertFalse("Quick refuel must return false and do nothing", vm.quickRefuelMissingFuel())

        // 6. Loans
        vm.takeBankLoan(500_000L, 60_000L, 10, "Nový úvěr")
        assertEquals("Loans count must not increase", frozenState.activeLoans.size, vm.gameState.value.activeLoans.size)

        vm.repayLoanEarly(initialLoan)
        assertEquals("Loan must not be repaid early", frozenState.activeLoans.size, vm.gameState.value.activeLoans.size)

        // Final sanity check: entire game state must remain unmodified
        assertEquals("Cash must remain strictly unchanged across all blocked mutations", frozenState.money, vm.gameState.value.money)
    }

    // =========================================================================
    // 6. STRATEGY SIMULATIONS ACROSS 10, 25, 50, 100 ROUNDS
    // =========================================================================

    @Test
    fun `simulate Strategy 1 Cautious Beginner across 10 25 50 rounds`() {
        val res10 = runCautiousBeginner(targetRounds = 10, seed = 12345)
        assertFalse(res10.isBankrupt)
        assertEquals(10, res10.roundsCompleted)

        val res25 = runCautiousBeginner(targetRounds = 25, seed = 12345)
        assertFalse(res25.isBankrupt)
        assertEquals(25, res25.roundsCompleted)
        assertTrue("Cash should grow", res25.finalCash > res10.finalCash)

        val res50 = runCautiousBeginner(targetRounds = 50, seed = 12345, isEndless = true)
        assertFalse(res50.isBankrupt)
        assertEquals(50, res50.roundsCompleted)
        assertTrue("Company wealth should flourish over 50 rounds", res50.finalTotalWealth > res25.finalTotalWealth)
    }

    @Test
    fun `simulate Strategy 2 Fast Expansion with Loan across 25 rounds`() {
        val result = runFastExpansion(targetRounds = 25, seed = 42)
        assertFalse("Fast expansion should survive when planned with crews and fuel", result.isBankrupt)
        assertEquals(25, result.roundsCompleted)
        assertTrue(result.finalCash > 0)
    }

    @Test
    fun `simulate Strategy 3 Frugal Btax Composition across 25 rounds`() {
        val result = runFrugalBtax(targetRounds = 25, seed = 999)
        assertFalse(result.isBankrupt)
        assertEquals(25, result.roundsCompleted)
        assertTrue(result.medianRoundNetProfit > 0)
    }

    @Test
    fun `simulate Strategy 4 Used Fleet from Bazar across 25 rounds`() {
        val result = runUsedFleetBazar(targetRounds = 25, seed = 777)
        assertFalse(result.isBankrupt)
        assertEquals(25, result.roundsCompleted)
    }

    @Test
    fun `simulate Strategy 5 Modern Electric Fleet across 25 rounds`() {
        val result = runModernElectricFleet(targetRounds = 25, seed = 888)
        assertFalse("Electric EMU strategy should thrive", result.isBankrupt)
        assertEquals(25, result.roundsCompleted)
        assertTrue(result.totalNetProfitSum > 0)
    }

    @Test
    fun `simulate Strategy 6 Max Debt across 25 rounds`() {
        val result = runMaxDebt(targetRounds = 25, seed = 555)
        // Max debt pushes cash to boundary in early rounds
        assertTrue("Completed at least 10 rounds of heavy debt service", result.roundsCompleted >= 10)
    }

    @Test
    fun `simulate Strategy 7 Zero Debt across 100 rounds Endless`() {
        val result100 = runCautiousBeginner(targetRounds = 100, seed = 101, isEndless = true)
        assertFalse("Zero debt player should complete all 100 rounds in Endless mode", result100.isBankrupt)
        assertEquals(100, result100.roundsCompleted)
        assertTrue("Cash exceeds 2.5M after 100 rounds", result100.finalCash > 2_500_000L)
    }

    @Test
    fun `simulate Strategy 8 Adverse Events across 25 rounds`() {
        val result = runAdverseEvents(targetRounds = 25, seed = 333)
        assertFalse("Sound crisis decisions allow surviving adverse events", result.isBankrupt)
        assertEquals(25, result.roundsCompleted)
    }

    @Test
    fun `simulate Strategy 9 Exploit Attempts Blocked across 25 rounds`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(999))

        // 1. Try loan spam
        vm.takeBankLoan(500_000L, 65_000L, 10, "Úvěr 1")
        vm.takeBankLoan(500_000L, 65_000L, 10, "Úvěr 1") // duplicate -> rejected
        vm.takeBankLoan(0L, 10_000L, 10, "Nulový")      // invalid -> rejected
        assertEquals(1, vm.gameState.value.activeLoans.size)

        // 2. Buy and repair pristine train
        vm.buyTrain(TrainCatalog.SPEC_810)
        val train = vm.gameState.value.ownedTrains.first()
        vm.repairTrain(train) // pristine -> rejected
        assertEquals(100, train.conditionPercent)

        // 3. Try traction mismatch
        val routeS20 = RouteCatalog.ROUTE_S20 // Electric
        vm.tenderForRoute(RouteCatalog.ROUTE_S11) // Diesel
        val panterUnit = OwnedTrainUnit(id = "panter", specId = TrainCatalog.SPEC_650.id, customName = "Panter")
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(ownedTrains = flow.value.ownedTrains + panterUnit)
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, panterUnit.id) // rejected
        assertFalse(vm.gameState.value.activeContracts.first().assignedTrainUnitIds.contains(panterUnit.id))

        // Legitimate round with 810
        vm.hireDriver(newDriverApp("Karel"))
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, train.id)
        val req = vm.calculateFuelRequirement()
        if (!req.isSufficient) vm.quickRefuelMissingFuel(req)
        vm.executeRound()

        assertFalse(vm.gameState.value.isGameOver)
        assertEquals(2, vm.gameState.value.currentRound)
    }

    // =========================================================================
    // 7. MULTI-SEED STATISTICAL EVALUATION & CSV/JSON EXPORT
    // =========================================================================

    @Test
    fun `runStatisticalMultiSeedEvaluationAndExportArtifacts`() {
        val numRuns = 50 // 50 independent seeds
        val cautiousResults = mutableListOf<SimulationResult>()
        val expansionResults = mutableListOf<SimulationResult>()

        for (i in 1..numRuns) {
            val seed = 1000 + i
            cautiousResults.add(runCautiousBeginner(targetRounds = 25, seed = seed))
            expansionResults.add(runFastExpansion(targetRounds = 25, seed = seed))
        }

        // Statistical analysis for Strategy 1
        val cautiousCash = cautiousResults.map { it.finalCash }.sorted()
        val cautiousMedianCash = cautiousCash[cautiousCash.size / 2]
        val cautiousMinCash = cautiousCash.first()
        val cautiousMaxCash = cautiousCash.last()
        val cautiousBankruptcies = cautiousResults.count { it.isBankrupt }

        // Statistical analysis for Strategy 2
        val expansionCash = expansionResults.map { it.finalCash }.sorted()
        val expansionMedianCash = expansionCash[expansionCash.size / 2]
        val expansionMinCash = expansionCash.first()
        val expansionMaxCash = expansionCash.last()
        val expansionBankruptcies = expansionResults.count { it.isBankrupt }

        println("=== Multi-Seed Statistical Evaluation ($numRuns runs per strategy) ===")
        println("Strategy 1 (Cautious): Median Cash = $cautiousMedianCash Kč, Range: [$cautiousMinCash, $cautiousMaxCash], Bankruptcies = $cautiousBankruptcies / $numRuns")
        println("Strategy 2 (Expansion): Median Cash = $expansionMedianCash Kč, Range: [$expansionMinCash, $expansionMaxCash], Bankruptcies = $expansionBankruptcies / $numRuns")

        assertEquals("Cautious strategy should have 0% bankruptcy rate across $numRuns runs", 0, cautiousBankruptcies)
        assertTrue("Cautious median cash must be strictly profitable", cautiousMedianCash > 1_475_000L)

        // Export to CSV
        val csvHeader = "Strategy,Seed,RoundsCompleted,Bankrupt,FinalCash,FinalWealth,TicketsEarned,SubsidiesEarned,TrackPaid,MaintPaid,PersonnelPaid,PenaltiesPaid,NetProfitMedian\n"
        val csvBuilder = StringBuilder(csvHeader)
        val allResults = cautiousResults + expansionResults
        for (r in allResults) {
            csvBuilder.append("${r.strategyName},${r.seed},${r.roundsCompleted},${r.isBankrupt},${r.finalCash},${r.finalTotalWealth},${r.totalTicketsEarned},${r.totalSubsidiesEarned},${r.totalTrackPaid},${r.totalMaintPaid},${r.totalPersonnelPaid},${r.totalPenaltiesPaid},${r.medianRoundNetProfit}\n")
        }

        val csvFile = File("simulation_results.csv")
        csvFile.writeText(csvBuilder.toString())
        println("Saved CSV to: ${csvFile.absolutePath} (${csvFile.length()} bytes)")

        // Export to JSON
        val jsonBuilder = StringBuilder("[\n")
        allResults.forEachIndexed { idx, r ->
            jsonBuilder.append("  {\n")
            jsonBuilder.append("    \"strategy\": \"${r.strategyName}\",\n")
            jsonBuilder.append("    \"seed\": ${r.seed},\n")
            jsonBuilder.append("    \"roundsCompleted\": ${r.roundsCompleted},\n")
            jsonBuilder.append("    \"isBankrupt\": ${r.isBankrupt},\n")
            jsonBuilder.append("    \"finalCash\": ${r.finalCash},\n")
            jsonBuilder.append("    \"finalWealth\": ${r.finalTotalWealth},\n")
            jsonBuilder.append("    \"totalTickets\": ${r.totalTicketsEarned},\n")
            jsonBuilder.append("    \"totalSubsidies\": ${r.totalSubsidiesEarned},\n")
            jsonBuilder.append("    \"totalTrack\": ${r.totalTrackPaid},\n")
            jsonBuilder.append("    \"totalMaint\": ${r.totalMaintPaid},\n")
            jsonBuilder.append("    \"totalPersonnel\": ${r.totalPersonnelPaid},\n")
            jsonBuilder.append("    \"totalPenalties\": ${r.totalPenaltiesPaid},\n")
            jsonBuilder.append("    \"medianRoundProfit\": ${r.medianRoundNetProfit}\n")
            jsonBuilder.append("  }${if (idx < allResults.size - 1) "," else ""}\n")
        }
        jsonBuilder.append("]\n")

        val jsonFile = File("simulation_results.json")
        jsonFile.writeText(jsonBuilder.toString())
        println("Saved JSON to: ${jsonFile.absolutePath} (${jsonFile.length()} bytes)")
    }

    // =========================================================================
    // SIMULATION RUNNER HELPERS (Using Injected Random Source)
    // =========================================================================

    private fun runCautiousBeginner(targetRounds: Int, seed: Int, isEndless: Boolean = false): SimulationResult {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(seed))
        if (isEndless) {
            vm.setInitialGameSetup("Opatrný Dopravce", 9999, true)
        }

        vm.buyTrain(TrainCatalog.SPEC_810)
        vm.hireDriver(newDriverApp("Josef Novák"))
        vm.tenderForRoute(RouteCatalog.ROUTE_S11)
        val train810 = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, train810.id)

        val profits = mutableListOf<Long>()
        var totalTickets = 0L
        var totalSubsidies = 0L
        var totalTrack = 0L
        var totalMaint = 0L
        var totalPersonnel = 0L
        var totalFuel = 0L
        var totalPenalties = 0L
        var totalLoans = 0L
        var roundsDone = 0

        for (r in 1..targetRounds) {
            if (vm.gameState.value.isGameOver) break

            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) vm.quickRefuelMissingFuel(req)

            val currentTrain = vm.gameState.value.ownedTrains.firstOrNull()
            if (currentTrain != null && currentTrain.conditionPercent < 75 && vm.gameState.value.money > 100_000L) {
                vm.repairTrain(currentTrain)
            }

            val contract = vm.gameState.value.activeContracts.find { it.routeId == RouteCatalog.ROUTE_S11.id }
            if (contract == null && vm.gameState.value.money >= 50_000L) {
                vm.tenderForRoute(RouteCatalog.ROUTE_S11)
                val t = vm.gameState.value.ownedTrains.firstOrNull()
                if (t != null) vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, t.id)
            }

            if (vm.checkAndTriggerEvent()) vm.resolveEvent(0)
            vm.executeRound()
            roundsDone++

            val summary = vm.gameState.value.lastRoundSummary
            if (summary != null) {
                profits.add(summary.netProfit)
                totalTickets += summary.ticketRevenue
                totalSubsidies += summary.subsidyRevenue
                totalTrack += summary.szTrackCost
                totalMaint += summary.maintenanceCost
                totalPersonnel += summary.personnelCost
                totalFuel += summary.fuelCost
                totalPenalties += summary.penalties
                totalLoans += summary.loanRepayments
            }
        }

        val state = vm.gameState.value
        val sortedProfits = profits.sorted()
        return SimulationResult(
            strategyName = "Cautious Beginner",
            seed = seed,
            roundsPlanned = targetRounds,
            roundsCompleted = roundsDone,
            isBankrupt = state.money < -250_000L,
            finalCash = state.money,
            finalFleetValue = state.totalFleetValue,
            finalTotalWealth = state.totalCompanyWealth,
            totalTicketsEarned = totalTickets,
            totalSubsidiesEarned = totalSubsidies,
            totalTrackPaid = totalTrack,
            totalMaintPaid = totalMaint,
            totalPersonnelPaid = totalPersonnel,
            totalFuelPaid = totalFuel,
            totalPenaltiesPaid = totalPenalties,
            totalLoanRepaymentsPaid = totalLoans,
            totalNetProfitSum = profits.sum(),
            medianRoundNetProfit = if (sortedProfits.isNotEmpty()) sortedProfits[sortedProfits.size / 2] else 0L,
            minRoundNetProfit = sortedProfits.minOrNull() ?: 0L,
            maxRoundNetProfit = sortedProfits.maxOrNull() ?: 0L,
            finalTrainsCount = state.ownedTrains.size,
            finalContractsCount = state.activeContracts.size,
            finalReputation = state.reputation,
            finalSatisfaction = state.passengerSatisfaction
        )
    }

    private fun runFastExpansion(targetRounds: Int, seed: Int): SimulationResult {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(seed))

        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")

        vm.buyTrain(TrainCatalog.SPEC_814)
        vm.buyTrain(TrainCatalog.SPEC_810)

        vm.hireDriver(newDriverApp("Strojvedoucí 1"))
        vm.hireDriver(newDriverApp("Strojvedoucí 2"))
        vm.hireConductor("Vlakvedoucí 1", ConductorRole.VLAKVEDOUCI)

        vm.tenderForRoute(RouteCatalog.ROUTE_S11)
        val routeS40 = RouteCatalog.allRoutes.find { it.code.contains("S40") } ?: RouteCatalog.ROUTE_S20
        vm.tenderForRoute(routeS40)

        val trains = vm.gameState.value.ownedTrains
        if (trains.isNotEmpty()) vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, trains[0].id)
        if (trains.size > 1) vm.toggleTrainAssignment(routeS40.id, trains[1].id)

        val profits = mutableListOf<Long>()
        var roundsDone = 0
        var totalTickets = 0L
        var totalSubsidies = 0L
        var totalTrack = 0L
        var totalMaint = 0L
        var totalPersonnel = 0L
        var totalFuel = 0L
        var totalPenalties = 0L
        var totalLoans = 0L

        for (r in 1..targetRounds) {
            if (vm.gameState.value.isGameOver) break

            if (vm.gameState.value.activeContracts.none { it.routeId == RouteCatalog.ROUTE_S11.id } && vm.gameState.value.money >= 50_000L) {
                vm.tenderForRoute(RouteCatalog.ROUTE_S11)
                val t = vm.gameState.value.ownedTrains.firstOrNull()
                if (t != null) vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, t.id)
            }
            if (vm.gameState.value.activeContracts.none { it.routeId == routeS40.id } && vm.gameState.value.money >= 50_000L) {
                vm.tenderForRoute(routeS40)
                val t = vm.gameState.value.ownedTrains.getOrNull(1)
                if (t != null) vm.toggleTrainAssignment(routeS40.id, t.id)
            }

            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) vm.quickRefuelMissingFuel(req)

            if (vm.checkAndTriggerEvent()) vm.resolveEvent(0)
            vm.executeRound()
            roundsDone++

            val summary = vm.gameState.value.lastRoundSummary
            if (summary != null) {
                profits.add(summary.netProfit)
                totalTickets += summary.ticketRevenue
                totalSubsidies += summary.subsidyRevenue
                totalTrack += summary.szTrackCost
                totalMaint += summary.maintenanceCost
                totalPersonnel += summary.personnelCost
                totalFuel += summary.fuelCost
                totalPenalties += summary.penalties
                totalLoans += summary.loanRepayments
            }
        }

        val state = vm.gameState.value
        val sortedProfits = profits.sorted()
        return SimulationResult(
            strategyName = "Fast Expansion",
            seed = seed,
            roundsPlanned = targetRounds,
            roundsCompleted = roundsDone,
            isBankrupt = state.money < -250_000L,
            finalCash = state.money,
            finalFleetValue = state.totalFleetValue,
            finalTotalWealth = state.totalCompanyWealth,
            totalTicketsEarned = totalTickets,
            totalSubsidiesEarned = totalSubsidies,
            totalTrackPaid = totalTrack,
            totalMaintPaid = totalMaint,
            totalPersonnelPaid = totalPersonnel,
            totalFuelPaid = totalFuel,
            totalPenaltiesPaid = totalPenalties,
            totalLoanRepaymentsPaid = totalLoans,
            totalNetProfitSum = profits.sum(),
            medianRoundNetProfit = if (sortedProfits.isNotEmpty()) sortedProfits[sortedProfits.size / 2] else 0L,
            minRoundNetProfit = sortedProfits.minOrNull() ?: 0L,
            maxRoundNetProfit = sortedProfits.maxOrNull() ?: 0L,
            finalTrainsCount = state.ownedTrains.size,
            finalContractsCount = state.activeContracts.size,
            finalReputation = state.reputation,
            finalSatisfaction = state.passengerSatisfaction
        )
    }

    private fun runFrugalBtax(targetRounds: Int, seed: Int): SimulationResult {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(seed))

        vm.buyTrain(TrainCatalog.SPEC_810)
        vm.buyTrain(TrainCatalog.SPEC_BTAX)

        val trains = vm.gameState.value.ownedTrains
        val t810 = trains.find { it.specId == TrainCatalog.SPEC_810.id }!!
        val btax = trains.find { it.specId == TrainCatalog.SPEC_BTAX.id }!!
        vm.attachCarToTrain(t810.id, btax.id)

        vm.hireDriver(newDriverApp("František"))
        vm.hireConductor("Vlakvedoucí Btax", ConductorRole.VLAKVEDOUCI)

        val routeBtax = RouteCatalog.allRoutes.find { it.code.contains("S34") } ?: RouteCatalog.ROUTE_S40
        vm.tenderForRoute(routeBtax)
        vm.toggleTrainAssignment(routeBtax.id, t810.id)

        val profits = mutableListOf<Long>()
        var roundsDone = 0
        var totalTickets = 0L
        var totalSubsidies = 0L
        var totalTrack = 0L
        var totalMaint = 0L
        var totalPersonnel = 0L
        var totalFuel = 0L
        var totalPenalties = 0L
        var totalLoans = 0L

        for (r in 1..targetRounds) {
            if (vm.gameState.value.isGameOver) break

            if (vm.gameState.value.activeContracts.none { it.routeId == routeBtax.id } && vm.gameState.value.money >= 50_000L) {
                vm.tenderForRoute(routeBtax)
                val t = vm.gameState.value.ownedTrains.find { it.specId == TrainCatalog.SPEC_810.id }
                if (t != null) vm.toggleTrainAssignment(routeBtax.id, t.id)
            }

            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) vm.quickRefuelMissingFuel(req)

            if (vm.checkAndTriggerEvent()) vm.resolveEvent(0)
            vm.executeRound()
            roundsDone++

            val summary = vm.gameState.value.lastRoundSummary
            if (summary != null) {
                profits.add(summary.netProfit)
                totalTickets += summary.ticketRevenue
                totalSubsidies += summary.subsidyRevenue
                totalTrack += summary.szTrackCost
                totalMaint += summary.maintenanceCost
                totalPersonnel += summary.personnelCost
                totalFuel += summary.fuelCost
                totalPenalties += summary.penalties
                totalLoans += summary.loanRepayments
            }
        }

        val state = vm.gameState.value
        val sortedProfits = profits.sorted()
        return SimulationResult(
            strategyName = "Frugal Btax",
            seed = seed,
            roundsPlanned = targetRounds,
            roundsCompleted = roundsDone,
            isBankrupt = state.money < -250_000L,
            finalCash = state.money,
            finalFleetValue = state.totalFleetValue,
            finalTotalWealth = state.totalCompanyWealth,
            totalTicketsEarned = totalTickets,
            totalSubsidiesEarned = totalSubsidies,
            totalTrackPaid = totalTrack,
            totalMaintPaid = totalMaint,
            totalPersonnelPaid = totalPersonnel,
            totalFuelPaid = totalFuel,
            totalPenaltiesPaid = totalPenalties,
            totalLoanRepaymentsPaid = totalLoans,
            totalNetProfitSum = profits.sum(),
            medianRoundNetProfit = if (sortedProfits.isNotEmpty()) sortedProfits[sortedProfits.size / 2] else 0L,
            minRoundNetProfit = sortedProfits.minOrNull() ?: 0L,
            maxRoundNetProfit = sortedProfits.maxOrNull() ?: 0L,
            finalTrainsCount = state.ownedTrains.size,
            finalContractsCount = state.activeContracts.size,
            finalReputation = state.reputation,
            finalSatisfaction = state.passengerSatisfaction
        )
    }

    private fun runUsedFleetBazar(targetRounds: Int, seed: Int): SimulationResult {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(seed))

        val affordableLead = vm.gameState.value.usedMarketListings
            .filter {
                val spec = TrainCatalog.getById(it.specId)
                it.purchasePrice <= vm.gameState.value.money &&
                    spec.canLeadTrain &&
                    spec.traction != TractionType.ELECTRIC &&
                    spec.seats > 0
            }
            .minByOrNull { it.purchasePrice }
        if (affordableLead != null) {
            vm.buyUsedTrain(affordableLead)
        } else {
            val cheapestDieselLead = vm.gameState.value.usedMarketListings
                .filter {
                    val spec = TrainCatalog.getById(it.specId)
                    it.purchasePrice <= vm.gameState.value.money &&
                        spec.canLeadTrain &&
                        spec.traction != TractionType.ELECTRIC
                }
                .minByOrNull { it.purchasePrice }
            if (cheapestDieselLead != null) {
                vm.buyUsedTrain(cheapestDieselLead)
                if (TrainCatalog.getById(cheapestDieselLead.specId).seats == 0 &&
                    vm.gameState.value.money >= TrainCatalog.SPEC_BTAX.purchaseCost
                ) {
                    vm.buyTrain(TrainCatalog.SPEC_BTAX)
                    val loco = vm.gameState.value.ownedTrains.first()
                    val car = vm.gameState.value.ownedTrains.last()
                    vm.attachCarToTrain(loco.id, car.id)
                }
            } else {
                vm.buyTrain(TrainCatalog.SPEC_810)
            }
        }

        vm.hireDriver(newDriverApp("Bazarista"))
        vm.tenderForRoute(RouteCatalog.ROUTE_S11)
        val train = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, train.id)

        val profits = mutableListOf<Long>()
        var roundsDone = 0
        var totalTickets = 0L
        var totalSubsidies = 0L
        var totalTrack = 0L
        var totalMaint = 0L
        var totalPersonnel = 0L
        var totalFuel = 0L
        var totalPenalties = 0L
        var totalLoans = 0L

        for (r in 1..targetRounds) {
            if (vm.gameState.value.isGameOver) break
            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) vm.quickRefuelMissingFuel(req)

            if (vm.checkAndTriggerEvent()) vm.resolveEvent(0)
            vm.executeRound()
            roundsDone++

            val summary = vm.gameState.value.lastRoundSummary
            if (summary != null) {
                profits.add(summary.netProfit)
                totalTickets += summary.ticketRevenue
                totalSubsidies += summary.subsidyRevenue
                totalTrack += summary.szTrackCost
                totalMaint += summary.maintenanceCost
                totalPersonnel += summary.personnelCost
                totalFuel += summary.fuelCost
                totalPenalties += summary.penalties
                totalLoans += summary.loanRepayments
            }
        }

        val state = vm.gameState.value
        val sortedProfits = profits.sorted()
        return SimulationResult(
            strategyName = "Used Fleet Bazar",
            seed = seed,
            roundsPlanned = targetRounds,
            roundsCompleted = roundsDone,
            isBankrupt = state.money < -250_000L,
            finalCash = state.money,
            finalFleetValue = state.totalFleetValue,
            finalTotalWealth = state.totalCompanyWealth,
            totalTicketsEarned = totalTickets,
            totalSubsidiesEarned = totalSubsidies,
            totalTrackPaid = totalTrack,
            totalMaintPaid = totalMaint,
            totalPersonnelPaid = totalPersonnel,
            totalFuelPaid = totalFuel,
            totalPenaltiesPaid = totalPenalties,
            totalLoanRepaymentsPaid = totalLoans,
            totalNetProfitSum = profits.sum(),
            medianRoundNetProfit = if (sortedProfits.isNotEmpty()) sortedProfits[sortedProfits.size / 2] else 0L,
            minRoundNetProfit = sortedProfits.minOrNull() ?: 0L,
            maxRoundNetProfit = sortedProfits.maxOrNull() ?: 0L,
            finalTrainsCount = state.ownedTrains.size,
            finalContractsCount = state.activeContracts.size,
            finalReputation = state.reputation,
            finalSatisfaction = state.passengerSatisfaction
        )
    }

    private fun runModernElectricFleet(targetRounds: Int, seed: Int): SimulationResult {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(seed))

        // Take loan for electric EMU
        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")

        // Route S20 is ELECTRIC (Praha - Beroun)
        val routeS20 = RouteCatalog.ROUTE_S20
        vm.tenderForRoute(routeS20)
        vm.buyTrain(TrainCatalog.SPEC_650) // 2.4M RegioPanter
        val panter = vm.gameState.value.ownedTrains.first { it.specId == TrainCatalog.SPEC_650.id }
        vm.hireDriver(newDriverApp("Panterista"))
        vm.toggleTrainAssignment(routeS20.id, panter.id)

        val profits = mutableListOf<Long>()
        var roundsDone = 0
        var totalTickets = 0L
        var totalSubsidies = 0L
        var totalTrack = 0L
        var totalMaint = 0L
        var totalPersonnel = 0L
        var totalFuel = 0L
        var totalPenalties = 0L
        var totalLoans = 0L

        for (r in 1..targetRounds) {
            if (vm.gameState.value.isGameOver) break

            if (vm.gameState.value.activeContracts.none { it.routeId == routeS20.id } && vm.gameState.value.money >= 50_000L) {
                vm.tenderForRoute(routeS20)
                val t = vm.gameState.value.ownedTrains.firstOrNull()
                if (t != null) vm.toggleTrainAssignment(routeS20.id, t.id)
            }

            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) vm.quickRefuelMissingFuel(req)

            if (vm.checkAndTriggerEvent()) vm.resolveEvent(0)
            vm.executeRound()
            roundsDone++

            val summary = vm.gameState.value.lastRoundSummary
            if (summary != null) {
                profits.add(summary.netProfit)
                totalTickets += summary.ticketRevenue
                totalSubsidies += summary.subsidyRevenue
                totalTrack += summary.szTrackCost
                totalMaint += summary.maintenanceCost
                totalPersonnel += summary.personnelCost
                totalFuel += summary.fuelCost
                totalPenalties += summary.penalties
                totalLoans += summary.loanRepayments
            }
        }

        val state = vm.gameState.value
        val sortedProfits = profits.sorted()
        return SimulationResult(
            strategyName = "Modern Electric Fleet",
            seed = seed,
            roundsPlanned = targetRounds,
            roundsCompleted = roundsDone,
            isBankrupt = state.money < -250_000L,
            finalCash = state.money,
            finalFleetValue = state.totalFleetValue,
            finalTotalWealth = state.totalCompanyWealth,
            totalTicketsEarned = totalTickets,
            totalSubsidiesEarned = totalSubsidies,
            totalTrackPaid = totalTrack,
            totalMaintPaid = totalMaint,
            totalPersonnelPaid = totalPersonnel,
            totalFuelPaid = totalFuel,
            totalPenaltiesPaid = totalPenalties,
            totalLoanRepaymentsPaid = totalLoans,
            totalNetProfitSum = profits.sum(),
            medianRoundNetProfit = if (sortedProfits.isNotEmpty()) sortedProfits[sortedProfits.size / 2] else 0L,
            minRoundNetProfit = sortedProfits.minOrNull() ?: 0L,
            maxRoundNetProfit = sortedProfits.maxOrNull() ?: 0L,
            finalTrainsCount = state.ownedTrains.size,
            finalContractsCount = state.activeContracts.size,
            finalReputation = state.reputation,
            finalSatisfaction = state.passengerSatisfaction
        )
    }

    private fun runMaxDebt(targetRounds: Int, seed: Int): SimulationResult {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(seed))

        // Take both distinct loans
        vm.takeBankLoan(500_000L, 65_000L, 10, "Malý provozní úvěr")
        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")

        vm.buyTrain(TrainCatalog.SPEC_810)
        vm.hireDriver(newDriverApp("Strojvůdce"))
        vm.tenderForRoute(RouteCatalog.ROUTE_S11)
        val train = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, train.id)

        val profits = mutableListOf<Long>()
        var roundsDone = 0
        var totalLoans = 0L

        for (r in 1..targetRounds) {
            if (vm.gameState.value.isGameOver) break
            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) vm.quickRefuelMissingFuel(req)

            if (vm.checkAndTriggerEvent()) vm.resolveEvent(0)
            vm.executeRound()
            roundsDone++

            val summary = vm.gameState.value.lastRoundSummary
            if (summary != null) {
                profits.add(summary.netProfit)
                totalLoans += summary.loanRepayments
            }
        }

        val state = vm.gameState.value
        val sortedProfits = profits.sorted()
        return SimulationResult(
            strategyName = "Max Debt",
            seed = seed,
            roundsPlanned = targetRounds,
            roundsCompleted = roundsDone,
            isBankrupt = state.money < -250_000L,
            finalCash = state.money,
            finalFleetValue = state.totalFleetValue,
            finalTotalWealth = state.totalCompanyWealth,
            totalTicketsEarned = 0L,
            totalSubsidiesEarned = 0L,
            totalTrackPaid = 0L,
            totalMaintPaid = 0L,
            totalPersonnelPaid = 0L,
            totalFuelPaid = 0L,
            totalPenaltiesPaid = 0L,
            totalLoanRepaymentsPaid = totalLoans,
            totalNetProfitSum = profits.sum(),
            medianRoundNetProfit = if (sortedProfits.isNotEmpty()) sortedProfits[sortedProfits.size / 2] else 0L,
            minRoundNetProfit = sortedProfits.minOrNull() ?: 0L,
            maxRoundNetProfit = sortedProfits.maxOrNull() ?: 0L,
            finalTrainsCount = state.ownedTrains.size,
            finalContractsCount = state.activeContracts.size,
            finalReputation = state.reputation,
            finalSatisfaction = state.passengerSatisfaction
        )
    }

    private fun runAdverseEvents(targetRounds: Int, seed: Int): SimulationResult {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(seed))

        vm.buyTrain(TrainCatalog.SPEC_810)
        vm.hireDriver(newDriverApp("Statečný"))
        vm.tenderForRoute(RouteCatalog.ROUTE_S11)
        val train = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_S11.id, train.id)

        val profits = mutableListOf<Long>()
        var roundsDone = 0
        var totalPenalties = 0L

        for (r in 1..targetRounds) {
            if (vm.gameState.value.isGameOver) break
            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) vm.quickRefuelMissingFuel(req)

            // Force event resolution with cost option
            if (vm.checkAndTriggerEvent()) {
                vm.resolveEvent(0)
            }
            vm.executeRound()
            roundsDone++

            val summary = vm.gameState.value.lastRoundSummary
            if (summary != null) {
                profits.add(summary.netProfit)
                totalPenalties += summary.penalties
            }
        }

        val state = vm.gameState.value
        val sortedProfits = profits.sorted()
        return SimulationResult(
            strategyName = "Adverse Events",
            seed = seed,
            roundsPlanned = targetRounds,
            roundsCompleted = roundsDone,
            isBankrupt = state.money < -250_000L,
            finalCash = state.money,
            finalFleetValue = state.totalFleetValue,
            finalTotalWealth = state.totalCompanyWealth,
            totalTicketsEarned = 0L,
            totalSubsidiesEarned = 0L,
            totalTrackPaid = 0L,
            totalMaintPaid = 0L,
            totalPersonnelPaid = 0L,
            totalFuelPaid = 0L,
            totalPenaltiesPaid = totalPenalties,
            totalLoanRepaymentsPaid = 0L,
            totalNetProfitSum = profits.sum(),
            medianRoundNetProfit = if (sortedProfits.isNotEmpty()) sortedProfits[sortedProfits.size / 2] else 0L,
            minRoundNetProfit = sortedProfits.minOrNull() ?: 0L,
            maxRoundNetProfit = sortedProfits.maxOrNull() ?: 0L,
            finalTrainsCount = state.ownedTrains.size,
            finalContractsCount = state.activeContracts.size,
            finalReputation = state.reputation,
            finalSatisfaction = state.passengerSatisfaction
        )
    }

    // =========================================================================
    // ETAPA 2 REGRESNÍ TESTY: ÚVĚRY, JISTINA, ÚMOR A ČISTÉ JMĚNÍ SPOLEČNOSTI
    // =========================================================================

    @Test
    fun verifyLoanOriginationDoesNotAlterNetWealth() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val initialWealth = vm.gameState.value.totalCompanyWealth
        val initialMoney = vm.gameState.value.money
        assertEquals("Initial total debt must be zero", 0L, vm.gameState.value.totalDebt)

        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")

        val stateAfter = vm.gameState.value
        assertEquals("Money must increase by borrowed principal", initialMoney + 2_000_000L, stateAfter.money)
        assertEquals("Total debt must equal borrowed principal", 2_000_000L, stateAfter.totalDebt)
        assertEquals("Active loan remaining principal must equal borrowed principal", 2_000_000L, stateAfter.activeLoans.first().remainingPrincipal)
        assertEquals("Total company net wealth must remain strictly unchanged on origination", initialWealth, stateAfter.totalCompanyWealth)
    }

    @Test
    fun verifyMillionairesClubNotUnlockedByLoanAlone() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val flowField = GameViewModel::class.java.getDeclaredField("_gameState")
        flowField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = flowField.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 1_200_000L, ownedTrains = emptyList())

        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")

        val state = vm.gameState.value
        assertTrue("Money is over 2M", state.money >= 2_000_000L)
        assertTrue("Net wealth is below 2M", state.totalCompanyWealth < 2_000_000L)
        assertFalse("ACH_MILLIONAIRES_CLUB must NOT be unlocked by borrowed funds",
            state.unlockedAchievementIds.contains(AchievementCatalog.ACH_MILLIONAIRES_CLUB.id))
    }

    @Test
    fun verifyAmortizationAndExactPrincipalZeroAtFinalRound() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val flowField = GameViewModel::class.java.getDeclaredField("_gameState")
        flowField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = flowField.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 5_000_000L)

        vm.takeBankLoan(500_000L, 65_000L, 10, "Malý provozní úvěr")

        var expectedPrincipal = 500_000L
        for (round in 1..10) {
            val wealthBefore = vm.gameState.value.totalCompanyWealth
            vm.executeRound()
            val stateAfter = vm.gameState.value

            if (round < 10) {
                expectedPrincipal -= 50_000L
                val loan = stateAfter.activeLoans.find { it.name == "Malý provozní úvěr" }
                assertNotNull("Loan must remain active in round $round", loan)
                assertEquals("Remaining principal in round $round", expectedPrincipal, loan!!.remainingPrincipal)
                assertEquals("Rounds remaining in round $round", 10 - round, loan.roundsRemaining)
                assertEquals("Wealth drop in round $round must equal 15,000 Kč interest", wealthBefore - 15_000L, stateAfter.totalCompanyWealth)
            } else {
                val loan = stateAfter.activeLoans.find { it.name == "Malý provozní úvěr" }
                assertNull("Loan must be completely finished and removed after round 10", loan)
                assertEquals("Total debt after round 10 must be 0", 0L, stateAfter.totalDebt)
                assertEquals("Wealth drop in final round must equal 15,000 Kč interest", wealthBefore - 15_000L, stateAfter.totalCompanyWealth)
            }
        }
    }

    @Test
    fun verifyNonDivisiblePrincipalAmortizationAndZeroRemainder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val flowField = GameViewModel::class.java.getDeclaredField("_gameState")
        flowField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = flowField.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 5_000_000L)

        vm.takeBankLoan(100_007L, 15_000L, 10, "Atypický úvěr")

        var expectedPrincipal = 100_007L
        for (round in 1..9) {
            expectedPrincipal -= 10_000L
            vm.executeRound()
            val loan = vm.gameState.value.activeLoans.find { it.name == "Atypický úvěr" }
            assertNotNull(loan)
            assertEquals("Principal in round $round must decrement by nominal 10,000", expectedPrincipal, loan!!.remainingPrincipal)
        }

        assertEquals("Principal before final round must be exactly 10,007", 10_007L, vm.gameState.value.activeLoans.first().remainingPrincipal)

        vm.executeRound()
        assertEquals("Loan must be gone after final round", 0, vm.gameState.value.activeLoans.size)
        assertEquals("Total debt must be 0", 0L, vm.gameState.value.totalDebt)
    }

    @Test
    fun verifyEarlyRepaymentChargesOnlyRemainingPrincipalAndDoesNotAlterNetWealth() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val flowField = GameViewModel::class.java.getDeclaredField("_gameState")
        flowField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = flowField.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 5_000_000L)

        vm.takeBankLoan(500_000L, 65_000L, 10, "Malý provozní úvěr")

        repeat(4) { vm.executeRound() }

        val loan = vm.gameState.value.activeLoans.find { it.name == "Malý provozní úvěr" }!!
        assertEquals("Remaining principal after 4 rounds", 300_000L, loan.remainingPrincipal)
        assertEquals("Rounds remaining", 6, loan.roundsRemaining)

        val moneyBefore = vm.gameState.value.money
        val wealthBefore = vm.gameState.value.totalCompanyWealth

        vm.repayLoanEarly(loan)

        val stateAfter = vm.gameState.value
        assertEquals("Money must decrease by exact remaining principal (300,000), not remaining installments (390,000)",
            moneyBefore - 300_000L, stateAfter.money)
        assertEquals("Net wealth must be strictly identical before and after early repayment",
            wealthBefore, stateAfter.totalCompanyWealth)
        assertTrue("Loan must be removed from active loans", stateAfter.activeLoans.isEmpty())
        assertEquals("Total debt must be 0", 0L, stateAfter.totalDebt)
    }

    @Test
    fun verifyLegacySaveGameMigrationPolicyDeterministicAndPreservedOnResave() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GameRepository(context)
        repo.clearGameState()

        val legacyJson = org.json.JSONObject().apply {
            put("version", 1)
            put("companyName", "ČD Cargo")
            put("money", 1_000_000L)
            put("currentRound", 5)
            val loansArr = org.json.JSONArray().apply {
                put(org.json.JSONObject().apply {
                    put("id", "legacy_loan_1")
                    put("principal", 500_000L)
                    put("roundRepayment", 65_000L)
                    put("roundsRemaining", 6)
                    put("name", "Malý provozní úvěr")
                })
            }
            put("activeLoans", loansArr)
        }

        val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("saved_state", legacyJson.toString()).commit()

        val loadedState = repo.loadGameState()
        assertNotNull("Loaded state must not be null", loadedState)
        assertEquals("Must have 1 active loan", 1, loadedState!!.activeLoans.size)

        val migratedLoan = loadedState.activeLoans.first()
        assertEquals("Initial rounds must be defaulted to 10", 10, migratedLoan.initialRounds)
        assertEquals("Remaining principal must be deterministically migrated to 300,000", 300_000L, migratedLoan.remainingPrincipal)
        assertEquals("Total debt must be 300,000", 300_000L, loadedState.totalDebt)
        assertEquals("Net wealth must reflect migrated debt", 700_000L, loadedState.totalCompanyWealth)

        repo.saveGameState(loadedState)
        val reloadedState = repo.loadGameState()
        assertNotNull(reloadedState)
        val reloadedLoan = reloadedState!!.activeLoans.first()
        assertEquals("Preserved initial rounds after resave", 10, reloadedLoan.initialRounds)
        assertEquals("Preserved remaining principal after resave", 300_000L, reloadedLoan.remainingPrincipal)
        assertEquals("Preserved total company wealth", 700_000L, reloadedState.totalCompanyWealth)
    }

    @Test
    fun verifyLegacySaveGameRejectsInvalidLoanData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GameRepository(context)
        repo.clearGameState()

        val invalidJson = org.json.JSONObject().apply {
            put("version", 1)
            put("companyName", "ČD")
            put("money", 1_000_000L)
            put("currentRound", 5)
            val loansArr = org.json.JSONArray().apply {
                put(org.json.JSONObject().apply {
                    put("id", "inv_1")
                    put("principal", -100_000L)
                    put("roundRepayment", 50_000L)
                    put("roundsRemaining", 5)
                    put("name", "Negative Principal")
                })
                put(org.json.JSONObject().apply {
                    put("id", "inv_2")
                    put("principal", 100_000L)
                    put("roundRepayment", 0L)
                    put("roundsRemaining", 5)
                    put("name", "Zero Repayment")
                })
                put(org.json.JSONObject().apply {
                    put("id", "inv_3")
                    put("principal", 100_000L)
                    put("roundRepayment", 20_000L)
                    put("roundsRemaining", 0)
                    put("name", "Zero Rounds")
                })
            }
            put("activeLoans", loansArr)
        }

        val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("saved_state", invalidJson.toString()).commit()

        val state = repo.loadGameState()
        assertNotNull(state)
        assertTrue("Invalid loans must be completely filtered out", state!!.activeLoans.isEmpty())
        assertEquals("Debt must be 0", 0L, state.totalDebt)
    }

    @Test
    fun verifyLoanValidationRejectsInsufficientFinalRoundAmortization() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        // 100_005 Kč / 10 -> nominal amort 10,000, final round amort 10,005
        // Repayment 10,001: total repayment (100,010) >= principal (100,005),
        // but repayment 10,001 < finalRoundAmort 10,005!
        vm.takeBankLoan(100_005L, 10_001L, 10, "Neplatný úvěr")

        assertEquals("Loan must be rejected because repayment is less than final round amortization",
            0, vm.gameState.value.activeLoans.size)
        assertTrue("User message must warn about insufficient repayment",
            vm.userMessage.value?.contains("nestačí na úmor v posledním kole") == true)
    }

    @Test
    fun verifyArithmeticOverflowProtectionInWealth() {
        val baseState = GameState()

        val highMoneyState = baseState.copy(money = Long.MAX_VALUE - 100L)
        val trainSpec = TrainCatalog.SPEC_810
        val ownedUnit = OwnedTrainUnit(id = "train_test", specId = trainSpec.id, customName = "Motoráček", conditionPercent = 100)
        val assetOverflowState = highMoneyState.copy(ownedTrains = listOf(ownedUnit))
        assertEquals("Asset addition overflow must saturate to Long.MAX_VALUE",
            Long.MAX_VALUE, assetOverflowState.totalCompanyWealth)

        val hugeLoan1 = BankLoan(id = "l1", principal = 100L, roundRepayment = 10L, roundsRemaining = 5, name = "H1", remainingPrincipal = Long.MAX_VALUE / 2 + 1000L)
        val hugeLoan2 = BankLoan(id = "l2", principal = 100L, roundRepayment = 10L, roundsRemaining = 5, name = "H2", remainingPrincipal = Long.MAX_VALUE / 2 + 1000L)
        val debtOverflowState = baseState.copy(activeLoans = listOf(hugeLoan1, hugeLoan2))
        assertEquals("Debt addition overflow must saturate to Long.MAX_VALUE",
            Long.MAX_VALUE, debtOverflowState.totalDebt)

        val underflowState = baseState.copy(money = -100L, activeLoans = listOf(hugeLoan1, hugeLoan2))
        assertEquals("Subtracting debt from negative assets must saturate to Long.MIN_VALUE on underflow",
            Long.MIN_VALUE, underflowState.totalCompanyWealth)

        val zeroRepState = underflowState.copy(reputation = 0, passengerSatisfaction = 0)
        assertEquals("Score calculation must cleanly handle Long.MIN_VALUE without exception and clamp wealthPts to 0",
            0L, zeroRepState.currentScore)
    }

    // =========================================================================
    // ETAPA 3 REGRESNÍ TESTY: UI NABÍDKA ÚVĚRŮ, LIMIT 3 ÚVĚRŮ A OPĚTOVNÁ DOSTUPNOST
    // =========================================================================

    @Test
    fun verifyActiveLoanProductDisablesOfferWithSpecificReason() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val initialLoans = vm.gameState.value.activeLoans
        assertNull("Maly loan should be enabled initially", LoanOfferRules.getDisabledReason("Malý provozní úvěr", initialLoans))
        assertNull("Investicni loan should be enabled initially", LoanOfferRules.getDisabledReason("Investiční úvěr na vlaky", initialLoans))

        vm.takeBankLoan(500_000L, 65_000L, 10, "Malý provozní úvěr")

        val stateAfter = vm.gameState.value
        assertEquals(1, stateAfter.activeLoans.size)

        val malyReason = LoanOfferRules.getDisabledReason("Malý provozní úvěr", stateAfter.activeLoans)
        assertEquals("Tento úvěr již máte sjednaný.", malyReason)

        val investicniReason = LoanOfferRules.getDisabledReason("Investiční úvěr na vlaky", stateAfter.activeLoans)
        assertNull("Investiční úvěr na vlaky must remain available", investicniReason)

        vm.takeBankLoan(500_000L, 65_000L, 10, "Malý provozní úvěr")
        assertEquals("Duplicate loan must be rejected by ViewModel", 1, vm.gameState.value.activeLoans.size)
        assertTrue(vm.userMessage.value?.contains("již máte aktivně sjednán") == true)
    }

    @Test
    fun verifyThreeActiveLoansLimitDisablesAllOffersWithCeilingReason() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        vm.takeBankLoan(500_000L, 65_000L, 10, "Malý provozní úvěr")
        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")
        vm.takeBankLoan(250_000L, 30_000L, 10, "Rozvojový úvěr ČSOB")

        val state = vm.gameState.value
        assertEquals("Must have exactly 3 active loans", 3, state.activeLoans.size)

        assertEquals("Tento úvěr již máte sjednaný.", LoanOfferRules.getDisabledReason("Malý provozní úvěr", state.activeLoans))
        assertEquals("Tento úvěr již máte sjednaný.", LoanOfferRules.getDisabledReason("Investiční úvěr na vlaky", state.activeLoans))

        val newProductReason = LoanOfferRules.getDisabledReason("Komerční syndikovaný úvěr", state.activeLoans)
        assertEquals("Dosáhli jste limitu 3 aktivních úvěrů.", newProductReason)

        vm.takeBankLoan(300_000L, 40_000L, 10, "Čtvrtý úvěr")
        assertEquals("4th loan must be rejected", 3, vm.gameState.value.activeLoans.size)
        assertTrue(vm.userMessage.value?.contains("více než 3 souběžné úvěry") == true)
    }

    @Test
    fun verifyLoanOffersReenabledAfterEarlyRepaymentAndNormalCompletion() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val flowField = GameViewModel::class.java.getDeclaredField("_gameState")
        flowField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = flowField.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 5_000_000L)

        vm.takeBankLoan(500_000L, 65_000L, 10, "Malý provozní úvěr")
        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")

        assertEquals(2, vm.gameState.value.activeLoans.size)
        assertEquals("Tento úvěr již máte sjednaný.", LoanOfferRules.getDisabledReason("Malý provozní úvěr", vm.gameState.value.activeLoans))
        assertEquals("Tento úvěr již máte sjednaný.", LoanOfferRules.getDisabledReason("Investiční úvěr na vlaky", vm.gameState.value.activeLoans))

        val malyLoan = vm.gameState.value.activeLoans.find { it.name == "Malý provozní úvěr" }!!
        vm.repayLoanEarly(malyLoan)

        val stateAfterEarlyRepay = vm.gameState.value
        assertEquals(1, stateAfterEarlyRepay.activeLoans.size)
        assertNull("Malý provozní úvěr must be re-enabled after early repayment",
            LoanOfferRules.getDisabledReason("Malý provozní úvěr", stateAfterEarlyRepay.activeLoans))
        assertEquals("Investiční úvěr must still be disabled",
            "Tento úvěr již máte sjednaný.", LoanOfferRules.getDisabledReason("Investiční úvěr na vlaky", stateAfterEarlyRepay.activeLoans))

        repeat(10) { vm.executeRound() }

        val stateAfterCompletion = vm.gameState.value
        assertEquals("All loans must be paid off", 0, stateAfterCompletion.activeLoans.size)
        assertNull("Malý provozní úvěr must be available",
            LoanOfferRules.getDisabledReason("Malý provozní úvěr", stateAfterCompletion.activeLoans))
        assertNull("Investiční úvěr na vlaky must be available after full maturity",
            LoanOfferRules.getDisabledReason("Investiční úvěr na vlaky", stateAfterCompletion.activeLoans))
    }

    // =========================================================================
    // ETAPA 4 REGRESNÍ TESTY: OCHRANA NAVIGACE V KOLE 0 (DRÁŽNÍ ÚŘAD)
    // =========================================================================

    @Test
    fun verifyRound0BlocksAllNavigationAwayFromStoryOffice() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        vm.resetGame()

        assertEquals(0, vm.gameState.value.currentRound)
        assertFalse(vm.gameState.value.hasTransportLicense)
        assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)

        // Attempt navigation to DASHBOARD (simulating BackHandler or TopBar click)
        vm.navigateTo(AppScreen.DASHBOARD)
        assertEquals("Must remain on STORY_OFFICE", AppScreen.STORY_OFFICE, vm.currentScreen.value)
        assertTrue("User message must warn about completing Round 0 interview",
            vm.userMessage.value?.contains("nejprve dokončit licenční rozhovor") == true)

        // Attempt navigation to other functional subscreens
        vm.navigateTo(AppScreen.DEPOT)
        assertEquals("Must remain on STORY_OFFICE", AppScreen.STORY_OFFICE, vm.currentScreen.value)

        vm.navigateTo(AppScreen.ROUTES)
        assertEquals("Must remain on STORY_OFFICE", AppScreen.STORY_OFFICE, vm.currentScreen.value)

        vm.navigateTo(AppScreen.PERSONNEL)
        assertEquals("Must remain on STORY_OFFICE", AppScreen.STORY_OFFICE, vm.currentScreen.value)

        vm.navigateTo(AppScreen.FINANCE)
        assertEquals("Must remain on STORY_OFFICE", AppScreen.STORY_OFFICE, vm.currentScreen.value)

        vm.navigateTo(AppScreen.LEADERBOARD)
        assertEquals("Must remain on STORY_OFFICE", AppScreen.STORY_OFFICE, vm.currentScreen.value)

        // Achievements screen is accessible even in Round 0 / before starting a game
        vm.navigateTo(AppScreen.ACHIEVEMENTS)
        assertEquals("Achievements must be accessible in Round 0", AppScreen.ACHIEVEMENTS, vm.currentScreen.value)

        // Navigation to STORY_OFFICE itself is valid
        vm.navigateTo(AppScreen.STORY_OFFICE)
        assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)
    }

    @Test
    fun verifyRound0NavigationUnlocksImmediatelyUponCompletingInterview() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        vm.resetGame()

        assertEquals(0, vm.gameState.value.currentRound)
        assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)

        // 1. Grant license from requirements node
        val reqNode = DrazniUradScript.getNode("license_requirements")
        val grantOption = reqNode.options.first { it.grantsLicense }
        vm.advanceStory(grantOption)

        // 2. Complete Round 0 from outcome node
        val finishNode = DrazniUradScript.getNode(grantOption.nextNodeId)
        val completeOption = finishNode.options.first { it.completesRound0 }
        vm.advanceStory(completeOption)

        val stateAfter = vm.gameState.value
        assertEquals("Current round must be 1", 1, stateAfter.currentRound)
        assertTrue("Must have transport license", stateAfter.hasTransportLicense)
        assertEquals("Must navigate to DASHBOARD on Round 0 completion", AppScreen.DASHBOARD, vm.currentScreen.value)

        // Normal navigation is now fully unlocked across all subscreens
        vm.navigateTo(AppScreen.DEPOT)
        assertEquals(AppScreen.DEPOT, vm.currentScreen.value)

        vm.navigateTo(AppScreen.ROUTES)
        assertEquals(AppScreen.ROUTES, vm.currentScreen.value)

        vm.navigateTo(AppScreen.PERSONNEL)
        assertEquals(AppScreen.PERSONNEL, vm.currentScreen.value)

        vm.navigateTo(AppScreen.FINANCE)
        assertEquals(AppScreen.FINANCE, vm.currentScreen.value)

        vm.navigateTo(AppScreen.STORY_OFFICE)
        assertEquals(AppScreen.STORY_OFFICE, vm.currentScreen.value)

        vm.navigateTo(AppScreen.DASHBOARD)
        assertEquals(AppScreen.DASHBOARD, vm.currentScreen.value)
    }

    @Test
    fun verifySavedGameReloadInRound0PreservesStoryOfficeScreenAndConsistency() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GameRepository(context)
        repo.clearGameState()

        val round0Json = org.json.JSONObject().apply {
            put("version", 1)
            put("companyName", "České dráhy a.s.")
            put("money", 1_500_000L)
            put("currentRound", 0)
            put("hasTransportLicense", false)
            put("hasSafetyCertificate", false)
            put("currentDialogNodeId", "safety_cert_form")
        }

        val prefs = context.getSharedPreferences("dopravce_game_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("saved_state", round0Json.toString()).commit()

        val vm = GameViewModel(context as android.app.Application)
        if (vm.currentScreen.value == AppScreen.MAIN_MENU) {
            vm.continueGame()
        }

        assertEquals("Round 0 saved state must restore to STORY_OFFICE screen",
            AppScreen.STORY_OFFICE, vm.currentScreen.value)
        assertEquals(0, vm.gameState.value.currentRound)
        assertEquals("safety_cert_form", vm.gameState.value.currentDialogNodeId)
        assertFalse(vm.gameState.value.hasTransportLicense)

        vm.navigateTo(AppScreen.DASHBOARD)
        assertEquals("Navigation must still be blocked after reload", AppScreen.STORY_OFFICE, vm.currentScreen.value)
    }

    @Test
    fun verifyRoundOccupancyFluctuatesAboveAndBelowExpected() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        vm.setRandomSource(Random(2026))

        vm.buyTrain(TrainCatalog.SPEC_810)
        vm.hireDriver(newDriverApp("Karel"))
        val route = RouteCatalog.ROUTE_S11
        vm.tenderForRoute(route)
        val train = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(route.id, train.id)

        val expectedCond = vm.gameState.value.activeContracts.first().marketConditions!!
        val expectedAvg = (expectedCond.minOccupancyPercent + expectedCond.maxOccupancyPercent) / 2.0
        assertTrue("Expected occupancy average must stay below 50 % ($expectedAvg)", expectedAvg in 30.0..49.9)

        val observedOccupancies = mutableListOf<Int>()
        for (r in 1..20) {
            if (vm.gameState.value.activeContracts.none { it.routeId == route.id }) {
                vm.tenderForRoute(route)
                vm.toggleTrainAssignment(route.id, train.id)
            }
            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) vm.quickRefuelMissingFuel(req)
            vm.executeRound()
            val roundRes = vm.gameState.value.roundResultsHistory.lastOrNull { it.routeId == route.id }
            if (roundRes != null && roundRes.actualRuns > 0) {
                observedOccupancies.add(roundRes.actualOccupancyPercent)
            }
        }

        assertTrue("Expected at least 15 recorded round occupancies", observedOccupancies.size >= 15)
        assertTrue("Actual occupancy should occasionally exceed expected ($expectedAvg): $observedOccupancies",
            observedOccupancies.any { it > expectedAvg })
        assertTrue("Actual occupancy should occasionally dip slightly below expected ($expectedAvg): $observedOccupancies",
            observedOccupancies.any { it < expectedAvg })
        assertTrue("All observed occupancies should remain realistic (22..65 %): $observedOccupancies",
            observedOccupancies.all { it in 22..65 })
    }
}
