package com.example.dopravce.ui.components.minigames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.dopravce.model.BrakingControlMode
import com.example.dopravce.model.MinigameScenarios
import com.example.dopravce.model.SignalAspect
import com.example.ui.theme.DispatchBorder
import com.example.ui.theme.DispatchCardElevated
import com.example.ui.theme.DispatchCardSurface
import com.example.ui.theme.DispatchTeal
import com.example.ui.theme.DispatchTelemetryStyle
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SteelGray40
import kotlin.math.roundToInt

@Composable
fun BrakingMinigame(
    eventId: String,
    onComplete: (Boolean) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scenario = remember(eventId) {
        MinigameScenarios.createBrakingScenario(eventId)
    }

    var distanceMeters by remember(eventId) { mutableFloatStateOf(0f) }
    var speedKmh by remember(eventId) { mutableFloatStateOf(scenario.initialSpeedKmh) }
    var controlMode by remember(eventId) { mutableStateOf(BrakingControlMode.CRUISE) }
    var verdict by remember(eventId) { mutableStateOf<Pair<Boolean, String>?>(null) }

    LaunchedEffect(eventId, lifecycleOwner, verdict) {
        if (verdict != null) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastNanos = 0L
            while (verdict == null) {
                withFrameNanos { frameNanos ->
                    if (lastNanos == 0L) {
                        lastNanos = frameNanos
                        return@withFrameNanos
                    }
                    val rawDt = (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    val dt = rawDt.coerceIn(0f, 0.05f)

                    val decelMps2 = controlMode.accelMps2 * scenario.frictionMultiplier
                    val currentMps = speedKmh / 3.6f
                    val nextMps = (currentMps + decelMps2 * dt).coerceAtLeast(0f)
                    val avgMps = (currentMps + nextMps) * 0.5f
                    val nextDist = distanceMeters + avgMps * dt
                    val nextKmh = nextMps * 3.6f

                    distanceMeters = nextDist
                    speedKmh = nextKmh

                    if (nextDist > scenario.redSignalMeters) {
                        verdict = false to "Vlak projel návěst Stůj (${scenario.redSignalMeters.roundToInt()} m)!"
                    } else if (nextDist >= scenario.restrictionStartMeters &&
                        nextKmh > scenario.restrictionSpeedLimitKmh
                    ) {
                        verdict = false to "Překročena povolená rychlost v zóně omezení (${nextKmh.roundToInt()} km/h > ${scenario.restrictionSpeedLimitKmh.roundToInt()} km/h)!"
                    } else if (nextKmh <= 1.2f) {
                        speedKmh = 0f
                        verdict = if (nextDist >= scenario.safeZoneStartMeters) {
                            true to "Souprava bezpečně zastavila v cílové zóně na ${nextDist.roundToInt()} m."
                        } else {
                            false to "Vlak zastavil příliš brzy (${nextDist.roundToInt()} m před cílovou zónou od ${scenario.safeZoneStartMeters.roundToInt()} m)."
                        }
                    }
                }
            }
        }
    }

    val currentAspect = scenario.aspectAtDistance(distanceMeters)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("braking_minigame"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Zadání
        Surface(
            color = DispatchCardSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DispatchBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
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

        // Telemetrie a návěstidlo
        Surface(
            color = DispatchCardElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DispatchBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "RYCHLOST",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = "${speedKmh.roundToInt()} km/h",
                        style = DispatchTelemetryStyle.copy(
                            fontSize = 24.sp,
                            color = if (distanceMeters >= scenario.restrictionStartMeters &&
                                speedKmh > scenario.restrictionSpeedLimitKmh - 4f
                            ) SignalAmber else MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = "Omezení od ${scenario.restrictionStartMeters.roundToInt()} m: max ${scenario.restrictionSpeedLimitKmh.roundToInt()} km/h",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SignalLampIndicator(aspect = currentAspect)
            }
        }

        // Vizualizace dráhy vlaku
        Surface(
            color = DispatchCardSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DispatchBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ujeto: ${distanceMeters.roundToInt()} m",
                        style = DispatchTelemetryStyle.copy(fontSize = 13.sp, color = DispatchTeal)
                    )
                    val remainingToRed = (scenario.redSignalMeters - distanceMeters).coerceAtLeast(0f)
                    Text(
                        text = "Do Stůj: ${remainingToRed.roundToInt()} m",
                        style = DispatchTelemetryStyle.copy(fontSize = 13.sp, color = SignalRed)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    val total = scenario.totalTrackMeters.coerceAtLeast(1f)
                    val w = size.width
                    val h = size.height

                    // Kolejnice
                    drawRect(
                        color = SteelGray40,
                        topLeft = Offset(0f, h * 0.45f),
                        size = Size(w, 12f)
                    )

                    // Omezená zóna
                    val restrX = (scenario.restrictionStartMeters / total) * w
                    val safeX = (scenario.safeZoneStartMeters / total) * w
                    val redX = (scenario.redSignalMeters / total) * w

                    drawRect(
                        color = SignalAmber.copy(alpha = 0.25f),
                        topLeft = Offset(restrX, h * 0.2f),
                        size = Size((safeX - restrX).coerceAtLeast(2f), h * 0.6f)
                    )

                    // Cílová brzdná zóna
                    drawRect(
                        color = SignalGreen.copy(alpha = 0.35f),
                        topLeft = Offset(safeX, h * 0.2f),
                        size = Size((redX - safeX).coerceAtLeast(4f), h * 0.6f)
                    )

                    // Návěst Stůj
                    drawLine(
                        color = SignalRed,
                        start = Offset(redX, 0f),
                        end = Offset(redX, h),
                        strokeWidth = 6f
                    )

                    // Vlak
                    val trainX = ((distanceMeters / total) * w).coerceIn(0f, w - 16f)
                    drawRect(
                        color = DispatchTeal,
                        topLeft = Offset((trainX - 18f).coerceAtLeast(0f), h * 0.28f),
                        size = Size(24f, h * 0.42f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Zelená zóna: ${scenario.safeZoneStartMeters.roundToInt()}–${scenario.redSignalMeters.roundToInt()} m (Cíl zastavení)",
                    fontSize = 11.sp,
                    color = SignalGreen,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Ovládací tlačítka brzdy
        if (verdict == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrakingControlMode.entries.forEach { mode ->
                    val selected = controlMode == mode
                    val tint = when (mode) {
                        BrakingControlMode.CRUISE -> DispatchTeal
                        BrakingControlMode.SERVICE_BRAKE -> SignalAmber
                        BrakingControlMode.EMERGENCY_BRAKE -> SignalRed
                    }
                    if (selected) {
                        Button(
                            onClick = { controlMode = mode },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .testTag("brake_mode_${mode.name}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tint)
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { controlMode = mode },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .testTag("brake_mode_${mode.name}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tint
                            )
                        }
                    }
                }
            }
        } else {
            val (success, msg) = verdict!!
            VerdictBanner(
                success = success,
                title = if (success) "Zastavení provedeno ukázkově" else "Brzdění selhalo",
                message = msg,
                buttonText = if (success) "Pokračovat k vyhodnocení" else "Uzavřít hlášení (selhání)",
                testTag = "braking_finish_button",
                onConfirm = { onComplete(success) }
            )
        }
    }
}

@Composable
private fun SignalLampIndicator(aspect: SignalAspect) {
    val lampColor = when (aspect) {
        SignalAspect.GREEN -> SignalGreen
        SignalAspect.YELLOW -> SignalAmber
        SignalAspect.LIMIT_40 -> SignalAmber
        SignalAspect.RED -> SignalRed
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = Color.Black,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, DispatchBorder)
        ) {
            Box(
                modifier = Modifier.padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = lampColor,
                    shape = CircleShape,
                    modifier = Modifier.size(24.dp)
                ) {}
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = aspect.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = lampColor
        )
    }
}
