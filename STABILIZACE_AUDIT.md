# Dopravce – audit a stabilizace aplikace

## 1. Provedené změny a opravy zjištěných chyb

### A. Robustní serializace herního stavu a odolnost proti poškození (`GameRepository.kt`)
- Ukládá a obnovuje nově přidané parametry:
  - odemčené achievementy (`unlockedAchievementIds`),
  - historii nákupů vozidel (`hasBought810`, `hasBoughtElectricTrain`),
  - aktuální ceny paliv a poplatku SŽ (`fuelPrices`),
  - aktivní náhodnou událost a text posledního vyhodnocení události (`currentActiveEvent`, `lastEventOutcome`).
- **Eliminace pádů při načítání neúplného/starého JSON:** Všechny metody `getInt()`, `getLong()`, `getString()` nahrazeny bezpečnými variantami `optInt()`, `optLong()`, `optString()` s defaultními hodnotami. Pokud ve starším uloženém stavu chybí libovolné pole (např. v `lastRoundSummary`, v úvěrech či v personálu), aplikace již nevyhodí `JSONException` a hráči se nesmaže uložená kariéra.
- Neznámé hodnoty enumů (např. nové role průvodčích či služeb z budoucích verzí) se bezpečně nahrazují výchozí hodnotou nebo bezpečně přeskakují.

### B. Oprava rozporu v zásadách ochrany soukromí (`PrivacyPolicyDialog.kt`)
- Odstraněna nepřesná zmínka o Room/SQLite: text byl opraven na bezpečné interní úložiště zařízení (`SharedPreferences`).
- Odstraněno pevné číslo verze v záhlaví dialogu ("v6.0"), aby nedocházelo k rozporu s verzí v Google Play.

### C. Konfigurace zálohování a přenosu dat (`data_extraction_rules.xml`, `backup_rules.xml`)
- Nastaveno automatické zálohování pro doménu `sharedpref` (ukládání stavu hry):
  - Umožňuje bezpečný cloudový backup herního postupu v rámci účtu Google.
  - Zajišťuje bezproblémový přenos uloženého postupu při přechodu na nový telefon (device transfer).

### D. Google Play Games a lokální trofeje (`PlayGamesManager.kt`, `AchievementsScreen.kt`)
- Google Play Games SDK je bezpečně provozováno v lokálním režimu, což zamezuje chybám IPC Binder transakcí na zařízeních bez Google Play služeb.
- UI obrazovky úspěchů (`AchievementsScreen`) korektně a srozumitelně zobrazuje stav **"Lokální trofeje"**, takže uživatel není klamán nefunkčním cloudovým přihlašováním.

### E. Komplexní testy v Robolectric (`ExampleRobolectricTest.kt`)
- Přidán test `repository returns null safely on completely invalid or corrupted JSON` ověřující, že syntakticky poškozený JSON nezpůsobí pád aplikace.
- Přidán test `repository safely loads legacy partial save with missing fields and unknown enums` ověřující zpětnou kompatibilitu a bezpečné výchozí hodnoty.
- Všechny testy v projektu úspěšně procházejí (100% pass rate).

---

## 2. Stav sestavení a ověření
- **Robolectric unit testy**: `gradle :app:testDebugUnitTest` – proběhlo úspěšně (BUILD SUCCESSFUL).
- **Kompilace aplikace**: `compile_applet` – proběhla úspěšně bez chyb a varování.
