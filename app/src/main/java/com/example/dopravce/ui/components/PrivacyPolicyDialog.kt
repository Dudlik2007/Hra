package com.example.dopravce.ui.components

import androidx.compose.foundation.BorderStroke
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
import com.example.ui.theme.*

/**
 * Informational dialog explaining data privacy, local storage, and Android backup handling.
 * Complies with Google Play Developer Program Policies (transparency, no false claims).
 */
@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(Spacing.lg),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(DispatchDimensions.BorderThin, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .padding(vertical = Spacing.md)
                .testTag("privacy_policy_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.lg)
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
                            color = DispatchStatusPositive.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(Spacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = DispatchStatusPositive,
                                modifier = Modifier
                                    .padding(Spacing.sm)
                                    .size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(Spacing.md))
                        Column {
                            Text(
                                text = "Zásady ochrany soukromí",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "Dopravce v osobní dopravě • Lokální offline hra",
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

                Spacer(modifier = Modifier.height(Spacing.md))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    // Summary Banner
                    Surface(
                        color = DispatchStatusPositive.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(Spacing.sm),
                        border = BorderStroke(DispatchDimensions.BorderThin, DispatchStatusPositive.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(Spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = DispatchStatusPositive,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Text(
                                text = "Aplikace neshromažďuje ani neprodává žádné osobní údaje. Hra běží 100% offline, nemá žádný vlastní server a herní data sama nikam neodesílá.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    PrivacySection(
                        icon = Icons.Default.PersonOff,
                        title = "1. Žádná registrace ani osobní údaje",
                        text = "Aplikace nevyžaduje žádnou registraci, uživatelský účet ani přihlašování. Vývojář neshromažďuje ani nezpracovává vaše jméno, příjmení, e-mailovou adresu, telefonní číslo, hesla ani žádné jiné osobní identifikační údaje."
                    )

                    PrivacySection(
                        icon = Icons.Default.DirectionsTransit,
                        title = "2. Název společnosti a doporučení pro hráče",
                        text = "Název své dopravní společnosti zadáváte při zahájení hry jako volný text. Důrazně doporučujeme používat fiktivní herní název (např. RegioBohemia s.r.o.) a nezadávat do něj své reálné osobní jméno ani žádné soukromé kontaktní údaje."
                    )

                    PrivacySection(
                        icon = Icons.Default.Storage,
                        title = "3. Lokální ukládání dat v zařízení (SharedPreferences)",
                        text = "Veškerý herní postup (název dopravce, stav financí, pořízená vozidla, personál, aktivní smlouvy, historie kol, statistiky a odemčené úspěchy) se ukládá výhradně lokálně ve vašem zařízení prostřednictvím systémového úložiště SharedPreferences. Aplikace neprovozuje žádný server ani cloudovou databázi a herní data sama nikam neodesílá."
                    )

                    PrivacySection(
                        icon = Icons.Default.CloudQueue,
                        title = "4. Systémové zálohování operačním systémem Android",
                        text = "V závislosti na nastavení vašeho zařízení a vašeho Google účtu v systému Android může operační systém zahrnout data aplikace (soubory SharedPreferences) do své automatické systémové zálohy zařízení (Auto Backup) či přenosu dat do nového telefonu. Toto zálohování zajišťuje a řídí přímo systém Android, nikoliv vlastní servery vývojáře."
                    )

                    PrivacySection(
                        icon = Icons.Default.Block,
                        title = "5. Hra bez reklam, analytiky a sledování",
                        text = "Hra je zcela bez reklam (Ad-Free). Neobsahuje žádná reklamní SDK, reklamní bannery, analytické nástroje ani měřicí kódy pro sledování chování uživatele napříč aplikacemi. Neshromažďujeme reklamní ID (GAID) ani identifikátory zařízení."
                    )

                    PrivacySection(
                        icon = Icons.Default.Security,
                        title = "6. Systémová oprávnění zařízení",
                        text = "Aplikace nevyžaduje žádná běžná uživatelská oprávnění (tzv. Dangerous Runtime Permissions) – nepřistupuje k poloze (GPS), fotoaparátu, mikrofonu, kontaktům ani k médiím v úložišti. Případná technická podpisová oprávnění systému Android slouží pouze vnitřní bezpečnostní ochraně komponent a nevyžadují souhlas uživatele."
                    )

                    PrivacySection(
                        icon = Icons.Default.EmojiEvents,
                        title = "7. Google Play Games (volitelné propojení)",
                        text = "Hra podporuje volitelné propojení se službou Google Play Hry pro synchronizaci odemčených úspěchů a trofejí. Přihlášení je zcela dobrovolné – pokud se nepřihlásíte nebo není služba nakonfigurována, hra i všech ${com.example.dopravce.model.AchievementCatalog.allAchievements.size} úspěchů fungují 100% lokálně bez odesílání dat."
                    )

                    PrivacySection(
                        icon = Icons.Default.FamilyRestroom,
                        title = "8. Ochrana soukromí dětí",
                        text = "Hra je bezpečná a vhodná pro všechny věkové kategorie včetně dětí. Vzhledem k plně offline fungování a absenci jakéhokoliv sběru dat vědomě neshromažďujeme žádné osobní údaje dětí mladších 13 (respektive 16) let."
                    )

                    PrivacySection(
                        icon = Icons.Default.DeleteOutline,
                        title = "9. Nová hra vs. úplné odstranění dat",
                        text = "Založení „Nové hry“ v aplikaci resetuje aktivní herní kariéru a uloženou pozici (ponechává Síň slávy a nastavení zobrazení menu). Pokud chcete trvale a kompletně odstranit veškerá data aplikace včetně Síně slávy, můžete tak učinit v nastavení systému Android (Nastavení → Aplikace → Dopravce → Úložiště → Vymazat data) nebo odinstalováním aplikace ze zařízení."
                    )

                    PrivacySection(
                        icon = Icons.Default.MailOutline,
                        title = "10. Kontakt pro dotazy k ochraně soukromí",
                        text = "V případě dotazů nebo podnětů k ochraně soukromí nás můžete kontaktovat na e-mailové adrese: minibrzda@googlegroups.com nebo prostřednictvím vývojářského profilu v obchodě Google Play."
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.md))

                // Bottom confirmation button
                DispatchButton(
                    onClick = onDismiss,
                    icon = Icons.Default.Done,
                    testTag = "privacy_policy_confirm_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Rozumím",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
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
    DispatchCard(
        shape = RoundedCornerShape(Spacing.sm),
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        contentPadding = PaddingValues(Spacing.md),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    lineHeight = 16.5.sp
                )
            }
        }
    }
}
