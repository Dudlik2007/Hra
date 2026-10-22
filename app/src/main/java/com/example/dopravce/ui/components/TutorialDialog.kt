package com.example.dopravce.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*

data class TutorialStep(
    val stepNumber: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color,
    val description: String,
    val keyPoints: List<Pair<String, String>>,
    val proTip: String
)

@Composable
fun TutorialDialog(
    onDismiss: () -> Unit
) {
    var currentStepIndex by remember { mutableStateOf(0) }

    val steps = remember {
        listOf(
            TutorialStep(
                stepNumber = 1,
                title = "Drážní úřad a Kolo 0",
                subtitle = "Založení společnosti a získání licencí",
                icon = Icons.Default.AccountBalance,
                iconTint = Color(0xFF334155),
                iconBg = Color(0xFF334155).copy(alpha = 0.15f),
                description = "Každý nový železniční dopravce v ČR musí nejprve splnit zákonné podmínky stanovené Drážním úřadem.",
                keyPoints = listOf(
                    "JOB (Osvědčení o bezpečnosti)" to "Základní předpoklad pro vstup na železniční síť Správy železnic.",
                    "Licence k provozování dopravy" to "Umožňuje ucházet se o krajské smlouvy a provozovat osobní vlaky.",
                    "Kolo 0" to "Úvodní příběhové kolo, kde vyřídíte veškeré formality bez časového tlaku."
                ),
                proTip = "Pan rada má rád dobrou kávu – přinesená káva vám může ušetřit správní poplatky!"
            ),
            TutorialStep(
                stepNumber = 2,
                title = "Vozové depo a soupravy",
                subtitle = "Nákup, řazení vozů a modernizace",
                icon = Icons.Default.DirectionsTransit,
                iconTint = RailwayBlue40,
                iconBg = RailwayBlue40.copy(alpha = 0.15f),
                description = "V Depu pořizujete a spravujete vozový park – od legendárních motoráků až po moderní jednotky a lokomotivy.",
                keyPoints = listOf(
                    "Motoráky & Jednotky" to "Osvědčená řada 810 do začátku, nízkopodlažní Regionova i moderní RegioPanter.",
                    "Přípojné a osobní vozy" to "K motorákům i lokomotivám můžete připojit vozy Btax či Bdmtee pro zvýšení kapacity.",
                    "Dovybavení ETCS a Wi-Fi" to "Zabezpečovač ETCS L2 otevírá koridory Ex, palubní Wi-Fi zvyšuje tržby a spokojenost."
                ),
                proTip = "Pravidelně kontrolujte technický stav souprav a provádějte údržbu, abyste předešli poruchám na trati."
            ),
            TutorialStep(
                stepNumber = 3,
                title = "Čety a personál",
                subtitle = "Strojvedoucí, vlakvedoucí a průvodčí",
                icon = Icons.Default.Group,
                iconTint = Color(0xFF7C3AED),
                iconBg = Color(0xFF7C3AED).copy(alpha = 0.15f),
                description = "Vlak bez kvalifikovaného personálu nemůže vyjet na trať. Sestavte spolehlivé provozní čety.",
                keyPoints = listOf(
                    "Strojvedoucí s licencí" to "Každá vypravená souprava musí mít přiděleného certifikovaného strojvedoucího.",
                    "Vlakvedoucí a průvodčí" to "U delších a vícevagonových souprav předpisy vyžadují doprovodnou vlakovou četu.",
                    "Spokojenost personálu" to "Zkušení zaměstnanci snižují riziko zpoždění a zvyšují hodnocení dopravce."
                ),
                proTip = "Průvodčí na palubě kontrolují jízdenky a výrazně zvyšují výběr jízdného od cestujících."
            ),
            TutorialStep(
                stepNumber = 4,
                title = "Linky a výběrová řízení",
                subtitle = "Příměstské, rychlíky a expresní koridory",
                icon = Icons.Default.AltRoute,
                iconTint = Color(0xFF059669),
                iconBg = Color(0xFF059669).copy(alpha = 0.15f),
                description = "V sekci Linky soutěžíte o krajské a celostátní smlouvy na obsluhu železničních tratí v celé České republice.",
                keyPoints = listOf(
                    "Kategorie tratí" to "S – příměstské a lokálky, R – krajské rychlíky, Ex – páteřní dálkové expresy.",
                    "Výhradní provoz ETCS" to "Expresní tratě (Ex1–Ex7) a páteřní koridory vyžadují vlaky s aktivním ETCS L2.",
                    "Přiřazení souprav" to "Ujistěte se, že kapacita přiřazených vozů odpovídá poptávce cestujících."
                ),
                proTip = "K dispozici máte filtr podle kategorií a vyhledávací pole pro rychlé nalezení oblíbených tratí."
            ),
            TutorialStep(
                stepNumber = 5,
                title = "Dispečink, palivo a Liga ČR",
                subtitle = "Odjezd kola, vyúčtování a cesta na vrchol",
                icon = Icons.Default.EmojiEvents,
                iconTint = Color(0xFFEAB308),
                iconBg = Color(0xFFEAB308).copy(alpha = 0.15f),
                description = "Dispečink je vaše řídicí centrum. Zde sledujete připravenost spojů a pouštíte simulaci jednotlivých kol.",
                keyPoints = listOf(
                    "Předodjezdový semafor" to "Zelená světla potvrzují, že máte licenci, obsazené vlaky a dostatek paliva.",
                    "Nákup nafty & elektřiny" to "Pohonné hmoty nakupujte v sekci Finance před stisknutím tlačítka Odjet kolo.",
                    "Liga českých dopravců" to "Soutěžte s konkurencí o nejvyšší skóre a zapište se do Síně slávy!"
                ),
                proTip = "Po dokončení kampaně můžete pokračovat v Nekonečném režimu (Endless Mode) bez limitu kol."
            )
        )
    }

    val currentStep = steps[currentStepIndex]
    val isLastStep = currentStepIndex == steps.size - 1

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
                .padding(vertical = 16.dp)
                .testTag("tutorial_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header: Indicator and Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = currentStep.iconBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = currentStep.icon,
                                contentDescription = null,
                                tint = currentStep.iconTint,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Průvodce hrou",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Krok ${currentStep.stepNumber} z ${steps.size}",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("tutorial_close_icon")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Zavřít průvodce")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Step Progress Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.forEachIndexed { index, _ ->
                        val isSelected = index == currentStepIndex
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (isSelected) 24.dp else 8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isSelected) currentStep.iconTint else MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Title Card
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = currentStep.iconBg.copy(alpha = 0.5f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, currentStep.iconTint.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = currentStep.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = currentStep.subtitle,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = currentStep.description,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Key Points Section
                    Text(
                        text = "Klíčové principy:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )

                    currentStep.keyPoints.forEach { (label, desc) ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = currentStep.iconTint,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(top = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = desc,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    // Pro Tip Card
                    Surface(
                        color = SignalAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SignalAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Rada dispečera:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = SignalAmber
                                )
                                Text(
                                    text = currentStep.proTip,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Navigation Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text("Přeskočit", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (currentStepIndex > 0) {
                            OutlinedButton(
                                onClick = { currentStepIndex-- },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Zpět")
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastStep) {
                                    onDismiss()
                                } else {
                                    currentStepIndex++
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = currentStep.iconTint),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("tutorial_next_button")
                        ) {
                            Text(
                                text = if (isLastStep) "Začít hrát! (Hotovo)" else "Další krok",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (isLastStep) Icons.Default.Check else Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
