package com.example.dopravce.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.dopravce.model.*
import com.example.dopravce.ui.components.DriverLicenseDialog
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonnelScreen(
    state: GameState,
    onHireDriver: (DriverLicenseApplication) -> Unit,
    onFireDriver: (TrainDriver) -> Unit,
    onHireConductor: (String, ConductorRole) -> Unit,
    onFireConductor: (TrainConductor) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showDriverLicenseForm by remember { mutableStateOf(false) }
    var showHireConductorDialog by remember { mutableStateOf<ConductorRole?>(null) }
    var conductorNameInput by remember { mutableStateOf("") }
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("personnel_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PERSONÁL & POSÁDKY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = ModulePersonnelColor,
                            letterSpacing = 1.1.sp
                        )
                    )
                    Text(
                        text = "Lokomotivní a vlakové čety",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Surface(
                    color = ModulePersonnelColor,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${state.drivers.size} strojvedoucích • ${state.conductors.size} četa",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tabs
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = ModulePersonnelColor
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Strojvedoucí (${state.drivers.size})") },
                    modifier = Modifier.testTag("tab_drivers")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Vlakové čety (${state.conductors.size})") },
                    modifier = Modifier.testTag("tab_conductors")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selectedTab == 0) {
                // DRIVERS (Lokomotivní čety)
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Action Card for new license
                    Button(
                        onClick = { showDriverLicenseForm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_driver_license_form_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ModulePersonnelColor)
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Nábor & Žádost o licenci strojvedoucího (DÚ)",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.drivers, key = { it.id }) { driver ->
                        val assignedTrain = state.ownedTrains.find { it.id == driver.assignedTrainUnitId }

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f, fill = false)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = SignalAmber,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(driver.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text(
                                                text = "Licence: ${driver.licenseNumber}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Surface(
                                        color = SignalGreen.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "Platná licence DÚ ✓",
                                            color = SignalGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Mzda: ${numberFormat.format(driver.salaryPerRound)} Kč/kolo",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (assignedTrain != null) {
                                        Text(
                                            text = "Nasazen: ${assignedTrain.customName}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = SignalGreen
                                        )
                                    } else {
                                        Text(
                                            text = "V depu (záloha)",
                                            fontSize = 12.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (state.drivers.size > 2) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { onFireDriver(driver) }) {
                                            Text("Propustit", color = SignalRed, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // CONDUCTORS (Vlakové čety)
            Column(modifier = Modifier.fillMaxSize()) {
                // Rules summary banner
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = RailwayBlue40.copy(alpha = 0.2f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RailwayBlue40.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pravidla obsazení vlakových čet:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("• Jednovozový motorák (sólo 810): Vlaková četa není nutná (stačí strojvedoucí).", fontSize = 11.sp)
                        Text("• Do 5 vozů za lokomotivou / v soupravě: Povinný vlakvedoucí (průvodčí volitelný).", fontSize = 11.sp)
                        Text("• 6 a více vozů: Povinný vlakvedoucí i průvodčí.", fontSize = 11.sp)
                        Text("• Průvodčí může být zařazen i na vlak do 5 vozů pro zvýšení tržeb, ale vždy s vlakvedoucím.", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Recruitment buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            conductorNameInput = ""
                            showHireConductorDialog = ConductorRole.VLAKVEDOUCI
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RailwayBlue40)
                    ) {
                        Text("Nábor vlakvedoucího", fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            conductorNameInput = ""
                            showHireConductorDialog = ConductorRole.PRUVODCI
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857))
                    ) {
                        Text("Nábor průvodčího", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (state.conductors.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Zatím nemáte žádné vlakvedoucí ani průvodčí.", fontSize = 12.sp)
                            Text("Pro provoz sólo motoráků 810 nejsou potřeba, pro delší soupravy je naberte tlačítky výše.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.conductors, key = { it.id }) { conductor ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(conductor.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            text = "${conductor.role.displayName} • Mzda: ${numberFormat.format(conductor.salaryPerRound)} Kč/kolo",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    TextButton(onClick = { onFireConductor(conductor) }) {
                                        Text("Ukončit poměr", color = SignalRed, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Driver License Application Dialog
    if (showDriverLicenseForm) {
        DriverLicenseDialog(
            currentMoney = state.money,
            onDismiss = { showDriverLicenseForm = false },
            onSubmitApplication = { application ->
                onHireDriver(application)
                showDriverLicenseForm = false
            }
        )
    }

    // Hire Conductor Dialog
    showHireConductorDialog?.let { role ->
        AlertDialog(
            onDismissRequest = { showHireConductorDialog = null },
            title = { Text("Nábor: ${role.displayName}") },
            text = {
                Column {
                    Text(
                        text = "Zadejte jméno zaměstnance na pozici ${role.displayName} (měsíční mzda: ${if (role == ConductorRole.VLAKVEDOUCI) "35 000" else "28 000"} Kč):",
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = conductorNameInput,
                        onValueChange = { conductorNameInput = it },
                        label = { Text("Jméno a příjmení") },
                        placeholder = { Text("např. Jan Horák") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = conductorNameInput.ifBlank { "Pracovník vlakové čety #${state.conductors.size + 1}" }
                        onHireConductor(name, role)
                        showHireConductorDialog = null
                    }
                ) {
                    Text("Přijmout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHireConductorDialog = null }) {
                    Text("Zrušit")
                }
            }
        )
    }
}
}
