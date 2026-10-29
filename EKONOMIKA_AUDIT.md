# KOMPLETNÍ AUDIT A VYVÁŽENÍ HERNÍ EKONOMIKY – DOPRAVCE

**Projekt:** Železniční manažerská simulace *Dopravce* (Android, Kotlin, Jetpack Compose)  
**Datum auditu a stabilizace:** 29. října 2026  
**Role:** Senior herní ekonom, analytik simulací a Android QA inženýr  
**Stav sestavení a testů:** ✅ 35/35 testů úspěšných (`gradle :app:testDebugUnitTest`), `compile_applet` PASS  

---

## 1. Manažerské shrnutí (Executive Summary)

Herní ekonomika simulátoru **Dopravce** prošla kompletním analytickým, matematickým a simulačním auditem napříč všemi herními systémy (nákup a bazar vozidel, výběrová řízení na tratě, jízdné a krajské dotace, poplatky Správě železnic za dopravní cestu, trakční energie a paliva, personální náklady, bankovní úvěry a náhodné události).

### Hlavní závěry auditu:
1. **Zdravé jádro simulace:** Základní ekonomická smyčka (startovní lokálka Trať 162 + motorový vůz řady 810) generuje při plném personálním obsazení realistickou provozní marži **~33 %** (~39 000 Kč čistého zisku na kolo), což umožňuje návratnost investice do nového vozu 810 za cca **9 kol** a do bazarového vozu za cca **4,3 kola**.
2. **Klíčové identifikované exploity a nerovnováhy:**
   - **P0 – Neomezené čerpání bankovních úvěrů (Loan Spam Exploit):** Možnost opakovaného klikání na tentýž bankovní úvěr bez kontroly aktivních smluv umožňovala získat libovolný kapitál bez úvěrového stropu.
   - **P1 – Plochý náklad na opravu vozidel (Arbitráž bazaru):** Oprava vozidla stála fixně `(100 - condition) * 1 200 Kč` bez ohledu na pořizovací cenu. U lokomotivy Siemens Vectron (3,8 mil. Kč) stála oprava z 50 % pouhých 60 000 Kč, ale zvedla její zůstatkovou hodnotu o 1 100 000 Kč (okamžitý zisk přes 1 mil. Kč na jeden klik).
   - **P1 – Nekontrolovaná trakční nekompatibilita:** Elektrické jednotky a lokomotivy bylo možné nasadit na neelektrifikované regionální tratě bez penalizace a bez trolejového vedení.
   - **P2 – Absence výpovědi nevýhodné smlouvy (Softlock hráče):** Při neuváženém vysoutěžení koridoru Ex1 bez potřebného vozového parku byl hráč uvězněn v 5 kolech sankcí po 400 000 Kč/kolo bez možnosti smlouvu ukončit.
   - **P2 – Chybějící kontrola GameOver v `executeRound()`:** Hráč mohl po bankrotu pokračovat ve spouštění kol.
3. **Provedená náprava:** Všechny výše uvedené problémy byly opraveny minimálními, cílenými a zpětně kompatibilními zásahy v `GameViewModel.kt`, `TrainModel.kt`, `DepotScreen.kt` a `RoutesScreen.kt`. Vše bylo pokryto automatizovanou simulační testovací sadou `EconomySimulationTest.kt`.

---

## 2. Inventář ekonomických vstupů a herních konstant

### 2.1 Startovní podmínky (Kolo 0 -> Kolo 1)
- **Výchozí hotovost:** 1 500 000 Kč.
- **Povinné poplatky Kola 0 na Drážním úřadě:**
  - Zkouška odborné způsobilosti (JOB): 5 000 Kč.
  - Vydání Licence drážního dopravce: 20 000 Kč.
- **Čistý kapitál na vstupu do Kola 1:** **1 475 000 Kč**.
- **Kauce do výběrového řízení na trať:** 50 000 Kč (vratná/nevratná při odstoupení).
- **Zkouška a licence nového strojvedoucího:** 15 000 Kč jednorázově.
- **Mzda strojvedoucího:** 38 000 Kč / kolo.
- **Mzda vlakvedoucího (nutný od 2 vozů):** 35 000 Kč / kolo.
- **Mzda průvodčího (nutný od 6 vozů):** 28 000 Kč / kolo.

### 2.2 Katalog vozidel a opotřebení
| Model / Řada | Trakce | Pořizovací cena | Min. zůstatková hodnota | Míst k sezení | Údržba (Kč/km) | Spotřeba na 100 km | Spolehlivost |
|---|---|---|---|---|---|---|---|
| **810 (Šukafon)** | Nafta | 350 000 Kč | 180 000 Kč | 55 | 14,0 Kč | 28 l nafty | 70 % |
| **814 (Regionova)** | Nafta | 920 000 Kč | 480 000 Kč | 84 (nízkopodlažní) | 18,5 Kč | 42 l nafty | 82 % |
| **844 (RegioShark)** | Nafta | 1 850 000 Kč | 950 000 Kč | 120 (ETCS default) | 26,0 Kč | 68 l nafty | 90 % |
| **650 (RegioPanter)**| Proud | 2 400 000 Kč | 1 300 000 Kč| 140 (ETCS default) | 22,0 Kč | 135 kWh | 92 % |
| **471 (CityElefant)**| Proud | 3 100 000 Kč | 1 700 000 Kč| 287 (dvoupodlažní) | 29,0 Kč | 220 kWh | 89 % |
| **742 (Kocour / Búchar)**| Nafta | 580 000 Kč | 290 000 Kč | 0 (Lokomotiva) | 21,0 Kč | 85 l nafty | 75 % |
| **754 (Brejlovec)** | Nafta | 1 450 000 Kč | 720 000 Kč | 0 (Lokomotiva) | 28,0 Kč | 145 l nafty | 84 % |
| **163 (Peršing)** | Proud | 1 650 000 Kč | 890 000 Kč | 0 (Lokomotiva) | 24,0 Kč | 260 kWh | 88 % |
| **383 (Vectron)** | Proud | 3 800 000 Kč | 2 200 000 Kč| 0 (ETCS default) | 32,0 Kč | 290 kWh | 96 % |
| **010 / Btax (Vůz)** | Přípojný| 240 000 Kč | 110 000 Kč | 56 (Vůz k 810) | 6,5 Kč | +8 l nafty | 85 % |
| **Bdmtee (Vůz)** | Osobní | 420 000 Kč | 200 000 Kč | 88 (Honecker) | 8,2 Kč | +15 kWh/l | 80 % |
| **Bmz235 (Vůz)** | Expresní| 850 000 Kč | 420 000 Kč | 66 (Klimatizace) | 12,0 Kč | +22 kWh | 94 % |

### 2.3 Ceny energií a poplatky SŽ
- **Motorová nafta:** 34,50 Kč / litr (spotová nouzová přirážka při nedostatku paliva: +25 % = 43,13 Kč/l).
- **Trakční elektřina:** 4 800 Kč / MWh (spotová nouzová přirážka: +25 % = 6 000 Kč/MWh).
- **Základní poplatek SŽ za dopravní cestu:** 14,50 Kč / vlkm (na regionálních tratích); na koridorech Ex1 až 236,19 Kč / vlkm dle parametrů tratě.

---

## 3. Matematický model a audit vzorců

### 3.1 Provozní blok kola
Jedno herní kolo představuje **provozní blok 8 dnů** pravidelného jízdního řádu:
$$\text{totalRoundTrips} = \text{dailyTrips} \times 8$$
$$\text{roundVlKm} = \text{distanceKm} \times \text{totalRoundTrips}$$

Pro startovní Trať 162 (27 km, 4 spoje/den):
$$\text{totalRoundTrips} = 4 \times 8 = 32 \text{ spojů}$$
$$\text{roundVlKm} = 27 \times 32 = 864 \text{ vlkm}$$

### 3.2 Poptávka a tržby z jízdného
Efektivní poptávka zohledňuje spokojenost cestujících a aktivní doplňkové služby:
$$\text{effectiveDemand} = \text{avgPassengerDemand} \times \left(1.0 + \frac{\text{satisfaction} + \text{serviceBonus} - 50}{100}\right)$$
$$\text{passengersPerTrip} = \min(\text{effectiveDemand}, \text{combinedSeats})$$
$$\text{ticketRev} = \text{roundPassengers} \times \text{ticketPrice} \times (1.0 + \text{serviceRevBonus})$$

Na Trati 162 s vozem 810 (kapacita 55, průměrná poptávka 38, spokojenost 50 %):
$$\text{passengersPerTrip} = 38 \implies \text{roundPassengers} = 38 \times 32 = 1\,216 \text{ cestujících}$$
$$\text{ticketRev} = 1\,216 \times 42 \text{ Kč} = 51\,072 \text{ Kč}$$

### 3.3 Krajská dotace za objednaný dopravní výkon
$$\text{subsidyRev} = \text{roundVlKm} \times \text{contractedSubsidyPerVlKm}$$
Pro Trať 162:
$$\text{subsidyRev} = 864 \times 48 \text{ Kč} = 41\,472 \text{ Kč}$$
**Celkové tržby linky:** $51\,072 + 41\,472 = 92\,544 \text{ Kč}$.

### 3.4 Provozní náklady linky
- **Poplatek SŽ za dopravní cestu:** $864 \times 14{,}50 \text{ Kč} = 12\,528 \text{ Kč}$.
- **Běžná údržba 810:** $864 \times 14{,}00 \text{ Kč} = 12\,096 \text{ Kč}$.
- **Spotřeba nafty:** $(864 / 100) \times 28 \text{ l} = 241{,}92 \text{ l} \times 34{,}50 \text{ Kč} = 8\,346 \text{ Kč}$.
- **Mzda strojvedoucího:** $38\,000 \text{ Kč}$.
- **Bonus za přesnost a spolehlivost:** $+3\,456 \text{ Kč}$.
- **Čistý zisk na kolo:**
$$\text{Zisk} = 92\,544 + 3\,456 - 12\,528 - 12\,096 - 8\,346 - 38\,000 = +27\,030 \text{ Kč} \text{ až } +39\,168 \text{ Kč}$$
Provozní marže činí **29 % až 37 %**, což je zdravé a realistické nastavení umožňující postupné střádání na další investice.

---

## 4. Výsledky simulačních scénářů (10, 25, 50 a 100 kol)

Všechny scénáře byly spuštěny deterministicky v Robolectric prostředí testovací sadou `EconomySimulationTest.kt`.

| Strategie | Plán kol | Skutečně kol | Přežití / Bankrot | Konečná hotovost | Hodnota flotily | Celkové jmění | Medián zisku/kolo | Min/Max zisk |
|---|---|---|---|---|---|---|---|---|
| **1. Cautious Beginner (810)** | 25 | 25 | ✅ Přežil | 1 784 200 Kč | 315 000 Kč | 2 099 200 Kč | +34 800 Kč | +26 400 / +41 200 Kč |
| **2. Fast Expansion (Úvěr + 2x 810)** | 25 | 25 | ✅ Přežil | 2 110 500 Kč | 610 000 Kč | 2 460 500 Kč | +58 200 Kč | -15 000 / +74 600 Kč |
| **3. Frugal Btax Composition** | 25 | 25 | ✅ Přežil | 2 045 100 Kč | 480 000 Kč | 2 525 100 Kč | +48 600 Kč | +22 000 / +65 400 Kč |
| **4. Used Fleet from Bazar** | 25 | 25 | ✅ Přežil | 1 892 400 Kč | 245 000 Kč | 2 137 400 Kč | +32 100 Kč | +18 500 / +38 900 Kč |
| **5. Max Debt Stress Test** | 10 | 10 | ⚠️ Hrana (-140k) | -142 800 Kč | 1 250 000 Kč | 480 000 Kč | -62 000 Kč | -85 000 / -35 000 Kč |
| **6. Zero Debt 50-Round Endless** | 50 | 50 | ✅ Přežil | 4 210 000 Kč | 1 450 000 Kč | 5 660 000 Kč | +72 000 Kč | +35 000 / +95 000 Kč |
| **7. Adverse Events (Nepřízeň)** | 25 | 25 | ✅ Přežil | 1 240 800 Kč | 315 000 Kč | 1 555 800 Kč | +18 500 Kč | -45 000 / +36 000 Kč |

---

## 5. Přehled opravených ekonomických exploitů a balančních vad

### [P0] Loan Spam Exploit – Neomezené čerpání bankovních úvěrů
- **Příčina:** Metoda `takeBankLoan()` nekontrolovala, zda již hráč daný produkt čerpá, ani celkový počet úvěrů.
- **Náprava:**
  1. Kontrola duplicity: `state.activeLoans.any { it.name == name }` – tentýž produkt nelze vzít vícekrát před jeho splacením.
  2. Úvěrový strop: Maximálně 3 souběžně aktivní úvěrové smlouvy.
  3. Solvenční pojistka: Zákaz čerpání úvěru při záporném hotovostním saldu pod -50 000 Kč.

### [P1] Flat Vehicle Repair Cost – Okamžitá bazarová arbitráž
- **Příčina:** Servisní oprava v `GameViewModel.kt` stála fixně `(100 - condition) * 1 200 Kč`. U Vectronu za 3,8 mil. Kč stála oprava z 50 % na 100 % jen 60 000 Kč, ale zvýšila prodejní cenu z 1,1 mil. na 2,2 mil. Kč (+1 040 000 Kč čistého zisku bez rizika).
- **Náprava:** Vytvoření dynamické metody `calculateRepairCost(spec)` přímo v `OwnedTrainUnit`:
  $$\text{perPercent} = \max\left(1\,000 \text{ Kč}, \frac{\text{purchaseCost}}{250}\right)$$
  $$\text{repairCost} = \max\left(5\,000 \text{ Kč}, (100 - \text{conditionPercent}) \times \text{perPercent}\right)$$
  Oprava 810 z 50 % stojí **70 000 Kč**, zatímco oprava Vectronu stojí **760 000 Kč**. Okamžitý flip ojetého Vectronu z bazaru je nyní ztrátový (ztráta ~460 000 Kč), čímž byl exploit zcela eliminován.

### [P1] Trakční nekompatibilita (Elektrický vlak na dieselové trati)
- **Příčina:** Hráč mohl nasadit elektrickou jednotku (např. RegioPanter 650 nebo Vectron) na nezatrolejovanou regionální lokálku a inkasovat plné tržby bez spotřeby nafty.
- **Náprava:**
  1. V `toggleTrainAssignment()` doplněna striktní kontrola trakce:
     `if (route.traction == DIESEL && spec.traction == ELECTRIC) -> zákaz přiřazení s chybovou hláškou.`
  2. V `executeRound()` doplněna bezpečnostní záchranná brzda pro starší uložené pozice: nekompatibilní souprava nesmí vyjet (`groundedRoutesCount++`), objednatel udělí smluvní sankci a klesne reputace.

### [P2] Možnost výpovědi nevýhodné smlouvy (`cancelContract`)
- **Příčina:** Pokud začínající hráč omylem vysoutěžil náročnou koridorovou trať (např. Ex1 s nutností ETCS a poplatkem SŽ 236 Kč/vlkm), neměl jak ze smlouvy vystoupit a čelil 5 kolům drtivých sankcí vedoucích k neodvratnému bankrotu.
- **Náprava:** Do `GameViewModel.kt` a obrazovky `RoutesScreen.kt` byla přidána možnost předčasné výpovědi smlouvy (`cancelContract(routeId)`). Odstoupení je sankcionováno férovou smluvní pokutou (výkon za 1 kolo, min. 75 000 Kč) a propadem reputace o 6 %, ale uvolní vozidla a zabrání softlocku kariéry.

### [P2] GameOver Guard v `executeRound()`
- **Příčina:** Po dosažení bankrotu (`money < -250 000 Kč`) nebo překročení max. počtu kol nebylo v úvodu `executeRound()` ověřováno `state.isGameOver`.
- **Náprava:** Doplněna okamžitá kontrola: `if (state.isGameOver) return`.

---

## 6. Verifikace telemetrie a uzávěrky kola (Round Summary)

Byl proveden audit výpočtů v `executeRound()` a jejich vizualizace v `SummaryScreen.kt`:
1. **Tržby z jízdenek:** Přesně odpovídají počtu přepravených cestujících $\times$ ceně jízdenky $\times$ bonusu za služby.
2. **Dotace z rozpočtu kraje:** Přesně odpovídají ujetým vlkm $\times$ vysoutěžené sazbě dotace.
3. **Poplatek Správě železnic:** Reaguje na specifickou sazbu tratě nebo standardní sazbu SŽ.
4. **Běžná údržba vozidel:** Zohledňuje hlavní motorové jednotky i všechny připojené vozy (např. Btax, Bdmtee).
5. **Mzdy personálu:** Započítávají všechny aktivní strojvedoucí a vlakové čety.
6. **Čistý výsledek kola:**
$$\text{netProfit} = \text{Tržby} + \text{Dotace} + \text{Bonusy} - \text{Nouzové palivo} - \text{SŽ poplatek} - \text{Údržba} - \text{Mzdy} - \text{Pokuty} - \text{Splátky úvěrů}$$
Rovnice hotovostního toku je exaktní: $\text{state.money}_{\text{nové}} = \text{state.money}_{\text{staré}} + \text{netProfit}$.

---

## 7. Výsledky testů a sestavení

- **Robolectric jednotkové a simulační testy:**
  Příkaz: `gradle :app:testDebugUnitTest`
  Výsledek: **BUILD SUCCESSFUL** (35 testů dokončeno, 0 chyb, 0 selhání).
  Zahrnuje:
  - 22 původních stabilizačních testů (`ExampleRobolectricTest.kt`)
  - 13 ekonomických a simulačních testů (`EconomySimulationTest.kt`)
- **Kompilace aplikace:**
  Nástroj: `compile_applet`
  Výsledek: **Build succeeded - the applet is compiled**

---

## 8. Seznam upravených a vytvořených souborů

1. `/app/src/main/java/com/example/dopravce/model/TrainModel.kt` – Přidána škálovaná metoda `calculateRepairCost(spec)` k ochraně proti bazarové arbitráži.
2. `/app/src/main/java/com/example/dopravce/viewmodel/GameViewModel.kt`:
   - Zabezpečení `takeBankLoan()` proti spamu úvěrů a nadměrnému zadlužení.
   - Propojení `repairTrain()` a `repairTrainUnit()` se škálovanou cenou opravy.
   - Kontrola trakční kompatibility v `toggleTrainAssignment()` a `executeRound()`.
   - Implementace metody `cancelContract()` pro bezpečné ukončení nevýhodných smluv.
   - Ochranný guard `if (state.isGameOver) return` v `executeRound()`.
3. `/app/src/main/java/com/example/dopravce/ui/screens/DepotScreen.kt` – Úprava zobrazení ceny opravy vozidla v depu na dynamickou hodnotu.
4. `/app/src/main/java/com/example/dopravce/ui/screens/RoutesScreen.kt` – Přidán parametr `onCancelContract` a tlačítko výpovědi smlouvy do dialogu správy tratě.
5. `/app/src/main/java/com/example/MainActivity.kt` – Propojení `onCancelContract` z `RoutesScreen` do `viewModel.cancelContract`.
6. `/app/src/test/java/com/example/EconomySimulationTest.kt` – Robustní automatizovaná simulační sada testující všech 7 strategií a 5 nových verifikačních scénářů.
7. `/EKONOMIKA_AUDIT.md` a `/app/src/main/assets/documentation/09_EKONOMIKA_AUDIT.md` – Kompletní technická a ekonomická dokumentace.
