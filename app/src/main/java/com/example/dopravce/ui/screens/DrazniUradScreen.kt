package com.example.dopravce.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import com.example.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.GameState
import com.example.dopravce.story.DrazniUradScript
import com.example.dopravce.story.StoryDialogOption
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrazniUradScreen(
    state: GameState,
    onOptionSelected: (StoryDialogOption) -> Unit,
    onCompanyNameChange: (String) -> Unit
) {
    val node = DrazniUradScript.getNode(state.currentDialogNodeId)
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    var showNameDialog by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf(state.companyName) }

    // State for interactive JOB form
    var icoInput by remember { mutableStateOf("28491024") }
    var registeredOffice by remember { mutableStateOf("Nádražní 12, 269 01 Rakovník") }
    var safetyManager by remember { mutableStateOf("Ing. Petr Svoboda") }
    var financialOneYearConfirmed by remember { mutableStateOf(true) }
    var formErrorMessage by remember { mutableStateOf<String?>(null) }

    // State for 20-second bureaucratic countdown
    var waitingSecondsLeft by remember { mutableStateOf<Int?>(null) }
    var pendingOptionToComplete by remember { mutableStateOf<StoryDialogOption?>(null) }

    LaunchedEffect(waitingSecondsLeft) {
        val current = waitingSecondsLeft
        if (current != null && current > 0) {
            delay(1000L)
            waitingSecondsLeft = current - 1
        } else if (current == 0) {
            waitingSecondsLeft = null
            pendingOptionToComplete?.let {
                onOptionSelected(it)
                pendingOptionToComplete = null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("drazni_urad_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Obrazový hero banner Drážního úřadu
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_office_ministry),
                    contentDescription = "Drážní úřad & Ministerstvo dopravy",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0xFF0F172A).copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Drážní úřad České republiky",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = "Wilsonova 300/8, 120 00 Praha 2 · Státní správa železnic",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF93C5FD),
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

        // Stage Header Banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KOLO 0 • DRÁŽNÍ ÚŘAD ČR",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = ModuleOfficeColor,
                                letterSpacing = 1.1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Založení železniční společnosti",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    IconButton(
                        onClick = {
                            tempName = state.companyName
                            showNameDialog = true
                        },
                        modifier = Modifier.testTag("edit_company_name_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Přejmenovat firmu",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Progress Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Safety Cert Badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (state.hasSafetyCertificate) SignalGreen.copy(alpha = 0.2f) else SteelGray40.copy(alpha = 0.3f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (state.hasSafetyCertificate) SignalGreen else SteelGray60
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (state.hasSafetyCertificate) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (state.hasSafetyCertificate) SignalGreen else SteelGray80,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Osvědčení JOB",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (state.hasSafetyCertificate) SignalGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // License Badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (state.hasTransportLicense) SignalGreen.copy(alpha = 0.2f) else SteelGray40.copy(alpha = 0.3f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (state.hasTransportLicense) SignalGreen else SteelGray60
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (state.hasTransportLicense) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (state.hasTransportLicense) SignalGreen else SteelGray80,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Licence k dopravě",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (state.hasTransportLicense) SignalGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Character Card (Ing. Votruba)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(RailwayBlue40),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = "Úředník",
                            tint = SignalAmberLight,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = node.speaker,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = node.speakerTitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Speech Bubble
                Surface(
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = node.dialogueText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.padding(14.dp)
                    )
                }

                // Document Snippet Preview if present
                if (node.documentSnippetTitle != null && node.documentSnippetText != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7).copy(alpha = 0.15f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = SignalAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = node.documentSnippetTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = SignalAmber
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = node.documentSnippetText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- 20-SECOND BUREAUCRATIC WAIT SCREEN ---
        if (waitingSecondsLeft != null) {
            val seconds = waitingSecondsLeft ?: 0
            val funnyMessage = when {
                seconds >= 17 -> "Pan rada odešel do suterénního archivu pro úřední razítko..."
                seconds >= 13 -> "Hledání příslušného šanonu v zaprášené kartotéce z roku 1994..."
                seconds >= 9 -> "Čekání na uvaření vody ve staré rychlovarné konvici ETA..."
                seconds >= 5 -> "Vyplňování a podepisování čtyř kopií žádosti kuličkovým perem..."
                seconds >= 2 -> "Vrchní rada si pečlivě nasazuje brýle a kontroluje vodoznak na kolku..."
                else -> "Úřední razítko naneseno! Dokumenty jsou připraveny k předání."
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, SignalAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("waiting_countdown_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Úřední lhůta v čekárně",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Čekáte na vydání licence bez občerstvení...",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "$seconds s",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = SignalAmber
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (20 - seconds) / 20f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = SignalAmber,
                        trackColor = SteelGray40
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = funnyMessage,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        } else if (node.isJobFormStep) {
            // --- INTERACTIVE JOB FORM ---
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, RailwayBlue40),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("job_form_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Formulář: Žádost o Jednotné osvědčení o bezpečnosti (JOB)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    HorizontalDivider()

                    Text("Obchodní firma žadatele:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = state.companyName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    )

                    OutlinedTextField(
                        value = icoInput,
                        onValueChange = { icoInput = it },
                        label = { Text("IČO společnosti") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = registeredOffice,
                        onValueChange = { registeredOffice = it },
                        label = { Text("Sídlo společnosti") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = safetyManager,
                        onValueChange = { safetyManager = it },
                        label = { Text("Odpovědný zástupce pro bezpečnost") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Rozsah drážního provozu:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("Vnitrostátní osobní doprava na celostátních a regionálních dráhách ČR dle směrnice (EU) 2016/798", fontSize = 11.sp)
                        }
                    }

                    // Financial Capability Declaration for 1 Year (Per user explicit requirement: nezahrnout vozový park, ale finanční způsobilost na 1 rok)
                    Surface(
                        color = Color(0xFF047857).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SignalGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = financialOneYearConfirmed,
                                onCheckedChange = { financialOneYearConfirmed = it }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Prohlášení o finanční způsobilosti: Doložena schopnost zajistit bezpečný provoz po dobu alespoň 1 roku (kryto základním kapitálem 1 000 000 Kč dle § 31 zákona o dráhách).",
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    formErrorMessage?.let {
                        Text(text = it, color = SignalRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    val opt = node.options.firstOrNull()
                    Button(
                        onClick = {
                            if (!financialOneYearConfirmed) {
                                formErrorMessage = "Pro vydání JOB musíte potvrdit finanční způsobilost na 1 rok!"
                                return@Button
                            }
                            if (icoInput.isBlank() || registeredOffice.isBlank()) {
                                formErrorMessage = "Vyplňte prosím IČO a sídlo společnosti!"
                                return@Button
                            }
                            if (state.money < 5000L) {
                                formErrorMessage = "Nedostatek financí na správní poplatek 5 000 Kč!"
                                return@Button
                            }
                            opt?.let { onOptionSelected(it) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_job_form_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SignalAmber)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Podepsat a odeslat žádost o JOB (poplatek 5 000 Kč)", fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }
            }
        } else {
            // --- REGULAR DIALOG OPTIONS (INCLUDING LICENSE STEP WITH COFFEE VS 20S) ---
            Text(
                text = "Vaše volba a úřední postup:",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                node.options.forEach { option ->
                    Button(
                        onClick = {
                            if (option.isWait20Seconds) {
                                // Start the 20-second wait!
                                pendingOptionToComplete = option
                                waitingSecondsLeft = 20
                            } else {
                                onOptionSelected(option)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_option_${option.text.take(15)}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (option.consumesCoffee) Color(0xFFD97706)
                            else if (option.feeRequired > 0) RailwayBlue40
                            else MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                )

                                if (option.consumesCoffee) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Coffee, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Bez čekání!", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                } else if (option.isWait20Seconds) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = Color.White.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("20 s", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                            }

                            if (option.feeRequired > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Správní poplatek: ${numberFormat.format(option.feeRequired)} Kč",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Company Rename Dialog
    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Změna názvu dopravce", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    label = { Text("Obchodní firma") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempName.isNotBlank()) {
                            onCompanyNameChange(tempName.trim())
                        }
                        showNameDialog = false
                    }
                ) {
                    Text("Uložit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Zrušit")
                }
            }
        )
    }
}
}
