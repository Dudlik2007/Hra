# 07. Příručka vývojáře (Developer Guide)

Tento manuál je určen pro vývojáře rozšiřující funkcionalitu aplikace **Dopravce**, přidávající nová vozidla, tratě, události či provádějící údržbu a testování kódu.

---

## 1. Struktura projektu (verze 13.0)

Zdrojové kódy v `app/src/main/java/com/example/` jsou rozděleny do těchto balíčků:

```
com/example/
├── MainActivity.kt                             # Hlavní aktivita, navigace (BottomBar/NavigationRail), dialogy
├── ui/theme/                                   # Color.kt, Shape.kt, Spacing.kt, Theme.kt, Type.kt
└── dopravce/
    ├── model/                                  # Neměnné datové modely a katalogy
    │   ├── Achievement.kt                      # Katalog 12 trofejí (AchievementCatalog)
    │   ├── CompanyResources.kt                 # Doplňkové služby, úvěry (BankLoan), ceny paliv (FuelPrices)
    │   ├── GameEvent.kt                        # Katalog 14 událostí, cooldowny, vážený výběr (EventCatalog)
    │   ├── GameState.kt                        # Ústřední stav hry, RoundSummary, výpočet paliva a skóre
    │   ├── LeaderboardModel.kt                 # 6 AI dopravců (CarrierCatalog) a Síň slávy
    │   ├── PersonnelModel.kt                   # Strojvedoucí, doprovod, banka 12 otázek D1, CrewRules
    │   ├── RailwayRoute.kt                     # 69 tratí (RouteCatalog) a aktivní smlouvy
    │   ├── SeasonModels.kt                     # Roční období (Season, SeasonDateMode, SeasonManager)
    │   ├── TrainComposition.kt                 # Sestavování souprav (TrainCompositionHelper)
    │   ├── TrainModel.kt                       # 15 specifikací vozidel (TrainCatalog), opravy a bazar
    │   ├── infrastructure/
    │   │   └── InfrastructureTariff.kt         # Sazebník SŽ 2027 (Příloha C) a segmenty tratí
    │   └── route/
    │       ├── RouteResultModels.kt            # Historie výsledků linek a odhad nákladů tendru
    │       └── RouteTenderModels.kt            # Modely výběrových řízení a smluv konkurence
    ├── engine/economy/                         # Čistě kotlinovský ekonomický výpočetní engine
    │   ├── InfrastructureCostCalculator.kt     # Kalkulace poplatku SŽ dle hrubé hmotnosti a zastávek
    │   ├── TenderCostEstimateCalculator.kt     # Plán souprav, elasticita jízdného a odhad nákladů
    │   └── TenderEvaluationEngine.kt           # Vícekriteriální vyhodnocení tendrů a AI nabídky
    ├── viewmodel/
    │   └── GameViewModel.kt                    # Aplikační byznys logika a herní simulace
    ├── data/
    │   └── GameRepository.kt                   # Serializace/deserializace JSON do SharedPreferences + zálohy
    ├── story/
    │   └── DrazniUradStory.kt                  # Dialogový strom Kola 0 na Drážním úřadě
    ├── games/
    │   └── PlayGamesManager.kt                 # Integrace Google Play Games v2 s lokálním fallbackem
    └── ui/
        ├── components/                         # Znovupoužitelné Compose komponenty a dialogy
        │   ├── AnimatedTrainRunner.kt          # Animovaný vlak v UI
        │   ├── DispatchDesignSystem.kt         # Sdílené Design System komponenty (DispatchCard, DispatchButton)
        │   ├── DriverLicenseDialog.kt          # Žádost o licenci strojvedoucího a zkouška D1
        │   ├── EventDialog.kt                  # Dvoufázové okno události (skryté dopady + výsledek)
        │   ├── FinancialTopBar.kt              # Horní lišta s pokladnou, zásobami a rychlými akcemi
        │   ├── FuelShortageDialog.kt           # Dialog pro dokup chybějícího paliva před kolem
        │   ├── PrivacyPolicyDialog.kt          # Zásady ochrany soukromí (lokální data, Play Hry, In-App Updates)
        │   ├── SeasonalAtmosphereOverlay.kt    # Částicové sezónní efekty na Canvasu
        │   ├── TenderCompetitionArenaDialog.kt # Animovaná aréna vyhodnocení tendru proti AI
        │   ├── TutorialDialog.kt               # Úvodní průvodce hrou
        │   └── VehicleImage.kt                 # Dynamické načítání obrázků vozidel z assets/trains/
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
            ├── RoutesScreen.kt                 # Linky, výběrová řízení a přehled konkurence
            ├── PersonnelScreen.kt              # Správa strojvedoucích, vlakvedoucích a průvodčích
            ├── FinanceScreen.kt                # Palivo, doplňkové služby a bankovní úvěry
            ├── SummaryScreen.kt                # Uzávěrka kola
            ├── AchievementsScreen.kt           # Úspěchy a trofeje
            ├── LeaderboardScreen.kt            # Žebříček dopravců a Síň slávy
            ├── DrazniUradScreen.kt             # Drážní úřad (Kolo 0)
            └── GameOverScreen.kt               # Konec hry / Endless Mode
```

### Assety a zdroje:
- `app/src/main/assets/trains/` – obrázky vozidel: `163.bmp`, `383.bmp`, `640.png`, `749.bmp`, `754.bmp`, `810.bmp`, `814.bmp`, `844.bmp`, `bdmtee.bmp`, `Bdmteeo294.gif`, `bmz.bmp`, `btax.bmp` (+ `README.txt`).
- `app/src/main/res/drawable/` – ilustrační bannery (`img_depot_workshop.jpg`, `img_hero_railway.jpg`, `img_office_ministry.jpg`, `img_station_hub.jpg`) a adaptivní ikona aplikace (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`).
- `app/src/main/assets/documentation/` – tato technická a herní dokumentace.

---

## 2. Spouštění testů a sestavení

Testovací sada v `app/src/test/java/com/example/` aktuálně obsahuje **6 testovacích tříd** (celkem **109 testů**):
- `EconomySimulationTest.kt` (45 testů) – ekonomické simulace, opravy, úvěry, výpočty kol.
- `ExampleRobolectricTest.kt` (40 testů) – perzistence v `GameRepository`, migrace starých save formátů, zálohy, bezpečnost enumů.
- `TenderEconomyTest.kt` (12 testů) – sazebník SŽ 2027, kalkulátor tendrů, elasticita jízdného, vyhodnocení soutěží.
- `SeasonManagerTest.kt` (6 testů) – určování ročních období podle data i herního kola.
- `GameEventSystemTest.kt` (5 testů) – katalog 14 událostí, cooldowny, vážený výběr, deterministický `randomSource`, ochrana proti dvojitému vyhodnocení a bankrot.
- `ExampleUnitTest.kt` (1 test) – základní sanity test.

Spuštění testů a kompilace:
```bash
gradle :app:testDebugUnitTest
gradle assembleDebug
```
Poznámka: V offline sandbox prostředí bez přístupu k externím repozitářům mohou Robolectric testy při prvním stahování artefaktů selhat, zatímco čisté JVM unit testy (`GameEventSystemTest`, `TenderEconomyTest`, `SeasonManagerTest`, `EconomySimulationTest`) lze spouštět jednotlivě parametrem `--tests`.

---

## 3. Návody pro přidání nového obsahu

### A. Přidání nového vozidla
1. Otevřete `com/example/dopravce/model/TrainModel.kt`.
2. V `TrainCatalog` vytvořte novou konstantu `TrainSpecification` (nezapomeňte nastavit `weightTons` pro správný výpočet SŽ 2027 a `hasEtcsDefault` / `canRetrofitEtcs`).
3. Přidejte ji do seznamu `TrainCatalog.allSpecs` (automaticky se tím zpřístupní v Depu i v bazaru ojetých vozidel).
4. Vložte obrázek pojmenovaný podle ID nebo řady (např. `680.bmp` či `680.png`) do `app/src/main/assets/trains/` – `VehicleImage` automaticky podporuje `.bmp`, `.png`, `.webp`, `.jpg`, `.jpeg` i `.gif`.

### B. Přidání nové tratě
1. Otevřete `com/example/dopravce/model/RailwayRoute.kt`.
2. V `RouteCatalog` definujte `RailwayRoute` (kategorie `SUBURBAN`, `FAST` nebo `EXPRESS`, správná `traction`, `requiresEtcs`, `requiresLowFloor` a `availableFromRound`).
3. Zaregistrujte ji v `RouteCatalog.allRoutes`. Objednatel (`determineAuthority`) i výchozí zastávky pro sazebník SŽ (`getDefaultSegmentForRoute`) se přiřadí automaticky.

### C. Přidání nové náhodné události
1. Otevřete `com/example/dopravce/model/GameEvent.kt`.
2. Definujte novou konstantu `GameEvent` s kategorií (`EventCategory`), závažností (`EventSeverity`), `minRound`, `cooldownRounds`, `probabilityWeight`, volitelnou `requiredTraction` a minimálně 3 rozdílnými `EventOption`.
3. Přidejte ji do `EventCatalog.allEvents` a doplňte její dynamickou lokalizaci na linku v metodě `EventCatalog.generateEventForActiveRoute(...)`.

---

## 4. Zásady testovatelnosti a UI standardy

- Všechny interaktivní elementy Compose musí nést unikátní `Modifier.testTag("nazev_prvku")` ve formátu `snake_case`.
- Všechny obrázky a ikony mimo čistě dekorativních musí mít smysluplný `contentDescription`.
- Minimální dotyková plocha interaktivních tlačítek je **48 dp**.
- Při modifikaci datových tříd ukládaných v `GameRepository` vždy používejte bezpečné `opt*()` čtení s výchozími hodnotami, aby zůstala zachována kompatibilita se staršími uloženými pozicemi.
