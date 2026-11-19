package com.example.dopravce.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.updates.AppUpdateUiState
import com.example.ui.theme.*

@Composable
fun UpdateAvailableDialog(
    updateState: AppUpdateUiState,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val newCode = updateState.availableVersionCode ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                color = SignalAmber.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Dostupná aktualizace aplikace",
                        tint = SignalAmber,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Nová verze hry je dostupná",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Vyšla nová aktualizace hry Dopravce s vylepšeními a opravami. Doporučujeme aktualizovat na nejnovější verzi.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Nainstalovaná verze:",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${updateState.currentVersionName} (kód ${updateState.currentVersionCode})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Nová dostupná verze:",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "kód $newCode",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SignalGreen
                            )
                        }
                        val stalenessDays = updateState.clientVersionStalenessDays
                        if (stalenessDays != null && stalenessDays > 0) {
                            Text(
                                text = "Vydáno před $stalenessDays dny",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("update_dialog_confirm_button")
            ) {
                Text(
                    text = "Aktualizovat nyní",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("update_dialog_dismiss_button")
            ) {
                Text("Později")
            }
        }
    )
}

@Composable
fun UpdateProgressAndRestartBanner(
    updateState: AppUpdateUiState,
    onCompleteUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!updateState.isDownloading && !updateState.isUpdateDownloaded) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (updateState.isUpdateDownloaded) SignalGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (updateState.isUpdateDownloaded) SignalGreen else SignalAmber.copy(alpha = 0.6f)
        ),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("update_status_banner")
    ) {
        if (updateState.isDownloading) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stahuji aktualizaci hry…",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${(updateState.downloadProgress * 100).toInt()} %",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SignalAmber
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { updateState.downloadProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = SignalAmber
                )
            }
        } else if (updateState.isUpdateDownloaded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.DownloadDone,
                        contentDescription = null,
                        tint = SignalGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Aktualizace připravena",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Restartujte hru pro dokončení.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onCompleteUpdate,
                    colors = ButtonDefaults.buttonColors(containerColor = SignalGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("complete_update_restart_button")
                ) {
                    Text("Restartovat", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun UpdateAvailableMainMenuBanner(
    updateState: AppUpdateUiState,
    onActionClick: () -> Unit,
    onDismissUpgradeNote: () -> Unit = {}
) {
    if (updateState.isUpdateAvailable || updateState.isUpdateDownloaded) {
        Surface(
            onClick = onActionClick,
            shape = RoundedCornerShape(14.dp),
            color = if (updateState.isUpdateDownloaded) SignalGreen.copy(alpha = 0.14f) else SignalAmber.copy(alpha = 0.14f),
            border = BorderStroke(
                1.dp,
                if (updateState.isUpdateDownloaded) SignalGreen.copy(alpha = 0.6f) else SignalAmber.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("main_menu_update_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (updateState.isUpdateDownloaded) Icons.Default.DownloadDone else Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = if (updateState.isUpdateDownloaded) SignalGreen else SignalAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (updateState.isUpdateDownloaded) {
                                "Aktualizace připravena k instalaci"
                            } else {
                                "Dostupná nová verze (kód ${updateState.availableVersionCode})"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (updateState.isUpdateDownloaded) {
                                "Klepněte pro restart a dokončení aktualizace"
                            } else {
                                "Aktuální verze: ${updateState.currentVersionName} • Klepněte pro aktualizaci"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = if (updateState.isUpdateDownloaded) "Instalovat" else "Aktualizovat",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (updateState.isUpdateDownloaded) SignalGreen else SignalAmber
                )
            }
        }
    } else if (updateState.upgradedFromVersionName != null) {
        Surface(
            onClick = onDismissUpgradeNote,
            shape = RoundedCornerShape(14.dp),
            color = SignalGreen.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("main_menu_upgraded_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SignalGreen,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Aplikace byla úspěšně aktualizována z verze ${updateState.upgradedFromVersionName} na ${updateState.currentVersionName}.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
