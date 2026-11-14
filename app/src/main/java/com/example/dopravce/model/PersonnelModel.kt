package com.example.dopravce.model

enum class ConductorRole(val displayName: String) {
    VLAKVEDOUCI("Vlakvedoucí"),
    PRUVODCI("Průvodčí")
}

data class TrainDriver(
    val id: String,
    val name: String,
    val licenseNumber: String,
    val salaryPerRound: Long = 38_000L,
    val assignedTrainUnitId: String? = null,
    val experienceRounds: Int = 1,
    val qualifiedTractions: Set<TractionType> = setOf(TractionType.DIESEL, TractionType.ELECTRIC),
    val hasEtcsQualification: Boolean = true
) {
    val careerTier: CareerTier get() = CareerTier.fromRounds(experienceRounds)

    fun isQualifiedFor(traction: TractionType, requiresEtcs: Boolean): Boolean {
        val tractionOk = traction == TractionType.NONE || qualifiedTractions.contains(traction)
        val etcsOk = !requiresEtcs || hasEtcsQualification
        return tractionOk && etcsOk
    }
}

data class TrainConductor(
    val id: String,
    val name: String,
    val role: ConductorRole,
    val salaryPerRound: Long,
    val assignedRouteId: String? = null,
    val experienceRounds: Int = 1
) {
    val careerTier: CareerTier get() = CareerTier.fromRounds(experienceRounds)
}

data class D1ExamQuestion(
    val id: String,
    val questionText: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

object D1QuestionBank {
    val allQuestions = listOf(
        D1ExamQuestion(
            id = "q_vystraha",
            questionText = "Co znamená návěst „Výstraha“ (jedno žluté světlo na hlavním návěstidle)?",
            options = listOf(
                "Očekávejte návěst Stůj na následujícím hlavním návěstidle.",
                "Pokračujte nejvyšší dovolenou traťovou rychlostí.",
                "Vlak musí zastavit do 50 metrů od návěstidla."
            ),
            correctIndex = 0,
            explanation = "Návěst Výstraha přikazuje strojvedoucímu začít včas brzdit a očekávat návěst Stůj na příštím návěstidle."
        ),
        D1ExamQuestion(
            id = "q_volno",
            questionText = "Co přikazuje návěst „Volno“ (jedno zelené světlo na hlavním návěstidle)?",
            options = listOf(
                "Jízdu nejvyšší dovolenou traťovou rychlostí pro daný vlak.",
                "Jízdu sníženou rychlostí maximálně 40 km/h.",
                "Zákaz jízdy do stanice bez souhlasu výpravčího."
            ),
            correctIndex = 0,
            explanation = "Návěst Volno povoluje jízdu vlaku nejvyšší dovolenou rychlostí."
        ),
        D1ExamQuestion(
            id = "q_ocekavejte_40",
            questionText = "Co znamená návěst „Očekávejte 40 km/h“ (žluté kmitavé světlo)?",
            options = listOf(
                "Na příštím hlavním návěstidle bude nejvyšší dovolená rychlost 40 km/h.",
                "Rychlost 40 km/h přes právě míjenou výhybku.",
                "Okamžitě snižte rychlost na 20 km/h kvůli výluce."
            ),
            correctIndex = 0,
            explanation = "Návěst Očekávejte 40 km/h předvěstí, že na následujícím návěstidle bude nejvyšší dovolená rychlost 40 km/h."
        ),
        D1ExamQuestion(
            id = "q_rychlost_40_volno",
            questionText = "Co znamená návěst „Rychlost 40 km/h a volno“ (žluté světlo dole, zelené nahoře)?",
            options = listOf(
                "V obvodu výhybek jízda rychlostí max. 40 km/h, na následujícím návěstidle je návěst Volno.",
                "Okamžité zastavení vlaku na 40 sekund.",
                "Vlak smí jet rychlostí 40 km/h až do konečné stanice."
            ),
            correctIndex = 0,
            explanation = "Přikazuje jet přes výhybky rychlostí nejvýše 40 km/h a předvěstí návěst Volno na dalším návěstidle."
        ),
        D1ExamQuestion(
            id = "q_privolavaci",
            questionText = "Co povoluje strojvedoucímu „Přivolávací návěst“ (bílé kmitavé světlo pod červeným)?",
            options = listOf(
                "Jízdu kolem návěstidla s návěstí Stůj opatrnou jízdou podle rozhledu max. 40 km/h.",
                "Zákaz jízdy a povinnost vystoupit z lokomotivy.",
                "Nejvyšší dovolenou traťovou rychlost bez omezení."
            ),
            correctIndex = 0,
            explanation = "Přivolávací návěst dovoluje minout návěstidlo zakazující jízdu a pokračovat podle rozhledu rychlostí max. 40 km/h."
        ),
        D1ExamQuestion(
            id = "q_rychlostnik",
            questionText = "Jakou funkci plní traťové návěstidlo „Rychlostník“?",
            options = listOf(
                "Udává nejvyšší dovolenou rychlost na přilehlém úseku trati v km/h.",
                "Upozorňuje na zákaz vjezdu dieselových motorových vozů.",
                "Stanovuje minimální povolený počet vozů v soupravě."
            ),
            correctIndex = 0,
            explanation = "Návěstidlo Rychlostník určuje číslo udávající nejvyšší dovolenou rychlost v km/h."
        ),
        D1ExamQuestion(
            id = "q_piskejte",
            questionText = "Jak vypadá návěstidlo a návěst „Pískejte“ před železničním přejezdem?",
            options = listOf(
                "Sloupek se svislými červenými a bílými pruhy.",
                "Kulatá modrá značka s písmenem T.",
                "Žlutý čtverec s černým vykřičníkem."
            ),
            correctIndex = 0,
            explanation = "Návěstidlo Pískejte je sloupek se svislými červenými a bílými pruhy, před kterým musí strojvedoucí dávat opakovanou zvukovou výstrahu."
        ),
        D1ExamQuestion(
            id = "q_stuj",
            questionText = "Co přikazuje návěst „Stůj“ (jedno červené světlo na hlavním návěstidle)?",
            options = listOf(
                "Zastavit čelo vlaku před návěstidlem.",
                "Zpomalit na rychlost krokem 5 km/h.",
                "Opatrně vjet do stanice na obsazenou kolej."
            ),
            correctIndex = 0,
            explanation = "Návěst Stůj absolutně zakazuje jízdu vlaku za návěstidlo."
        ),
        D1ExamQuestion(
            id = "q_posun_zakazan",
            questionText = "Co znamená modré světlo na seřaďovacím návěstidle?",
            options = listOf(
                "Návěst „Posun zakázán“ – posunující díl nesmí pokračovat v jízdě.",
                "Návěst „Posun dovolen“ – volná cesta pro posun.",
                "Zákaz používání radiostanice na seřadišti."
            ),
            correctIndex = 0,
            explanation = "Modré světlo na seřaďovacím návěstidle znamená zákaz posunu."
        ),
        D1ExamQuestion(
            id = "q_konec_vlaku",
            questionText = "Jak je označována návěst „Konec vlaku“ za snížené viditelnosti?",
            options = listOf(
                "Dvěma červenými světly nebo dvěma odrazovými obdélníkovými deskami na zádi posledního vozu.",
                "Jedním bílým blikajícím světlem na střeše.",
                "Žlutou vlajkou upevněnou na nárazníku."
            ),
            correctIndex = 0,
            explanation = "Konec vlaku je označen dvěma červenými světly nebo reflexními deskami červeno-bílého provedení."
        ),
        D1ExamQuestion(
            id = "q_posun_dovolen",
            questionText = "Co znamená bílé světlo na seřaďovacím návěstidle?",
            options = listOf(
                "Návěst „Posun dovolen“ – jízda posunujícího dílu je povolena.",
                "Návěst „Stůj, posun zakázán“.",
                "Ukončení posunu a odchod posunové čety."
            ),
            correctIndex = 0,
            explanation = "Bílé světlo na seřaďovacím návěstidle dovoluje posun."
        ),
        D1ExamQuestion(
            id = "q_oznacovac",
            questionText = "Co na hlavním návěstidle označuje nátěr stožáru se svislým červenobílým pruhem?",
            options = listOf(
                "Označuje hlavní návěstidlo, které platí jak pro vlaky, tak pro posun.",
                "Návěstidlo, které je dočasně mimo provoz.",
                "Návěstidlo platné výhradně pro motorové vozy."
            ),
            correctIndex = 0,
            explanation = "Stožár se svislými červenými a bílými pruhy (označovač) označuje hlavní návěstidlo sloučené s posunem."
        )
    )

    fun getRandomQuestions(count: Int = 3): List<D1ExamQuestion> {
        return allQuestions.shuffled().take(count)
    }
}

data class DriverLicenseApplication(
    val applicantName: String,
    val ageOver20: Boolean,
    val medicalCheckPassed: Boolean,
    val psychologicalExamPassed: Boolean,
    val technicalEducation: Boolean,
    val answeredQuestions: Map<String, Int>, // questionId to selectedOptionIndex
    val qualifiedTractions: Set<TractionType> = setOf(TractionType.DIESEL, TractionType.ELECTRIC),
    val hasEtcsQualification: Boolean = true,
    val extraNames: List<String> = emptyList(),
    val trainingFeePerDriver: Long = 15_000L
)

data class CrewRequirementStatus(
    val driversNeeded: Int,
    val driversAssigned: Int,
    val vlakvedouciNeeded: Int,
    val vlakvedouciAssigned: Int,
    val pruvodciNeeded: Int,
    val pruvodciAssigned: Int,
    val isCrewComplete: Boolean,
    val statusMessage: String
)

object CrewRules {
    /**
     * Rules per user specification:
     * - Single motor car (1 vehicle, e.g. solo 810): no train crew needed (only train driver).
     * - Up to 5 cars: Vlakvedoucí required (průvodčí optional).
     * - 6+ cars: Vlakvedoucí AND Průvodčí required.
     * - Průvodčí can also be added on trains with < 5 cars, but Vlakvedoucí must always be present.
     */
    fun evaluateCrew(
        carCount: Int,
        driversCount: Int,
        vlakvedouciCount: Int,
        pruvodciCount: Int,
        leadingUnitsCount: Int = carCount
    ): CrewRequirementStatus {
        val driversNeeded = leadingUnitsCount.coerceAtLeast(1)

        val (vlakvedouciNeeded, pruvodciNeeded) = when {
            carCount <= 1 -> Pair(0, 0)
            carCount in 2..5 -> Pair(1, 0)
            else -> Pair(1, 1)
        }

        val hasEnoughDrivers = driversCount >= driversNeeded
        val hasEnoughVlakvedouci = vlakvedouciCount >= vlakvedouciNeeded
        val hasEnoughPruvodci = pruvodciCount >= pruvodciNeeded
        val isComplete = hasEnoughDrivers && hasEnoughVlakvedouci && hasEnoughPruvodci

        val message = when {
            carCount == 0 -> "Na linku nejsou přiřazena žádná vozidla."
            !hasEnoughDrivers -> "Chybí strojvedoucí! Potřeba: $driversNeeded, k dispozici: $driversCount."
            !hasEnoughVlakvedouci -> "Na soupravě o $carCount vozech chybí povinný vlakvedoucí!"
            !hasEnoughPruvodci -> "Na dlouhé soupravě ($carCount vozů) chybí povinný průvodčí!"
            pruvodciCount > 0 && carCount <= 5 -> "Posádka kompletní (vlakvedoucí + posilový průvodčí pro lepší tržby a servis)."
            carCount == 1 -> "Jednovozový motorák: Vlaková četa není nutná, stačí strojvedoucí."
            else -> "Posádka vlaku je kompletní a způsobilá k jízdě."
        }

        return CrewRequirementStatus(
            driversNeeded = driversNeeded,
            driversAssigned = driversCount,
            vlakvedouciNeeded = vlakvedouciNeeded,
            vlakvedouciAssigned = vlakvedouciCount,
            pruvodciNeeded = pruvodciNeeded,
            pruvodciAssigned = pruvodciCount,
            isCrewComplete = isComplete,
            statusMessage = message
        )
    }
}
