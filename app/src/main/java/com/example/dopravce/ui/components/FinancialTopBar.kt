package com.example.dopravce.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.GameState
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FinancialTopBar(
    state: GameState,
    onTitleClick: () -> Unit = {},
    onManualSave: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onOpenOffice: () -> Unit = {}
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    val timeFormat = SimpleDateFormat("HH:mm", Locale("cs", "CZ"))
    val savedTimeStr = timeFormat.format(Date(state.lastSavedTimestamp))

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .testTag("financial_top_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            // Main Top Bar Row: Company & Round on left, Quick Actions on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Company Icon + Name + Round Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable { onTitleClick() }
                ) {
                    Surface(
                        color = ModuleDispatchColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DirectionsTransit,
                                contentDescription = "Železniční logo",
                                tint = ModuleDispatchColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = state.companyName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = if (state.currentRound == 0) ModuleDispatchColor
                                else if (state.isEndlessMode) SignalGreen
                                else ModuleDepotColor,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (state.currentRound == 0) "KOLO 0 • ÚŘAD"
                                    else if (state.isEndlessMode) "∞ KOLO ${state.currentRound}"
                                    else "KOLO ${state.currentRound}/${state.maxRounds}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Right: Money badge & compact icon buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Quick Save Button
                    IconButton(
                        onClick = onManualSave,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("manual_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Uložit ($savedTimeStr)",
                            tint = SignalGreen,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Leaderboard Button
                    IconButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("top_bar_leaderboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Žebříček",
                            tint = ModuleLeaderboardColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Tutorial Button
                    IconButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("top_bar_tutorial_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Nápověda",
                            tint = ModuleDispatchColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Office button
                    IconButton(
                        onClick = onOpenOffice,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("top_bar_office_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = "Drážní úřad",
                            tint = ModuleOfficeColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Privacy Button
                    IconButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("privacy_policy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Soukromí",
                            tint = SteelGray60,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Resource indicators: scrollable or clean horizontal flow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cash / Money
                ResourceChip(
                    icon = Icons.Default.Payments,
                    iconTint = if (state.money >= 0) SignalGreen else SignalRed,
                    label = "${numberFormat.format(state.money)} Kč",
                    isWarning = state.money < 100_000L
                )

                // Diesel
                ResourceChip(
                    icon = Icons.Default.LocalGasStation,
                    iconTint = ModuleFinanceColor,
                    label = "${numberFormat.format(state.dieselLiters.toInt())} l",
                    isWarning = state.dieselLiters < 300.0
                )

                // Electricity
                ResourceChip(
                    icon = Icons.Default.Bolt,
                    iconTint = Color(0xFF0284C7),
                    label = String.format(Locale.US, "%.1f MWh", state.electricityMWh),
                    isWarning = false
                )

                // Coffee & Catering supplies
                ResourceChip(
                    icon = Icons.Default.Coffee,
                    iconTint = Color(0xFFD97706),
                    label = "${state.coffeeBags} ks",
                    isWarning = state.coffeeBags == 0
                )

                // Fleet count
                ResourceChip(
                    icon = Icons.Default.DirectionsTransit,
                    iconTint = ModuleDepotColor,
                    label = "${state.ownedTrains.size} vlaků",
                    isWarning = false
                )

                // Active Routes count
                ResourceChip(
                    icon = Icons.Default.AltRoute,
                    iconTint = ModuleRoutesColor,
                    label = "${state.activeContracts.size} linek",
                    isWarning = state.activeContracts.isEmpty() && state.currentRound > 0
                )
            }
        }
    }
}

@Composable
private fun ResourceChip(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    isWarning: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isWarning) SignalRed.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isWarning) SignalRed else MaterialTheme.colorScheme.onSurface
        )
    }
}
