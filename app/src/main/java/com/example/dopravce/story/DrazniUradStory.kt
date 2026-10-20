package com.example.dopravce.story

data class StoryDialogNode(
    val id: String,
    val speaker: String,
    val speakerTitle: String,
    val dialogueText: String,
    val options: List<StoryDialogOption>,
    val documentSnippetTitle: String? = null,
    val documentSnippetText: String? = null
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
    val isCorrectQuizAnswer: Boolean? = null
)

object DrazniUradScript {

    val nodes = mapOf(
        "entry" to StoryDialogNode(
            id = "entry",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu, odbor licencí a bezpečnosti",
            dialogueText = "Dobrý den. Vítejte na Drážním úřadě v Praze na Wilsonově ulici. Vidím ve spisu, že si zakládáte nového nezávislého železničního dopravce. Máte základní kapitál 1 000 000 Kč a dva motoráky řady 810 v depu. To je pěkný začátek! Ale na koleje vás bez řádných papírů pustit nemohu. Co potřebujeme vyřídit nejdříve?",
            options = listOf(
                StoryDialogOption(
                    text = "Dobrý den, pane rado! Chci podat žádost o Jednotné osvědčení o bezpečnosti (Single Safety Certificate).",
                    nextNodeId = "safety_cert_intro"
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
            dialogueText = "Zadržte, mladý příteli! Na dráze má všechno svůj přísný řád. Bezpečnost je vždy na prvním místě. Nejdříve musíte doložit schválený Systém zajišťování bezpečnosti (SMS) a získat Jednotné osvědčení o bezpečnosti podle evropské směrnice (EU) 2016/798. Teprve poté můžeme řešit samotnou licenci.",
            options = listOf(
                StoryDialogOption(
                    text = "Rozumím, pane rado. Pojďme tedy vyřídit Jednotné osvědčení o bezpečnosti.",
                    nextNodeId = "safety_cert_intro"
                )
            )
        ),

        "safety_cert_intro" to StoryDialogNode(
            id = "safety_cert_intro",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Tak je to správné. Zde mám formulář osvědčení o bezpečnosti (Single Safety Certificate). Abyste prokázal, že vaše společnost zvládá drážní legislativu, musíte v dokumentu správně identifikovat a potvrdit účel a rozsah vašeho železničního podniku. A k tomu samozřejmě uhradit zákonný správní poplatek 5 000 Kč do státní pokladny.",
            documentSnippetTitle = "Úřední formulář: Jednotné osvědčení o bezpečnosti (EU) 2016/798",
            documentSnippetText = "„Toto osvědčení potvrzuje schválení systému zajišťování bezpečnosti (SMS) železničního podniku... Druh operace: Osobní doprava, vyjma vysokorychlostních služeb. Oblast provozu: Dráha celostátní a regionální.“",
            options = listOf(
                StoryDialogOption(
                    text = "Potvrdit: Osobní doprava na celostátních a regionálních dráhách + uhradit poplatek 5 000 Kč",
                    nextNodeId = "safety_cert_success",
                    feeRequired = 5_000L,
                    grantsSafetyCert = true,
                    isCorrectQuizAnswer = true
                ),
                StoryDialogOption(
                    text = "Zvolit: Výhradně nákladní těžká doprava na vlečkách bez poplatku",
                    nextNodeId = "safety_cert_quiz_wrong",
                    isCorrectQuizAnswer = false
                )
            )
        ),

        "safety_cert_quiz_wrong" to StoryDialogNode(
            id = "safety_cert_quiz_wrong",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Kdepak! Vždyť zakládáte dopravce v OSOBNÍ dopravě a máte dva osobní motorové vozy 810! Nákladní vlečky s tím nemají co dělat. A správní poplatek 5 000 Kč je ze zákona povinný. Zkuste to prosím znovu a pořádně.",
            options = listOf(
                StoryDialogOption(
                    text = "Omlouvám se, překoukl jsem se. Zde je správné prohlášení a 5 000 Kč poplatek.",
                    nextNodeId = "safety_cert_success",
                    feeRequired = 5_000L,
                    grantsSafetyCert = true,
                    isCorrectQuizAnswer = true
                )
            )
        ),

        "safety_cert_success" to StoryDialogNode(
            id = "safety_cert_success",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Výborně! Razítko je na místě, poplatek 5 000 Kč zaúčtován. Tímto má vaše společnost platné Jednotné osvědčení o bezpečnosti (Single Safety Certificate). Nyní přistupme ke druhému kroku: k žádosti o Licenci k provozování drážní dopravy.",
            options = listOf(
                StoryDialogOption(
                    text = "Výborně! Co přesně je potřeba k vystavení licence?",
                    nextNodeId = "license_requirements"
                )
            )
        ),

        "license_requirements" to StoryDialogNode(
            id = "license_requirements",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "K vystavení licence potřebujeme: prokázání finanční způsobilosti (máte!), odbornou způsobilost odpovědného zástupce, správní poplatek 20 000 Kč a... no, dnes máme na úřadě opravdu náročný den a kávovar v kuchyňce zrovna vypověděl službu. Kdybyste náhodou měl po ruce šálek poctivé zrnkové kávy, papírování by šlo o poznání veseleji!",
            options = listOf(
                StoryDialogOption(
                    text = "Mám tu balíček prémiové kávy přímo pro vás a 20 000 Kč na správní poplatek!",
                    nextNodeId = "license_success_with_coffee",
                    feeRequired = 20_000L,
                    consumesCoffee = true,
                    grantsLicense = true
                ),
                StoryDialogOption(
                    text = "Zaplatím pouze zákonný poplatek 20 000 Kč bez občerstvení.",
                    nextNodeId = "license_success_plain",
                    feeRequired = 20_000L,
                    grantsLicense = true
                )
            )
        ),

        "license_success_with_coffee" to StoryDialogNode(
            id = "license_success_with_coffee",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Vy jste hotový poklad! Ta káva voní až na chodbu. Zde je vaše oficiální Licence k provozování drážní dopravy v ČR. A protože máte osvědčení i licenci kompletní, Drážní úřad a kraj vám okamžitě přidělují první pilotní linku osobní dopravy: Trať 162 Rakovník – Kralovice u Rakovníka!",
            options = listOf(
                StoryDialogOption(
                    text = "Děkuji mockrát, pane rado! Jdeme hned nasadit naše motoráky 810 na trať!",
                    nextNodeId = "starter_route_assigned",
                    completesRound0 = true
                )
            )
        ),

        "license_success_plain" to StoryDialogNode(
            id = "license_success_plain",
            speaker = "Ing. Jaroslav Votruba",
            speakerTitle = "Vrchní rada Drážního úřadu",
            dialogueText = "Nuže, formální podmínky byly splněny. Poplatek 20 000 Kč byl připsán. Zde je vaše Licence k provozování drážní dopravy. Dle pravidel vám přidělujeme pilotní linku pro nováčky: Trať 162 Rakovník – Kralovice u Rakovníka.",
            options = listOf(
                StoryDialogOption(
                    text = "Děkuji, pane rado. Vyrážíme do provozu!",
                    nextNodeId = "starter_route_assigned",
                    completesRound0 = true
                )
            )
        ),

        "starter_route_assigned" to StoryDialogNode(
            id = "starter_route_assigned",
            speaker = "Dispečink společnosti",
            speakerTitle = "Váš provozní dispečer",
            dialogueText = "Všechna povolení máme v kapse! Oba naše motorové vozy 810 jsou připravené v depu v Rakovníku. Trať 162 měří 27 km a budeme jezdit 4 spoje denně. Spolehlivost motoráků 810 je cca 70 %, takže buďme ve střehu. Vyrazme na první jízdu a vyhodnoťme Kolo 0!",
            options = listOf(
                StoryDialogOption(
                    text = "Vypravit vlaky na Trať 162 a zahájit provoz!",
                    nextNodeId = "completed"
                )
            )
        )
    )

    fun getNode(id: String): StoryDialogNode =
        nodes[id] ?: nodes["entry"]!!
}
