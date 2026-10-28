# 07. Příručka vývojáře (Developer Guide)

Tento manuál je určen pro vývojáře rozšiřující funkcionalitu aplikace **Dopravce**, přidávající nový obsah (vozidla, linky, události) nebo provádějící údržbu a testování kódu.

---

## 1. Struktura projektu

Zdrojové kódy v `app/src/main/java/com/example/dopravce/` jsou organizovány podle domén:

```
com/example/
├── MainActivity.kt                      # Hlavní aktivita, Compose scaffolding, navigace
├── ui/theme/                            # Barevná schémata, typografie, tvary (Material 3)
└── dopravce/
    ├── model/                           # Neměnné datové třídy a katalogy
    │   ├── TrainModel.kt                # Vozidla, katalogy hnacích a tažených vozidel
    │   ├── RailwayRoute.kt              # Tratě, linky, aktivní smlouvy, kalkulace vlkm
    │   ├── GameState.kt                 # Ústřední herní stav a vyhodnocovací modely
    │   ├── PersonnelModel.kt            # Strojvedoucí, průvodčí, otázky D1, pravidla posádek
    │   ├── Achievement.kt               # Definice trofejí a podmínek odemčení
    │   ├── CompanyResources.kt          # Doplňkové palubní služby (káva, Wi-Fi, klima)
    │   ├── GameEvent.kt                 # Mimořádnosti na trati a volby hráče
    │   └── LeaderboardModel.kt          # Konkurenční dopravci a Síň slávy
    ├── viewmodel/
    │   └── GameViewModel.kt             # Aplikační byznys logika a herní simulace
    ├── data/
    │   └── GameRepository.kt            # Serializace do JSON v SharedPreferences
    ├── story/
    │   └── DrazniUradStory.kt           # Dialogový strom pro Kolo 0 na Drážním úřadě
    ├── games/
    │   └── PlayGamesManager.kt          # Abstrakce Google Play Games s bezpečným fallbackem
    └── ui/
        ├── components/                  # Znovupoužitelné Compose komponenty
        │   ├── FinancialTopBar.kt       # Stavový panel (pokladna, palivo, vozidla, linky)
        │   ├── FuelShortageDialog.kt    # Dialog pro rychlý dokup paliva
        │   ├── EventDialog.kt           # Modální okno řešení mimořádné události
        │   ├── TutorialDialog.kt        # Rychlý průvodce hrou pro nováčky
        │   └── PrivacyPolicyDialog.kt   # Zásady ochrany osobních údajů
        └── screens/                     # Samostatné obrazovky aplikace
            ├── DashboardScreen.kt       # Dispečink
            ├── DepotScreen.kt           # Vozové depo a bazar
            ├── RoutesScreen.kt          # Linky a soutěže
            ├── PersonnelScreen.kt       # Správa personálu
            ├── FinanceScreen.kt         # Finance, palivo a půjčky
            ├── SummaryScreen.kt         # Finanční a provozní uzávěrka kola
            ├── AchievementsScreen.kt    # Úspěchy a trofeje
            ├── LeaderboardScreen.kt     # Žebříček dopravců
            ├── DrazniUradScreen.kt      # Drážní úřad
            └── GameOverScreen.kt        # Konec hry / Síň slávy
```

Assety se nachází v `app/src/main/assets/`:
- `trains/` – pixelartové / vektorové bitmapy vlaků (`810.bmp`, `754.bmp`, `163.bmp` atd.).
- `documentation/` – tato technická a herní dokumentace ve formátu Markdown.

---

## 2. Spouštění testů a sestavení

### Lokální testy na JVM (Robolectric)
Projekt obsahuje sadu integračních a jednotkových testů v `app/src/test/java/com/example/ExampleRobolectricTest.kt`.
Spuštění testů:
```bash
gradle :app:testDebugUnitTest
```
Všechny testy musí projít (0 failures, 0 errors).

### Kompilace a sestavení APK
Pro ověření bezchybnosti kódu a sestavení balíčku:
```bash
gradle assembleDebug
```
nebo přes nástroj `compile_applet`.

---

## 3. Postup pro přidání nového vlaku

1. Otevřete `com/example/dopravce/model/TrainModel.kt`.
2. Do objektu `TrainCatalog` přidejte novou definici `TrainSpecification`:
   ```kotlin
   val SPEC_680 = TrainSpecification(
       id = "spec_680",
       modelName = "Řada 680",
       nickname = "Pendolino",
       kind = VehicleKind.UNIT,
       traction = TractionType.ELECTRIC,
       seats = 330,
       baseReliability = 94,
       isLowFloor = false,
       purchaseCost = 5_500_000L,
       minResaleValue = 3_000_000L,
       fuelPer100Km = 320.0, // kWh
       maintenancePerKm = 34.0,
       description = "Sedmivozová naklápěcí jednotka pro prémiové expresní spoje.",
       hasEtcsDefault = true,
       canRetrofitEtcs = true
   )
   ```
3. Přidejte instanci do seznamu `TrainCatalog.allUnits` a `TrainCatalog.allTrainSpecs`.
4. Vložte odpovídající obrázek (např. `680.bmp` o rozměrech cca 280×120 px) do složky `app/src/main/assets/trains/`.
5. Volitelně přidejte generování tohoto stroje do bazaru v `generateUsedMarketListings()`.

---

## 4. Postup pro přidání nové linky

1. Otevřete `com/example/dopravce/model/RailwayRoute.kt`.
2. Do objektu `RouteCatalog` přidejte novou instanci `RailwayRoute`:
   ```kotlin
   val ROUTE_R15 = RailwayRoute(
       id = "route_r15",
       code = "R15",
       category = RouteCategory.FAST,
       name = "Praha – Ústí n.L. – Most – Cheb",
       fromStation = "Praha hl.n.",
       toStation = "Cheb",
       distanceKm = 245,
       dailyTrips = 8,
       traction = TractionType.ELECTRIC,
       avgPassengerDemand = 160,
       requiredCapacity = 150,
       requiresLowFloor = false,
       requiresEtcs = true,
       trackRentalCost = 72.0,
       subsidyPerVlKm = 98.0,
       ticketPrice = 185.0,
       description = "Krušnohorský rychlík spojující podkrušnohorskou pánev s metropolí.",
       difficulty = "Střední",
       availableFromRound = 2
   )
   ```
3. Zařaďte instanci do `RouteCatalog.allRoutes`.

---

## 5. Zásady testovatelnosti a Compose TestTags

- Všechny interaktivní elementy (tlačítka pro nákup, dialogy, tabulky) musí obsahovat `Modifier.testTag("nazev_prvku")`.
- Texty a popisky jsou centralizovány v `res/values/strings.xml` nebo v doménových modelech s českou diakritikou.
- Zachovávejte konzistentní Material 3 zaoblení rohů (`RoundedCornerShape(12.dp)` až `16.dp`).
