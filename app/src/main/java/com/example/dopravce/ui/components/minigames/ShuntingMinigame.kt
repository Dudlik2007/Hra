package com.example.dopravce.ui.components.minigames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.MinigameScenarios
import com.example.dopravce.model.ShuntingCar
import com.example.dopravce.model.ShuntingTrack
import com.example.ui.theme.DispatchBorder
import com.example.ui.theme.DispatchCardElevated
import com.example.ui.theme.DispatchCardSurface
import com.example.ui.theme.DispatchTeal
import com.example.ui.theme.DispatchTelemetryStyle
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed

@Composable
fun ShuntingMinigame(
    eventId: String,
    onComplete: (Boolean) -> Unit
) {
    var puzzle by remember(eventId) {
        mutableStateOf(MinigameScenarios.createShuntingPuzzle(eventId))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shunting_minigame"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Úkol a počítadlo tahů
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
                        text = puzzle.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (puzzle.movesUsed >= puzzle.maxMoves - 2 && !puzzle.isSolved) {
                            SignalRed.copy(alpha = 0.16f)
                        } else {
                            DispatchTeal.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Tahy: ${puzzle.movesUsed} / ${puzzle.maxMoves}",
                            style = DispatchTelemetryStyle.copy(
                                fontSize = 13.sp,
                                color = if (puzzle.movesUsed >= puzzle.maxMoves - 2 && !puzzle.isSolved) SignalRed else DispatchTeal
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = puzzle.objectiveDescription,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                )
            }
        }

        // Výtažná kolej (posunovací lokomotiva)
        HeadshuntSection(
            cars = puzzle.headshunt,
            capacity = puzzle.headshuntCapacity
        )

        // Odstavné a opravárenské koleje
        TrackSectionCard(
            label = "Kolej A (Příjezdová)",
            cars = puzzle.trackA,
            capacity = puzzle.trackACapacity,
            isTargetTrack = puzzle.targetTrack == ShuntingTrack.TRACK_A,
            canPull = puzzle.trackA.isNotEmpty() &&
                puzzle.headshunt.size < puzzle.headshuntCapacity &&
                !puzzle.isSolved && !puzzle.isOutOfMoves,
            canPush = puzzle.headshunt.isNotEmpty() &&
                puzzle.trackA.size < puzzle.trackACapacity &&
                !puzzle.isSolved && !puzzle.isOutOfMoves,
            onPull = { puzzle = puzzle.pullToHeadshunt(ShuntingTrack.TRACK_A) },
            onPush = { puzzle = puzzle.pushFromHeadshunt(ShuntingTrack.TRACK_A) },
            testTagPrefix = "track_a"
        )

        TrackSectionCard(
            label = "Kolej B (Odkladná)",
            cars = puzzle.trackB,
            capacity = puzzle.trackBCapacity,
            isTargetTrack = puzzle.targetTrack == ShuntingTrack.TRACK_B,
            canPull = puzzle.trackB.isNotEmpty() &&
                puzzle.headshunt.size < puzzle.headshuntCapacity &&
                !puzzle.isSolved && !puzzle.isOutOfMoves,
            canPush = puzzle.headshunt.isNotEmpty() &&
                puzzle.trackB.size < puzzle.trackBCapacity &&
                !puzzle.isSolved && !puzzle.isOutOfMoves,
            onPull = { puzzle = puzzle.pullToHeadshunt(ShuntingTrack.TRACK_B) },
            onPush = { puzzle = puzzle.pushFromHeadshunt(ShuntingTrack.TRACK_B) },
            testTagPrefix = "track_b"
        )

        TrackSectionCard(
            label = "Kolej C (Cíl – Opravna / Depo)",
            cars = puzzle.trackC,
            capacity = puzzle.trackCCapacity,
            isTargetTrack = puzzle.targetTrack == ShuntingTrack.TRACK_C,
            canPull = puzzle.trackC.isNotEmpty() &&
                puzzle.headshunt.size < puzzle.headshuntCapacity &&
                !puzzle.isSolved && !puzzle.isOutOfMoves,
            canPush = puzzle.headshunt.isNotEmpty() &&
                puzzle.trackC.size < puzzle.trackCCapacity &&
                !puzzle.isSolved && !puzzle.isOutOfMoves,
            onPull = { puzzle = puzzle.pullToHeadshunt(ShuntingTrack.TRACK_C) },
            onPush = { puzzle = puzzle.pushFromHeadshunt(ShuntingTrack.TRACK_C) },
            testTagPrefix = "track_c"
        )

        // Výsledkový banner při dokončení nebo vyčerpání tahů
        if (puzzle.isSolved) {
            VerdictBanner(
                success = true,
                title = "Posun úspěšně dokončen!",
                message = "Označený vůz stojí samostatně na cílové koleji za ${puzzle.movesUsed} tahů.",
                buttonText = "Potvrdit úspěšný posun",
                testTag = "shunting_confirm_success",
                onConfirm = { onComplete(true) }
            )
        } else if (puzzle.isOutOfMoves) {
            VerdictBanner(
                success = false,
                title = "Limit tahů vyčerpán",
                message = "Zálohová lokomotiva zablokovala zhlaví – posun se nestihl v přiděleném okně.",
                buttonText = "Uzavřít hlášení (selhání)",
                testTag = "shunting_confirm_fail",
                onConfirm = { onComplete(false) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeadshuntSection(
    cars: List<ShuntingCar>,
    capacity: Int
) {
    Surface(
        color = DispatchCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, SignalAmber.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Train,
                        contentDescription = "Posunovací lokomotiva",
                        tint = SignalAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Výtažná kolej (Záloha)",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = SignalAmber,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Text(
                    text = "${cars.size} / $capacity vozů",
                    style = DispatchTelemetryStyle.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (cars.isEmpty()) {
                Text(
                    text = "Lokomotiva čeká prázdná na výtahu. Vytáhněte vůz z některé koleje.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cars.forEachIndexed { index, car ->
                        ShuntingCarChip(
                            car = car,
                            isOuterEnd = index == cars.lastIndex
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackSectionCard(
    label: String,
    cars: List<ShuntingCar>,
    capacity: Int,
    isTargetTrack: Boolean,
    canPull: Boolean,
    canPush: Boolean,
    onPull: () -> Unit,
    onPush: () -> Unit,
    testTagPrefix: String
) {
    val borderColor = if (isTargetTrack) SignalGreen.copy(alpha = 0.7f) else DispatchBorder
    Surface(
        color = DispatchCardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isTargetTrack) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isTargetTrack) SignalGreen else MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = "${cars.size} / $capacity",
                    style = DispatchTelemetryStyle.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (cars.isEmpty()) {
                Text(
                    text = "Volná kolej",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cars.forEachIndexed { index, car ->
                        ShuntingCarChip(
                            car = car,
                            isOuterEnd = index == cars.lastIndex
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPull,
                    enabled = canPull,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_pull"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vytáhnout", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onPush,
                    enabled = canPush,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_push"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTargetTrack) SignalGreen else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Odstavit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ShuntingCarChip(
    car: ShuntingCar,
    isOuterEnd: Boolean
) {
    val bg = if (car.isTarget) SignalAmber.copy(alpha = 0.22f) else DispatchCardElevated
    val border = if (car.isTarget) SignalAmber else DispatchBorder
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(if (car.isTarget) 1.5.dp else 1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = car.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (car.isTarget) SignalAmber else MaterialTheme.colorScheme.onSurface
                )
            )
            if (isOuterEnd) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "◄",
                    fontSize = 10.sp,
                    color = DispatchTeal
                )
            }
        }
    }
}

@Composable
internal fun VerdictBanner(
    success: Boolean,
    title: String,
    message: String,
    buttonText: String,
    testTag: String,
    onConfirm: () -> Unit
) {
    val tint = if (success) SignalGreen else SignalRed
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, tint),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = tint
                    )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onConfirm,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(testTag),
                colors = ButtonDefaults.buttonColors(containerColor = tint),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = buttonText, fontWeight = FontWeight.Bold)
            }
        }
    }
}
