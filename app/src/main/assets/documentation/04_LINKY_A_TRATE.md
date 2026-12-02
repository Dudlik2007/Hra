# 04. Linky, tratě, výběrová řízení a komerční doprava

Železniční síť ve hře **Dopravce** kombinuje **68 smluvních linek** objednávaných kraji a Ministerstvem dopravy ČR se systémem **vlastních komerčních linek bez dotací** plánovaných na interaktivní mapě dopravních bodů ČR.

---

## 1. Katalog smluvních tratí (`RouteCatalog` – celkem 68 linek)

Smluvní linky odpovídají systému objednávání veřejné dopravy v ČR (`RouteCategory`):

### A. Příměstské a regionální linky (`SUBURBAN / S` – 41 linek)
- Objednatel: Příslušný krajský úřad či koordinátor IDS dle regionu (`TenderEvaluationEngine.determineAuthority`), např. Středočeský kraj (IDSK), Jihomoravský kraj (IDS JMK), Moravskoslezský kraj (ODIS), Plzeňský kraj (IDPK), Ústecký kraj (DÚK), IREDO, IDOL, JIKORD, IDSOK, IDZK, VDV.
- Krátké a střední vzdálenosti (15–92 km), často požadována nízkopodlažnost (`requiresLowFloor = true`).
- Příklady: *S1*, *S7*, *S8 / Posázavský pacifik*, *S11* (Pečky – Kouřim), *S98*, *S99*.

### B. Rychlíkové linky (`FAST / R` – 20 linek)
- Objednatel: Ministerstvo dopravy ČR (MDČR).
- Mezikrajské tahy od 45 km (*R29* Cheb – Marktredwitz) až po 310 km (*R11* Brno – Plzeň), vyvážený podíl dieselových a elektrických linek.
- Příklady: *R8*, *R9*, *R10*, *R11*, *R16*, *R18*, *R19*, *R27*.

### C. Expresní koridorové linky (`EXPRESS / Ex` – 7 linek)
- Objednatel: Ministerstvo dopravy ČR (MDČR).
- Páteřní dálkové elektrické koridory (158–411 km) s **povinným výhradním provozem pod ETCS** (`requiresEtcs = true`).
- Kompletní sedmička: *Ex1* (Praha – Bohumín), *Ex2* (Praha – Vsetín), *Ex3* (Praha – Břeclav), *Ex4* (Břeclav – Bohumín), *Ex5* (Praha – Děčín), *Ex6* (Praha – Cheb), *Ex7 / R17* (Praha – České Budějovice).

### Progresivní odemykání smluvních linek (`unlockRound`)
Aby hráč na začátku kariéry začínal postupně na menších regionálních tratích, odemykají se tendrové linky postupně (s výjimkou komerčních linek s prefixem `comm_`, které jsou odemčeny ihned od 1. kola):
- **Příměstské (`S`)**: do 35 km od kola 1, do 55 km od kola 2, do 85 km od kola 3, delší od kola 4.
- **Rychlíky (`R`)**: do 100 km od kola 4, do 160 km od kola 6, delší od kola 8.
- **Expresy (`Ex`)**: do 200 km od kola 8, do 300 km od kola 10, delší od kola 12.

---

## 2. Výběrová řízení a soutěž s AI dopravci

Systém otevřených soutěží automaticky udržuje až **6 aktivních výběrových řízení** (`TenderEvaluationEngine.replenishAvailableTenders`), přičemž vylučuje tratě již provozované hráčem nebo konkurencí.

### A. Podání nabídky (`submitTenderBid`)
1. Podmínkou je platná **Licence dopravce** a složení **vratné/účastnické kauce 50 000 Kč**.
2. Hráč na celostránkové obrazovce tendru (`TenderBidScreen`) nakliká vzorovou soupravu z katalogu (obdobně jako v Depu) a vidí kalkulaci potřebných souprav (`TenderCostEstimateCalculator.calculateTrainPlan`), výpočet přepravního výkonu v osobokilometrech (`oskm`) při výnosu kolem 0,80 Kč/oskm (`0,75 / 0,80 / 0,86 Kč/oskm`), poplatky SŽ dle sazebníku 2027, odhad paliva, údržby i mezd.
3. Hráč zadává požadovanou **kompenzaci v Kč/vlkm** (z níž se vypočítá měsíční kompenzace) a předkládá sestavenou vzorovou soupravu z katalogu.
4. Proti hráči automaticky podávají nabídky **2 až 3 AI dopravci** z `CarrierCatalog` (`AiCarrierBiddingEngine`) s vlastními provozními náklady a mírně nižším výnosem na `oskm`.

### B. Vícekriteriální vyhodnocení (`TenderEvaluationEngine.evaluateTenderComprehensively`)
Po uzávěrce tendru (`roundDeadline`) – případně interaktivně v dialogu **`TenderCompetitionArenaDialog`** – proběhne kontrola způsobilosti a bodování:
- **Vyřazení nezpůsobilých nabídek**: Bez licence dopravce, při záporném zůstatku účtu nebo při návrhu výhradně elektrické trakce na dieselovou trať.
- **Váhy hodnoticích kritérií (`EvaluationWeights`)**:
  - **50 %**: Požadovaná kompenzace (nejnižší cena má 100 bodů, ostatní poměrně).
  - **20 %**: Kvalita a kapacita navržených souprav (splnění sedadel, nízkopodlažnost, ETCS, počet souprav).
  - **15 %**: Reputace dopravce.
  - **15 %**: Provozní spolehlivost a dochvilnost (`basePunctualityPercent`).
- Pokud zvítězí AI dopravce, získá smlouvu jako **`CompetitorContract`** a linka je po dobu trvání jeho smlouvy obsazená (na obrazovce `RoutesScreen` zobrazena v záložce **Konkurence**). Po jejím vypršení se trať vrací zpět do oběhu soutěží.

---

## 3. Komerční linky bez dotací a mapa dopravních bodů (`CzechCommercialNetwork`, `CommercialNetworkMap`)

V záložce **Komerční** na obrazovce `RoutesScreen` může dopravce kdykoliv od **1. kola** zakládat vlastní nedotované linky na vlastní podnikatelské riziko – bez účasti v tendru, bez kauce a bez omezení reputací.

### A. Mapa dopravních bodů ČR (`CzechCommercialNetwork`)
- Obsahuje **85 autentických českých železničních dopravních bodů** (`TransportNode`: hlavní uzly `HUB`, regionální stanice `REGIONAL` a odbočné uzly `JUNCTION` odfiltrovány od nákladních vleček, autobusových zastávek a pokladen) a **126 traťových úseků** (`RailSegment` se vzdáleností, elektrizací a ETCS).
- **Interaktivní mapa (`CzechRailSchematicMapCard`)**: Zoomovatelný a posouvatelný `Canvas` (dotyková gesta i tlačítka `+/−/Reset`) vyhrazený čistě pro plánování komerčních linek a zobrazení aktivních komerčních tras:
  - Zobrazuje obrys ČR a barevně odlišenou železniční síť s legendou: **koridory s ETCS**, **Elektrizované tratě**, **Neelektrifikované tratě** a **Aktivní komerční linky**.
  - Trasu lze sestavit přímo klikáním na body na mapě (v režimu *Start / Cíl* nebo *Průjezdní bod*), případně fulltextovým vyhledáním stanice (`TransportNodePickerDialog`).
  - **Dijkstrův algoritmus (`findRoutePath`)**: Automaticky nalezne nejkratší průjezdnou cestu přes zadané průjezdní body (`viaNodeIds`) a vyhodnotí celkovou vzdálenost, trakci (stačí jediný neelektrifikovaný úsek a trať vyžaduje dieselovou nebo nezávislou trakci), nutnost ETCS a doporučenou kategorii (`S`, `R`, `Ex`).

### B. Parametry a ekonomika komerční linky (`CommercialEconomyEngine`)
1. **Frekvence a cena jízdenky**:
   - Hráč volí název linky, počet denních párů spojů (`1–10` párů/den) a cenu jízdenky v rozsahu **`0 %` (`0 Kč` – bezplatné propagační jízdné) až `180 %`** referenčního tržního jízdného.
   - Plánovač v reálném čase zobrazuje odhadovanou obsazenost, počet cestujících, tržby, poplatek Správě železnic, náklady na energii, údržbu, posádku a předpokládaný čistý zisk.
2. **Provoz a označení**:
   - Spuštěná linka (`launchCommercialRoute`) získá kód `KM1`, `KM2` atd., uloží se do `GameState.customCommercialRoutes` a v kartě *Moje linky* i na *Dispečinku* nese čistý štítek **`KOMERČNÍ`**.
   - Linka nemá časově omezenou smlouvu objednatele (`contractRoundsLeft = 999`), dostává **0 Kč dotací** a nevztahují se na ni smluvní prémie ani smluvní pokuty objednatele.
3. **Úprava za běhu a bezplatné ukončení**:
   - Kdykoliv mezi koly lze u aktivní komerční linky změnit frekvenci i cenu jízdenky (`updateCommercialRoute`).
   - Ukončení komerční linky (`cancelContract`) je **zcela zdarma** (`0 Kč` sankce a `0` ztráta reputace).

---

## 4. Provoz linky, přiřazení souprav a ukončení smluvní linky

1. **Nasazení souprav (`toggleTrainAssignment`)**: Na každou smluvní i komerční linku lze přiřadit i více vedoucích souprav najednou (připojené vozy nelze přiřadit samostatně mimo vedoucí hnací vozidlo). Ujeté kilometry i potřeba kapacit se dělí mezi obíhající soupravy.
2. **Trakční a ETCS kontrola**: Elektrické hnací vozidlo nelze nasadit na dieselovou trať (naopak dieselové vozidlo na elektrifikovanou trať nasadit lze). Na komerčních trasách vedoucích přes koridory s ETCS dispečink vyžaduje soupravu i strojvedoucího s aktivním ETCS.
3. **Délka smluvních linek**: Standardní tendrová smlouva trvá podle kategorie tratě **5 kol (`S`)**, **6 kol (`R`)** nebo **7 kol (`Ex`)**.
4. **Předčasné ukončení tendrové smlouvy (`cancelContract`)**: Pokud je smluvní linka pro dopravce neúnosná nebo nemá vozidla, může ji předčasně vypovědět za smluvní pokutu $\max(75\,000\text{ Kč},\; \text{roundVlKm} \times 30\text{ Kč})$ a pokles reputace o **6 bodů**. Pokles hotovosti pod $-250\,000\text{ Kč}$ vede k bankrotu. (Komerční linky se ukončují bez poplatku a bez ztráty reputace.)
