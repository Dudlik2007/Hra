package com.example.dopravce.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.dopravce.model.D1QuestionBank
import com.example.dopravce.model.DriverLicenseApplication
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverLicenseDialog(
    currentMoney: Long,
    onDismiss: () -> Unit,
    onSubmitApplication: (DriverLicenseApplication) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var ageConfirmed by remember { mutableStateOf(true) }
    var medicalConfirmed by remember { mutableStateOf(true) }
    var psychConfirmed by remember { mutableStateOf(true) }
    var educationConfirmed by remember { mutableStateOf(true) }

    // Select 3 random questions from SŽ D1 regulations bank
    val examQuestions = remember { D1QuestionBank.getRandomQuestions(3) }
    val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val fee = 15_000L
    val numberFormat = NumberFormat.getNumberInstance(Locale("cs", "CZ"))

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
                    // Section 1: Candidate Info
                    Text("1. Osobní údaje kandidáta", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorMessage = null },
                        label = { Text("Jméno a příjmení žadatele") },
                        placeholder = { Text("např. Tomáš Král") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("driver_name_input")
                    )

                    // Section 2: Legal Qualifications
                    Text("2. Zákonné předpoklady a způsobilost", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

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

                    // Section 3: D1 Regulations Exam Quiz (Expanded 3 questions)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "3. Zkouška z předpisu SŽ D1 (${examQuestions.size} otázky)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Surface(
                            color = RailwayBlue40.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, RailwayBlue40.copy(alpha = 0.45f))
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
                            border = androidx.compose.foundation.BorderStroke(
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
                            border = androidx.compose.foundation.BorderStroke(1.dp, SignalRed.copy(alpha = 0.5f)),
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
                        Text("Správní poplatek zkoušky:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${numberFormat.format(fee)} Kč",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (currentMoney >= fee) SignalGreen else SignalRed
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

                            // Check all questions answered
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

                            if (currentMoney < fee) {
                                errorMessage = "Nedostatek financí na úhradu poplatku zkoušky (${numberFormat.format(fee)} Kč)!"
                                return@Button
                            }

                            onSubmitApplication(
                                DriverLicenseApplication(
                                    applicantName = name.trim(),
                                    ageOver20 = ageConfirmed,
                                    medicalCheckPassed = medicalConfirmed,
                                    psychologicalExamPassed = psychConfirmed,
                                    technicalEducation = educationConfirmed,
                                    answeredQuestions = selectedAnswers.toMap()
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SignalAmber),
                        modifier = Modifier.testTag("submit_driver_license_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Vydat licenci a přijmout", fontWeight = FontWeight.Bold, color = Color.Black)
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
