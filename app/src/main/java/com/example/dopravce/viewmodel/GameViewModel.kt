package com.example.dopravce.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dopravce.data.GameRepository
import com.example.dopravce.model.*
import com.example.dopravce.story.DrazniUradScript
import com.example.dopravce.story.StoryDialogOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

enum class AppScreen(val title: String) {
    DASHBOARD("Dispečink"),
    STORY_OFFICE("Drážní úřad"),
    DEPOT("Vozové depo"),
    ROUTES("Linky a soutěže"),
    FINANCE("Finance a služby"),
    SUMMARY("Vyhodnocení"),
    GAME_OVER("Konec hry")
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(application)

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _currentScreen = MutableStateFlow(AppScreen.DASHBOARD)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    init {
        loadSavedGame()
    }

    private fun loadSavedGame() {
        val saved = repository.loadGameState()
        if (saved != null) {
            _gameState.value = saved
            if (saved.isGameOver) {
                _currentScreen.value = AppScreen.GAME_OVER
            } else if (saved.currentRound == 0 && !saved.hasTransportLicense) {
                _currentScreen.value = AppScreen.STORY_OFFICE
            } else {
                _currentScreen.value = AppScreen.DASHBOARD
            }
        } else {
            // First time launching - automatically guide into Kolo 0 Drážní úřad
            _currentScreen.value = AppScreen.STORY_OFFICE
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    fun setCompanyName(newName: String) {
        if (newName.isNotBlank()) {
            _gameState.value = _gameState.value.copy(companyName = newName.trim())
            persist()
        }
    }

    // --- STORY & KOLO 0 ---
    fun advanceStory(option: StoryDialogOption) {
        val state = _gameState.value

        // Check fee
        if (option.feeRequired > 0 && state.money < option.feeRequired) {
            _userMessage.value = "Nemáte dostatek financí na úhradu správního poplatku ${option.feeRequired} Kč!"
            return
        }

        // Check coffee
        if (option.requiresCoffee && state.coffeeBags < 1) {
            _userMessage.value = "Nemáte k dispozici žádnou kávu pro pana radu!"
            return
        }

        var newMoney = state.money - option.feeRequired
        var newCoffee = state.coffeeBags
        if (option.consumesCoffee && newCoffee > 0) {
            newCoffee -= 1
        }

        var newCert = state.hasSafetyCertificate || option.grantsSafetyCert
        var newLicense = state.hasTransportLicense || option.grantsLicense
        var newReputation = state.reputation
        if (option.consumesCoffee) {
            newReputation += 5
        }

        val updatedState = state.copy(
            money = newMoney,
            coffeeBags = newCoffee,
            hasSafetyCertificate = newCert,
            hasTransportLicense = newLicense,
            reputation = newReputation.coerceIn(0, 100),
            currentDialogNodeId = option.nextNodeId
        )

        if (option.completesRound0) {
            // Complete round 0: automatically assign Route 162 and train 1
            val starterRoute = RouteCatalog.ROUTE_STARTER
            val starterUnit = updatedState.ownedTrains.firstOrNull()

            val contract = ActiveContract(
                routeId = starterRoute.id,
                assignedTrainUnitId = starterUnit?.id,
                contractRoundsLeft = 6,
                contractedSubsidyPerVlKm = starterRoute.subsidyPerVlKm
            )

            val updatedTrains = updatedState.ownedTrains.map {
                if (it.id == starterUnit?.id) it.copy(assignedRouteId = starterRoute.id) else it
            }

            // Simulate round 0 test trip
            val testKm = starterRoute.distanceKm * starterRoute.dailyTrips
            val ticketIncome = (starterRoute.avgPassengerDemand * starterRoute.ticketPrice * starterRoute.dailyTrips).toLong()
            val subsidyIncome = (testKm * starterRoute.subsidyPerVlKm).toLong()
            val fuelCost = (testKm * 0.42 * updatedState.fuelPrices.dieselPerLiter).toLong()
            val trackCost = (testKm * updatedState.fuelPrices.szTrackFeePerVlKm).toLong()
            val roundNet = ticketIncome + subsidyIncome - fuelCost - trackCost

            val summary = RoundSummary(
                roundNumber = 0,
                ticketRevenue = ticketIncome,
                subsidyRevenue = subsidyIncome,
                fuelCost = fuelCost,
                szTrackCost = trackCost,
                maintenanceCost = 1500L,
                loanRepayments = 0L,
                penalties = 0L,
                qualityBonuses = 5000L,
                netProfit = roundNet,
                passengersCarried = starterRoute.avgPassengerDemand * starterRoute.dailyTrips,
                punctualityPercent = 95,
                summaryNarrative = "Kolo 0 úspěšně dokončeno! Získali jste licenci na Drážním úřadě a vaše motorové vozy 810 vyjely na trať Rakovník – Kralovice."
            )

            _gameState.value = updatedState.copy(
                currentRound = 1,
                money = updatedState.money + roundNet,
                dieselLiters = (updatedState.dieselLiters - (testKm * 0.42)).coerceAtLeast(0.0),
                ownedTrains = updatedTrains,
                activeContracts = listOf(contract),
                lastRoundSummary = summary
            )
            _currentScreen.value = AppScreen.SUMMARY
            _userMessage.value = "Gratulujeme! Získali jste licenci a zahájili provoz v Kole 1."
        } else {
            _gameState.value = updatedState
        }
        persist()
    }

    // --- DEPOT & TRAINS ---
    fun buyTrain(spec: TrainSpecification) {
        val state = _gameState.value
        if (state.money < spec.purchaseCost) {
            _userMessage.value = "Nedostatek financí na nákup vozidla ${spec.modelName}!"
            return
        }

        val newUnit = OwnedTrainUnit(
            id = "unit_" + UUID.randomUUID().toString().take(6),
            specId = spec.id,
            customName = "${spec.modelName} (#${state.ownedTrains.size + 1})",
            conditionPercent = 100
        )

        _gameState.value = state.copy(
            money = state.money - spec.purchaseCost,
            ownedTrains = state.ownedTrains + newUnit
        )
        _userMessage.value = "Úspěšně pořízeno vozidlo ${spec.modelName} (${spec.nickname})!"
        persist()
    }

    fun sellTrain(unit: OwnedTrainUnit) {
        val state = _gameState.value
        if (state.ownedTrains.size <= 1) {
            _userMessage.value = "Nemůžete prodat své jediné vozidlo!"
            return
        }

        val spec = TrainCatalog.getById(unit.specId)
        val resalePrice = (spec.minResaleValue * (unit.conditionPercent / 100.0)).toLong()

        // Unassign from route if assigned
        val updatedContracts = state.activeContracts.map { contract ->
            if (contract.assignedTrainUnitId == unit.id) {
                contract.copy(assignedTrainUnitId = null)
            } else contract
        }

        _gameState.value = state.copy(
            money = state.money + resalePrice,
            ownedTrains = state.ownedTrains.filter { it.id != unit.id },
            activeContracts = updatedContracts
        )
        _userMessage.value = "Vozidlo ${unit.customName} prodáno za ${resalePrice} Kč."
        persist()
    }

    fun repairTrain(unit: OwnedTrainUnit) {
        val state = _gameState.value
        val cost = ((100 - unit.conditionPercent) * 1200L).coerceAtLeast(5000L)
        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na generální údržbu (${cost} Kč)!"
            return
        }

        val updatedTrains = state.ownedTrains.map {
            if (it.id == unit.id) it.copy(conditionPercent = 100) else it
        }

        _gameState.value = state.copy(
            money = state.money - cost,
            ownedTrains = updatedTrains
        )
        _userMessage.value = "Vozidlo ${unit.customName} prošlo kompletním servisem."
        persist()
    }

    // --- ROUTES & CONTRACTS ---
    fun assignTrainToRoute(routeId: String, trainUnitId: String?) {
        val state = _gameState.value
        val route = RouteCatalog.getById(routeId)

        if (trainUnitId != null) {
            val trainUnit = state.ownedTrains.find { it.id == trainUnitId } ?: return
            val spec = TrainCatalog.getById(trainUnit.specId)

            // Validate traction
            if (route.traction == TractionType.ELECTRIC && spec.traction == TractionType.DIESEL) {
                // Diesel CAN run on electric tracks under wires, though less economic
            } else if (route.traction == TractionType.DIESEL && spec.traction == TractionType.ELECTRIC) {
                _userMessage.value = "Elektrické vozidlo ${spec.modelName} nelze nasadit na neelektrizovanou trať!"
                return
            }

            // Unassign this train from any other route first
            val cleanedContracts = state.activeContracts.map { c ->
                if (c.assignedTrainUnitId == trainUnitId) c.copy(assignedTrainUnitId = null) else c
            }

            // Assign to targeted route
            val updatedContracts = cleanedContracts.map { c ->
                if (c.routeId == routeId) c.copy(assignedTrainUnitId = trainUnitId) else c
            }

            val updatedTrains = state.ownedTrains.map { t ->
                when (t.id) {
                    trainUnitId -> t.copy(assignedRouteId = routeId)
                    else -> if (t.assignedRouteId == routeId) t.copy(assignedRouteId = null) else t
                }
            }

            _gameState.value = state.copy(
                activeContracts = updatedContracts,
                ownedTrains = updatedTrains
            )
            _userMessage.value = "${spec.modelName} přiřazeno na linku ${route.name}."
        } else {
            // Unassign
            val updatedContracts = state.activeContracts.map { c ->
                if (c.routeId == routeId) c.copy(assignedTrainUnitId = null) else c
            }
            val updatedTrains = state.ownedTrains.map { t ->
                if (t.assignedRouteId == routeId) t.copy(assignedRouteId = null) else t
            }
            _gameState.value = state.copy(
                activeContracts = updatedContracts,
                ownedTrains = updatedTrains
            )
            _userMessage.value = "Souprava odebrána z linky ${route.name}."
        }
        persist()
    }

    fun tenderForRoute(route: RailwayRoute) {
        val state = _gameState.value
        if (!state.hasTransportLicense) {
            _userMessage.value = "Nemáte platnou Licenci od Drážního úřadu!"
            return
        }

        if (state.activeContracts.any { it.routeId == route.id }) {
            _userMessage.value = "Tuto linku již provozujete!"
            return
        }

        // Tendering cost (kauce a zpracování nabídky)
        val bidCost = 50_000L
        if (state.money < bidCost) {
            _userMessage.value = "Nemáte na kauci výběrového řízení (${bidCost} Kč)!"
            return
        }

        val newContract = ActiveContract(
            routeId = route.id,
            assignedTrainUnitId = null,
            contractRoundsLeft = 5,
            contractedSubsidyPerVlKm = route.subsidyPerVlKm
        )

        _gameState.value = state.copy(
            money = state.money - bidCost,
            activeContracts = state.activeContracts + newContract,
            reputation = (state.reputation + 4).coerceAtMost(100)
        )
        _userMessage.value = "Zvítězili jste ve výběrovém řízení na linku ${route.name}!"
        persist()
    }

    // --- FUEL & ENERGY ---
    fun buyDiesel(liters: Int) {
        val state = _gameState.value
        val cost = (liters * state.fuelPrices.dieselPerLiter).toLong()
        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na nákup ${liters} l nafty (${cost} Kč)!"
            return
        }

        _gameState.value = state.copy(
            money = state.money - cost,
            dieselLiters = state.dieselLiters + liters
        )
        _userMessage.value = "Zakoupeno ${liters} litrů motorové nafty."
        persist()
    }

    fun buyElectricity(mwh: Double) {
        val state = _gameState.value
        val cost = (mwh * state.fuelPrices.electricityPerMWh).toLong()
        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na nákup ${mwh} MWh elektřiny (${cost} Kč)!"
            return
        }

        _gameState.value = state.copy(
            money = state.money - cost,
            electricityMWh = state.electricityMWh + mwh
        )
        _userMessage.value = "Zakoupeno ${mwh} MWh trakční elektřiny."
        persist()
    }

    fun buyCoffeeBags(bags: Int) {
        val state = _gameState.value
        val cost = bags * 2000L
        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na nákup kávy!"
            return
        }

        _gameState.value = state.copy(
            money = state.money - cost,
            coffeeBags = state.coffeeBags + bags
        )
        _userMessage.value = "Zakoupeno $bags balení výběrové kávy pro stevardy a úřad."
        persist()
    }

    // --- COMPLEMENTARY SERVICES ---
    fun activateService(serviceType: ComplementaryServiceType, permanent: Boolean) {
        val state = _gameState.value
        val cost = if (permanent) serviceType.permanentCost else serviceType.oneRoundCost

        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na službu ${serviceType.title}!"
            return
        }

        if (state.activeServices.any { it.type == serviceType }) {
            _userMessage.value = "Tato služba je již na palubách aktivní!"
            return
        }

        val newService = ActiveService(
            type = serviceType,
            isPermanent = permanent,
            roundsRemaining = if (permanent) -1 else 1
        )

        _gameState.value = state.copy(
            money = state.money - cost,
            activeServices = state.activeServices + newService,
            passengerSatisfaction = (state.passengerSatisfaction + serviceType.satisfactionBonus).coerceAtMost(100)
        )
        _userMessage.value = "Služba ${serviceType.title} zavedena na všechny linky!"
        persist()
    }

    // --- LOANS ---
    fun takeBankLoan(principal: Long, repayment: Long, rounds: Int, name: String) {
        val state = _gameState.value
        val loan = BankLoan(
            id = "loan_" + UUID.randomUUID().toString().take(6),
            principal = principal,
            roundRepayment = repayment,
            roundsRemaining = rounds,
            name = name
        )

        _gameState.value = state.copy(
            money = state.money + principal,
            activeLoans = state.activeLoans + loan
        )
        _userMessage.value = "Banka vám schválila úvěr $name ve výši $principal Kč."
        persist()
    }

    fun repayLoanEarly(loan: BankLoan) {
        val state = _gameState.value
        val remainingDebt = loan.roundRepayment * loan.roundsRemaining
        if (state.money < remainingDebt) {
            _userMessage.value = "Nedostatek financí na předčasné splacení úvěru (${remainingDebt} Kč)!"
            return
        }

        _gameState.value = state.copy(
            money = state.money - remainingDebt,
            activeLoans = state.activeLoans.filter { it.id != loan.id }
        )
        _userMessage.value = "Úvěr ${loan.name} byl předčasně splacen."
        persist()
    }

    // --- EVENTS & ROUND EXECUTION ---
    fun checkAndTriggerEvent(): Boolean {
        val state = _gameState.value
        if (state.activeContracts.isEmpty()) return false

        // 60% chance to trigger an operational event
        if (Random.nextInt(100) < 65) {
            val event = EventCatalog.allEvents.random()
            _gameState.value = state.copy(currentActiveEvent = event)
            persist()
            return true
        }
        return false
    }

    fun resolveEvent(optionIndex: Int) {
        val state = _gameState.value
        val event = state.currentActiveEvent ?: return
        val option = event.options.getOrNull(optionIndex) ?: return

        _gameState.value = state.copy(
            money = state.money + option.moneyChange,
            reputation = (state.reputation + option.reputationChange).coerceIn(0, 100),
            passengerSatisfaction = (state.passengerSatisfaction + option.satisfactionChange).coerceIn(0, 100),
            currentActiveEvent = null,
            lastEventOutcome = option.resultStoryText
        )
        _userMessage.value = option.resultStoryText
        persist()
    }

    fun executeRound() {
        val state = _gameState.value
        if (state.currentRound == 0) {
            _userMessage.value = "Nejprve musíte dokončit Kolo 0 na Drážním úřadě!"
            return
        }

        // Check if unassigned routes exist
        val unassignedCount = state.activeContracts.count { it.assignedTrainUnitId == null }
        if (unassignedCount > 0 && state.ownedTrains.isNotEmpty()) {
            // Warn user, but allow running if they wish (they won't get money for unassigned routes)
        }

        var totalTicketRev = 0L
        var totalSubsidyRev = 0L
        var totalFuelCost = 0L
        var totalTrackCost = 0L
        var totalMaintCost = 0L
        var totalPenalties = 0L
        var totalBonuses = 0L
        var totalPassengers = 0
        var totalRuns = 0
        var onTimeRuns = 0

        var currentDiesel = state.dieselLiters
        var currentElec = state.electricityMWh
        val updatedTrains = state.ownedTrains.toMutableList()

        val serviceBonusPercent = state.activeServices.sumOf { it.type.revenueBonusPercent }
        val serviceSatisfactionBonus = state.activeServices.sumOf { it.type.satisfactionBonus }

        state.activeContracts.forEach { contract ->
            val route = RouteCatalog.getById(contract.routeId)
            val assignedUnit = state.ownedTrains.find { it.id == contract.assignedTrainUnitId }

            if (assignedUnit != null) {
                val spec = TrainCatalog.getById(assignedUnit.specId)
                val totalKm = route.roundVlKm

                // Passengers calculation based on demand, capacity and satisfaction
                val effectiveDemand = (route.avgPassengerDemand * (1.0 + (state.passengerSatisfaction + serviceSatisfactionBonus - 50) / 100.0)).toInt()
                val actualPassengersPerTrip = effectiveDemand.coerceAtMost(spec.seats)
                val roundPassengers = actualPassengersPerTrip * route.dailyTrips
                totalPassengers += roundPassengers

                // Revenues
                val ticketRev = (roundPassengers * route.ticketPrice * (1.0 + serviceBonusPercent / 100.0)).toLong()
                val subsidyRev = (totalKm * contract.contractedSubsidyPerVlKm).toLong()
                totalTicketRev += ticketRev
                totalSubsidyRev += subsidyRev

                // Track fee SŽ
                val trackFee = (totalKm * state.fuelPrices.szTrackFeePerVlKm).toLong()
                totalTrackCost += trackFee

                // Maintenance
                val maint = (totalKm * spec.maintenancePerKm).toLong()
                totalMaintCost += maint

                // Fuel consumption
                if (spec.traction == TractionType.DIESEL) {
                    val neededLiters = (totalKm / 100.0) * spec.fuelPer100Km
                    if (currentDiesel >= neededLiters) {
                        currentDiesel -= neededLiters
                        totalFuelCost += (neededLiters * state.fuelPrices.dieselPerLiter).toLong()
                    } else {
                        // Spot purchase with penalty
                        val missing = neededLiters - currentDiesel
                        currentDiesel = 0.0
                        totalFuelCost += (neededLiters * state.fuelPrices.dieselPerLiter * 1.3).toLong()
                    }
                } else {
                    val neededMWh = ((totalKm / 100.0) * spec.fuelPer100Km) / 1000.0
                    if (currentElec >= neededMWh) {
                        currentElec -= neededMWh
                        totalFuelCost += (neededMWh * state.fuelPrices.electricityPerMWh).toLong()
                    } else {
                        val missing = neededMWh - currentElec
                        currentElec = 0.0
                        totalFuelCost += (neededMWh * state.fuelPrices.electricityPerMWh * 1.35).toLong()
                    }
                }

                // Reliability & punctuality
                val roll = Random.nextInt(100)
                val effectiveReliability = (spec.baseReliability * (assignedUnit.conditionPercent / 100.0)).toInt()
                totalRuns += route.dailyTrips

                if (roll <= effectiveReliability) {
                    onTimeRuns += route.dailyTrips
                    totalBonuses += (totalKm * 5L) // Bonus for high punctuality
                } else {
                    val delayedTrips = Random.nextInt(1, route.dailyTrips + 1)
                    onTimeRuns += (route.dailyTrips - delayedTrips)
                    totalPenalties += (delayedTrips * 12_000L) // Penalty for delayed train
                }

                // Wear and tear
                val unitIndex = updatedTrains.indexOfFirst { it.id == assignedUnit.id }
                if (unitIndex != -1) {
                    val newCondition = (assignedUnit.conditionPercent - Random.nextInt(2, 6)).coerceAtLeast(10)
                    updatedTrains[unitIndex] = assignedUnit.copy(
                        conditionPercent = newCondition,
                        totalKilometers = assignedUnit.totalKilometers + totalKm
                    )
                }
            } else {
                // Route unserved! Penalty from the Region for cancellation of train schedule
                totalPenalties += (route.roundVlKm * 40L)
            }
        }

        // Loan repayments
        val loanRepayments = state.activeLoans.sumOf { it.roundRepayment }

        // Net profit
        val netProfit = totalTicketRev + totalSubsidyRev + totalBonuses - totalFuelCost - totalTrackCost - totalMaintCost - totalPenalties - loanRepayments

        val punctuality = if (totalRuns > 0) ((onTimeRuns.toDouble() / totalRuns) * 100).toInt() else 100

        // Contract rounds decrement
        val updatedContracts = state.activeContracts.mapNotNull { c ->
            val left = c.contractRoundsLeft - 1
            if (left > 0) c.copy(contractRoundsLeft = left) else null
        }

        // Loans decrement
        val updatedLoans = state.activeLoans.mapNotNull { l ->
            val left = l.roundsRemaining - 1
            if (left > 0) l.copy(roundsRemaining = left) else null
        }

        // Services decrement
        val updatedServices = state.activeServices.mapNotNull { s ->
            if (s.isPermanent) s
            else {
                val left = s.roundsRemaining - 1
                if (left > 0) s.copy(roundsRemaining = left) else null
            }
        }

        val narrative = if (netProfit >= 0) {
            "Kolo ${state.currentRound} skončilo se ziskem ${netProfit} Kč! Přepraveno ${totalPassengers} cestujících s dochvilností ${punctuality} %."
        } else {
            "Kolo ${state.currentRound} vykázalo ztrátu ${-netProfit} Kč, především kvůli vysokým nákladům a sankcím SŽ. Je třeba optimalizovat vozový park."
        }

        val summary = RoundSummary(
            roundNumber = state.currentRound,
            ticketRevenue = totalTicketRev,
            subsidyRevenue = totalSubsidyRev,
            fuelCost = totalFuelCost,
            szTrackCost = totalTrackCost,
            maintenanceCost = totalMaintCost,
            loanRepayments = loanRepayments,
            penalties = totalPenalties,
            qualityBonuses = totalBonuses,
            netProfit = netProfit,
            passengersCarried = totalPassengers,
            punctualityPercent = punctuality,
            summaryNarrative = narrative
        )

        val newMoney = state.money + netProfit
        val newRound = state.currentRound + 1
        var isOver = false
        var overTitle: String? = null
        var overMsg: String? = null

        if (newMoney < -250_000L) {
            isOver = true
            overTitle = "Bankrot společnosti"
            overMsg = "Vaše společnost se ocitla v insolvenci s dluhem ${-newMoney} Kč. Věřitelé a Správa železnic zastavili přístup na trať."
        } else if (newRound > state.maxRounds) {
            isOver = true
            overTitle = "Úspěšné završení kariéry!"
            overMsg = "Dokončili jste ${state.maxRounds} kol! Vaše celkové jmění činí ${newMoney} Kč s pestrým vozovým parkem a spokojenými cestujícími. Stali jste se uznávaným železničním magnátem!"
        }

        _gameState.value = state.copy(
            currentRound = newRound,
            money = newMoney,
            dieselLiters = currentDiesel,
            electricityMWh = currentElec,
            ownedTrains = updatedTrains,
            activeContracts = updatedContracts,
            activeLoans = updatedLoans,
            activeServices = updatedServices,
            lastRoundSummary = summary,
            isGameOver = isOver,
            gameOverTitle = overTitle,
            gameOverMessage = overMsg
        )

        if (isOver) {
            _currentScreen.value = AppScreen.GAME_OVER
        } else {
            _currentScreen.value = AppScreen.SUMMARY
        }
        persist()
    }

    fun resetGame() {
        repository.clearSavedGame()
        _gameState.value = GameState()
        _currentScreen.value = AppScreen.STORY_OFFICE
        _userMessage.value = "Nová kariéra zahájena! Začínáte Kolo 0 na Drážním úřadě."
        persist()
    }

    private fun persist() {
        viewModelScope.launch {
            repository.saveGameState(_gameState.value)
        }
    }
}
