package com.example.dopravce.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dopravce.model.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverLicenseDialog(
    currentMoney: Long,
    existingStaffNames: Set<String> = emptySet(),
    initialCandidateCount: Int = 1,
    initialTractions: Set<TractionType> = setOf(TractionType.DIESEL),
    initialEtcs: Boolean = false,
    onDismiss: () -> Unit,
    onSubmitApplication: (DriverLicenseApplication) -> Unit
) {
    var selectedGender by remember { mutableStateOf(CrewGender.ANY) }
    var candidateCount by remember { mutableStateOf(initialCandidateCount.coerceIn(1, 3)) }
    var name by remember {
        mutableStateOf(
            CzechCrewNameGenerator.generateName(
                gender = CrewGender.ANY,
                existingNames = existingStaffNames
            )
        )
    }
    var extraNames by remember {
        mutableStateOf(
            if (initialCandidateCount > 1) {
                CzechCrewNameGenerator.generateNames(
                    count = initialCandidateCount - 1,
                    gender = CrewGender.ANY,
                    existingNames = existingStaffNames + name
                )
            } else emptyList()
        )
    }

    var selectedTractions by remember {
        mutableStateOf(
            initialTractions.filter { it != TractionType.NONE }.toSet().ifEmpty { setOf(TractionType.DIESEL) }
        )
    }
    var etcsQualified by remember { mutableStateOf(initialEtcs) }

    var ageConfirmed by remember { mutableStateOf(true) }
    var medicalConfirmed by remember { mutableStateOf(true) }
    var psychConfirmed by remember { mutableStateOf(true) }
    var educationConfirmed by remember { mutableStateOf(true) }

    // Select 3 random questions from SŽ D1 regulations bank
    val examQuestions = remember { D1QuestionBank.getRandomQuestions(3) }
    val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val baseFee = 15_000L
    val dualTractionFee = if (selectedTractions.size >= 2) 5_000L else 0L
    val etcsFee = if (etcsQualified) 8_000L else 0L
    val feePerDriver = baseFee + dualTractionFee + etcsFee
    val totalFee = feePerDriver * candidateCount
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("cs", "CZ")) }

    fun rerollNames(gender: CrewGender, count: Int) {
        val rolled = CzechCrewNameGenerator.generateNames(
            count = count,
            gender = gender,
            existingNames = existingStaffNames
        )
        name = rolled.firstOrNull().orEmpty()
        extraNames = rolled.drop(1)
        errorMessage = null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 620.dp)
                .fillMaxHeight(0.92f)
                .testTag("driver_license_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            tint = SignalAmber,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "DRÁŽNÍ ÚŘAD ČR",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = SignalAmber,
                                    letterSpacing = 1.2.sp
                                )
                            )
                            Text(
                                text = "Žádost o licenci strojvedoucího",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Zavřít")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Section 1: Candidate Info + Random Name + Gender + Bulk count
                    Text("1. Osobní údaje & rozsah náboru", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CrewGender.entries.forEach { gender ->
                            FilterChip(
                                selected = selectedGender == gender,
                                onClick = {
                                    selectedGender = gender
                                    rerollNames(gender, candidateCount)
                                },
                                label = { Text(gender.displayName, fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gender_chip_${gender.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; errorMessage = null },
                            label = { Text(if (candidateCount == 1) "Jméno a příjmení žadatele" else "1. kandidát (upravitelný)") },
                            placeholder = { Text("např. Tomáš Král") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("driver_name_input")
                        )

                        FilledTonalIconButton(
                            onClick = { rerollNames(selectedGender, candidateCount) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("roll_driver_name_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Casino,
                                contentDescription = "Přelosovat náhodné české jméno"
                            )
                        }
                    }

                    // Bulk hiring count (1x, 2x, 3x)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Počet přijímaných strojvedoucích najednou:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 2, 3).forEach { count ->
                                FilterChip(
                                    selected = candidateCount == count,
                                    onClick = {
                                        candidateCount = count
                                        val neededExtra = (count - 1).coerceAtLeast(0)
                                        extraNames = if (neededExtra == 0) {
                                            emptyList()
                                        } else {
                                            CzechCrewNameGenerator.generateNames(
                                                count = neededExtra,
                                                gender = selectedGender,
                                                existingNames = existingStaffNames + name
                                            )
                                        }
                                        errorMessage = null
                                    },
                                    label = {
                                        Text(
                                            text = if (count == 1) "1× kandidát" else "${count}× hromadně",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("driver_count_$count")
                                )
                            }
                        }
                    }

                    if (extraNames.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Další vylosovaní kandidáti do jedné žádosti:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = extraNames.joinToString(", "),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Section 2: Traction & ETCS Qualifications
                    Text("2. Odborné kvalifikace (trakce a ETCS)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Oprávnění pro druh trakce:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val onlyDiesel = selectedTractions == setOf(TractionType.DIESEL)
                                val onlyElectric = selectedTractions == setOf(TractionType.ELECTRIC)
                                val bothTractions = selectedTractions.size >= 2

                                FilterChip(
                                    selected = onlyDiesel,
                                    onClick = { selectedTractions = setOf(TractionType.DIESEL) },
                                    label = { Text("Diesel", fontSize = 11.sp) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("traction_diesel_chip")
                                )
                                FilterChip(
                                    selected = onlyElectric,
                                    onClick = { selectedTractions = setOf(TractionType.ELECTRIC) },
                                    label = { Text("Elektrická", fontSize = 11.sp) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("traction_electric_chip")
                                )
                                FilterChip(
                                    selected = bothTractions,
                                    onClick = { selectedTractions = setOf(TractionType.DIESEL, TractionType.ELECTRIC) },
                                    label = { Text("Obě (+5 tis.)", fontSize = 11.sp) },
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("traction_both_chip")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Certifikace ETCS Level 2 (+8 000 Kč)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Vyžadováno pro koridorové linky s ETCS bez sankcí.",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = etcsQualified,
                                    onCheckedChange = { etcsQualified = it },
                                    modifier = Modifier.testTag("etcs_qual_switch")
                                )
                            }
                        }
                    }

                    // Section 3: Legal Qualifications
                    Text("3. Zákonné předpoklady a způsobilost", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            CheckboxRow(
                                checked = ageConfirmed,
                                onCheckedChange = { ageConfirmed = it },
                                label = "Věk minimálně 20 let splněn"
                            )
                            CheckboxRow(
                                checked = medicalConfirmed,
                                onCheckedChange = { medicalConfirmed = it },
                                label = "Platná vstupní lékařská prohlídka (zrak, sluch, barvocit)"
                            )
                            CheckboxRow(
                                checked = psychConfirmed,
                                onCheckedChange = { psychConfirmed = it },
                                label = "Osvědčení o dopravně-psychologickém vyšetření"
                            )
                            CheckboxRow(
                                checked = educationConfirmed,
                                onCheckedChange = { educationConfirmed = it },
                                label = "Ukončené technické střední vzdělání (strojní/elektro)"
                            )
                        }
                    }

                    // Section 4: D1 Regulations Exam Quiz (3 questions)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "4. Zkouška z předpisu SŽ D1 (${examQuestions.size} otázky)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Surface(
                            color = RailwayBlue40.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, RailwayBlue40.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = RailwayBlue40,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Návěsti a zabezpečení",
                                    color = RailwayBlue40,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    examQuestions.forEachIndexed { qIdx, question ->
                        val selectedOpt = selectedAnswers[question.id]
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedOpt != null) RailwayBlue40.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selectedOpt != null) RailwayBlue40 else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Otázka ${qIdx + 1}: ${question.questionText}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                question.options.forEachIndexed { optIndex, optionText ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                    ) {
                                        RadioButton(
                                            selected = selectedOpt == optIndex,
                                            onClick = {
                                                selectedAnswers[question.id] = optIndex
                                                errorMessage = null
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = optionText,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Error Message
                    errorMessage?.let {
                        Surface(
                            color = SignalRed.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = SignalRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = it,
                                    color = SignalRed,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                // Bottom submission action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (candidateCount == 1) "Poplatek zkoušky a školení:"
                            else "Celkem za $candidateCount× kandidátů:",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${numberFormat.format(totalFee)} Kč",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (currentMoney >= totalFee) SignalGreen else SignalRed
                            )
                        )
                    }

                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                errorMessage = "Zadejte prosím jméno a příjmení kandidáta!"
                                return@Button
                            }
                            if (!ageConfirmed || !medicalConfirmed || !psychConfirmed || !educationConfirmed) {
                                errorMessage = "Všechny zákonné předpoklady způsobilosti musí být potvrzeny!"
                                return@Button
                            }

                            for (q in examQuestions) {
                                val ans = selectedAnswers[q.id]
                                if (ans == null) {
                                    errorMessage = "Zodpovězte prosím všechny otázky zkoušky D1!"
                                    return@Button
                                }
                                if (ans != q.correctIndex) {
                                    errorMessage = "Nesprávná odpověď u otázky: „${q.questionText}“. ${q.explanation}"
                                    return@Button
                                }
                            }

                            if (currentMoney < totalFee) {
                                errorMessage = "Nedostatek financí na úhradu poplatku (${numberFormat.format(totalFee)} Kč)!"
                                return@Button
                            }

                            onSubmitApplication(
                                DriverLicenseApplication(
                                    applicantName = name.trim(),
                                    ageOver20 = ageConfirmed,
                                    medicalCheckPassed = medicalConfirmed,
                                    psychologicalExamPassed = psychConfirmed,
                                    technicalEducation = educationConfirmed,
                                    answeredQuestions = selectedAnswers.toMap(),
                                    qualifiedTractions = selectedTractions,
                                    hasEtcsQualification = etcsQualified,
                                    extraNames = extraNames.take((candidateCount - 1).coerceAtLeast(0)),
                                    trainingFeePerDriver = feePerDriver
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("submit_driver_license_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (candidateCount == 1) "Vydat licenci a přijmout" else "Přijmout ($candidateCount×)",
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, fontSize = 12.sp)
    }
}
