package com.example.dopravce.model

import java.util.PriorityQueue
import kotlin.math.roundToInt

enum class NodeTier(val label: String) {
    HUB("Hlavní uzel"),
    REGIONAL("Krajské / okresní město"),
    JUNCTION("Železniční uzel")
}

data class TransportNode(
    val id: String,
    val name: String,
    val shortLabel: String,
    val region: String,
    val tier: NodeTier,
    val x: Float, // Normalizovaná souřadnice Z–V [0f..1f]
    val y: Float, // Normalizovaná souřadnice S–J [0f..1f]
    val populationWeight: Int // 1..10 pro výpočet poptávky na komerční lince
)

data class RailSegment(
    val fromNodeId: String,
    val toNodeId: String,
    val distanceKm: Int,
    val isElectrified: Boolean,
    val hasEtcs: Boolean
)

data class CommercialRoutePath(
    val nodeIds: List<String>,
    val nodes: List<TransportNode>,
    val segments: List<RailSegment>,
    val totalDistanceKm: Int,
    val isElectrified: Boolean,
    val requiresEtcs: Boolean,
    val suggestedCategory: RouteCategory,
    val referenceTicketPrice: Double,
    val demandPotential: Int
) {
    val startNode: TransportNode get() = nodes.first()
    val endNode: TransportNode get() = nodes.last()
    val traction: TractionType get() = if (isElectrified) TractionType.ELECTRIC else TractionType.DIESEL
}

/**
 * Síť reálných železničních dopravních bodů ČR pro plánování komerčních linek bez dotací.
 */
object CzechCommercialNetwork {

    val nodes: List<TransportNode> = listOf(
        // === PRAHA A STŘEDNÍ ČECHY ===
        TransportNode("praha_hl", "Praha hl.n.", "Praha", "Praha", NodeTier.HUB, 0.34f, 0.42f, 10),
        TransportNode("beroun", "Beroun", "Beroun", "Středočeský", NodeTier.JUNCTION, 0.27f, 0.47f, 5),
        TransportNode("kladno", "Kladno", "Kladno", "Středočeský", NodeTier.REGIONAL, 0.27f, 0.39f, 6),
        TransportNode("rakovnik", "Rakovník", "Rakovník", "Středočeský", NodeTier.JUNCTION, 0.21f, 0.42f, 4),
        TransportNode("pribram", "Příbram", "Příbram", "Středočeský", NodeTier.REGIONAL, 0.27f, 0.57f, 5),
        TransportNode("kralupy", "Kralupy nad Vltavou", "Kralupy", "Středočeský", NodeTier.JUNCTION, 0.32f, 0.35f, 4),
        TransportNode("benesov", "Benešov u Prahy", "Benešov", "Středočeský", NodeTier.JUNCTION, 0.37f, 0.54f, 5),
        TransportNode("cercany", "Čerčany", "Čerčany", "Středočeský", NodeTier.JUNCTION, 0.38f, 0.50f, 3),
        TransportNode("nymburk", "Nymburk hl.n.", "Nymburk", "Středočeský", NodeTier.JUNCTION, 0.42f, 0.38f, 5),
        TransportNode("mlada_boleslav", "Mladá Boleslav hl.n.", "Ml. Boleslav", "Středočeský", NodeTier.REGIONAL, 0.41f, 0.29f, 6),
        TransportNode("kolin", "Kolín", "Kolín", "Středočeský", NodeTier.HUB, 0.45f, 0.43f, 6),
        TransportNode("kutna_hora", "Kutná Hora hl.n.", "Kutná Hora", "Středočeský", NodeTier.JUNCTION, 0.46f, 0.48f, 5),
        TransportNode("caslav", "Čáslav", "Čáslav", "Středočeský", NodeTier.JUNCTION, 0.48f, 0.51f, 4),

        // === ZÁPADNÍ ČECHY ===
        TransportNode("rokycany", "Rokycany", "Rokycany", "Plzeňský", NodeTier.JUNCTION, 0.21f, 0.51f, 4),
        TransportNode("plzen", "Plzeň hl.n.", "Plzeň", "Plzeňský", NodeTier.HUB, 0.17f, 0.53f, 8),
        TransportNode("klatovy", "Klatovy", "Klatovy", "Plzeňský", NodeTier.REGIONAL, 0.16f, 0.67f, 5),
        TransportNode("domazlice", "Domažlice", "Domažlice", "Plzeňský", NodeTier.JUNCTION, 0.10f, 0.62f, 4),
        TransportNode("plana", "Planá u Mar. Lázní", "Planá", "Plzeňský", NodeTier.JUNCTION, 0.10f, 0.48f, 3),
        TransportNode("mar_lazne", "Mariánské Lázně", "Mar. Lázně", "Karlovarský", NodeTier.REGIONAL, 0.08f, 0.44f, 4),
        TransportNode("cheb", "Cheb", "Cheb", "Karlovarský", NodeTier.HUB, 0.05f, 0.37f, 6),
        TransportNode("sokolov", "Sokolov", "Sokolov", "Karlovarský", NodeTier.REGIONAL, 0.09f, 0.33f, 5),
        TransportNode("karlovy_vary", "Karlovy Vary", "K. Vary", "Karlovarský", NodeTier.HUB, 0.13f, 0.31f, 6),

        // === SEVEROZÁPADNÍ ČECHY ===
        TransportNode("kadan", "Kadaň-Prunéřov", "Kadaň", "Ústecký", NodeTier.JUNCTION, 0.17f, 0.28f, 4),
        TransportNode("zatec", "Žatec", "Žatec", "Ústecký", NodeTier.JUNCTION, 0.20f, 0.33f, 4),
        TransportNode("chomutov", "Chomutov", "Chomutov", "Ústecký", NodeTier.REGIONAL, 0.20f, 0.25f, 6),
        TransportNode("most", "Most", "Most", "Ústecký", NodeTier.REGIONAL, 0.23f, 0.22f, 6),
        TransportNode("teplice", "Teplice v Čechách", "Teplice", "Ústecký", NodeTier.REGIONAL, 0.27f, 0.19f, 6),
        TransportNode("usti", "Ústí nad Labem hl.n.", "Ústí n.L.", "Ústecký", NodeTier.HUB, 0.30f, 0.18f, 7),
        TransportNode("decin", "Děčín hl.n.", "Děčín", "Ústecký", NodeTier.HUB, 0.34f, 0.14f, 6),
        TransportNode("lovosice", "Lovosice", "Lovosice", "Ústecký", NodeTier.JUNCTION, 0.29f, 0.24f, 4),
        TransportNode("roudnice", "Roudnice nad Labem", "Roudnice", "Ústecký", NodeTier.JUNCTION, 0.31f, 0.29f, 4),

        // === SEVERNÍ A VÝCHODNÍ ČECHY ===
        TransportNode("ceska_lipa", "Česká Lípa hl.n.", "Česká Lípa", "Liberecký", NodeTier.JUNCTION, 0.39f, 0.18f, 5),
        TransportNode("liberec", "Liberec", "Liberec", "Liberecký", NodeTier.HUB, 0.45f, 0.14f, 7),
        TransportNode("turnov", "Turnov", "Turnov", "Liberecký", NodeTier.JUNCTION, 0.45f, 0.22f, 4),
        TransportNode("jicin", "Jičín", "Jičín", "Královéhradecký", NodeTier.JUNCTION, 0.48f, 0.28f, 4),
        TransportNode("trutnov", "Trutnov hl.n.", "Trutnov", "Královéhradecký", NodeTier.REGIONAL, 0.57f, 0.20f, 5),
        TransportNode("nachod", "Náchod", "Náchod", "Královéhradecký", NodeTier.REGIONAL, 0.60f, 0.27f, 4),
        TransportNode("hradec", "Hradec Králové hl.n.", "Hradec Kr.", "Královéhradecký", NodeTier.HUB, 0.53f, 0.34f, 8),
        TransportNode("pardubice", "Pardubice hl.n.", "Pardubice", "Pardubický", NodeTier.HUB, 0.53f, 0.42f, 8),
        TransportNode("chocen", "Choceň", "Choceň", "Pardubický", NodeTier.JUNCTION, 0.59f, 0.44f, 4),
        TransportNode("usti_orlici", "Ústí nad Orlicí", "Ústí n.O.", "Pardubický", NodeTier.JUNCTION, 0.62f, 0.46f, 4),
        TransportNode("ceska_trebova", "Česká Třebová", "Č. Třebová", "Pardubický", NodeTier.HUB, 0.64f, 0.50f, 6),
        TransportNode("svitavy", "Svitavy", "Svitavy", "Pardubický", NodeTier.REGIONAL, 0.63f, 0.56f, 5),

        // === JIŽNÍ ČECHY A VYSOČINA ===
        TransportNode("pisek", "Písek", "Písek", "Jihočeský", NodeTier.REGIONAL, 0.27f, 0.68f, 5),
        TransportNode("strakonice", "Strakonice", "Strakonice", "Jihočeský", NodeTier.JUNCTION, 0.23f, 0.72f, 4),
        TransportNode("tabor", "Tábor", "Tábor", "Jihočeský", NodeTier.HUB, 0.36f, 0.66f, 6),
        TransportNode("budejovice", "České Budějovice", "Č. Budějovice", "Jihočeský", NodeTier.HUB, 0.33f, 0.81f, 8),
        TransportNode("ceske_velenice", "České Velenice", "Č. Velenice", "Jihočeský", NodeTier.JUNCTION, 0.40f, 0.90f, 3),
        TransportNode("jindrichuv_hradec", "Jindřichův Hradec", "J. Hradec", "Jihočeský", NodeTier.JUNCTION, 0.43f, 0.76f, 5),
        TransportNode("svetla", "Světlá nad Sázavou", "Světlá n.S.", "Vysočina", NodeTier.JUNCTION, 0.50f, 0.56f, 4),
        TransportNode("havlickuv_brod", "Havlíčkův Brod", "Havl. Brod", "Vysočina", NodeTier.HUB, 0.53f, 0.60f, 6),
        TransportNode("pelhrimov", "Pelhřimov", "Pelhřimov", "Vysočina", NodeTier.REGIONAL, 0.46f, 0.67f, 4),
        TransportNode("jihlava", "Jihlava", "Jihlava", "Vysočina", NodeTier.HUB, 0.53f, 0.69f, 6),
        TransportNode("trebic", "Třebíč", "Třebíč", "Vysočina", NodeTier.REGIONAL, 0.58f, 0.74f, 5),

        // === JIŽNÍ A STŘEDNÍ MORAVA ===
        TransportNode("blansko", "Blansko", "Blansko", "Jihomoravský", NodeTier.JUNCTION, 0.66f, 0.66f, 5),
        TransportNode("brno", "Brno hl.n.", "Brno", "Jihomoravský", NodeTier.HUB, 0.67f, 0.74f, 10),
        TransportNode("znojmo", "Znojmo", "Znojmo", "Jihomoravský", NodeTier.REGIONAL, 0.60f, 0.86f, 5),
        TransportNode("breclav", "Břeclav", "Břeclav", "Jihomoravský", NodeTier.HUB, 0.71f, 0.88f, 6),
        TransportNode("hodonin", "Hodonín", "Hodonín", "Jihomoravský", NodeTier.REGIONAL, 0.76f, 0.85f, 5),
        TransportNode("bzenec", "Bzenec", "Bzenec", "Jihomoravský", NodeTier.JUNCTION, 0.78f, 0.79f, 3),
        TransportNode("veseli_mor", "Veselí nad Moravou", "Veselí n.M.", "Jihomoravský", NodeTier.JUNCTION, 0.81f, 0.81f, 4),
        TransportNode("bojkovice", "Bojkovice", "Bojkovice", "Zlínský", NodeTier.JUNCTION, 0.86f, 0.78f, 3),
        TransportNode("otrokovice", "Otrokovice", "Otrokovice", "Zlínský", NodeTier.JUNCTION, 0.80f, 0.71f, 5),
        TransportNode("zlin", "Zlín střed", "Zlín", "Zlínský", NodeTier.REGIONAL, 0.84f, 0.71f, 7),
        TransportNode("prerov", "Přerov", "Přerov", "Olomoucký", NodeTier.HUB, 0.78f, 0.60f, 6),
        TransportNode("prostejov", "Prostějov hl.n.", "Prostějov", "Olomoucký", NodeTier.REGIONAL, 0.73f, 0.62f, 5),
        TransportNode("olomouc", "Olomouc hl.n.", "Olomouc", "Olomoucký", NodeTier.HUB, 0.74f, 0.53f, 8),
        TransportNode("sumperk", "Šumperk", "Šumperk", "Olomoucký", NodeTier.REGIONAL, 0.72f, 0.40f, 5),
        TransportNode("hanusovice", "Hanušovice", "Hanušovice", "Olomoucký", NodeTier.JUNCTION, 0.71f, 0.34f, 3),

        // === SEVERNÍ MORAVA A SLEZSKO ===
        TransportNode("vsetin", "Vsetín", "Vsetín", "Zlínský", NodeTier.REGIONAL, 0.87f, 0.64f, 5),
        TransportNode("valmez", "Valašské Meziříčí", "Val. Meziříčí", "Zlínský", NodeTier.JUNCTION, 0.85f, 0.58f, 5),
        TransportNode("hranicenam", "Hranice na Moravě", "Hranice", "Olomoucký", NodeTier.JUNCTION, 0.82f, 0.54f, 4),
        TransportNode("frenstat", "Frenštát p. Radh.", "Frenštát", "Moravskoslezský", NodeTier.JUNCTION, 0.88f, 0.52f, 4),
        TransportNode("frydek", "Frýdek-Místek", "Frýdek-M.", "Moravskoslezský", NodeTier.REGIONAL, 0.90f, 0.47f, 6),
        TransportNode("studenka", "Studénka", "Studénka", "Moravskoslezský", NodeTier.JUNCTION, 0.85f, 0.47f, 4),
        TransportNode("ostrava_svinov", "Ostrava-Svinov", "Ostrava-Sv.", "Moravskoslezský", NodeTier.HUB, 0.88f, 0.41f, 8),
        TransportNode("ostrava_hl", "Ostrava hl.n.", "Ostrava", "Moravskoslezský", NodeTier.HUB, 0.91f, 0.39f, 9),
        TransportNode("bohumin", "Bohumín", "Bohumín", "Moravskoslezský", NodeTier.HUB, 0.93f, 0.36f, 5),
        TransportNode("havirov", "Havířov", "Havířov", "Moravskoslezský", NodeTier.REGIONAL, 0.93f, 0.43f, 6),
        TransportNode("cesky_tesin", "Český Těšín", "Č. Těšín", "Moravskoslezský", NodeTier.JUNCTION, 0.96f, 0.46f, 5),
        TransportNode("trinec", "Třinec", "Třinec", "Moravskoslezský", NodeTier.REGIONAL, 0.97f, 0.51f, 5),
        TransportNode("opava", "Opava východ", "Opava", "Moravskoslezský", NodeTier.REGIONAL, 0.83f, 0.37f, 6),
        TransportNode("krnov", "Krnov", "Krnov", "Moravskoslezský", NodeTier.JUNCTION, 0.79f, 0.32f, 4),
        TransportNode("bruntal", "Bruntál", "Bruntál", "Moravskoslezský", NodeTier.JUNCTION, 0.76f, 0.38f, 4)
    )

    val segments: List<RailSegment> = listOf(
        // Páteřní I. a II. koridor (s ETCS)
        RailSegment("decin", "usti", 23, true, true),
        RailSegment("usti", "lovosice", 22, true, true),
        RailSegment("lovosice", "roudnice", 19, true, true),
        RailSegment("roudnice", "kralupy", 32, true, true),
        RailSegment("kralupy", "praha_hl", 27, true, true),

        RailSegment("praha_hl", "kolin", 62, true, true),
        RailSegment("kolin", "pardubice", 42, true, true),
        RailSegment("pardubice", "chocen", 35, true, true),
        RailSegment("chocen", "usti_orlici", 15, true, true),
        RailSegment("usti_orlici", "ceska_trebova", 10, true, true),

        RailSegment("ceska_trebova", "svitavy", 17, true, true),
        RailSegment("svitavy", "blansko", 48, true, true),
        RailSegment("blansko", "brno", 22, true, true),
        RailSegment("brno", "breclav", 60, true, true),

        RailSegment("ceska_trebova", "olomouc", 86, true, true),
        RailSegment("olomouc", "prerov", 22, true, true),
        RailSegment("prerov", "hranicenam", 29, true, true),
        RailSegment("hranicenam", "studenka", 28, true, true),
        RailSegment("studenka", "ostrava_svinov", 18, true, true),
        RailSegment("ostrava_svinov", "ostrava_hl", 6, true, true),
        RailSegment("ostrava_hl", "bohumin", 9, true, true),
        RailSegment("bohumin", "cesky_tesin", 24, true, true),
        RailSegment("cesky_tesin", "trinec", 9, true, true),

        // II. koridor Břeclav – Přerov (s ETCS)
        RailSegment("breclav", "hodonin", 21, true, true),
        RailSegment("hodonin", "bzenec", 23, true, true),
        RailSegment("bzenec", "otrokovice", 26, true, true),
        RailSegment("otrokovice", "prerov", 26, true, true),

        // III. koridor Praha – Plzeň – Cheb
        RailSegment("praha_hl", "beroun", 42, true, true),
        RailSegment("beroun", "rokycany", 49, true, true),
        RailSegment("rokycany", "plzen", 18, true, true),
        RailSegment("plzen", "plana", 57, true, false),
        RailSegment("plana", "mar_lazne", 15, true, false),
        RailSegment("plana", "cheb", 49, false, false),
        RailSegment("mar_lazne", "cheb", 30, true, false),

        // IV. koridor Praha – Č. Budějovice
        RailSegment("praha_hl", "benesov", 49, true, true),
        RailSegment("benesov", "tabor", 52, true, true),
        RailSegment("tabor", "budejovice", 66, true, true),
        RailSegment("praha_hl", "cercany", 44, true, false),
        RailSegment("cercany", "benesov", 14, true, false),

        // Krušnohorská magistrála & západní Čechy
        RailSegment("usti", "teplice", 20, true, false),
        RailSegment("teplice", "most", 23, true, false),
        RailSegment("most", "chomutov", 22, true, false),
        RailSegment("chomutov", "kadan", 16, true, false),
        RailSegment("kadan", "karlovy_vary", 42, true, false),
        RailSegment("karlovy_vary", "sokolov", 20, true, false),
        RailSegment("sokolov", "cheb", 32, true, false),
        RailSegment("plzen", "zatec", 84, false, false),
        RailSegment("zatec", "chomutov", 25, false, false),
        RailSegment("zatec", "rakovnik", 38, false, false),
        RailSegment("plzen", "klatovy", 46, true, false),
        RailSegment("plzen", "domazlice", 58, false, false),
        RailSegment("domazlice", "klatovy", 41, false, false),

        // Středočeské a severočeské spojky
        RailSegment("praha_hl", "kladno", 32, false, false),
        RailSegment("kladno", "rakovnik", 41, false, false),
        RailSegment("kladno", "kralupy", 25, false, false),
        RailSegment("beroun", "rakovnik", 45, false, false),
        RailSegment("beroun", "pribram", 38, false, false),
        RailSegment("pribram", "pisek", 54, false, false),
        RailSegment("pisek", "strakonice", 23, false, false),
        RailSegment("strakonice", "klatovy", 68, false, false),
        RailSegment("pisek", "tabor", 52, false, false),
        RailSegment("pisek", "budejovice", 52, true, false),

        // Polabí, sever a východ Čech
        RailSegment("praha_hl", "nymburk", 50, true, false),
        RailSegment("nymburk", "kolin", 24, true, false),
        RailSegment("nymburk", "mlada_boleslav", 32, false, false),
        RailSegment("nymburk", "jicin", 43, false, false),
        RailSegment("kralupy", "mlada_boleslav", 56, false, false),
        RailSegment("mlada_boleslav", "turnov", 31, false, false),
        RailSegment("mlada_boleslav", "ceska_lipa", 46, false, false),
        RailSegment("lovosice", "ceska_lipa", 44, false, false),
        RailSegment("decin", "ceska_lipa", 41, false, false),
        RailSegment("ceska_lipa", "liberec", 47, false, false),
        RailSegment("turnov", "liberec", 34, false, false),
        RailSegment("turnov", "jicin", 28, false, false),
        RailSegment("turnov", "trutnov", 74, false, false),
        RailSegment("jicin", "hradec", 46, false, false),
        RailSegment("nymburk", "hradec", 65, true, false),
        RailSegment("pardubice", "hradec", 22, true, false),
        RailSegment("hradec", "trutnov", 63, false, false),
        RailSegment("hradec", "nachod", 46, false, false),
        RailSegment("hradec", "chocen", 39, true, false),
        RailSegment("trutnov", "nachod", 33, false, false),

        // Vysočina & jižní Morava
        RailSegment("kolin", "kutna_hora", 12, true, false),
        RailSegment("kutna_hora", "caslav", 11, true, false),
        RailSegment("caslav", "svetla", 29, true, false),
        RailSegment("svetla", "havlickuv_brod", 18, true, false),
        RailSegment("pardubice", "havlickuv_brod", 92, false, false),
        RailSegment("havlickuv_brod", "jihlava", 27, true, false),
        RailSegment("havlickuv_brod", "brno", 123, true, false),
        RailSegment("tabor", "pelhrimov", 49, false, false),
        RailSegment("pelhrimov", "jihlava", 36, false, false),
        RailSegment("tabor", "jindrichuv_hradec", 51, false, false),
        RailSegment("budejovice", "jindrichuv_hradec", 55, true, false),
        RailSegment("budejovice", "ceske_velenice", 50, true, false),
        RailSegment("jindrichuv_hradec", "jihlava", 62, true, false),
        RailSegment("jihlava", "trebic", 44, false, false),
        RailSegment("trebic", "brno", 58, false, false),
        RailSegment("trebic", "znojmo", 58, false, false),
        RailSegment("znojmo", "brno", 68, false, false),
        RailSegment("znojmo", "breclav", 69, true, false),

        // Moravské & slezské spojnice
        RailSegment("brno", "prostejov", 66, true, false),
        RailSegment("prostejov", "olomouc", 23, true, false),
        RailSegment("brno", "prerov", 92, true, false),
        RailSegment("brno", "veseli_mor", 81, false, false),
        RailSegment("hodonin", "veseli_mor", 27, false, false),
        RailSegment("veseli_mor", "bzenec", 10, false, false),
        RailSegment("veseli_mor", "bojkovice", 43, false, false),
        RailSegment("otrokovice", "zlin", 11, false, false),
        RailSegment("zlin", "valmez", 51, false, false),
        RailSegment("otrokovice", "vsetin", 50, false, false),
        RailSegment("vsetin", "valmez", 19, true, false),
        RailSegment("hranicenam", "valmez", 24, true, false),
        RailSegment("valmez", "frenstat", 24, false, false),
        RailSegment("frenstat", "frydek", 26, false, false),
        RailSegment("frydek", "ostrava_hl", 22, false, false),
        RailSegment("frydek", "cesky_tesin", 25, false, false),
        RailSegment("ostrava_hl", "havirov", 16, true, false),
        RailSegment("havirov", "cesky_tesin", 16, true, false),
        RailSegment("olomouc", "sumperk", 58, true, false),
        RailSegment("olomouc", "bruntal", 76, false, false),
        RailSegment("sumperk", "hanusovice", 22, false, false),
        RailSegment("hanusovice", "bruntal", 54, false, false),
        RailSegment("bruntal", "krnov", 24, false, false),
        RailSegment("krnov", "opava", 29, false, false),
        RailSegment("opava", "ostrava_svinov", 28, true, false)
    )

    private val nodesById: Map<String, TransportNode> = nodes.associateBy { it.id }

    private val adjacency: Map<String, List<Pair<String, RailSegment>>> = buildMap {
        val mutable = mutableMapOf<String, MutableList<Pair<String, RailSegment>>>()
        segments.forEach { seg ->
            mutable.getOrPut(seg.fromNodeId) { mutableListOf() }.add(seg.toNodeId to seg)
            mutable.getOrPut(seg.toNodeId) { mutableListOf() }.add(seg.fromNodeId to seg)
        }
        mutable.forEach { (k, v) -> put(k, v) }
    }

    fun getNode(nodeId: String): TransportNode? = nodesById[nodeId]

    fun searchNodes(query: String): List<TransportNode> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return nodes.sortedWith(compareBy<TransportNode> { it.tier.ordinal }.thenBy { it.name })
        }
        return nodes.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.region.contains(trimmed, ignoreCase = true)
        }.sortedWith(compareBy<TransportNode> { !it.name.startsWith(trimmed, ignoreCase = true) }.thenBy { it.tier.ordinal }.thenBy { it.name })
    }

    /**
     * Najde nejkratší trasu po kolejové síti ČR (Dijkstra) mezi startem a cílem, případně přes průjezdní body.
     */
    fun findRoutePath(
        startNodeId: String,
        endNodeId: String,
        viaNodeIds: List<String> = emptyList()
    ): CommercialRoutePath? {
        if (startNodeId == endNodeId) return null
        val waypoints = (listOf(startNodeId) + viaNodeIds.filter { it != startNodeId && it != endNodeId } + endNodeId)
        val fullNodes = mutableListOf<String>()
        val fullSegments = mutableListOf<RailSegment>()

        for (i in 0 until waypoints.lastIndex) {
            val leg = findShortestLeg(waypoints[i], waypoints[i + 1]) ?: return null
            if (fullNodes.isEmpty()) {
                fullNodes.addAll(leg.first)
            } else {
                fullNodes.addAll(leg.first.drop(1))
            }
            fullSegments.addAll(leg.second)
        }

        if (fullSegments.isEmpty()) return null
        val resolvedNodes = fullNodes.mapNotNull { nodesById[it] }
        if (resolvedNodes.size < 2) return null

        val totalDistance = fullSegments.sumOf { it.distanceKm }.coerceAtLeast(10)
        val isElectrified = fullSegments.all { it.isElectrified }
        val requiresEtcs = fullSegments.any { it.hasEtcs }
        val category = when {
            totalDistance >= 170 -> RouteCategory.EXPRESS
            totalDistance >= 65 -> RouteCategory.FAST
            else -> RouteCategory.SUBURBAN
        }
        val refFare = calculateReferenceTicketPrice(totalDistance, category)
        val demandPotential = calculateDemandPotential(resolvedNodes, totalDistance, category)

        return CommercialRoutePath(
            nodeIds = fullNodes,
            nodes = resolvedNodes,
            segments = fullSegments,
            totalDistanceKm = totalDistance,
            isElectrified = isElectrified,
            requiresEtcs = requiresEtcs,
            suggestedCategory = category,
            referenceTicketPrice = refFare,
            demandPotential = demandPotential
        )
    }

    private fun findShortestLeg(fromId: String, toId: String): Pair<List<String>, List<RailSegment>>? {
        if (!nodesById.containsKey(fromId) || !nodesById.containsKey(toId)) return null
        if (fromId == toId) return listOf(fromId) to emptyList()

        val dist = mutableMapOf<String, Int>().withDefault { Int.MAX_VALUE }
        val prevNode = mutableMapOf<String, String>()
        val prevSeg = mutableMapOf<String, RailSegment>()
        val visited = mutableSetOf<String>()

        data class QueueEntry(val nodeId: String, val cost: Int) : Comparable<QueueEntry> {
            override fun compareTo(other: QueueEntry): Int = cost.compareTo(other.cost)
        }

        val pq = PriorityQueue<QueueEntry>()
        dist[fromId] = 0
        pq.add(QueueEntry(fromId, 0))

        while (pq.isNotEmpty()) {
            val current = pq.poll() ?: break
            if (!visited.add(current.nodeId)) continue
            if (current.nodeId == toId) break

            val neighbors = adjacency[current.nodeId].orEmpty()
            for ((nextId, seg) in neighbors) {
                if (visited.contains(nextId)) continue
                val newDist = current.cost + seg.distanceKm
                if (newDist < dist.getValue(nextId)) {
                    dist[nextId] = newDist
                    prevNode[nextId] = current.nodeId
                    prevSeg[nextId] = seg
                    pq.add(QueueEntry(nextId, newDist))
                }
            }
        }

        if (!prevNode.containsKey(toId)) return null

        val pathNodes = mutableListOf<String>()
        val pathSegs = mutableListOf<RailSegment>()
        var cursor: String? = toId
        while (cursor != null) {
            pathNodes.add(cursor)
            val seg = prevSeg[cursor]
            if (seg != null) pathSegs.add(seg)
            cursor = prevNode[cursor]
        }
        pathNodes.reverse()
        pathSegs.reverse()
        return pathNodes to pathSegs
    }

    fun calculateReferenceTicketPrice(distanceKm: Int, category: RouteCategory): Double {
        val perKm = when (category) {
            RouteCategory.SUBURBAN -> 1.55
            RouteCategory.FAST -> 1.45
            RouteCategory.EXPRESS -> 1.35
        }
        val baseFlag = when (category) {
            RouteCategory.SUBURBAN -> 15.0
            RouteCategory.FAST -> 25.0
            RouteCategory.EXPRESS -> 35.0
        }
        val raw = (baseFlag + distanceKm * perKm).coerceIn(25.0, 790.0)
        return ((raw / 5.0).roundToInt() * 5).toDouble()
    }

    private fun calculateDemandPotential(
        nodes: List<TransportNode>,
        distanceKm: Int,
        category: RouteCategory
    ): Int {
        val endpointGravity = (nodes.first().populationWeight + nodes.last().populationWeight) * 11
        val midHubBonus = nodes.drop(1).dropLast(1).sumOf { it.populationWeight * 4 }.coerceAtMost(95)
        val distBonus = when {
            distanceKm >= 220 -> 55
            distanceKm >= 100 -> 35
            else -> 15
        }
        val catFloor = when (category) {
            RouteCategory.SUBURBAN -> 85
            RouteCategory.FAST -> 135
            RouteCategory.EXPRESS -> 195
        }
        return (endpointGravity + midHubBonus + distBonus).coerceIn(catFloor, 360)
    }

    fun createCommercialRoute(
        path: CommercialRoutePath,
        routeId: String,
        code: String,
        customName: String?,
        dailyPairs: Int,
        ticketPrice: Double
    ): RailwayRoute {
        val cleanPairs = dailyPairs.coerceIn(1, 10)
        val start = path.startNode
        val end = path.endNode
        val fallbackName = "${start.shortLabel} – ${end.shortLabel}"
        val resolvedName = customName?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackName
        val requiredCapacity = when (path.suggestedCategory) {
            RouteCategory.SUBURBAN -> 80
            RouteCategory.FAST -> 150
            RouteCategory.EXPRESS -> 230
        }
        val midStations = path.nodes.drop(1).dropLast(1).joinToString(" – ") { it.shortLabel }
        val routeDesc = if (midStations.isNotEmpty()) {
            "Komerční linka bez dotací: ${start.name} → $midStations → ${end.name} (${path.totalDistanceKm} km)."
        } else {
            "Přímá komerční linka bez dotací: ${start.name} ↔ ${end.name} (${path.totalDistanceKm} km)."
        }

        return RailwayRoute(
            id = routeId,
            code = code,
            category = path.suggestedCategory,
            name = resolvedName,
            fromStation = start.name,
            toStation = end.name,
            distanceKm = path.totalDistanceKm,
            dailyTrips = cleanPairs * 2,
            traction = path.traction,
            avgPassengerDemand = path.demandPotential,
            requiredCapacity = requiredCapacity,
            requiresLowFloor = false,
            requiresEtcs = path.requiresEtcs,
            trackRentalCost = 0.0,
            subsidyPerVlKm = 0.0,
            ticketPrice = ticketPrice.coerceAtLeast(0.0),
            description = routeDesc,
            difficulty = if (path.requiresEtcs) "Komerční (ETCS)" else "Komerční",
            availableFromRound = 1
        )
    }
}
