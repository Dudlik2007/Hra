# Koncepční a implementační návrh modernizace: Vozový park

**Projekt:** Dopravce v osobní dopravě  
**Technický rámec:** Android (Kotlin, Jetpack Compose, Material 3, SharedPreferences JSON perzistence)  
**Dokument:** Analytická, koncepční a implementační studie (Revize 2 dle připomínek)  
**Režim:** Analyticko-plánovací fáze (žádné zdrojové soubory zatím nebyly modifikovány)

---

## Část 1 – Analýza současného stavu

### 1.1. Obrazovka `DepotScreen.kt` a uživatelské rozhraní
- **Současná navigace:** Vstup do depa je řízen přes `AppScreen.DEPOT` v `MainActivity.kt` (spodní navigační lišta na telefonech, `NavigationRail` na tabletech). Zobrazovaný název je v současnosti „Depo“ s barvou `ModuleDepotColor` (`Color(0xFF0D9488)`).
- **Struktura záložek:** `PrimaryTabRow` nabízí 3 záložky:
  1. *Moje soupravy* (`tab_my_trains`): Zobrazuje vlastněná vozidla rozdělená na `leadUnits` (vozidla s `spec.canLeadTrain == true`, která nejsou nikde zapojena jako vagon) a `unattachedCars` (samostatné osobní/přípojné vozy bez spřažení).
  2. *Nová vozidla* (`tab_catalog_trains`): Katalog 11 modelů s filtračními chipy (*Vše*, *Jednotky*, *Lokomotivy*, *Vozy*).
  3. *Bazar ojetin* (`tab_used_trains`): Seznam 4 vygenerovaných ojetin.
- **Funkce dostupné u vozidla:**
  - Přejmenování přes `IconButton` (modální `AlertDialog` s `OutlinedTextField`).
  - Indikátor stavu opotřebení (`conditionPercent`) s barevným `LinearProgressIndicator`.
  - Tlačítko dílenské opravy na 100 % (zobrazuje se, pokud `conditionPercent < 100`).
  - Tlačítko prodeje vozidla za zůstatkovou cenu s potvrzovacím dialogem.
  - Dovybavení palubním ETCS L2 (350 000 Kč) a Wi-Fi (60 000 Kč).
  - Sestavování: Tlačítko „Připojit vůz“ otevírá dialog volných vagonů (`leadUnitToAttachCar`), ikona „Odpojit“ odebírá vagon ze seznamu `attachedCarIds`.

### 1.2. Datový model a vazby (`TrainModel.kt`, `GameState.kt`, `GameRepository.kt`)
- **Fyzická vozidla:** Všechna vlastněná fyzická vozidla jsou uložena v jediném seznamu `state.ownedTrains: List<OwnedTrainUnit>`.
- **Jak je v kódu realizována souprava:** Souprava v současnosti **nemá vlastní datovou třídu**. Je reprezentována pouze implicitně: vedoucí vozidlo (`spec.canLeadTrain`) má ve svém atributu `attachedCarIds: List<String>` seznam identifikátorů připojených vozidel.
- **Perzistence (`GameRepository.kt`):** Seznam `ownedTrains` se ukládá do SharedPreferences jako JSON pole. Každé vozidlo ukládá: `id`, `specId`, `customName`, `conditionPercent`, `assignedRouteId`, `totalKilometers`, `hasEtcs`, `hasWifi`, `attachedCarIds`.

### 1.3. Analýza současného Bazaru ojetin
- **Současná implementace v `TrainModel.kt`:**
  - Funkce `TrainCatalog.generateUsedMarketListings(seed: Int): List<UsedTrainListing>`.
  - Využívá pseudonáhodný generátor `java.util.Random((seed * 7919 + 42).toLong())`.
  - **Kritický limit:** Kód v současnosti generuje **přesně a pouze 4 pevně definované šablony nabídek**:
    1. Vůz 810 (Bazar) – stav 54–72 %, sleva cca 40–50 %
    2. Vůz 810 (Depo výprodej) – stav 62–78 %, sleva cca 30–45 %
    3. Přívěs Btax (Přívěs) – stav 50–72 %, fixní cena 52 % z nového
    4. Jednotka 814/914 Regionova – stav 58–74 %, fixní cena 55 % z nového
  - Lokomotivy (749, 754, 163, 383) ani dálkové vozy (Bdmtee, Bmz) se v současném bazaru **vůbec nevyskytují**.
  - Obnova trhu: Probíhá pouze manuálně voláním `viewModel.refreshUsedMarket()`, které zvýší seed (`state.currentRound + 1`). Při přechodu kola se bazar automaticky neobměňuje.

---

## Část 2 – Nedostatky a příležitosti ke zlepšení

1. **Směšování fyzických vozidel a souprav:** Hráč v současném depu nevidí jasný rozdíl mezi fyzickým inventářem a provozní soupravou.
2. **Nemožnost spřahovat více jednotek:** V současnosti lze připojit pouze `PASSENGER_CAR`. Není možné spojit 2 motorové vozy 810 nebo dvě Regionovy 814 do soupravy pro vytíženou trať.
3. **Absence samostatných lokomotiv v bazaru:** Hráč může koupit ojetý motorák, ale ojetou Bardotku či Brejlovce současný bazar vůbec neumí nabídnout.
4. **Roztříštěnost správy linek:** Část přiřazování probíhá v Linkách, část v Depu.
5. **Vizuální rozpor s OCC Dispečinkem:** Depo používá světlé, výškově předimenzované karty, které neodpovídají SCADA/OCC stylu zavedenému ve Fázi 4.

---

## Část 3 – Cílová struktura Vozového parku a dělba odpovědností

### 3.1. Navigační integrace
- **Uživatelský název:** Položka se na obrazovce přejmenuje na **„Vozový park“** (v horní liště, spodním menu i v tabletovém NavigationRailu).
- **Interní identifikátor:** Zůstane striktně zachován stávající identifikátor **`AppScreen.DEPOT`**. Tím eliminujeme riziko rozbití stavových automatů, navigačních testů a serializace.

### 3.2. Čtyři specializovaná pracovní okna
Vozový park bude rozdělen do čtyř specializovaných oken:

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                       VOZOVÝ PARK (OCC FLEET CONSOLE)                       │
├───────────────────┬───────────────────┬───────────────────┬─────────────────┤
│ 1. SESTAVOVÁNÍ    │  2. MOJE VOZIDLA  │  3. NOVÁ VOZIDLA  │    4. BAZAR     │
│    SOUPRAV        │     (Evidence)    │     (Katalog)     │     OJETIN      │
└───────────────────┴───────────────────┴───────────────────┴─────────────────┘
```

### 3.3. Závazná pravidla pro datovou strukturu souprav a vozidel
Na základě vašeho upřesnění platí následující **striktní pravidla**:
1. **Žádná duplikace fyzických vozidel:** Souprava nevytváří nová fyzická vozidla. Souprava je pouze **logickým sdružením (consist)** existujících fyzických vozidel vlastněných hráčem.
2. **Jednoznačná reference:** Každé vozidlo existuje v `state.ownedTrains` právě jednou. Souprava na něj odkazuje jeho unikátním `id`.
3. **Moje vozidla – fyzický inventář:** V okně *Moje vozidla* jsou fyzická vozidla členěna do kategorií:
   - *Jednotky / motorové vozy*
   - *Lokomotivy*
   - *Vozy*
4. **Moje vozidla – zobrazení Souprav:** Záložka *Soupravy* v okně *Moje vozidla* slouží výhradně jako **pasivní přehledová evidence vytvořených sestav** (kolik vozidel zahrnují, kde jezdí, v jakém jsou celkovém stavu). Nelze zde soupravy upravovat, rozebírat ani přiřazovat na linky.
5. **Rozebrání soupravy:** Probíhá výhradně v okně *Sestavování souprav*. Při rozpuštění soupravy zůstávají všechna jednotlivá vozidla plně ve vlastnictví hráče a stanou se volnými pro nová spřažení.
6. **Přiřazování k linkám:** Sestavená souprava se přiřazuje na linku v okně *Sestavování souprav*. V okně *Linky a soutěže* zůstává zachován přímý výběr již hotových sestavených souprav.

---

## Část 4 – Konkrétní návrh jednotlivých obrazovek a rozložení

Rozhraní je navrženo jako **železniční dispečerská konzole (Railway OCC / SCADA)**:
- Tmavý podklad (`#0A192F`, `#0F172A`, `#1E293B`), tenké technické linky (`#334155`).
- Kompaktní informační hustota: tabulková čísla, LED indikátory (`DispatchConsoleLed`), žádné zbytečně nafouknuté karty.

### 4.1. Okno A: Sestavování souprav (Train Formation Terminal)

#### Rozložení na mobilním telefonu:
```
┌──────────────────────────────────────────────────────────┐
│ [SESTAVOVÁNÍ]  [MOJE VOZIDLA]  [NOVÁ VOZIDLA]  [BAZAR]   │
├──────────────────────────────────────────────────────────┤
│ PROVOZNÍ SOUPRAVY                    [+ Sestavit soupravu]│
│ Celkem: 3 soupravy · 2 na linkách · 1 v záloze            │
├──────────────────────────────────────────────────────────┤
│ ┌──────────────────────────────────────────────────────┐ │
│ │ 🟢 SOUPRAVA #1: Rychlík Otava          [NA LINCE R14]│ │
│ │ Řazení: [383 Vectron]═[Bmz]═[Bmz]═[Bmz]═[Bmz]        │ │
│ │ Sedadla: 264 míst · 4 vozy · Spotřeba: 352 kWh/100km │ │
│ │ Kondice: 94 % · ETCS L2: Aktivní · Wi-Fi: Ano        │ │
│ │ [Upravit řazení]   [Změnit linku]   [Rozpustit sestavu]│ │
│ └──────────────────────────────────────────────────────┘ │
│ ┌──────────────────────────────────────────────────────┐ │
│ │ 🟡 SOUPRAVA #2: Posázavský motorák       [V ZÁLOZE]  │ │
│ │ Řazení: [810 452]═[Btax 012]═[810 511]               │ │
│ │ Sedadla: 152 míst · 3 vozy · Spotřeba: 80 l/100km    │ │
│ │ Kondice: 78 % · ETCS: Chybí · Wi-Fi: Ne              │ │
│ │ [Upravit řazení]   [Nasadit na linku] [Rozpustit]    │ │
│ └──────────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────┘
```

#### Dok sestavování nové soupravy (Interaktivní dialog/panel):
- **1. Hnací vozidla (Čelo vlaku):** Seznam volných lokomotiv a jednotek. Možnost zvolit 1 lokomotivu nebo spřáhnout 2 jednotky (např. 810 + 810).
- **2. Přípojné vozy:** Seznam volných nezařazených vozů (Btax, Bdmtee, Bmz). Tlačítka `[+ Připojit]` přidávají vůz do schématu vlaku.
- **3. Souhrnná kontrola:** Okamžitý přepočet sedadel, hmotnosti/spotřeby, trakční kompatibility (nelze řadit elektrický expresní vůz s vytápěním 3 kV za lehký motorák 810) a personálního požadavku.
- **4. Tlačítko:** `[ Potvrdit a vytvořit soupravu ]`.

#### Rozložení na tabletu (Master-Detail):
- V levém sloupci (40 % šířky) je vertikální seznam všech vytvořených souprav s barevnými statusy.
- V pravém sloupci (60 % šířky) je detail vybrané soupravy: vizuální grafické schéma všech vozů vedle sebe, podrobná telemetrie spotřeby, soupis jednotlivých inventárních čísel a akční tlačítka.

---

### 4.2. Okno B: Moje vozidla (Centrální evidence a údržba)

Horní část obsahuje konzolový segmentový přepínač:
```
[ SOUPRAVY (3) ]  [ JEDNOTKY (4) ]  [ LOKOMOTIVY (2) ]  [ VOZY (6) ]
```

#### Způsob zobrazení seznamů:
Použity jsou **kompaktní technické řádky** s vysokou informační hustotou:

1. **Záložka Soupravy (pouze pasivní monitoring):**
   - Kompaktní přehled hotových sestav: název, přiřazená linka, celková kapacita, průměrný stav.
   - Informační štítek: *„Pro úpravu řazení přejděte do okna Sestavování souprav.“*
   - Odkaz/tlačítko: `[ Otevřít v Sestavování souprav ➔ ]`.
2. **Záložky Jednotky, Lokomotivy a Vozy (Fyzický inventář):**
   - Každý řádek obsahuje:
     - Miniaturu/ikonu řady + inventární označení (např. *754.028 „Brejlovec“*).
     - Technický stav: numericky v % + miniaturní LED (`🟢 95 %` / `🟡 71 %` / `🔴 55 %`).
     - Stav nasazení: štítek `Zařazeno v: Souprava #1` vs. `Volné v depu`.
     - Výbavu: piktogramy `[ETCS]` a `[Wi-Fi]`.
     - Nájezd km a aktuální účetní hodnotu.
   - **Rychlé akce na řádku:**
     - Pokud `stav < 100 %`: tlačítko `[ Oprava (Kč) ]`.
     - Tlačítko `[ Detail / Správa ]` (otevře spodní list nebo rozbalí řádek).
3. **Podoba detailu vozidla:**
   - Možnost přejmenování vlastního označení.
   - Tlačítka modernizace: `[ Dovybavit ETCS L2 (350 000 Kč) ]`, `[ Instalovat Wi-Fi (60 000 Kč) ]`.
   - Tlačítko odprodeje vozidla: `[ Prodat za X Kč ]` (aktivní pouze pro volná vozidla nezařazená v provozované soupravě; pokud je vozidlo v soupravě, tlačítko je zablokováno s vysvětlením *„Nejprve vyjměte vůz ze soupravy“*).

---

### 4.3. Okno C: Nová vozidla (Katalog z výroby)

- **Filtrační segment:** `[ Vše ]  [ Jednotky / Motoráky ]  [ Lokomotivy ]  [ Osobní vozy ]`.
- **Prezentace nabídky:**
  - Technické karty se srovnávacími parametry: kapacita sedadel, spolehlivost (70–97 %), trakce, spotřeba, nízkopodlažnost.
  - Vizuální zobrazení modelu (`VehicleImage`).
  - Pořizovací cena s dynamickým porovnáním proti stavu bankovního účtu:
    - Zelená cena: hráč má dostatek hotovosti.
    - Červená cena: nedostatek financí + zobrazení chybějící částky.
  - Tlačítko: `[ Zakoupit nové vozidlo za X Kč ]`.

---

### 4.4. Okno D: Bazar ojetých vozidel

Detailní návrh vycházející z auditu kódu a vašich požadavků:

1. **Počet nabídek a rozsah:**
   - Doporučujeme **8 až 12 současně dostupných inzerátů** (proti současným 4).
   - Nabídka bude rozdělena do garantovaných slotů:
     - 3–4x motorové vozy a jednotky (řady 810, 814, ojediněle 844)
     - 2–3x motorové a elektrické lokomotivy (řady 749, 754, 163, ojediněle 383)
     - 3–5x přípojné a dálkové osobní vozy (Btax, Bdmtee, Bmz)
2. **Algoritmus obměny nabídek:**
   - **Kompletní generační obměna na začátku každého kola:** V metodě `GameViewModel.executeRound()` se seznam `usedMarketListings` plně nahradí nově vygenerovaným seznamem odvozeným z nového seedu (`roundNumber * 31 + 17`).
   - **Zachování ručního obnovení:** Tlačítko `[ Obnovit inzerci dep ]` zůstane zachováno pro situaci, kdy hráč v daném kole nenašel vyhovující vozidlo (s volitelným drobným poplatkem za inzerci např. 5 000 Kč, nebo bezplatně).
   - **Ochrana proti opakování:** Generátor použije tabulku různých dep a dopravců (např. *Depo Rakovník*, *Severočeská dráha*, *Výprodej Správy tratí*) a generuje náhodná inventární čísla a poznámky prodejců.
3. **Korelace stavu a ceny:**
   - Technický stav: náhodně v rozmezí 45 % až 78 %.
   - Nájezd kilometrů: 150 000 km až 850 000 km.
   - Cenový vzorec:
     $$\text{Cena ojetiny} = \text{purchaseCost} \times \left(0.40 + \frac{\text{conditionPercent}}{100} \times 0.28\right)$$
     *(Příklad: Vůz za 1 000 000 Kč ve stavu 60 % stojí cca 568 000 Kč; ve stavu 75 % stojí cca 610 000 Kč).*
4. **Vizuální podoba inzerátu v SCADA stylu:**
   - Výrazný odpočet slevy: `[-42 %]`.
   - Výstražný indikátor kondice: žlutá nebo červená LED s varováním: *„Před nasazením na trať doporučen dílenský servis“*.
   - Autentická poznámka: např. *„Odstaveno z tratě 162, plně pojízdné, opotřebené nápravové převodovky.“*

---

## Část 5 – Datová a technická architektura

### 5.1. Návrh datových struktur

```kotlin
// 1. Fyzické vlastněné vozidlo (zůstává páteří inventáře)
data class OwnedTrainUnit(
    val id: String,
    val specId: String,
    val customName: String,
    val conditionPercent: Int = 100,
    val assignedRouteId: String? = null,
    val totalKilometers: Long = 0,
    val attachedCarIds: List<String> = emptyList(), // Zpětná kompatibilita JSON perzistence
    val hasEtcs: Boolean = false,
    val hasWifi: Boolean = false
)

// 2. Logická souprava (sdružení existujících fyzických vozidel bez duplikace majetku)
data class TrainComposition(
    val id: String,
    val customName: String,
    val leadVehicleIds: List<String>, // Podpora 1 lokomotivy nebo 2 spřažených jednotek
    val attachedCarIds: List<String>,  // Reference na fyzické vozy
    val assignedRouteId: String? = null
)
```

### 5.2. Zpětná kompatibilita a bezpečnost ukládání
1. **Ochrana stávajících herních pozic:**
   - Stávající záznamy v SharedPreferences obsahují pole `ownedTrains`.
   - V `GameRepository.kt` bude implementována **deterministická migrace**:
     Při načtení starého JSONu, který neobsahuje pole `compositions`, se automaticky vytvoří virtuální souprava pro každé vozidlo, které má neprázdné `attachedCarIds` nebo je přiřazeno k lince.
   - Žádný save se nepoškodí, žádné vozidlo se neztratí.
2. **Kalkulace ekonomiky a personálu:**
   - `totalFleetValue` sčítá výhradně fyzická vozidla v `ownedTrains`. Souprava nemá vlastní majetkovou hodnotu (její hodnota je součtem jejích fyzických vozů), čímž je vyloučena jakákoliv duplikace majetku v rozvaze.
   - Spotřeba `calculateFuelRequirement` a posádky `getCrewStatusForContract` budou čerpat z aktivních souprav.

---

## Část 6 – Způsob zobrazení na různých typech zařízení

| Prvek rozhraní | Mobilní telefon (Portrait) | Tablet (Landscape / Expanded) |
| :--- | :--- | :--- |
| **Navigace mezi 4 okny** | Horizontální segmentový pás v záhlaví se 4 záložkami. | Fixní levý sub-panel nebo záložkový pás s texty a ikonami. |
| **Sestavování souprav** | Seznam karet pod sebou; kliknutí na „Sestavit“ otevře plnoobrazovkový průvodce dokem. | Dvousloupcový velín: vlevo seznam souprav, vpravo interaktivní kolejové schéma s volnými vozidly. |
| **Moje vozidla** | 4 sub-záložky, kompaktní řádky s horizontálním scrollováním parametrů; kliknutí rozbalí panel údržby. | Matice nebo přehledná tabulka s pevnými sloupci (Název, Řada, Stav %, Linka, Akce). |
| **Bazar** | Sloupec 8–12 karet ojetin s rychlým nákupem. | Mřížka 2 sloupců s detailními technickými listy vedle sebe. |

---

## Část 7 – Detailní 7etapový plán implementace (Fáze 5B)

Podle vašich pokynů je implementace rozdělena do 7 přísně oddělených etap s kontrolními body:

### Etapa 1: Příprava nové struktury Vozového parku a interní navigace
- **Cíl:** Přejmenovat uživatelskou položku na „Vozový park“ při zachování interního `AppScreen.DEPOT`, připravit skelet se 4 přepínatelnými pracovními okny.
- **Dotčené soubory:** `MainActivity.kt`, `DepotScreen.kt`.
- **Verifikace integrity dat:** Spuštění testů `ExampleRobolectricTest.kt`. Ověření, že navigace funguje na mobilu i tabletu a žádná jiná obrazovka není ovlivněna.

### Etapa 2: Rozdělení současných funkcí mezi čtyři pracovní okna
- **Cíl:** Rozdělit kód z jedné obří komponenty do 4 specializovaných composables (`TrainFormationWindow`, `MyVehiclesWindow`, `NewVehiclesWindow`, `UsedMarketWindow`).
- **Dotčené soubory:** `DepotScreen.kt`, případně dedikované soubory v `ui/screens/depot/`.
- **Verifikace integrity dat:** Ověření, že všechna existující vozidla se správně zobrazují a žádná akce (prodej, oprava) nezmizela.

### Etapa 3: Sestavování souprav a kontrola vazeb vozidel
- **Cíl:** Implementace tvorby souprav, spřahování jednotek a lokomotiv s vozy, vizuální kolejové schéma a rozebírání souprav bez duplikace fyzických vozů.
- **Dotčené soubory:** `GameViewModel.kt`, `TrainModel.kt`, `TrainFormationWindow.kt`.
- **Verifikace integrity dat:** Testy spřažení: rozebrání soupravy vrátí všechna vozidla jako volná v inventáři, celkový počet vlastněných vozidel v `ownedTrains` se nemění.

### Etapa 4: Moje vozidla (Centrální evidence a údržba)
- **Cíl:** 4 evidenční kategorie (*Soupravy* – pasivní monitoring, *Jednotky*, *Lokomotivy*, *Vozy*), oprava na 100 %, instalace ETCS a Wi-Fi, prodej pouze volných vozů.
- **Dotčené soubory:** `MyVehiclesWindow.kt`, `GameViewModel.kt`.
- **Verifikace integrity dat:** Ověření výpočtu celkové hodnoty vozového parku `totalFleetValue` – nesmí dojít k dvojímu zápočtu vozidel zapojených v soupravách.

### Etapa 5: Katalog nových vozidel
- **Cíl:** Přehledný SCADA katalog továrních vozidel se srovnávacími metrikami a nákupem se 100% kondicí.
- **Dotčené soubory:** `NewVehiclesWindow.kt`.
- **Verifikace integrity dat:** Test nákupu: odečet financí z pokladny, vytvoření nové jednotky s unikátním ID v `ownedTrains`.

### Etapa 6: Rozšíření a obměna Bazaru
- **Cíl:** Rozšíření generátoru na 8–12 nabídek pokrývajících jednotky, lokomotivy i vozy; kompletní obměna při každém herním kole; zachování ručního tlačítka obnovení.
- **Dotčené soubory:** `TrainModel.kt`, `GameViewModel.kt`, `UsedMarketWindow.kt`.
- **Verifikace integrity dat:** Test přechodu kola: po `executeRound` se vygenerují nové inzeráty, staré neprodané se nahradí, zakoupené zůstávají hráči.

### Etapa 7: Finální vizuální sjednocení a testování
- **Cíl:** Kompletní sladění s design systémem SCADA/OCC, doladění tabletového zobrazení, verifikace `WindowInsets` a spuštění testovací sady.
- **Dotčené soubory:** `DepotScreen.kt`, `RoutesScreen.kt` (kontrola přímého výběru hotových souprav), `ExampleRobolectricTest.kt`.
- **Verifikace integrity dat:** `gradle :app:testDebugUnitTest` + `compile_applet`. Ověření kompatibility se starými uloženými hrami.

---

## Část 8 – Shrnutí parametrů Bazaru k vašemu posouzení

Na základě vašich připomínek předkládáme ke schválení konkrétní doporučené hodnoty pro Bazar:

| Parametr Bazaru | Současný stav | Doporučený návrh k vašemu schválení |
| :--- | :--- | :--- |
| **Počet dostupných nabídek** | 4 nabídky | **8 až 12 nabídek** současně |
| **Zastoupené kategorie** | Jen 810, 814 a Btax | **Všechny kategorie:** jednotky (3–4x), lokomotivy (2–3x), vozy (3–5x) |
| **Četnost obměny** | Pouze na ruční kliknutí | **Automaticky každé kolo nová nabídka** + ponecháno ruční tlačítko |
| **Rozsah technického stavu** | 50–78 % | **45–78 %** (pod 60 % je výstraha pro nutný servis) |
| **Cenová hladina** | Fixní koeficienty v kódu | **Sleva 30 % až 60 %** přímo úměrná opotřebení dle vzorce |

---

## Část 9 – Otevřená rozhodnutí a další krok

Všechny zásadní principy byly zapracovány:
1. **Fyzická vozidla vs. Soupravy:** Fyzicky existují pouze jednotky, lokomotivy a vozy. Souprava je logický consist bez duplikace.
2. **Navigace:** Interní `AppScreen.DEPOT` zachován, UI název „Vozový park“.
3. **Linky:** V Linkách zůstává přímý výběr již hotových souprav.
4. **Verze aplikace:** Zůstává neměnná (`versionCode = 9`, `versionName = "9.0"` dle zadání).
5. **Kód projektu:** Zůstává 100% netknutý.

*Tento přepracovaný návrh a 7etapový plán je připraven k vaší finální autorizaci před zahájením programátorských prací.*
