package com.example.dopravce.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dopravce.model.ConductorRole
import com.example.dopravce.model.CrewGender
import com.example.dopravce.model.CzechCrewNameGenerator
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConductorHireDialog(
    role: ConductorRole,
    existingStaffNames: Set<String>,
    initialCount: Int = 1,
    onDismiss: () -> Unit,
    onConfirmHire: (List<String>, ConductorRole) -> Unit
) {
    var selectedGender by remember { mutableStateOf(CrewGender.ANY) }
    var candidateCount by remember(role, initialCount) { mutableStateOf(initialCount.coerceIn(1, 5)) }
    var primaryName by remember(role) {
        mutableStateOf(
            CzechCrewNameGenerator.generateName(
                gender = CrewGender.ANY,
                existingNames = existingStaffNames
            )
        )
    }
    var extraNames by remember(role, initialCount) {
        mutableStateOf(
            if (initialCount > 1) {
                CzechCrewNameGenerator.generateNames(
                    count = initialCount - 1,
                    gender = CrewGender.ANY,
                    existingNames = existingStaffNames + primaryName
                )
            } else emptyList()
        )
    }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("cs", "CZ")) }
    val salaryPerPerson = if (role == ConductorRole.VLAKVEDOUCI) 35_000L else 28_000L
    val totalMonthlySalary = salaryPerPerson * candidateCount

    fun rerollAllNames(gender: CrewGender, count: Int) {
        val rolled = CzechCrewNameGenerator.generateNames(
            count = count,
            gender = gender,
            existingNames = existingStaffNames
        )
        primaryName = rolled.firstOrNull().orEmpty()
        extraNames = rolled.drop(1)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("conductor_hire_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.GroupAdd,
                    contentDescription = null,
                    tint = if (role == ConductorRole.VLAKVEDOUCI) RailwayBlue40 else SignalGreen
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Nábor: ${role.displayName}", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Mzda za pracovníka: ${numberFormat.format(salaryPerPerson)} Kč/kolo. Četa se automaticky přiřazuje k vícevozovým soupravám.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Gender quick toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CrewGender.entries.forEach { gender ->
                        FilterChip(
                            selected = selectedGender == gender,
                            onClick = {
                                selectedGender = gender
                                rerollAllNames(gender, candidateCount)
                            },
                            label = { Text(gender.displayName, fontSize = 11.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("conductor_gender_${gender.name.lowercase()}")
                        )
                    }
                }

                // Primary name input + reroll button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = primaryName,
                        onValueChange = { primaryName = it },
                        label = { Text(if (candidateCount == 1) "Jméno a příjmení" else "1. kandidát (upravitelný)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("conductor_name_input")
                    )
                    FilledTonalIconButton(
                        onClick = { rerollAllNames(selectedGender, candidateCount) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("roll_conductor_name_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Casino,
                            contentDescription = "Přelosovat náhodné české jméno"
                        )
                    }
                }

                // Bulk hiring count selector
                Text(
                    text = "Počet najímaných pracovníků:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3, 5).forEach { count ->
                        FilterChip(
                            selected = candidateCount == count,
                            onClick = {
                                candidateCount = count
                                val neededExtra = (count - 1).coerceAtLeast(0)
                                val baseUsed = existingStaffNames + primaryName
                                extraNames = if (neededExtra == 0) {
                                    emptyList()
                                } else {
                                    CzechCrewNameGenerator.generateNames(
                                        count = neededExtra,
                                        gender = selectedGender,
                                        existingNames = baseUsed
                                    )
                                }
                            },
                            label = { Text("${count}×", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("conductor_count_$count")
                        )
                    }
                }

                if (extraNames.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "Další automaticky vylosovaná jména (${extraNames.size}):",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = extraNames.joinToString(", "),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    color = RailwayBlue40.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Celkový dopad na mzdy:", fontSize = 11.sp)
                        Text(
                            text = "${numberFormat.format(totalMonthlySalary)} Kč/kolo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedFirst = primaryName.trim().ifBlank {
                        CzechCrewNameGenerator.generateName(selectedGender, existingStaffNames)
                    }
                    val allNames = (listOf(resolvedFirst) + extraNames).take(candidateCount)
                    onConfirmHire(allNames, role)
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_hire_conductor_button")
            ) {
                Text(if (candidateCount == 1) "Přijmout" else "Přijmout ($candidateCount×)")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Zrušit")
            }
        }
    )
}
