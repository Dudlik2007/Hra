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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinancialTopBar(
    state: GameState,
    onTitleClick: () -> Unit = {},
    onManualSave: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))
    val timeFormat = SimpleDateFormat("HH:mm", Locale("cs", "CZ"))
    val savedTimeStr = timeFormat.format(Date(state.lastSavedTimestamp))

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding() // Safely offsets below Android status bar, clock and camera notch!
            .testTag("financial_top_bar")
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                // Top Row: Company Name & Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Company Name & Icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clickable { onTitleClick() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsTransit,
                            contentDescription = "Železniční logo",
                            tint = SignalAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = state.companyName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Save Status Indicator & Round Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clickable { onManualSave() }
                                .testTag("manual_save_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = "Uložit hru",
                                    tint = SignalGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = savedTimeStr,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Privacy Policy & Security Badge
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clickable { onOpenPrivacyPolicy() }
                                .testTag("privacy_policy_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = "Zásady ochrany soukromí",
                                    tint = RailwayBlue40,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        // Round Badge
                        Surface(
                            color = if (state.currentRound == 0) SignalAmber else RailwayBlue40,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (state.currentRound == 0) "KOLO 0" else "K ${state.currentRound}/${state.maxRounds}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Resource indicators - FlowRow so they never squish or overflow on narrow screens
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Money
                    ResourceChip(
                        icon = Icons.Default.Payments,
                        iconTint = if (state.money >= 0) SignalGreen else SignalRed,
                        label = "${numberFormat.format(state.money)} Kč",
                        isWarning = state.money < 100_000L
                    )

                    // Diesel
                    ResourceChip(
                        icon = Icons.Default.LocalGasStation,
                        iconTint = SignalAmber,
                        label = "${numberFormat.format(state.dieselLiters.toInt())} l",
                        isWarning = state.dieselLiters < 300.0
                    )

                    // Electricity
                    ResourceChip(
                        icon = Icons.Default.Bolt,
                        iconTint = Color(0xFF38BDF8),
                        label = String.format(Locale.US, "%.1f MWh", state.electricityMWh),
                        isWarning = false
                    )

                    // Coffee & Supplies
                    ResourceChip(
                        icon = Icons.Default.Coffee,
                        iconTint = Color(0xFFD97706),
                        label = "${state.coffeeBags} ks",
                        isWarning = state.coffeeBags == 0
                    )
                }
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
                if (isWarning) SignalRed.copy(alpha = 0.15f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isWarning) SignalRed else MaterialTheme.colorScheme.onSurface
        )
    }
}
