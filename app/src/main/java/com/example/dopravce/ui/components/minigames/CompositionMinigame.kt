package com.example.dopravce.ui.components.minigames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.dopravce.model.MinigameScenarios
import com.example.dopravce.model.RailwayRoute
import com.example.dopravce.model.TrainCatalog
import com.example.ui.theme.DispatchBorder
import com.example.ui.theme.DispatchCardElevated
import com.example.ui.theme.DispatchCardSurface
import com.example.ui.theme.DispatchTeal
import com.example.ui.theme.DispatchTelemetryStyle
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import kotlinx.coroutines.delay

@Composable
fun CompositionMinigame(
    eventId: String,
    route: RailwayRoute?,
    onComplete: (Boolean) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scenario = remember(eventId, route?.id) {
        MinigameScenarios.createCompositionScenario(eventId, route)
    }

    var selectedIndices by remember(eventId, route?.id) { mutableStateOf(emptyList<Int>()) }
    var secondsLeft by remember(eventId, route?.id) { mutableIntStateOf(scenario.timeLimitSeconds) }
    var timedOut by remember(eventId, route?.id) { mutableStateOf(false) }
    var validationFeedback by remember(eventId, route?.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(eventId, route?.id, lifecycleOwner, timedOut) {
        if (timedOut) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (secondsLeft > 0 && !timedOut) {
                delay(1000L)
                secondsLeft--
            }
            if (secondsLeft <= 0) {
                timedOut = true
            }
        }
    }

    val selectedSpecIds = selectedIndices.map { scenario.availableSpecIds[it] }
    val selectedSpecs = selectedSpecIds.map { TrainCatalog.getById(it) }
    val totalSeats = selectedSpecs.sumOf { it.seats }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("composition_minigame"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Zadání a časový limit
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
                        color = (if (secondsLeft <= 8) SignalRed else DispatchTeal).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${secondsLeft} s",
                            style = DispatchTelemetryStyle.copy(
                                fontSize = 14.sp,
                                color = if (secondsLeft <= 8) SignalRed else DispatchTeal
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

        // Souhrn sestavené soupravy
        Surface(
            color = DispatchCardElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DispatchBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val seatsColor = if (totalSeats >= scenario.requiredMinSeats) SignalGreen else SignalAmber
                    Text(
                        text = "Kapacita: $totalSeats / ${scenario.requiredMinSeats} míst",
                        style = DispatchTelemetryStyle.copy(fontSize = 13.sp, color = seatsColor)
                    )
                    Text(
                        text = "Vozidel: ${selectedIndices.size} / ${scenario.maxVehicles}",
                        style = DispatchTelemetryStyle.copy(
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (selectedSpecs.isEmpty()) {
                    Text(
                        text = "Zatím není spřažené žádné vozidlo. Vyberte lokomotivu/jednotku a vozy níže.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedSpecs.forEach { spec ->
                            Surface(
                                color = DispatchTeal.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, DispatchTeal)
                            ) {
                                Text(
                                    text = "${spec.modelName} (${spec.seats} m.)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = DispatchTeal
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chyba validace po kliknutí na Vypravit
        validationFeedback?.let { feedback ->
            Surface(
                color = SignalRed.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SignalRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = SignalRed,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Vozidla dostupná v depu
        Text(
            text = "Vozidla v depu (klepnutím připojíte / odpojíte):",
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = SignalAmber
            )
        )

        scenario.availableSpecIds.forEachIndexed { index, specId ->
            val spec = TrainCatalog.getById(specId)
            val isSelected = selectedIndices.contains(index)
            val canAddMore = selectedIndices.size < scenario.maxVehicles

            OutlinedButton(
                onClick = {
                    if (timedOut) return@OutlinedButton
                    validationFeedback = null
                    selectedIndices = if (isSelected) {
                        selectedIndices - index
                    } else if (canAddMore) {
                        selectedIndices + index
                    } else {
                        selectedIndices
                    }
                },
                enabled = !timedOut && (isSelected || canAddMore),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("comp_vehicle_$index"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) SignalGreen else DispatchBorder
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${spec.modelName} – ${spec.nickname}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) SignalGreen else MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "${spec.kind.displayName} • ${spec.powerSystemDisplay}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    Surface(
                        color = (if (isSelected) SignalGreen else DispatchTeal).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isSelected) "✓ ${spec.seats} míst" else "+ ${spec.seats} míst",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) SignalGreen else DispatchTeal
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (!timedOut) {
            Button(
                onClick = {
                    val (valid, reason) = scenario.evaluateConsist(selectedSpecIds)
                    if (valid) {
                        onComplete(true)
                    } else {
                        validationFeedback = reason
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("composition_dispatch_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SignalGreen)
            ) {
                Text(
                    text = "Vypravit sestavenou soupravu",
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        } else {
            VerdictBanner(
                success = false,
                title = "Čas na sestavení vypršel",
                message = "Soupravu se nepodařilo včas spřáhnout a odjezd posilového vlaku byl zrušen.",
                buttonText = "Uzavřít hlášení (selhání)",
                testTag = "composition_timeout_button",
                onConfirm = { onComplete(false) }
            )
        }
    }
}
