package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
import com.example.dopravce.ui.components.EventDialog
import com.example.dopravce.ui.components.FinancialTopBar
import com.example.dopravce.ui.components.PrivacyPolicyDialog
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

    var initialNameInput by remember { mutableStateOf(state.companyName) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    // Initial company name selection dialog
    if (!state.hasChosenInitialName && state.currentRound == 0) {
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
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = initialNameInput,
                        onValueChange = { initialNameInput = it },
                        label = { Text("Obchodní firma dopravce") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("initial_company_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Nebo vyberte z inspirací:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))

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
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = initialNameInput.ifBlank { "RegioBohemia s.r.o." }
                        viewModel.setCompanyName(finalName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalAmber)
                ) {
                    Text("Založit a vstoupit na úřad", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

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
                    onTitleClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    onManualSave = { viewModel.saveGameManual() },
                    onOpenPrivacyPolicy = { showPrivacyDialog = true }
                )
            }
        },
        bottomBar = {
            if (currentScreen != AppScreen.GAME_OVER) {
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
                            windowInsets = WindowInsets.navigationBars,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .testTag("main_bottom_nav")
                        ) {
                            val navItems = listOf(
                                Triple(AppScreen.DASHBOARD, Icons.Default.Dashboard, "Dispečink"),
                                Triple(AppScreen.DEPOT, Icons.Default.DirectionsTransit, "Depo"),
                                Triple(AppScreen.PERSONNEL, Icons.Default.Group, "Čety"),
                                Triple(AppScreen.ROUTES, Icons.Default.AltRoute, "Linky"),
                                Triple(AppScreen.FINANCE, Icons.Default.LocalGasStation, "Finance"),
                                Triple(AppScreen.STORY_OFFICE, Icons.Default.AccountBalance, "Úřad")
                            )

                            navItems.forEach { (screen, icon, label) ->
                                NavigationBarItem(
                                    selected = currentScreen == screen,
                                    onClick = { viewModel.navigateTo(screen) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                                    alwaysShowLabel = false,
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
                        },
                        onOpenPrivacyPolicy = { showPrivacyDialog = true }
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
                        onRepairTrain = { viewModel.repairTrain(it) },
                        onAttachCar = { leadId, carId -> viewModel.attachCarToTrain(leadId, carId) },
                        onDetachCar = { leadId, carId -> viewModel.detachCarFromTrain(leadId, carId) },
                        onRetrofitEtcs = { viewModel.retrofitTrainEtcs(it) },
                        onRetrofitWifi = { viewModel.retrofitTrainWifi(it) }
                    )
                }

                AppScreen.PERSONNEL -> {
                    PersonnelScreen(
                        state = state,
                        onHireDriver = { viewModel.hireDriver(it) },
                        onFireDriver = { viewModel.fireDriver(it) },
                        onHireConductor = { name, role -> viewModel.hireConductor(name, role) },
                        onFireConductor = { viewModel.fireConductor(it) }
                    )
                }

                AppScreen.ROUTES -> {
                    RoutesScreen(
                        state = state,
                        onToggleTrainAssignment = { routeId, trainId -> viewModel.toggleTrainAssignment(routeId, trainId) },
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

            // In-App Privacy Policy Dialog
            if (showPrivacyDialog) {
                PrivacyPolicyDialog(
                    onDismiss = { showPrivacyDialog = false }
                )
            }
        }
    }
}
