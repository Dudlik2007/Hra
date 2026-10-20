package com.example.dopravce.model

data class EventOption(
    val optionTitle: String,
    val description: String,
    val moneyChange: Long,
    val reputationChange: Int,
    val satisfactionChange: Int,
    val resultStoryText: String
)

data class GameEvent(
    val id: String,
    val title: String,
    val situation: String,
    val location: String,
    val affectedRouteId: String? = null,
    val severity: EventSeverity = EventSeverity.WARNING,
    val options: List<EventOption>
)

enum class EventSeverity {
    INFO,
    WARNING,
    CRITICAL
}

object EventCatalog {
    val EVENT_810_BREAKDOWN = GameEvent(
        id = "ev_810_breakdown",
        title = "Porucha motoru u vozu 810",
        situation = "Na trati došlo k přehřátí chladícího okruhu u motorového vozu řady 810. Vlak stojí v mezistaničním úseku s 35 cestujícími na palubě.",
        location = "Trať 162 (úsek Rakovník – Kralovice)",
        severity = EventSeverity.CRITICAL,
        options = listOf(
            EventOption(
                optionTitle = "Operativně nasadit náhradní autobus (NAD)",
                description = "Zajistí rychlý odvoz cestujících z trati a minimalizuje zpoždění.",
                moneyChange = -32_000L,
                reputationChange = +5,
                satisfactionChange = +3,
                resultStoryText = "Cestující ocenili pohotové zajištění moderního autobusu. Drážní inspekce udělila pochvalu za zvládnutí krizového plánu."
            ),
            EventOption(
                optionTitle = "Vyslat záložní motorák z depa k odtažení",
                description = "Levnější než autobus, ale způsobí zpoždění cca 45 minut.",
                moneyChange = -12_000L,
                reputationChange = -2,
                satisfactionChange = -6,
                resultStoryText = "Druhý motorák soupravu dotáhl do stanice. Cestující si stěžovali na zpoždění, ale Správa železnic neuložila pokutu za zablokování koleje."
            ),
            EventOption(
                optionTitle = "Nechat strojvedoucího pokusit se o opravu na místě",
                description = "Nulové přímé náklady, ale hrozí zablokování trati na několik hodin.",
                moneyChange = -25_000L, // Pokuta SŽ za zpoždění a zastavení provozu
                reputationChange = -10,
                satisfactionChange = -15,
                resultStoryText = "Strojvedoucímu se motor nepodařilo nastartovat. Vlak nabral 95 minut zpoždění a Správa železnic vám naúčtovala pokutu za zablokovanou trať."
            )
        )
    )

    val EVENT_TREE_ON_TRACK = GameEvent(
        id = "ev_tree_track",
        title = "Spadlý strom po noční bouřce",
        situation = "Silný vítr vyvrátil strom přes kolej. Provoz je dočasně zastaven, traťový mistr SŽ odhaduje zprůjezdnění na 3 hodiny.",
        location = "Posázavský pacifik",
        severity = EventSeverity.WARNING,
        options = listOf(
            EventOption(
                optionTitle = "Zorganizovat kyvadlovou autobusovou dopravu",
                description = "Přenese cestující kolem neprůjezdného úseku.",
                moneyChange = -28_000L,
                reputationChange = +6,
                satisfactionChange = +4,
                resultStoryText = "Koordinace s dispečinkem SŽ a autobusy fungovala na jedničku. Cestující chválili vaši operativnost."
            ),
            EventOption(
                optionTitle = "Odřeknout dotčené vlaky v neprůjezdném úseku",
                description = "Ušetříte náklady za provoz, avšak přijdete o část dotace za neujeté kilometry.",
                moneyChange = -18_000L,
                reputationChange = -5,
                satisfactionChange = -8,
                resultStoryText = "Cestující museli čekat na otevření trati. Krajští radní vyjádřili nespokojenost s výpadkem spojů."
            )
        )
    )

    val EVENT_FESTIVAL_RUSH = GameEvent(
        id = "ev_festival_rush",
        title = "Příval návštěvníků hudebního festivalu",
        situation = "V cílové stanici vaší linky začíná velký letní festival. Na nástupišti čekají stovky mladých lidí s batohy a stany.",
        location = "Krajská linka",
        severity = EventSeverity.INFO,
        options = listOf(
            EventOption(
                optionTitle = "Zapojit posilovou soupravu a posílit stevardy",
                description = "Navýší přepravní kapacitu na dvojnásobek a zajistí vysoké tržby z jízdného a minibaru.",
                moneyChange = +75_000L,
                reputationChange = +10,
                satisfactionChange = +8,
                resultStoryText = "Dvojitá souprava pojala všechny festivalové návštěvníky. Minibar s chlazenými nápoji vynesl rekordní tržby!"
            ),
            EventOption(
                optionTitle = "Ponechat standardní řazení bez posílení",
                description = "Vlak odjede totálně přeplněný, desítky lidí zůstanou na nástupišti.",
                moneyChange = +15_000L,
                reputationChange = -8,
                satisfactionChange = -14,
                resultStoryText = "Vlak byl nacpaný k prasknutí, cestující stáli i na toaletách. Na sociálních sítích se objevila videa přeplněného vlaku."
            )
        )
    )

    val EVENT_INSPECTION = GameEvent(
        id = "ev_inspection",
        title = "Přepadová kontrola Drážního úřadu",
        situation = "Inspektoři Drážního úřadu v civilu provádějí namátkovou revizi dodržování Jednotného osvědčení o bezpečnosti (SMS) a stavu vozidel.",
        location = "Domovská stanice",
        severity = EventSeverity.WARNING,
        options = listOf(
            EventOption(
                optionTitle = "Předložit bezchybně vedené provozní deníky a revize",
                description = "Investice do pečlivé údržby a administrativy se nyní vyplatí.",
                moneyChange = -5_000L,
                reputationChange = +8,
                satisfactionChange = +2,
                resultStoryText = "Inspektor Votruba byl s dokumentací i technickým stavem soupravy nadmíru spokojen a pochválil vás v úředním protokolu."
            ),
            EventOption(
                optionTitle = "Nabídnout inspektorům pohoštění z minibaru a improvizovat",
                description = "Snažit se odvést pozornost od drobných nedostatků v revizích brzd.",
                moneyChange = -40_000L, // Správní pokuta
                reputationChange = -6,
                satisfactionChange = -4,
                resultStoryText = "Inspektoři pohoštění odmítli a zjistili propadlou lhůtu revize hasicích přístrojů. Byla vyměřena správní sankce."
            )
        )
    )

    val allEvents = listOf(
        EVENT_810_BREAKDOWN,
        EVENT_TREE_ON_TRACK,
        EVENT_FESTIVAL_RUSH,
        EVENT_INSPECTION
    )
}
