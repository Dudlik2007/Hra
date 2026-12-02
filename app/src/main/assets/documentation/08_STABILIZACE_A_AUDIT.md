# 08. Zpráva o technickém auditu a stabilizaci aplikace

**Poslední aktualizace auditu:** Verze aplikace `17.0` (`versionCode = 17`)  
**Prostředí:** Android SDK 36 (compile/target), minSdk 24, Kotlin, Jetpack Compose (M3), Robolectric & JUnit 4

---

## 1. Souhrn provedeného auditu (Executive Summary)

V rámci průběžného technického auditu a rozvoje hry **Dopravce** byly ověřeny a stabilizovány klíčové vrstvy aplikace:
1. **Perzistence a serializace dat (`GameRepository.kt`)**: Bezpečné čtení přes `opt*()`, ochrana záchrannými zálohami (`saved_state_backup`, `saved_state_pre_restore`), forenzní archivace poškozeného JSONu (`saved_state_corrupted`) a bezpečné ukládání tendrů, AI smluv, cooldownů událostí, historie výsledků linek i uživatelských komerčních linek (`customCommercialRoutes`, `isCommercial`, `commercialNodeIds`).
2. **Systémové zálohování Androidu (`backup_rules.xml`, `data_extraction_rules.xml`, `AndroidManifest.xml`)**: Správné zacílení pravidel zálohování na `dopravce_game_prefs.xml`.
3. **Google Play Games v2 & In-App Updates (`PlayGamesManager.kt`, `AppUpdateManagerHelper.kt`, `VersionTracker.kt`)**: Integrace Play Games v2 s bezpečným zachycením chyb a plnohodnotným lokálním fungováním bez přihlášení či bez GMS; evidence verzí v `dopravce_version_prefs`.
4. **Zásady ochrany soukromí (`PrivacyPolicyDialog.kt` & `PRIVACY_POLICY.md`)**: Přesná deklarace lokálního ukládání v `SharedPreferences`, dobrovolné synchronizace Google Play Her, kontroly aktualizací přes Google Play In-App Updates, absence reklam, analytiky i nebezpečných runtime oprávnění.
5. **Bezpečnost systému událostí a miniher (`GameViewModel.kt`, `GameEvent.kt`, `EventDialog.kt`)**: Atomický zámek `isResolvingEvent` proti dvojitému kliknutí, ochrana proti přepsání nevyřešené události, deterministická podpora `randomSource` a kontrola platební neschopnosti ihned po finančním dopadu události.
6. **Automatizované testování**: Sada **157 testů** napříč **13 testovacími třídami** (`EconomySimulationTest` 46, `ExampleRobolectricTest` 44, `TenderEconomyTest` 14, `AiCompetitorBiddingTest` 12, `GameEventSystemTest` 11, `SeasonManagerTest` 6, `AchievementsAndPlayGamesTest` 5, `CrewManagementTest` 5, `CommercialRoutesTest` 4, `CommercialEconomyAndNetworkUnitTest` 3, `FullEconomyAuditSimulationTest` 3, `VersionTrackerTest` 3, `ExampleUnitTest` 1).

---

## 2. Vyřešené technické nedostatky

### 2.1. Odolnost serializace při migraci a chybějících polích
- **Řešení:** V `GameRepository.parseGameStateJson` je veškeré načítání z `JSONObject` řešeno defenzivně pomocí `opt*()` s bezpečnými výchozími hodnotami (např. `TrainCatalog.SPEC_810.id`, `RouteCatalog.ROUTE_S11.id`, `ConductorRole.PRUVODCI`). Nová pole jako `customCommercialRoutes`, `isCommercial`, `commercialNodeIds`, `eventCooldowns`, `availableTenders`, `submittedBids`, `competitorContracts` nebo `agreedCompensationPerRound` mají deterministické fallbacky. `customCommercialRoutes` se parsují před `activeContracts`, takže `RouteCatalog.getById(id, customRoutes)` vždy správně rozliší komerční trasu a u komerčních smluv zachová `0 Kč` kompenzaci.

### 2.2. Ochrana uložené pozice před přepsáním a ztrátou dat
- **Řešení:** Implementován třístupňový záchranný systém v `GameRepository`:
  1. Před každým zápisem nové pozice se dosavadní platný JSON zálohuje do `saved_state_backup`.
  2. Při nečitelném `saved_state` se tento řetězec uchová v `saved_state_corrupted` a hra automaticky obnoví pozici ze zálohy `saved_state_backup`.
  3. Pokud uživatel v Hlavním menu ručně spustí obnovu ze zálohy (`restoreBackupSafely()`), záloha se nejprve validuje parsováním a předchozí primární stav se před přepsáním ještě uloží do `saved_state_pre_restore`.

### 2.3. Odolnost proti přetečení a extrémním hodnotám
- **Řešení:** Ve výpočtech celkového jmění (`GameState.totalDebt`, `totalCompanyWealth`) i při schvalování úvěrů (`takeBankLoan`) se používá `Math.addExact`, `Math.subtractExact` a `Math.multiplyExact` se zachycením `ArithmeticException`. Reputace a spokojenost se ohraničují do intervalu `0..100` (případně `10..100` po kole), zásoby paliva/kávy na nezáporné hodnoty a cena jízdenky u komerčních linek na `0 %–180 %` referenčního jízdného.

### 2.4. Konzistence přiřazení vlaků a ochrana proti vícenásobnému vyhodnocení
- Při načtení stavu `GameRepository` ověří, zda `assignedRouteId` u vozidla odpovídá existující aktivní smlouvě; osiřelé reference bezpečně vynuluje.
- `toggleTrainAssignment()` brání přiřazení připojených vozů mimo vedoucí soupravu a důsledně ověřuje trakci i ETCS u smluvních i komerčních linek přes `GameState.resolveRoute()`.
- Při vyhodnocování události v `GameViewModel.resolveEvent()` brání příznak `isResolvingEvent` vícenásobnému započtení dopadu a `checkAndTriggerEvent()` odmítá spustit novou událost, pokud již `currentActiveEvent != null`.

---

## 3. Přehled hlavních testovaných oblastí

- **Robolectric & Perzistence (`ExampleRobolectricTest.kt` – 44 testů)**: Save/load kompletního stavu včetně tendrů a událostí, obnova z poškozeného JSONu, ochrana záloh, idempotence opakovaného uložení, migrace legacy formátů, validace krajních finančních hodnot a úvěrů.
- **Komerční linky (`CommercialEconomyAndNetworkUnitTest.kt` – 3 testy, `CommercialRoutesTest.kt` – 4 testy)**: Dijkstrův pathfinding na mapě ČR, vyhledávání stanic bez šumu (vlečky/BUS), pružnost poptávky v rozsahu `0 %–180 %` jízdného, nulové dotace a bezplatné ukončení.
- **Systém událostí a miniher (`GameEventSystemTest.kt` – 11 testů)**: Kontrola všech 18 událostí a jejich možností, adaptivní pravděpodobnost, cooldowny napříč koly, vážený výběr, minihry, atomický zámek a okamžitý bankrot.
- **Sezónní manažer (`SeasonManagerTest.kt` – 6 testů)**: Přesná detekce ročních období pro kalendářní data i kola.

---

## 4. Zbývající doporučení pro další verze

1. **Omezení velikosti JSON historie**: `roundResultsHistory` se v paměti ořezává na 200 záznamů a při ukládání do `SharedPreferences` na posledních **50 záznamů**, čímž je velikost uloženého JSONu dlouhodobě stabilizovaná i v Nekonečném režimu.
2. **Google Play Console propojení trofejí**: Po importu 28 úspěchů z `assets/play_games_achievements_import/` do Google Play Console stačí doplnit ID trofejí (`CgkI...`) do `strings.xml`.
3. **Offline sandbox testování**: Pro lokální spouštění čistých JVM unit testů bez stahování Robolectric SDK v offline prostředí spouštějte `CommercialEconomyAndNetworkUnitTest`, `TenderEconomyTest`, `GameEventSystemTest`, `SeasonManagerTest`, `FullEconomyAuditSimulationTest` a `ExampleUnitTest` parametrem `--tests`.
