# Dopravce – Komplexní dokumentace aplikace a železničního simulátoru

Vítejte v oficiální technické a herní dokumentaci mobilní hry **Dopravce v osobní dopravě** (Czech Railway Tycoon & Simulator).

Tato dokumentace slouží jako ucelený průvodce pro vývojáře, hráče, testery i správce obsahu. Popisuje architekturu zdrojového kódu, veškeré implementované herní mechaniky, ekonomické modely (včetně sazebníku Správy železnic 2027 a vícekriteriálních tendrů), pravidla železničního provozu v České republice a postupy pro další rozvoj aplikace.

---

## 🗂 Obsah dokumentace

Dokumentace je rozdělena do 9 kapitol:

1. [**01. Architektura a technologie**](01_ARCHITEKTURA_A_TECHNOLOGIE.md)
   - Architektonický vzor MVVM (Model-View-ViewModel) a Unidirectional Data Flow
   - Uživatelské rozhraní v Jetpack Compose, Material Design 3 a vlastní Dispatch Design System
   - Sezónní částicová atmosféra (`SeasonManager` & `SeasonalAtmosphereOverlay`)
   - Správa reaktivního stavu pomocí Kotlin Coroutines a `StateFlow` (`GameViewModel`)
   - Perzistence herních dat, záchranné zálohy a Síň slávy (`GameRepository` & JSON)
   - Integrace Google Play Games v2 s bezpečným lokálním fallbackem (`PlayGamesManager`)

2. [**02. Herní mechaniky a ekonomika**](02_HERNI_MECHANIKY_A_EKONOMIKA.md)
   - Herní cyklus (1 kolo = 1 kalendářní měsíc = 30 provozních dní)
   - Finanční toky: tržby z jízdného s cenovou elasticitou, smluvní kompenzace, poplatky Správě železnic dle sazebníku 2027 (Příloha C)
   - Trakční energie: nafta (38,50 Kč/l) a elektřina (4 200 Kč/MWh), validace zásob a nouzová spotová přirážka +25 %
   - Běžná údržba, opotřebení, riziko poruchy pod 60 % stavu a dynamické servisní opravy
   - Bankovní úvěry, předčasné splacení jistiny a doplňkové palubní služby
   - Rozšířený systém 14 náhodných událostí (6 kategorií, cooldowny, skryté penalizace, proházené volby a okno vyhodnocení)

3. [**03. Vozový park a skládání souprav**](03_VOZOVY_PARK_A_SOUPRAVY.md)
   - Kompletní katalog 15 kolejových vozidel (`TrainCatalog`) včetně řad 640.2 RegioPanter, 362 ESO, Bdmteeo294 a ABmz346
   - Napájecí soustavy (3 kV DC, 25 kV AC, vícesystémová) a hmotnosti vozidel pro výpočet poplatků SŽ
   - Pravidla řazení souprav (`TrainCompositionHelper`)
   - Modernizace: instalace palubního ETCS Level 2 (350 000 Kč) a Wi-Fi (60 000 Kč)
   - Bazar ojetých vozidel (6 náhodně generovaných nabídek každé kolo) a odprodej vozidel

4. [**04. Linky, tratě a výběrová řízení**](04_LINKY_A_TRATE.md)
   - Síť 69 tratí v ČR: 42 příměstských (S), 20 rychlíkových (R) a 7 expresních (Ex)
   - Progresivní odemykání tratí podle herního kola (`unlockRound`)
   - Vícekriteriální výběrová řízení (`TenderEvaluationEngine`): cena kompenzace (50 %), kvalita flotily (20 %), reputace (15 %), dochvilnost (15 %)
   - Kalkulátor nabídek v Kč/vlkm (`TenderCostEstimateCalculator`), aréna hodnocení tendru a smlouvy AI konkurentů (`CompetitorContract`)
   - Smluvní podmínky, pokuty za nevypravení či nedodržení standardů a předčasné ukončení smlouvy (`cancelContract`)

5. [**05. Drážní úřad a personál**](05_DRAZNI_URAD_A_PERSONAL.md)
   - Prolog hry (Kolo 0): jednání s radou Ing. Jaroslavem Votrubou na Drážním úřadě ČR
   - Formulář JOB (5 000 Kč) a Licence dopravce (20 000 Kč, 20s lhůta nebo výběrová káva)
   - Kvalifikační zkouška strojvedoucích z předpisu SŽ D1 (`D1QuestionBank`, 12 otázek)
   - Správa zaměstnanců a mzdy: strojvedoucí (38 000 Kč), vlakvedoucí (35 000 Kč), průvodčí (28 000 Kč)
   - Pravidla povinného obsazení souprav posádkou (`CrewRules.evaluateCrew`)

6. [**06. Trofeje, žebříčky a hodnocení**](06_TROFEJE_A_ZEBRICKY.md)
   - Systém 12 herních úspěchů (`AchievementCatalog`) a jejich bonusy ke spokojenosti cestujících
   - Žebříček 6 konkurenčních dopravců (`CarrierCatalog`: ND, BJ, LRI, VMV, HŠD, SLŽ)
   - Výpočet celkového bodového skóre dopravce (`GameState.currentScore`)
   - Síň slávy (Hall of Fame), správa uložených pozic v Hlavním menu a Nekonečný režim (Endless Mode)

7. [**07. Příručka vývojáře**](07_PRIRUCKA_VYVOJARE.md)
   - Kompletní strom souborů projektu v Android Studio / Gradle
   - Spouštění jednotkových, simulačních a Robolectric testů (`EconomySimulationTest`, `TenderEconomyTest`, `GameEventSystemTest`, `SeasonManagerTest`, `ExampleRobolectricTest`)
   - Návod na přidání nového vozidla, tratě a náhodné události
   - Práce s obrazovými assety vozidel (`VehicleImage` & `assets/trains/`), ikonami a testovacími značkami (`testTag`)

8. [**08. Technický audit a stabilizace aplikace**](08_STABILIZACE_A_AUDIT.md)
   - Přehled perzistence, dvoustupňové zálohy (`saved_state_backup`, `saved_state_pre_restore`) a ochrany poškozených dat
   - Systémová pravidla zálohování Android (`backup_rules.xml`, `data_extraction_rules.xml`)
   - Zásady ochrany soukromí (lokální data, volitelné Play Hry a In-App Updates, bez reklam a sledování) a atomická ochrana herních akcí

9. [**09. Audit a vyvážení herní ekonomiky**](09_EKONOMIKA_AUDIT.md)
   - Matematické vstupy ekonomiky v13.0 a 30denního provozního cyklu
   - Opravy balančních exploitů (dynamické ceny oprav, limity bankovních úvěrů, trakční kompatibilita, výpověď smluv, guardy bankrotu)
   - Výsledky simulačních a tendrových testů

---

## 🚀 Rychlý přehled projektu

- **Název aplikace**: Dopravce (v osobní dopravě)
- **Verze**: `13.0` (`versionCode = 13`)
- **Application ID**: `com.aistudio.dopravce.xkpzwa`
- **Platforma**: Android 7.0+ (minSdk `24`, targetSdk / compileSdk `36`)
- **Jazyk**: Kotlin (Java 11 bytecode target)
- **UI Framework**: Jetpack Compose + Material Design 3 + Dispatch Design System
- **Architektura**: Single-Activity, MVVM, Unidirectional Data Flow (UDF)
- **Stav**: Plně funkční offline železniční simulátor s volitelnou délkou kampaně (12 / 36 kol nebo Nekonečný režim)
