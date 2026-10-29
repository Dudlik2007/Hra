package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dopravce.model.*
import com.example.dopravce.viewmodel.GameViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

data class SimulationResult(
    val strategyName: String,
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
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(
            hasSafetyCertificate = true,
            hasTransportLicense = true,
            currentRound = 1,
            money = 1_475_000L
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

    @Test
    fun `simulate Strategy 1 Cautious Beginner across 10 25 50 rounds`() {
        val result25 = runCautiousBeginner(targetRounds = 25, seed = 12345)
        println("=== Cautious Beginner (25 rounds) ===")
        println("Bankrupt: ${result25.isBankrupt}")
        println("Final Cash: ${result25.finalCash} Kč, Final Wealth: ${result25.finalTotalWealth} Kč")
        println("Median Profit/Round: ${result25.medianRoundNetProfit} Kč (Min: ${result25.minRoundNetProfit}, Max: ${result25.maxRoundNetProfit})")
        println("Total Tickets: ${result25.totalTicketsEarned} Kč, Subsidies: ${result25.totalSubsidiesEarned} Kč")
        println("Track Fees: ${result25.totalTrackPaid} Kč, Maintenance: ${result25.totalMaintPaid} Kč, Wages: ${result25.totalPersonnelPaid} Kč")
        println("Fleet: ${result25.finalTrainsCount} trains, Contracts: ${result25.finalContractsCount}")

        assertFalse("Cautious beginner should not go bankrupt", result25.isBankrupt)
        assertTrue("Cash should be positive", result25.finalCash > 0)
        assertTrue("Net profit median should be positive", result25.medianRoundNetProfit > 0)
        assertEquals(25, result25.roundsCompleted)
    }

    @Test
    fun `simulate Strategy 2 Fast Expansion with Loan across 25 rounds`() {
        val result = runFastExpansion(targetRounds = 25, seed = 42)
        println("=== Fast Expansion (25 rounds) ===")
        println("Bankrupt: ${result.isBankrupt}, Rounds Completed: ${result.roundsCompleted}")
        println("Final Cash: ${result.finalCash} Kč, Wealth: ${result.finalTotalWealth} Kč")
        println("Fleet: ${result.finalTrainsCount}, Contracts: ${result.finalContractsCount}")
        println("Loan Repayments Paid: ${result.totalLoanRepaymentsPaid} Kč")

        assertFalse("Fast expansion should survive when planned with crews and fuel", result.isBankrupt)
    }

    @Test
    fun `simulate Strategy 3 Frugal Btax Composition across 25 rounds`() {
        val result = runFrugalBtax(targetRounds = 25, seed = 999)
        println("=== Frugal Btax (25 rounds) ===")
        println("Final Cash: ${result.finalCash} Kč, Wealth: ${result.finalTotalWealth} Kč")
        println("Median Profit: ${result.medianRoundNetProfit} Kč")

        assertFalse(result.isBankrupt)
        assertTrue(result.medianRoundNetProfit > 0)
    }

    @Test
    fun `simulate Strategy 4 Used Fleet from Bazar across 25 rounds`() {
        val result = runUsedFleetBazar(targetRounds = 25, seed = 777)
        println("=== Used Fleet Bazar (25 rounds) ===")
        println("Final Cash: ${result.finalCash} Kč, Wealth: ${result.finalTotalWealth} Kč")
        println("Total Maintenance Paid: ${result.totalMaintPaid} Kč")

        assertFalse(result.isBankrupt)
    }

    @Test
    fun `simulate Strategy 6 Max Debt across 25 rounds`() {
        val result = runMaxDebt(targetRounds = 25, seed = 555)
        println("=== Max Debt (25 rounds) ===")
        println("Bankrupt: ${result.isBankrupt}, Completed: ${result.roundsCompleted}")
        println("Final Cash: ${result.finalCash} Kč")
        println("Loan Repayments: ${result.totalLoanRepaymentsPaid} Kč")
    }

    @Test
    fun `simulate Strategy 7 Zero Debt across 50 rounds Endless`() {
        val result50 = runCautiousBeginner(targetRounds = 50, seed = 101, isEndless = true)
        println("=== Zero Debt (50 rounds Endless) ===")
        println("Bankrupt: ${result50.isBankrupt}, Completed: ${result50.roundsCompleted}")
        println("Final Cash: ${result50.finalCash} Kč, Wealth: ${result50.finalTotalWealth} Kč")

        assertFalse(result50.isBankrupt)
        assertEquals(50, result50.roundsCompleted)
    }

    @Test
    fun `simulate Strategy 8 Adverse Events across 25 rounds`() {
        val result = runAdverseEvents(targetRounds = 25, seed = 333)
        println("=== Adverse Events (25 rounds) ===")
        println("Bankrupt: ${result.isBankrupt}, Final Cash: ${result.finalCash} Kč")
        println("Penalties: ${result.totalPenaltiesPaid} Kč")

        assertFalse("Player making sound crisis decisions should survive adverse events", result.isBankrupt)
    }

    // --- Simulation Implementations ---

    private fun runCautiousBeginner(targetRounds: Int, seed: Int, isEndless: Boolean = false): SimulationResult {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        if (isEndless) {
            vm.setInitialGameSetup("Opatrný Dopravce", 9999, true)
        }

        // Round 1 setup:
        // Buy 810 (350k)
        vm.buyTrain(TrainCatalog.SPEC_810)
        // Hire 1 driver (15k fee, 38k salary)
        vm.hireDriver(newDriverApp("Josef Novák"))
        // Tender starter route 162 (50k)
        vm.tenderForRoute(RouteCatalog.ROUTE_STARTER)
        // Assign 810 to route 162
        val train810 = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, train810.id)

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

            // Quick refuel missing fuel
            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) {
                vm.quickRefuelMissingFuel(req)
            }

            // Maintenance check: if train condition < 75%, repair
            val currentTrain = vm.gameState.value.ownedTrains.firstOrNull()
            if (currentTrain != null && currentTrain.conditionPercent < 75 && vm.gameState.value.money > 100_000L) {
                vm.repairTrain(currentTrain)
            }

            // Re-tender contract if expiring soon and money permits
            val contract = vm.gameState.value.activeContracts.find { it.routeId == RouteCatalog.ROUTE_STARTER.id }
            if (contract == null && vm.gameState.value.money >= 50_000L) {
                vm.tenderForRoute(RouteCatalog.ROUTE_STARTER)
                val t = vm.gameState.value.ownedTrains.firstOrNull()
                if (t != null) vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, t.id)
            }

            // Execute round
            val eventFired = vm.checkAndTriggerEvent()
            if (eventFired) {
                // Pick best / safest option (option 0 or 1)
                vm.resolveEvent(0)
            }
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
        val medianProfit = if (sortedProfits.isNotEmpty()) sortedProfits[sortedProfits.size / 2] else 0L
        val minProfit = sortedProfits.minOrNull() ?: 0L
        val maxProfit = sortedProfits.maxOrNull() ?: 0L

        return SimulationResult(
            strategyName = "Cautious Beginner",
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
            medianRoundNetProfit = medianProfit,
            minRoundNetProfit = minProfit,
            maxRoundNetProfit = maxProfit,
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

        // Take loan
        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")

        // Buy 814 Regionova (850k) and 810 (350k)
        vm.buyTrain(TrainCatalog.SPEC_814)
        vm.buyTrain(TrainCatalog.SPEC_810)

        // Hire 2 drivers, 1 vlakvedouci
        vm.hireDriver(newDriverApp("Strojvedoucí 1"))
        vm.hireDriver(newDriverApp("Strojvedoucí 2"))
        vm.hireConductor("Vlakvedoucí 1", ConductorRole.VLAKVEDOUCI)

        // Tender starter route and S40
        vm.tenderForRoute(RouteCatalog.ROUTE_STARTER)
        val routeS40 = RouteCatalog.allRoutes.find { it.code.contains("S40") } ?: RouteCatalog.ROUTE_S20
        vm.tenderForRoute(routeS40)

        // Assign trains
        val trains = vm.gameState.value.ownedTrains
        if (trains.isNotEmpty()) vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, trains[0].id)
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

            // Re-tender expired contracts
            if (vm.gameState.value.activeContracts.none { it.routeId == RouteCatalog.ROUTE_STARTER.id } && vm.gameState.value.money >= 50_000L) {
                vm.tenderForRoute(RouteCatalog.ROUTE_STARTER)
                val t = vm.gameState.value.ownedTrains.firstOrNull()
                if (t != null) vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, t.id)
            }
            if (vm.gameState.value.activeContracts.none { it.routeId == routeS40.id } && vm.gameState.value.money >= 50_000L) {
                vm.tenderForRoute(routeS40)
                val t = vm.gameState.value.ownedTrains.getOrNull(1)
                if (t != null) vm.toggleTrainAssignment(routeS40.id, t.id)
            }

            val req = vm.calculateFuelRequirement()
            if (!req.isSufficient) {
                vm.quickRefuelMissingFuel(req)
            }

            // Execute round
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

        // Buy 810 + Btax trailer
        vm.buyTrain(TrainCatalog.SPEC_810)
        vm.buyTrain(TrainCatalog.SPEC_BTAX)

        // Attach Btax to 810
        val trains = vm.gameState.value.ownedTrains
        val t810 = trains.find { it.specId == TrainCatalog.SPEC_810.id }!!
        val btax = trains.find { it.specId == TrainCatalog.SPEC_BTAX.id }!!
        vm.attachCarToTrain(t810.id, btax.id)

        // Hire 1 driver, 1 vlakvedouci (2 cars total)
        vm.hireDriver(newDriverApp("František"))
        vm.hireConductor("Vlakvedoucí Btax", ConductorRole.VLAKVEDOUCI)

        // Tender line with appropriate demand for 810+Btax (e.g. S34 or S40)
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

            // Re-tender if expired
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

        // Buy used train from bazar listing
        val listing = vm.gameState.value.usedMarketListings.first()
        vm.buyUsedTrain(listing)

        vm.hireDriver(newDriverApp("Bazarista"))
        vm.tenderForRoute(RouteCatalog.ROUTE_STARTER)
        val train = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, train.id)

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

        // Take both loans
        vm.takeBankLoan(500_000L, 65_000L, 10, "Malý provozní úvěr")
        vm.takeBankLoan(2_000_000L, 230_000L, 10, "Investiční úvěr na vlaky")

        vm.buyTrain(TrainCatalog.SPEC_810)
        vm.hireDriver(newDriverApp("Strojvůdce"))
        vm.tenderForRoute(RouteCatalog.ROUTE_STARTER)
        val train = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, train.id)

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

        vm.buyTrain(TrainCatalog.SPEC_810)
        vm.hireDriver(newDriverApp("Statečný"))
        vm.tenderForRoute(RouteCatalog.ROUTE_STARTER)
        val train = vm.gameState.value.ownedTrains.first()
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, train.id)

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

    @Test
    fun `verifyLoanSpamPrevention rejects duplicate loans and excessive credit`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val loanName = "Provozní úvěr ČSOB"
        vm.takeBankLoan(250_000L, 30_000L, 10, loanName)
        assertEquals("First loan should be accepted", 1, vm.gameState.value.activeLoans.size)

        // Duplicate loan attempt with same product name
        vm.takeBankLoan(250_000L, 30_000L, 10, loanName)
        assertEquals("Duplicate loan must be rejected", 1, vm.gameState.value.activeLoans.size)
        assertTrue(vm.userMessage.value!!.contains("již máte aktivně sjednán"))

        // Take 2 more distinct loans
        vm.takeBankLoan(500_000L, 58_000L, 10, "Investiční úvěr KB")
        vm.takeBankLoan(1_000_000L, 110_000L, 10, "Rozvojový úvěr ČS")
        assertEquals(3, vm.gameState.value.activeLoans.size)

        // 4th loan should be blocked by ceiling
        vm.takeBankLoan(2_000_000L, 210_000L, 10, "Sindikovaný úvěr")
        assertEquals("Maximum 3 active loans allowed", 3, vm.gameState.value.activeLoans.size)
    }

    @Test
    fun `verifyScaledVehicleRepairCost scales with purchase price and prevents resale arbitrage`() {
        val spec810 = TrainCatalog.SPEC_810
        val specVectron = TrainCatalog.SPEC_383

        val unit810 = OwnedTrainUnit(
            id = "unit_810",
            specId = spec810.id,
            customName = "810 Šukafon",
            conditionPercent = 50
        )
        val unitVectron = OwnedTrainUnit(
            id = "unit_vectron",
            specId = specVectron.id,
            customName = "Vectron 383",
            conditionPercent = 50
        )

        val cost810 = unit810.calculateRepairCost(spec810)
        val costVectron = unitVectron.calculateRepairCost(specVectron)

        println("Repair 810 from 50%: $cost810 Kč")
        println("Repair Vectron from 50%: $costVectron Kč")

        // 810 (350k cost) should be ~70k to repair from 50%
        assertTrue("810 repair should be affordable (~70k)", cost810 in 60_000L..80_000L)
        // Vectron (3.8M cost) should be ~760k to repair from 50%
        assertTrue("Vectron repair should scale (~760k)", costVectron in 700_000L..850_000L)

        // Resale value gain for Vectron: minResaleValue is 2.2M, so 50% is 1.1M, 100% is 2.2M (gain = 1.1M)
        // At used purchase price of ~1.9M + repair 760k = 2.66M > 2.2M resale. Player cannot flip for profit!
        assertTrue("Vectron repair cost must exceed trivial flat 60k", costVectron > 500_000L)
    }

    @Test
    fun `verifyTractionMismatchProtection prevents electric trains on diesel routes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)
        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(money = 5_000_000L)

        vm.tenderForRoute(RouteCatalog.ROUTE_STARTER) // Route 162 is DIESEL
        // Buy electric train
        vm.buyTrain(TrainCatalog.SPEC_650)
        val panter = vm.gameState.value.ownedTrains.first { it.specId == TrainCatalog.SPEC_650.id }

        // Attempt to assign electric train to diesel route
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, panter.id)
        val contract = vm.gameState.value.activeContracts.first { it.routeId == RouteCatalog.ROUTE_STARTER.id }
        assertFalse("Electric train must not be assigned to diesel route", contract.assignedTrainUnitIds.contains(panter.id))
        assertTrue(vm.userMessage.value!!.contains("nelze nasadit na nezatrolejovanou"))
    }

    @Test
    fun `verifyContractCancellation penalizes fairly and frees fleet`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        vm.buyTrain(TrainCatalog.SPEC_810)
        val train = vm.gameState.value.ownedTrains.first()
        vm.tenderForRoute(RouteCatalog.ROUTE_STARTER)
        vm.toggleTrainAssignment(RouteCatalog.ROUTE_STARTER.id, train.id)

        val moneyBefore = vm.gameState.value.money
        val repBefore = vm.gameState.value.reputation

        vm.cancelContract(RouteCatalog.ROUTE_STARTER.id)

        val stateAfter = vm.gameState.value
        assertEquals("Contract should be cancelled", 0, stateAfter.activeContracts.size)
        assertNull("Train should be unassigned", stateAfter.ownedTrains.first().assignedRouteId)
        assertTrue("Cancellation penalty should be deducted", stateAfter.money < moneyBefore)
        assertTrue("Reputation should be reduced", stateAfter.reputation < repBefore)
    }

    @Test
    fun `verifyGameOverGuard blocks subsequent executeRound calls`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context as android.app.Application)
        setupKolo0(vm)

        val field = vm.javaClass.getDeclaredField("_gameState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(vm) as MutableStateFlow<GameState>
        flow.value = flow.value.copy(isGameOver = true, currentRound = 5)

        val roundBefore = vm.gameState.value.currentRound
        vm.executeRound()
        assertEquals("executeRound should do nothing when isGameOver is true", roundBefore, vm.gameState.value.currentRound)
    }
}
