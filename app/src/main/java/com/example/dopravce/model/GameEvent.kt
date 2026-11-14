package com.example.dopravce.model

import kotlin.random.Random

data class EventOption(
    val optionTitle: String,
    val description: String,
    val moneyChange: Long,
    val reputationChange: Int,
    val satisfactionChange: Int,
    val resultStoryText: String
)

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
                optionTitle = "Vyslat záložní motorák z depa k odtažení",
                description = "Levnější varianta než pronájem autobusu, ale souprava nabere zpoždění cca 45 minut.",
                moneyChange = -12_000L,
                reputationChange = -2,
                satisfactionChange = -6,
                resultStoryText = "Druhý motorák soupravu bezpečně dotáhl do stanice. Cestující si stěžovali na zpoždění, ale Správa železnic neuložila pokutu za zablokování koleje."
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
                optionTitle = "Vyslat vlastní technickou četu s motorovými pilami na pomoc SŽ",
                description = "Aktivní asistence traťovému mistrovi urychlí zprůjezdnění tratě na polovinu času.",
                moneyChange = -15_000L,
                reputationChange = +4,
                satisfactionChange = +1,
                resultStoryText = "Vaši technici pomohli rozřezat kmen a trať byla volná za 80 minut. Správa železnic poděkovala za součinnost."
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
                optionTitle = "Zapojit posilovou soupravu a posílit stevardy",
                description = "Navýší přepravní kapacitu na dvojnásobek a zajistí vysoké tržby z jízdného i doplňkového prodeje.",
                moneyChange = +75_000L,
                reputationChange = +10,
                satisfactionChange = +8,
                resultStoryText = "Dvojitá souprava pojala všechny festivalové návštěvníky. Minibar s chlazenými nápoji vynesl rekordní tržby!"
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
                optionTitle = "Okamžitě aktivovat krizový plán a zajistit náhradní autobusy (NAD)",
                description = "Rychlé zajištění autobusů podél celé linky a krizová komunikace s cestujícími a krajem.",
                moneyChange = -38_000L,
                reputationChange = +6,
                satisfactionChange = +3,
                resultStoryText = "Krizové řízení zafungovalo vzorně. Cestující byli bezpečně odvezeni a Drážní inspekce potvrdila nulové zavinění na straně dopravce."
            ),
            EventOption(
                optionTitle = "Zajistit odtah vlaku do depa a vyčkat na závěry vyšetřování PČR",
                description = "Vyčkat na zadokumentování nehody na místě a zajistit technickou prohlídku poškozeného čela soupravy.",
                moneyChange = -20_000L,
                reputationChange = -2,
                satisfactionChange = -5,
                resultStoryText = "Policie uvolnila trať po 3 hodinách. Poškozený pluh vozu byl v depu provizorně opraven, cestující však museli čekat."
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
                optionTitle = "Nasadit nepřetržitou zimní pohotovost depa a ohřev souprav",
                description = "Povolat záložní personál, předehřívat soupravy a koordinovat jízdy se sněhovými pluhy SŽ.",
                moneyChange = -26_000L,
                reputationChange = +8,
                satisfactionChange = +5,
                resultStoryText = "Vaše vlaky jezdily jako jedny z mála v celém kraji bez výpadků. Cestující na sociálních sítích vyjadřovali vděk."
            ),
            EventOption(
                optionTitle = "Dočasně omezit počet spojů a sloučit soupravy do delších vlaků",
                description = "Snížíte nároky na obraty a předejdete zablokování stanic zamrzlými výhybkami.",
                moneyChange = -10_000L,
                reputationChange = +1,
                satisfactionChange = -3,
                resultStoryText = "Redukovaný grafikon se podařilo udržet v chodu. Vlaky byly plnější, ale nikdo nezůstal v mrazu na nástupišti."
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
                optionTitle = "Připojit záložní vozy a posílit stevardy v soupravách",
                description = "Umožní pohodlně přepravit všechny nové cestující a vytěžit maximum z tržeb jízdného.",
                moneyChange = +60_000L,
                reputationChange = +9,
                satisfactionChange = +7,
                resultStoryText = "Kapacitní soupravy odvezly všechny cestující. Řada motoristů ocenila komfort a slíbila využívat vlak i v budoucnu."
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
                optionTitle = "Expresně nakoupit certifikované díly od zahraničního prémiového dodavatele",
                description = "Zajistí stoprocentní provozuschopnost vozového parku bez bezpečnostních kompromisů.",
                moneyChange = -36_000L,
                reputationChange = +6,
                satisfactionChange = +2,
                resultStoryText = "Díly dorazily letecky za 48 hodin. Všechna vozidla prošla plánovanou údržbou a vyhnuli jste se výpadkům spojů."
            ),
            EventOption(
                optionTitle = "Využít autorizovaný externí servis s vlastními zásobami dílů",
                description = "Zadání údržby partnerské železniční opravně za standardní ceníkovou sazbu.",
                moneyChange = -22_000L,
                reputationChange = +2,
                satisfactionChange = 0,
                resultStoryText = "Externí dílna opravy zvládla s drobným zpožděním. Flotila zůstala provozuschopná bez ohrožení bezpečnosti."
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
                optionTitle = "Jednotku ihned odstavit a objednat expresní výměnu celého dvojkolí",
                description = "Absolutní priorita bezpečnosti provozu i za cenu vysokých nákladů na novou nápravu.",
                moneyChange = -45_000L,
                reputationChange = +7,
                satisfactionChange = +2,
                resultStoryText = "Dvojkolí bylo vyměněno v certifikované opravně. Drážní úřad ocenil striktní uplatnění systému bezpečnosti SMS."
            ),
            EventOption(
                optionTitle = "Provést specializované laserové přebroušení v partnerském depu",
                description = "Cenově dostupnější metoda, která vyhovuje normám pro dočasný provoz do generální opravy.",
                moneyChange = -24_000L,
                reputationChange = +3,
                satisfactionChange = 0,
                resultStoryText = "Dvojkolí bylo úspěšně přesoustruženo a jednotka se vrátila do provozu bez nutnosti rušit spoje."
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
                optionTitle = "Vyplatit cestujícím kompenzace a nabídnout občerstvení v minibaru zdarma",
                description = "Klientský přístup, který obrátí hněv cestujících v loajalitu vůči dopravci.",
                moneyChange = -25_000L,
                reputationChange = +8,
                satisfactionChange = +10,
                resultStoryText = "Cestující ocenili kávu a minerálku zdarma i rychlé vrácení části jízdného. Vaše zákaznická podpora získala skvělé hodnocení."
            ),
            EventOption(
                optionTitle = "Zlepšit hlášení ve vlacích a nasadit mobilní informátory na stanicích",
                description = "Investice do transparentních informací bez plošného vyplácení finančních náhrad.",
                moneyChange = -10_000L,
                reputationChange = +3,
                satisfactionChange = +2,
                resultStoryText = "Včasné informace o zpoždění a přípojích uklidnily atmosféru. Lidé pochopili, že zpoždění nezpůsobil dopravce, ale stav trati."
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
                optionTitle = "Zakázku v plném rozsahu přijmout a povolat přesčasový personál",
                description = "Zajištění provozu s garantovanou mimořádnou dotací od kraje a významným posílením renomé.",
                moneyChange = +65_000L,
                reputationChange = +12,
                satisfactionChange = +6,
                resultStoryText = "Všechny mimořádné vlaky odjely včas. Krajský radní pro dopravu vám osobně poděkoval za záchranu dopravní obslužnosti."
            ),
            EventOption(
                optionTitle = "Vyjednat výhodnější kompenzaci za ztížené podmínky nasazení",
                description = "Požadovat 20% příplatek za nasazení soupravy v šibeničním termínu.",
                moneyChange = +82_000L,
                reputationChange = +5,
                satisfactionChange = +3,
                resultStoryText = "Kraj příplatek schválil, protože neměl jinou alternativu. Získali jste vysoký zisk, ale vztahy s krajským úředníkem jsou napjatější."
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
                optionTitle = "Zavést telefonické dorozumívání a ruční přestavování výhybek s vlastním dispečerem",
                description = "Aktivní součinnost se Správou železnic pro udržení omezeného provozu bezpečně a bez přerušení.",
                moneyChange = -22_000L,
                reputationChange = +7,
                satisfactionChange = +3,
                resultStoryText = "Vlaky projížděly uzlem sníženou rychlostí na přivolávací návěsti. Provoz sice nabral mírná zpoždění, ale nedošlo k žádné nehodě."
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

    /**
     * Kompletní katalog všech 14 základních šablon herních událostí.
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
        EVENT_SIGNALING_FAILURE
    )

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
                // Lehké přizpůsobení textů
                opt.copy(
                    description = opt.description.replace("lince", "lince ${route.lineDesignation}"),
                    resultStoryText = opt.resultStoryText.replace("lince", "lince ${route.lineDesignation}")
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
            // Pokud jsou všechny v cooldownu, vezmeme náhodnou z celého katalogu s ignorováním cooldownu
            val fallback = allEvents.filter { currentRound >= it.minRound }.ifEmpty { allEvents }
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
