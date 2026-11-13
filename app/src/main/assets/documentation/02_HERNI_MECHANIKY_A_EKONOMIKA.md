# 02. Herní mechaniky a ekonomika

Ekonomický model ve hře **Dopravce** simuluje finanční a provozní realitu osobní železniční dopravy v České republice.

---

## 1. Herní cyklus (Kolo)

- **1 herní kolo** představuje **1 celý kalendářní měsíc = 30 provozních dní** (`roundPeriodMultiplier = 30` v `RailwayRoute`).
- Každá linka má definovaný počet denních jízd (`dailyTrips`), přičemž v tendrech se uvádí počet denních vlakových párů (`dailyTrainPairs`, kdy `runsPerDay = dailyTrainPairs * 2` a `runsPerRound = runsPerDay * 30`).
- Celkový počet ujetých vlakových kilometrů za kolo na lince se počítá dle vzorce:
  $$\text{roundVlKm} = \text{distanceKm} \times \text{totalRoundTrips}$$
  kde $\text{totalRoundTrips} = \text{dailyTrips} \times 30$.

---

## 2. Příjmová složka (Tržby, kompenzace a bonusy)

Příjmy dopravce za každé vyhodnocené kolo tvoří:

### A. Tržby z jízdného od cestujících
Poptávka na lince vychází z kapacity nasazených souprav, průměrné obsazenosti trhu (`TenderMarketConditions`), spokojenosti cestujících a **cenové elasticity jízdného**:
- Porovnává se sjednaná cena jízdného (`agreedTicketPrice`) s referenční cenou trati (`route.ticketPrice`):
  $$\text{elasticityFactor} = \text{coerceIn}\bigl(1.0 - 0.45 \times (\text{priceRatio} - 1.0),\; 0.4,\; 1.6\bigr)$$
- Levnější jízdenky obsazenost zvyšují, předražené jízdenky ji snižují.
- Spokojenost cestujících (včetně bonusů ze služeb) upravuje obsazenost faktorem $1.0 + (\text{spokojenost} - 50) / 100.0$.
- Tržby dále navyšují aktivní doplňkové palubní služby (`serviceBonusPercent`).

### B. Provozní kompenzace (dotace kraje / MDČR)
U vysoutěžených smluv dostává dopravce sjednanou měsíční kompenzaci (`agreedCompensationPerRound`), případně u starších smluv bez pevné částky $\text{roundVlKm} \times \text{contractedSubsidyPerVlKm}$.

### C. Bonusy za kvalitu, Wi-Fi a přesnost
1. **Bonus za dodržení standardů linky**: Pokud všechny nasazené soupravy splňují požadovanou kapacitu, bezbariérovost (pokud je vyžadována), ETCS (pokud je vyžadováno) a kompletní posádku, získává dopravce za linku fixní měsíční prémii:
   - Expres (`EXPRESS`): **+25 000 Kč**
   - Rychlík (`FAST`): **+15 000 Kč**
   - Příměstská (`SUBURBAN`): **+8 000 Kč**
2. **Bonus za palubní Wi-Fi ve vlaku**: Pokud má alespoň jedna nasazená souprava na lince nainstalovanou palubní Wi-Fi (`hasWifi = true`), získává dopravce bonus **+4 % z tržeb jízdného** na dané lince.
3. **Bonus za dochvilnost**: Při dochvilnosti $\ge 90\,\%$ na lince získává dopravce odměnu $\text{totalKm} \times 4\text{ Kč}$.

---

## 3. Výdajová složka (Provozní náklady a sankce)

### A. Spotřeba nafty a trakční elektřiny (`FuelPrices`)
Každé vozidlo má v katalogu normovanou spotřebu na 100 km (u elektrických vozidel je hodnota v `kWh / 100 km`, pro skladovou evidenci se převádí dělením 1 000 na `MWh`).
- **Výchozí skladové ceny (`FuelPrices`)**:
  - Motorová nafta: **38,50 Kč / litr**
  - Trakční elektřina: **4 200 Kč / MWh**
- **Validace před výjezdem (`calculateFuelRequirement()`)**:
  - Před spuštěním kola `GameViewModel` ověří zásoby nafty a elektřiny oproti potřebě aktivních linek (s tolerancí $\le 0{,}05\text{ l}$ nafty a $\le 0{,}005\text{ MWh}$ elektřiny).
  - Při nedostatku se zobrazí `FuelShortageDialog` s možností rychlého dokoupení chybějícího množství na jedno kliknutí nebo přechodu do sekce Finance.
  - Pokud hráč přesto odstartuje kolo bez dostatečných zásob, chybějící energie se automaticky nakoupí na spotovém trhu s **+25 % nouzovou přirážkou**.

### B. Poplatek Správě železnic za použití dopravní cesty (`InfrastructureCostCalculator`)
Poplatek se nepočítá jen plochou sazbou, ale podle implementovaného modelu **Sazebníku Správy železnic 2027 (Příloha C)** v `InfrastructureTariff` a `InfrastructureCostCalculator`:
- **Cena za podvlak ($C_s$)**:
  $$C_s = (L \cdot \text{ZRP}) + (L \cdot \text{ZI} \cdot M \cdot P_x \cdot k_{\text{ETCS}})$$
  kde $L$ je délka trasy v km, $\text{ZRP} = 0{,}0\text{ Kč/vlkm}$, $\text{ZI} = 0{,}08163\text{ Kč/hrtkm}$, $P_x = 1{,}00$, $k_{\text{ETCS}} = 1{,}00$ a $M$ je hrubá hmotnost vlaku (hmotnost vozidel v tunách + $0{,}08\text{ t}$ na každé nabízené sedadlo, min. $35\text{ t}$).
- **Cena za osobní přístup do stanic ($\text{CPK}$)**:
  $$\text{CPK} = \sum (\text{počet zastavení podle kategorie stanice } 11\text{–}15 \times \text{sazba} \times m_{\text{PK}})$$
  kde sazby činí `0,11 Kč` (kat. 11), `0,06 Kč` (kat. 12), `0,05 Kč` (kat. 13), `0,04 Kč` (kat. 14), `0,06 Kč` (kat. 15) a hmotnostní koeficient $m_{\text{PK}}$ je `0,85` ($\le 100\text{ t}$), `1,00` ($\le 220\text{ t}$), `1,15` ($\le 350\text{ t}$) nebo `1,30` ($> 350\text{ t}$).
- Minimální cena jedné jízdy je 10 Kč; za celé kolo se násobí počtem jízd (`runsPerRound`).

### C. Běžná údržba a provozní mzdy
- **Běžná údržba**: Součet $\text{unitKm} \times \text{maintenancePerKm}$ za každé hnací vozidlo i připojený vůz nasazený na lince (ujeté kilometry linky se dělí rovnoměrně mezi nasazené soupravy).
- **Mzdy personálu za kolo**:
  - Strojvedoucí: **38 000 Kč / kolo**
  - Vlakvedoucí: **35 000 Kč / kolo**
  - Průvodčí: **28 000 Kč / kolo**

### D. Smluvní a provozní pokuty
- **Nevypravení linky bez nasazené soupravy**: $\text{roundVlKm} \times 30\text{ Kč}$.
- **Chybějící strojvedoucí** (zákaz výjezdu): $\max(60\,000\text{ Kč},\; \text{totalKm} \times 45\text{ Kč})$, snížení spokojenosti o 8 % a reputace o 4 body za každou uzemněnou linku.
- **Elektrický vlak na neelektrifikované trati**: $\max(60\,000\text{ Kč},\; \text{totalKm} \times 40\text{ Kč})$, linka je uzemněna.
- **Neúplný vlakový doprovod** (chybějící vlakvedoucí či průvodčí): pokuta **20 000 Kč** a penalizace dochvilnosti o 8 procentních bodů.
- **Chybějící ETCS na ETCS lince**: pokuta **45 000 Kč**.
- **Nízká dochvilnost** ($< 75\,\%$): $\max(16\,000\text{ Kč},\; \text{zpožděné spoje} \times 8\,000\text{ Kč})$.

---

## 4. Opotřebení vozidel, poruchy a servis

- **Opotřebení za kolo**:
  - Vedoucí hnací vozidlo ztrácí $\text{coerceIn}(\lfloor \text{unitKm} / 400 \rfloor,\; 1,\; 4)$ % technického stavu (minimální stav je 10 %).
  - Připojené osobní vozy ztrácí **1 %** stavu za kolo.
- **Riziko technické poruchy**:
  - Pokud nový stav vedoucího vozidla klesne **pod 60 %**, vzniká šance na poruchu: $\text{riziko (\%)} = (60 - \text{stav}) \times 2$.
  - Při vzniku poruchy dopravce platí **25 000 Kč** pokuty a klesá počet včasných spojů.
- **Dynamický výpočet ceny opravy v Depu (`OwnedTrainUnit.calculateRepairCost`)**:
  $$\text{perPercent} = \max\left(1\,000,\; \left\lfloor \frac{\text{purchaseCost}}{250} \right\rfloor\right)$$
  $$\text{cena opravy} = \max\bigl(5\,000,\; (100 - \text{stav}) \times \text{perPercent}\bigr)$$
  Oprava navrací technický stav zpět na **100 %**.

---

## 5. Doplňkové palubní služby a bankovní úvěry

### A. Doplňkové služby (`ComplementaryServiceType`)
Lze je aktivovat v sekci Finance buď na **1 kolo**, nebo **trvale** na všechny linky:

| Služba | Na 1 kolo | Trvale | Spokojenost | Bonus k tržbám |
|---|---|---|---|---|
| **Pojízdný minibar a káva** | 25 000 Kč | 160 000 Kč | +12 % | +14 % |
| **Palubní Wi-Fi internet** | 30 000 Kč | 190 000 Kč | +10 % | +8 % |
| **Klimatizace v oddílech** | 35 000 Kč | 220 000 Kč | +15 % | +10 % |
| **Zásuvky 230V a USB porty** | 15 000 Kč | 110 000 Kč | +8 % | +6 % |
| **Rozšířený prostor pro jízdní kola** | 20 000 Kč | 130 000 Kč | +12 % | +12 % |

### B. Bankovní úvěry (`FinanceScreen` & `GameViewModel.takeBankLoan`)
Dopravce může čerpat dva standardní úvěrové produkty (max. 3 souběžné úvěry, bez duplicity stejného produktu, při hotovosti $\ge -50\,000\text{ Kč}$ a celkovém budoucím dluhu do **6 000 000 Kč**):
- **Malý provozní úvěr**: jistina **500 000 Kč**, splátka **65 000 Kč** po dobu **10 kol** (celkem 650 000 Kč).
- **Investiční úvěr na vlaky**: jistina **2 000 000 Kč**, splátka **230 000 Kč** po dobu **10 kol** (celkem 2 300 000 Kč).
- **Předčasné splacení (`repayLoanEarly`)**: Hráč může kdykoliv jednorázově doplatit pouze zbývající jistinu úvěru – budoucí úroky jsou v takovém případě odpuštěny.

---

## 6. Rozšířený systém náhodných událostí (`GameEvent.kt`, `EventDialog.kt`)

Při přechodu do dalšího kola (pokud hra neskončila, dopravce má alespoň 1 aktivní smlouvu a žádná událost právě nečeká na vyřešení) spouští `checkAndTriggerEvent()` náhodnou událost s vyváženou pravděpodobností **50 %**.

### Mechanismus výběru a ochrany dat:
1. **Katalog 14 událostí v 6 kategoriích (`EventCategory`)**:
   - `TECHNICAL`: *Porucha motoru u Motorového vozu*, *Globální výpadek dodávek náhradních dílů*, *Kritická trhlina v podvozku odhalená při defektoskopii*.
   - `INFRASTRUCTURE`: *Spadlý strom po noční bouřce*, *Střet osobního automobilu s vlakem na přejezdu*, *Silná sněhová kalamita a namrzající troleje*, *Totální výpadek reléového zabezpečovacího zařízení*.
   - `PASSENGERS`: *Příval návštěvníků hudebního festivalu*, *Náhlý nárůst cestujících kvůli uzavírce dálnice*, *Masivní nárůst černých pasažérů a podvodných jízdenek*, *Hromadné stížnosti cestujících na zpoždění kvůli výlukám*.
   - `PERSONNEL`: *Přepadová kontrola Drážního úřadu*.
   - `CONTRACTS`: *Nabídka mimořádné zakázky od krajského koordinátora*.
   - `ECONOMY`: *Prudký skok cen motorové nafty na světových trzích*.
2. **Podmínky aktivace a cooldowny (`selectEligibleEvent`)**:
   - Událost respektuje minimální kolo (`minRound`), podmínku trakce aktivních tratí (`requiredTraction`, např. dieselové události nepadají čistě elektrickým firmám) a čekací dobu po předchozím výskytu (`cooldownRounds` 4–6 kol ukládané v `eventCooldowns`).
   - Způsobilé šablony jsou vybírány váženě podle `probabilityWeight` a lokalizovány na konkrétní aktivní linku a soupravu hráče (`generateEventForActiveRoute`).
3. **Skryté penalizace, proházené možnosti a okno výsledku (`EventDialog`)**:
   - V první fázi dialogu vidí hráč pouze závažnost (`INFO` / `WARNING` / `CRITICAL`), kategorii, místo, popis situace a minimálně 3 dispečerské možnosti.
   - Číselné dopady (finance, reputace, spokojenost) jsou **předem skryté** a pořadí tlačítek je náhodně proházené (v modelu při generování události i deterministicky v UI podle `event.id`), aby nejvýhodnější volba nebyla vždy první.
   - Po kliknutí na volbu se nejprve zobrazí **okno s výsledkem rozhodnutí** obsahující příběhový text (`resultStoryText`) a barevně odlišené kartičky vyčíslených dopadů na finance, reputaci a spokojenost. Teprve po potvrzení se událost vyhodnotí (`resolveEvent`) a provede se kolo (`executeRound`).
4. **Insolvence a atomický zámek**:
   - Příznak `isResolvingEvent` brání vícenásobnému vyhodnocení stejného kliknutí.
   - Pokud finanční dopad zvoleného řešení srazí zůstatek společnosti pod 0 Kč (`newMoney < 0`), dochází k okamžitému vyhlášení platební neschopnosti a ukončení hry (`GAME_OVER`).
   - V průběhu běžného kola (mimo mimořádnou událost a mimo výpověď smlouvy) nastává bankrot při poklesu hotovosti pod **-250 000 Kč**.
