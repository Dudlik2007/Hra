# 07. Příručka vývojáře (Developer Guide)

Tento manuál je určen pro vývojáře rozšiřující funkcionalitu aplikace **Dopravce**, přidávající nová vozidla, tratě, události či provádějící údržbu a testování kódu.

---

## 1. Struktura projektu (verze 17.0)

Zdrojové kódy v `app/src/main/java/com/example/` jsou rozděleny do těchto balíčků:

```
com/example/
├── MainActivity.kt                             # Hlavní aktivita, navigace (BottomBar/NavigationRail), dialogy
├── ui/theme/                                   # Color.kt, Shape.kt, Spacing.kt, Theme.kt, Type.kt
└── dopravce/
    ├── model/                                  # Neměnné datové modely a katalogy
    │   ├── Achievement.kt                      # Katalog 28 trofejí (AchievementCatalog)
    │   ├── CommercialNetwork.kt                # Mapa ČR pro komerční linky (85 bodů, 126 úseků, Dijkstra)
    │   ├── CompanyResources.kt                 # Doplňkové služby, úvěry (BankLoan), ceny paliv (FuelPrices)
    │   ├── CrewManagement.kt                   # Automatické přidělování posádek (CrewDispatchEngine)
    │   ├── GameEvent.kt                        # Katalog 18 událostí, adaptivní pravděpodobnost, cooldowny
    │   ├── GameState.kt                        # Ústřední stav hry, customCommercialRoutes, resolveRoute, skóre
    │   ├── LeaderboardModel.kt                 # 6 AI dopravců (CarrierCatalog) a Síň slávy
    │   ├── MinigameModels.kt                   # 5 dispečerských miniher a jejich scénáře (MinigameType)
    │   ├── PersonnelModel.kt                   # Strojvedoucí (trakce/ETCS), doprovod, banka 12 otázek D1, CrewRules
    │   ├── RailwayRoute.kt                     # 68 smluvních tratí (RouteCatalog) a ActiveContract
    │   ├── SeasonModels.kt                     # Roční období (Season, SeasonDateMode, SeasonManager)
    │   ├── TrainComposition.kt                 # Sestavování souprav (TrainCompositionHelper)
    │   ├── TrainModel.kt                       # 30 specifikací vozidel (TrainCatalog), opravy a bazar
    │   ├── infrastructure/
    │   │   └── InfrastructureTariff.kt         # Sazebník SŽ 2027 (Příloha C) a segmenty tratí
    │   └── route/
    │       ├── RouteResultModels.kt            # Historie výsledků linek a odhad nákladů tendru
    │       └── RouteTenderModels.kt            # Modely výběrových řízení a smluv konkurence
    ├── engine/economy/                         # Čistě kotlinovský ekonomický výpočetní engine
    │   ├── AiCarrierBiddingEngine.kt           # Dynamické podávání konkurenčních nabídek AI
    │   ├── CommercialEconomyEngine.kt          # Komerční linky: 0–180 % jízdné, elasticita a simulace kola
    │   ├── InfrastructureCostCalculator.kt     # Kalkulace poplatku SŽ dle hrubé hmotnosti a zastávek
    │   ├── TenderCostEstimateCalculator.kt     # Plán souprav, elasticita jízdného a odhad nákladů
    │   └── TenderEvaluationEngine.kt           # Vícekriteriální vyhodnocení tendrů
    ├── viewmodel/
    │   └── GameViewModel.kt                    # Aplikační byznys logika a herní simulace
    ├── data/
    │   └── GameRepository.kt                   # Serializace/deserializace JSON do SharedPreferences + zálohy
    ├── story/
    │   └── DrazniUradStory.kt                  # Dialogový strom Kola 0 na Drážním úřadě
    ├── games/
    │   └── PlayGamesManager.kt                 # Integrace Google Play Games v2 s lokálním fallbackem
    ├── updates/
    │   ├── AppUpdateManagerHelper.kt           # Kontrola aktualizací přes Google Play In-App Updates
    │   └── VersionTracker.kt                   # Lokální historie verzí a odklad upozornění (dopravce_version_prefs)
    └── ui/
        ├── components/                         # Znovupoužitelné Compose komponenty, mapa a dialogy
        │   ├── AnimatedTrainRunner.kt          # Animovaný vlak v UI
        │   ├── CommercialNetworkMap.kt         # Zoomovatelná mapa ČR a plánovač komerčních linek
        │   ├── ConductorHireDialog.kt          # Nábor vlakvedoucích a průvodčích
        │   ├── CrewCoverageComponents.kt       # Přehled pokrytí linek posádkami
        │   ├── DispatchDesignSystem.kt         # Sdílené Design System komponenty (DispatchCard, DispatchButton)
        │   ├── DriverLicenseDialog.kt          # Žádost o licenci strojvedoucího, trakce, ETCS a zkouška D1
        │   ├── EventDialog.kt                  # Dvoufázové okno události (skryté dopady + výsledek)
        │   ├── FinancialTopBar.kt              # Horní lišta s pokladnou, zásobami a rychlými akcemi
        │   ├── FuelShortageDialog.kt           # Dialog pro dokup chybějícího paliva před kolem
        │   ├── PrivacyPolicyDialog.kt          # Zásady ochrany soukromí (lokální data, Play Hry, In-App Updates)
        │   ├── SeasonalAtmosphereOverlay.kt    # Částicové sezónní efekty na Canvasu
        │   ├── TenderCompetitionArenaDialog.kt # Animovaná aréna vyhodnocení tendru proti AI
        │   ├── TutorialDialog.kt               # Úvodní průvodce hrou
        │   ├── UpdatePromptComponents.kt       # UI dialog pro dostupnou aktualizaci aplikace
        │   ├── VehicleImage.kt                 # Dynamické načítání obrázků vozidel z assets/trains/
        │   └── minigames/                      # 5 interaktivních dispečerských miniher
        │       ├── BrakingMinigame.kt
        │       ├── CompositionMinigame.kt
        │       ├── DiagnosticsMinigame.kt
        │       ├── MinigameHostDialog.kt
        │       ├── RoutingMinigame.kt
        │       └── ShuntingMinigame.kt
        └── screens/                            # Samostatné obrazovky aplikace
            ├── MainMenuScreen.kt               # Úvodní menu, správa záloh a sezónní nastavení
            ├── DashboardScreen.kt              # Dispečink
            ├── DepotScreen.kt                  # Hlavní rozcestník Depa
            ├── depot/                          # Modulární podobrazovky Depa
            │   ├── DepotDialogs.kt
            │   ├── MyVehiclesView.kt
            │   ├── NewVehiclesView.kt
            │   ├── TrainFormationView.kt
            │   └── UsedMarketView.kt
            ├── RoutesScreen.kt                 # Moje linky, Tendry, Komerční (mapa) a Konkurence
            ├── TenderBidScreen.kt              # Celostránkové podání nabídky do výběrového řízení
            ├── PersonnelScreen.kt              # Správa strojvedoucích, vlakvedoucích a průvodčích
            ├── FinanceScreen.kt                # Palivo, doplňkové služby a bankovní úvěry
            ├── finance/
            │   └── FinanceComponents.kt        # Komponenty obrazovky Finance
            ├── SummaryScreen.kt                # Uzávěrka kola
            ├── AchievementsScreen.kt           # Úspěchy a trofeje (28)
            ├── LeaderboardScreen.kt            # Žebříček dopravců a Síň slávy
            ├── DrazniUradScreen.kt             # Drážní úřad (Kolo 0)
            └── GameOverScreen.kt               # Konec hry / Endless Mode
```

### Assety a zdroje:
- `app/src/main/assets/trains/` – obrázky vozidel: `163.bmp`, `383.bmp`, `640.png`, `749.bmp`, `754.bmp`, `810.bmp`, `814.bmp`, `844.bmp`, `bdmtee.bmp`, `Bdmteeo294.gif`, `bmz.bmp`, `btax.bmp` (+ `README.txt`).
- `app/src/main/assets/play_games_achievements_import/` – export metadat a ikon 28 trofejí pro Google Play Console.
- `app/src/main/res/drawable/` – ilustrační bannery (`img_depot_workshop.jpg`, `img_hero_railway.jpg`, `img_office_ministry.jpg`, `img_station_hub.jpg`) a adaptivní ikona aplikace (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`).
- `app/src/main/assets/documentation/` – tato technická a herní dokumentace.

---

## 2. Spouštění testů a sestavení

Testovací sada v `app/src/test/java/com/example/` aktuálně obsahuje **13 testovacích tříd** (celkem **157 testů**):
- **Čisté JVM unit testy** (běží i v offline prostředí):
  - `TenderEconomyTest.kt` (14 testů) – sazebník SŽ 2027, kalkulátor tendrů, elasticita jízdného, vyhodnocení soutěží.
  - `GameEventSystemTest.kt` (11 testů) – katalog 18 událostí, adaptivní spouštění, cooldowny, vážený výběr, minihry, atomický zámek a bankrot.
  - `SeasonManagerTest.kt` (6 testů) – určování ročních období podle data i herního kola.
  - `CommercialEconomyAndNetworkUnitTest.kt` (3 testy) – Dijkstrův pathfinding v síti ČR, vyhledávání stanic, komerční cenotvorba `0 %–180 %` a simulace bez dotací.
  - `FullEconomyAuditSimulationTest.kt` (3 testy) – dlouhodobé bilanční scénáře ekonomiky.
  - `ExampleUnitTest.kt` (1 test) – základní sanity test.
- **Robolectric testy** (vyžadují Android runtime JAR z cache/Maven):
  - `EconomySimulationTest.kt` (46 testů) – ekonomické simulace, opravy, úvěry, výpočty kol.
  - `ExampleRobolectricTest.kt` (44 testů) – perzistence v `GameRepository`, migrace starých save formátů, zálohy, bezpečnost enumů, UI contract tagy.
  - `AiCompetitorBiddingTest.kt` (12 testů) – chování a nabídky AI konkurence.
  - `AchievementsAndPlayGamesTest.kt` (5 testů) – 28 úspěchů a fallback Play Games v2.
  - `CrewManagementTest.kt` (5 testů) – pravidla posádek a `CrewDispatchEngine`.
  - `CommercialRoutesTest.kt` (4 testy) – kompletní E2E tok komerční linky od 1. kola přes `GameViewModel` a `GameRepository`.
  - `VersionTrackerTest.kt` (3 testy) – evidence verzí a odkládání aktualizací.

Spuštění testů a kompilace:
```bash
gradle :app:testDebugUnitTest
gradle assembleDebug
```
Poznámka: V offline sandbox prostředí bez přístupu k externím repozitářům nebo při HTTP 429 limitaci Maven Central mohou Robolectric testy při chybějícím lokálním `android-all` JARu selhat, zatímco čisté JVM unit testy (`TenderEconomyTest`, `GameEventSystemTest`, `SeasonManagerTest`, `CommercialEconomyAndNetworkUnitTest`, `FullEconomyAuditSimulationTest`, `ExampleUnitTest`) lze spolehlivě spouštět parametrem `--tests`.

---

## 3. Návody pro přidání nového obsahu

### A. Přidání nového vozidla
1. Otevřete `com/example/dopravce/model/TrainModel.kt`.
2. V `TrainCatalog` vytvořte novou konstantu `TrainSpecification` (nezapomeňte nastavit `weightTons` pro správný výpočet SŽ 2027 a `hasEtcsDefault` / `canRetrofitEtcs`).
3. Přidejte ji do seznamu `TrainCatalog.allSpecs` (automaticky se tím zpřístupní v Depu i v bazaru ojetých vozidel).
4. Vložte obrázek pojmenovaný podle ID nebo řady (např. `680.bmp` či `680.png`) do `app/src/main/assets/trains/` – `VehicleImage` automaticky podporuje `.bmp`, `.png`, `.webp`, `.jpg`, `.jpeg` i `.gif`.

### B. Přidání nové smluvní tratě nebo uzlu komerční sítě
1. **Smluvní tendrová trať**: Otevřete `com/example/dopravce/model/RailwayRoute.kt`, definujte `RailwayRoute` a zaregistrujte ji v `RouteCatalog.allRoutes`.
2. **Dopravní bod / úsek pro komerční linky**: Otevřete `com/example/dopravce/model/CommercialNetwork.kt`, přidejte uzel do `CzechCommercialNetwork.nodes` (normalizované souřadnice `0f..1f` v obrysu ČR) a propojovací hrany do `CzechCommercialNetwork.segments` včetně délky, elektrizace a příznaku ETCS.

### C. Přidání nové náhodné události
1. Otevřete `com/example/dopravce/model/GameEvent.kt`.
2. Definujte novou konstantu `GameEvent` s kategorií (`EventCategory`), závažností (`EventSeverity`), `minRound`, `cooldownRounds`, `probabilityWeight`, volitelnou `requiredTraction` a minimálně 3 rozdílnými `EventOption`.
3. Přidejte ji do `EventCatalog.allEvents` a doplňte její dynamickou lokalizaci na linku v metodě `EventCatalog.generateEventForActiveRoute(...)`.

---

## 4. Zásady testovatelnosti a UI standardy

- Všechny interaktivní elementy Compose musí nést unikátní `Modifier.testTag("nazev_prvku")` ve formátu `snake_case`.
- Všechny obrázky a ikony mimo čistě dekorativních musí mít smysluplný `contentDescription`.
- Minimální dotyková plocha interaktivních tlačítek je **48 dp**.
- Při modifikaci datových tříd ukládaných v `GameRepository` vždy používejte bezpečné `opt*()` čtení s výchozími hodnotami, aby zůstala zachována kompatibilita se staršími uloženými pozicemi (a pamatujte na pořadí parsování `customCommercialRoutes` před `activeContracts`).
