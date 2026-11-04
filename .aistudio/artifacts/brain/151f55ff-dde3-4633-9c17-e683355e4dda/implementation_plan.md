# Implementační plán: Nový systém linek, výběrových řízení a ekonomiky

Kompletní modernizace modelu železničních linek, výběrových řízení (tendrů), ekonomických kalkulací provozu a sazebníku infrastruktury Správy železnic (Příloha C) pro hru **Dopravce v osobní dopravě**.

---

## Uživatelské shrnutí a potvrzená rozhodnutí

> [!IMPORTANT]
> Na základě zadání a odpovědí z přípravné fáze:
> 1. **Dynamické soutěže:** Soutěže jsou vyhlašovány dynamicky objednateli (kraje / MDČR) v průběhu herních kol s pevnou lhůtou uzávěrky. Na obrazovce je dostupných až 6 aktivních tendrů.
> 2. **AI konkurenti ze žebříčku:** Hráč v tendrech soutěží proti etablovaným dopravcům z existujícího žebříčku (`CarrierCatalog`: Národní dráhy, Bohemia Jet, Lynx Rail, Vistula & Moravia, Horácko-Šumavská dráha, Slezsko-Lužická železnice), kteří mají odlišné finanční zázemí, reputaci a strategie.
> 3. **Plynulá migrace:** Stávající uložené hry a aktivní smlouvy hráčů jsou automaticky a bezztrátově zmigrovány do nového kontraktního modelu bez nutnosti začínat kariéru znovu.
> 4. **Jízdné a elasticita:** Jízdné určuje dopravce v nabídce (režim `operator`), vyšší jízdné generuje vyšší výnos na cestujícího, ale snižuje poptávku podle elastické křivky.
> 5. **Dochvilnost (`both`):** Každá soutěž má stanovenou základní dochvilnost trati, která je v každém kole modifikována náhodnou provozní odchylkou.

---

## 1. Přehled a hlavní principy řešení

Cílem je přetvořit stávající zjednodušený systém (kde hráč platil jednorázovou kauci a linku získal okamžitě s fixní dotací) na **realistické výběrové řízení a provozní ekonomiku**:

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                            ŽIVOTNÍ CYKLUS LINKY                             │
│                                                                             │
│  [RailwayRoute]        [RouteTender]          [TenderBid]                   │
│  Katalog tratí   ───►  Vyhlášený tendr  ───►  Nabídka hráče & AI dopravců  │
│  (pouze fyzická        - Objednatel           - Požadovaná kompenzace/kolo  │
│   geografie)           - Počet párů vlaků     - Cena jízdného               │
│                        - Požad. kapacita      - Plán souprav                │
│                        - Délka smlouvy                                      │
│                        - Podmínky & seed                    │               │
│                                                             ▼               │
│  [RouteRoundResult]       [ActiveContract]            [Vyhodnocení]         │
│  Historie kola     ◄────  Vítězná smlouva      ◄────  Vícekriteriální audit │
│  - Tržby, dotace          - Přidělené soupravy        - Kompenzace          │
│  - Poplatek SŽ            - Posádky                   - Technické parametry │
│  - Palivo, personál       - Skutečné jízdné           - Reputace & kvalita  │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Architektura a rozdělení balíčků

Projekt bude logicky strukturován v souladu s existující architekturou:

- `com.example.dopravce.model.route`:
  - `RailwayRoute.kt` – Očištěný model trati (pouze trvalé traťové parametry, bez fixní dotace, fixních cestujících a fixního jízdného).
  - `RouteTender.kt` – Model vyhlášeného výběrového řízení, stav soutěže (`OPEN`, `EVALUATED`, `AWARDED`, `CANCELLED`), objednatel, termíny.
  - `TenderRequirements.kt` – Požadavky objednatele (počet párů vlaků denně, kapacita vlaku, délka smlouvy v kolech, trakce, nízkopodlažnost, ETCS, nová vozidla).
  - `TenderMarketConditions.kt` – Deterministicky generované podmínky trhu (rozsah obsazenosti min/max, základní dochvilnost, náhodný seed).
  - `TenderBid.kt` – Nabídka dopravce (požadovaná kompenzace/kolo, vlastní cena jízdného, plánovaný počet souprav a vozů).
  - `TenderTrainPlan.kt` – Plán souprav odvozený z obratů, jízdních dob a počtu vlakových párů.
  - `ActiveContract.kt` – Rozšířený model uzavřené smlouvy zachovávající zpětnou kompatibilitu.
  - `RouteRoundResult.kt` – Neměnný historický záznam výsledku provozu linky za konkrétní kolo.

- `com.example.dopravce.model.infrastructure`:
  - `InfrastructureTariff.kt` – Konfigurovatelný sazebník Správy železnic (rok 2027 s parametry ZRP=0, ZI=0.08163, Px=1.0, kETCS=1.0, poplatky za stanice 11–15).
  - `RouteInfrastructureSegment.kt` – Parametry traťových úseků a stanic pro danou linku.

- `com.example.dopravce.engine.economy`:
  - `InfrastructureCostCalculator.kt` – Výpočet poplatku za použití dopravní cesty dle Přílohy C ($C_v = \sum C_s + CPK$).
  - `TenderCostEstimateCalculator.kt` – Deterministická kalkulace nabídky pro hráče (odhad nákladů na naftu, elektřinu, infrastrukturu SŽ, mzdy čet, tržby z jízdného a provozní výsledek před odesláním nabídky).
  - `TenderEvaluationEngine.kt` – Vyhodnocení soutěže mezi hráčem a AI dopravci (ČD / ND, RegioJet / Bohemia Jet, Arriva / Lynx Rail apod.) podle ekonomické výhodnosti, technické způsobilosti a reputace.

---

## 3. Výpočty a ekonomický model (Příloha C a Provoz)

### A. Základní provozní vztahy jednoho kola (8 provozních dní)
- **Vlakové páry:** $P$ párů denně zadaných objednatelem $\implies$ jednotlivých jízd denně = $2 \times P$.
- **Jízdy za herní kolo:** $\text{trainRunsPerRound} = 2 \times P \times 8$.
- **Vlakové kilometry za kolo:** $\text{roundVlKm} = \text{trainRunsPerRound} \times \text{distanceKm}$.
- **Poptávka cestujících & Elasticita:**
  - Výchozí obsazenost generována z $O \in [\text{minOccupancy}, \text{maxOccupancy}]$ podle kategorie (S: 45–80 %, R: 55–85 %, Ex: 65–92 %).
  - Cenová elasticita: Pokud hráč nastaví jízdné vyšší/nižší než referenční, skutečná obsazenost se upraví faktorem $E = 1.0 - 0.5 \times \frac{\text{ticketPrice} - \text{refPrice}}{\text{refPrice}}$.
  - Počet přepravených cestujících za jízdu = $\text{capacityPerTrain} \times O_{\text{adjusted}}$.
  - Celkem cestujících za kolo = $\text{trainRunsPerRound} \times \text{passengersPerRun}$.
- **Tržby:** $\text{ticketRevenue} = \text{totalPassengers} \times \text{ticketPrice}$.
- **Provozní výsledek:** $\text{operatingResult} = \text{ticketRevenue} + \text{compensationRevenue} - \text{operatingCosts}$.

### B. Poplatek za dopravní cestu Správy železnic (Příloha C 2027)
- **Cena za podvlak ($C_s$):**
  $$C_s = L \times ZRP + L \times ZI \times M \times P_x \times k_{ETCS}$$
  kde pro rok 2027:
  - $ZRP = 0\,\text{Kč/vlkm}$
  - $ZI = 0{,}08163\,\text{Kč/hrtkm}$
  - $M$ = hrubá hmotnost vlaku v tunách (vlastní hmotnost soupravy + hmotnost cestujících: počet míst $\times 0{,}08\,\text{t}$)
  - $P_1 = 1{,}00$
  - $k_{ETCS} = 1{,}00$
- **Cena za osobní přístup ($CPK$):**
  $$CPK = \sum (ZnPK \times mPK \times N_{zn})$$
  kde zohledňujeme koeficient hmotnosti $mPK$ a tarif stanic dle kategorií (0,11 až 0,04 Kč na zastavení).

### C. Plánování souprav (TenderTrainPlan)
- Doba jízdy tam i zpět + doba obratu v koncových stanicích dává dobu celého oběhu.
- Počet potřebných souprav = $\lceil \frac{\text{doba oběhu}}{\text{interval mezi spoji}} \rceil$.
- Zajišťuje, aby hráč věděl, kolik fyzických vlaků musí na linku reálně vypravit.

---

## 4. Uživatelské rozhraní (`RoutesScreen.kt`)

Obrazovka **Linky a soutěže** bude mít tři jasně vymezené sekce:

1. **Aktivní smlouvy (Moje linky):**
   - Karty provozovaných smluv s informací o zbývající době (např. *3/5 kol*).
   - Sjednaná kompenzace za kolo a cena jízdného.
   - Stav nasazených souprav a personálu (strojvedoucí, vlakvedoucí, průvodčí).
   - Poslední provozní výsledek linky (tržby, náklady, dochvilnost).

2. **Výběrová řízení (Dostupné tendry):**
   - Až 6 dynamicky vyhlášených soutěží od krajů a MDČR.
   - Zobrazení objednatele (např. *Středočeský kraj*, *Ministerstvo dopravy ČR*), kategorie, počtu párů vlaků denně, požadované kapacity a technických podmínek (ETCS, nízkopodlažnost, trakce).
   - Termín uzávěrky (kolo, kdy objednatel soutěž vyhodnotí).

3. **Detail soutěže a formulář nabídky (Tender Bidding Modal/Sheet):**
   - Interaktivní kalkulačka nabídky:
     - Posuvník / pole pro zadání požadované kompenzace za kolo.
     - Posuvník / pole pro nastavení ceny jízdného.
     - Výběr plánované kapacity a počtu souprav.
   - **Živý finanční odhad:**
     - Zobrazení odhadovaných nákladů (palivo, SŽ poplatek, personál).
     - Odhadované tržby z jízdného při zadané ceně.
     - Čistý očekávaný zisk / ztráta na jedno kolo.
     - Kontrola technické způsobilosti (upozornění, pokud hráč nemá vhodná vozidla s ETCS nebo požadovanou trakcí).
   - Tlačítko **Podat závaznou nabídku**.

---

## 5. Zpětná kompatibilita a migrace uložených her

- V `GameRepository.kt` je serializace prováděna do JSON v `SharedPreferences`.
- Pro stávající pole `activeContracts`:
  - Přidají se nové volitelné klíče s bezpečnými výchozími hodnotami (`tenderId`, `ticketPrice`, `contractRoundsTotal`, `agreedCompensationPerRound`, `requirements`, `conditions`).
  - Pokud se načítá starší uložení, kde `contractedSubsidyPerVlKm` existuje, vypočítá se z něj `agreedCompensationPerRound = contractedSubsidyPerVlKm * route.roundVlKm` a doplní se výchozí cena jízdného z definice trati.
  - Nová pole v `GameState` (`availableTenders`, `submittedBids`, `roundResultsHistory`) mají výchozí hodnoty `emptyList()`.
- Při prvním spuštění po aktualizaci se v případě prázdného seznamu tendrů automaticky vygeneruje počáteční nabídka 4–6 výběrových řízení.

---

## 6. Etapový plán implementace

1. **Etapa 1 – Datové modely a sazebníky:**
   - Vytvoření balíčků `model/route/`, `model/infrastructure/`, `engine/economy/`.
   - Definice tříd `RouteTender`, `TenderRequirements`, `TenderMarketConditions`, `TenderBid`, `TenderTrainPlan`, `InfrastructureTariff`, `RouteInfrastructureSegment`, `RouteRoundResult`.
   - Úprava `RailwayRoute` (odstranění pevných dotací a fixních cen při zachování katalogu 60+ českých tratí).
   - Aktualizace `ActiveContract`.

2. **Etapa 2 – Výpočetní a hodnoticí engine:**
   - Implementace `InfrastructureCostCalculator` (Příloha C 2027 pro Správu železnic).
   - Implementace `TenderCostEstimateCalculator` (živá kalkulace odhadu nákladů a tržeb pro hráče).
   - Implementace `TenderEvaluationEngine` (vyhodnocení nabídek hráče a AI dopravců z `CarrierCatalog`).

3. **Etapa 3 – Integrace s GameState a GameRepository:**
   - Rozšíření `GameState` o tendry, nabídky a historii výsledků.
   - Doplnění serializace a bezpečné migrace v `GameRepository.kt`.
   - Aktualizace `GameViewModel.kt` (vyhlašování tendrů, podání nabídky, vyhodnocení při posunu kola, ekonomika kola napojená na novou smlouvu).

4. **Etapa 4 – Uživatelské rozhraní (`RoutesScreen.kt`):**
   - Přepracování obrazovky na moderní konzoli: Moje linky, Výběrová řízení a Detail/Podání nabídky.
   - Přidání interaktivního formuláře s okamžitou kalkulací ziskovosti.

5. **Etapa 5 – Jednotkové testy a verifikace:**
   - Napsání komplexních testů pro výpočet jízd, vlkm, obsazenosti, poplatku SŽ dle Přílohy C, vyhodnocení soutěže a stabilitu načtení.
   - Sestavení (`compile_applet`) a spuštění testů (`gradle :app:testDebugUnitTest`).
