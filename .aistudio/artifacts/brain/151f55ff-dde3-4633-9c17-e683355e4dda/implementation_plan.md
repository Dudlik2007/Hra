# Dopravce v osobní dopravě – Příběhová manažerská hra

Komplexní příběhová a simulační hra pro Android vytvořená v Jetpack Compose na motivy konceptu Matěje Brdičky. Hráč se ujímá role zakladatele a ředitele nové soukromé železniční společnosti, prochází nástrahami Drážního úřadu v Kole 0, získává bezpečnostní certifikaci a licenci, soutěží v tendrech o krajské a dálkové linky, nakupuje a nasazuje pestrý vozový park a řeší provozní mimořádnosti české železnice.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> Na základě vašich odpovědí v úvodním rozhovoru je plán postaven na následujících klíčových volbách:

- **Potvrzený herní režim:** Kampaň pro jednoho hráče s hlubokým interaktivním příběhem, postupnými kapitolami (Kolo 0 až Kolo N) a ukládáním postupu.
- **Zpracování Kola 0 (Úřední zahájení):** Interaktivní větvený příběhový dialog s úředníkem Drážního úřadu (včetně správního poplatku 5 000 Kč a 20 000 Kč, luštění/ověření textu Jednotného osvědčení o bezpečnosti a „kávy pro úředníka“).
- **Vizuální a herní styl:** Moderní železniční dispečerský styl s reálnými technickými parametry (kapacity, spolehlivost, trakce, nízkopodlažnost, nafta/elektřina, náklady na vl/km).

---

## 1. Přehled a herní koncept

Hra věrně simuluje fungování nezávislého dopravce v osobní železniční dopravě:

- **Startovní pozice (Kolo 0):**
  - Finanční kapitál: **1 000 000 Kč**
  - Vozový park: **2× Motorový vůz řady 810** (kapacita 48 míst, spolehlivost 70 %, vysokopodlažní, naftová trakce)
  - Suroviny / zásoby: Zásoba nafty, káva pro úředníka, propagační materiály
  - Úkoly: Získat **Jednotné osvědčení o bezpečnosti (Single Safety Certificate)** a **Licenci k provozování drážní dopravy**
- **Rozvoj dopravce (Kolo 1 a další):**
  - Výběrová řízení na linky (výpočet nákladů, nabídková cena za vl/km, kapacitní a ekologické požadavky)
  - Nákup a financování vozidel (lokomotivy, osobní vozy, elektrické a motorové jednotky jako RegioShark, Panter, CityElefant)
  - Palivové a energetické hospodářství (nákup nafty a trakční elektřiny při kolísajících cenách)
  - Doplňkové služby pro cestující (Wi-Fi, káva / minibar, zásuvky 230V, klimatizace)
  - Mimořádné události (výluky Správy železnic, poruchy 810, námraza na trolejích, hokejový zápas – nával cestujících)
  - Finanční uzávěrka kola: tržby, dotace za vl/km, poplatky za dopravní cestu, pokuty a bonusy za přesnost

```
┌────────────────────────────────────────────────────────────────────────┐
│                          HERNÍ SMYČKA KOLA                             │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 1. RANNÍ BRIEFING & ZPRÁVY ZE ŽELEZNICE                                │
│    - Stav účtu, přehled linek, počasí a provozní výhled                │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 2. SPRÁVA SPOLEČNOSTI & DEPO                                           │
│    - Nákup paliva/energie, servis vozidel, doplňkové služby            │
│    - Nákup/leasing vozidel (Motoráky, Jednotky, Lokomotivy)            │
│    - Úvěry a bankovní operace                                          │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 3. LINKY & VÝBĚROVÁ ŘÍZENÍ                                             │
│    - Přiřazení souprav na trasy podle kapacity a trakce                │
│    - Podávání nabídek do nových krajských výběrových řízení            │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 4. DENNÍ PROVOZ & MIMOŘÁDNÉ UDÁLOSTI                                   │
│    - Interaktivní rozhodování při zpoždění, poruše nebo přetlaku       │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 5. VEČERNÍ VYHODNOCENÍ KOLA                                            │
│    - Tržby z jízdenek + dotace za vlkm - náklady na naftu/energii      │
│    - Poplatek SŽ za dopravní cestu, bonusy / pokuty za zpoždění        │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Uživatelské rozhraní a vizuální design

### Vizuální identita & atmosféra
- **Barevná paleta:**
  - Hluboká železniční modř (`#0F2537`) v kombinaci s technickou antracitovou (`#181E24`) a signální oranžovo-žlutou (`#F59E0B` a `#E11D48` pro výstrahy/zpoždění).
  - Svěží smaragdová (`#10B981`) pro zisk, přesné vlaky a schválené licence.
- **Typografie:**
  - Výrazná technická typografie inspirovaná železničními informačními panely a moderními dispečerskými systémy.
  - Jasná čitelnost číselných údajů (ceny, kapacity, procenta spolehlivosti).
- **Klíčové obrazovky:**
  1. **Dispečink (Přehled):** Přehled financí, aktivních linek, stavu vozového parku a aktuálního kola.
  2. **Drážní úřad (Příběhový režim):** Kancelář úředníka, dialogové volby, zkouška a schvalovací proces.
  3. **Vozové depo:** Katalog vlaků (810, 844 RegioShark, CityElefant, Vectron s vozy Bmz), stav údržby, spotřeba.
  4. **Nabídka linek a Soutěže:** Seznam tratí (např. *Rakovník – Kralovice*, *Plzeň – Klatovy*, *Praha – České Budějovice*), kalkulačka vl/km.
  5. **Mimořádné události & Vyhodnocení:** Karta události s volbou reakce (vyslání náhradní autobusové dopravy NAD, operativní oprava, nasazení záložní 810).

---

## 3. Klíčová rozhodnutí a architektonické principy

1. **Čisté offline uložení stavu (Room Database & SharedPreferences):**
   - Hra je optimalizovaná pro okamžité offline hraní bez nutnosti přihlašování. Hráč se může kdykoliv vrátit ke své rozjeté kariéře.
2. **Bohatý příběhový scénář v českém jazyce:**
   - Autentické železniční reálie v ČR (Drážní úřad, Správa železnic, vl/km, řada 810, Jednotné osvědčení o bezpečnosti, náhradní autobusová doprava).
3. **Plná responzivita a přístupnost:**
   - Podpora kompaktních telefonů i tabletů, velká dotyková tlačítka (min. 48 dp), podpora tmavého motivu.

---

## 4. Technická architektura

```
┌────────────────────────────────────────────────────────────────────────┐
│                           UI LAYER (Compose)                           │
│  ┌───────────────────────┐ ┌───────────────────┐ ┌──────────────────┐  │
│  │ MainDashboardScreen   │ │ DrazniUradDialog  │ │ DepotScreen      │  │
│  └───────────────────────┘ └───────────────────┘ └──────────────────┘  │
│  ┌───────────────────────┐ ┌───────────────────┐ ┌──────────────────┐  │
│  │ RoutesMarketScreen    │ │ EventResolution   │ │ RoundSummaryCard │  │
│  └───────────────────────┘ └───────────────────┘ └──────────────────┘  │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│                         VIEWMODEL & STATE                              │
│  - GameViewModel: StateFlow<GameState> (Finance, Kolo, Události)       │
│  - StoryEngine: Řízení dialogů, licencí a příběhových větví            │
│  - SimulationEngine: Výpočet nákladů na vlkm, zpoždění a tržeb         │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│                        DATA & PERSISTENCE LAYER                        │
│  - Room Database: GameSaveEntity, TrainFleetEntity, RouteContractEntity│
│  - GameRepository: Lokální synchronizace stavu kariéry                 │
│  - Presets & Catalog: Reálné parametry vozidel a tratí ČR              │
└────────────────────────────────────────────────────────────────────────┘
```

---

## Plán realizace v krocích

1. **Nastavení identity aplikace a barev:**
   - Aktualizace `metadata.json` na název „Dopravce v osobní dopravě“
   - Nastavení resources (`strings.xml`, barvy, motivy)
   - Konfigurace aplikační ikony se železničním motivem
2. **Datový model a simulační engine:**
   - Třídy pro vozidla (`TrainType`, `TrainUnit`), linky (`RailwayRoute`), licence (`SafetyCertificate`, `OperatorLicense`), události (`GameEvent`) a celkový stav (`GameState`).
   - Repository a Room databáze pro automatické ukládání postupu.
3. **Příběhový modul Kola 0 (Drážní úřad):**
   - Interaktivní dialogová scéna s úředníkem, ověření bezpečnostního osvědčení (překlad / luštění deklarace), zaplacení poplatků, obdržení licence a přidělení první tratě.
4. **Dispečerský a manažerský modul (Kola 1+):**
   - Správa a nákup vozového parku (legendární 810, jednotky, lokomotivy s vozy).
   - Správa doplňkových služeb (káva, Wi-Fi, zásuvky, minibar).
   - Trh s linkami a soutěžení o nové zakázky.
   - Generátor mimořádných událostí na trati (výluky, poruchy, revizor, nápor cestujících).
   - Finanční uzávěrka kola s detailním rozpadem zisků/ztrát.
5. **Verifikace a sestavení:**
   - Ověření kompilace pomocí `compile_applet`.
