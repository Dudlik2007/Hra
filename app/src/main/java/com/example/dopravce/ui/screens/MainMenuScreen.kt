package com.example.dopravce.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.*
import com.example.dopravce.ui.components.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainMenuScreen(
    state: GameState,
    hasSavedGame: Boolean,
    hasBackupSave: Boolean,
    primarySaveSummary: GameState?,
    backupSaveSummary: GameState?,
    showMainMenuOnStart: Boolean,
    onContinueGame: () -> Unit,
    onStartNewGame: (companyName: String, rounds: Int, isEndless: Boolean) -> Unit,
    onRestoreBackup: () -> Unit,
    onToggleShowMenuOnStart: (Boolean) -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    // BackHandler on main menu: no-op / allow system to finish or minimize
    BackHandler {
        // Leaving main menu via system back exits the application
    }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("cs-CZ")) }
    val dateFormat = remember { SimpleDateFormat("d. M. yyyy HH:mm", Locale.forLanguageTag("cs-CZ")) }

    var showOverwriteConfirmDialog by remember { mutableStateOf(false) }
    var showNewGameSetupDialog by remember { mutableStateOf(false) }
    var showSaveManagementDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showRestoreBackupConfirmDialog by remember { mutableStateOf(false) }

    // Sezónní efekty počasí na úvodní obrazovce
    var seasonalEffectsEnabled by remember { mutableStateOf(true) }
    var seasonDateMode by remember { mutableStateOf(SeasonDateMode.REAL_DATE) }
    var manualSeasonOverride by remember { mutableStateOf<Season?>(null) }
    val currentSeason = manualSeasonOverride ?: SeasonManager.determineSeason(mode = seasonDateMode, gameRound = state.currentRound)
    val seasonDateLabel = SeasonManager.getFormattedSeasonDate(mode = seasonDateMode, gameRound = state.currentRound)

    // Dialog state for new game
    var initialNameInput by remember { mutableStateOf("RegioBohemia s.r.o.") }
    var selectedRounds by remember { mutableStateOf(25) }
    var isEndlessChosen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // 1. Částicový sezónní efekt na pozadí (padající listí / sněžení / kvítí / slunce)
        SeasonalAtmosphereOverlay(
            season = currentSeason,
            isEnabled = seasonalEffectsEnabled
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                // Header / Hero section
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(DispatchModalShape)
                            .background(DispatchNavySurface)
                            .border(
                                DispatchDimensions.BorderThin,
                                SignalAmber.copy(alpha = 0.5f),
                                DispatchModalShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsTransit,
                            contentDescription = "Logo",
                            tint = SignalAmber,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(Spacing.xs))

                    Text(
                        text = "Dopravce v osobní dopravě",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Centrální dispečink a správa železniční společnosti",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        DispatchStatusIndicator(
                            variant = DispatchBadgeVariant.POSITIVE,
                            size = DispatchDimensions.StatusIndicatorSize
                        )
                        Text(
                            text = "DISPEČERSKÝ SYSTÉM PŘIPRAVEN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DispatchStatusPositive,
                            letterSpacing = 0.8.sp
                        )
                    }

                    // Sezónní informační badge s možností nastavení
                    Surface(
                        onClick = { showSettingsDialog = true },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("season_indicator_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(currentSeason.emoji, fontSize = 14.sp)
                            Text(
                                text = "$seasonDateLabel • ${currentSeason.displayName}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (seasonalEffectsEnabled) Icons.Default.AutoAwesome else Icons.Default.VisibilityOff,
                                contentDescription = if (seasonalEffectsEnabled) "Sezónní efekty aktivní" else "Sezónní efekty vypnuty",
                                tint = if (seasonalEffectsEnabled) SignalAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Active save summary banner
                if (hasSavedGame && primarySaveSummary != null) {
                    DispatchCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = SignalAmber.copy(alpha = 0.35f),
                        testTag = "main_menu_save_summary_card"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ROZEHRANÁ KARIÉRA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SignalAmber,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = primarySaveSummary.companyName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DispatchBadge(
                                text = when {
                                    primarySaveSummary.currentRound == 0 -> "KOLO 0 · ÚŘAD"
                                    primarySaveSummary.isEndlessMode -> "NEKONEČNÝ REŽIM"
                                    else -> "KOLO ${primarySaveSummary.currentRound} / ${primarySaveSummary.maxRounds}"
                                },
                                variant = if (primarySaveSummary.currentRound == 0) DispatchBadgeVariant.WARNING else DispatchBadgeVariant.INFO
                            )
                        }

                        Spacer(modifier = Modifier.height(Spacing.sm))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pokladna: ${numberFormat.format(primarySaveSummary.money)} Kč",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (primarySaveSummary.money >= 0) DispatchStatusPositive else DispatchStatusCritical
                            )

                            if (primarySaveSummary.lastSavedTimestamp > 0L) {
                                Text(
                                    text = "Uloženo: ${dateFormat.format(Date(primarySaveSummary.lastSavedTimestamp))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Main navigation actions
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    // 1. Pokračovat
                    DispatchButton(
                        onClick = onContinueGame,
                        enabled = hasSavedGame,
                        icon = Icons.Default.PlayArrow,
                        testTag = "main_menu_continue_button",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (hasSavedGame) "Pokračovat ve hře" else "Pokračovat (žádná uložená hra)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 2. Nová hra
                    DispatchOutlinedButton(
                        onClick = {
                            if (hasSavedGame) {
                                showOverwriteConfirmDialog = true
                            } else {
                                initialNameInput = "RegioBohemia s.r.o."
                                showNewGameSetupDialog = true
                            }
                        },
                        icon = Icons.Default.Add,
                        testTag = "main_menu_new_game_button",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nová hra",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // 3. Vybrat uloženou hru
                    DispatchOutlinedButton(
                        onClick = { showSaveManagementDialog = true },
                        icon = Icons.Default.FolderOpen,
                        testTag = "main_menu_load_game_button",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Vybrat uloženou hru",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // 4. Statistiky a úspěchy
                    DispatchOutlinedButton(
                        onClick = onOpenAchievements,
                        icon = Icons.Default.EmojiEvents,
                        testTag = "main_menu_achievements_button",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Statistiky a úspěchy",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // 5. Nastavení
                    DispatchOutlinedButton(
                        onClick = { showSettingsDialog = true },
                        icon = Icons.Default.Settings,
                        testTag = "main_menu_settings_button",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nastavení",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Footer version & status
                Text(
                    text = "Dopravce v osobní dopravě · Verze 9.0 · Offline dispečink",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // ========================================================================
    // DIALOGS
    // ========================================================================

    // Confirm overwrite when creating new game while save exists
    if (showOverwriteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showOverwriteConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = DispatchStatusWarning)
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text("Zahájení nové hry", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        text = "Již máte rozehranou kariéru za dopravce:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    DispatchCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = DispatchStatusWarning.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = primarySaveSummary?.companyName ?: state.companyName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                primarySaveSummary?.currentRound == 0 -> "Kolo 0 · Příprava na Drážním úřadě"
                                primarySaveSummary?.isEndlessMode == true -> "Nekonečný režim · Kolo ${primarySaveSummary.currentRound}"
                                else -> "Kolo ${primarySaveSummary?.currentRound ?: 0} z ${primarySaveSummary?.maxRounds ?: 25}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Založením nové hry bude dosavadní uložený postup přepsán. Opravdu si přejete pokračovat a zahájit novou společnost?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOverwriteConfirmDialog = false
                        initialNameInput = "RegioBohemia s.r.o."
                        showNewGameSetupDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DispatchStatusWarning),
                    modifier = Modifier.testTag("confirm_overwrite_button")
                ) {
                    Text("Ano, založit novou hru", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showOverwriteConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_overwrite_button")
                ) {
                    Text("Zrušit")
                }
            }
        )
    }

    // New Game Setup Dialog
    if (showNewGameSetupDialog) {
        AlertDialog(
            onDismissRequest = { showNewGameSetupDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DirectionsTransit, contentDescription = null, tint = SignalAmber)
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text("Založení nového dopravce", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        text = "Vítejte u Drážního úřadu! Zadejte název své nové železniční společnosti:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = initialNameInput,
                        onValueChange = { initialNameInput = it },
                        label = { Text("Obchodní firma dopravce") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("initial_company_name_input")
                    )

                    Text(
                        text = "Nebo vyberte z inspirací:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val suggestions = listOf("RegioBohemia", "Česká drážní s.r.o.", "Moravská železnice", "Posázavská dráha")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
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
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        suggestions.drop(2).forEach { name ->
                            AssistChip(
                                onClick = { initialNameInput = name },
                                label = { Text(name, fontSize = 11.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = "Délka herní kampaně:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        FilterChip(
                            selected = !isEndlessChosen && selectedRounds == 25,
                            onClick = { isEndlessChosen = false; selectedRounds = 25 },
                            label = { Text("Standard (25 kol)", fontSize = 10.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !isEndlessChosen && selectedRounds == 15,
                            onClick = { isEndlessChosen = false; selectedRounds = 15 },
                            label = { Text("Rychlá (15 kol)", fontSize = 10.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FilterChip(
                        selected = isEndlessChosen,
                        onClick = { isEndlessChosen = true },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AllInclusive, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(Spacing.xs))
                                Text("Nekonečný režim (neomezeno)", fontSize = 10.5.sp)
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
                        showNewGameSetupDialog = false
                        onStartNewGame(finalName, selectedRounds, isEndlessChosen)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                    modifier = Modifier.testTag("confirm_new_game_button")
                ) {
                    Text("Založit a vstoupit na úřad", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showNewGameSetupDialog = false }) {
                    Text("Zpět")
                }
            }
        )
    }

    // Save Management Dialog (Vybrat uloženou hru)
    if (showSaveManagementDialog) {
        AlertDialog(
            onDismissRequest = { showSaveManagementDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text("Výběr a správa uložené hry", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    // Primary active save
                    Text(
                        text = "Aktivní uložená pozice:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (hasSavedGame && primarySaveSummary != null) {
                        DispatchCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            testTag = "active_save_slot_card"
                        ) {
                            Text(
                                text = primarySaveSummary.companyName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (primarySaveSummary.currentRound == 0) "Kolo 0 (Příprava)"
                                    else if (primarySaveSummary.isEndlessMode) "Nekonečný režim · Kolo ${primarySaveSummary.currentRound}"
                                    else "Kolo ${primarySaveSummary.currentRound} / ${primarySaveSummary.maxRounds}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${numberFormat.format(primarySaveSummary.money)} Kč",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (primarySaveSummary.money >= 0) DispatchStatusPositive else DispatchStatusCritical
                                )
                            }
                            if (primarySaveSummary.lastSavedTimestamp > 0L) {
                                Spacer(modifier = Modifier.height(Spacing.xs))
                                Text(
                                    text = "Uloženo: ${dateFormat.format(Date(primarySaveSummary.lastSavedTimestamp))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(Spacing.sm))
                            Button(
                                onClick = {
                                    showSaveManagementDialog = false
                                    onContinueGame()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("load_active_save_button")
                            ) {
                                Text("Načíst tuto hru")
                            }
                        }
                    } else {
                        DispatchCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Žádná aktivní uložená hra nebyla nalezena.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Backup save (automatic recovery slot)
                    Text(
                        text = "Bezpečnostní záloha (automatický backup):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    if (hasBackupSave && backupSaveSummary != null) {
                        DispatchCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            testTag = "backup_save_slot_card"
                        ) {
                            Text(
                                text = backupSaveSummary.companyName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Kolo ${backupSaveSummary.currentRound} · ${numberFormat.format(backupSaveSummary.money)} Kč",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (backupSaveSummary.lastSavedTimestamp > 0L) {
                                Spacer(modifier = Modifier.height(Spacing.xs))
                                Text(
                                    text = "Zálohováno: ${dateFormat.format(Date(backupSaveSummary.lastSavedTimestamp))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(Spacing.sm))
                            OutlinedButton(
                                onClick = {
                                    showRestoreBackupConfirmDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("restore_backup_button")
                            ) {
                                Text("Obnovit ze zálohy")
                            }
                        }
                    } else {
                        DispatchCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Zatím není k dispozici žádná automatická záloha.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSaveManagementDialog = false }) {
                    Text("Zavřít")
                }
            }
        )
    }

    // Confirm Backup Restoration Dialog
    if (showRestoreBackupConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreBackupConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = DispatchStatusWarning)
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text("Obnovit hru ze zálohy?", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    text = "Aktivní pozice bude nahrazena ověřenou zálohou. Původní aktivní data budou bezpečně odložena pro případ selhání. Chcete pokračovat?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreBackupConfirmDialog = false
                        showSaveManagementDialog = false
                        onRestoreBackup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DispatchStatusWarning)
                ) {
                    Text("Ano, obnovit", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRestoreBackupConfirmDialog = false }) {
                    Text("Zrušit")
                }
            }
        )
    }

    // Settings Dialog
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text("Nastavení aplikace", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    // Setting: Show Main Menu on start
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Zobrazovat hlavní menu při spuštění",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Při vypnutí se hra spustí rovnou na dispečinku. Hlavní menu lze kdykoliv otevřít z horní lišty.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showMainMenuOnStart,
                            onCheckedChange = { onToggleShowMenuOnStart(it) },
                            modifier = Modifier.testTag("setting_show_menu_on_start_switch")
                        )
                    }

                    HorizontalDivider()

                    // Nastavení: Sezónní efekty počasí na pozadí
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sezónní efekty počasí na pozadí",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Jemné padající listí na podzim, sněžení v zimě, kvítí na jaře a sluneční třpyt v létě.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = seasonalEffectsEnabled,
                            onCheckedChange = { seasonalEffectsEnabled = it },
                            modifier = Modifier.testTag("setting_seasonal_effects_switch")
                        )
                    }

                    if (seasonalEffectsEnabled) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Řídit období podle:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = seasonDateMode == SeasonDateMode.REAL_DATE && manualSeasonOverride == null,
                                    onClick = {
                                        seasonDateMode = SeasonDateMode.REAL_DATE
                                        manualSeasonOverride = null
                                    },
                                    label = { Text("Reálné datum", fontSize = 11.sp) },
                                    leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp)) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = seasonDateMode == SeasonDateMode.GAME_ROUND && manualSeasonOverride == null,
                                    onClick = {
                                        seasonDateMode = SeasonDateMode.GAME_ROUND
                                        manualSeasonOverride = null
                                    },
                                    label = { Text("Herní kolo", fontSize = 11.sp) },
                                    leadingIcon = { Icon(Icons.Default.DirectionsTransit, contentDescription = null, modifier = Modifier.size(13.dp)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Náhled konkrétního období:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Season.entries.forEach { s ->
                                    FilterChip(
                                        selected = currentSeason == s,
                                        onClick = {
                                            manualSeasonOverride = if (manualSeasonOverride == s) null else s
                                        },
                                        label = { Text("${s.emoji} ${s.displayName}", fontSize = 10.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Privacy policy button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Zásady ochrany soukromí",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(
                            onClick = {
                                showSettingsDialog = false
                                onOpenPrivacyPolicy()
                            },
                            modifier = Modifier.testTag("settings_privacy_policy_button")
                        ) {
                            Text("Zobrazit")
                        }
                    }

                    HorizontalDivider()

                    // Google Play Games info placeholder
                    Column {
                        Text(
                            text = "Google Play Hry",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Příprava pro budoucí integraci. Současná verze hry funguje 100% offline a žádná data neodesílá.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Hotovo")
                }
            }
        )
    }
}
