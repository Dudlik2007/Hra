package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dopravce.model.FuelRequirement
import com.example.dopravce.ui.components.EventDialog
import com.example.dopravce.ui.components.FinancialTopBar
import com.example.dopravce.ui.components.FuelShortageDialog
import com.example.dopravce.ui.components.PrivacyPolicyDialog
import com.example.dopravce.ui.components.TutorialDialog
import com.example.dopravce.ui.components.UpdateAvailableDialog
import com.example.dopravce.ui.components.UpdateProgressAndRestartBanner
import com.example.dopravce.ui.screens.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.dopravce.updates.AppUpdateManagerHelper
import com.example.dopravce.updates.AppUpdateUiState
import com.example.dopravce.viewmodel.AppScreen
import com.example.dopravce.viewmodel.GameViewModel
import com.example.ui.theme.*

private data class AppNavItem(
    val screen: AppScreen,
    val icon: ImageVector,
    val label: String,
    val color: Color
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()
    private lateinit var appUpdateHelper: AppUpdateManagerHelper

    private val updateFlowLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) {
            // Hráč aktualizaci zrušil nebo odložil – nevynucujeme pád, může pokračovat ve hře
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appUpdateHelper = AppUpdateManagerHelper(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val updateState by appUpdateHelper.uiState.collectAsStateWithLifecycle()
            DopravceTheme {
                MainAppContent(
                    viewModel = viewModel,
                    updateState = updateState,
                    onCheckForUpdates = { appUpdateHelper.checkForUpdates(forcePrompt = true) },
                    onStartUpdate = { appUpdateHelper.startUpdate(this, updateFlowLauncher) },
                    onCompleteDownloadedUpdate = { appUpdateHelper.completeDownloadedUpdate() },
                    onDismissUpdatePrompt = { appUpdateHelper.dismissPrompt() },
                    onDismissUpgradeBanner = { appUpdateHelper.acknowledgeUpgradeBanner() }
                )
            }
        }
        appUpdateHelper.checkForUpdates(forcePrompt = false)
        com.example.dopravce.games.PlayGamesManager.initialize(applicationContext)
        com.example.dopravce.games.PlayGamesManager.checkAuthentication(
            this,
            viewModel.gameState.value.unlockedAchievementIds
        )
    }

    override fun onResume() {
        super.onResume()
        if (::appUpdateHelper.isInitialized) {
            appUpdateHelper.onResume(this, updateFlowLauncher)
        }
    }

    override fun onDestroy() {
        if (::appUpdateHelper.isInitialized) {
            appUpdateHelper.dispose()
        }
        super.onDestroy()
    }
}

@Composable
fun MainAppContent(
    viewModel: GameViewModel,
    updateState: AppUpdateUiState = AppUpdateUiState(),
    onCheckForUpdates: () -> Unit = {},
    onStartUpdate: () -> Unit = {},
    onCompleteDownloadedUpdate: () -> Unit = {},
    onDismissUpdatePrompt: () -> Unit = {},
    onDismissUpgradeBanner: () -> Unit = {}
) {
    val state by viewModel.gameState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val showMainMenuOnStart by viewModel.showMainMenuOnStart.collectAsStateWithLifecycle()
    val selectedTenderForBid by viewModel.selectedTenderForBid.collectAsStateWithLifecycle()
    val pendingArenaTender by viewModel.pendingArenaTender.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var navigatedFromMainMenu by remember { mutableStateOf(false) }
    var initialNameInput by remember { mutableStateOf(state.companyName) }
    var selectedRounds by remember { mutableStateOf(36) }
    var isEndlessChosen by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTutorialDialog by remember { mutableStateOf(false) }
    var showFuelShortageDialog by remember { mutableStateOf(false) }
    var pendingFuelRequirement by remember { mutableStateOf<FuelRequirement?>(null) }

    // Auto-launch tutorial on first run after company creation
    LaunchedEffect(state.hasChosenInitialName, state.hasSeenTutorial) {
        if (state.hasChosenInitialName && !state.hasSeenTutorial) {
            showTutorialDialog = true
        }
    }

    // Automatická synchronizace nově odemčených trofejí do Google Play Her
    val localContext = androidx.compose.ui.platform.LocalContext.current
    val activity = remember(localContext) { localContext.findActivity() }
    val isPlayGamesSignedIn by com.example.dopravce.games.PlayGamesManager.isSignedIn.collectAsStateWithLifecycle()
    var syncedAchievementSnapshot by remember { mutableStateOf(state.unlockedAchievementIds) }
    LaunchedEffect(state.unlockedAchievementIds, isPlayGamesSignedIn) {
        if (!isPlayGamesSignedIn) return@LaunchedEffect
        val newlyUnlockedIds = state.unlockedAchievementIds - syncedAchievementSnapshot
        if (newlyUnlockedIds.isNotEmpty()) {
            com.example.dopravce.games.PlayGamesManager.syncUnlockedAchievements(activity, newlyUnlockedIds)
        }
        syncedAchievementSnapshot = state.unlockedAchievementIds
    }

    // Initial company name selection dialog (only shown on Drážní úřad when founding a company)
    if (currentScreen == AppScreen.STORY_OFFICE && !state.hasChosenInitialName && state.currentRound == 0) {
        AlertDialog(
            onDismissRequest = { /* Force confirmation */ },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DirectionsTransit, contentDescription = null, tint = SignalAmber)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Založení nového dopravce", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Vítejte u Drážního úřadu! Zadejte název své nové železniční společnosti:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = initialNameInput,
                        onValueChange = { initialNameInput = it },
                        label = { Text("Obchodní firma dopravce") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("initial_company_name_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Nebo vyberte z inspirací:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))

                    val suggestions = listOf("RegioBohemia", "Česká drážní s.r.o.", "Moravská železnice", "Posázavská dráha")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.take(2).forEach { name ->
                            AssistChip(
                                onClick = { initialNameInput = name },
                                label = { Text(name, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.drop(2).forEach { name ->
                            AssistChip(
                                onClick = { initialNameInput = name },
                                label = { Text(name, fontSize = 11.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Délka herní kampaně (1 kolo ≈ 1 měsíc):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !isEndlessChosen && selectedRounds == 36,
                            onClick = { isEndlessChosen = false; selectedRounds = 36 },
                            label = {
                                Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text("Standard (36 kol)", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("cca 3 roky", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !isEndlessChosen && selectedRounds == 12,
                            onClick = { isEndlessChosen = false; selectedRounds = 12 },
                            label = {
                                Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text("Rychlá (12 kol)", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("cca 1 rok", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    FilterChip(
                        selected = isEndlessChosen,
                        onClick = { isEndlessChosen = true },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AllInclusive, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Nekonečný režim (Endless Mode – neomezeno)", fontSize = 10.5.sp)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = initialNameInput.ifBlank { "RegioBohemia s.r.o." }
                        viewModel.setInitialGameSetup(finalName, selectedRounds, isEndlessChosen)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalAmber)
                ) {
                    Text("Založit a vstoupit na úřad", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Handle back button to return to Routes/Dashboard or Main Menu if inside a subscreen
    if (currentScreen != AppScreen.DASHBOARD && currentScreen != AppScreen.GAME_OVER && currentScreen != AppScreen.MAIN_MENU) {
        BackHandler {
            if (currentScreen == AppScreen.TENDER_BID) {
                viewModel.closeTenderBidPage()
                return@BackHandler
            }
            if (currentScreen == AppScreen.ACHIEVEMENTS || currentScreen == AppScreen.LEADERBOARD) {
                if (navigatedFromMainMenu || !viewModel.hasSavedGame()) {
                    navigatedFromMainMenu = false
                    viewModel.navigateTo(AppScreen.MAIN_MENU)
                } else if (state.currentRound == 0) {
                    viewModel.navigateTo(AppScreen.STORY_OFFICE)
                } else {
                    viewModel.navigateTo(AppScreen.DASHBOARD)
                }
                return@BackHandler
            }
            if (state.currentRound == 0) {
                // V Kole 0 nelze opustit licenční rozhovor na Drážním úřadě do jiné herní obrazovky
                return@BackHandler
            }
            if (navigatedFromMainMenu) {
                navigatedFromMainMenu = false
                viewModel.navigateTo(AppScreen.MAIN_MENU)
            } else {
                viewModel.navigateTo(AppScreen.DASHBOARD)
            }
        }
    }

    // Snackbar notifications
    LaunchedEffect(userMessage) {
        val msg = userMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg,
            duration = SnackbarDuration.Short
        )
        viewModel.clearUserMessage()
    }

    val isFullScreenModalRoute = currentScreen == AppScreen.GAME_OVER ||
        currentScreen == AppScreen.MAIN_MENU ||
        currentScreen == AppScreen.TENDER_BID ||
        ((currentScreen == AppScreen.ACHIEVEMENTS || currentScreen == AppScreen.LEADERBOARD) &&
            (navigatedFromMainMenu || !viewModel.hasSavedGame()))

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (!isFullScreenModalRoute) {
                    FinancialTopBar(
                        state = state,
                        onTitleClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        onManualSave = { viewModel.saveGameManual() },
                        onOpenPrivacyPolicy = { showPrivacyDialog = true },
                        onOpenLeaderboard = { viewModel.navigateTo(AppScreen.LEADERBOARD) },
                        onOpenTutorial = { showTutorialDialog = true },
                        onOpenOffice = { viewModel.navigateTo(AppScreen.STORY_OFFICE) },
                        onOpenAchievements = { viewModel.navigateTo(AppScreen.ACHIEVEMENTS) },
                        onOpenMainMenu = { viewModel.openMainMenu() }
                    )
                }
            },
            bottomBar = {
                if (!isTablet && !isFullScreenModalRoute && state.currentRound > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp,
                                windowInsets = NavigationBarDefaults.windowInsets,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 640.dp)
                                    .testTag("main_bottom_nav")
                            ) {
                                val navItems = listOf(
                                    AppNavItem(AppScreen.DASHBOARD, Icons.Default.Dashboard, "Dispečink", ModuleDispatchColor),
                                    AppNavItem(AppScreen.DEPOT, Icons.Default.DirectionsTransit, "Vozový park", ModuleDepotColor),
                                    AppNavItem(AppScreen.ROUTES, Icons.Default.AltRoute, "Linky", ModuleRoutesColor),
                                    AppNavItem(AppScreen.PERSONNEL, Icons.Default.Group, "Čety", ModulePersonnelColor),
                                    AppNavItem(AppScreen.FINANCE, Icons.Default.LocalGasStation, "Finance", ModuleFinanceColor)
                                )

                                navItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentScreen == item.screen,
                                        onClick = { viewModel.navigateTo(item.screen) },
                                        icon = {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.label,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                fontSize = 11.sp,
                                                fontWeight = if (currentScreen == item.screen) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        },
                                        alwaysShowLabel = true,
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = item.color,
                                            selectedTextColor = item.color,
                                            indicatorColor = item.color.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.testTag("nav_item_${item.screen.name}")
                                    )
                                }
                            }
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (isTablet && !isFullScreenModalRoute && state.currentRound > 0) {
                    // Tablet NavigationRail
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("tablet_navigation_rail")
                    ) {
                        val railItems = listOf(
                            AppNavItem(AppScreen.DASHBOARD, Icons.Default.Dashboard, "Dispečink", ModuleDispatchColor),
                            AppNavItem(AppScreen.DEPOT, Icons.Default.DirectionsTransit, "Vozový park", ModuleDepotColor),
                            AppNavItem(AppScreen.ROUTES, Icons.Default.AltRoute, "Linky", ModuleRoutesColor),
                            AppNavItem(AppScreen.PERSONNEL, Icons.Default.Group, "Čety", ModulePersonnelColor),
                            AppNavItem(AppScreen.FINANCE, Icons.Default.LocalGasStation, "Finance", ModuleFinanceColor),
                            AppNavItem(AppScreen.STORY_OFFICE, Icons.Default.AccountBalance, "Úřad", ModuleOfficeColor)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        railItems.forEach { item ->
                            NavigationRailItem(
                                selected = currentScreen == item.screen,
                                onClick = { viewModel.navigateTo(item.screen) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, fontSize = 11.sp) },
                                alwaysShowLabel = true,
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = item.color,
                                    selectedTextColor = item.color,
                                    indicatorColor = item.color.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("rail_item_${item.screen.name}")
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(260)) { width -> width / 8 })
                                .togetherWith(fadeOut(animationSpec = tween(180)))
                        },
                        label = "screen_nav_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { screen ->
                        when (screen) {
                            AppScreen.MAIN_MENU -> {
                            MainMenuScreen(
                                state = state,
                                hasSavedGame = viewModel.hasSavedGame(),
                                hasBackupSave = viewModel.hasBackupSave(),
                                primarySaveSummary = viewModel.getPrimarySaveSummary(),
                                backupSaveSummary = viewModel.getBackupSaveSummary(),
                                showMainMenuOnStart = showMainMenuOnStart,
                                onContinueGame = { viewModel.continueGame() },
                                onStartNewGame = { name, rounds, endless ->
                                    viewModel.startNewGame(name, rounds, endless)
                                },
                                onRestoreBackup = { viewModel.restoreBackupSafely() },
                                onToggleShowMenuOnStart = { viewModel.setShowMainMenuOnStart(it) },
                                onOpenAchievements = {
                                    navigatedFromMainMenu = true
                                    viewModel.navigateTo(AppScreen.ACHIEVEMENTS)
                                },
                                onOpenLeaderboard = {
                                    navigatedFromMainMenu = true
                                    viewModel.navigateTo(AppScreen.LEADERBOARD)
                                },
                                onOpenPrivacyPolicy = { showPrivacyDialog = true },
                                updateState = updateState,
                                onCheckForUpdates = onCheckForUpdates,
                                onTriggerUpdate = onStartUpdate,
                                onCompleteDownloadedUpdate = onCompleteDownloadedUpdate,
                                onDismissUpgradeBanner = onDismissUpgradeBanner
                            )
                        }

                        AppScreen.DASHBOARD -> {
                            DashboardScreen(
                                state = state,
                                onNavigate = { viewModel.navigateTo(it) },
                                onRunRound = {
                                    val fuelReq = viewModel.calculateFuelRequirement()
                                    if (!fuelReq.isSufficient) {
                                        pendingFuelRequirement = fuelReq
                                        showFuelShortageDialog = true
                                    } else {
                                        val eventTriggered = viewModel.checkAndTriggerEvent()
                                        if (!eventTriggered) {
                                            viewModel.executeRound()
                                        }
                                    }
                                },
                                onOpenPrivacyPolicy = { showPrivacyDialog = true },
                                onFinishEndlessMode = { viewModel.finishEndlessModeManually() },
                                onOpenTutorial = { showTutorialDialog = true }
                            )
                        }

                        AppScreen.STORY_OFFICE -> {
                            DrazniUradScreen(
                                state = state,
                                onOptionSelected = { viewModel.advanceStory(it) },
                                onCompanyNameChange = { viewModel.setCompanyName(it) }
                            )
                        }

                        AppScreen.DEPOT -> {
                            DepotScreen(
                                state = state,
                                onBuyTrain = { viewModel.buyTrain(it) },
                                onBuyUsedTrain = { viewModel.buyUsedTrain(it) },
                                onRefreshMarket = { viewModel.refreshUsedMarket() },
                                onSellTrain = { viewModel.sellTrain(it) },
                                onRepairTrain = { viewModel.repairTrain(it) },
                                onAttachCar = { leadId, carId -> viewModel.attachCarToTrain(leadId, carId) },
                                onDetachCar = { leadId, carId -> viewModel.detachCarFromTrain(leadId, carId) },
                                onDisassembleComposition = { viewModel.disassembleComposition(it) },
                                onToggleTrainAssignment = { routeId, trainId -> viewModel.toggleTrainAssignment(routeId, trainId) },
                                onRetrofitEtcs = { viewModel.retrofitTrainEtcs(it) },
                                onRetrofitWifi = { viewModel.retrofitTrainWifi(it) },
                                onRenameTrain = { unit, newName -> viewModel.renameTrain(unit.id, newName) }
                            )
                        }

                        AppScreen.PERSONNEL -> {
                            PersonnelScreen(
                                state = state,
                                onHireDriver = { viewModel.hireDriver(it) },
                                onFireDriver = { viewModel.fireDriver(it) },
                                onUpskillDriverTraction = { driverId, traction ->
                                    viewModel.upskillDriverTraction(driverId, traction)
                                },
                                onUpskillDriverEtcs = { driverId ->
                                    viewModel.upskillDriverEtcs(driverId)
                                },
                                onHireConductors = { names, role -> viewModel.hireConductors(names, role) },
                                onFireConductor = { viewModel.fireConductor(it) }
                            )
                        }

                        AppScreen.ROUTES -> {
                            RoutesScreen(
                                state = state,
                                onToggleTrainAssignment = { routeId, trainId -> viewModel.toggleTrainAssignment(routeId, trainId) },
                                onBidForRoute = { viewModel.tenderForRoute(it) },
                                onOpenTenderPage = { viewModel.openTenderBidPage(it) },
                                pendingArenaTender = pendingArenaTender,
                                onClearPendingArenaTender = { viewModel.clearPendingArenaTender() },
                                onCancelContract = { viewModel.cancelContract(it) },
                                onResolveTender = { tender, winningBid -> viewModel.resolveTenderEvaluation(tender, winningBid) },
                                onLaunchCommercialRoute = { path, customName, dailyPairs, ticketPrice ->
                                    viewModel.launchCommercialRoute(path, customName, dailyPairs, ticketPrice)
                                },
                                onUpdateCommercialRoute = { routeId, dailyPairs, ticketPrice ->
                                    viewModel.updateCommercialRoute(routeId, dailyPairs, ticketPrice)
                                }
                            )
                        }

                        AppScreen.TENDER_BID -> {
                            val activeTender = selectedTenderForBid
                            if (activeTender != null) {
                                val tenderRoute = com.example.dopravce.model.RouteCatalog.getById(activeTender.routeId)
                                TenderBidScreen(
                                    tender = activeTender,
                                    route = tenderRoute,
                                    state = state,
                                    onBack = { viewModel.closeTenderBidPage() },
                                    onSubmit = { tenderId, comp, price, specIds, names, compPerVlKm, consists ->
                                        viewModel.submitTenderBid(tenderId, comp, price, specIds, names, compPerVlKm, consists)
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) {
                                    viewModel.closeTenderBidPage()
                                }
                            }
                        }

                        AppScreen.FINANCE -> {
                            FinanceScreen(
                                state = state,
                                onBuyDiesel = { viewModel.buyDiesel(it) },
                                onBuyElectricity = { viewModel.buyElectricity(it) },
                                onBuyCoffee = { viewModel.buyCoffeeBags(it) },
                                onActivateService = { service, perm -> viewModel.activateService(service, perm) },
                                onTakeLoan = { principal, repayment, rounds, name -> viewModel.takeBankLoan(principal, repayment, rounds, name) },
                                onRepayLoan = { viewModel.repayLoanEarly(it) },
                                onRefuelMissing = { viewModel.quickRefuelMissingFuel() }
                            )
                        }

                        AppScreen.LEADERBOARD -> {
                            val hallOfFame by viewModel.hallOfFame.collectAsStateWithLifecycle()
                            LeaderboardScreen(
                                state = state,
                                leaderboardEntries = viewModel.getLeaderboard(),
                                hallOfFameRecords = hallOfFame,
                                onBack = {
                                    if (navigatedFromMainMenu || !viewModel.hasSavedGame()) {
                                        navigatedFromMainMenu = false
                                        viewModel.navigateTo(AppScreen.MAIN_MENU)
                                    } else if (state.currentRound == 0) {
                                        viewModel.navigateTo(AppScreen.STORY_OFFICE)
                                    } else {
                                        viewModel.navigateTo(AppScreen.DASHBOARD)
                                    }
                                },
                                onFinishEndlessMode = { viewModel.finishEndlessModeManually() }
                            )
                        }

                        AppScreen.ACHIEVEMENTS -> {
                            AchievementsScreen(
                                state = state,
                                onBack = {
                                    if (navigatedFromMainMenu || !viewModel.hasSavedGame()) {
                                        navigatedFromMainMenu = false
                                        viewModel.navigateTo(AppScreen.MAIN_MENU)
                                    } else if (state.currentRound == 0) {
                                        viewModel.navigateTo(AppScreen.STORY_OFFICE)
                                    } else {
                                        viewModel.navigateTo(AppScreen.DASHBOARD)
                                    }
                                }
                            )
                        }

                        AppScreen.SUMMARY -> {
                            SummaryScreen(
                                state = state,
                                onContinue = { viewModel.navigateTo(AppScreen.DASHBOARD) }
                            )
                        }

                        AppScreen.GAME_OVER -> {
                            GameOverScreen(
                                state = state,
                                onRestartGame = { viewModel.resetGame() },
                                onContinueEndless = { viewModel.continueInEndlessMode() },
                                onViewLeaderboard = { viewModel.navigateTo(AppScreen.LEADERBOARD) },
                                onReturnToMainMenu = { viewModel.openMainMenu() }
                            )
                        }
                    }
                }

                    // Active Event Modal Dialog
                    state.currentActiveEvent?.let { activeEvent ->
                        EventDialog(
                            event = activeEvent,
                            customRoutes = state.customCommercialRoutes,
                            onOptionSelected = { optionIndex, minigameSucceeded ->
                                viewModel.resolveEvent(optionIndex, minigameSucceeded)
                                viewModel.executeRound()
                            }
                        )
                    }

                    // In-App Privacy Policy Dialog
                    if (showPrivacyDialog) {
                        PrivacyPolicyDialog(
                            onDismiss = { showPrivacyDialog = false }
                        )
                    }

                    // Interactive Onboarding & Guide Tutorial Dialog
                    if (showTutorialDialog) {
                        TutorialDialog(
                            onDismiss = {
                                showTutorialDialog = false
                                viewModel.markTutorialSeen()
                            }
                        )
                    }

                    // Fuel & Electricity Shortage Dialog
                    if (showFuelShortageDialog && pendingFuelRequirement != null) {
                        FuelShortageDialog(
                            fuelRequirement = pendingFuelRequirement!!,
                            userMoney = state.money,
                            onQuickRefuel = {
                                val req = pendingFuelRequirement!!
                                if (viewModel.quickRefuelMissingFuel(req)) {
                                    showFuelShortageDialog = false
                                    pendingFuelRequirement = null
                                    val eventTriggered = viewModel.checkAndTriggerEvent()
                                    if (!eventTriggered) {
                                        viewModel.executeRound()
                                    }
                                }
                            },
                            onOpenFinance = {
                                showFuelShortageDialog = false
                                pendingFuelRequirement = null
                                viewModel.navigateTo(AppScreen.FINANCE)
                            },
                            onProceedWithShortage = {
                                showFuelShortageDialog = false
                                pendingFuelRequirement = null
                                val eventTriggered = viewModel.checkAndTriggerEvent()
                                if (!eventTriggered) {
                                    viewModel.executeRound(allowFuelShortage = true)
                                }
                            },
                            onDismiss = {
                                showFuelShortageDialog = false
                                pendingFuelRequirement = null
                            }
                        )
                    }
                    // Download / Ready-to-restart update banner
                    UpdateProgressAndRestartBanner(
                        updateState = updateState,
                        onCompleteUpdate = onCompleteDownloadedUpdate,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )

                    // Prompt dialog when a newer app version is available on Google Play
                    if (updateState.shouldShowPromptDialog && updateState.isUpdateAvailable) {
                        UpdateAvailableDialog(
                            updateState = updateState,
                            onUpdateNow = onStartUpdate,
                            onDismiss = onDismissUpdatePrompt
                        )
                    }
                }
            }
        }
    }
}
