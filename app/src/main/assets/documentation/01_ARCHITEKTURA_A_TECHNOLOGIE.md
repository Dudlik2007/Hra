# 01. Architektura a technologie

Tento dokument detailně popisuje softwarovou architekturu, použité knihovny, modulární rozdělení kódu a datové toky v aplikaci **Dopravce** (verze 13.0).

---

## 1. Architektonický přehled (MVVM & UDF)

Aplikace je postavena na doporučeném vzoru pro moderní Android: **Model-View-ViewModel (MVVM)** s jednosměrným tokem dat (**Unidirectional Data Flow – UDF**) a oddělenou ekonomickou výpočetní vrstvou.

```
┌────────────────────────────────────────────────────────────────┐
│                        UI LAYER (Compose)                      │
│  MainActivity ───► Navigace (AppScreen) / Screens / Dialogs    │
│  ↑                   │ (Uživatelské akce / Eventy)            │
│  │ (StateFlow)       ▼                                         │
├────────────────────────────────────────────────────────────────┤
│                        VIEWMODEL LAYER                         │
│  GameViewModel                                                 │
│  - StateFlow<GameState>                                        │
│  - StateFlow<AppScreen>                                        │
│  - StateFlow<List<HallOfFameRecord>>                           │
│  - StateFlow<String?> (userMessage)                            │
│  - StateFlow<Boolean> (showMainMenuOnStart)                    │
├────────────────────────────────────────────────────────────────┤
│                    DOMAIN & ECONOMY ENGINE                     │
│  InfrastructureCostCalculator (Sazebník SŽ 2027, Příloha C)    │
│  TenderCostEstimateCalculator (Odhad nákladů a elasticity)     │
│  TenderEvaluationEngine       (Vícekriteriální tendry a AI)    │
├────────────────────────────────────────────────────────────────┤
│                      DATA & MODEL LAYER                        │
│  GameRepository (Serializace/Deserializace JSON SharedPrefs)   │
│  Katalogy: TrainCatalog, RouteCatalog, EventCatalog,           │
│            AchievementCatalog, CarrierCatalog, D1QuestionBank  │
│  Doménové modely: GameState, OwnedTrainUnit, ActiveContract... │
└────────────────────────────────────────────────────────────────┘
```

### Klíčové principy:
1. **Jediný zdroj pravdy (Single Source of Truth)**: Veškerý herní stav je soustředěn v neměnné datové třídě `GameState`.
2. **Imutabilita**: Každá operace vytváří novou instanci `GameState` pomocí `.copy(...)`.
3. **Reaktivita**: `MutableStateFlow<GameState>` emituje aktualizace do Compose UI odebíraného pomocí `collectAsStateWithLifecycle()`.
4. **Bezpečný fallback výpočtů**: Ekonomický engine (`engine/economy/`) je čistě v Kotlinu bez závislosti na Android SDK, takže jej lze deterministicky testovat v rychlých JVM unit testech.

---

## 2. Uživatelské rozhraní (Jetpack Compose)

Celé rozhraní je napsáno v **Jetpack Compose** bez použití XML layoutů.

### Theming a Dispatch Design System
- **Material 3 + vlastní Dispatch paleta (`ui/theme/`)**:
  - `Color.kt`, `Type.kt`, `Shape.kt`, `Spacing.kt`, `Theme.kt`
  - *Základní tmavé plochy*: `DispatchDarkBase` (`#0A192F`), `DispatchNavySurface` (`#0F172A`), `DispatchPanel` (`#132238`), `DispatchCardSurface` (`#1E293B`)
  - *Stavové barvy*: `SignalGreen` / `DispatchStatusPositive` (`#10B981`), `SignalAmber` / `DispatchStatusWarning` (`#F59E0B`), `SignalRed` / `DispatchStatusCritical` (`#EF4444` / `#E11D48`), `DispatchStatusInfo` (`#0284C7`)
  - *Modulové akcenty*: Každá hlavní sekce má vlastní identifikační barvu (`ModuleDispatchColor`, `ModuleDepotColor`, `ModuleRoutesColor`, `ModulePersonnelColor`, `ModuleFinanceColor`, `ModuleOfficeColor`, `ModuleLeaderboardColor`)
- **SDílené komponenty (`ui/components/DispatchDesignSystem.kt`)**: Jednotná tlačítka (`DispatchButton`), karty (`DispatchCard`), stavové čipy a hlavičky.
- **Responzivní a adaptivní rozložení (`MainActivity.kt`)**:
  - Podpora bezokrajového zobrazení pomocí `enableEdgeToEdge()` a `WindowInsets.safeDrawing`.
  - Na telefonech (`maxWidth < 720.dp`) se používá spodní `NavigationBar`, na tabletech (`maxWidth >= 720.dp`) boční `NavigationRail`.
  - Na obrazovce `RoutesScreen` je celá stránka sjednocena do jednoho plynule rolovatelného kontejneru (`LazyColumn`), takže se při posunu posouvá celá obrazovka včetně banneru a filtrů.

### Sezónní atmosféra (`SeasonModels.kt` & `SeasonalAtmosphereOverlay.kt`)
- Aplikace obsahuje systém čtyř ročních období (`SPRING`, `SUMMER`, `AUTUMN`, `WINTER`) vypočítávaný přes `SeasonManager.determineSeason(...)` buď podle reálného data (`SeasonDateMode.REAL_DATE`), nebo podle herního kola (`SeasonDateMode.GAME_ROUND`, kdy 1 kolo = 1 měsíc).
- V `MainMenuScreen` vykresluje `SeasonalAtmosphereOverlay` na `Canvas` částicové efekty (sněžení, padající listí, okvětní lístky, sluneční třpyt) s možností zapnutí/vypnutí či volby režimu.

### Struktura obrazovek (`AppScreen`)
Navigace je řízena stavem `StateFlow<AppScreen>` v `GameViewModel` s ošetřením systémového tlačítka Zpět (`BackHandler`):

| Obrazovka (`AppScreen`) | Účel a funkce |
|---|---|
| `MAIN_MENU` | Úvodní obrazovka (`MainMenuScreen`), pokračování v uložené kariéře, založení nové hry (12 / 36 kol / Nekonečný režim), správa záloh, nastavení a sezónní atmosféra |
| `DASHBOARD` | Hlavní dispečink (`DashboardScreen`), rychlý přehled paliva, vozového parku, aktivních linek, spuštění vyhodnocení kola a návod |
| `STORY_OFFICE` | Drážní úřad (`DrazniUradScreen`) – Kolo 0 s radou Ing. Votrubou, žádost o JOB, vyřízení licence dopravce |
| `DEPOT` | Modulárně rozdělené Vozové depo (`DepotScreen` + `ui/screens/depot/`): `MyVehiclesView`, `NewVehiclesView`, `UsedMarketView`, `TrainFormationView`, `DepotDialogs` |
| `ROUTES` | Železniční síť a soutěže (`RoutesScreen`), aktivní smlouvy, výběrová řízení krajů a MDČR, přehled tratí obsazených konkurencí a `TenderCompetitionArenaDialog` |
| `PERSONNEL` | Nábor a správa strojvedoucích (včetně zkoušky D1 v `DriverLicenseDialog`), vlakvedoucích a průvodčích (`PersonnelScreen`) |
| `FINANCE` | Nákup nafty, elektřiny a kávy, doplňkové palubní služby, bankovní úvěry a jejich předčasné splácení (`FinanceScreen`) |
| `LEADERBOARD` | Žebříček dopravců (hráč vs. 6 AI dopravců) a Síň slávy (`LeaderboardScreen`) |
| `ACHIEVEMENTS` | Katalog 12 herních úspěchů a trofejí (`AchievementsScreen`) |
| `SUMMARY` | Finanční a provozní uzávěrka právě ukončeného kola (`SummaryScreen`) |
| `GAME_OVER` | Konec kampaně nebo bankrot (`GameOverScreen`), zápis do Síně slávy a možnost pokračovat v Nekonečném režimu |

---

## 3. Správa stavu (`GameViewModel`)

Třída `GameViewModel` rozšiřuje `AndroidViewModel` a řídí veškerou herní logiku:
- `val gameState: StateFlow<GameState>` – kompletní neměnný stav hry.
- `val currentScreen: StateFlow<AppScreen>` – aktivní obrazovka.
- `val hallOfFame: StateFlow<List<HallOfFameRecord>>` – seznam historických rekordů.
- `val userMessage: StateFlow<String?>` – jednorázové zprávy pro `Snackbar`.
- `val showMainMenuOnStart: StateFlow<Boolean>` – předvolba zobrazení hlavního menu při spuštění aplikace.
- Deterministické testování je umožněno přes `randomSource` a `setRandomSource(random)`.

### Automatická perzistence:
Každá důležitá akce (nákup/prodej/oprava vlaku, sestavení soupravy, podání nabídky do tendru, nábor personálu, řešení události, vyhodnocení kola) volá metodu `persist()`, která asynchronně ukládá `GameState` do `GameRepository`.

---

## 4. Datová vrstva a perzistence (`GameRepository`)

Aplikace ukládá herní stav a Síň slávy lokálně do privátních `SharedPreferences` pod názvem `"dopravce_game_prefs"` ve formátu **JSON** (pomocí `org.json.JSONObject` a `JSONArray`).

### Klíče v `SharedPreferences`:
- `saved_state` – aktuální uložená pozice.
- `saved_state_backup` – automatická záloha předchozí platné pozice vytvářená před každým novým zápisem.
- `saved_state_pre_restore` – záloha původní primární pozice před obnovením ze zálohy (`restoreBackupSafely()`).
- `saved_state_corrupted` – forenzní archivace nečitelného JSONu při selhání deserializace.
- `hall_of_fame` – pole záznamů Síně slávy.
- `show_main_menu_on_start` – boolean nastavení zobrazení úvodního menu.

### Ukládané entity v `GameState`:
- Základní parametry firmy: název, `hasChosenInitialName`, hotovost, zásoby nafty/elektřiny/kávy, reputace, spokojenost, oprávnění (`hasSafetyCertificate`, `hasTransportLicense`), režim kampaně (`maxRounds`, `isEndlessMode`, `gameModeRounds`).
- Vozový park (`ownedTrains`), bazar (`usedMarketListings`), palubní služby (`activeServices`) a bankovní úvěry (`activeLoans`).
- Smlouvy a tendry: aktivní smlouvy hráče (`activeContracts`), otevřené soutěže (`availableTenders`), podané nabídky (`submittedBids`), smlouvy konkurence (`competitorContracts`) a historie výsledků linek (`roundResultsHistory`, ukládá se posledních 50 záznamů v JSONu).
- Události: rozpracovaná aktivní událost (`currentActiveEvent`), poslední výsledek (`lastEventOutcome`) a mapa čekacích dob (`eventCooldowns`).
- Zaměstnanci (`drivers`, `conductors`), poslední souhrn kola (`lastRoundSummary`) a odemčené trofeje (`unlockedAchievementIds`).

---

## 5. Google Play Hry a lokální režim (`PlayGamesManager`)

Integrace **Google Play Games Services v2** je zapouzdřena v objektu `PlayGamesManager` (projekt `893684509185`):
- **Volitelná cloudová synchronizace a bezpečný fallback**: Pokud hráč není přihlášen ke Google Play Hrám nebo zařízení nemá Služby Google Play k dispozici, aplikace běží bez omezení v lokálním režimu bez pádů.
- Po dobrovolném přihlášení se odemčené úspěchy synchronizují se službou Google Play Hry; lokální úspěchy (`AchievementCatalog`) i žebříčky (`HallOfFameRecord` a `CarrierCatalog`) fungují plně lokálně i offline.
