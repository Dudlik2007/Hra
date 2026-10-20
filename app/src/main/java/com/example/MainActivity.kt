package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dopravce.ui.components.EventDialog
import com.example.dopravce.ui.components.FinancialTopBar
import com.example.dopravce.ui.screens.*
import com.example.dopravce.viewmodel.AppScreen
import com.example.dopravce.viewmodel.GameViewModel
import com.example.ui.theme.DopravceTheme
import com.example.ui.theme.SignalAmber
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DopravceTheme {
                MainAppContent(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainAppContent(viewModel: GameViewModel) {
    val state by viewModel.gameState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Handle back button to return to Dashboard if inside a subscreen
    if (currentScreen != AppScreen.DASHBOARD && currentScreen != AppScreen.GAME_OVER) {
        BackHandler {
            viewModel.navigateTo(AppScreen.DASHBOARD)
        }
    }

    // Snackbar notifications
    LaunchedEffect(userMessage) {
        userMessage?.let {
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = it,
                    duration = SnackbarDuration.Short
                )
                viewModel.clearUserMessage()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (currentScreen != AppScreen.GAME_OVER) {
                FinancialTopBar(
                    state = state,
                    onTitleClick = { viewModel.navigateTo(AppScreen.DASHBOARD) }
                )
            }
        },
        bottomBar = {
            if (currentScreen != AppScreen.GAME_OVER) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.testTag("main_bottom_nav")
                ) {
                    val navItems = listOf(
                        Triple(AppScreen.DASHBOARD, Icons.Default.Dashboard, "Dispečink"),
                        Triple(AppScreen.DEPOT, Icons.Default.DirectionsTransit, "Depo"),
                        Triple(AppScreen.ROUTES, Icons.Default.AltRoute, "Linky"),
                        Triple(AppScreen.FINANCE, Icons.Default.LocalGasStation, "Finance"),
                        Triple(AppScreen.STORY_OFFICE, Icons.Default.AccountBalance, "Drážní úřad")
                    )

                    navItems.forEach { (screen, icon, label) ->
                        NavigationBarItem(
                            selected = currentScreen == screen,
                            onClick = { viewModel.navigateTo(screen) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SignalAmber,
                                selectedTextColor = SignalAmber,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_item_${screen.name}")
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                AppScreen.DASHBOARD -> {
                    DashboardScreen(
                        state = state,
                        onNavigate = { viewModel.navigateTo(it) },
                        onRunRound = {
                            val eventTriggered = viewModel.checkAndTriggerEvent()
                            if (!eventTriggered) {
                                viewModel.executeRound()
                            }
                        }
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
                        onSellTrain = { viewModel.sellTrain(it) },
                        onRepairTrain = { viewModel.repairTrain(it) }
                    )
                }

                AppScreen.ROUTES -> {
                    RoutesScreen(
                        state = state,
                        onAssignTrain = { routeId, trainId -> viewModel.assignTrainToRoute(routeId, trainId) },
                        onBidForRoute = { viewModel.tenderForRoute(it) }
                    )
                }

                AppScreen.FINANCE -> {
                    FinanceScreen(
                        state = state,
                        onBuyDiesel = { viewModel.buyDiesel(it) },
                        onBuyElectricity = { viewModel.buyElectricity(it) },
                        onBuyCoffee = { viewModel.buyCoffeeBags(it) },
                        onActivateService = { service, perm -> viewModel.activateService(service, perm) },
                        onTakeLoan = { principal, repayment, rounds, name -> viewModel.takeBankLoan(principal, repayment, rounds, name) },
                        onRepayLoan = { viewModel.repayLoanEarly(it) }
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
                        onRestartGame = { viewModel.resetGame() }
                    )
                }
            }

            // Active Event Modal Dialog
            state.currentActiveEvent?.let { activeEvent ->
                EventDialog(
                    event = activeEvent,
                    onOptionSelected = { optionIndex ->
                        viewModel.resolveEvent(optionIndex)
                        viewModel.executeRound()
                    }
                )
            }
        }
    }
}
