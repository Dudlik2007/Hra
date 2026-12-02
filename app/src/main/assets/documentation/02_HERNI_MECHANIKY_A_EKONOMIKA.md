# 02. Herní mechaniky a ekonomika

Ekonomický model ve hře **Dopravce** simuluje finanční a provozní realitu osobní železniční dopravy v České republice – jak v režimu **veřejných výběrových řízení s dotací**, tak v režimu **komerčních linek na vlastní podnikatelské riziko**.

---

## 1. Herní cyklus (Kolo)

- **1 herní kolo** představuje **1 celý kalendářní měsíc = 30 provozních dní** (`roundPeriodMultiplier = 30` v `RailwayRoute`).
- Každá linka má definovaný počet denních jízd (`dailyTrips`), přičemž v tendrech i komerčním plánovači se uvádí počet denních vlakových párů (`dailyTrainPairs`, kdy `runsPerDay = dailyTrainPairs * 2` a `runsPerRound = runsPerDay * 30`).
- Celkový počet ujetých vlakových kilometrů za kolo na lince se počítá dle vzorce:
  $$\text{roundVlKm} = \text{distanceKm} \times \text{totalRoundTrips}$$
  kde $\text{totalRoundTrips} = \text{dailyTrips} \times 30$.

---

## 2. Příjmová složka (Tržby, kompenzace a bonusy)

Příjmy dopravce za každé vyhodnocené kolo se liší podle toho, zda jde o vysoutěženou smlouvu, nebo komerční linku:

### A. Smluvní linky z výběrových řízení (`isCommercial = false`)
1. **Tržby z jízdních dokladů (oskm)**: Výnos vychází z přepravního výkonu v osobokilometrech – kapacita soupravy se násobí obsazeností (`TenderMarketConditions`, 30–50 % podle kategorie), délkou trasy, počtem spojů a základním výnosem kolem **0,80 Kč/oskm** (`SUBURBAN` 0,75 · `FAST` 0,80 · `EXPRESS` 0,86 Kč/oskm).
2. **Provozní kompenzace (dotace kraje / MDČR)**: Dopravce obdrží sjednanou měsíční kompenzaci (`agreedCompensationPerRound`), případně $\text{roundVlKm} \times \text{contractedSubsidyPerVlKm}$.
3. **Bonusy za kvalitu, Wi-Fi a přesnost**:
   - **Bonus za dodržení standardů linky**: Při splnění kapacity, nízkopodlažnosti, ETCS a kompletní posádky: **+25 000 Kč** (`Ex`), **+15 000 Kč** (`R`), **+8 000 Kč** (`S`).
   - **Bonus za palubní Wi-Fi**: Při nasazení alespoň jedné soupravy s Wi-Fi **+4 % z tržeb jízdného** na lince.
   - **Bonus za dochvilnost**: Při dochvilnosti $\ge 90\,\%$ odměna $\text{totalKm} \times 4\text{ Kč}$.

### B. Komerční linky na vlastní riziko (`isCommercial = true`, `CommercialEconomyEngine`)
Komerční linky jezdí **zcela bez veřejných dotací** (`subsidyRevenue = 0 Kč`, `agreedCompensationPerRound = 0 Kč`) a bez fixních prémií objednatele:
- **Cenotvorba jízdenek (`0 %` až `180 %` referenčního jízdného)**:
  - Dopravce nastavuje cenu jízdenky od **0 Kč (`0 %` – bezplatný/propagační provoz)** až po **180 %** referenčního tržního jízdného.
  - Při `0 Kč (0 %)` dosahuje propagační poptávka až ~1,52× základního vytížení, ale tržby z jízdného jsou přesně **0 Kč** (linka tak slouží např. k rychlému sběru cestujících nebo budování podílu na trhu).
  - Nad `100 %` klesá obsazenost s cenovou elasticitou (mírně tlumena vysokou reputací, spokojeností a doplňkovými službami).
- **Tržby**: $\text{cestující} \times \text{agreedTicketPrice} \times (1 + \text{bonus za palubní služby a vlakový doprovod})$ (při ceně 0 Kč je výsledná tržba vždy 0 Kč).
- **Bez smluvního dohledu objednatele**: Komerční linka neuděluje prémie objednatele za standardy ani smluvní pokuty objednatele za kapacitu či odchod ze smlouvy (technická a trakční pravidla bezpečnosti – palivo, strojvedoucí, trakce a ETCS na koridorech – však zůstávají povinná).

---

## 3. Výdajová složka (Provozní náklady a sankce)

### A. Spotřeba nafty a trakční elektřiny (`FuelPrices`)
Každé vozidlo má v katalogu normovanou spotřebu na 100 km (u elektrických vozidel je hodnota v `kWh / 100 km`, pro skladovou evidenci se převádí dělením 1 000 na `MWh`).
- **Výchozí skladové ceny (`FuelPrices`)**:
  - Motorová nafta: **38,50 Kč / litr**
  - Trakční elektřina: **4 200 Kč / MWh**
- **Validace před výjezdem (`calculateFuelRequirement()`)**:
  - Před spuštěním kola `GameViewModel` ověří zásoby nafty a elektřiny oproti potřebě všech aktivních smluvních i komerčních linek (s tolerancí $\le 0{,}05\text{ l}$ nafty a $\le 0{,}005\text{ MWh}$ elektřiny).
  - Při nedostatku se zobrazí `FuelShortageDialog` s možností rychlého dokoupení chybějícího množství na jedno kliknutí nebo přechodu do sekce Finance.
  - Pokud hráč přesto odstartuje kolo bez dostatečných zásob, chybějící energie se automaticky nakoupí na spotovém trhu s **+25 % nouzovou přirážkou**.

### B. Poplatek Správě železnic za použití dopravní cesty (`InfrastructureCostCalculator`)
Poplatek se počítá podle implementovaného modelu **Sazebníku Správy železnic 2027 (Příloha C)** v `InfrastructureTariff` a `InfrastructureCostCalculator`:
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
- **Nevypravení linky bez nasazené soupravy**: U smluvních linek $\text{roundVlKm} \times 30\text{ Kč}$ (u komerčních linek bez pokuty objednatele).
- **Chybějící strojvedoucí / nekompatibilní trakce**: Spoj nevyjede (uzemnění linky). U smluvních linek pokuta $\max(60\,000\text{ Kč},\; \text{totalKm} \times 45\text{ Kč})$ (resp. `× 40 Kč` za trakci), pokles spokojenosti o 8 % a reputace o 4 body; u komerčních linek pokles spokojenosti o 4 % a reputace o 2 body bez pokuty objednatele.
- **Neúplný vlakový doprovod** (chybějící vlakvedoucí či průvodčí): U smluvních linek pokuta **20 000 Kč** a penalizace dochvilnosti o 8 procentních bodů.
- **Chybějící ETCS na ETCS lince**: U smluvních linek pokuta **45 000 Kč** (na komerčních koridorech s ETCS kontroluje kompatibilitu již dispečink).
- **Nízká dochvilnost** ($< 75\,\%$): U smluvních linek $\max(16\,000\text{ Kč},\; \text{zpožděné spoje} \times 8\,000\text{ Kč})$.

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

## 6. Rozšířený systém náhodných událostí a miniher (`GameEvent.kt`, `MinigameModels.kt`)

Při přechodu do dalšího kola (pokud hra neskončila, dopravce má alespoň 1 aktivní linku a žádná událost právě nečeká na vyřešení) vypočítá `calculateAdaptiveTriggerProbability(roundsSinceLastEvent, activeContractsCount)` pravděpodobnost spuštění události (**15 % až 90 %** podle pauzy od poslední události + až **+15 %** bonus podle velikosti sítě, max. 95 %).

### Mechanismus výběru, miniher a ochrany dat:
1. **Katalog 18 událostí v 6 kategoriích (`EventCategory`)**:
   - `TECHNICAL`: *Porucha motoru u Motorového vozu*, *Globální výpadek dodávek náhradních dílů*, *Kritická trhlina v podvozku odhalená při defektoskopii*, *Přetržený sběrač a poškozené trolejové vedení*, *Porucha trakčního měniče u elektrické soupravy*.
   - `INFRASTRUCTURE`: *Spadlý strom po noční bouřce*, *Střet osobního automobilu s vlakem na přejezdu*, *Silná sněhová kalamita a namrzající troleje*, *Totální výpadek reléového zabezpečovacího zařízení*, *Výpadek trakční měnírny na hlavním koridoru*, *Mimořádný odklon pod napájecí soustavou*.
   - `PASSENGERS`: *Příval návštěvníků hudebního festivalu*, *Náhlý nárůst cestujících kvůli uzavírce dálnice*, *Masivní nárůst černých pasažérů a podvodných jízdenek*, *Hromadné stížnosti cestujících na zpoždění kvůli výlukám*.
   - `PERSONNEL`: *Přepadová kontrola Drážního úřadu*, *Závada odhalená na předodjezdové kontrole*.
   - `CONTRACTS`: *Nabídka mimořádné zakázky od krajského koordinátora*.
   - `ECONOMY`: *Prudký skok cen motorové nafty na světových trzích*.
2. **Podmínky aktivace a cooldowny (`selectEligibleEvent`)**:
   - Událost respektuje minimální kolo (`minRound`), podmínku trakce aktivních tratí (`requiredTraction`) i čekací dobu po předchozím výskytu (`cooldownRounds` ukládané v `eventCooldowns`).
   - Způsobilé šablony jsou vybírány váženě podle `probabilityWeight` a lokalizovány na konkrétní aktivní smluvní či komerční linku a soupravu hráče (`generateEventForActiveRoute`).
3. **5 interaktivních dispečerských miniher (`MinigameType`, `MinigameHostDialog`)**:
   - Vybrané události mohou místo textové volby nabídnout interaktivní minihru: **Posunování soupravy v depu** (`SHUNTING_PUZZLE`), **Stavění vlakové cesty** (`SWITCH_ROUTING`), **Reakce na návěstidla a brzdění** (`SIGNAL_BRAKING`), **Diagnostika a oprava závady** (`FAULT_DIAGNOSIS`) a **Spřahování a řazení soupravy** (`TRAIN_COMPOSITION`).
4. **Skryté penalizace, proházené možnosti a okno výsledku (`EventDialog`)**:
   - U textových voleb jsou číselné dopady předem skryté a pořadí možností náhodně proházené. Po výběru (nebo dohrání minihry) se nejprve zobrazí okno vyhodnocení (`resultStoryText`) a po potvrzení se provede `resolveEvent` a `executeRound`.
5. **Insolvence a atomický zámek**:
   - Příznak `isResolvingEvent` brání vícenásobnému vyhodnocení stejného kliknutí.
   - Pokud finanční dopad zvoleného řešení srazí zůstatek společnosti pod 0 Kč (`newMoney < 0`), dochází k okamžitému vyhlášení platební neschopnosti (`GAME_OVER`).
   - V průběhu běžného kola (mimo mimořádnou událost a mimo výpověď smlouvy) nastává bankrot při poklesu hotovosti pod **-250 000 Kč**.
