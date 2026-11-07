# Kompletní audit a implementační plán: Dopravce v osobní dopravě

Tento dokument představuje hloubkovou analýzu aktuálního stavu hry **Dopravce v osobní dopravě** (Kotlin, Jetpack Compose, MVVM) a plán systematických oprav a rozvoje podle priorit P1, P2 a P3.

---

## 1. Výsledky kompletního auditu repozitáře (Etapa 1)

Audit byl proveden prozkoumáním skutečných implementací modelů, ViewModelů, ekonomických enginů, UI komponent a testů. Níže jsou uvedeny potvrzené nálezy se soubory a čísly řádků.

### Přehled potvrzených nálezů

| ID | Oblast | Závažnost | Soubor a řádky | Popis problému |
|---|---|---|---|---|
| **N1** | Výběrová řízení | **P1** | `TenderEvaluationEngine.kt:103-120, 166-174` | Rozdílné podmínky způsobilosti v `evaluateTender()` vs `getDetailedScoredBids()`. Absence jednotného výstupu s důvody diskvalifikace. |
| **N2** | Konkurence AI | **P1** | `GameViewModel.kt:1033-1055, 1484`, `GameState.kt:62` | Při výhře AI dopravce se nevytváří `CompetitorContract`. Konkurenční smlouvy se v kolech neaktualizují a trať není obsazena. |
| **N3** | Provoz & Flotila | **P1** | `GameViewModel.kt:1501-1505, 1604-1649` | Při nasazení více souprav dostává každá plný nájezd linky (`totalKm`). Dochází k násobení km, paliva, údržby i opotřebení. Kapacity se chybně sčítají jako 1 vlak. |
| **N4** | Jízdní řád tratí | **P1** | `TenderEvaluationEngine.kt:251` | `(route.dailyTrips / 2).coerceIn(4, 16)` vytváří minimálně 4 páry (8 spojů denně) i pro trati s menším počtem spojů (např. 4 jízdy denně). |
| **N5** | Délka kola | **P1** | `RoutesScreen.kt:653, 1017, 1124` | V UI se zobrazuje 8 dní (`contractRounds * 8` a „8 provozních dní“) namísto pravidla 1 kolo = 1 měsíc = 30 provozních dní. |
| **N6** | Vyhodnocení spojů | **P1** | `GameViewModel.kt:1729, 1857`, `SummaryScreen.kt:383` | `actualRuns` bylo nastaveno na plný počet spojů i při uzemnění linky (`groundedRoutesCount`). Hlášení paušálně vinilo strojvedoucí i při trakční nekompatibilitě. |
| **N7** | Spotřeba energie | **P2** | `SummaryScreen.kt:350-358` | `if (summary.dieselConsumedLiters > 0)` způsobilo, že se při smíšeném provozu elektřina vůbec nezobrazila. Ořezání `.toInt()` mazalo přesnost MWh. |
| **N8** | Katalog vozidel | **P2** | `TrainModel.kt:392, 411, 440-445` | `minResaleValue` u SPEC_362 bylo 10 Kč a u SPEC_ABMZ346 20 Kč. `TrainCatalog.getById()` při neznámém ID tiše vracel 810. |
| **N9** | Hledání a tendry | **P2** | `RoutesScreen.kt:516-525` | Vyhledávání trati bez otevřeného tendru generovalo ad-hoc objekt, na který nešlo podat nabídku (`submitTenderBid` nenašel tendr v `availableTenders`). |
| **N10**| Návrh vozidel | **P2** | `RouteTenderModels.kt:48-60`, `RoutesScreen.kt:984-1150` | Hráč nemohl v nabídce navrhnout konkrétní vozidla z depa ani nové typy z katalogu. `TenderBid` neukládal specifikaci navržených vozidel. |

---

## 2. Implementační plán dle priorit (Etapa 2)

### Fáze P1: Kritické opravy systémové logiky a ekonomiky

#### Úkol P1.1: Jednotný engine vyhodnocování tendrů a technické způsobilosti
- **Cíl**: Sjednotit `evaluateTender()` a `getDetailedScoredBids()` do jediného centrálního mechanismu.
- **Implementace**:
  - Třída/metoda `TenderEvaluationEngine.evaluateTenderComprehensively()` vracející `TenderEvaluationResult`:
    - `eligibleBids: List<DetailedScoredBid>` (seřazeno podle skóre s hodnocením a pořadím),
    - `ineligibleBids: List<DisqualifiedBid>` (obsahuje `bid` a konkrétní textové i lokalizované důvody diskvalifikace: chybějící licence, nedostatek financí, trakční nekompatibilita, nedostatečná kapacita),
    - `winner: DetailedScoredBid?`.
  - Soutěžní aréna (`TenderCompetitionArenaDialog`) vizualizuje přímo výsledek tohoto centrálního enginu.
- **Dotčené soubory**: `TenderEvaluationEngine.kt`, `TenderCompetitionArenaDialog.kt`, `GameViewModel.kt`, `RouteTenderModels.kt`.
- **Testy**: Ověřit identické pořadí v aréně i enginu; vyloučení nezpůsobilého dopravce; zachování licence a financí.

#### Úkol P1.2: Životní cyklus smluv konkurenčních dopravců (`CompetitorContract`)
- **Cíl**: Zprovoznit obsazování tratí konkurencí po vítězství AI.
- **Implementace**:
  - V `GameViewModel.resolveTenderEvaluation()` při výhře AI:
    - Vytvořit instanci `CompetitorContract` a přidat ji do `state.competitorContracts`.
    - Aktualizovat stav tendru na `AWARDED`.
  - V `executeRound()`:
    - Snížit `contractRoundsLeft` u všech konkurenčních smluv.
    - Exspirované smlouvy (`contractRoundsLeft <= 0`) vyřadit a trať uvolnit pro nové soutěže.
  - V `replenishAvailableTenders()`:
    - Vyloučit tratě provozované hráčem (`activeContracts`) i konkurencí (`competitorContracts`).
- **Dotčené soubory**: `GameViewModel.kt`, `TenderEvaluationEngine.kt`, `GameState.kt`, `GameRepository.kt`.
- **Testy**: Výhra AI vytvoří záznam; trať nelze opakovaně soutěžit; po vypršení smlouvy se trať znovu uvolní.

#### Úkol P1.3: Rozdělení výkonu a ekonomiky při nasazení více souprav
- **Cíl**: Odstranit násobení nájezdu, paliva a opotřebení, když linku obsluhuje více souprav.
- **Implementace**:
  - Spočítat počet obsluhovaných spojů pro každou soupravu: `runsPerUnit = route.totalRoundTrips / assignedUnits.size`.
  - Každé soupravě přiřadit její reálný nájezd `unitKm = runsPerUnit * route.distanceKm`.
  - Spotřebu nafty/elektřiny a údržbu počítat z reálného poměrného nájezdu.
  - Kapacitu posuzovat na úrovni jednoho vlaku (minimální kapacita ze souprav na lince musí splnit požadavek objednatele).
- **Dotčené soubory**: `GameViewModel.kt`, `TenderCostEstimateCalculator.kt`, `InfrastructureCostCalculator.kt`.
- **Testy**: Celkový součet ujetých km všech souprav se rovná `route.roundVlKm`; spotřeba paliva odpovídá přesně kilometrům trati.

#### Úkol P1.4: Oprava generování vlakových párů a délky herního kola
- **Cíl**: Pevné ukotvení pravidla 1 kolo = 30 provozních dní a přesné páry vlaků.
- **Implementace**:
  - `generateTenderForRoute`: `val pairs = (route.dailyTrips / 2).coerceAtLeast(1)`.
  - `RoutesScreen.kt`: Opravit zobrazení `contractRounds * 30 dní` a `(30 provozních dní)`.
- **Dotčené soubory**: `TenderEvaluationEngine.kt`, `RoutesScreen.kt`.
- **Testy**: Počet spojů tendru přesně odpovídá `route.dailyTrips * 30`.

#### Úkol P1.5: Skutečný provoz, uzemněné linky a důvody nevypravení
- **Cíl**: `actualRuns = 0` při zákazu výjezdu a přesné evidování důvodů.
- **Implementace**:
  - Pokud je linka uzemněna (`isTractionMismatch`, `!hasDriver`, `assignedUnits.isEmpty()`), nastavit `actualRuns = 0`.
  - Zaznamenat konkrétní důvod do `RouteRoundResult.groundedReason` a předat do `RoundSummary`.
- **Dotčené soubory**: `GameViewModel.kt`, `RouteResultModels.kt`, `GameState.kt`, `SummaryScreen.kt`.
- **Testy**: Uzemněná linka má `actualRuns = 0` a `cancelledRunsCount = plannedRuns`.

---

### Fáze P2: Obrazovky, data, bazar a vizualizace

#### Úkol P2.1: Nezávislé zobrazení spotřeby nafty a elektřiny
- V `SummaryScreen.kt` a `FinanceScreen.kt` zobrazit samostatně řádek pro naftu (pokud > 0) i pro elektřinu (pokud > 0).
- Zachovat formátování MWh na 2 desetinná místa (např. `0.45 MWh`).

#### Úkol P2.2: Zobrazení kapacity soupravy vs flotily
- V `RoutesScreen.kt` a detailech smluv zobrazovat:
  - kapacitu jedné soupravy (míst/vlak),
  - počet nasazených souprav,
  - celkovou kapacitu flotily na trati,
  - indikaci splnění požadavku objednatele na spoj.

#### Úkol P2.3: Oprava zůstatkových hodnot v katalogu vozidel
- V `TrainModel.kt` nastavit u SPEC_362 `minResaleValue = 1_250_000L` a u SPEC_ABMZ346 `minResaleValue = 200_000L`.
- V `TrainCatalog.getById()` ošetřit neznámá ID s varováním.

#### Úkol P2.4: Oprava vyhledávání a odemykání tratí
- V `RoutesScreen.kt` při vyhledávání zobrazit stav: „Otevřená soutěž“ vs „Zatím nevyhlášeno“ vs „Obsazeno konkurencí“.
- Nabídku lze podat pouze do platně vyhlášeného tendru.

#### Úkol P2.5: Nezávazný návrh vozidel při podání nabídky
- Rozšířit `TenderBid` o seznam navržených vozidel (`proposedVehicleSpecIds`, `proposedVehicleNames`).
- V `SubmitBidSheet` umožnit hráči vybrat vozidla z depa i z katalogu (pouze jako nezávazný návrh).
- Přenést návrh do historie smlouvy pro porovnání se skutečností.

---

### Fáze P3: Rozvojové funkce

1. **Plánovač vozidel a souprav pro tendry**: Interaktivní volba a ověření kompatibility (trakce, kapacita, ETCS, nízkopodlažnost) v nabídkovém dialogu.
2. **Přehled konkurenčních linek na trhu**: Karta či záložka zobrazující, který konkurent obsluhuje které tratě a kolik kol zbývá do vypršení smlouvy.
3. **Statistiky a historie výkonů linek**: Zobrazení vývoje tržeb, nákladů, dochvilnosti a cestujících za uplynulá kola.
4. **Rozšíření údržby a služeb**: Vliv Wi-Fi, klimatizace a čistoty na hodnocení objednatele.
