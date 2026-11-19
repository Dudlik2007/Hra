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
                                text = "Dopravce v osobní dopravě • Bez reklam a vlastních serverů",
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
                                text = "Vývojář neshromažďuje ani neprodává žádné osobní údaje a neprovozuje vlastní servery. Herní data jsou uložena lokálně v zařízení; komunikace se službami Google Play probíhá pouze pro volitelné Play Hry a kontrolu aktualizací.",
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
                        title = "1. Žádná vlastní registrace ani osobní údaje",
                        text = "Aplikace nevyžaduje registraci u vývojáře ani zadávání jména, e-mailu, telefonu či hesla. Vývojář neshromažďuje ani neukládá žádné vaše osobní identifikační údaje na vlastní servery."
                    )

                    PrivacySection(
                        icon = Icons.Default.DirectionsTransit,
                        title = "2. Název společnosti a doporučení pro hráče",
                        text = "Název své dopravní společnosti zadáváte při zahájení hry jako volný text. Důrazně doporučujeme používat fiktivní herní název (např. RegioBohemia s.r.o.) a nezadávat do něj své reálné osobní jméno ani žádné soukromé kontaktní údaje."
                    )

                    PrivacySection(
                        icon = Icons.Default.Storage,
                        title = "3. Lokální ukládání dat v zařízení (SharedPreferences)",
                        text = "Veškerý herní postup (název dopravce, finance, vozidla, personál, smlouvy, historie kol, statistiky a odemčené úspěchy v dopravce_game_prefs) i lokální historie nainstalovaných verzí aplikace (dopravce_version_prefs) se ukládají výhradně lokálně v zařízení přes SharedPreferences."
                    )

                    PrivacySection(
                        icon = Icons.Default.CloudQueue,
                        title = "4. Systémové zálohování operačním systémem Android",
                        text = "V závislosti na nastavení vašeho zařízení a vašeho Google účtu v systému Android může operační systém zahrnout data aplikace (soubory SharedPreferences) do své automatické systémové zálohy zařízení (Auto Backup) či přenosu dat do nového telefonu. Toto zálohování zajišťuje a řídí přímo systém Android, nikoliv servery vývojáře."
                    )

                    PrivacySection(
                        icon = Icons.Default.Block,
                        title = "5. Hra bez reklam, analytiky a sledování",
                        text = "Hra je zcela bez reklam (Ad-Free). Neobsahuje žádná reklamní SDK, reklamní bannery, behaviorální analytiku ani měřicí kódy pro sledování chování napříč aplikacemi. Neshromažďujeme reklamní ID (GAID) ani hardwarové identifikátory zařízení."
                    )

                    PrivacySection(
                        icon = Icons.Default.Security,
                        title = "6. Systémová oprávnění zařízení",
                        text = "Aplikace nevyžaduje žádná nebezpečná uživatelská oprávnění (Dangerous Runtime Permissions) – nepřistupuje k poloze (GPS), fotoaparátu, mikrofonu, kontaktům ani médiím v úložišti. Interní podpisové oprávnění AndroidX a dotazy na balíčky Služeb Google Play a Obchodu Play slouží výhradně pro vnitřní zabezpečení a funkce Google Play."
                    )

                    PrivacySection(
                        icon = Icons.Default.EmojiEvents,
                        title = "7. Google Play Hry (volitelné propojení)",
                        text = "Hra podporuje volitelné propojení se službou Google Play Hry (v2) pro synchronizaci ${com.example.dopravce.model.AchievementCatalog.allAchievements.size} úspěchů a zobrazení vaší herní přezdívky v UI. Přihlášení je zcela dobrovolné – bez něj hra funguje lokálně offline. Při přihlášení se zpracování údajů řídí Zásadami ochrany soukromí společnosti Google."
                    )

                    PrivacySection(
                        icon = Icons.Default.SystemUpdate,
                        title = "8. Sledování verzí a Google Play In-App Updates",
                        text = "Aplikace lokálně eviduje přehled nainstalovaných verzí a případné odložení upozornění na aktualizaci. Při spuštění či ruční kontrole se přes oficiální Google Play In-App Updates dotazuje místní služby Obchod Google Play na dostupnost novější verze, aniž by vývojáři předávala osobní údaje."
                    )

                    PrivacySection(
                        icon = Icons.Default.FamilyRestroom,
                        title = "9. Ochrana soukromí dětí",
                        text = "Hra je bezpečná a vhodná pro všechny věkové kategorie. Vývojář vědomě neshromažďuje žádné osobní údaje dětí mladších 13 (respektive 16) let; případné přihlášení k účtu Google Play Her u dětí podléhá nastavení rodičovského dohledu Google (Family Link)."
                    )

                    PrivacySection(
                        icon = Icons.Default.DeleteOutline,
                        title = "10. Nová hra vs. úplné odstranění dat",
                        text = "Založení „Nové hry“ resetuje aktivní kariéru (ponechává Síň slávy, historii verzí a nastavení menu). Trvalé smazání všech lokálních dat provedete v Nastavení Androidu → Aplikace → Dopravce → Úložiště → Vymazat data nebo odinstalací; data synchronizovaná v Play Hrách spravujete přímo v účtu Google."
                    )

                    PrivacySection(
                        icon = Icons.Default.MailOutline,
                        title = "11. Kontakt pro dotazy k ochraně soukromí",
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
