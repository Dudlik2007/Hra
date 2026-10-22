# Redesign UI: Barevné sjednocení, adaptivní rozhraní pro tablety a kontrola paliva

Tento plán přináší kompletní vizuální a ergonomickou proměnu aplikace: odstranění přeplněnosti Dispečinku pomocí čistých rozbalovacích karet, striktní barevné sjednocení všech modulů podle tutoriálu, plně adaptivní rozvržení pro telefony i tablety (spodní lišta vs. postranní NavigationRail s dvoupanelovým zobrazením) a bezpečnostní systém upozornění na nedostatek paliva či elektřiny před výjezdem s možností okamžitého dokupu.

### User Review & Critical Decisions

> [!IMPORTANT]
> V 1. fázi byla na základě vašich odpovědí potvrzena následující klíčová rozhodnutí:
> 
> - **Rozvržení Dispečinku**: Místo jedné přeplněné plochy přejdeme na **čistý stručný souhrn s rozbalovacími detailními kartami (Expandable Cards)** pro provoz, flotilu, finance i tratě.
> - **Kontrola paliva a elektřiny**: Při pokusu o zahájení kola s nedostatečnou zásobou nafty či elektřiny se zobrazí **výstražný dialog s rozpisem chybějících litrů / MWh**, který umožní buď **okamžitý dokup paliva jedním kliknutím**, nebo **pokračování s vědomým rizikem výpadku spojů a penalizací**.
> - **Adaptivní rozhraní pro tablety**: Aplikace dynamicky rozpozná velikost displeje (pomocí WindowSizeClass / BoxWithConstraints) a na tabletech automaticky přepne na **postranní NavigationRail a dvoupanelové zobrazení (List-Detail / Supporting Pane)**.

---

### 1. Přehled a hlavní koncept

- **Co novinka přináší**:
  - **Sjednocená vizuální identita**: Každý modul má pevně přiřazenou barvu odpovídající tutoriálu (Vozové depo – modrá `#1D4ED8`, Personál – fialová `#7C3AED`, Linky – smaragdová `#059669`, Finance – jantarová `#B45309`, Drážní úřad – břidlicová `#334155`, Žebříček – zlatá `#D97706`).
  - **Konec nepřehledného Dispečinku**: Hlavní obrazovka dostane vzdušný „Cockpit“ se základními ukazateli a intuitivně rozbalitelnými kartami (Předodjezdový semafor, Aktivní linky, Rychlé akce).
  - **Tablet-ready (žádné kompromisy)**: Na tabletech a šířkách nad 700 dp se zobrazí postranní navigační sloupec (NavigationRail) a obsah se rozdělí do dvou logických sloupců (přehled vlevo, detaily/grafy/seznamy vpravo), čímž se efektivně využije celá plocha displeje.
  - **Ochrana před uvíznutím vlaků bez paliva**: Inteligentní kalkulace spotřeby nafty a elektřiny pro přiřazené linky v nadcházejícím kole s varovným dialogem, který hráči přesně spočítá chybějící objem a cenu za rychlý nákup.

- **Cílová skupina**: Hráči na telefonech s jednou rukou i na velkých tabletech, kteří chtějí mít v provozu absolutní přehled bez rolování nepřehledných stohů karet.

---

### 2. Uživatelský zážitek a vizuální design (UX & UI)

#### Klíčové průchody aplikací

1. **Čistý a vzdušný Dispečink (Cockpit)**:
   - **Hlavní ukazatele (KPI)**: Celkové jmění, hotovost, spokojenost cestujících a reputace ve formě kompaktního horního přehledu s jemnými barevnými indikátory.
   - **Rozbalovací provozní bloky**:
     - *Karta připravenosti k odjezdu (Semafor)*: Kompaktní stavový proužek; po klepnutí se plynule rozbalí detaily (DÚ licence, soupravy, strojvedoucí, palivo).
     - *Karta provozovaných tratí*: Zobrazuje souhrn (např. 2 linky, 100% obslouženo) s možností rozbalit konkrétní soupravy a zastávky.
     - *Karta ekonomiky a energií*: Souhrn zůstatku nafty a elektřiny s barevným stavem rezerv.
   - **Tlačítko startu kola**: Výrazný akční prvek v barvě SignalAmber se zobrazením čísla kola.

2. **Výstražný dialog nedostatku paliva / elektřiny**:
   - Spustí se při kliknutí na „ZAHÁJIT PROVOZ V KOLE“, pokud `dieselLiters < requiredDiesel` nebo `electricityMWh < requiredElectricity`.
   - Vizuál: Zřetelná jantarovo-červená karta s ikonou `LocalGasStation` / `ElectricBolt`.
   - Zobrazí:
     - Přesně vyčíslený chybějící objem (např. *„Chybí 420 litrů motorové nafty pro linku S6“*).
     - Odhadované náklady na okamžitý nákup.
     - Důsledky výjezdu na sucho: *„Vlaky nevyjedou nebo zůstanou stát na trati, hrozí propad spokojenosti a pokuty od kraje!“*
   - Volby:
     - **„Dokoupit chybějící palivo (X Kč)“** – provede okamžitý nákup a umožní odjezd.
     - **„Přejít do Financí“** – přesměruje hráče na podrobnou správu zásob a úvěrů.
     - **„Riskovat a vyjet bez paliva“** – odehraje kolo se započtením penalizací a výpadků.
     - **„Zrušit a upravit soupravy“** – návrat do dispečinku.

3. **Adaptivní rozhraní pro tablety (Adaptive Tablet Layout)**:
   - **Mobil (< 700 dp)**:
     - Spodní navigační lišta (`NavigationBar`) s barevnými ikonami.
     - Jednosloupcový plynulý vertikální layout.
   - **Tablet (≥ 700 dp)**:
     - Postranní `NavigationRail` s fixní šířkou, velkými pohodlnými ikonami a názvy sekcí.
     - **Dvoupanelové zobrazení**:
       - *Levý panel (45 % šířky)*: Hlavní dispečerský přehled, semafor a start kola.
       - *Pravý panel (55 % šířky)*: Rozbalené provozní linky, stav souprav a rychlé akce.
       - V Depu / Linkách: Levý panel = seznam vlaků/linek, Pravý panel = detail, parametry a akce vybrané soupravy/smlouvy.

#### Barevná paleta (přesně podle tutoriálu)
- **Vozové depo**: `#1D4ED8` (Sytá železniční modrá)
- **Personál & čety**: `#7C3AED` (Královská fialová)
- **Linky & soutěže**: `#059669` (Smaragdová traťová zelená)
- **Finance & palivo**: `#B45309` (Jantarově hnědá)
- **Drážní úřad**: `#334155` (Úřední břidlice)
- **Žebříček dopravců**: `#D97706` (Zlatá trofejní)
- **Pozadí a karty**: `Surface` a `SurfaceVariant` s vysokým kontrastem, jemnými akcentovými linkami a zaoblením 16.dp.

---

### 3. Klíčová produktová rozhodnutí a architektura

- **Rozbalovací karty (AnimatedVisibility / ExpandableCard)**:
  - Zabrání zahlcení hráče 30 čísly najednou. Každá karta má kompaktní „hlavičku“ (stav, ikona, 1 klíčová hodnota) a šipku k rozbalení podrobností. Stav rozbalení si komponenta pamatuje.
- **Dvouúrovňová kalkulace paliva**:
  - `GameViewModel.calculateFuelNeeds()`: Centralizovaná metoda, která vrátí datovou třídu `FuelRequirement(dieselNeeded, electricityNeeded, dieselMissing, electricityMissing, costToRefuel)`.
  - Zajišťuje, že stejná matematika řídí jak Předodjezdový semafor, tak i varovný dialog a samotné vyhodnocení kola.
- **Responzivní kontejner (`BoxWithConstraints`)**:
  - Detekuje `maxWidth >= 720.dp`. Pokud ano, aktivuje `NavigationRail` a dvousloupcový `Row` s váhami `0.45f` a `0.55f`. Žádné roztahování úzkých karet přes celou šířku 12-palcového tabletu.

---

### 4. Technická architektura a datová strategie

#### Systémový diagram architektury

```
┌────────────────────────────────────────────────────────────────────────┐
│                              MainActivity                              │
├────────────────────────────────┬───────────────────────────────────────┤
│    FinancialTopBar (Společný)  │  Detekce šířky (BoxWithConstraints)   │
├────────────────────────────────┼───────────────────────────────────────┤
│                                │                                       │
│    MOBIL (< 720 dp):           │    TABLET (≥ 720 dp):                 │
│    ┌─────────────────────────┐ │    ┌───────┬────────────────────────┐ │
│    │      Scaffold           │ │    │ Nav   │ Dvoupanelový obsah     │ │
│    │ ┌─────────────────────┐ │ │    │ Rail  │ ┌──────────┬─────────┐ │ │
│    │ │ Jednosloupcový      │ │ │    │       │ │ Levý     │ Pravý   │ │ │
│    │ │ přehled s           │ │ │    │ [Depo]│ │ přehled  │ detail  │ │ │
│    │ │ rozbalovacími       │ │ │    │ [Čety]│ │          │         │ │ │
│    │ │ kartami             │ │ │    │ [Link]│ └──────────┴─────────┘ │ │
│    │ └─────────────────────┘ │ │    └───────┴────────────────────────┘ │
│    │ Spodní NavigationBar    │ │                                       │
│    └─────────────────────────┘ │                                       │
└────────────────────────────────┴───────────────────────────────────────┘
                                 │
                                 ▼
                 ┌───────────────────────────────┐
                 │ FuelWarningDialog             │
                 │ - Přesné chybějící litry/MWh  │
                 │ - Tlačítko: Dokoupit palivo   │
                 │ - Tlačítko: Riskovat výpadek  │
                 │ - Tlačítko: Přejít do financí │
                 └───────────────────────────────┘
```

#### Datový model a nové pomocné třídy

1. `FuelRequirement`:
   ```kotlin
   data class FuelRequirement(
       val requiredDiesel: Double,
       val requiredElectricity: Double,
       val missingDiesel: Double,
       val missingElectricity: Double,
       val costToRefuelMissing: Long,
       val isSufficient: Boolean
   )
   ```

2. Nové akce ve `GameViewModel`:
   - `calculateFuelRequirement(): FuelRequirement`
   - `quickRefuelMissingFuel(requirement: FuelRequirement): Boolean` – odečte peníze, doplní přesně chybějící naftu/elektřinu a vrátí úspěch.
   - `executeRoundWithShortage(allowShortage: Boolean)` – pokud hráč potvrdí odjezd bez paliva, spočítá výpadek, sníží tržby a spokojenost cestujících a udělí krajskou pokutu za neodjeté vlakokilometry.

3. Komponenta `ExpandableDashboardCard`:
   - Čistý M3 Surface s hlavičkou, ikonou v tematické barvě modulu, stavovým odznakem a plynulou animací rozbalení (`AnimatedVisibility` se spring interpolací).
