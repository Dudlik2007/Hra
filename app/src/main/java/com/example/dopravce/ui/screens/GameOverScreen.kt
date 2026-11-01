package com.example.dopravce.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.GameState
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GameOverScreen(
    state: GameState,
    onRestartGame: () -> Unit,
    onContinueEndless: () -> Unit = {},
    onViewLeaderboard: () -> Unit = {},
    onReturnToMainMenu: () -> Unit = {}
) {
    val isVictory = state.money >= 0
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Icon Circle
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(if (isVictory) SignalGreen.copy(alpha = 0.2f) else SignalRed.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isVictory) Icons.Default.EmojiEvents else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isVictory) SignalGreen else SignalRed,
                modifier = Modifier.size(54.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = state.gameOverTitle ?: if (isVictory) "Úspěšná kariéra završena!" else "Konec hry",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = state.gameOverMessage ?: "",
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Final Stats Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Výsledná bilance společnosti:",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(12.dp))

                StatRow("Název společnosti", state.companyName)
                StatRow("Režim hry", if (state.isEndlessMode) "Nekonečný režim (Endless)" else "Kampaň (${state.gameModeRounds} kol)")
                StatRow("Dosažené kolo", if (state.isEndlessMode) "${state.currentRound} kol" else "${state.currentRound} z ${state.maxRounds}")
                StatRow("Dosažené skóre", "${numberFormat.format(state.currentScore)} bodů")
                StatRow("Zůstatek na účtu", "${numberFormat.format(state.money)} Kč")
                StatRow("Celková hodnota majetku", "${numberFormat.format(state.totalCompanyWealth)} Kč")
                StatRow("Velikost vozového parku", "${state.ownedTrains.size} souprav")
                StatRow("Reputace dopravce", "${state.reputation} %")
                StatRow("Spokojenost cestujících", "${state.passengerSatisfaction} %")
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Action Buttons
        if (isVictory && !state.isEndlessMode) {
            Button(
                onClick = onContinueEndless,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("continue_endless_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SignalGreen)
            ) {
                Icon(Icons.Default.AllInclusive, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "POKRAČOVAT V NEKONEČNÉM REŽIMU",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = Color.White)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        OutlinedButton(
            onClick = onViewLeaderboard,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("view_leaderboard_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Leaderboard, contentDescription = null, tint = SignalAmber)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ZOBRAZIT ŽEBŘÍČEK & SÍŇ SLÁVY",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Restart Button
        OutlinedButton(
            onClick = onRestartGame,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("restart_game_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ZALOŽIT NOVÉHO DOPRAVCE (NOVÁ HRA)",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Return to Main Menu
        OutlinedButton(
            onClick = onReturnToMainMenu,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("game_over_main_menu_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Home, contentDescription = null, tint = ModuleDispatchColor)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "HLAVNÍ MENU",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
