package com.example.dopravce.model

import kotlin.random.Random

data class EventOption(
    val optionTitle: String,
    val description: String,
    val moneyChange: Long,
    val reputationChange: Int,
    val satisfactionChange: Int,
    val resultStoryText: String,
    val minigameType: MinigameType? = null,
    val failureOutcome: EventOutcome? = null
) {
    fun resolveOutcome(minigameSucceeded: Boolean): EventOutcome {
        return if (minigameType != null && !minigameSucceeded && failureOutcome != null) {
            failureOutcome
        } else {
            EventOutcome(
                moneyChange = moneyChange,
                reputationChange = reputationChange,
                satisfactionChange = satisfactionChange,
                resultStoryText = resultStoryText
            )
        }
    }
}

enum class EventCategory(val displayName: String) {
    TECHNICAL("Technická závada"),
    INFRASTRUCTURE("Infrastruktura"),
    ECONOMY("Ekonomika"),
    PASSENGERS("Cestující a přeprava"),
    PERSONNEL("Personál a kontrola"),
    CONTRACTS("Smlouvy a objednatelé")
}

data class GameEvent(
    val id: String,
    val title: String,
    val situation: String,
    val location: String,
    val affectedRouteId: String? = null,
    val severity: EventSeverity = EventSeverity.WARNING,
    val category: EventCategory = EventCategory.TECHNICAL,
    val minRound: Int = 1,
    val cooldownRounds: Int = 4,
    val probabilityWeight: Int = 10,
    val requiredTraction: TractionType? = null,
    val options: List<EventOption>
)

enum class EventSeverity {
    INFO,
    WARNING,
    CRITICAL
}

object EventCatalog {

    // 1. Porucha motorového vozu řady 810 (TECHNICAL)
    val EVENT_810_BREAKDOWN = GameEvent(
        id = "ev_810_breakdown",
        title = "Porucha motoru u Motorového vozu",
        situation = "Na trati došlo k přehřátí chladícího okruhu u motorového vozu. Vlak stojí v mezistaničním úseku s 35 cestujícími na palubě.",
        location = "Regionální trať S11 (úsek Pečky – Kouřim)",
        severity = EventSeverity.CRITICAL,
        category = EventCategory.TECHNICAL,
        minRound = 1,
        cooldownRounds = 4,
        probabilityWeight = 12,
        requiredTraction = TractionType.DIESEL,
        options = listOf(
            EventOption(
                optionTitle = "Operativně nasadit náhradní autobus (NAD)",
                description = "Zajistí okamžitý a bezpečný odvoz cestujících z trati a minimalizuje zpoždění.",
                moneyChange = -32_000L,
                reputationChange = +5,
                satisfactionChange = +3,
                resultStoryText = "Cestující ocenili pohotové zajištění moderního autobusu. Drážní inspekce udělila pochvalu za zvládnutí krizového plánu."
            ),
            EventOption(
                optionTitle = "Vyslat záložní motorák a provést odtah posunem",
                description = "Levná varianta bez objednání autobusů – vyžaduje zvládnutí posunové minihry v depu.",
                moneyChange = -6_000L,
                reputationChange = +4,
                satisfactionChange = +1,
                resultStoryText = "Posunová četa soupravu bleskově uvolnila a odtáhla bez blokace trati. Správa železnic pochválila koordinaci.",
                minigameType = MinigameType.SHUNTING_PUZZLE,
                failureOutcome = EventOutcome(
                    moneyChange = -34_000L,
                    reputationChange = -8,
                    satisfactionChange = -12,
                    resultStoryText = "Posun na obsazené koleji se zadrhl a trať zůstala zablokovaná. Správa železnic udělila sankci za mimořádné zpoždění."
                )
            ),
            EventOption(
                optionTitle = "Pokusit se o provizorní opravu na místě bez techniky z depa",
                description = "Bez okamžitých nákladů na techniku. Při neúspěchu však hrozí vysoká sankce Správy železnic za zablokování dopravní cesty a zpoždění.",
                moneyChange = -25_000L, // Pokuta SŽ za zpoždění a zablokování dopravní cesty
                reputationChange = -10,
                satisfactionChange = -15,
                resultStoryText = "Strojvedoucímu se motor nepodařilo zprovoznit. Vlak zablokoval trať na 95 minut a Správa železnic vám naúčtovala pokutu za zpoždění a zablokovanou dopravní cestu."
            )
        )
    )

    // 2. Spadlý strom na trati (INFRASTRUCTURE)
    val EVENT_TREE_ON_TRACK = GameEvent(
        id = "ev_tree_track",
        title = "Spadlý strom po noční bouřce",
        situation = "Silný noční vítr vyvrátil vzrostlý strom přes kolej. Provoz je dočasně zastaven, traťový mistr SŽ odhaduje zprůjezdnění na 3 hodiny.",
        location = "Posázavský pacifik",
        severity = EventSeverity.WARNING,
        category = EventCategory.INFRASTRUCTURE,
        minRound = 1,
        cooldownRounds = 4,
        probabilityWeight = 11,
        options = listOf(
            EventOption(
                optionTitle = "Zorganizovat kyvadlovou autobusovou dopravu",
                description = "Přenese cestující kolem neprůjezdného úseku a zachová návaznost na další spoje.",
                moneyChange = -28_000L,
                reputationChange = +6,
                satisfactionChange = +4,
                resultStoryText = "Koordinace s dispečinkem SŽ a autobusovými dopravci fungovala skvěle. Cestující chválili vaši operativnost."
            ),
            EventOption(
                optionTitle = "Odklonit vlaky přes sousední výhybkovou kolej",
                description = "Okamžité převedení dopravy přes uvolněné zhlaví pomocí stavění vlakové cesty (minihra).",
                moneyChange = -6_000L,
                reputationChange = +7,
                satisfactionChange = +3,
                resultStoryText = "Cesta přes výhybky byla postavena bez chyby a vlaky projely okolo místa nehody s minimálním zpožděním.",
                minigameType = MinigameType.SWITCH_ROUTING,
                failureOutcome = EventOutcome(
                    moneyChange = -36_000L,
                    reputationChange = -8,
                    satisfactionChange = -11,
                    resultStoryText = "Nepodařilo se včas uvolnit výhybky do bezpečné větve. Vlaky uvízly před vjezdem a kraj vyměřil sankci."
                )
            ),
            EventOption(
                optionTitle = "Odřeknout dotčené vlaky v neprůjezdném úseku",
                description = "Ušetříte provozní náklady, avšak přijdete o část dotace a rozzlobíte cestující.",
                moneyChange = -18_000L,
                reputationChange = -6,
                satisfactionChange = -9,
                resultStoryText = "Cestující museli čekat na otevření trati. Krajský koordinátor dopravy vyjádřil nespokojenost s výpadkem spojů."
            )
        )
    )

    // 3. Příval návštěvníků festivalu (PASSENGERS)
    val EVENT_FESTIVAL_RUSH = GameEvent(
        id = "ev_festival_rush",
        title = "Příval návštěvníků hudebního festivalu",
        situation = "V cílové stanici linky začíná velký letní hudební festival. Na nástupišti čekají stovky mladých lidí s batohy a stany.",
        location = "Krajská linka",
        severity = EventSeverity.INFO,
        category = EventCategory.PASSENGERS,
        minRound = 2,
        cooldownRounds = 5,
        probabilityWeight = 10,
        options = listOf(
            EventOption(
                optionTitle = "Sestavit a zapojit posilovou soupravu z dostupných vozů",
                description = "Sestavte v minihře kapacitní vlak přesně podle trakce – maximální tržby z festivalu.",
                moneyChange = +85_000L,
                reputationChange = +11,
                satisfactionChange = +9,
                resultStoryText = "Správně sestavená posilová souprava pojala všechny festivalové návštěvníky. Minibar a jízdenky vynesly rekordní zisk!",
                minigameType = MinigameType.TRAIN_COMPOSITION,
                failureOutcome = EventOutcome(
                    moneyChange = -14_000L,
                    reputationChange = -7,
                    satisfactionChange = -12,
                    resultStoryText = "Špatně sestavenou soupravu se nepodařilo včas vypravit. Davy na nástupišti uvízly a kraj uložil pokutu za selhání posily."
                )
            ),
            EventOption(
                optionTitle = "Vypravit mimořádný vložený spoj nad rámec grafikonu",
                description = "Odbaví nárazovou špičku samostatným vlakem. Zahrnuje poplatek SŽ za mimořádnou trasu.",
                moneyChange = +42_000L,
                reputationChange = +8,
                satisfactionChange = +6,
                resultStoryText = "Mimořádný spoj rozptýlil dav na nástupišti. Cestující ocenili flexibilitu a kraj vám zaslal pochvalu za operativní řízení."
            ),
            EventOption(
                optionTitle = "Ponechat standardní řazení bez posílení",
                description = "Vlak odjede zcela přeplněný a desítky lidí zůstanou na nástupišti.",
                moneyChange = +15_000L,
                reputationChange = -8,
                satisfactionChange = -14,
                resultStoryText = "Vlak byl nacpaný k prasknutí, cestující stáli i na toaletách. Na sociálních sítích se objevila videa přeplněného vlaku."
            )
        )
    )

    // 4. Přepadová kontrola Drážního úřadu (PERSONNEL)
    val EVENT_INSPECTION = GameEvent(
        id = "ev_inspection",
        title = "Přepadová kontrola Drážního úřadu",
        situation = "Inspektoři Drážního úřadu provádějí namátkovou revizi dodržování Jednotného osvědčení o bezpečnosti (SMS) a technického stavu vozidel.",
        location = "Domovská stanice",
        severity = EventSeverity.WARNING,
        category = EventCategory.PERSONNEL,
        minRound = 1,
        cooldownRounds = 5,
        probabilityWeight = 9,
        options = listOf(
            EventOption(
                optionTitle = "Předložit bezchybně vedené provozní deníky a revize",
                description = "Důsledná administrativa a pravidelná depní údržba se nyní vyplatí.",
                moneyChange = -5_000L, // Administrativní poplatek za úřední protokol
                reputationChange = +8,
                satisfactionChange = +2,
                resultStoryText = "Inspektor Votruba byl s dokumentací i technickým stavem soupravy nadmíru spokojen a pochválil vás v úředním protokolu."
            ),
            EventOption(
                optionTitle = "Požádat o odložení prověrky z důvodu zpoždění a vyžádat asistenci vedoucího depa",
                description = "Získáte čas na doplnění provozních záznamů za cenu drobného poplatku za opakovaný úkon.",
                moneyChange = -12_000L,
                reputationChange = +2,
                satisfactionChange = 0,
                resultStoryText = "Vedoucí depa doplnil chybějící revizní záznamy hasicích přístrojů. Kontrola proběhla bez sankce, ale inspektoři si zapsali výtku."
            ),
            EventOption(
                optionTitle = "Nabídnout inspektorům pohoštění z minibaru a improvizovat",
                description = "Snažit se odvést pozornost od drobných nedostatků v revizích brzdového ústrojí.",
                moneyChange = -40_000L, // Správní pokuta
                reputationChange = -8,
                satisfactionChange = -5,
                resultStoryText = "Inspektoři pohoštění odmítli a zjistili propadlou lhůtu revize brzdových tlakoměrů. Byla vyměřena správní sankce."
            )
        )
    )

    // 5. Střet vozidla s vlakem na přejezdu (INFRASTRUCTURE, CRITICAL)
    val EVENT_CROSSING_COLLISION = GameEvent(
        id = "ev_crossing_collision",
        title = "Střet osobního automobilu s vlakem na přejezdu",
        situation = "Řidič osobního auta nerespektoval výstražné zařízení a vjel přímo před vaši soupravu. Nikdo nebyl vážně zraněn, ale trať je zablokována a vyšetřována policií.",
        location = "Železniční přejezd P412",
        severity = EventSeverity.CRITICAL,
        category = EventCategory.INFRASTRUCTURE,
        minRound = 2,
        cooldownRounds = 6,
        probabilityWeight = 8,
        options = listOf(
            EventOption(
                optionTitle = "Zavést nouzové brzdění a krizovou jízdu kolem nehody",
                description = "Převezměte řízení brzdového kontroléru před přejezdem a bezpečně zastavte navazující vlak (minihra).",
                moneyChange = -12_000L,
                reputationChange = +8,
                satisfactionChange = +4,
                resultStoryText = "Včasné a přesné brzdění zabránilo následným škodám i dalším srážkám. Policie a Drážní inspekce ocenily pohotovou reakci.",
                minigameType = MinigameType.SIGNAL_BRAKING,
                failureOutcome = EventOutcome(
                    moneyChange = -58_000L,
                    reputationChange = -14,
                    satisfactionChange = -16,
                    resultStoryText = "Pozdní reakce na výstrahu způsobila projetí návěstidla Stůj a mimořádné zastavení provozu s vysokou pokutou Drážního úřadu!"
                )
            ),
            EventOption(
                optionTitle = "Okamžitě aktivovat krizový plán a zajistit náhradní autobusy (NAD)",
                description = "Rychlé zajištění autobusů podél celé linky a krizová komunikace s cestujícími a krajem.",
                moneyChange = -36_000L,
                reputationChange = +6,
                satisfactionChange = +3,
                resultStoryText = "Krizové řízení zafungovalo vzorně. Cestující byli bezpečně odvezeni a Drážní inspekce potvrdila nulové zavinění na straně dopravce."
            ),
            EventOption(
                optionTitle = "Odřeknout veškeré navazující spoje bez zajištění náhradní dopravy",
                description = "Minimalizace přímých výdajů na krizovou logistiku, ale závažné porušení smlouvy s objednatelem.",
                moneyChange = -50_000L, // Smluvní sankce kraje za neobsloužení linky
                reputationChange = -15,
                satisfactionChange = -20,
                resultStoryText = "Kraj uplatnil smluvní pokutu za neodvezené cestující a média informovala o selhání krizového plánu vašeho dopravce."
            )
        )
    )

    // 6. Silná sněhová kalamita (INFRASTRUCTURE, WARNING)
    val EVENT_SNOW_CALAMITY = GameEvent(
        id = "ev_snow_calamity",
        title = "Silná sněhová kalamita a namrzající troleje",
        situation = "Husté sněžení a námraza ochromily železniční uzly. Výhybky zamrzají a hrozí stržení trakčního vedení.",
        location = "Horský a podhorský úsek trati",
        severity = EventSeverity.WARNING,
        category = EventCategory.INFRASTRUCTURE,
        minRound = 1,
        cooldownRounds = 5,
        probabilityWeight = 10,
        options = listOf(
            EventOption(
                optionTitle = "Udržet provoz řízeným brzděním na namrzlých kolejích",
                description = "Zvládněte jízdu při snížené adhezi a bezpečně dobrzděte před návěstidlem bez mimořádných výdajů (minihra).",
                moneyChange = -4_000L,
                reputationChange = +9,
                satisfactionChange = +6,
                resultStoryText = "Navzdory sněhovým jazykům a kluzkým kolejnicím jste soupravu ubrzdili s přesností na metr. Cestující chválili spolehlivost!",
                minigameType = MinigameType.SIGNAL_BRAKING,
                failureOutcome = EventOutcome(
                    moneyChange = -42_000L,
                    reputationChange = -12,
                    satisfactionChange = -15,
                    resultStoryText = "Vlak na náledí projel zastavovací zónu a vyjel do závěje. Vyproštění a smluvní penále citelně zasáhly rozpočet."
                )
            ),
            EventOption(
                optionTitle = "Nasadit nepřetržitou zimní pohotovost depa a ohřev souprav",
                description = "Povolat záložní personál, předehřívat soupravy a koordinovat jízdy se sněhovými pluhy SŽ.",
                moneyChange = -24_000L,
                reputationChange = +7,
                satisfactionChange = +4,
                resultStoryText = "Vaše vlaky jezdily jako jedny z mála v celém kraji bez výpadků. Cestující na sociálních sítích vyjadřovali vděk."
            ),
            EventOption(
                optionTitle = "Pokračovat ve standardním provozu bez mimořádných opatření",
                description = "Ignorovat varování meteorologů a doufat v rychlé oteplení bez dodatečných výdajů.",
                moneyChange = -35_000L, // Náklady na vyproštění uvázlých souprav a penále
                reputationChange = -10,
                satisfactionChange = -14,
                resultStoryText = "Dvě soupravy uvázly v závějích a došlo k poškození sběračů proudu. Zpoždění dosáhla stovek minut."
            )
        )
    )

    // 7. Náhlý nárůst cestujících (PASSENGERS, INFO)
    val EVENT_PASSENGER_SURGE = GameEvent(
        id = "ev_passenger_surge",
        title = "Náhlý nárůst cestujících kvůli uzavírce dálnice",
        situation = "Klíčová silniční komunikace souběžná s vaší tratí je kvůli havárii zcela uzavřena. Tisíce řidičů přesedají do vlaků.",
        location = "Hlavní traťový koridor",
        severity = EventSeverity.INFO,
        category = EventCategory.PASSENGERS,
        minRound = 1,
        cooldownRounds = 4,
        probabilityWeight = 11,
        options = listOf(
            EventOption(
                optionTitle = "Připojit záložní vozy a sestavit velkokapacitní soupravu",
                description = "Poskládejte v depu soupravu s dostatečnou kapacitou (minihra) a získejte maximální tržby.",
                moneyChange = +72_000L,
                reputationChange = +10,
                satisfactionChange = +8,
                resultStoryText = "Kapacitní souprava s přesně zvoleným řazením odvezla všechny cestující. Řada motoristů ocenila komfort.",
                minigameType = MinigameType.TRAIN_COMPOSITION,
                failureOutcome = EventOutcome(
                    moneyChange = -10_000L,
                    reputationChange = -7,
                    satisfactionChange = -11,
                    resultStoryText = "Špatně sestavená souprava neodjela včas ze stanice. Motoristé se rozhořčeně vrátili zpět na objížďky."
                )
            ),
            EventOption(
                optionTitle = "Zavést mimořádné expresní zrychlené spoje",
                description = "Využít volnou kapacitu personálu a nabídnout zrychlené přímé spojení mezi centry měst.",
                moneyChange = +38_000L,
                reputationChange = +7,
                satisfactionChange = +5,
                resultStoryText = "Expresní spoje byly vyprodány do posledního místa. Získali jste uznání krajského úřadu za flexibilitu."
            ),
            EventOption(
                optionTitle = "Ponechat standardní řazení vlaků bez úprav",
                description = "Ušetřit práci dispečinku, avšak riskovat tlačenici v uličkách.",
                moneyChange = +18_000L,
                reputationChange = -5,
                satisfactionChange = -10,
                resultStoryText = "Vlaky byly přeplněné a průvodčí nestíhali kontrolovat jízdenky. Řidiči aut byli zklamaní úrovní kultury cestování."
            )
        )
    )

    // 8. Nedostatek náhradních dílů (TECHNICAL, WARNING)
    val EVENT_SPARE_PARTS_SHORTAGE = GameEvent(
        id = "ev_spare_parts_shortage",
        title = "Globální výpadek dodávek náhradních dílů",
        situation = "Běžný dodavatel brzdových destiček a ložisek oznámil tříměsíční výpadek dodávek. Skladové zásoby v depu docházejí.",
        location = "Centrální technické depo",
        severity = EventSeverity.WARNING,
        category = EventCategory.TECHNICAL,
        minRound = 2,
        cooldownRounds = 5,
        probabilityWeight = 10,
        options = listOf(
            EventOption(
                optionTitle = "Provést diagnostiku opotřebení a přemístit ověřené díly",
                description = "Odhalte kritický uzel a proveďte předepsanou výměnu podle norem SMS (minihra).",
                moneyChange = -8_000L,
                reputationChange = +6,
                satisfactionChange = +3,
                resultStoryText = "Diagnostika přesně odhalila kriticky sjeté brzdové špalky a mechanici je včas vyměnili ze zálohy. Vozový park zůstal 100% bezpečný.",
                minigameType = MinigameType.FAULT_DIAGNOSIS,
                failureOutcome = EventOutcome(
                    moneyChange = -42_000L,
                    reputationChange = -9,
                    satisfactionChange = -10,
                    resultStoryText = "Chybný diagnostický postup poškodil brzdový okruh. Vozidlo muselo být okamžitě odstaveno a objednatel udělil pokutu."
                )
            ),
            EventOption(
                optionTitle = "Expresně nakoupit certifikované díly od zahraničního prémiového dodavatele",
                description = "Zajistí stoprocentní provozuschopnost vozového parku bez vlastního servisního rizika.",
                moneyChange = -34_000L,
                reputationChange = +6,
                satisfactionChange = +2,
                resultStoryText = "Díly dorazily letecky za 48 hodin. Všechna vozidla prošla plánovanou údržbou a vyhnuli jste se výpadkům spojů."
            ),
            EventOption(
                optionTitle = "Dočasně odstavit jedno vozidlo a využít kanibalizaci dílů",
                description = "Vyjmutí funkčních dílů ze záložního vozu pro udržení ostatních v provozu.",
                moneyChange = -5_000L,
                reputationChange = -6,
                satisfactionChange = -7,
                resultStoryText = "Odstavení vozu snížilo provozní rezervu. Při první další závadě chyběla záloha a musely být zrušeny dva spoje."
            )
        )
    )

    // 9. Odhalení organizovaných černých pasažérů (PASSENGERS, WARNING)
    val EVENT_FARE_EVASION = GameEvent(
        id = "ev_fare_evasion",
        title = "Masivní nárůst černých pasažérů a podvodných jízdenek",
        situation = "Na příměstských linkách došlo k rozmachu falšování mobilních jízdenek a vyhýbání se platbám v přeplněných vlacích.",
        location = "Příměstská aglomerace",
        severity = EventSeverity.WARNING,
        category = EventCategory.PASSENGERS,
        minRound = 1,
        cooldownRounds = 4,
        probabilityWeight = 9,
        options = listOf(
            EventOption(
                optionTitle = "Nasadit posílené revizorské hlídky za doprovodu bezpečnostní agentury",
                description = "Důsledná plošná kontrola ve všech spojích s nekompromisním vymáháním přirážek.",
                moneyChange = +28_000L, // Vybrané přirážky minus náklady na ochranku
                reputationChange = +5,
                satisfactionChange = +3,
                resultStoryText = "Revizoři vybrali na pokutách přes 50 tisíc Kč a neplatící cestující byli vykázáni. Platící zákazníci ocenili pořádek."
            ),
            EventOption(
                optionTitle = "Zavést namátkové preventivní kontroly a kampaň slušného cestování",
                description = "Informační letáky v soupravách a občasná přítomnost revizora na vybraných stanicích.",
                moneyChange = +8_000L,
                reputationChange = +2,
                satisfactionChange = +1,
                resultStoryText = "Preventivní akce zvedla prodeje jízdenek v aplikaci o 15 %, aniž by došlo ke konfliktům ve vlacích."
            ),
            EventOption(
                optionTitle = "Ponechat kontrolu pouze na běžných průvodčích bez posílení",
                description = "Nevynakládat žádné prostředky navíc a spoléhat na stávající personál.",
                moneyChange = -15_000L, // Únik na tržbách z jízdného
                reputationChange = -4,
                satisfactionChange = -6,
                resultStoryText = "Černí pasažéři pokračovali v jízdě zdarma a personál byl přetížen. Podnik zaznamenal citelný propad tržeb."
            )
        )
    )

    // 10. Zjištěná závada při technické kontrole (TECHNICAL, CRITICAL)
    val EVENT_INSPECTION_DEFECT = GameEvent(
        id = "ev_inspection_defect",
        title = "Kritická trhlina v podvozku odhalená při defektoskopii",
        situation = "Při ultrazvukové kontrole dvojkolí byla na klíčové provozní jednotce zjištěna mikrotrhlina překračující bezpečnostní limity.",
        location = "Depo kolejových vozidel",
        severity = EventSeverity.CRITICAL,
        category = EventCategory.TECHNICAL,
        minRound = 2,
        cooldownRounds = 6,
        probabilityWeight = 8,
        options = listOf(
            EventOption(
                optionTitle = "Vyřadit poškozený vůz posunem na opravnou kolej v depu",
                description = "Okamžitě vyposunujte vůz s vadným dvojkolím bez blokování soupravy (minihra).",
                moneyChange = -14_000L,
                reputationChange = +8,
                satisfactionChange = +3,
                resultStoryText = "Posunová četa vyřadila vadný vůz na izolovanou kolej a zbytek soupravy odjel na trať včas!",
                minigameType = MinigameType.SHUNTING_PUZZLE,
                failureOutcome = EventOutcome(
                    moneyChange = -54_000L,
                    reputationChange = -13,
                    satisfactionChange = -14,
                    resultStoryText = "Při nešikovném posunu došlo k zablokování zhlaví depa. Zpozdilo se vypravení ranních spojů."
                )
            ),
            EventOption(
                optionTitle = "Jednotku ihned odstavit a objednat expresní výměnu celého dvojkolí",
                description = "Absolutní priorita bezpečnosti provozu i za cenu vysokých nákladů na novou nápravu.",
                moneyChange = -42_000L,
                reputationChange = +7,
                satisfactionChange = +2,
                resultStoryText = "Dvojkolí bylo vyměněno v certifikované opravně. Drážní úřad ocenil striktní uplatnění systému bezpečnosti SMS."
            ),
            EventOption(
                optionTitle = "Ignorovat varování technika a ponechat vůz v provozu do konce měsíce",
                description = "Hazardování s bezpečností s rizikem vykolejení a okamžitého odebrání licence.",
                moneyChange = -65_000L, // Pokuta Drážního úřadu a náklady havarijního zásahu
                reputationChange = -20,
                satisfactionChange = -25,
                resultStoryText = "Na trati došlo k zablokování ložiska a souprava musela být nouzově zastavena. Drážní úřad zahájil správní řízení o odebrání licence!"
            )
        )
    )

    // 11. Vlna stížností na zpoždění z důvodu výluk SŽ (PASSENGERS, WARNING)
    val EVENT_DELAY_COMPLAINTS = GameEvent(
        id = "ev_delay_complaints",
        title = "Hromadné stížnosti cestujících na zpoždění kvůli výlukám",
        situation = "Správa železnic zahájila neplánované opravy zabezpečovacího zařízení a vaše vlaky nabírají desítky minut zpoždění.",
        location = "Tranzitní úsek sítě",
        severity = EventSeverity.WARNING,
        category = EventCategory.PASSENGERS,
        minRound = 1,
        cooldownRounds = 4,
        probabilityWeight = 11,
        options = listOf(
            EventOption(
                optionTitle = "Zrychlit průjezd výlukou na přivolávací návěst bez ztráty přípojů",
                description = "Převezměte řízení brzdění na výlukové návěsti a ušetřete cenné minuty (minihra).",
                moneyChange = +6_000L,
                reputationChange = +7,
                satisfactionChange = +8,
                resultStoryText = "Přesná jízda přes výlukové pásmo udržela přípoje. Cestující si pochvalovali, že jste dohnali zpoždění!",
                minigameType = MinigameType.SIGNAL_BRAKING,
                failureOutcome = EventOutcome(
                    moneyChange = -32_000L,
                    reputationChange = -10,
                    satisfactionChange = -14,
                    resultStoryText = "Překročení povolené rychlosti v místě výluky vedlo k nucenému zásahu rychlobrzdy a dalšímu 40minutovému zdržení."
                )
            ),
            EventOption(
                optionTitle = "Vyplatit cestujícím kompenzace a nabídnout občerstvení v minibaru zdarma",
                description = "Klientský přístup, který obrátí hněv cestujících v loajalitu vůči dopravci.",
                moneyChange = -25_000L,
                reputationChange = +8,
                satisfactionChange = +10,
                resultStoryText = "Cestující ocenili kávu a minerálku zdarma i rychlé vrácení části jízdného. Vaše zákaznická podpora získala skvělé hodnocení."
            ),
            EventOption(
                optionTitle = "Stížnosti odmítnout s odkazem na vinu Správy železnic",
                description = "Neposkytovat žádnou kompenzaci ani informační servis nad zákonné minimum.",
                moneyChange = 0L,
                reputationChange = -7,
                satisfactionChange = -12,
                resultStoryText = "Cestující podali hromadnou stížnost na krajský úřad dopravy a sociální sítě zaplavily negativní recenze vaší společnosti."
            )
        )
    )

    // 12. Nabídka mimořádné zakázky od kraje (CONTRACTS, INFO)
    val EVENT_EXTRA_ORDER_OFFER = GameEvent(
        id = "ev_extra_order_offer",
        title = "Nabídka mimořádné zakázky od krajského koordinátora",
        situation = "Konkurenční dopravce nezvládl personální obsazení a krajský úřad poptává okamžité víkendové posílení regionální linky.",
        location = "Krajský úřad dopravy",
        severity = EventSeverity.INFO,
        category = EventCategory.CONTRACTS,
        minRound = 2,
        cooldownRounds = 5,
        probabilityWeight = 10,
        options = listOf(
            EventOption(
                optionTitle = "Sestavit a vypravit mimořádnou soupravu v depu",
                description = "Poskládejte soupravu splňující kapacitu a trakci pro víkendovou zakázku (minihra).",
                moneyChange = +90_000L,
                reputationChange = +12,
                satisfactionChange = +7,
                resultStoryText = "Všechny mimořádné vlaky odjely včas s perfektní obsaditelností. Krajský radní vám udělil nejvyšší doporučení.",
                minigameType = MinigameType.TRAIN_COMPOSITION,
                failureOutcome = EventOutcome(
                    moneyChange = -18_000L,
                    reputationChange = -8,
                    satisfactionChange = -6,
                    resultStoryText = "Nesprávně sestavenou soupravu nebylo možné vypravit na trať. Kraj musel narychlo sehnat autobusy a udělil vám penále."
                )
            ),
            EventOption(
                optionTitle = "Vyjednat standardní smluvní příplatek přes zálohového partnera",
                description = "Subdodávka bez nutnosti přímého řazení vlastních vozů za menší čistý zisk.",
                moneyChange = +48_000L,
                reputationChange = +5,
                satisfactionChange = +3,
                resultStoryText = "Kraj subdodávku schválil a provoz byl zachován bez rizika výpadku."
            ),
            EventOption(
                optionTitle = "Zakázku s omluvou odmítnout kvůli plnému vytížení vozového parku",
                description = "Neriskovat přetížení vlastních strojvedoucích a vozidel.",
                moneyChange = 0L,
                reputationChange = -2,
                satisfactionChange = 0,
                resultStoryText = "Kraj musel zajistit náhradní autobusy od jiného dopravce. Vaše kapacitní limity byly respektovány, ale přišli jste o zisk."
            )
        )
    )

    // 13. Prudké zdražení motorové nafty (ECONOMY, WARNING)
    val EVENT_FUEL_PRICE_HIKE = GameEvent(
        id = "ev_fuel_price_hike",
        title = "Prudký skok cen motorové nafty na světových trzích",
        situation = "Geopolitická krize způsobila skokové zdražení motorové nafty o 6 Kč za litr. Náklady na dieselovou trakci citelně rostou.",
        location = "Pohonné hmoty a čerpací stanice",
        severity = EventSeverity.WARNING,
        category = EventCategory.ECONOMY,
        minRound = 2,
        cooldownRounds = 5,
        probabilityWeight = 9,
        requiredTraction = TractionType.DIESEL,
        options = listOf(
            EventOption(
                optionTitle = "Předplatit a zafixovat dodávky nafty ve velkoobjemové cisterně za starou cenu",
                description = "Včasná velkoobchodní objednávka uchrání firmu před dalším růstem nákladů.",
                moneyChange = -30_000L, // Okamžitá investice do zásoby
                reputationChange = +4,
                satisfactionChange = 0,
                resultStoryText = "Zajištěná zásoba nafty vám ušetří desítky tisíc korun v následujících měsících. Finanční ředitel chválí předvídavost."
            ),
            EventOption(
                optionTitle = "Zavést přísné zásady hospodárné jízdy a proškolit strojvedoucí na eko-driving",
                description = "Snížení spotřeby paliva optimalizací jízdních profilů a vypínáním motorů při obratech.",
                moneyChange = -8_000L, // Školení personálu
                reputationChange = +2,
                satisfactionChange = +1,
                resultStoryText = "Spotřeba dieselových jednotek klesla o 8 %. Školení se rychle zaplatilo a emise vozidel se snížily."
            ),
            EventOption(
                optionTitle = "Ponechat nákup nafty bez reakce za aktuální drahé spotové ceny",
                description = "Nepodnikat žádné kroky a nechat vyšší ceny nafty dopadnout na provozní rozpočet.",
                moneyChange = -38_000L, // Provozní ztráta ze zdražení paliva
                reputationChange = -3,
                satisfactionChange = -2,
                resultStoryText = "Náklady na palivo prudce vyskočily a provoz dieselových linek skončil v tomto kole v citelné ztrátě."
            )
        )
    )

    // 14. Výpadek zabezpečovacího zařízení v železničním uzlu (INFRASTRUCTURE, CRITICAL)
    val EVENT_SIGNALING_FAILURE = GameEvent(
        id = "ev_signaling_failure",
        title = "Totální výpadek reléového zabezpečovacího zařízení",
        situation = "V klíčové uzlové stanici vyhořela kabeláž zabezpečovacího zařízení. Výhybky a návěstidla nelze stavět z ústředního stavědla.",
        location = "Hlavní železniční uzel",
        severity = EventSeverity.CRITICAL,
        category = EventCategory.INFRASTRUCTURE,
        minRound = 2,
        cooldownRounds = 6,
        probabilityWeight = 8,
        options = listOf(
            EventOption(
                optionTitle = "Zavést telefonické dorozumívání a ručně postavit vlakovou cestu",
                description = "Přestavte výhybky v uzlu na volnou kolej mimo poruchu (minihra).",
                moneyChange = -8_000L,
                reputationChange = +9,
                satisfactionChange = +4,
                resultStoryText = "Vlaková cesta byla postavena bezpečně a bezchybně. Vlaky projížděly uzlem plynule a nedošlo k žádné nehodě.",
                minigameType = MinigameType.SWITCH_ROUTING,
                failureOutcome = EventOutcome(
                    moneyChange = -46_000L,
                    reputationChange = -14,
                    satisfactionChange = -16,
                    resultStoryText = "Chybně postavená výhybka zablokovala zhlaví uzlu. Doprava stála dvě hodiny a SŽ udělila pokutu."
                )
            ),
            EventOption(
                optionTitle = "Operativně ukončit vlaky v přednádraží a přepravit cestující do centra autobusy",
                description = "Zabránění ucpání zkolabovaného uzlu a rychlé odbavení cestujících autobusovou kyvadlovou dopravou.",
                moneyChange = -34_000L,
                reputationChange = +5,
                satisfactionChange = +4,
                resultStoryText = "Obraty před uzlem zabránily dominovému šíření zpoždění po celé síti. Cestující ocenili plynulost náhradní dopravy."
            ),
            EventOption(
                optionTitle = "Vyčkávat na trati před vjezdovými návěstidly do úplné opravy zabezpečovače",
                description = "Pasivní přístup bez dalších nákladů na náhradní organizaci provozu.",
                moneyChange = -28_000L, // Pokuta SŽ za zablokované tratě
                reputationChange = -12,
                satisfactionChange = -18,
                resultStoryText = "Čtyři soupravy stály v polích před vjezdem téměř 4 hodiny. Vlakům došla voda na toaletách a cestující byli bez informací."
            )
        )
    )

    // 15. Stržení sběrače a poškození troleje (TECHNICAL, CRITICAL, ELECTRIC)
    val EVENT_PANTOGRAPH_TEAR = GameEvent(
        id = "ev_pantograph_tear",
        title = "Stržení sběrače a poškození trolejového vedení",
        situation = "Elektrické jednotce se při průjezdu napínacím polem zachytila lišta sběrače o převěs troleje. Souprava uvízla pod úsekem bez napětí.",
        location = "Elektrifikovaný koridor",
        severity = EventSeverity.CRITICAL,
        category = EventCategory.TECHNICAL,
        minRound = 2,
        cooldownRounds = 6,
        probabilityWeight = 9,
        requiredTraction = TractionType.ELECTRIC,
        options = listOf(
            EventOption(
                optionTitle = "Vyprostit jednotku posunem pomocí záložního vozidla",
                description = "Připojte záložní stroj a vytáhněte poškozený vůz na izolovanou kolej v depu (minihra).",
                moneyChange = -12_000L,
                reputationChange = +7,
                satisfactionChange = +3,
                resultStoryText = "Posunová četa dostala poškozenou jednotku pod napětí do opravny za rekordních 35 minut. Koridor je opět průjezdný.",
                minigameType = MinigameType.SHUNTING_PUZZLE,
                failureOutcome = EventOutcome(
                    moneyChange = -52_000L,
                    reputationChange = -12,
                    satisfactionChange = -14,
                    resultStoryText = "Posun pod poškozenou trolejí vázl a došlo k dalšímu zdržení vlaků na hlavní trati."
                )
            ),
            EventOption(
                optionTitle = "Objednat montážní vůz trolejového vedení SŽ a náhradní autobusy",
                description = "Standardní zabezpečení místa události s přestupem cestujících na autobusy.",
                moneyChange = -36_000L,
                reputationChange = +4,
                satisfactionChange = +2,
                resultStoryText = "Elektroúsek SŽ trolej zajistil a cestující odvezla náhradní doprava bez větších stížností."
            ),
            EventOption(
                optionTitle = "Ponechat soupravu na místě do ranní výluky",
                description = "Nezasahovat a čekat na běžný technický zásah správce infrastruktury.",
                moneyChange = -48_000L,
                reputationChange = -12,
                satisfactionChange = -16,
                resultStoryText = "Zablokovaná kolej způsobila řetězová zpoždění ostatních dopravců a SŽ vám vyúčtovala náhradu škody."
            )
        )
    )

    // 16. Výpadek trakční měnírny a pokles napětí (INFRASTRUCTURE, WARNING, ELECTRIC)
    val EVENT_SUBSTATION_OUTAGE = GameEvent(
        id = "ev_substation_outage",
        title = "Výpadek trakční měnírny a pokles napětí v troleji",
        situation = "V trakční měnírně napájející vaši elektrickou trať vypadl usměrňovač. Napětí kleslo hluboko pod provozní mez.",
        location = "Trakční napájecí stanice",
        severity = EventSeverity.WARNING,
        category = EventCategory.INFRASTRUCTURE,
        minRound = 1,
        cooldownRounds = 5,
        probabilityWeight = 10,
        requiredTraction = TractionType.ELECTRIC,
        options = listOf(
            EventOption(
                optionTitle = "Diagnostikovat měnírnu a přepnout napájecí větev",
                description = "Vyslat elektrodispečera, najít vadný uzel a bezpečně přepojit napájení (minihra).",
                moneyChange = -6_000L,
                reputationChange = +8,
                satisfactionChange = +4,
                resultStoryText = "Přesná diagnostika našla přetížený usměrňovač a záložní větev okamžitě obnovila plných 3 kV v troleji!",
                minigameType = MinigameType.FAULT_DIAGNOSIS,
                failureOutcome = EventOutcome(
                    moneyChange = -38_000L,
                    reputationChange = -8,
                    satisfactionChange = -11,
                    resultStoryText = "Chybné přepnutí shodilo záložní transformátor a celá trať zůstala hodinu bez proudu."
                )
            ),
            EventOption(
                optionTitle = "Stáhnout výkon vlaků a nasadit dočasnou dieselovou přípřež",
                description = "Pronájem záložní motorové lokomotivy pro přetažení rychlíků přes úsek bez proudu.",
                moneyChange = -26_000L,
                reputationChange = +4,
                satisfactionChange = +1,
                resultStoryText = "Brejlovec spolehlivě přetáhl elektrické soupravy přes mrtvý úsek a provoz zůstal v chodu."
            ),
            EventOption(
                optionTitle = "Zastavit veškeré elektrické vlaky ve stanicích bez náhrady",
                description = "Vyčkat na obnovení dodávek distributorem energie.",
                moneyChange = -24_000L,
                reputationChange = -8,
                satisfactionChange = -13,
                resultStoryText = "Cestující strávili dvě hodiny v nevytápěných vozech bez osvětlení."
            )
        )
    )

    // 17. Porucha hlavního jističe a trakčního měniče (TECHNICAL, WARNING, ELECTRIC)
    val EVENT_CONVERTER_FAULT = GameEvent(
        id = "ev_converter_fault",
        title = "Porucha hlavního jističe a trakčního měniče",
        situation = "Palubní počítač moderní elektrické soupravy hlásí přehřátí měniče a vybavil hlavní vypínač přímo za jízdy.",
        location = "Elektrická jednotka na trati",
        severity = EventSeverity.WARNING,
        category = EventCategory.TECHNICAL,
        minRound = 1,
        cooldownRounds = 5,
        probabilityWeight = 10,
        requiredTraction = TractionType.ELECTRIC,
        options = listOf(
            EventOption(
                optionTitle = "Provést diagnostiku pohonu a izolovat vadnou větev",
                description = "Otestujte subsystémy a proveďte předepsaný restart měniče na půl výkonu (minihra).",
                moneyChange = -4_000L,
                reputationChange = +7,
                satisfactionChange = +5,
                resultStoryText = "Vadný IGBT modul byl bezpečně izolován a souprava dojela na zbývající trakční skupinu přesně podle jízdního řádu!",
                minigameType = MinigameType.FAULT_DIAGNOSIS,
                failureOutcome = EventOutcome(
                    moneyChange = -35_000L,
                    reputationChange = -7,
                    satisfactionChange = -10,
                    resultStoryText = "Nesprávná sekvence nahození jističe způsobila blokaci počítače vozidla a vlak musel být odtažen."
                )
            ),
            EventOption(
                optionTitle = "Vyslat výjezdovou servisní dodávku na nejbližší stanici",
                description = "Technici z depa provedou reset elektroniky při zastavení v uzlové stanici.",
                moneyChange = -18_000L,
                reputationChange = +3,
                satisfactionChange = 0,
                resultStoryText = "Servisní četa závadu odstranila během 20 minut pobytu ve stanici."
            ),
            EventOption(
                optionTitle = "Nechat vlak dojet výběhem a ukončit spoj předčasně",
                description = "Bez pokusu o oživení pohonu odstavit soupravu na první kusou kolej.",
                moneyChange = -22_000L,
                reputationChange = -6,
                satisfactionChange = -9,
                resultStoryText = "Cestující museli přestoupit do přeplněného osobního vlaku dalšího dopravce."
            )
        )
    )

    // 18. Mimořádný odklon přes styk napájecích soustav (INFRASTRUCTURE, INFO, ELECTRIC)
    val EVENT_VOLTAGE_DIVERSION = GameEvent(
        id = "ev_voltage_diversion",
        title = "Mimořádný odklon přes styk napájecích soustav",
        situation = "Kvůli pracím na koridoru je nutný okamžitý odklon vlaku přes spojku se stykem napájecích soustav 25 kV AC / 3 kV DC.",
        location = "Styková železniční stanice",
        severity = EventSeverity.INFO,
        category = EventCategory.INFRASTRUCTURE,
        minRound = 2,
        cooldownRounds = 5,
        probabilityWeight = 9,
        requiredTraction = TractionType.ELECTRIC,
        options = listOf(
            EventOption(
                optionTitle = "Postavit odklonovou vlakovou cestu přes výhybky stykové stanice",
                description = "Nastavte výhybky mimo beznapěťové koleje a získejte výkonnostní prémii od SŽ (minihra).",
                moneyChange = +32_000L,
                reputationChange = +8,
                satisfactionChange = +5,
                resultStoryText = "Vlak projel stykem soustav naprosto hladce a Správa železnic vyplatila prémii za plynulé zvládnutí odklonu!",
                minigameType = MinigameType.SWITCH_ROUTING,
                failureOutcome = EventOutcome(
                    moneyChange = -30_000L,
                    reputationChange = -8,
                    satisfactionChange = -10,
                    resultStoryText = "Souprava vjela na beznapěťovou kolej a uvázla na styku soustav. Odklon nabral velké zpoždění."
                )
            ),
            EventOption(
                optionTitle = "Přepřáhnout v předchozí stanici na náhradní lokomotivu",
                description = "Jistá, ale zdlouhavá operace s mírným zpožděním rychlíku.",
                moneyChange = -12_000L,
                reputationChange = +2,
                satisfactionChange = -1,
                resultStoryText = "Přepřah proběhl bezpečně, vlak dorazil do cíle s 15minutovým zpožděním."
            ),
            EventOption(
                optionTitle = "Odmítnout odklon a vyčkat na obnovení původní trasy",
                description = "Nenasazovat spoje na odklonovou kolej a přijmout smluvní srážku za prodlení.",
                moneyChange = -18_000L,
                reputationChange = -5,
                satisfactionChange = -8,
                resultStoryText = "Čekání způsobilo rozpad přípojů v cílovém uzlu."
            )
        )
    )

    /**
     * Kompletní katalog všech 18 herních událostí (včetně 4 událostí pro elektrickou trakci).
     */
    val allEvents: List<GameEvent> = listOf(
        EVENT_810_BREAKDOWN,
        EVENT_TREE_ON_TRACK,
        EVENT_FESTIVAL_RUSH,
        EVENT_INSPECTION,
        EVENT_CROSSING_COLLISION,
        EVENT_SNOW_CALAMITY,
        EVENT_PASSENGER_SURGE,
        EVENT_SPARE_PARTS_SHORTAGE,
        EVENT_FARE_EVASION,
        EVENT_INSPECTION_DEFECT,
        EVENT_DELAY_COMPLAINTS,
        EVENT_EXTRA_ORDER_OFFER,
        EVENT_FUEL_PRICE_HIKE,
        EVENT_SIGNALING_FAILURE,
        EVENT_PANTOGRAPH_TEAR,
        EVENT_SUBSTATION_OUTAGE,
        EVENT_CONVERTER_FAULT,
        EVENT_VOLTAGE_DIVERSION
    )

    /**
     * Adaptivní výpočet pravděpodobnosti spuštění náhodné události (v %) podle počtu kol od poslední události
     * a velikosti aktivní sítě dopravce.
     */
    fun calculateAdaptiveTriggerProbability(
        roundsSinceLastEvent: Int,
        activeContractsCount: Int
    ): Int {
        val baseChance = when {
            roundsSinceLastEvent <= 0 -> 15
            roundsSinceLastEvent == 1 -> 30
            roundsSinceLastEvent == 2 -> 50
            roundsSinceLastEvent == 3 -> 70
            else -> 90
        }
        val networkBonus = ((activeContractsCount - 1).coerceAtLeast(0) * 5).coerceAtMost(15)
        return (baseChance + networkBonus).coerceIn(10, 95)
    }

    /**
     * Vygeneruje událost přizpůsobenou konkrétní lince a soupravě dopravce.
     */
    fun generateEventForActiveRoute(
        template: GameEvent,
        route: RailwayRoute,
        trainName: String? = null,
        random: Random = Random
    ): GameEvent {
        val routeLoc = "${route.lineDesignation} (${route.fromStation} – ${route.toStation})"
        val vehicleDesc = if (!trainName.isNullOrBlank()) "soupravy $trainName" else "hnacího vozidla"

        val tailoredSituation = when (template.id) {
            "ev_810_breakdown" ->
                "Na trati linky ${route.lineDesignation} (${route.name}) došlo v mezistaničním úseku k přehřátí motoru $vehicleDesc. Vlak stojí na trati s cestujícími na palubě."
            "ev_tree_track" ->
                "Silný vítr vyvrátil vzrostlý strom přes kolej na lince ${route.lineDesignation} (${route.name}) v úseku ${route.fromStation} – ${route.toStation}. Provoz je zastaven, traťový mistr SŽ odhaduje uvolnění na 3 hodiny."
            "ev_festival_rush" ->
                "V cílové stanici ${route.toStation} na lince ${route.lineDesignation} (${route.name}) začíná velký hudební festival. Na nástupišti čekají stovky cestujících."
            "ev_inspection" ->
                "Inspektoři Drážního úřadu v civilu provádějí ve stanici ${route.fromStation} na spoji linky ${route.lineDesignation} namátkovou revizi dodržování Jednotného osvědčení o bezpečnosti (SMS) a stavu soupravy."
            "ev_crossing_collision" ->
                "Na lince ${route.lineDesignation} (${route.name}) došlo ke střetu osobního auta s vlakem na přejezdu. Nikdo nebyl vážně zraněn, ale trať v úseku ${route.fromStation} – ${route.toStation} je zablokována PČR."
            "ev_snow_calamity" ->
                "Sněhová kalamita a namrzající troleje zasáhly trať linky ${route.lineDesignation} (${route.name}). Výhybky ve stanici ${route.toStation} zamrzají a hrozí kolaps obratů."
            "ev_passenger_surge" ->
                "Kvůli havárii na souběžné silnici v úseku linky ${route.lineDesignation} (${route.name}) přesedají tisíce řidičů na vaše vlaky ve stanici ${route.fromStation}."
            "ev_spare_parts_shortage" ->
                "Výpadek dodávek náhradních dílů ohrožuje provozuschopnost vozidel nasazených na lince ${route.lineDesignation} (${route.name})."
            "ev_fare_evasion" ->
                "Na lince ${route.lineDesignation} (${route.name}) byl zaznamenán masivní nárůst černých pasažérů a podvodných jízdenek mezi stanicemi ${route.fromStation} a ${route.toStation}."
            "ev_inspection_defect" ->
                "Při noční defektoskopii v depu byla u $vehicleDesc určeného pro linku ${route.lineDesignation} zjištěna nebezpečná mikrotrhlina v nápravě."
            "ev_delay_complaints" ->
                "Cestující na lince ${route.lineDesignation} (${route.name}) hromadně podávají stížnosti na zpoždění vznikající kvůli neohlášeným výlukám SŽ."
            "ev_extra_order_offer" ->
                "Krajský úřad dopravy žádá o mimořádné posílení víkendového provozu na lince ${route.lineDesignation} z důvodu selhání konkurenčního dopravce."
            "ev_fuel_price_hike" ->
                "Prudké zdražení motorové nafty o 6 Kč/l skokově zvyšuje provozní výdaje u motorových vlaků linky ${route.lineDesignation} (${route.name})."
            "ev_signaling_failure" ->
                "Ve stanici ${route.fromStation} na lince ${route.lineDesignation} vyhořela kabeláž zabezpečovacího zařízení. Všechna návěstidla zhasla a provoz stojí."
            "ev_pantograph_tear" ->
                "Na lince ${route.lineDesignation} (${route.name}) došlo u $vehicleDesc ke stržení sběrače a poškození troleje mezi stanicemi ${route.fromStation} a ${route.toStation}."
            "ev_substation_outage" ->
                "Trakční měnírna napájející linku ${route.lineDesignation} (${route.name}) hlásí výpadek usměrňovače. Elektrické soupravy v úseku ztrácejí výkon."
            "ev_converter_fault" ->
                "U elektrické soupravy $vehicleDesc nasazené na lince ${route.lineDesignation} vybavil hlavní jistič v důsledku poruchy trakčního měniče."
            "ev_voltage_diversion" ->
                "Kvůli výluce je nutné spoj linky ${route.lineDesignation} (${route.name}) okamžitě odklonit přes styk napájecích soustav ve stanici ${route.toStation}."
            else -> template.situation
        }

        val tailoredTitle = "${template.title.split(" na lince").first()} na lince ${route.lineDesignation}"

        return template.copy(
            id = "${template.id}_${route.id}_${System.currentTimeMillis()}",
            title = tailoredTitle,
            situation = tailoredSituation,
            location = routeLoc,
            affectedRouteId = route.id,
            options = template.options.map { opt ->
                opt.copy(
                    description = opt.description.replace("lince", "lince ${route.lineDesignation}"),
                    resultStoryText = opt.resultStoryText.replace("lince", "lince ${route.lineDesignation}"),
                    failureOutcome = opt.failureOutcome?.let { fail ->
                        fail.copy(resultStoryText = fail.resultStoryText.replace("lince", "lince ${route.lineDesignation}"))
                    }
                )
            }.shuffled(random)
        )
    }

    /**
     * Vážený náhodný výběr způsobilé události s respektováním cooldownů, aktuálního kola a podmínek trakce.
     */
    fun selectEligibleEvent(
        currentRound: Int,
        activeContracts: List<ActiveContract>,
        allRoutes: List<RailwayRoute>,
        eventCooldowns: Map<String, Int>,
        random: Random = Random
    ): Pair<GameEvent, RailwayRoute>? {
        if (activeContracts.isEmpty()) return null

        val activeRoutes = activeContracts.mapNotNull { contract ->
            allRoutes.find { it.id == contract.routeId }
        }
        if (activeRoutes.isEmpty()) return null

        // 1. Filtrování kandidátů podle minRound a cooldownu
        val eligibleTemplates = allEvents.filter { template ->
            val meetsRound = currentRound >= template.minRound
            val inCooldown = eventCooldowns[template.id]?.let { it > currentRound } ?: false
            val meetsTraction = when (template.requiredTraction) {
                TractionType.DIESEL -> activeRoutes.any { it.traction == TractionType.DIESEL }
                TractionType.ELECTRIC -> activeRoutes.any { it.traction == TractionType.ELECTRIC }
                null -> true
                else -> true
            }
            meetsRound && !inCooldown && meetsTraction
        }

        if (eligibleTemplates.isEmpty()) {
            // Pokud jsou všechny v cooldownu, vezmeme náhodnou z celého katalogu s ohledem na trakci
            val fallback = allEvents.filter { template ->
                currentRound >= template.minRound &&
                    (template.requiredTraction == null || activeRoutes.any { it.traction == template.requiredTraction })
            }.ifEmpty { allEvents }
            val chosen = fallback.random(random)
            val matchedRoute = activeRoutes.find { chosen.requiredTraction == null || it.traction == chosen.requiredTraction }
                ?: activeRoutes.random(random)
            return chosen to matchedRoute
        }

        // 2. Vážený výběr podle probabilityWeight
        val totalWeight = eligibleTemplates.sumOf { it.probabilityWeight }
        var roll = random.nextInt(totalWeight.coerceAtLeast(1))
        var selectedTemplate = eligibleTemplates.first()
        for (candidate in eligibleTemplates) {
            roll -= candidate.probabilityWeight
            if (roll < 0) {
                selectedTemplate = candidate
                break
            }
        }

        // 3. Výběr vhodné aktivní trati splňující případnou trakční podmínku
        val matchingRoutes = if (selectedTemplate.requiredTraction != null) {
            activeRoutes.filter { it.traction == selectedTemplate.requiredTraction }
        } else {
            activeRoutes
        }
        val chosenRoute = matchingRoutes.ifEmpty { activeRoutes }.random(random)

        return selectedTemplate to chosenRoute
    }
}
