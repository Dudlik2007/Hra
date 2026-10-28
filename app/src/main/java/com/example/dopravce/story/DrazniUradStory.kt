package com.example.dopravce.story

data class StoryDialogNode(
    val id: String,
    val speaker: String,
    val speakerTitle: String,
    val dialogueText: String,
    val options: List<StoryDialogOption>,
    val documentSnippetTitle: String? = null,
    val documentSnippetText: String? = null,
    val isJobFormStep: Boolean = false,
    val isLicenseStep: Boolean = false
)

data class StoryDialogOption(
    val text: String,
    val nextNodeId: String,
    val feeRequired: Long = 0,
    val requiresCoffee: Boolean = false,
    val consumesCoffee: Boolean = false,
    val grantsSafetyCert: Boolean = false,
    val grantsLicense: Boolean = false,
    val completesRound0: Boolean = false,
    val isWait20Seconds: Boolean = false,
    val isCorrectQuizAnswer: Boolean? = null
)

object DrazniUradScript {

    val nodes = mapOf(
        "entry" to StoryDialogNode(
            id = "entry",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu, odbor licencí a bezpečnosti",
            dialogueText = "Dobrý den. Vítejte na Drážním úřadě v Praze na Wilsonově ulici. Vidím ve spisu, že zakládáte nového nezávislého železničního dopravce. Začínáte s čistým štítem a základním kapitálem 1 500 000 Kč na účtu. Žádné darované vlaky ani přidělené linky od státu nečekejte – vše si na trhu musíte zařídit a vybudovat sami! Ale nejdříve musíme vyřídit zákonná oprávnění. Co potřebujeme vyřídit jako první?",
            options = listOf(
                StoryDialogOption(
                    text = "Dobrý den, pane rado! Chci podat žádost a vyplnit formulář Jednotného osvědčení o bezpečnosti (JOB).",
                    nextNodeId = "safety_cert_form"
                ),
                StoryDialogOption(
                    text = "Rovnou bych chtěl Licenci k provozování drážní dopravy, ať můžeme jezdit.",
                    nextNodeId = "license_first_warning"
                )
            )
        ),

        "license_first_warning" to StoryDialogNode(
            id = "license_first_warning",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Zadržte, mladý příteli! Na železnici má všechno svůj přísný zákonný řád. Bezpečnost provozu je vždy na prvním místě. Nejdříve musíte doložit Jednotné osvědčení o bezpečnosti (JOB) podle evropské směrnice (EU) 2016/798 a prokázat finanční způsobilost na 1 rok. Teprve poté můžeme vystavit Licenci.",
            options = listOf(
                StoryDialogOption(
                    text = "Rozumím, pane rado. Přejděme k vyplnění formuláře Jednotného osvědčení o bezpečnosti (JOB).",
                    nextNodeId = "safety_cert_form"
                )
            )
        ),

        "safety_cert_form" to StoryDialogNode(
            id = "safety_cert_form",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Zde máte úřední tiskopis žádosti o JOB. Vyplňte prosím identifikační údaje společnosti, sídlo a odpovědného zástupce. Klíčové je čestné prohlášení o finanční schopnosti zajistit provoz minimálně na jeden rok a zaplacení správního poplatku 5 000 Kč.",
            documentSnippetTitle = "Úřední formulář: Jednotné osvědčení o bezpečnosti (JOB) – (EU) 2016/798",
            documentSnippetText = "„Toto osvědčení (JOB) potvrzuje schválení systému zajišťování bezpečnosti železničního podniku v osobní dopravě na celostátních a regionálních dráhách ČR.“",
            isJobFormStep = true,
            options = listOf(
                StoryDialogOption(
                    text = "Podepsat a odeslat žádost o JOB + poplatek 5 000 Kč",
                    nextNodeId = "safety_cert_success",
                    feeRequired = 5_000L,
                    grantsSafetyCert = true
                )
            )
        ),

        "safety_cert_success" to StoryDialogNode(
            id = "safety_cert_success",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Výborně! Formulář JOB je bezchybný, finanční schopnost na 1 rok doložena, poplatek 5 000 Kč zaúčtován. Drážní úřad tímto vydává vaší společnosti platné Jednotné osvědčení o bezpečnosti (JOB)! Nyní přistupme ke druhému kroku: k žádosti o Licenci k provozování drážní dopravy.",
            options = listOf(
                StoryDialogOption(
                    text = "Výborně! Jaké jsou náležitosti pro vystavení Licence?",
                    nextNodeId = "license_requirements"
                )
            )
        ),

        "license_requirements" to StoryDialogNode(
            id = "license_requirements",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "K licenci potřebujeme: správní poplatek 20 000 Kč a schválení žádosti. Dnes máme na úřadě opravdu náročný den a v kuchyňce zrovna došla káva. Kdybyste pro mě měl balíček poctivé výběrové zrnkové kávy, orazítkuji to bleskově bez jediného zdržení! Bez kávy si však budete muset počkat zákonnou úřední lhůtu v čekárně (20 sekund).",
            isLicenseStep = true,
            options = listOf(
                StoryDialogOption(
                    text = "Předat balíček výběrové kávy panu radovi + poplatek 20 000 Kč (okamžité vyřízení!)",
                    nextNodeId = "license_success_with_coffee",
                    feeRequired = 20_000L,
                    consumesCoffee = true,
                    requiresCoffee = true,
                    grantsLicense = true,
                    isWait20Seconds = false
                ),
                StoryDialogOption(
                    text = "Podat bez občerstvení pouze se zákonným poplatkem 20 000 Kč (úřední čekání 20 s)",
                    nextNodeId = "license_success_plain",
                    feeRequired = 20_000L,
                    grantsLicense = true,
                    isWait20Seconds = true
                )
            )
        ),

        "license_success_with_coffee" to StoryDialogNode(
            id = "license_success_with_coffee",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Vy jste hotový poklad! Ta výběrová káva voní až na chodbu. Zde je vaše oficiální Licence k provozování drážní dopravy v ČR, vyřízená okamžitě bez čekání! Máte osvědčení JOB i licenci kompletní. Nyní zamiřte do Depa nebo Bazaru pořídit první vozidla, najměte personál a získejte v krajských tendrech svou první linku!",
            options = listOf(
                StoryDialogOption(
                    text = "Děkuji mockrát, pane rado! Jdeme zahájit budování naší železniční firmy!",
                    nextNodeId = "completed",
                    completesRound0 = true
                )
            )
        ),

        "license_success_plain" to StoryDialogNode(
            id = "license_success_plain",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Tak, po 20 sekundách v kartotéce jsem našel pečetidlo a vše je podepsáno. Poplatek 20 000 Kč byl připsán do státního rozpočtu. Zde je vaše platná Licence k provozování drážní dopravy v ČR. Nyní zamiřte do Depa či Bazaru, najměte personál a vyhrajte v soutěžích první trať!",
            options = listOf(
                StoryDialogOption(
                    text = "Děkuji, pane rado. Vyrážíme budovat dopravce od nuly!",
                    nextNodeId = "completed",
                    completesRound0 = true
                )
            )
        )
    )

    fun getNode(id: String): StoryDialogNode =
        nodes[id] ?: nodes["entry"]!!
}
