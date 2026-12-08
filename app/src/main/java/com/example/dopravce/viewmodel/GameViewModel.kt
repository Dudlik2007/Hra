package com.example.dopravce.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dopravce.data.GameRepository
import com.example.dopravce.model.*
import com.example.dopravce.model.route.*
import com.example.dopravce.model.infrastructure.*
import com.example.dopravce.engine.economy.*
import com.example.dopravce.story.DrazniUradScript
import com.example.dopravce.story.StoryDialogOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

enum class AppScreen(val title: String) {
    MAIN_MENU("Hlavní menu"),
    DASHBOARD("Dispečink"),
    STORY_OFFICE("Drážní úřad"),
    DEPOT("Vozový park"),
    PERSONNEL("Personál"),
    ROUTES("Linky a soutěže"),
    TENDER_BID("Výběrové řízení"),
    FINANCE("Finance a služby"),
    LEADERBOARD("Žebříček dopravců"),
    ACHIEVEMENTS("Úspěchy a trofeje"),
    SUMMARY("Vyhodnocení"),
    GAME_OVER("Konec hry")
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(application)

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _currentScreen = MutableStateFlow(AppScreen.MAIN_MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _hallOfFame = MutableStateFlow<List<HallOfFameRecord>>(emptyList())
    val hallOfFame: StateFlow<List<HallOfFameRecord>> = _hallOfFame.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    private val _showMainMenuOnStart = MutableStateFlow(repository.getShowMainMenuOnStart())
    val showMainMenuOnStart: StateFlow<Boolean> = _showMainMenuOnStart.asStateFlow()

    private val _selectedTenderForBid = MutableStateFlow<RouteTender?>(null)
    val selectedTenderForBid: StateFlow<RouteTender?> = _selectedTenderForBid.asStateFlow()

    private val _pendingArenaTender = MutableStateFlow<RouteTender?>(null)
    val pendingArenaTender: StateFlow<RouteTender?> = _pendingArenaTender.asStateFlow()

    init {
        loadSavedGame()
    }

    private fun loadSavedGame() {
        _hallOfFame.value = repository.getHallOfFameRecords()
        val saved = repository.loadGameState()
        val showMenu = repository.getShowMainMenuOnStart()

        if (saved != null) {
            val verified = normalizeTenderOccupancies(checkAchievements(syncAutoCrews(saved)))
            _gameState.value = verified
            if (showMenu) {
                _currentScreen.value = AppScreen.MAIN_MENU
            } else {
                if (verified.isGameOver) {
                    _currentScreen.value = AppScreen.GAME_OVER
                } else if (verified.currentRound == 0) {
                    _currentScreen.value = AppScreen.STORY_OFFICE
                } else {
                    _currentScreen.value = AppScreen.DASHBOARD
                }
            }
        } else {
            // First time launching or no save - always safely open main menu
            _currentScreen.value = AppScreen.MAIN_MENU
        }

        if (_gameState.value.usedMarketListings.isEmpty()) {
            _gameState.value = _gameState.value.copy(
                usedMarketListings = TrainCatalog.generateUsedMarketListings(1)
            )
        }

        if (_gameState.value.aiCarrierStates.isEmpty()) {
            _gameState.value = _gameState.value.copy(
                aiCarrierStates = AiCarrierProfileCatalog.createInitialAiStates()
            )
        }

        // Initialize available tenders if needed (maintain up to 6 open tenders)
        val currentTenders = _gameState.value.availableTenders
        val replenished = TenderEvaluationEngine.replenishAvailableTenders(
            currentTenders = currentTenders,
            activeContractRouteIds = _gameState.value.activeContracts.map { it.routeId }.toSet(),
            allRoutes = RouteCatalog.allRoutes,
            currentRound = _gameState.value.currentRound.coerceAtLeast(1),
            targetCount = 6
        )
        if (replenished != currentTenders) {
            _gameState.value = _gameState.value.copy(availableTenders = replenished)
        }
    }

    private fun normalizeTenderOccupancies(state: GameState): GameState {
        val updatedTenders = state.availableTenders.map { tender ->
            val route = RouteCatalog.getById(tender.routeId)
            val normMc = TenderEvaluationEngine.normalizeLegacyMarketConditions(route, tender.marketConditions)
            if (normMc == tender.marketConditions) tender else tender.copy(marketConditions = normMc)
        }
        val updatedContracts = state.activeContracts.map { contract ->
            if (contract.isCommercial) return@map contract
            val mc = contract.marketConditions ?: return@map contract
            val route = state.resolveRoute(contract.routeId)
            val normMc = TenderEvaluationEngine.normalizeLegacyMarketConditions(route, mc)
            if (normMc == mc) contract else contract.copy(marketConditions = normMc)
        }
        return if (updatedTenders == state.availableTenders && updatedContracts == state.activeContracts) {
            state
        } else {
            state.copy(availableTenders = updatedTenders, activeContracts = updatedContracts)
        }
    }

    private fun syncAutoCrews(state: GameState): GameState {
        val dispatched = CrewDispatchEngine.autoAssignCrews(state)
        return if (dispatched.drivers == state.drivers && dispatched.conductors == state.conductors) {
            state
        } else {
            state.copy(drivers = dispatched.drivers, conductors = dispatched.conductors)
        }
    }

    fun setShowMainMenuOnStart(enabled: Boolean) {
        repository.setShowMainMenuOnStart(enabled)
        _showMainMenuOnStart.value = enabled
    }

    fun hasSavedGame(): Boolean = repository.hasSavedGame()
    fun hasBackupSave(): Boolean = repository.hasBackupSave()
    fun getPrimarySaveSummary(): GameState? = repository.loadPrimaryGameState()
    fun getBackupSaveSummary(): GameState? = repository.loadBackupGameState()

    fun restoreBackupSafely(): Boolean {
        val success = repository.restoreBackupSafely()
        if (success) {
            val restored = repository.loadGameState()
            if (restored != null) {
                _gameState.value = normalizeTenderOccupancies(checkAchievements(syncAutoCrews(restored)))
                _userMessage.value = "Záloha byla úspěšně obnovena."
                return true
            }
        }
        _userMessage.value = "Obnova zálohy selhala – data nebyla platná."
        return false
    }

    fun continueGame() {
        val state = _gameState.value
        if (!hasSavedGame()) {
            _userMessage.value = "Žádná rozehraná hra není k dispozici."
            return
        }
        if (state.isGameOver) {
            _currentScreen.value = AppScreen.GAME_OVER
        } else if (state.currentRound == 0) {
            _currentScreen.value = AppScreen.STORY_OFFICE
        } else {
            _currentScreen.value = AppScreen.DASHBOARD
        }
    }

    fun openMainMenu() {
        persist()
        _currentScreen.value = AppScreen.MAIN_MENU
    }

    fun startNewGame(companyName: String, rounds: Int, isEndless: Boolean) {
        repository.clearSavedGame()
        val initialTenders = TenderEvaluationEngine.replenishAvailableTenders(
            currentTenders = emptyList(),
            activeContractRouteIds = emptySet(),
            allRoutes = RouteCatalog.allRoutes,
            currentRound = 1,
            targetCount = 6
        )
        val newState = GameState(
            companyName = companyName.trim().ifBlank { "RegioBohemia s.r.o." },
            hasChosenInitialName = true,
            maxRounds = if (isEndless) 9999 else rounds,
            isEndlessMode = isEndless,
            gameModeRounds = rounds,
            currentRound = 0,
            currentDialogNodeId = "entry",
            usedMarketListings = TrainCatalog.generateUsedMarketListings(1),
            availableTenders = initialTenders,
            aiCarrierStates = AiCarrierProfileCatalog.createInitialAiStates()
        )
        _gameState.value = newState
        _currentScreen.value = AppScreen.STORY_OFFICE
        _userMessage.value = "Nová kariéra zahájena! Začínáte Kolo 0 na Drážním úřadě."
        persist()
    }

    fun navigateTo(screen: AppScreen) {
        val state = _gameState.value
        if (state.currentRound == 0 &&
            screen != AppScreen.STORY_OFFICE &&
            screen != AppScreen.MAIN_MENU &&
            screen != AppScreen.ACHIEVEMENTS
        ) {
            _userMessage.value = "V Kole 0 musíte nejprve dokončit licenční rozhovor na Drážním úřadě!"
            return
        }
        if (screen != AppScreen.TENDER_BID) {
            _selectedTenderForBid.value = null
        }
        _currentScreen.value = screen
    }

    fun openTenderBidPage(tender: RouteTender) {
        val state = _gameState.value
        if (state.currentRound == 0) {
            _userMessage.value = "V Kole 0 musíte nejprve dokončit licenční rozhovor na Drážním úřadě!"
            return
        }
        _selectedTenderForBid.value = tender
        _currentScreen.value = AppScreen.TENDER_BID
    }

    fun closeTenderBidPage() {
        _selectedTenderForBid.value = null
        _currentScreen.value = AppScreen.ROUTES
    }

    fun clearPendingArenaTender() {
        _pendingArenaTender.value = null
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    var randomSource: Random = Random.Default
        private set

    fun setRandomSource(random: Random) {
        this.randomSource = random
    }

    fun setCompanyName(newName: String) {
        if (_gameState.value.isGameOver) return
        if (newName.isNotBlank()) {
            _gameState.value = _gameState.value.copy(
                companyName = newName.trim(),
                hasChosenInitialName = true
            )
            persist()
        }
    }

    fun setInitialGameSetup(newName: String, rounds: Int, isEndless: Boolean) {
        if (_gameState.value.isGameOver) return
        if (newName.isNotBlank()) {
            _gameState.value = _gameState.value.copy(
                companyName = newName.trim(),
                hasChosenInitialName = true,
                maxRounds = if (isEndless) 9999 else rounds,
                isEndlessMode = isEndless,
                gameModeRounds = rounds
            )
            persist()
        }
    }

    fun markTutorialSeen() {
        if (!_gameState.value.hasSeenTutorial) {
            _gameState.value = _gameState.value.copy(hasSeenTutorial = true)
            persist()
        }
    }

    fun continueInEndlessMode() {
        val current = _gameState.value
        saveCurrentMilestoneToHallOfFame(current)
        _gameState.value = current.copy(
            isEndlessMode = true,
            isGameOver = false,
            gameOverTitle = null,
            gameOverMessage = null
        )
        _currentScreen.value = AppScreen.DASHBOARD
        _userMessage.value = "Pokračujete v nekonečném režimu (Endless Mode)! Žádný limit kol vás neomezuje."
        persist()
    }

    fun finishEndlessModeManually() {
        val current = _gameState.value
        saveCurrentMilestoneToHallOfFame(current)
        _gameState.value = current.copy(
            isGameOver = true,
            gameOverTitle = "Čestné ukončení nekonečné kariéry!",
            gameOverMessage = "Dobrovolně jste ukončili svou úspěšnou kariéru v nekonečném režimu po ${current.currentRound} kolech s celkovým jměním ${current.totalCompanyWealth} Kč a skóre ${current.currentScore} bodů! Záznam byl slavnostně uložen do Síně slávy."
        )
        _currentScreen.value = AppScreen.GAME_OVER
        persist()
    }

    fun getLeaderboard(): List<LeaderboardEntry> {
        val state = _gameState.value
        val playerEntry = LeaderboardEntry(
            id = "player_carrier",
            rank = 0,
            name = state.companyName,
            shortCode = state.companyName.take(3).uppercase(),
            isPlayer = true,
            totalScore = state.currentScore,
            wealth = state.totalCompanyWealth,
            fleetSize = state.ownedTrains.size,
            routesCount = state.activeContracts.size,
            reputation = state.reputation,
            passengersCarried = state.totalPassengersAllTime,
            brandColorHex = 0xFFF59E0B, // SignalAmber
            description = "Váš dynamicky se rozvíjející železniční dopravce."
        )

        val competitors = CarrierCatalog.FICTIONAL_COMPETITORS.map { carrier ->
            val liveAi = state.aiCarrierStates[carrier.id]
            if (liveAi != null) {
                val activeCount = state.competitorContracts.count { it.carrierId == carrier.id }
                CarrierCatalog.toLeaderboardEntry(carrier, liveAi, activeCount)
            } else {
                CarrierCatalog.calculateCompetitorEntry(carrier, state.currentRound)
            }
        }

        val all = (competitors + playerEntry).sortedByDescending { it.totalScore }
        return all.mapIndexed { index, entry ->
            entry.copy(rank = index + 1)
        }
    }

    fun saveCurrentMilestoneToHallOfFame(state: GameState) {
        val record = HallOfFameRecord(
            id = UUID.randomUUID().toString().take(8),
            companyName = state.companyName,
            roundsCompleted = state.currentRound,
            isEndless = state.isEndlessMode,
            finalWealth = state.totalCompanyWealth,
            fleetSize = state.ownedTrains.size,
            routesCount = state.activeContracts.size,
            totalScore = state.currentScore,
            achievedAtTimestamp = System.currentTimeMillis()
        )
        repository.saveHallOfFameRecord(record)
        _hallOfFame.value = repository.getHallOfFameRecords()
    }

    fun saveGameManual() {
        _gameState.value = _gameState.value.copy(
            lastSavedTimestamp = System.currentTimeMillis()
        )
        persist()
        _userMessage.value = "Hra byla úspěšně uložena."
    }

    fun checkAchievements(state: GameState): GameState {
        var updatedState = state
        val currentlyUnlocked = updatedState.unlockedAchievementIds.toMutableSet()
        val newlyUnlocked = mutableListOf<Achievement>()
        var satisfactionBonusTotal = 0

        fun unlock(ach: Achievement) {
            if (!currentlyUnlocked.contains(ach.id)) {
                currentlyUnlocked.add(ach.id)
                newlyUnlocked.add(ach)
                if (ach.rewardSatisfactionBonus > 0) {
                    satisfactionBonusTotal += ach.rewardSatisfactionBonus
                }
            }
        }

        // 1. Vozový park (Fleet)
        if (updatedState.hasBought810 || updatedState.ownedTrains.any { it.specId == TrainCatalog.SPEC_810.id }) {
            unlock(AchievementCatalog.ACH_BUY_810)
        }
        if (updatedState.ownedTrains.size >= 5) {
            unlock(AchievementCatalog.ACH_FLEET_5)
        }
        if (updatedState.ownedTrains.any { it.attachedCarIds.size >= 2 }) {
            unlock(AchievementCatalog.ACH_COMPOSED_TRAIN)
        }
        if (updatedState.hasBoughtElectricTrain || updatedState.ownedTrains.any { TrainCatalog.getById(it.specId).traction == TractionType.ELECTRIC }) {
            unlock(AchievementCatalog.ACH_ELECTRIC)
        }
        if (updatedState.ownedTrains.count { TrainCatalog.getById(it.specId).isLowFloor } >= 3) {
            unlock(AchievementCatalog.ACH_LOW_FLOOR_FLEET)
        }
        if (updatedState.ownedTrains.any { it.specId in AchievementCatalog.flagshipSpecIds }) {
            unlock(AchievementCatalog.ACH_VECTRON_FLAGSHIP)
        }
        if (updatedState.ownedTrains.size >= 12) {
            unlock(AchievementCatalog.ACH_FLEET_12)
        }

        // 2. Cestující (Passengers & Satisfaction)
        if (updatedState.totalPassengersAllTime >= 1000L) {
            unlock(AchievementCatalog.ACH_PASS_1K)
        }
        if (updatedState.totalPassengersAllTime >= 10000L) {
            unlock(AchievementCatalog.ACH_PASS_10K)
        }
        if (updatedState.passengerSatisfaction >= 90) {
            unlock(AchievementCatalog.ACH_SATISFACTION_90)
        }
        if (updatedState.totalPassengersAllTime >= 50000L) {
            unlock(AchievementCatalog.ACH_PASS_50K)
        }
        if (updatedState.totalPassengersAllTime >= 100000L) {
            unlock(AchievementCatalog.ACH_PASS_100K)
        }

        // 3. Ekonomika (Finance & Profit)
        val lastProfit = updatedState.lastRoundSummary?.netProfit ?: 0L
        if (lastProfit >= 100000L) {
            unlock(AchievementCatalog.ACH_UNREACHABLE_PROFIT)
        }
        if (updatedState.totalCompanyWealth >= 2000000L) {
            unlock(AchievementCatalog.ACH_MILLIONAIRES_CLUB)
        }
        if (lastProfit >= 300000L) {
            unlock(AchievementCatalog.ACH_PROFIT_300K)
        }
        if (updatedState.activeLoans.isEmpty() && updatedState.money >= 3000000L) {
            unlock(AchievementCatalog.ACH_DEBT_FREE_BARON)
        }
        if (updatedState.totalCompanyWealth >= 10000000L) {
            unlock(AchievementCatalog.ACH_WEALTH_10M)
        }

        // 4. Provoz a tratě (Operation, Tech & Routes)
        if (updatedState.wifiUnitsCount > 0) {
            unlock(AchievementCatalog.ACH_WIFI)
        }
        if (updatedState.activeContracts.isNotEmpty()) {
            unlock(AchievementCatalog.ACH_ROUTE_TENDER)
        }
        if (updatedState.etcsUnitsCount > 0) {
            unlock(AchievementCatalog.ACH_ETCS)
        }
        if (updatedState.wifiUnitsCount >= 5) {
            unlock(AchievementCatalog.ACH_WIFI_FLEET_5)
        }
        if (updatedState.activeContracts.size >= 3) {
            unlock(AchievementCatalog.ACH_ROUTES_3)
        }
        if (updatedState.etcsUnitsCount >= 5) {
            unlock(AchievementCatalog.ACH_ETCS_FLEET_5)
        }
        if (updatedState.activeContracts.size >= 6) {
            unlock(AchievementCatalog.ACH_ROUTES_6)
        }

        // 5. Kariéra a řízení (Crew & Career)
        val hasDriver = updatedState.drivers.isNotEmpty()
        val hasConductor = updatedState.conductors.isNotEmpty()
        if (hasDriver && hasConductor) {
            unlock(AchievementCatalog.ACH_TRAIN_CREW)
        }
        if (updatedState.drivers.size + updatedState.conductors.size >= 10) {
            unlock(AchievementCatalog.ACH_CREW_10)
        }
        val isBankrupt = updatedState.isGameOver && updatedState.money < -250_000L
        if (updatedState.currentRound > 36 && !isBankrupt && updatedState.money >= 0) {
            unlock(AchievementCatalog.ACH_VETERAN)
        }
        if (updatedState.isEndlessMode && updatedState.currentRound >= 50 && !updatedState.isGameOver && updatedState.money >= 0) {
            unlock(AchievementCatalog.ACH_ENDLESS_50)
        }

        if (newlyUnlocked.isNotEmpty()) {
            val newSatisfaction = (updatedState.passengerSatisfaction + satisfactionBonusTotal).coerceAtMost(100)
            val titlesStr = newlyUnlocked.joinToString(", ") { it.title }
            val msg = if (satisfactionBonusTotal > 0) {
                "🏆 Odemčen úspěch: $titlesStr (+${satisfactionBonusTotal} % ke spokojenosti)!"
            } else {
                "🏆 Odemčen prestižní úspěch: $titlesStr!"
            }
            _userMessage.value = msg
            updatedState = updatedState.copy(
                unlockedAchievementIds = currentlyUnlocked,
                passengerSatisfaction = newSatisfaction
            )
        } else if (currentlyUnlocked != updatedState.unlockedAchievementIds) {
            updatedState = updatedState.copy(unlockedAchievementIds = currentlyUnlocked)
        }

        return updatedState
    }

    // --- STORY & KOLO 0 ---
    fun advanceStory(option: StoryDialogOption) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }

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

        val newCert = state.hasSafetyCertificate || option.grantsSafetyCert
        val newLicense = state.hasTransportLicense || option.grantsLicense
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
            // Player completes round 0: clean start with 0 trains, 0 drivers, 0 routes!
            val stateAfterRound0 = updatedState.copy(
                currentRound = 1,
                hasTransportLicense = true,
                currentDialogNodeId = "completed",
                lastSavedTimestamp = System.currentTimeMillis()
            )
            val checked = checkAchievements(stateAfterRound0)
            _gameState.value = checked
            _currentScreen.value = AppScreen.DASHBOARD
            _userMessage.value = "Kolo 0 dokončeno! Získali jste licenci od Drážního úřadu. Nyní pořiďte první vlak v Depu/Bazaru, najměte strojvedoucího a vyhrajte trať v tendru!"
        } else {
            _gameState.value = updatedState.copy(lastSavedTimestamp = System.currentTimeMillis())
        }
        persist()
    }

    // --- PERSONNEL & CREWS ---
    fun hireDriver(application: DriverLicenseApplication) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val existingNames = (state.drivers.map { it.name } + state.conductors.map { it.name }).toMutableSet()
        val candidateNames = (listOf(application.applicantName.trim()) + application.extraNames.map { it.trim() })
            .filter { it.isNotBlank() }
            .ifEmpty {
                listOf(
                    CzechCrewNameGenerator.generateName(
                        gender = CrewGender.ANY,
                        existingNames = existingNames,
                        random = randomSource
                    )
                )
            }

        val feePerDriver = application.trainingFeePerDriver.coerceAtLeast(15_000L)
        val totalFee = feePerDriver * candidateNames.size
        if (state.money < totalFee) {
            _userMessage.value = "Nedostatek financí na poplatek zkoušky strojvedoucího (${totalFee} Kč)!"
            return
        }

        val tractions = application.qualifiedTractions
            .filter { it != TractionType.NONE }
            .toSet()
            .ifEmpty { setOf(TractionType.DIESEL) }

        val newDrivers = candidateNames.map { candidateName ->
            val uniqueName = if (existingNames.any { it.equals(candidateName, ignoreCase = true) } && candidateNames.size > 1) {
                CzechCrewNameGenerator.generateName(
                    gender = CrewGender.ANY,
                    existingNames = existingNames,
                    random = randomSource
                )
            } else {
                candidateName
            }
            existingNames.add(uniqueName)
            val licenseNumber = "CZ/DU-2026/04" + randomSource.nextInt(100, 999)
            TrainDriver(
                id = "driver_" + UUID.randomUUID().toString().take(6),
                name = uniqueName,
                licenseNumber = licenseNumber,
                salaryPerRound = 38_000L,
                experienceRounds = 1,
                qualifiedTractions = tractions,
                hasEtcsQualification = application.hasEtcsQualification
            )
        }

        val updatedState = syncAutoCrews(
            state.copy(
                money = state.money - totalFee,
                drivers = state.drivers + newDrivers,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        val checkedState = checkAchievements(updatedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = if (newDrivers.size == 1) {
                val drv = newDrivers.first()
                "Drážní úřad schválil žádost a vydal licenci ${drv.licenseNumber} pro ${drv.name}!"
            } else {
                "Drážní úřad vydal ${newDrivers.size} licencí strojvedoucích (${newDrivers.joinToString(", ") { it.name }})."
            }
        }
        persist()
    }

    fun upskillDriverTraction(driverId: String, traction: TractionType) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        if (traction == TractionType.NONE) return
        val driver = state.drivers.find { it.id == driverId } ?: return
        if (driver.qualifiedTractions.contains(traction)) {
            _userMessage.value = "${driver.name} již vlastní oprávnění pro trakci ${traction.displayName}."
            return
        }
        val fee = 5_000L
        if (state.money < fee) {
            _userMessage.value = "Nedostatek financí na rozšíření trakční kvalifikace (${fee} Kč)!"
            return
        }
        val updatedDrivers = state.drivers.map { d ->
            if (d.id == driverId) d.copy(qualifiedTractions = d.qualifiedTractions + traction) else d
        }
        val updatedState = syncAutoCrews(
            state.copy(
                money = state.money - fee,
                drivers = updatedDrivers,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _gameState.value = checkAchievements(updatedState)
        _userMessage.value = "Strojvedoucí ${driver.name} úspěšně absolvoval rozšíření licence na trakci ${traction.displayName} (${fee} Kč)."
        persist()
    }

    fun upskillDriverEtcs(driverId: String) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val driver = state.drivers.find { it.id == driverId } ?: return
        if (driver.hasEtcsQualification) {
            _userMessage.value = "${driver.name} již má certifikaci ETCS Level 2."
            return
        }
        val fee = 8_000L
        if (state.money < fee) {
            _userMessage.value = "Nedostatek financí na kurz ETCS (${fee} Kč)!"
            return
        }
        val updatedDrivers = state.drivers.map { d ->
            if (d.id == driverId) d.copy(hasEtcsQualification = true) else d
        }
        val updatedState = syncAutoCrews(
            state.copy(
                money = state.money - fee,
                drivers = updatedDrivers,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _gameState.value = checkAchievements(updatedState)
        _userMessage.value = "Strojvedoucí ${driver.name} získal certifikaci ETCS Level 2 (${fee} Kč)."
        persist()
    }

    fun fireDriver(driver: TrainDriver) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        _gameState.value = syncAutoCrews(
            state.copy(
                drivers = state.drivers.filter { it.id != driver.id },
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _userMessage.value = "Pracovní poměr strojvedoucího ${driver.name} byl ukončen."
        persist()
    }

    fun hireConductor(name: String, role: ConductorRole) {
        hireConductors(listOf(name), role)
    }

    fun hireConductors(names: List<String>, role: ConductorRole) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val existingNames = (state.drivers.map { it.name } + state.conductors.map { it.name }).toMutableSet()
        val resolvedNames = names
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty {
                listOf(
                    CzechCrewNameGenerator.generateName(
                        gender = CrewGender.ANY,
                        existingNames = existingNames,
                        random = randomSource
                    )
                )
            }

        val salary = if (role == ConductorRole.VLAKVEDOUCI) 35_000L else 28_000L
        val newConductors = resolvedNames.map { rawName ->
            existingNames.add(rawName)
            TrainConductor(
                id = "cond_" + UUID.randomUUID().toString().take(6),
                name = rawName,
                role = role,
                salaryPerRound = salary,
                experienceRounds = 1
            )
        }
        val updatedState = syncAutoCrews(
            state.copy(
                conductors = state.conductors + newConductors,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        val checkedState = checkAchievements(updatedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = if (newConductors.size == 1) {
                "Přijat nový zaměstnanec: ${role.displayName} ${newConductors.first().name}."
            } else {
                "Hromadně přijato ${newConductors.size}× ${role.displayName} (${newConductors.joinToString(", ") { it.name }})."
            }
        }
        persist()
    }

    fun fireConductor(conductor: TrainConductor) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        _gameState.value = syncAutoCrews(
            state.copy(
                conductors = state.conductors.filter { it.id != conductor.id },
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _userMessage.value = "Pracovní poměr (${conductor.role.displayName} ${conductor.name}) byl ukončen."
        persist()
    }

    fun buyTrain(spec: TrainSpecification) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        if (state.money < spec.purchaseCost) {
            _userMessage.value = "Nedostatek financí na nákup vozidla ${spec.modelName}!"
            return
        }

        val newUnit = OwnedTrainUnit(
            id = "unit_" + UUID.randomUUID().toString().take(6),
            specId = spec.id,
            customName = "${spec.modelName} (#${state.ownedTrains.size + 1})",
            conditionPercent = 100,
            hasEtcs = spec.hasEtcsDefault,
            hasWifi = false
        )

        val bought810 = state.hasBought810 || (spec.id == TrainCatalog.SPEC_810.id)
        val boughtElectric = state.hasBoughtElectricTrain || (spec.traction == TractionType.ELECTRIC)

        val updatedState = state.copy(
            money = state.money - spec.purchaseCost,
            ownedTrains = state.ownedTrains + newUnit,
            hasBought810 = bought810,
            hasBoughtElectricTrain = boughtElectric,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        val checkedState = checkAchievements(updatedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "Úspěšně pořízeno vozidlo ${spec.modelName} (${spec.nickname})!"
        }
        persist()
    }

    fun buyUsedTrain(listing: UsedTrainListing) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        if (state.money < listing.purchasePrice) {
            _userMessage.value = "Nedostatek financí na koupi ojetého vozidla (${listing.purchasePrice} Kč)!"
            return
        }

        val spec = TrainCatalog.getById(listing.specId)
        val newUnit = OwnedTrainUnit(
            id = "unit_" + UUID.randomUUID().toString().take(6),
            specId = listing.specId,
            customName = listing.customName,
            conditionPercent = listing.conditionPercent,
            totalKilometers = listing.mileageKm,
            hasEtcs = listing.hasEtcs || spec.hasEtcsDefault,
            hasWifi = listing.hasWifi
        )

        val bought810 = state.hasBought810 || (spec.id == TrainCatalog.SPEC_810.id)
        val boughtElectric = state.hasBoughtElectricTrain || (spec.traction == TractionType.ELECTRIC)

        val updatedState = state.copy(
            money = state.money - listing.purchasePrice,
            ownedTrains = state.ownedTrains + newUnit,
            usedMarketListings = state.usedMarketListings.filter { it.id != listing.id },
            hasBought810 = bought810,
            hasBoughtElectricTrain = boughtElectric,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        val checkedState = checkAchievements(updatedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "Koupeno ojeté vozidlo ${newUnit.customName} z bazaru (technický stav ${newUnit.conditionPercent} %)!"
        }
        persist()
    }

    fun repairTrainUnit(unit: OwnedTrainUnit) {
        repairTrain(unit)
    }

    fun refreshUsedMarket() {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val newSeed = state.currentRound + 1
        _gameState.value = state.copy(
            usedMarketListings = TrainCatalog.generateUsedMarketListings(newSeed),
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Nabídka bazaru byla aktualizována novými ojetými soupravami!"
        persist()
    }

    fun retrofitTrainEtcs(unit: OwnedTrainUnit) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val spec = TrainCatalog.getById(unit.specId)
        if (unit.hasEtcs) {
            _userMessage.value = "Vozidlo ${unit.customName} již má ETCS Level 2 nainstalováno."
            return
        }
        if (!spec.canRetrofitEtcs) {
            _userMessage.value = "Tento typ vozidla nelze dovybavit palubní jednotkou ETCS!"
            return
        }

        val retrofitCost = 350_000L
        if (state.money < retrofitCost) {
            _userMessage.value = "Nedostatek financí na dovybavení ETCS L2 (${retrofitCost} Kč)!"
            return
        }

        val updatedTrains = state.ownedTrains.map { t ->
            if (t.id == unit.id) t.copy(hasEtcs = true) else t
        }

        val updatedState = state.copy(
            money = state.money - retrofitCost,
            ownedTrains = updatedTrains,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        val checkedState = checkAchievements(updatedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "Vozidlo ${unit.customName} bylo úspěšně dovybaveno mobilní částí ETCS Level 2!"
        }
        persist()
    }

    fun retrofitTrainWifi(unit: OwnedTrainUnit) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        if (unit.hasWifi) {
            _userMessage.value = "Vozidlo ${unit.customName} již má Wi-Fi nainstalováno."
            return
        }

        val wifiCost = 60_000L
        if (state.money < wifiCost) {
            _userMessage.value = "Nedostatek financí na instalaci palubního Wi-Fi (${wifiCost} Kč)!"
            return
        }

        val updatedTrains = state.ownedTrains.map { t ->
            if (t.id == unit.id) t.copy(hasWifi = true) else t
        }

        val updatedState = state.copy(
            money = state.money - wifiCost,
            ownedTrains = updatedTrains,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        val checkedState = checkAchievements(updatedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "Vozidlo ${unit.customName} bylo dovybaveno palubním Wi-Fi (+5 % tržby z jízdného)!"
        }
        persist()
    }

    fun sellTrain(unit: OwnedTrainUnit) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        if (state.ownedTrains.size <= 1) {
            _userMessage.value = "Nemůžete prodat své jediné vozidlo!"
            return
        }

        val spec = TrainCatalog.getById(unit.specId)
        val resalePrice = (spec.minResaleValue * (unit.conditionPercent / 100.0)).toLong()

        // Unassign from routes
        val updatedContracts = state.activeContracts.map { contract ->
            if (contract.assignedTrainUnitIds.contains(unit.id)) {
                contract.copy(assignedTrainUnitIds = contract.assignedTrainUnitIds.filter { it != unit.id })
            } else contract
        }

        _gameState.value = syncAutoCrews(
            state.copy(
                money = state.money + resalePrice,
                ownedTrains = state.ownedTrains.filter { it.id != unit.id },
                activeContracts = updatedContracts,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _userMessage.value = "Vozidlo ${unit.customName} prodáno za ${resalePrice} Kč."
        persist()
    }

    fun renameTrain(unitId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val targetTrain = state.ownedTrains.find { it.id == unitId } ?: return
        val oldName = targetTrain.customName
        val updatedTrains = state.ownedTrains.map { t ->
            if (t.id == unitId) t.copy(customName = trimmed) else t
        }
        _gameState.value = state.copy(
            ownedTrains = updatedTrains,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Vlak \"$oldName\" byl přejmenován na \"$trimmed\"."
        persist()
    }

    fun repairTrain(unit: OwnedTrainUnit) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val currentUnit = state.ownedTrains.find { it.id == unit.id } ?: return
        val spec = TrainCatalog.getById(currentUnit.specId)
        if (currentUnit.conditionPercent >= 100) {
            _userMessage.value = "Vozidlo ${currentUnit.customName} je již ve 100% technickém stavu."
            return
        }
        val cost = currentUnit.calculateRepairCost(spec)
        if (cost <= 0L) {
            _userMessage.value = "Vozidlo ${currentUnit.customName} nevyžaduje žádnou opravu."
            return
        }
        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na servisní údržbu (${cost} Kč)!"
            return
        }

        val updatedTrains = state.ownedTrains.map {
            if (it.id == currentUnit.id) it.copy(conditionPercent = 100) else it
        }

        _gameState.value = state.copy(
            money = state.money - cost,
            ownedTrains = updatedTrains,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Vozidlo ${currentUnit.customName} prošlo servisem (${cost} Kč). Technický stav 100 %."
        persist()
    }

    fun attachCarToTrain(leadUnitId: String, carUnitId: String) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val lead = state.ownedTrains.find { it.id == leadUnitId } ?: return
        val car = state.ownedTrains.find { it.id == carUnitId } ?: return

        val updatedTrains = state.ownedTrains.map { t ->
            if (t.id == leadUnitId) {
                if (t.attachedCarIds.contains(carUnitId)) t
                else t.copy(attachedCarIds = t.attachedCarIds + carUnitId)
            } else {
                t.copy(attachedCarIds = t.attachedCarIds.filter { it != carUnitId })
            }
        }

        val syncedState = syncAutoCrews(
            state.copy(
                ownedTrains = updatedTrains,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        val checkedState = checkAchievements(syncedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "Vůz ${car.customName} připojen k soupravě ${lead.customName}."
        }
        persist()
    }

    fun detachCarFromTrain(leadUnitId: String, carUnitId: String) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val lead = state.ownedTrains.find { it.id == leadUnitId } ?: return
        val car = state.ownedTrains.find { it.id == carUnitId }

        val updatedTrains = state.ownedTrains.map { t ->
            if (t.id == leadUnitId) {
                t.copy(attachedCarIds = t.attachedCarIds.filter { it != carUnitId })
            } else t
        }

        _gameState.value = syncAutoCrews(
            state.copy(
                ownedTrains = updatedTrains,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _userMessage.value = "Vůz ${car?.customName ?: ""} odpojen ze soupravy."
        persist()
    }

    fun disassembleComposition(leadUnitId: String) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val lead = state.ownedTrains.find { it.id == leadUnitId } ?: return
        val count = lead.attachedCarIds.size
        if (count == 0) {
            _userMessage.value = "Souprava ${lead.customName} nemá připojená žádná další vozidla."
            return
        }
        val updatedTrains = state.ownedTrains.map { t ->
            if (t.id == leadUnitId) t.copy(attachedCarIds = emptyList()) else t
        }
        _gameState.value = syncAutoCrews(
            state.copy(
                ownedTrains = updatedTrains,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _userMessage.value = "Souprava ${lead.customName} byla rozpuštěna ($count odpojených vozidel zůstává ve vozovém parku)."
        persist()
    }

    // --- ROUTES & MULTIPLE TRAINS ASSIGNMENT ---
    fun toggleTrainAssignment(routeId: String, trainUnitId: String) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val contract = state.activeContracts.find { it.routeId == routeId } ?: return
        val route = state.resolveRoute(routeId)
        val train = state.ownedTrains.find { it.id == trainUnitId } ?: return
        val trainSpec = TrainCatalog.getById(train.specId)
        val attachedCarIds = state.ownedTrains.flatMap { it.attachedCarIds }.toSet()

        val isAlreadyAssigned = contract.assignedTrainUnitIds.contains(trainUnitId)
        if (!isAlreadyAssigned) {
            if (!trainSpec.canLeadTrain || attachedCarIds.contains(trainUnitId)) {
                _userMessage.value = "Na linku lze nasadit pouze samostatnou hnací soupravu nebo lokomotivu."
                return
            }
            if (route.traction == TractionType.DIESEL && trainSpec.traction == TractionType.ELECTRIC) {
                _userMessage.value = "Elektrické vozidlo ${train.customName} nelze nasadit na nezatrolejovanou dieselovou trať ${route.name}!"
                return
            }
            val requiredSets = contract.getRequiredTrainSetsCount(route)
            if (contract.assignedTrainUnitIds.size >= requiredSets) {
                _userMessage.value = if (requiredSets <= 1) {
                    "Linka ${route.code} požaduje pouze 1 soupravu. Pro změnu nejprve stávající odeberte."
                } else {
                    "Linka ${route.code} požaduje maximálně $requiredSets souprav. Pro změnu nejprve některou odeberte."
                }
                return
            }
        }

        val newUnitIds = if (isAlreadyAssigned) {
            contract.assignedTrainUnitIds.filter { it != trainUnitId }
        } else {
            // Remove from any other contract first
            contract.assignedTrainUnitIds + trainUnitId
        }

        val updatedContracts = state.activeContracts.map { c ->
            if (c.routeId == routeId) {
                c.copy(assignedTrainUnitIds = newUnitIds)
            } else {
                c.copy(assignedTrainUnitIds = c.assignedTrainUnitIds.filter { it != trainUnitId })
            }
        }

        val updatedTrains = state.ownedTrains.map { t ->
            if (t.id == trainUnitId) {
                t.copy(assignedRouteId = if (isAlreadyAssigned) null else routeId)
            } else t
        }

        _gameState.value = syncAutoCrews(
            state.copy(
                activeContracts = updatedContracts,
                ownedTrains = updatedTrains,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _userMessage.value = if (isAlreadyAssigned) {
            "Vozidlo ${train.customName} odebráno ze zakázky."
        } else {
            "Vozidlo ${train.customName} přidáno k zakázce."
        }
        persist()
    }

    fun submitTenderBid(
        tenderId: String,
        requestedCompensation: Long,
        ticketPrice: Double,
        proposedVehicleSpecIds: List<String> = emptyList(),
        proposedVehicleNames: List<String> = emptyList(),
        requestedCompensationPerVlKm: Double = 0.0,
        proposedConsists: List<List<String>> = emptyList()
    ) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        if (!state.hasTransportLicense) {
            _userMessage.value = "Nemáte platnou Licenci od Drážního úřadu!"
            return
        }
        val tender = state.availableTenders.find { it.id == tenderId }
        if (tender == null) {
            _userMessage.value = "Výběrové řízení nebylo nalezeno nebo již vypršelo."
            return
        }
        if (state.activeContracts.any { it.routeId == tender.routeId }) {
            _userMessage.value = "Tuto linku již provozujete na základě platné smlouvy!"
            return
        }
        if (state.competitorContracts.any { it.routeId == tender.routeId }) {
            _userMessage.value = "Tuto linku již obsluhuje konkurenční dopravce!"
            return
        }
        if (state.submittedBids.any { it.tenderId == tenderId && it.isPlayerBid }) {
            _userMessage.value = "Do tohoto výběrového řízení jste již nabídku podali!"
            return
        }

        val bidCost = 50_000L
        if (state.money < bidCost) {
            _userMessage.value = "Nemáte na kauci výběrového řízení (${bidCost} Kč)!"
            return
        }

        val route = RouteCatalog.getById(tender.routeId)
        val trainPlan = TenderCostEstimateCalculator.calculateTrainPlan(route, tender.requirements)
        val runs = tender.requirements.runsPerRound
        val vlkm = (runs * route.distanceKm).coerceAtLeast(1)
        val compPerVlKm = if (requestedCompensationPerVlKm > 0.0) {
            requestedCompensationPerVlKm
        } else {
            (requestedCompensation.toDouble() / vlkm).coerceAtLeast(1.0)
        }
        val effectiveRoundComp = (compPerVlKm * vlkm).toLong().coerceAtLeast(1_000L)
        val normalizedConsists = proposedConsists
            .filter { it.isNotEmpty() }
            .ifEmpty {
                if (proposedVehicleSpecIds.isNotEmpty()) {
                    List(trainPlan.neededSetsCount.coerceAtLeast(1)) { proposedVehicleSpecIds }
                } else {
                    emptyList()
                }
            }
        val representativeSpecIds = proposedVehicleSpecIds.ifEmpty { normalizedConsists.firstOrNull().orEmpty() }
        val actualCarsPerSet = if (normalizedConsists.isNotEmpty()) {
            normalizedConsists.maxOf { it.size }
        } else if (representativeSpecIds.isNotEmpty()) {
            representativeSpecIds.size
        } else {
            trainPlan.carsPerSet
        }

        val playerBid = TenderBid(
            id = "bid_${tender.id}_player",
            tenderId = tender.id,
            carrierId = "player",
            carrierName = state.companyName,
            requestedCompensationPerRound = effectiveRoundComp,
            ticketPrice = if (ticketPrice > 0.0) ticketPrice else route.ticketPrice,
            plannedTrainSetsCount = trainPlan.neededSetsCount,
            carsPerSet = actualCarsPerSet,
            roundSubmitted = state.currentRound,
            isPlayerBid = true,
            proposedVehicleSpecIds = representativeSpecIds,
            proposedVehicleNames = proposedVehicleNames,
            requestedCompensationPerVlKm = compPerVlKm,
            proposedConsists = normalizedConsists
        )

        val existingAiBids = state.submittedBids.filter { it.tenderId == tenderId && !it.isPlayerBid }
        val activeAiStates = state.aiCarrierStates.ifEmpty { AiCarrierProfileCatalog.createInitialAiStates() }
        val aiBids = if (existingAiBids.isEmpty()) {
            TenderEvaluationEngine.generateAiBids(
                tender = tender,
                route = route,
                currentRound = tender.roundAnnounced,
                aiStates = activeAiStates,
                market = AiMarketEnvironment(fuelPrices = state.fuelPrices),
                activeCompetitorContracts = state.competitorContracts
            )
        } else {
            emptyList()
        }

        val updatedBids = state.submittedBids + playerBid + aiBids

        val updatedState = state.copy(
            money = state.money - bidCost,
            submittedBids = updatedBids,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _gameState.value = updatedState
        _userMessage.value = "Nabídka na linku ${route.code} (${route.name}) podána s kompenzací ${compPerVlKm.roundToInt()} Kč/vlkm (celkem ${effectiveRoundComp} Kč/kolo). Vyhodnocení proběhne v Kole ${tender.roundDeadline}!"
        if (_selectedTenderForBid.value?.id == tenderId) {
            _selectedTenderForBid.value = null
            _pendingArenaTender.value = tender
            _currentScreen.value = AppScreen.ROUTES
        }
        persist()
    }

    fun awardWonTenderContract(tender: RouteTender, winningBid: TenderBid) {
        val state = _gameState.value
        if (state.activeContracts.any { it.routeId == tender.routeId }) {
            _userMessage.value = "Tuto linku již provozujete!"
            return
        }
        val route = RouteCatalog.getById(tender.routeId)
        val playerBid = state.submittedBids.find { it.tenderId == tender.id && it.isPlayerBid }
        val vlkm = (tender.requirements.runsPerRound * route.distanceKm).coerceAtLeast(1)
        val effectiveSubsidy = if (winningBid.requestedCompensationPerVlKm > 0.0) {
            winningBid.requestedCompensationPerVlKm
        } else {
            (winningBid.requestedCompensationPerRound.toDouble() / vlkm).coerceAtLeast(1.0)
        }
        val contract = ActiveContract(
            routeId = tender.routeId,
            assignedTrainUnitIds = emptyList(),
            contractRoundsLeft = tender.requirements.contractRounds,
            contractRoundsTotal = tender.requirements.contractRounds,
            contractedSubsidyPerVlKm = effectiveSubsidy,
            agreedCompensationPerRound = winningBid.requestedCompensationPerRound,
            agreedTicketPrice = winningBid.ticketPrice,
            requirements = tender.requirements,
            marketConditions = tender.marketConditions,
            contractId = "contract_${tender.id}_${System.currentTimeMillis()}",
            tenderId = tender.id,
            winningCarrierId = "player",
            proposedVehicleNames = playerBid?.proposedVehicleNames ?: emptyList()
        )
        val updatedTenders = state.availableTenders.map {
            if (it.id == tender.id) it.copy(status = TenderStatus.AWARDED, winningBidId = winningBid.id) else it
        }
        val openCount = updatedTenders.count { it.status == TenderStatus.OPEN }
        val occupiedRouteIds = (state.activeContracts.map { it.routeId } + tender.routeId + state.competitorContracts.map { it.routeId }).toSet()
        val finalTenders = if (openCount < 6) {
            TenderEvaluationEngine.replenishAvailableTenders(
                currentTenders = updatedTenders,
                activeContractRouteIds = occupiedRouteIds,
                allRoutes = RouteCatalog.allRoutes,
                currentRound = state.currentRound,
                targetCount = 6
            )
        } else {
            updatedTenders
        }

        val syncedState = syncAutoCrews(
            state.copy(
                activeContracts = state.activeContracts + contract,
                availableTenders = finalTenders,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        val checkedState = checkAchievements(syncedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "🎉 Smlouva na linku ${route.code} (${route.name}) byla úspěšně podepsána na ${tender.requirements.contractRounds} kol!"
        }
        persist()
    }

    fun resolveTenderEvaluation(tender: RouteTender, winningBid: TenderBid) {
        val state = _gameState.value
        val currentTender = state.availableTenders.find { it.id == tender.id }
        if (currentTender != null && currentTender.status != TenderStatus.OPEN) {
            return
        }
        if (state.activeContracts.any { it.routeId == tender.routeId } ||
            state.competitorContracts.any { it.routeId == tender.routeId }
        ) {
            return
        }
        val route = RouteCatalog.getById(tender.routeId)
        val tenderBids = state.submittedBids.filter { it.tenderId == tender.id }
        val updatedAiStates = state.aiCarrierStates.ifEmpty { AiCarrierProfileCatalog.createInitialAiStates() }.toMutableMap()
        tenderBids.filter { !it.isPlayerBid }.forEach { b ->
            updatedAiStates[b.carrierId]?.let { ai ->
                updatedAiStates[b.carrierId] = ai.copy(
                    tendersParticipated = ai.tendersParticipated + 1,
                    tendersWon = if (!winningBid.isPlayerBid && winningBid.carrierId == b.carrierId) ai.tendersWon + 1 else ai.tendersWon
                )
            }
        }
        if (!winningBid.isPlayerBid && tenderBids.none { it.carrierId == winningBid.carrierId }) {
            updatedAiStates[winningBid.carrierId]?.let { ai ->
                updatedAiStates[winningBid.carrierId] = ai.copy(
                    tendersParticipated = ai.tendersParticipated + 1,
                    tendersWon = ai.tendersWon + 1
                )
            }
        }

        if (winningBid.isPlayerBid) {
            _gameState.value = state.copy(aiCarrierStates = updatedAiStates)
            awardWonTenderContract(tender, winningBid)
        } else {
            val competitorContract = com.example.dopravce.model.route.CompetitorContract(
                id = "comp_contract_${tender.id}_${System.currentTimeMillis()}",
                routeId = tender.routeId,
                carrierId = winningBid.carrierId,
                carrierName = winningBid.carrierName,
                contractRoundsLeft = tender.requirements.contractRounds,
                contractRoundsTotal = tender.requirements.contractRounds,
                agreedCompensationPerRound = winningBid.requestedCompensationPerRound,
                roundAwarded = state.currentRound
            )
            val updatedCompetitorContracts = state.competitorContracts + competitorContract

            val updatedTenders = state.availableTenders.map {
                if (it.id == tender.id) it.copy(status = TenderStatus.AWARDED, winningBidId = winningBid.id) else it
            }
            val openCount = updatedTenders.count { it.status == TenderStatus.OPEN }
            val occupiedRouteIds = (state.activeContracts.map { it.routeId } + updatedCompetitorContracts.map { it.routeId }).toSet()
            val finalTenders = if (openCount < 6) {
                TenderEvaluationEngine.replenishAvailableTenders(
                    currentTenders = updatedTenders,
                    activeContractRouteIds = occupiedRouteIds,
                    allRoutes = RouteCatalog.allRoutes,
                    currentRound = state.currentRound,
                    targetCount = 6
                )
            } else {
                updatedTenders
            }

            _gameState.value = state.copy(
                competitorContracts = updatedCompetitorContracts,
                availableTenders = finalTenders,
                aiCarrierStates = updatedAiStates,
                lastSavedTimestamp = System.currentTimeMillis()
            )
            _userMessage.value = "Soutěž na linku ${route.code} (${route.name}) skončila. Zakázku získal dopravce ${winningBid.carrierName} na ${tender.requirements.contractRounds} kol."
            persist()
        }
    }

    fun tenderForRoute(route: RailwayRoute) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        if (state.activeContracts.any { it.routeId == route.id }) {
            _userMessage.value = "Tuto linku již provozujete!"
            return
        }

        val existingTender = state.availableTenders.find { it.routeId == route.id }
        val tender = existingTender ?: TenderEvaluationEngine.generateTenderForRoute(route, state.currentRound.coerceAtLeast(1))

        val compensation = (route.roundVlKm * route.subsidyPerVlKm).toLong()
        val contract = ActiveContract(
            routeId = route.id,
            assignedTrainUnitIds = emptyList(),
            contractRoundsLeft = tender.requirements.contractRounds,
            contractRoundsTotal = tender.requirements.contractRounds,
            contractedSubsidyPerVlKm = route.subsidyPerVlKm,
            agreedCompensationPerRound = compensation,
            agreedTicketPrice = route.ticketPrice,
            requirements = tender.requirements,
            marketConditions = tender.marketConditions,
            contractId = "contract_${route.id}_${System.currentTimeMillis()}",
            tenderId = tender.id,
            winningCarrierId = "player"
        )

        val updatedTenders = state.availableTenders.map {
            if (it.id == tender.id) it.copy(status = TenderStatus.AWARDED) else it
        }

        val syncedState = syncAutoCrews(
            state.copy(
                activeContracts = state.activeContracts + contract,
                availableTenders = updatedTenders,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        val checkedState = checkAchievements(syncedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "Získali jste provozní smlouvu na linku ${route.code} (${route.name})!"
        }
        persist()
    }

    fun launchCommercialRoute(
        path: CommercialRoutePath,
        customName: String?,
        dailyPairs: Int,
        ticketPrice: Double
    ): String? {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return null
        }
        if (state.currentRound < 1) {
            _userMessage.value = "Nejprve dokončete Kolo 0 na Drážním úřadě."
            return null
        }
        val cleanPairs = dailyPairs.coerceIn(1, 10)
        val maxFare = path.referenceTicketPrice * 1.8
        val cleanPrice = ticketPrice.coerceIn(0.0, maxFare)

        val usedCodes = state.customCommercialRoutes.map { it.code }.toSet()
        var idx = 1
        while (usedCodes.contains("KM$idx")) idx++
        val code = "KM$idx"
        val routeId = "comm_${UUID.randomUUID().toString().take(8)}"

        val commercialRoute = CzechCommercialNetwork.createCommercialRoute(
            path = path,
            routeId = routeId,
            code = code,
            customName = customName,
            dailyPairs = cleanPairs,
            ticketPrice = cleanPrice
        )
        val req = com.example.dopravce.model.route.TenderRequirements(
            dailyTrainPairs = cleanPairs,
            requiredCapacityPerTrain = commercialRoute.requiredCapacity,
            contractRounds = 999,
            requiresNewVehicles = false,
            requiredTraction = commercialRoute.traction,
            requiresEtcs = commercialRoute.requiresEtcs,
            requiresLowFloor = false,
            minRequiredPunctualityPercent = 85
        )
        val contract = ActiveContract(
            routeId = routeId,
            assignedTrainUnitIds = emptyList(),
            contractRoundsLeft = 999,
            contractRoundsTotal = 999,
            contractedSubsidyPerVlKm = 0.0,
            agreedCompensationPerRound = 0L,
            agreedTicketPrice = cleanPrice,
            requirements = req,
            marketConditions = null,
            contractId = "contract_$routeId",
            tenderId = null,
            winningCarrierId = "player",
            isCommercial = true,
            commercialNodeIds = path.nodeIds
        )

        val syncedState = syncAutoCrews(
            state.copy(
                customCommercialRoutes = state.customCommercialRoutes + commercialRoute,
                activeContracts = state.activeContracts + contract,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        val checkedState = checkAchievements(syncedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "Komerční linka ${commercialRoute.code} (${commercialRoute.name}) spuštěna. Nyní na ni přiřaďte soupravu."
        }
        persist()
        return routeId
    }

    fun updateCommercialRoute(
        routeId: String,
        dailyPairs: Int,
        ticketPrice: Double
    ) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val contract = state.activeContracts.find { it.routeId == routeId && it.isCommercial } ?: return
        val existingRoute = state.customCommercialRoutes.find { it.id == routeId } ?: return
        val cleanPairs = dailyPairs.coerceIn(1, 10)
        val refFare = CzechCommercialNetwork.calculateReferenceTicketPrice(existingRoute.distanceKm, existingRoute.category)
        val cleanPrice = ticketPrice.coerceIn(0.0, refFare * 1.8)

        val updatedRoute = existingRoute.copy(
            dailyTrips = cleanPairs * 2,
            ticketPrice = cleanPrice
        )
        val updatedReq = contract.effectiveRequirements(updatedRoute).copy(dailyTrainPairs = cleanPairs)
        val updatedContract = contract.copy(
            agreedTicketPrice = cleanPrice,
            requirements = updatedReq
        )

        _gameState.value = state.copy(
            customCommercialRoutes = state.customCommercialRoutes.map { if (it.id == routeId) updatedRoute else it },
            activeContracts = state.activeContracts.map { if (it.routeId == routeId) updatedContract else it },
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Nastavení komerční linky ${updatedRoute.code} upraveno (${cleanPrice.roundToInt()} Kč • $cleanPairs párů/den)."
        persist()
    }

    fun cancelContract(routeId: String) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val contract = state.activeContracts.find { it.routeId == routeId }
        if (contract == null) {
            _userMessage.value = "Tuto linku nemáte v aktivních smlouvách!"
            return
        }
        val route = state.resolveRoute(routeId)

        if (contract.isCommercial) {
            val updatedContracts = state.activeContracts.filter { it.routeId != routeId }
            val updatedCommercialRoutes = state.customCommercialRoutes.filter { it.id != routeId }
            val updatedTrains = state.ownedTrains.map { t ->
                if (contract.assignedTrainUnitIds.contains(t.id)) t.copy(assignedRouteId = null) else t
            }
            _gameState.value = syncAutoCrews(
                state.copy(
                    activeContracts = updatedContracts,
                    customCommercialRoutes = updatedCommercialRoutes,
                    ownedTrains = updatedTrains,
                    lastSavedTimestamp = System.currentTimeMillis()
                )
            )
            _userMessage.value = "Provoz komerční linky ${route.code} (${route.name}) byl bez sankce ukončen."
            persist()
            return
        }

        val penaltyFee = (route.roundVlKm * 30L).coerceAtLeast(75_000L)
        val newReputation = (state.reputation - 6).coerceIn(0, 100)
        val newMoney = state.money - penaltyFee

        var isOver = state.isGameOver
        var overTitle = state.gameOverTitle
        var overMsg = state.gameOverMessage

        if (newMoney < -250_000L) {
            isOver = true
            overTitle = "Bankrot společnosti"
            overMsg = "Smluvní pokuta za odstoupení od smlouvy (${penaltyFee} Kč) uvrhla společnost do insolvence."
        }

        val updatedContracts = state.activeContracts.filter { it.routeId != routeId }
        val updatedTrains = state.ownedTrains.map { t ->
            if (contract.assignedTrainUnitIds.contains(t.id)) t.copy(assignedRouteId = null) else t
        }

        _gameState.value = syncAutoCrews(
            state.copy(
                money = newMoney,
                reputation = newReputation,
                activeContracts = updatedContracts,
                ownedTrains = updatedTrains,
                isGameOver = isOver,
                gameOverTitle = overTitle,
                gameOverMessage = overMsg,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        _userMessage.value = "Smlouva na linku ${route.name} byla předčasně ukončena. Uhrazena smluvní sankce ${penaltyFee} Kč."
        if (isOver) {
            _currentScreen.value = AppScreen.GAME_OVER
        }
        persist()
    }

    // --- FUEL & ENERGY ---
    fun buyDiesel(liters: Double) {
        if (liters <= 0.0) return
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val cost = (liters * state.fuelPrices.dieselPerLiter).toLong().coerceAtLeast(1L)
        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na nákup ${liters.toInt()} l nafty (${cost} Kč)!"
            return
        }

        _gameState.value = state.copy(
            money = state.money - cost,
            dieselLiters = state.dieselLiters + liters,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Zakoupeno ${liters.toInt()} litrů motorové nafty za ${cost} Kč."
        persist()
    }

    fun buyDiesel(liters: Int) = buyDiesel(liters.toDouble())

    fun buyElectricity(mwh: Double) {
        if (mwh <= 0.0) return
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val cost = (mwh * state.fuelPrices.electricityPerMWh).toLong().coerceAtLeast(1L)
        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na nákup ${String.format(Locale.US, "%.1f", mwh)} MWh elektřiny (${cost} Kč)!"
            return
        }

        _gameState.value = state.copy(
            money = state.money - cost,
            electricityMWh = state.electricityMWh + mwh,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Zakoupeno ${String.format(Locale.US, "%.1f", mwh)} MWh trakční elektřiny za ${cost} Kč."
        persist()
    }

    fun buyCoffeeBags(bags: Int) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val cost = bags * 2000L
        if (state.money < cost) {
            _userMessage.value = "Nedostatek financí na nákup kávy!"
            return
        }

        _gameState.value = state.copy(
            money = state.money - cost,
            coffeeBags = state.coffeeBags + bags,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Zakoupeno $bags balení výběrové kávy pro stevardy a úřad."
        persist()
    }

    // --- COMPLEMENTARY SERVICES ---
    fun activateService(serviceType: ComplementaryServiceType, permanent: Boolean) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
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
            passengerSatisfaction = (state.passengerSatisfaction + serviceType.satisfactionBonus).coerceAtMost(100),
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Služba ${serviceType.title} zavedena na všechny linky!"
        persist()
    }

    // --- LOANS ---
    fun takeBankLoan(principal: Long, repayment: Long, rounds: Int, name: String) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Úvěr nelze sjednat."
            return
        }
        if (principal <= 0L) {
            _userMessage.value = "Neplatná výše úvěru: jistina musí být větší než 0 Kč!"
            return
        }
        if (repayment <= 0L) {
            _userMessage.value = "Neplatná výše splátky: splátka musí být větší než 0 Kč!"
            return
        }
        if (rounds <= 0) {
            _userMessage.value = "Neplatná doba splácení: počet kol musí být alespoň 1!"
            return
        }
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            _userMessage.value = "Neplatný název úvěrového produktu!"
            return
        }
        if (state.activeLoans.any { it.name.trim().equals(trimmedName, ignoreCase = true) }) {
            _userMessage.value = "Úvěr \"$trimmedName\" již máte aktivně sjednán! Další čerpání stejného produktu není povoleno."
            return
        }
        if (state.money < -50_000L) {
            _userMessage.value = "Banka zamítla úvěr z důvodu záporného hotovostního salda a rizika platební neschopnosti!"
            return
        }
        if (state.activeLoans.size >= 3) {
            _userMessage.value = "Banka nepovoluje čerpat více než 3 souběžné úvěry!"
            return
        }

        val totalRepayment: Long
        try {
            totalRepayment = Math.multiplyExact(repayment, rounds.toLong())
            Math.addExact(state.money, principal)
        } catch (e: ArithmeticException) {
            _userMessage.value = "Parametry úvěru překračují bezpečný limit číselného rozsahu!"
            return
        }

        if (totalRepayment < principal) {
            _userMessage.value = "Neplatné parametry úvěru: celková splacená částka nesmí být nižší než jistina!"
            return
        }

        val nominalAmort = principal / rounds
        val remainder = principal % rounds
        val finalRoundAmort = nominalAmort + remainder
        if (repayment < finalRoundAmort) {
            _userMessage.value = "Neplatné parametry úvěru: splátka ($repayment Kč) nestačí na úmor v posledním kole ($finalRoundAmort Kč)!"
            return
        }

        val currentTotalDebt = state.activeLoans.sumOf { it.roundRepayment * it.roundsRemaining }
        val maxAllowedDebt = 6_000_000L
        if (currentTotalDebt + totalRepayment > maxAllowedDebt) {
            _userMessage.value = "Banka zamítla úvěr: celkové budoucí zadlužení by překročilo limit společnosti (${maxAllowedDebt / 1_000_000} mil. Kč)!"
            return
        }

        val loan = BankLoan(
            id = "loan_" + UUID.randomUUID().toString().take(6),
            principal = principal,
            roundRepayment = repayment,
            roundsRemaining = rounds,
            name = trimmedName,
            initialRounds = rounds,
            remainingPrincipal = principal
        )

        _gameState.value = state.copy(
            money = state.money + principal,
            activeLoans = state.activeLoans + loan,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Banka vám schválila úvěr $trimmedName ve výši $principal Kč."
        persist()
    }

    fun repayLoanEarly(loan: BankLoan) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return
        }
        val currentLoan = state.activeLoans.find { it.id == loan.id } ?: return
        val payoffAmount = currentLoan.remainingPrincipal
        if (state.money < payoffAmount) {
            _userMessage.value = "Nedostatek financí na předčasné splacení jistiny úvěru (${payoffAmount} Kč)!"
            return
        }

        val updatedState = state.copy(
            money = state.money - payoffAmount,
            activeLoans = state.activeLoans.filter { it.id != currentLoan.id },
            lastSavedTimestamp = System.currentTimeMillis()
        )
        val checkedState = checkAchievements(updatedState)
        _gameState.value = checkedState
        if (_userMessage.value == null || !_userMessage.value!!.startsWith("🏆")) {
            _userMessage.value = "Úvěr ${currentLoan.name} byl předčasně splacen v plné výši jistiny (${payoffAmount} Kč). Budoucí úroky byly odpuštěny!"
        }
        persist()
    }

    // --- EVENTS & ROUND EXECUTION ---
    fun checkAndTriggerEvent(): Boolean {
        val state = _gameState.value
        // Nelze vyvolat událost pokud hra skončila, dopravce nemá smlouvy, nebo už čeká nevyřešená událost
        if (state.isGameOver || state.activeContracts.isEmpty() || state.currentActiveEvent != null) return false

        // Adaptivní frekvence výskytu podle počtu kol od poslední události a velikosti sítě
        val triggerChancePercent = EventCatalog.calculateAdaptiveTriggerProbability(
            roundsSinceLastEvent = state.roundsSinceLastEvent,
            activeContractsCount = state.activeContracts.size
        )

        if (randomSource.nextInt(100) < triggerChancePercent) {
            val selection = EventCatalog.selectEligibleEvent(
                currentRound = state.currentRound,
                activeContracts = state.activeContracts,
                allRoutes = RouteCatalog.allRoutes + state.customCommercialRoutes,
                eventCooldowns = state.eventCooldowns,
                random = randomSource
            ) ?: return false

            val (selectedTemplate, chosenRoute) = selection
            val assignedContract = state.activeContracts.find { it.routeId == chosenRoute.id }
            val assignedTrain = state.ownedTrains.find { assignedContract?.assignedTrainUnitIds?.contains(it.id) == true }
                ?: state.ownedTrains.firstOrNull()
            val trainDisplayName = assignedTrain?.let { unit ->
                val spec = TrainCatalog.getById(unit.specId)
                "${unit.customName} (${spec.modelName})"
            }

            val event = EventCatalog.generateEventForActiveRoute(
                template = selectedTemplate,
                route = chosenRoute,
                trainName = trainDisplayName,
                random = randomSource
            )

            // Zaznamenání cooldownu pro daný typ události a reset čítače klidných kol
            val updatedCooldowns = state.eventCooldowns + (selectedTemplate.id to (state.currentRound + selectedTemplate.cooldownRounds))

            _gameState.value = state.copy(
                currentActiveEvent = event,
                eventCooldowns = updatedCooldowns,
                roundsSinceLastEvent = 0,
                lastSavedTimestamp = System.currentTimeMillis()
            )
            persist()
            return true
        }

        _gameState.value = state.copy(
            roundsSinceLastEvent = state.roundsSinceLastEvent + 1
        )
        return false
    }

    fun resolveEvent(optionIndex: Int, minigameSucceeded: Boolean = true) {
        val state = _gameState.value
        // Ochrana proti vícenásobnému vyhodnocení stejného rozhodnutí a ověření platnosti
        if (state.isGameOver || state.isResolvingEvent) return
        val event = state.currentActiveEvent ?: return
        val option = event.options.getOrNull(optionIndex) ?: return
        val resolved = option.resolveOutcome(minigameSucceeded)

        // Nastavíme zámek pro atomické vyhodnocení
        _gameState.value = state.copy(isResolvingEvent = true)

        val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
        val sign = if (resolved.moneyChange > 0) "+" else ""
        val repSign = if (resolved.reputationChange > 0) "+" else ""
        val satSign = if (resolved.satisfactionChange > 0) "+" else ""
        val outcomeWithImpacts = "${resolved.resultStoryText} (Finance: $sign${numberFormat.format(resolved.moneyChange)} Kč | Reputace: $repSign${resolved.reputationChange} | Spokojenost: $satSign${resolved.satisfactionChange} %)"

        val newMoney = state.money + resolved.moneyChange
        val newReputation = (state.reputation + resolved.reputationChange).coerceIn(0, 100)
        val newSatisfaction = (state.passengerSatisfaction + resolved.satisfactionChange).coerceIn(0, 100)

        // Kontrola bankrotu po finančním dopadu události
        val isBankrupt = newMoney < 0
        val overTitle = if (isBankrupt) "Platební neschopnost po mimořádné události" else state.gameOverTitle
        val overMsg = if (isBankrupt) {
            "V důsledku finančních dopadů mimořádné události '${event.title}' klesl účet vaší společnosti na ${numberFormat.format(newMoney)} Kč. Dopravce vstoupil do insolvenčního řízení."
        } else state.gameOverMessage

        _gameState.value = state.copy(
            money = newMoney,
            reputation = newReputation,
            passengerSatisfaction = newSatisfaction,
            currentActiveEvent = null,
            lastEventOutcome = outcomeWithImpacts,
            isResolvingEvent = false,
            isGameOver = state.isGameOver || isBankrupt,
            gameOverTitle = overTitle,
            gameOverMessage = overMsg,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = outcomeWithImpacts

        if (isBankrupt) {
            _currentScreen.value = AppScreen.GAME_OVER
        }
        persist()
    }

    fun calculateFuelRequirement(): FuelRequirement = _gameState.value.calculateFuelRequirement()

    fun quickRefuelMissingFuel(req: FuelRequirement = calculateFuelRequirement()): Boolean {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Operaci nelze provést."
            return false
        }
        if (req.isSufficient) {
            _userMessage.value = "Zásoby paliva a elektřiny jsou již dostatečné."
            return true
        }

        val cost = req.costToRefuelMissing
        if (state.money < cost) {
            _userMessage.value = "Nemáte dostatek financí na dokoupení paliva (${cost} Kč)!"
            return false
        }

        val newDiesel = state.dieselLiters + kotlin.math.ceil(req.missingDieselLiters)
        val newElec = state.electricityMWh + (kotlin.math.ceil(req.missingElectricityMWh * 100.0) / 100.0)

        _gameState.value = state.copy(
            money = state.money - cost,
            dieselLiters = newDiesel,
            electricityMWh = newElec,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        _userMessage.value = "Chybějící palivo a elektřina byly úspěšně dokoupeny za ${cost} Kč."
        persist()
        return true
    }

    fun executeRound(allowFuelShortage: Boolean = false) {
        val state = _gameState.value
        if (state.isGameOver) {
            _userMessage.value = "Hra již skončila. Pro novou kariéru zahajte novou hru."
            return
        }
        if (state.currentRound == 0) {
            _userMessage.value = "Nejprve musíte dokončit Kolo 0 na Drážním úřadě!"
            return
        }

        var hadFuelShortage = false

        var totalTicketRev = 0L
        var totalSubsidyRev = 0L
        var totalFuelAccountingCost = 0L
        var emergencyFuelCashCost = 0L
        var totalTrackCost = 0L
        var totalMaintCost = 0L
        var totalPenalties = 0L
        var totalBonuses = 0L
        var totalPassengers = 0
        var totalRuns = 0
        var onTimeRuns = 0

        var dieselConsumedTotal = 0.0
        var electricityConsumedTotal = 0.0
        var groundedRoutesCount = 0
        var breakdownsCount = 0
        var satisfactionPenalty = 0
        val groundedNarratives = mutableListOf<String>()
        val breakdownNarratives = mutableListOf<String>()
        val narrativeParts = mutableListOf<String>()

        var currentDiesel = state.dieselLiters
        var currentElec = state.electricityMWh
        val updatedTrains = state.ownedTrains.toMutableList()

        val serviceBonusPercent = state.activeServices.sumOf { it.type.revenueBonusPercent }
        val serviceSatisfactionBonus = state.activeServices.sumOf { it.type.satisfactionBonus }

        // Automatický dispečink posádek pro kolo a sledování zkušeností
        val preDispatch = CrewDispatchEngine.autoAssignCrews(state)
        val dispatchedDrivers = preDispatch.drivers
        val dispatchedConductors = preDispatch.conductors
        val operatedDriverIds = mutableSetOf<String>()
        val operatedConductorIds = mutableSetOf<String>()

        // Personnel Salaries
        val driversSalary = dispatchedDrivers.sumOf { it.salaryPerRound }
        val conductorsSalary = dispatchedConductors.sumOf { it.salaryPerRound }
        val totalPersonnelCost = driversSalary + conductorsSalary

        // Crew checking per contract
        val availableVlakvedouci = dispatchedConductors.count { it.role == ConductorRole.VLAKVEDOUCI }
        val availablePruvodci = dispatchedConductors.count { it.role == ConductorRole.PRUVODCI }
        val availableDrivers = dispatchedDrivers.size

        var usedDrivers = 0
        var usedVlakvedouci = 0
        var usedPruvodci = 0

        val roundResults = mutableListOf<RouteRoundResult>()
        val updatedContractsWithResults = mutableListOf<ActiveContract>()

        state.activeContracts.forEach { contract ->
            val route = state.resolveRoute(contract.routeId)
            val assignedUnits = state.ownedTrains.filter { contract.assignedTrainUnitIds.contains(it.id) }

            var contractTicketRev = 0L
            var contractSubsidyRev = 0L
            var contractTrackFee = 0L
            var contractMaintCost = 0L
            var contractPenalties = 0L
            var contractBonuses = 0L
            var contractActualOccupancy = 0
            var contractPassengers = 0
            var contractPunctuality = 100
            var contractDieselConsumed = 0.0
            var contractElecConsumed = 0.0
            var contractFuelCost = 0L

            var isGrounded = false
            var routeGroundedReason: String? = null

            if (assignedUnits.isNotEmpty()) {
                val totalKm = route.roundVlKm
                val totalCarCount = assignedUnits.sumOf { it.getTotalVehicleCount() }
                val leadingUnits = assignedUnits.filter { TrainCatalog.getById(it.specId).canLeadTrain }
                val leadingUnitsCount = leadingUnits.size

                // Počet souprav pro obsluhu grafikonu
                val numberOfUnits = assignedUnits.size.coerceAtLeast(1)
                val baseRunsPerUnit = route.totalRoundTrips / numberOfUnits
                val remainderRuns = route.totalRoundTrips % numberOfUnits

                // Kapacita posuzována napříč nasazenými soupravami na lince (součet míst vs. požadavek × počet souprav)
                val totalAssignedSeats = assignedUnits.sumOf { it.getCompositionSeats(state.ownedTrains) }
                val avgSeatsPerTrain = assignedUnits.map { it.getCompositionSeats(state.ownedTrains) }.average().toInt().coerceAtLeast(1)

                // Evaluate crew rules
                val crewNeededDrivers = leadingUnitsCount.coerceAtLeast(1)
                val crewNeededVlakvedouci = if (totalCarCount <= 1) 0 else 1
                val crewNeededPruvodci = if (totalCarCount >= 6) 1 else 0

                val routeDispatchedDrivers = dispatchedDrivers.filter { d ->
                    leadingUnits.any { it.id == d.assignedTrainUnitId }
                }
                val hasDriver = if (leadingUnitsCount > 0) {
                    routeDispatchedDrivers.size >= crewNeededDrivers
                } else {
                    (availableDrivers - usedDrivers) >= crewNeededDrivers
                }

                val isTractionMismatch = (route.traction == TractionType.DIESEL && assignedUnits.any {
                    val spec = TrainCatalog.getById(it.specId)
                    spec.canLeadTrain && spec.traction == TractionType.ELECTRIC
                })
                if (isTractionMismatch) {
                    isGrounded = true
                    routeGroundedReason = "Zákaz výjezdu: Elektrické vozidlo nemůže jezdit na neelektrifikované trati."
                    groundedRoutesCount++
                    val penalty = if (contract.isCommercial) 0L else (totalKm * 40L).coerceAtLeast(60_000L)
                    totalPenalties += penalty
                    contractPenalties += penalty
                    satisfactionPenalty += 8
                    val suffix = if (penalty > 0L) " Sankce ${penalty} Kč." else " Na komerční lince nevznikly tržby."
                    groundedNarratives.add("Linka ${route.code} (${route.name}): Zákaz výjezdu! Elektrické vozidlo nemůže jezdit na nezatrolejované trati.$suffix")
                } else if (!hasDriver) {
                    // GROUNDED! Vlak bez strojvedoucího nevyjede na trať!
                    isGrounded = true
                    routeGroundedReason = "Vlak nevyjel pro nedostatek strojvedoucích."
                    groundedRoutesCount++
                    val penalty = if (contract.isCommercial) 0L else (totalKm * 45L).coerceAtLeast(60_000L)
                    totalPenalties += penalty
                    contractPenalties += penalty
                    satisfactionPenalty += 8
                    val suffix = if (penalty > 0L) " Pokuta ${penalty} Kč." else " Na komerční lince nevznikly tržby."
                    groundedNarratives.add("Linka ${route.code} (${route.name}): Vlak nevyjel pro nedostatek strojvedoucích!$suffix")
                } else {
                    usedDrivers += crewNeededDrivers
                    routeDispatchedDrivers.forEach { operatedDriverIds.add(it.id) }

                    val routeVlakvedouci = dispatchedConductors.filter {
                        it.assignedRouteId == contract.routeId && it.role == ConductorRole.VLAKVEDOUCI
                    }
                    val routePruvodci = dispatchedConductors.filter {
                        it.assignedRouteId == contract.routeId && it.role == ConductorRole.PRUVODCI
                    }

                    val hasVlakvedouci = if (crewNeededVlakvedouci == 0) true
                    else routeVlakvedouci.size >= crewNeededVlakvedouci || (availableVlakvedouci - usedVlakvedouci) >= crewNeededVlakvedouci
                    val hasPruvodci = if (crewNeededPruvodci == 0) true
                    else routePruvodci.size >= crewNeededPruvodci || (availablePruvodci - usedPruvodci) >= crewNeededPruvodci

                    if (hasVlakvedouci) usedVlakvedouci += crewNeededVlakvedouci
                    if (hasPruvodci) usedPruvodci += crewNeededPruvodci
                    (routeVlakvedouci + routePruvodci).forEach { operatedConductorIds.add(it.id) }

                    val crewComplete = hasVlakvedouci && hasPruvodci
                    if (!crewComplete) {
                        totalPenalties += 20_000L
                        contractPenalties += 20_000L
                    }

                    // Kvalifikační kontrola strojvedoucích (trakce a ETCS)
                    var unqualifiedTractionCount = 0
                    var unqualifiedEtcsCount = 0
                    leadingUnits.forEach { leadUnit ->
                        val spec = TrainCatalog.getById(leadUnit.specId)
                        val drv = dispatchedDrivers.find { it.assignedTrainUnitId == leadUnit.id }
                        if (drv != null) {
                            val effectiveTraction = if (spec.traction == TractionType.NONE) route.traction else spec.traction
                            if (effectiveTraction != TractionType.NONE && !drv.qualifiedTractions.contains(effectiveTraction)) {
                                unqualifiedTractionCount++
                            }
                            if (route.requiresEtcs && !drv.hasEtcsQualification) {
                                unqualifiedEtcsCount++
                            }
                        }
                    }
                    if (unqualifiedTractionCount > 0) {
                        val trPenalty = unqualifiedTractionCount * 25_000L
                        totalPenalties += trPenalty
                        contractPenalties += trPenalty
                        narrativeParts.add("⚠️ Linka ${route.code}: ${unqualifiedTractionCount}× strojvedoucí bez oprávnění na trakci soupravy (pokuta ${trPenalty} Kč).")
                    }
                    if (unqualifiedEtcsCount > 0) {
                        val etcsDrvPenalty = unqualifiedEtcsCount * 18_000L
                        totalPenalties += etcsDrvPenalty
                        contractPenalties += etcsDrvPenalty
                        narrativeParts.add("⚠️ Linka ${route.code}: ${unqualifiedEtcsCount}× strojvedoucí bez certifikace ETCS pro koridor (pokuta ${etcsDrvPenalty} Kč).")
                    }

                    val driverPunctualityBonus = if (routeDispatchedDrivers.isNotEmpty()) {
                        routeDispatchedDrivers.map { it.careerTier.punctualityBonusPercent }.average().roundToInt()
                    } else 0
                    val driverBreakdownReduction = if (routeDispatchedDrivers.isNotEmpty()) {
                        routeDispatchedDrivers.map { it.careerTier.breakdownReductionPercent }.average().roundToInt()
                    } else 0
                    val conductorRevenueBonusPercent = (routeVlakvedouci + routePruvodci)
                        .sumOf { it.careerTier.satisfactionRevenueBonusPercent }
                        .coerceAtMost(5)
                    val qualPunctPenalty = (unqualifiedTractionCount * 6) + (unqualifiedEtcsCount * 4)

                    val baseSeats = avgSeatsPerTrain.coerceAtLeast(0)
                    val ticketRev: Long
                    val subsidyRev: Long

                    if (contract.isCommercial) {
                        val commOutcome = CommercialEconomyEngine.simulateCommercialRound(
                            route = route,
                            contract = contract,
                            avgSeatsPerTrain = baseSeats,
                            state = state,
                            serviceBonusPercent = serviceBonusPercent,
                            serviceSatisfactionBonus = serviceSatisfactionBonus,
                            conductorRevenueBonusPercent = conductorRevenueBonusPercent
                        )
                        contractActualOccupancy = commOutcome.actualOccupancyPercent
                        contractPassengers = commOutcome.passengersCarried
                        totalPassengers += commOutcome.passengersCarried
                        ticketRev = commOutcome.ticketRevenue
                        subsidyRev = 0L
                    } else {
                        // Přepravní výkon v osobokilometrech (oskm): max. místa soupravy * reálná obsazenost * délka trasy * výnos dle kategorie (~0,80 Kč/oskm)
                        val (defMinOcc, defMaxOcc) = TenderEvaluationEngine.expectedOccupancyRange(route)
                        val defaultBaseOcc = (defMinOcc + defMaxOcc) / 2.0
                        val baseOcc = contract.marketConditions?.let { (it.minOccupancyPercent + it.maxOccupancyPercent) / 2.0 } ?: defaultBaseOcc
                        val satisfactionModifier = (1.0 + (state.passengerSatisfaction + serviceSatisfactionBonus - 60) / 250.0).coerceIn(0.90, 1.12)
                        val occSeed = (state.currentRound.toLong() * 7919L) xor
                            (route.id.hashCode().toLong() * 131L) xor
                            ((contract.marketConditions?.randomSeed ?: 17).toLong() * 31L)
                        val occRng = kotlin.random.Random(occSeed)
                        val occRoll = occRng.nextDouble()
                        val roundOccDelta = when {
                            occRoll < 0.24 -> 3.5 + occRng.nextDouble() * 6.0
                            occRoll < 0.76 -> -2.0 + occRng.nextDouble() * 4.8
                            else -> -4.5 + occRng.nextDouble() * 3.5
                        }
                        val effOccPercent = ((baseOcc * satisfactionModifier) + roundOccDelta).coerceIn(22.0, 65.0)
                        contractActualOccupancy = effOccPercent.roundToInt()
                        val demandPerTrip = if (baseSeats > 0) {
                            (baseSeats * (effOccPercent / 100.0)).roundToInt().coerceIn(1, baseSeats)
                        } else 0
                        val roundPassengers = demandPerTrip * route.totalRoundTrips
                        totalPassengers += roundPassengers
                        contractPassengers = roundPassengers

                        // Revenues (tržby z jízdních dokladů v oskm + bonus ze zkušenosti vlakových čet a služeb)
                        val monthlyOskm = roundPassengers.toLong() * route.distanceKm.toLong()
                        val fareYieldPerOskm = TenderCostEstimateCalculator.getPlayerOskmYield(route.category)
                        ticketRev = (monthlyOskm * fareYieldPerOskm * (1.0 + (serviceBonusPercent + conductorRevenueBonusPercent) / 100.0)).roundToLong()
                        subsidyRev = if (contract.agreedCompensationPerRound > 0L) {
                            contract.agreedCompensationPerRound
                        } else {
                            (totalKm * contract.contractedSubsidyPerVlKm).toLong()
                        }
                    }

                    totalTicketRev += ticketRev
                    totalSubsidyRev += subsidyRev
                    contractTicketRev = ticketRev
                    contractSubsidyRev = subsidyRev

                    // SŽ track fee per 2027 Tariff (Příloha C)
                    val trackFee = InfrastructureCostCalculator.calculateRoundTrackCost(route, assignedUnits, state.ownedTrains, route.totalRoundTrips)
                    totalTrackCost += trackFee
                    contractTrackFee = trackFee

                    // ETCS compliance check
                    if (route.requiresEtcs && assignedUnits.none { it.hasEtcs }) {
                        totalPenalties += 45_000L
                        contractPenalties += 45_000L
                    }

                    // Wi-Fi equipment bonus
                    if (assignedUnits.any { it.hasWifi } && ticketRev > 0L) {
                        val wifiBonus = (ticketRev * 0.04).toLong()
                        totalBonuses += wifiBonus
                        contractBonuses += wifiBonus
                    }

                    // Standards compliance bonus (pouze pro dotované smlouvy s objednatelem)
                    if (!contract.isCommercial) {
                        val requiredSets = contract.getRequiredTrainSetsCount(route)
                        val totalRequiredSeats = (contract.requirements?.requiredCapacityPerTrain ?: route.requiredCapacity) * requiredSets
                        val meetsCapacity = totalAssignedSeats >= totalRequiredSeats
                        val meetsLowFloor = !route.requiresLowFloor || assignedUnits.any { it.isLowFloorComposition(state.ownedTrains) }
                        val meetsEtcs = !route.requiresEtcs || assignedUnits.any { it.hasEtcs }
                        if (meetsCapacity && meetsLowFloor && meetsEtcs && crewComplete) {
                            val standardBonus = when (route.category) {
                                RouteCategory.EXPRESS -> 25_000L
                                RouteCategory.FAST -> 15_000L
                                RouteCategory.SUBURBAN -> 8_000L
                            }
                            totalBonuses += standardBonus
                            contractBonuses += standardBonus
                        }
                    }

                    // Maintenance & Fuel poměrně rozdělené mezi obíhající soupravy
                    assignedUnits.forEachIndexed { unitIdx, unit ->
                        val unitRuns = baseRunsPerUnit + if (unitIdx < remainderRuns) 1 else 0
                        val unitKm = unitRuns * route.distanceKm

                        val spec = TrainCatalog.getById(unit.specId)
                        val unitMaint = (unitKm * spec.maintenancePerKm).toLong()
                        totalMaintCost += unitMaint
                        contractMaintCost += unitMaint

                        var trainFuelPer100 = spec.fuelPer100Km
                        unit.attachedCarIds.forEach { carId ->
                            val car = state.ownedTrains.find { it.id == carId }
                            if (car != null) {
                                val carSpec = TrainCatalog.getById(car.specId)
                                trainFuelPer100 += carSpec.fuelPer100Km
                                val carMaint = (unitKm * carSpec.maintenancePerKm).toLong()
                                totalMaintCost += carMaint
                                contractMaintCost += carMaint
                            }
                        }

                        if (spec.traction == TractionType.DIESEL) {
                            val neededLiters = (unitKm / 100.0) * trainFuelPer100
                            dieselConsumedTotal += neededLiters
                            contractDieselConsumed += neededLiters
                            if (currentDiesel + 0.05 >= neededLiters) {
                                currentDiesel = (currentDiesel - neededLiters).coerceAtLeast(0.0)
                            } else {
                                val missing = neededLiters - currentDiesel
                                currentDiesel = 0.0
                                val emergency = (missing * state.fuelPrices.dieselPerLiter * 1.25).toLong().coerceAtLeast(1L)
                                emergencyFuelCashCost += emergency
                                contractFuelCost += emergency
                            }
                        } else {
                            val neededMWh = ((unitKm / 100.0) * trainFuelPer100) / 1000.0
                            electricityConsumedTotal += neededMWh
                            contractElecConsumed += neededMWh
                            if (currentElec + 0.005 >= neededMWh) {
                                currentElec = (currentElec - neededMWh).coerceAtLeast(0.0)
                            } else {
                                val missing = neededMWh - currentElec
                                currentElec = 0.0
                                val emergency = (missing * state.fuelPrices.electricityPerMWh * 1.25).toLong().coerceAtLeast(1L)
                                emergencyFuelCashCost += emergency
                                contractFuelCost += emergency
                            }
                        }

                        // Wear and tear on lead unit
                        val wearDrop = ((unitKm / 400.0).toInt()).coerceIn(1, 4)
                        val unitIndex = updatedTrains.indexOfFirst { it.id == unit.id }
                        if (unitIndex != -1) {
                            val newCondition = (unit.conditionPercent - wearDrop).coerceAtLeast(10)
                            updatedTrains[unitIndex] = unit.copy(
                                conditionPercent = newCondition,
                                totalKilometers = unit.totalKilometers + unitKm
                            )
                            if (newCondition < 60) {
                                val breakdownRisk = ((60 - newCondition) * 2 - driverBreakdownReduction).coerceAtLeast(1)
                                if (randomSource.nextInt(100) < breakdownRisk) {
                                    breakdownsCount++
                                    totalPenalties += 25_000L
                                    contractPenalties += 25_000L
                                    breakdownNarratives.add("Závada na soupravě ${unit.customName} (stav ${newCondition} %)! Zpoždění a oprava.")
                                    onTimeRuns -= 2
                                }
                            }
                        }

                        // Wear and tear on attached cars
                        unit.attachedCarIds.forEach { carId ->
                            val carIndex = updatedTrains.indexOfFirst { it.id == carId }
                            if (carIndex != -1) {
                                val c = updatedTrains[carIndex]
                                val newCarCond = (c.conditionPercent - 1).coerceAtLeast(10)
                                updatedTrains[carIndex] = c.copy(
                                    conditionPercent = newCarCond,
                                    totalKilometers = c.totalKilometers + unitKm
                                )
                            }
                        }
                    }

                    // Punctuality: base punctuality + round fluctuation + driver tier - wear/crew/qualification penalty
                    val basePunct = contract.marketConditions?.basePunctualityPercent ?: 90
                    val avgReliability = assignedUnits.map {
                        val s = TrainCatalog.getById(it.specId)
                        (s.baseReliability * (it.conditionPercent / 100.0)).toInt()
                    }.average().toInt()

                    val punctDelta = randomSource.nextInt(-4, 5)
                    val conditionPen = ((75 - avgReliability) / 3).coerceAtLeast(0)
                    val crewPen = if (crewComplete) 0 else 8
                    contractPunctuality = (basePunct + punctDelta + driverPunctualityBonus - conditionPen - crewPen - qualPunctPenalty).coerceIn(35, 100)

                    val routeOnTime = ((contractPunctuality / 100.0) * route.totalRoundTrips).toInt()
                    totalRuns += route.totalRoundTrips
                    onTimeRuns += routeOnTime

                    if (!contract.isCommercial) {
                        if (contractPunctuality >= 90) {
                            val punctBonus = (totalKm * 4L)
                            totalBonuses += punctBonus
                            contractBonuses += punctBonus
                        } else if (contractPunctuality < 75) {
                            val delayedTrips = route.totalRoundTrips - routeOnTime
                            val punctPenalty = (delayedTrips * 8_000L).coerceAtLeast(16_000L)
                            totalPenalties += punctPenalty
                            contractPenalties += punctPenalty
                        }
                    } else if (contractPunctuality < 75) {
                        satisfactionPenalty += 2
                    }
                }
            } else {
                isGrounded = true
                routeGroundedReason = "Na lince není nasazena žádná souprava!"
                val penalty = if (contract.isCommercial) 0L else (route.roundVlKm * 30L)
                totalPenalties += penalty
                contractPenalties += penalty
                groundedRoutesCount++
                val suffix = if (penalty > 0L) " Smluvní sankce $penalty Kč." else " Na komerční lince nevznikly tržby."
                groundedNarratives.add("Linka ${route.code} (${route.name}): Na lince není nasazena žádná souprava!$suffix")
            }

            // Record per-route round result
            val shareOfPersonnel = if (state.activeContracts.isNotEmpty()) totalPersonnelCost / state.activeContracts.size else 0L
            val routeProfit = (contractTicketRev + contractSubsidyRev + contractBonuses) - (contractTrackFee + contractFuelCost + contractMaintCost + contractPenalties + shareOfPersonnel)

            val roundResult = RouteRoundResult(
                roundNumber = state.currentRound,
                contractId = contract.contractId,
                routeId = route.id,
                plannedRuns = route.totalRoundTrips,
                actualRuns = if (isGrounded || assignedUnits.isEmpty()) 0 else route.totalRoundTrips,
                trainKm = if (isGrounded || assignedUnits.isEmpty()) 0 else route.roundVlKm,
                actualOccupancyPercent = if (isGrounded || assignedUnits.isEmpty()) 0 else contractActualOccupancy,
                passengersCarried = contractPassengers,
                ticketRevenue = contractTicketRev,
                compensationRevenue = contractSubsidyRev,
                trackInfrastructureFee = contractTrackFee,
                dieselLitersConsumed = contractDieselConsumed,
                electricityMWhConsumed = contractElecConsumed,
                fuelCost = contractFuelCost,
                personnelCost = shareOfPersonnel,
                maintenanceCost = contractMaintCost,
                penalties = contractPenalties,
                qualityBonuses = contractBonuses,
                operatingProfitLoss = routeProfit,
                punctualityPercent = contractPunctuality,
                passengerSatisfaction = state.passengerSatisfaction,
                groundedReason = if (isGrounded || assignedUnits.isEmpty()) (routeGroundedReason ?: "Nevypraveno") else null
            )
            roundResults.add(roundResult)

            // Contract decrement (commercial routes run open-ended until cancelled by player)
            if (contract.isCommercial) {
                updatedContractsWithResults.add(
                    contract.copy(
                        contractRoundsLeft = 999,
                        lastRoundResult = roundResult
                    )
                )
            } else {
                val left = contract.contractRoundsLeft - 1
                if (left > 0) {
                    updatedContractsWithResults.add(
                        contract.copy(
                            contractRoundsLeft = left,
                            lastRoundResult = roundResult
                        )
                    )
                } else {
                    narrativeParts.add("📜 Smlouva na linku ${route.code} (${route.name}) řádně skončila po ${contract.contractRoundsTotal} kolech.")
                }
            }
        }

        // Loan repayments
        val loanRepayments = state.activeLoans.sumOf { it.roundRepayment }

        // Net Cash Profit: money that actually changes player's bank account
        val netProfit = totalTicketRev + totalSubsidyRev + totalBonuses - emergencyFuelCashCost - totalTrackCost - totalMaintCost - totalPersonnelCost - totalPenalties - loanRepayments

        val punctuality = if (totalRuns > 0) ((onTimeRuns.toDouble() / totalRuns) * 100).toInt() else 100

        val newMoney = state.money + netProfit
        val newRound = state.currentRound + 1

        // Simulace aktivních konkurenčních smluv v tomto kole a aktualizace AI ekonomik
        val liveAiStates = state.aiCarrierStates.ifEmpty { AiCarrierProfileCatalog.createInitialAiStates() }.toMutableMap()
        val roundMarket = AiMarketEnvironment(fuelPrices = state.fuelPrices)
        val roundAiOutcomes = mutableMapOf<String, MutableList<AiContractRoundOutcome>>()
        state.competitorContracts.forEach { comp ->
            val aiState = liveAiStates[comp.carrierId] ?: return@forEach
            val r = RouteCatalog.getById(comp.routeId)
            val outcome = AiCarrierBiddingEngine.simulateContractRound(
                contract = comp,
                route = r,
                aiState = aiState,
                roundNumber = state.currentRound,
                market = roundMarket
            )
            roundAiOutcomes.getOrPut(comp.carrierId) { mutableListOf() }.add(outcome)
        }
        liveAiStates.keys.toList().forEach { carrierId ->
            val currentAi = liveAiStates[carrierId] ?: return@forEach
            val profile = AiCarrierProfileCatalog.getProfile(carrierId) ?: return@forEach
            val outcomes = roundAiOutcomes[carrierId].orEmpty()
            val roundPax = outcomes.sumOf { it.passengersCarried.toLong() }
            val roundRev = outcomes.sumOf { it.ticketRevenue + it.compensationRevenue + it.bonuses }
            val roundCost = outcomes.sumOf { it.trackCost + it.energyCost + it.crewCost + it.maintenanceCost + it.emptyKmCost + it.penalties + it.depreciationCost }
            val roundCashNet = outcomes.sumOf { it.cashNetProfit }
            val roundEconNet = outcomes.sumOf { it.economicNetProfit }
            val roundDep = outcomes.sumOf { it.depreciationCost }
            val lossesInRound = outcomes.count { it.economicNetProfit < 0L }

            val bgCashGain = if (!currentAi.isBankrupt) {
                ((profile.initialCommittedSets * 14_000L) * (if (currentAi.consecutiveLossRounds > 0) 0.5 else 1.0)).toLong()
            } else 0L

            var updatedCash = currentAi.cash + roundCashNet + bgCashGain
            var updatedFleetBook = (currentAi.fleetBookValue - roundDep).coerceAtLeast(500_000L)
            var updatedFleetSize = currentAi.fleetSize

            val activeSetsForCarrier = state.competitorContracts
                .filter { it.carrierId == carrierId }
                .sumOf { comp ->
                    val r = RouteCatalog.getById(comp.routeId)
                    TenderCostEstimateCalculator.calculateTrainPlan(
                        r,
                        TenderRequirements((r.dailyTrips / 2).coerceAtLeast(1), r.requiredCapacity, requiredTraction = r.traction)
                    ).neededSetsCount
                }
            val committedTotal = profile.initialCommittedSets + activeSetsForCarrier
            if (updatedCash > 6_000_000L && committedTotal >= (updatedFleetSize * 0.85)) {
                updatedCash -= 2_200_000L
                updatedFleetBook += 2_200_000L
                updatedFleetSize += 1
            }

            val newLossStreak = if (roundEconNet < 0L) currentAi.consecutiveLossRounds + 1 else 0
            val repShift = when {
                outcomes.isEmpty() -> 0
                outcomes.all { it.punctualityPercent >= 91 } -> 1
                outcomes.any { it.punctualityPercent < 78 } -> -1
                else -> 0
            }
            liveAiStates[carrierId] = currentAi.copy(
                cash = updatedCash,
                fleetBookValue = updatedFleetBook,
                fleetSize = updatedFleetSize,
                committedBaseSets = committedTotal,
                reputation = (currentAi.reputation + repShift).coerceIn(25, 99),
                totalPassengersCarried = currentAi.totalPassengersCarried + roundPax,
                totalRevenue = currentAi.totalRevenue + roundRev,
                totalCosts = currentAi.totalCosts + roundCost,
                netProfitAllTime = currentAi.netProfitAllTime + roundEconNet,
                lossMakingContracts = currentAi.lossMakingContracts + lossesInRound,
                consecutiveLossRounds = newLossStreak,
                isBankrupt = updatedCash < -250_000L
            )
        }

        // Process due / open tenders
        val newlyAwardedContracts = mutableListOf<ActiveContract>()
        val newlyAwardedCompetitorContracts = mutableListOf<CompetitorContract>()
        val updatedTenders = state.availableTenders.map { tender ->
            if (tender.status == TenderStatus.OPEN && newRound >= tender.roundDeadline) {
                val route = RouteCatalog.getById(tender.routeId)
                val tenderBids = state.submittedBids.filter { it.tenderId == tender.id }
                val aiBids = if (tenderBids.none { !it.isPlayerBid }) {
                    val allDecisions = AiCarrierBiddingEngine.evaluateAllCarriersForTender(
                        tender = tender,
                        route = route,
                        aiStates = liveAiStates,
                        market = roundMarket,
                        activeCompetitorContracts = state.competitorContracts
                    )
                    allDecisions.filterIsInstance<AiBidDecision.Rejected>().forEach { rej ->
                        liveAiStates[rej.carrierId]?.let { ai ->
                            liveAiStates[rej.carrierId] = ai.copy(tendersRejected = ai.tendersRejected + 1)
                        }
                    }
                    val accepted = allDecisions.filterIsInstance<AiBidDecision.Accepted>().map { it.bid }
                    val stableRng = kotlin.random.Random((tender.marketConditions.randomSeed.toLong() * 31L) + tender.roundAnnounced.toLong())
                    if (accepted.size <= 4) accepted else accepted.shuffled(stableRng).take(4)
                } else {
                    tenderBids.filter { !it.isPlayerBid }
                }
                aiBids.forEach { b ->
                    liveAiStates[b.carrierId]?.let { ai ->
                        liveAiStates[b.carrierId] = ai.copy(tendersParticipated = ai.tendersParticipated + 1)
                    }
                }
                val allBids = tenderBids.filter { it.isPlayerBid } + aiBids
                val evalResult = TenderEvaluationEngine.evaluateTenderComprehensively(
                    tender = tender,
                    route = route,
                    allBids = allBids,
                    playerState = state,
                    aiStates = liveAiStates
                )
                val winner = evalResult.winner?.bid
                if (winner != null) {
                    if (winner.isPlayerBid) {
                        val newContract = ActiveContract(
                            routeId = tender.routeId,
                            assignedTrainUnitIds = emptyList(),
                            contractRoundsLeft = tender.requirements.contractRounds,
                            contractRoundsTotal = tender.requirements.contractRounds,
                            contractedSubsidyPerVlKm = (winner.requestedCompensationPerRound.toDouble() / route.roundVlKm).coerceAtLeast(1.0),
                            agreedCompensationPerRound = winner.requestedCompensationPerRound,
                            agreedTicketPrice = winner.ticketPrice,
                            requirements = tender.requirements,
                            marketConditions = tender.marketConditions,
                            contractId = "contract_${tender.id}",
                            tenderId = tender.id,
                            winningCarrierId = "player",
                            proposedVehicleNames = winner.proposedVehicleNames
                        )
                        newlyAwardedContracts.add(newContract)
                        narrativeParts.add("🏆 VÝBĚROVÉ ŘÍZENÍ VYHRÁNO: Zvítězili jste v tendru na linku ${route.code} (${route.name}) s kompenzací ${winner.requestedCompensationPerRound} Kč/kolo!")
                        tender.copy(status = TenderStatus.AWARDED, winningBidId = winner.id)
                    } else {
                        liveAiStates[winner.carrierId]?.let { ai ->
                            liveAiStates[winner.carrierId] = ai.copy(tendersWon = ai.tendersWon + 1)
                        }
                        if (tenderBids.any { it.isPlayerBid }) {
                            narrativeParts.add("ℹ️ Soutěž na linku ${route.code} vyhrál dopravce ${winner.carrierName} s kompenzací ${winner.requestedCompensationPerRound} Kč/kolo.")
                        }
                        val competitorContract = CompetitorContract(
                            id = "comp_contract_${tender.id}",
                            routeId = tender.routeId,
                            carrierId = winner.carrierId,
                            carrierName = winner.carrierName,
                            contractRoundsLeft = tender.requirements.contractRounds,
                            contractRoundsTotal = tender.requirements.contractRounds,
                            agreedCompensationPerRound = winner.requestedCompensationPerRound,
                            roundAwarded = newRound
                        )
                        newlyAwardedCompetitorContracts.add(competitorContract)
                        tender.copy(status = TenderStatus.AWARDED, winningBidId = winner.id)
                    }
                } else {
                    tender.copy(status = TenderStatus.CANCELLED)
                }
            } else {
                tender
            }
        }

        // Competitor contracts decrement
        val updatedCompetitorContracts = mutableListOf<CompetitorContract>()
        state.competitorContracts.forEach { comp ->
            val left = comp.contractRoundsLeft - 1
            if (left > 0) {
                updatedCompetitorContracts.add(comp.copy(contractRoundsLeft = left))
            } else {
                val r = RouteCatalog.getById(comp.routeId)
                narrativeParts.add("📜 Smlouva konkurenčního dopravce ${comp.carrierName} na linku ${r.code} skončila. Trať je opět volná pro soutěž.")
            }
        }
        val finalCompetitorContracts = updatedCompetitorContracts + newlyAwardedCompetitorContracts

        // Replenish available tenders up to 6
        val allActiveRouteIds = (updatedContractsWithResults.map { it.routeId } + newlyAwardedContracts.map { it.routeId } + finalCompetitorContracts.map { it.routeId }).toSet()
        val replenishedTenders = TenderEvaluationEngine.replenishAvailableTenders(
            currentTenders = updatedTenders,
            activeContractRouteIds = allActiveRouteIds,
            allRoutes = RouteCatalog.allRoutes,
            currentRound = newRound,
            targetCount = 6
        )

        val updatedContracts = updatedContractsWithResults + newlyAwardedContracts

        // Loans decrement and amortization
        val updatedLoans = state.activeLoans.mapNotNull { l ->
            val left = l.roundsRemaining - 1
            if (left > 0) {
                val nominalAmort = l.principal / l.initialRounds.coerceAtLeast(1)
                val actualAmort = nominalAmort.coerceAtMost(l.remainingPrincipal)
                val newPrincipal = (l.remainingPrincipal - actualAmort).coerceAtLeast(0L)
                l.copy(
                    roundsRemaining = left,
                    remainingPrincipal = newPrincipal
                )
            } else {
                null // Poslední kolo dokončeno: zbývající jistina je plně umořena, úvěr zaniká
            }
        }

        // Services decrement
        val updatedServices = state.activeServices.mapNotNull { s ->
            if (s.isPermanent) s
            else {
                val left = s.roundsRemaining - 1
                if (left > 0) s.copy(roundsRemaining = left) else null
            }
        }

        if (groundedRoutesCount > 0) {
            narrativeParts.add("⚠️ ZÁKAZ VÝJEZDU: $groundedRoutesCount linka/linky nevyjely z důvodu absence strojvedoucího! Objednatel udělil sankce.")
        }
        if (breakdownsCount > 0) {
            narrativeParts.add("🔧 TECHNICKÉ ZÁVADY: $breakdownsCount technická/ých porucha/poruch na starších soupravách způsobilo zpoždění spojů.")
        }
        if (emergencyFuelCashCost > 0) {
            narrativeParts.add("⛽ NOUZOVÝ NÁKUP: Vyčerpali jste zásoby paliva! Dokoupeno na spotovém trhu se sankční přirážkou za ${emergencyFuelCashCost} Kč.")
        }

        val baseNarrative = if (netProfit >= 0) {
            "Kolo ${state.currentRound} skončilo se ziskem ${netProfit} Kč! Přepraveno ${totalPassengers} cestujících s dochvilností ${punctuality} %."
        } else {
            "Kolo ${state.currentRound} vykázalo ztrátu ${-netProfit} Kč. Zkontrolujte personální obsazení, stav souprav a pokuty."
        }
        narrativeParts.add(0, baseNarrative)
        val narrative = narrativeParts.joinToString("\n")

        val summary = RoundSummary(
            roundNumber = state.currentRound,
            ticketRevenue = totalTicketRev,
            subsidyRevenue = totalSubsidyRev,
            fuelCost = emergencyFuelCashCost,
            szTrackCost = totalTrackCost,
            maintenanceCost = totalMaintCost,
            personnelCost = totalPersonnelCost,
            loanRepayments = loanRepayments,
            penalties = totalPenalties,
            qualityBonuses = totalBonuses,
            netProfit = netProfit,
            passengersCarried = totalPassengers,
            punctualityPercent = punctuality,
            summaryNarrative = narrative,
            dieselConsumedLiters = dieselConsumedTotal,
            electricityConsumedMWh = electricityConsumedTotal,
            groundedRoutesCount = groundedRoutesCount,
            breakdownsCount = breakdownsCount,
            groundedReasons = groundedNarratives
        )

        val updatedPassengersAllTime = state.totalPassengersAllTime + totalPassengers
        val newSatisfaction = (state.passengerSatisfaction - satisfactionPenalty + if (punctuality >= 92 && groundedRoutesCount == 0) 1 else 0).coerceIn(10, 100)
        val newReputation = (state.reputation - (groundedRoutesCount * 4)).coerceIn(10, 100)

        var isOver = false
        var overTitle: String? = null
        var overMsg: String? = null

        if (newMoney < -250_000L) {
            isOver = true
            overTitle = "Bankrot společnosti"
            overMsg = "Vaše společnost se ocitla v insolvenci s dluhem ${-newMoney} Kč. Věřitelé a Správa železnic zastavili přístup na trať."
        } else if (!state.isEndlessMode && newRound > state.maxRounds) {
            isOver = true
            overTitle = "Kampaň úspěšně dokončena!"
            overMsg = "Dokončili jste všech ${state.maxRounds} kol manažerské kampaně! Vaše celkové jmění činí ${newMoney} Kč. Můžete buď kampaň uzavřít se zápisem do Síně slávy, nebo pokračovat dál v nekonečném režimu (Endless Mode)!"
        }

        val openTenderIds = replenishedTenders.filter { it.status == TenderStatus.OPEN }.map { it.id }.toSet()
        val prunedSubmittedBids = state.submittedBids.filter { openTenderIds.contains(it.tenderId) }

        val progressedDrivers = dispatchedDrivers.map { d ->
            if (operatedDriverIds.contains(d.id)) d.copy(experienceRounds = d.experienceRounds + 1) else d
        }
        val progressedConductors = dispatchedConductors.map { c ->
            if (operatedConductorIds.contains(c.id)) c.copy(experienceRounds = c.experienceRounds + 1) else c
        }

        val updatedState = syncAutoCrews(
            state.copy(
                currentRound = newRound,
                money = newMoney,
                reputation = newReputation,
                passengerSatisfaction = newSatisfaction,
                dieselLiters = currentDiesel,
                electricityMWh = currentElec,
                ownedTrains = updatedTrains,
                drivers = progressedDrivers,
                conductors = progressedConductors,
                activeContracts = updatedContracts,
                competitorContracts = finalCompetitorContracts,
                aiCarrierStates = liveAiStates,
                submittedBids = prunedSubmittedBids,
                activeLoans = updatedLoans,
                activeServices = updatedServices,
                availableTenders = replenishedTenders,
                roundResultsHistory = (state.roundResultsHistory + roundResults).takeLast(200),
                usedMarketListings = TrainCatalog.generateUsedMarketListings(newRound),
                lastRoundSummary = summary,
                isGameOver = isOver,
                gameOverTitle = overTitle,
                gameOverMessage = overMsg,
                totalPassengersAllTime = updatedPassengersAllTime,
                lastSavedTimestamp = System.currentTimeMillis()
            )
        )
        val checkedState = checkAchievements(updatedState)
        _gameState.value = checkedState

        if (isOver && newMoney >= 0) {
            saveCurrentMilestoneToHallOfFame(checkedState)
        }

        if (isOver) {
            _currentScreen.value = AppScreen.GAME_OVER
        } else {
            _currentScreen.value = AppScreen.SUMMARY
        }
        persist()
    }

    fun resetGame() {
        repository.clearSavedGame()
        _gameState.value = GameState(
            hasChosenInitialName = false,
            usedMarketListings = TrainCatalog.generateUsedMarketListings(1),
            aiCarrierStates = AiCarrierProfileCatalog.createInitialAiStates()
        )
        _hallOfFame.value = repository.getHallOfFameRecords()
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
