# 04. Linky, tratě a výběrová řízení

Železniční síť ve hře **Dopravce** obsahuje **68 autentických českých a přeshraničních linek** rozdělených do tří kategorií, o které dopravce soutěží v realistických výběrových řízeních proti AI konkurenci.

---

## 1. Katalog tratí (`RouteCatalog` – celkem 68 linek)

Linky odpovídají systému objednávání veřejné dopravy v ČR (`RouteCategory`):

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

### Progresivní odemykání linek (`unlockRound`)
Aby hráč na začátku kariéry začínal postupně na menších regionálních tratích, odemykají se linky postupně:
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
4. Proti hráči automaticky podávají nabídky **2 až 3 AI dopravci** z `CarrierCatalog` s vlastními provozními náklady a mírně nižším výnosem na `oskm`.

### B. Vícekriteriální vyhodnocení (`TenderEvaluationEngine.evaluateTenderComprehensively`)
Po uzávěrce tendru (`roundDeadline`) – případně interaktivně v dialogu **`TenderCompetitionArenaDialog`** – proběhne kontrola způsobilosti a bodování:
- **Vyřazení nezpůsobilých nabídek**: Bez licence dopravce, při záporném zůstatku účtu nebo při návrhu výhradně elektrické trakce na dieselovou trať.
- **Váhy hodnoticích kritérií (`EvaluationWeights`)**:
  - **50 %**: Požadovaná kompenzace (nejnižší cena má 100 bodů, ostatní poměrně).
  - **20 %**: Kvalita a kapacita navržených souprav (splnění sedadel, nízkopodlažnost, ETCS, počet souprav).
  - **15 %**: Reputace dopravce.
  - **15 %**: Provozní spolehlivost a dochvilnost (`basePunctualityPercent`).
- Pokud zvítězí AI dopravce, získá smlouvu jako **`CompetitorContract`** a linka je po dobu trvání jeho smlouvy obsazená (na obrazovce `RoutesScreen` zobrazena v záložce konkurence). Po jejím vypršení se trať vrací zpět do oběhu soutěží.

---

## 3. Provoz linky, přiřazení souprav a ukončení smlouvy

1. **Nasazení souprav (`toggleTrainAssignment`)**: Na každou vyhranou linku lze přiřadit i více souprav najednou (v UI `RoutesScreen` sjednoceném pro plynulé posouvání celé stránky). Ujeté kilometry i potřeba kapacit se dělí mezi obíhající soupravy.
2. **Trakční kontrola**: Elektrické hnací vozidlo nelze nasadit na dieselovou trať (naopak dieselové vozidlo na elektrifikovanou trať nasadit lze).
3. **Délka smluv**: Standardní smlouva trvá podle kategorie tratě **5 kol (`S`)**, **6 kol (`R`)** nebo **7 kol (`Ex`)**.
4. **Předčasné ukončení smlouvy (`cancelContract`)**: Pokud je linka pro dopravce neúnosná nebo nemá vozidla, může smlouvu předčasně vypovědět. Zaplatí smluvní pokutu $\max(75\,000\text{ Kč},\; \text{roundVlKm} \times 30\text{ Kč})$, reputace klesne o **6 bodů** a nasazené soupravy se uvolní. Pokles hotovosti pod $-250\,000\text{ Kč}$ vede k bankrotu.
