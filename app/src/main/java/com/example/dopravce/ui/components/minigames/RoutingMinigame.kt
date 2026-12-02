package com.example.dopravce.ui.components.minigames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.dopravce.model.MinigameScenarios
import com.example.dopravce.model.SwitchPosition
import com.example.ui.theme.DispatchBorder
import com.example.ui.theme.DispatchCardSurface
import com.example.ui.theme.DispatchTeal
import com.example.ui.theme.DispatchTelemetryStyle
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SteelGray40
import kotlinx.coroutines.delay

@Composable
fun RoutingMinigame(
    eventId: String,
    onComplete: (Boolean) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var scenario by remember(eventId) {
        mutableStateOf(MinigameScenarios.createRoutingScenario(eventId))
    }
    var secondsLeft by remember(eventId) {
        mutableIntStateOf(scenario.timeLimitSeconds)
    }
    var finishedResult by remember(eventId) {
        mutableStateOf<Boolean?>(null)
    }

    LaunchedEffect(eventId, lifecycleOwner, finishedResult) {
        if (finishedResult != null) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (secondsLeft > 0 && finishedResult == null) {
                delay(1000L)
                secondsLeft--
            }
            if (secondsLeft <= 0 && finishedResult == null) {
                finishedResult = false
            }
        }
    }

    val currentTrack = scenario.computeRoutedTrack()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("routing_minigame"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Zadání a odpočet času
        Surface(
            color = DispatchCardSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DispatchBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = scenario.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = (if (secondsLeft <= 6) SignalRed else DispatchTeal).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${secondsLeft} s",
                            style = DispatchTelemetryStyle.copy(
                                fontSize = 14.sp,
                                color = if (secondsLeft <= 6) SignalRed else DispatchTeal
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = scenario.brief,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                )
            }
        }

        // Schéma kolejiště a výhybek
        Surface(
            color = DispatchCardSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DispatchBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Schéma zhlaví",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    val routeLabel = if (currentTrack == null) {
                        "Postaveno: Odvratná kolej"
                    } else {
                        "Postaveno: Kolej ${currentTrack + 1}"
                    }
                    Text(
                        text = routeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (scenario.isPathValidAndSafe) SignalGreen else SignalAmber
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                RoutingDiagramCanvas(
                    v1 = scenario.switches[0].position,
                    v2 = scenario.switches[1].position,
                    v3 = scenario.switches[2].position,
                    v4 = scenario.switches[3].position,
                    blockedTracks = scenario.blockedTrackIndices,
                    targetTrack = scenario.targetTrackIndex,
                    routedTrack = currentTrack
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    (0..3).forEach { trackIdx ->
                        val isBlocked = scenario.blockedTrackIndices.contains(trackIdx)
                        val isTarget = scenario.targetTrackIndex == trackIdx
                        val badgeColor = when {
                            isBlocked -> SignalRed
                            isTarget -> SignalGreen
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val statusText = when {
                            isBlocked -> "K${trackIdx + 1} Výluka"
                            isTarget -> "K${trackIdx + 1} CÍL"
                            else -> "K${trackIdx + 1} Volná"
                        }
                        Surface(
                            color = badgeColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = statusText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Ovládací prvky výhybek V1..V4
        scenario.switches.forEachIndexed { index, sw ->
            val isStraight = sw.position == SwitchPosition.STRAIGHT
            val positionText = when (sw.id) {
                "V4" -> if (isStraight) "Přímý směr (Kolej 4)" else "Odvratná poloha (Blok)"
                else -> if (isStraight) "Přímý směr (Horní)" else "Do odbočky (Dolní)"
            }
            OutlinedButton(
                onClick = {
                    if (finishedResult != null) return@OutlinedButton
                    val toggled = if (isStraight) SwitchPosition.DIVERGING else SwitchPosition.STRAIGHT
                    val updated = scenario.switches.toMutableList()
                    updated[index] = sw.copy(position = toggled)
                    scenario = scenario.copy(switches = updated)
                },
                enabled = finishedResult == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("switch_toggle_${sw.id}"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (isStraight) DispatchTeal else SignalAmber)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sw.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Surface(
                        color = (if (isStraight) DispatchTeal else SignalAmber).copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = positionText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isStraight) DispatchTeal else SignalAmber
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (finishedResult == null) {
            Button(
                onClick = {
                    finishedResult = scenario.isPathValidAndSafe
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("routing_confirm_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SignalGreen)
            ) {
                Text(
                    text = "Postavit návěstidlo (Potvrdit cestu)",
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        } else {
            val success = finishedResult == true
            VerdictBanner(
                success = success,
                title = if (success) "Vlaková cesta bezpečně postavena!" else "Neplatná nebo zablokovaná cesta",
                message = if (success) {
                    "Všechny výhybky i ochrana V4 směřují bezpečně na cílovou kolej ${scenario.targetTrackIndex + 1}."
                } else {
                    "Vlak nemohl projet na cílovou kolej v časovém limitu nebo byl směrován do výluky/odvratu."
                },
                buttonText = if (success) "Pokračovat k vyhodnocení" else "Uzavřít hlášení (selhání)",
                testTag = "routing_finish_button",
                onConfirm = { onComplete(success) }
            )
        }
    }
}

@Composable
private fun RoutingDiagramCanvas(
    v1: SwitchPosition,
    v2: SwitchPosition,
    v3: SwitchPosition,
    v4: SwitchPosition,
    blockedTracks: Set<Int>,
    targetTrack: Int,
    routedTrack: Int?
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        val w = size.width
        val h = size.height

        val xEntry = w * 0.05f
        val xV1 = w * 0.25f
        val xMid = w * 0.48f
        val xV4 = w * 0.72f
        val xEnd = w * 0.95f

        val yCenter = h * 0.50f
        val yUpper = h * 0.28f
        val yLower = h * 0.72f

        val yT1 = h * 0.14f
        val yT2 = h * 0.38f
        val yT3 = h * 0.62f
        val yT4 = h * 0.86f
        val yDerail = h * 0.96f

        fun trackColor(trackIdx: Int, active: Boolean): Color {
            if (active && blockedTracks.contains(trackIdx)) return SignalRed
            if (active && trackIdx == targetTrack) return SignalGreen
            if (active) return SignalAmber
            if (blockedTracks.contains(trackIdx)) return SignalRed.copy(alpha = 0.45f)
            if (trackIdx == targetTrack) return SignalGreen.copy(alpha = 0.45f)
            return SteelGray40
        }

        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

        // Vstup -> V1
        drawLine(
            color = SignalAmber,
            start = Offset(xEntry, yCenter),
            end = Offset(xV1, yCenter),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )

        // V1 -> horní větev V2
        drawLine(
            color = if (v1 == SwitchPosition.STRAIGHT) SignalAmber else SteelGray40,
            start = Offset(xV1, yCenter),
            end = Offset(xMid, yUpper),
            strokeWidth = if (v1 == SwitchPosition.STRAIGHT) 7f else 4f,
            cap = StrokeCap.Round
        )

        // V1 -> dolní větev V3
        drawLine(
            color = if (v1 == SwitchPosition.DIVERGING) SignalAmber else SteelGray40,
            start = Offset(xV1, yCenter),
            end = Offset(xMid, yLower),
            strokeWidth = if (v1 == SwitchPosition.DIVERGING) 7f else 4f,
            cap = StrokeCap.Round
        )

        // V2 -> Kolej 1 (0)
        drawLine(
            color = trackColor(0, routedTrack == 0),
            start = Offset(xMid, yUpper),
            end = Offset(xEnd, yT1),
            strokeWidth = if (routedTrack == 0) 7f else 4f,
            pathEffect = if (blockedTracks.contains(0)) dash else null,
            cap = StrokeCap.Round
        )

        // V2 -> Kolej 2 (1)
        drawLine(
            color = trackColor(1, routedTrack == 1),
            start = Offset(xMid, yUpper),
            end = Offset(xEnd, yT2),
            strokeWidth = if (routedTrack == 1) 7f else 4f,
            pathEffect = if (blockedTracks.contains(1)) dash else null,
            cap = StrokeCap.Round
        )

        // V3 -> Kolej 3 (2)
        drawLine(
            color = trackColor(2, routedTrack == 2),
            start = Offset(xMid, yLower),
            end = Offset(xEnd, yT3),
            strokeWidth = if (routedTrack == 2) 7f else 4f,
            pathEffect = if (blockedTracks.contains(2)) dash else null,
            cap = StrokeCap.Round
        )

        // V3 -> V4
        val v4Active = v1 == SwitchPosition.DIVERGING && v3 == SwitchPosition.DIVERGING
        drawLine(
            color = if (v4Active) SignalAmber else SteelGray40,
            start = Offset(xMid, yLower),
            end = Offset(xV4, yT4),
            strokeWidth = if (v4Active) 7f else 4f,
            cap = StrokeCap.Round
        )

        // V4 -> Kolej 4 (3)
        drawLine(
            color = trackColor(3, routedTrack == 3),
            start = Offset(xV4, yT4),
            end = Offset(xEnd, yT4),
            strokeWidth = if (routedTrack == 3) 7f else 4f,
            pathEffect = if (blockedTracks.contains(3)) dash else null,
            cap = StrokeCap.Round
        )

        // V4 -> Odvratná kolej (pokud DIVERGING)
        val derailActive = v4Active && v4 == SwitchPosition.DIVERGING
        drawLine(
            color = if (derailActive) SignalRed else SteelGray40.copy(alpha = 0.5f),
            start = Offset(xV4, yT4),
            end = Offset(xEnd * 0.88f, yDerail),
            strokeWidth = if (derailActive) 6f else 3f,
            cap = StrokeCap.Round
        )

        // Výhybkové uzly
        listOf(
            Offset(xV1, yCenter),
            Offset(xMid, yUpper),
            Offset(xMid, yLower),
            Offset(xV4, yT4)
        ).forEach { pt ->
            drawCircle(color = DispatchTeal, radius = 9f, center = pt)
        }
    }
}
