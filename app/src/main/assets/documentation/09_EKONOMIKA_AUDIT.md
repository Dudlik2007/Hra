# 09. Audit a vyvážení herní ekonomiky

## 1. Manažerské shrnutí
Tento dokument shrnuje matematický model, ekonomické vstupy, implementované balanční zásahy a výsledky ověřování herní ekonomiky ve hře **Dopravce** (verze **17.0**).

Ekonomika byla simulována a testována pro různé herní strategie v horizontech 10, 15, 25, 50 i 100 kol (začátek s řadou 810, expanze přes úvěry, souprava 810 + Btax, nákupy v bazaru, účast ve výběrových řízeních, **komerční linky bez dotací** s cenotvorbou `0–180 %` a dlouhodobý Nekonečný režim).

---

## 2. Základní ekonomické veličiny (verze 17.0)

- **Startovní kapitál:** 1 500 000 Kč (po dokončení Kola 0 na Drážním úřadě čistých **1 475 000 Kč** a 4–5 balení kávy podle volby).
- **Provozní blok kola:** **1 celý kalendářní měsíc = 30 provozních dní** (`roundPeriodMultiplier = 30`).
- **Kauce na podání nabídky do tendru:** **50 000 Kč** (`submitTenderBid`). Komerční linky bez dotací mají kauci **0 Kč** a spouští se ihned od 1. kola.
- **Zkouška strojvedoucího na Drážním úřadě:** **15 000 Kč**.
- **Mzdy za kolo:**
  - Strojvedoucí: **38 000 Kč / kolo**
  - Vlakvedoucí: **35 000 Kč / kolo** (vyžadován od 2 vozidel v soupravě)
  - Průvodčí: **28 000 Kč / kolo** (vyžadován od 6 vozidel v soupravě)
- **Ceny energií a modernizací:**
  - Motorová nafta: **38,50 Kč/l** (+25 % spotová nouzová přirážka při vyčerpání zásob)
  - Trakční elektřina: **4 200 Kč/MWh** (+25 % spotová nouzová přirážka při vyčerpání zásob)
  - Retrofit palubního ETCS Level 2: **350 000 Kč**
  - Instalace palubní Wi-Fi: **60 000 Kč** (přináší **+4 %** bonus k tržbám jízdného na smluvní lince)
- **Poplatek za dopravní cestu (Sazebník SŽ 2027, Příloha C):**
  - Základní sazba za hrubý tunový km `zi = 0,08163 Kč/hrtkm` (`zrp = 0,0`), hmotnost cestujících `0,08 t/sedadlo`, hmotnostní koeficient `mPK` `0,85–1,30` a staniční přístupové sazby `CPK` podle kategorií 11–15 (`0,04–0,11 Kč`).

---

## 3. Klíčové opravené exploity a balanční zásahy

### 3.1 Plochá cena oprav a bazarová arbitráž (vyřešeno)
Původní jednoduchý výpočet oprav umožňoval koupit v bazaru levně poškozené drahé vozidlo, opravit jej za zlomek ceny a se ziskem ihned prodat.
- **Implementované řešení (`OwnedTrainUnit.calculateRepairCost`):**
  ```kotlin
  val perPercent = (spec.purchaseCost / 250.0).toLong().coerceAtLeast(1_000L)
  return ((100 - clampedCondition) * perPercent).coerceAtLeast(5_000L)
  ```
  Cena opravy je přímo úměrná pořizovací ceně vozidla (např. oprava řady 810 z 50 % stojí 70 000 Kč, zatímco oprava Vectronu 383 z 50 % stojí 760 000 Kč). Bazarový přeprodej bez provozu je ztrátový.

### 3.2 Limity bankovních úvěrů a předčasné splacení (vyřešeno)
- Nabídku tvoří *Malý provozní úvěr* (500 000 Kč, 65 000 Kč / 10 kol) a *Investiční úvěr na vlaky* (2 000 000 Kč, 230 000 Kč / 10 kol).
- V `takeBankLoan` je zavedena kontrola duplicitního produktu, limit max. **3 aktivních úvěrů**, strop celkového budoucího dluhu **6 000 000 Kč**, zákaz čerpání při hotovosti pod **-50 000 Kč** a kontrola aritmetického přetečení i dostatečné splátky vůči poslednímu úmoru.
- Hráč může úvěr kdykoliv předčasně doplatit (`repayLoanEarly`) zaplacením pouze zbývající jistiny bez budoucích úroků.

### 3.3 Trakční kompatibilita a tendry (vyřešeno)
- Elektrická hnací vozidla nelze přiřadit na neelektrifikovanou trať (`toggleTrainAssignment`) ani s nimi podat způsobilou nabídku do dieselového tendru (`TenderEvaluationEngine`).
- V `executeRound()` funguje pojistná kontrola, která při nekompatibilitě trakce soupravu uzemní.
- Tendry pracují s cenovou elasticitou jízdného a vícekriteriálním hodnocením (50 % kompenzace, 20 % flotila, 15 % reputace, 15 % dochvilnost), takže podstřelené jízdné nebo přemrštěné dotace automaticky znevýhodňují hráče oproti AI konkurentům (`AiCarrierBiddingEngine`).

### 3.4 Vyvážení komerčních linek bez dotací (`CommercialEconomyEngine`)
- Komerční linky nenesou žádnou státní ani krajskou kompenzaci (`0 Kč` dotace), čímž nutí hráče vyvažovat kapacitu nasazených souprav, frekvenci (`1–10` párů spojů) a cenu jízdenky (`0 %–180 %` tržního základu).
- Při ceně `0 Kč (0 %)` roste poptávka propagačně až na `1,52×` základního vytížení, avšak `ticketRevenue` je striktně `0 Kč`, takže nelze generovat falešné příjmy ze služebních bonusů na bezplatné jízdence.
- Odchod z komerční linky je bez smluvní pokuty i bez ztráty reputace.

### 3.5 Předčasné ukončení smluvní linky (`cancelContract`) a ochrana po bankrotu
- Funkce `cancelContract` umožňuje vypovědět nevýhodnou tendrovou smlouvu za jednorázovou pokutu $\max(75\,000\text{ Kč},\; \text{roundVlKm} \times 30\text{ Kč})$ a pokles reputace o 6 bodů (u komerční linky `0 Kč` a `0` pokles reputace), čímž uvolní vozidla a personál.
- V `executeRound()` (práh `-250 000 Kč`), `cancelContract()` (práh `-250 000 Kč`) i `resolveEvent()` (práh `< 0 Kč` – okamžitá platební neschopnost po mimořádné události) je konzistentně nastaven přechod do `isGameOver = true` a blokace dalších ekonomických operací.

---

## 4. Výsledky testů

- **Ekonomické simulace (`EconomySimulationTest.kt` – 46 testů & `FullEconomyAuditSimulationTest.kt` – 3 testy):** Úvěry, opravy, palivo, bazar, víceleté kampaně i extrémní scénáře.
- **Tendry a SŽ 2027 (`TenderEconomyTest.kt` – 14 testů & `AiCompetitorBiddingTest.kt` – 12 testů):** Výpočet hmotností, tarify Přílohy C, elasticita poptávky a vícekriteriální vyhodnocení tendrů proti AI.
- **Komerční linky (`CommercialEconomyAndNetworkUnitTest.kt` – 3 testy & `CommercialRoutesTest.kt` – 4 testy):** Dijkstrův pathfinding, vyhledávání stanic, `0 %–180 %` elasticita, nulové dotace a bezplatné ukončení.
- **Náhodné události (`GameEventSystemTest.kt` – 11 testů):** Dopady na finance/reputaci/spokojenost, adaptivní spouštění, cooldowny, vážený výběr, minihry a insolvence.
