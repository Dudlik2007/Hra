package com.example.dopravce.model

/**
 * Typy interaktivních dispečerských a strojvedoucích miniher napojených na události.
 */
enum class MinigameType(
    val displayName: String,
    val badgeLabel: String,
    val shortInstruction: String
) {
    SHUNTING_PUZZLE(
        displayName = "Posunování soupravy v depu",
        badgeLabel = "Minihra: Posun",
        shortInstruction = "Přesuňte označený vůz na cílovou kolej v rámci limitu tahů."
    ),
    SWITCH_ROUTING(
        displayName = "Stavění vlakové cesty",
        badgeLabel = "Minihra: Výhybky",
        shortInstruction = "Přestavte výhybky na volnou trasu mimo výluky a postavte návěstidlo."
    ),
    SIGNAL_BRAKING(
        displayName = "Reakce na návěstidla a brzdění",
        badgeLabel = "Minihra: Brzdění",
        shortInstruction = "Dodržte návěsti a bezpečně zastavte soupravu před koncem zóny."
    ),
    FAULT_DIAGNOSIS(
        displayName = "Diagnostika a oprava závady",
        badgeLabel = "Minihra: Diagnostika",
        shortInstruction = "Změřte podezřelý uzel a proveďte správnou opravnou sekvenci."
    ),
    TRAIN_COMPOSITION(
        displayName = "Spřahování a řazení soupravy",
        badgeLabel = "Minihra: Řazení",
        shortInstruction = "Sestavte z vozů v depu soupravu splňující kapacitu i trakci."
    )
}

/**
 * Konkrétní dopad vyhodnocení události (úspěch či selhání).
 */
data class EventOutcome(
    val moneyChange: Long,
    val reputationChange: Int,
    val satisfactionChange: Int,
    val resultStoryText: String
)

// ============================================================================
// 1. POSUNOVÁNÍ SOUPRAVY (Inglenook-style siding puzzle)
// ============================================================================

data class ShuntingCar(
    val id: String,
    val label: String,
    val isTarget: Boolean = false
)

enum class ShuntingTrack {
    TRACK_A,
    TRACK_B,
    TRACK_C,
    HEADSHUNT
}

data class ShuntingPuzzleState(
    val title: String,
    val objectiveDescription: String,
    val trackA: List<ShuntingCar>,
    val trackB: List<ShuntingCar>,
    val trackC: List<ShuntingCar>,
    val headshunt: List<ShuntingCar>,
    val trackACapacity: Int = 3,
    val trackBCapacity: Int = 3,
    val trackCCapacity: Int = 2,
    val headshuntCapacity: Int = 2,
    val targetTrack: ShuntingTrack = ShuntingTrack.TRACK_C,
    val targetMustBeAlone: Boolean = true,
    val movesUsed: Int = 0,
    val maxMoves: Int = 9
) {
    val isSolved: Boolean
        get() {
            val dest = when (targetTrack) {
                ShuntingTrack.TRACK_A -> trackA
                ShuntingTrack.TRACK_B -> trackB
                ShuntingTrack.TRACK_C -> trackC
                ShuntingTrack.HEADSHUNT -> headshunt
            }
            val hasTarget = dest.any { it.isTarget }
            return if (targetMustBeAlone) {
                hasTarget && dest.size == 1
            } else {
                hasTarget
            }
        }

    val isOutOfMoves: Boolean
        get() = !isSolved && movesUsed >= maxMoves

    fun pullToHeadshunt(source: ShuntingTrack): ShuntingPuzzleState {
        if (isSolved || isOutOfMoves || source == ShuntingTrack.HEADSHUNT) return this
        if (headshunt.size >= headshuntCapacity) return this

        val sourceList = getTrackList(source)
        if (sourceList.isEmpty()) return this

        val movedCar = sourceList.last()
        val updatedSource = sourceList.dropLast(1)
        val updatedHeadshunt = headshunt + movedCar

        return updateTrack(source, updatedSource).copy(
            headshunt = updatedHeadshunt,
            movesUsed = movesUsed + 1
        )
    }

    fun pushFromHeadshunt(destination: ShuntingTrack): ShuntingPuzzleState {
        if (isSolved || isOutOfMoves || destination == ShuntingTrack.HEADSHUNT) return this
        if (headshunt.isEmpty()) return this

        val destList = getTrackList(destination)
        val destCap = getTrackCapacity(destination)
        if (destList.size >= destCap) return this

        val movedCar = headshunt.last()
        val updatedHeadshunt = headshunt.dropLast(1)
        val updatedDest = destList + movedCar

        return updateTrack(destination, updatedDest).copy(
            headshunt = updatedHeadshunt,
            movesUsed = movesUsed + 1
        )
    }

    fun getTrackList(track: ShuntingTrack): List<ShuntingCar> = when (track) {
        ShuntingTrack.TRACK_A -> trackA
        ShuntingTrack.TRACK_B -> trackB
        ShuntingTrack.TRACK_C -> trackC
        ShuntingTrack.HEADSHUNT -> headshunt
    }

    fun getTrackCapacity(track: ShuntingTrack): Int = when (track) {
        ShuntingTrack.TRACK_A -> trackACapacity
        ShuntingTrack.TRACK_B -> trackBCapacity
        ShuntingTrack.TRACK_C -> trackCCapacity
        ShuntingTrack.HEADSHUNT -> headshuntCapacity
    }

    private fun updateTrack(track: ShuntingTrack, list: List<ShuntingCar>): ShuntingPuzzleState =
        when (track) {
            ShuntingTrack.TRACK_A -> copy(trackA = list)
            ShuntingTrack.TRACK_B -> copy(trackB = list)
            ShuntingTrack.TRACK_C -> copy(trackC = list)
            ShuntingTrack.HEADSHUNT -> copy(headshunt = list)
        }
}

// ============================================================================
// 2. STAVĚNÍ VLAKOVÉ CESTY PŘES VÝHYBKY
// ============================================================================

enum class SwitchPosition { STRAIGHT, DIVERGING }

data class SwitchNode(
    val id: String,
    val label: String,
    val position: SwitchPosition
)

data class RoutingScenario(
    val title: String,
    val brief: String,
    val switches: List<SwitchNode>,
    val blockedTrackIndices: Set<Int>,
    val targetTrackIndex: Int,
    val timeLimitSeconds: Int = 25
) {
    /**
     * Vyhodnotí cílovou kolej (0 = Kolej 1, 1 = Kolej 2, 2 = Kolej 3, 3 = Kolej 4)
     * ze stavu 3 hlavních rozřaďovacích výhybek (V1, V2, V3) a ochranné výhybky V4.
     *
     * Topologie:
     * - V1 = STRAIGHT -> horní větev -> V2:
     *      V2 = STRAIGHT -> Kolej 1 (index 0)
     *      V2 = DIVERGING -> Kolej 2 (index 1)
     * - V1 = DIVERGING -> dolní větev -> V3:
     *      V3 = STRAIGHT -> Kolej 3 (index 2)
     *      V3 = DIVERGING -> V4 -> Kolej 4 (index 3) pouze pokud V4 = STRAIGHT (odvratná ochrana)
     */
    fun computeRoutedTrack(): Int? {
        val v1 = switches.getOrNull(0)?.position ?: SwitchPosition.STRAIGHT
        val v2 = switches.getOrNull(1)?.position ?: SwitchPosition.STRAIGHT
        val v3 = switches.getOrNull(2)?.position ?: SwitchPosition.STRAIGHT
        val v4 = switches.getOrNull(3)?.position ?: SwitchPosition.STRAIGHT

        return when (v1) {
            SwitchPosition.STRAIGHT -> when (v2) {
                SwitchPosition.STRAIGHT -> 0
                SwitchPosition.DIVERGING -> 1
            }
            SwitchPosition.DIVERGING -> when (v3) {
                SwitchPosition.STRAIGHT -> 2
                SwitchPosition.DIVERGING -> if (v4 == SwitchPosition.STRAIGHT) 3 else null
            }
        }
    }

    val isPathValidAndSafe: Boolean
        get() {
            val routed = computeRoutedTrack() ?: return false
            return routed == targetTrackIndex && !blockedTrackIndices.contains(routed)
        }
}

// ============================================================================
// 3. REAKCE NA NÁVĚSTIDLA A BRZDĚNÍ VLAKU
// ============================================================================

enum class BrakingControlMode(val label: String, val accelMps2: Float) {
    CRUISE("Výběh", -0.15f),
    SERVICE_BRAKE("Provozní brzda", -1.45f),
    EMERGENCY_BRAKE("Rychlobrzda", -2.95f)
}

enum class SignalAspect(val label: String) {
    GREEN("Volno"),
    YELLOW("Výstraha"),
    LIMIT_40("Omezení 40 km/h"),
    RED("Stůj!")
}

data class BrakingScenario(
    val title: String,
    val brief: String,
    val initialSpeedKmh: Float,
    val totalTrackMeters: Float,
    val restrictionStartMeters: Float,
    val restrictionSpeedLimitKmh: Float,
    val safeZoneStartMeters: Float,
    val redSignalMeters: Float,
    val frictionMultiplier: Float = 1.0f // snížená adheze např. na sněhu
) {
    fun aspectAtDistance(distanceMeters: Float): SignalAspect {
        return when {
            distanceMeters < restrictionStartMeters * 0.45f -> SignalAspect.GREEN
            distanceMeters < restrictionStartMeters -> SignalAspect.YELLOW
            distanceMeters < safeZoneStartMeters -> SignalAspect.LIMIT_40
            else -> SignalAspect.RED
        }
    }
}

// ============================================================================
// 4. DIAGNOSTIKA A OPRAVA ZÁVADY
// ============================================================================

data class DiagnosticSubsystem(
    val id: String,
    val name: String,
    val telemetrySummary: String,
    val detailedMeasurement: String,
    val isFaulty: Boolean
)

data class DiagnosticsScenario(
    val title: String,
    val brief: String,
    val subsystems: List<DiagnosticSubsystem>,
    val requiredSequence: List<String>,
    val actionChoices: List<String>,
    val maxProbes: Int = 2,
    val maxActionErrors: Int = 1
)

// ============================================================================
// 5. SPŘAHOVÁNÍ A ŘAZENÍ SOUPRAVY
// ============================================================================

data class CompositionScenario(
    val title: String,
    val brief: String,
    val requiredTraction: TractionType?, // null = libovolná
    val requiredMinSeats: Int,
    val maxVehicles: Int,
    val availableSpecIds: List<String>,
    val timeLimitSeconds: Int = 35
) {
    fun evaluateConsist(selectedSpecIds: List<String>): Pair<Boolean, String> {
        if (selectedSpecIds.isEmpty()) {
            return false to "Souprava neobsahuje žádná vozidla."
        }
        if (selectedSpecIds.size > maxVehicles) {
            return false to "Překročen maximální počet vozidel ($maxVehicles)."
        }
        val specs = selectedSpecIds.map { TrainCatalog.getById(it) }
        val leaderSpecs = specs.filter { it.canLeadTrain }
        if (leaderSpecs.isEmpty()) {
            return false to "Souprava musí obsahovat alespoň jedno hnací vozidlo nebo jednotku."
        }
        val distinctLeaderTractions = leaderSpecs.map { it.traction }.distinct()
        if (distinctLeaderTractions.size > 1) {
            return false to "Nelze kombinovat dieselová a elektrická hnací vozidla."
        }
        if (requiredTraction != null && distinctLeaderTractions.first() != requiredTraction) {
            return false to "Hnací vozidlo neodpovídá požadované trakci (${requiredTraction.displayName})."
        }
        val totalSeats = specs.sumOf { it.seats }
        if (totalSeats < requiredMinSeats) {
            return false to "Nedostatečná kapacita ($totalSeats / $requiredMinSeats míst)."
        }
        return true to "Souprava splňuje všechny požadavky ($totalSeats míst)."
    }
}

// ============================================================================
// TOVÁRNA SCÉNÁŘŮ PRO JEDNOTLIVÉ UDÁLOSTI
// ============================================================================

object MinigameScenarios {

    fun createShuntingPuzzle(eventId: String): ShuntingPuzzleState {
        return when {
            eventId.startsWith("ev_pantograph_tear") -> ShuntingPuzzleState(
                title = "Vyproštění jednotky se strženým sběračem",
                objectiveDescription = "Přesuňte poškozený vůz [⚡] na izolovanou kolej C (Opravna) bez blokace.",
                trackA = listOf(
                    ShuntingCar("c_bad", "⚡ Sběrač", isTarget = true),
                    ShuntingCar("c_2", "Vůz B"),
                    ShuntingCar("c_3", "Vůz C")
                ),
                trackB = listOf(ShuntingCar("c_4", "Záloha")),
                trackC = emptyList(),
                headshunt = emptyList(),
                maxMoves = 9
            )
            eventId.startsWith("ev_inspection_defect") -> ShuntingPuzzleState(
                title = "Vyřazení vozu s trhlinou v dvojkolí",
                objectiveDescription = "Vytáhněte zablokovaný vůz [🔧] z Koleje A a přistavte jej samotný na Kolej C.",
                trackA = listOf(
                    ShuntingCar("c_bad", "🔧 Dvojkolí", isTarget = true),
                    ShuntingCar("c_2", "Bdmtee 1"),
                    ShuntingCar("c_3", "Bdmtee 2")
                ),
                trackB = listOf(ShuntingCar("c_4", "Bmz")),
                trackC = emptyList(),
                headshunt = emptyList(),
                maxMoves = 9
            )
            else -> ShuntingPuzzleState(
                title = "Odtah porouchaného motorového vozu",
                objectiveDescription = "Uvolněte porouchaný motorák [⚠] z obsazené koleje a přistavte jej na Kolej C (Depo).",
                trackA = listOf(
                    ShuntingCar("c_bad", "⚠ Motor 810", isTarget = true),
                    ShuntingCar("c_2", "Přípojný 010")
                ),
                trackB = listOf(
                    ShuntingCar("c_3", "Kargo A"),
                    ShuntingCar("c_4", "Kargo B")
                ),
                trackC = emptyList(),
                headshunt = emptyList(),
                maxMoves = 8
            )
        }
    }

    fun createRoutingScenario(eventId: String): RoutingScenario {
        return when {
            eventId.startsWith("ev_voltage_diversion") -> RoutingScenario(
                title = "Odklon přes styk napájecích soustav",
                brief = "Koleje 1 a 3 jsou bez napětí. Postavte bezpečnou cestu na Kolej 4 (styk 25 kV / 3 kV).",
                switches = listOf(
                    SwitchNode("V1", "V1 (Zhlaví)", SwitchPosition.STRAIGHT),
                    SwitchNode("V2", "V2 (Sever)", SwitchPosition.STRAIGHT),
                    SwitchNode("V3", "V3 (Jih)", SwitchPosition.STRAIGHT),
                    SwitchNode("V4", "V4 (Ochrana)", SwitchPosition.DIVERGING)
                ),
                blockedTrackIndices = setOf(0, 2),
                targetTrackIndex = 3,
                timeLimitSeconds = 25
            )
            eventId.startsWith("ev_tree_track") -> RoutingScenario(
                title = "Odklon kolem vyvráceného stromu",
                brief = "Kolej 1 je zatarasená stromem a Kolej 3 má výluku. Nasměrujte vlak na Kolej 2.",
                switches = listOf(
                    SwitchNode("V1", "V1 (Zhlaví)", SwitchPosition.DIVERGING),
                    SwitchNode("V2", "V2 (Sever)", SwitchPosition.STRAIGHT),
                    SwitchNode("V3", "V3 (Jih)", SwitchPosition.STRAIGHT),
                    SwitchNode("V4", "V4 (Ochrana)", SwitchPosition.STRAIGHT)
                ),
                blockedTrackIndices = setOf(0, 2),
                targetTrackIndex = 1,
                timeLimitSeconds = 25
            )
            else -> RoutingScenario(
                title = "Ruční stavění cesty při výpadku SZZ",
                brief = "Na Koleji 1 a 2 stojí odstavené soupravy. Přestavte výhybky pro volný průjezd na Kolej 3.",
                switches = listOf(
                    SwitchNode("V1", "V1 (Zhlaví)", SwitchPosition.STRAIGHT),
                    SwitchNode("V2", "V2 (Sever)", SwitchPosition.STRAIGHT),
                    SwitchNode("V3", "V3 (Jih)", SwitchPosition.DIVERGING),
                    SwitchNode("V4", "V4 (Ochrana)", SwitchPosition.STRAIGHT)
                ),
                blockedTrackIndices = setOf(0, 1),
                targetTrackIndex = 2,
                timeLimitSeconds = 25
            )
        }
    }

    fun createBrakingScenario(eventId: String): BrakingScenario {
        return when {
            eventId.startsWith("ev_snow_calamity") -> BrakingScenario(
                title = "Brzdění na namrzlých kolejích",
                brief = "Adheze je snížená! Dodržte 40 km/h v omezené zóně a zastavte mezi 310 m a 380 m před červenou.",
                initialSpeedKmh = 84f,
                totalTrackMeters = 395f,
                restrictionStartMeters = 190f,
                restrictionSpeedLimitKmh = 46f,
                safeZoneStartMeters = 310f,
                redSignalMeters = 380f,
                frictionMultiplier = 0.72f
            )
            eventId.startsWith("ev_crossing_collision") -> BrakingScenario(
                title = "Nouzové brzdění před přejezdem",
                brief = "Na přejezdu uvázlo vozidlo! Okamžitě brzďete, dodržte výstrahu a zastavte před 340 m.",
                initialSpeedKmh = 92f,
                totalTrackMeters = 355f,
                restrictionStartMeters = 165f,
                restrictionSpeedLimitKmh = 48f,
                safeZoneStartMeters = 265f,
                redSignalMeters = 340f,
                frictionMultiplier = 1.0f
            )
            else -> BrakingScenario(
                title = "Jízda na přivolávací návěst při výluce",
                brief = "Vjeďte do výlukového pásma pod 45 km/h a zastavte v cílové zóně 280–355 m.",
                initialSpeedKmh = 76f,
                totalTrackMeters = 370f,
                restrictionStartMeters = 175f,
                restrictionSpeedLimitKmh = 45f,
                safeZoneStartMeters = 280f,
                redSignalMeters = 355f,
                frictionMultiplier = 0.92f
            )
        }
    }

    fun createDiagnosticsScenario(eventId: String): DiagnosticsScenario {
        return when {
            eventId.startsWith("ev_substation_outage") -> DiagnosticsScenario(
                title = "Diagnostika trakční měnírny",
                brief = "Najděte vadný uzel měnírny měřením (max 2 pokusy) a proveďte opravné přepnutí v přesném pořadí.",
                subsystems = listOf(
                    DiagnosticSubsystem("sub_tr", "Trakční transformátor T1", "Teplota oleje 64 °C", "Vinutí v normě, bez zkratu.", false),
                    DiagnosticSubsystem("sub_rect", "Usměrňovač 3 kV / Odpojovač", "Kolísání 2.1 kV", "Vadné diodové pole – přechodový odpor 480 mΩ!", true),
                    DiagnosticSubsystem("sub_aux", "Pomocné napájení 400 V", "Zátěž 32 %", "Napětí 398 V stabilní.", false),
                    DiagnosticSubsystem("sub_prot", "Zemnící ochrana", "Klidový proud 0.1 A", "Izolace bez průrazu.", false)
                ),
                requiredSequence = listOf(
                    "Odpojit vadný usměrňovač",
                    "Připojit záložní větev B",
                    "Znovu zapnout hlavní vypínač"
                ),
                actionChoices = listOf(
                    "Připojit záložní větev B",
                    "Znovu zapnout hlavní vypínač",
                    "Odpojit vadný usměrňovač",
                    "Zvýšit chlazení transformátoru"
                )
            )
            eventId.startsWith("ev_converter_fault") -> DiagnosticsScenario(
                title = "Porucha hlavního jističe a měniče",
                brief = "Odhalte příčinu výpadku trakce elektrické jednotky a proveďte bezpečný restart pohonu.",
                subsystems = listOf(
                    DiagnosticSubsystem("sub_pant", "Sběrač 25 kV", "Přítlak 72 N", "Mechanicky nepoškozen, trolej pod napětím.", false),
                    DiagnosticSubsystem("sub_inv", "Trakční měnič č. 1", "Kód chyby E-404", "Přehřátý IGBT modul (118 °C) – nutno odstavit větev 1!", true),
                    DiagnosticSubsystem("sub_brake", "Vzduchový kompresor", "Tlak 8.4 bar", "Vzduchojem plný, bez úniku.", false),
                    DiagnosticSubsystem("sub_etcs", "Palubní jednotka ETCS", "Status OK", "Sběrnice bez chyb.", false)
                ),
                requiredSequence = listOf(
                    "Stáhnout sběrač do klidové polohy",
                    "Izolovat trakční měnič č. 1",
                    "Zvednout sběrač a nahodit jistič"
                ),
                actionChoices = listOf(
                    "Izolovat trakční měnič č. 1",
                    "Zvednout sběrač a nahodit jistič",
                    "Stáhnout sběrač do klidové polohy",
                    "Vypustit hlavní vzduchojem"
                )
            )
            else -> DiagnosticsScenario(
                title = "Kontrola a přesun náhradních dílů",
                brief = "Určete kriticky opotřebený uzel v depu a proveďte nouzovou výměnu podle normy SMS.",
                subsystems = listOf(
                    DiagnosticSubsystem("sub_pad", "Brzdové obložení podvozku 2", "Tloušťka 4 mm", "KRITICKÉ OPOTŘEBENÍ pod minimem 8 mm!", true),
                    DiagnosticSubsystem("sub_bearing", "Nápravové ložisko", "Teplota 48 °C", "Vibrace v normě 1.2 mm/s.", false),
                    DiagnosticSubsystem("sub_coupler", "Spřáhlo Scharfenberg", "Zámek OK", "Pneumatické spojky těsní.", false),
                    DiagnosticSubsystem("sub_door", "Nástupní dveře", "Cyklus 2.1 s", "Optické lišty bez závad.", false)
                ),
                requiredSequence = listOf(
                    "Zajistit soupravu zarážkami",
                    "Vyměnit brzdové špalky ze zálohy",
                    "Provést zkoušku těsnosti brzdy"
                ),
                actionChoices = listOf(
                    "Vyměnit brzdové špalky ze zálohy",
                    "Zajistit soupravu zarážkami",
                    "Provést zkoušku těsnosti brzdy",
                    "Domazat hlavní spřáhlo"
                )
            )
        }
    }

    fun createCompositionScenario(eventId: String, route: RailwayRoute?): CompositionScenario {
        val routeTraction = route?.traction
        return when {
            eventId.startsWith("ev_festival_rush") -> {
                val targetTraction = routeTraction ?: TractionType.DIESEL
                if (targetTraction == TractionType.ELECTRIC) {
                    CompositionScenario(
                        title = "Posilová elektrická souprava na festival",
                        brief = "Sestavte elektrický vlak s kapacitou min. 320 míst (max 4 vozidla).",
                        requiredTraction = TractionType.ELECTRIC,
                        requiredMinSeats = 320,
                        maxVehicles = 4,
                        availableSpecIds = listOf(
                            TrainCatalog.SPEC_193.id,
                            TrainCatalog.SPEC_163.id,
                            TrainCatalog.SPEC_BDMTEEO294.id,
                            TrainCatalog.SPEC_BDMTEEO294.id,
                            TrainCatalog.SPEC_BDMTEE.id,
                            TrainCatalog.SPEC_471.id,
                            TrainCatalog.SPEC_847.id
                        )
                    )
                } else {
                    CompositionScenario(
                        title = "Posilová dieselová souprava na festival",
                        brief = "Sestavte motorový vlak pro neelektrifikovanou trať s min. 220 místy (max 4 vozidla).",
                        requiredTraction = TractionType.DIESEL,
                        requiredMinSeats = 220,
                        maxVehicles = 4,
                        availableSpecIds = listOf(
                            TrainCatalog.SPEC_754.id,
                            TrainCatalog.SPEC_847.id,
                            TrainCatalog.SPEC_BDMTEEO294.id,
                            TrainCatalog.SPEC_BDMTEE.id,
                            TrainCatalog.SPEC_BMZ.id,
                            TrainCatalog.SPEC_810.id,
                            TrainCatalog.SPEC_193.id
                        )
                    )
                }
            }
            eventId.startsWith("ev_extra_order_offer") -> {
                val targetTraction = routeTraction ?: TractionType.ELECTRIC
                CompositionScenario(
                    title = "Mimořádný víkendový vlak pro kraj",
                    brief = "Vypravte kompatibilní soupravu (${targetTraction.displayName}) s min. 200 místy (max 4 vozidla).",
                    requiredTraction = targetTraction,
                    requiredMinSeats = 200,
                    maxVehicles = 4,
                    availableSpecIds = listOf(
                        TrainCatalog.SPEC_640P.id,
                        TrainCatalog.SPEC_440.id,
                        TrainCatalog.SPEC_844.id,
                        TrainCatalog.SPEC_847.id,
                        TrainCatalog.SPEC_163.id,
                        TrainCatalog.SPEC_BDMTEEO294.id,
                        TrainCatalog.SPEC_BDMTEE.id
                    )
                )
            }
            else -> {
                val targetTraction = routeTraction
                CompositionScenario(
                    title = "Velkokapacitní souprava pro nápor řidičů",
                    brief = "Připojte posilové vozy! Zajistěte min. 260 míst v max 4 vozidlech${if (targetTraction != null) " (${targetTraction.displayName})" else ""}.",
                    requiredTraction = targetTraction,
                    requiredMinSeats = 260,
                    maxVehicles = 4,
                    availableSpecIds = listOf(
                        TrainCatalog.SPEC_163.id,
                        TrainCatalog.SPEC_754.id,
                        TrainCatalog.SPEC_BDMTEEO294.id,
                        TrainCatalog.SPEC_BDMTEEO294.id,
                        TrainCatalog.SPEC_BDMTEE.id,
                        TrainCatalog.SPEC_BMZ.id,
                        TrainCatalog.SPEC_810.id
                    )
                )
            }
        }
    }
}
