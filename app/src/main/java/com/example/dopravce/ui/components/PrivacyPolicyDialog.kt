package com.example.dopravce.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.RailwayBlue40
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SteelGray80

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
                .padding(vertical = 16.dp)
                .testTag("privacy_policy_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = SignalGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = SignalGreen,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Zásady ochrany soukromí",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "Dopravce • Google Play certifikace",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("privacy_policy_close_icon")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Zavřít")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Summary Banner
                    Surface(
                        color = SignalGreen.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SignalGreen.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SignalGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Aplikace neshromažďuje ani neprodává žádné osobní údaje. Hra běží primárně lokálně s volitelnou synchronizací úspěchů přes Google Play Games.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    PrivacySection(
                        icon = Icons.Default.PersonOff,
                        title = "1. Žádné osobní identifikační údaje",
                        text = "Aplikace nevyžaduje žádnou registraci u vývojáře. Neshromažďujeme vaše jméno, e-mail, telefonní číslo, datum narození ani žádné jiné soukromé identifikační údaje."
                    )

                    PrivacySection(
                        icon = Icons.Default.LocationOff,
                        title = "2. Žádný přístup k poloze ani senzorům",
                        text = "Aplikace nepřistupuje ke GPS poloze, fotoaparátu, mikrofonu, kontaktům ani k médiím v zařízení. Všechny železniční tratě v ČR jsou součástí fiktivního herního katalogu."
                    )

                    PrivacySection(
                        icon = Icons.Default.Storage,
                        title = "3. Lokální ukládání herního postupu",
                        text = "Herní stav (název dopravce, vlaky, finance, personál a tratě) je bezpečně uložen v chráněném interním úložišti (SharedPreferences) výhradně na vašem zařízení. Žádná herní data se nepřenášejí na externí servery vývojáře."
                    )

                    PrivacySection(
                        icon = Icons.Default.EmojiEvents,
                        title = "4. Volitelné Google Play Games Services",
                        text = "Aplikace obsahuje volitelnou integraci Google Play Games pro synchronizaci herních úspěchů (achievementů). Autentizace a správa herního profilu probíhá přímo přes systémové rozhraní Google. Vývojář nemá přístup k vašemu Google účtu ani heslům. Pokud Play Games nepoužíváte, systém úspěchů funguje plně offline."
                    )

                    PrivacySection(
                        icon = Icons.Default.Block,
                        title = "5. Hra bez reklam a sledování",
                        text = "Aplikace neobsahuje žádné reklamní SDK třetích stran, reklamní bannery ani analytické nástroje sledující chování uživatelů napříč aplikacemi."
                    )

                    PrivacySection(
                        icon = Icons.Default.FamilyRestroom,
                        title = "6. Ochrana soukromí dětí (COPPA & GDPR)",
                        text = "Hra je bezpečná a vhodná pro uživatele všech věkových kategorií včetně dětí. Vědomě neshromažďujeme žádné údaje dětí mladších 13 (respektive 16) let."
                    )

                    PrivacySection(
                        icon = Icons.Default.DeleteOutline,
                        title = "7. Správa a okamžitý výmaz dat",
                        text = "Uživatel má nad daty absolutní kontrolu. Veškerá lokální data můžete kdykoliv trvale smazat zahájením nové hry v aplikaci, smazáním dat v systémovém nastavení Androidu nebo odinstalováním aplikace."
                    )

                    PrivacySection(
                        icon = Icons.Default.MailOutline,
                        title = "8. Kontakt pro dotazy k ochraně soukromí",
                        text = "V případě jakýchkoli dotazů nás můžete kontaktovat na e-mailu: privacy@dopravce-app.cz nebo prostřednictvím vývojářského profilu v Google Play."
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom confirmation button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = RailwayBlue40),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_policy_confirm_button")
                ) {
                    Icon(Icons.Default.Done, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rozumím, pokračovat do hry", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PrivacySection(
    icon: ImageVector,
    title: String,
    text: String
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RailwayBlue40,
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    lineHeight = 16.sp
                )
            }
        }
    }
}
