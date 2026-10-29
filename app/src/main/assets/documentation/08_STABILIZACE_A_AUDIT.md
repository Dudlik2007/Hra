# Dopravce – Zpráva o technickém auditu a stabilizaci aplikace

**Datum provedení:** 28. října 2026  
**Verze aplikace:** v6.0 (Build stabilizovaný pro produkci Google Play)  
**Prostředí:** Android SDK 36 (target/compile), Kotlin, Jetpack Compose (M3), Robolectric  

---

## 1. Souhrn provedeného auditu (Executive Summary)

V rámci zevrubného technického auditu zdrojového kódu hry **Dopravce** byly detailně prověřeny všechny vrstvy aplikace:
1. **Perzistence a serializace dat (`GameRepository.kt`)**: Eliminace zranitelností způsobených striktním voláním `get*()` na `JSONObject`, doplnění záložního mechanismu (`saved_state_backup`) a archivace poškozených dat (`saved_state_corrupted`).
2. **Systémové zálohování Androidu (`backup_rules.xml`, `data_extraction_rules.xml`, `AndroidManifest.xml`)**: Prověření konfigurace SharedPreferences a zabezpečení korektního zálohování a přenosu souboru `dopravce_game_prefs.xml`.
3. **Google Play Games & offline režim (`PlayGamesManager.kt`)**: Ověření stability při absenci Google Play Services, bezpečné offline sledování trofejí a eliminace rizika IPC Binder leaků.
4. **Zásady ochrany soukromí (`PrivacyPolicyDialog.kt`)**: Aktualizace popisu úložiště (přesné uvedení `SharedPreferences` namísto dřívějších zmínek o Room/SQLite) a Google Play certifikace.
5. **Automatizované testování (`ExampleRobolectricTest.kt`)**: Zvýšení testovacího pokrytí na 22 Robolectric testů pokrývajících všech 12 kritických scénářů (staré formáty JSON, poškozená data, extrémní finanční hodnoty, obnova z backupu, stabilita enumů).

---

## 2. Nalezené nedostatky a jejich řešení

### 2.1. Zranitelnost serializace při chybějících polích a neznámých hodnotách
- **Původní stav:** `GameRepository.kt` používal na několika místech striktní metody jako `carsArr.getString(j)` nebo `o.getString("id")` v `getHallOfFameRecords()`. Pokud starší verze uložené pozice nebo poškozený soubor obsahoval chybějící či `null` hodnoty, docházelo k vyhození `JSONException` a pád/ztrátu celé Síně slávy nebo herního stavu.
- **Oprava:** Všechna volání byla převedena na `opt*()` s explicitními bezpečnými výchozími hodnotami (např. `TrainCatalog.SPEC_810.id`, `RouteCatalog.ROUTE_STARTER.id`, `ConductorRole.PRUVODCI`).

### 2.2. Ochrana uložené pozice před přepsáním a ztrátou dat
- **Původní stav:** Pokud došlo k poškození primárního uloženého řetězce (např. při neúplném zápisu nebo výpadku aplikace), byl stav vyhodnocen jako `null` a hráč přišel o veškerý postup.
- **Oprava:** Implementován dvoustupňový záchranný systém:
  1. Před každým novým úspěšným zápisem se předchozí platný stav archivuje do klíče `saved_state_backup`.
  2. Pokud se primární stav `saved_state` nepodaří deserializovat, `GameRepository.loadGameState()` automaticky sáhne do `saved_state_backup` a hráči obnoví kariéru z předchozího kola.
  3. Původní nečitelný JSON je navíc uložen do `saved_state_corrupted` pro možnost forenzní záchrany a nepřepisuje se.

### 2.3. Odolnost proti extrémním hodnotám
- **Původní stav:** Extrémní záporné nebo obří hodnoty reputace, spokojenosti či paliva mohly rozbít výpočty v UI.
- **Oprava:** V `saveGameState` i deserializaci jsou klíčové metriky bezpečně ohraničeny: `reputation.coerceIn(0, 100)`, `passengerSatisfaction.coerceIn(0, 100)`, `coffeeBags.coerceAtLeast(0)`, `dieselLiters.coerceAtLeast(0.0)`. Zároveň je zachována legitimní záporná hodnota hotovosti (dluh/krach).

### 2.4. Zálohování dat v Androidu
- **Původní stav:** Konfigurace v XML pravidlech byla generická.
- **Oprava:** Ověřeno a potvrzeno přesné zacílení domény `sharedpref` na `dopravce_game_prefs.xml` jak v `backup_rules.xml` (Full Backup), tak v `data_extraction_rules.xml` (Cloud Backup a Device-to-Device transfer).

---

## 3. Přehled pokrytých testovacích scénářů (Robolectric)

Všechny níže uvedené scénáře jsou automatizovaně testovány v `ExampleRobolectricTest.kt`:

1. **Uložení a obnovení kompletního herního stavu:** Testováno včetně vozového parku, vlakových čet, aktivních smluv a parametrů trhu.
2. **Načtení staré uložené pozice s chybějícími poli:** Úspěšné doplnění výchozích hodnot.
3. **Načtení neznámých enum hodnot:** Bezpečný fallback na existující konstanty (`ConductorRole.PRUVODCI`, bezpečné vynechání neznámých služeb).
4. **Neplatný JSON:** Zvládnutí syntaktických chyb bez pádu aplikace (`assertNull(loadedState)`).
5. **Prázdný JSON a neúplné objekty:** Prázdný objekt `{}` i pole s prázdnými objekty `[{}]` bez pádu.
6. **Neočekávané datové typy:** Řetězce v číselných polích, čísla v booleanech.
7. **Extrémní hodnoty financí a úvěrů:** Odolnost vůči obřím číslům (Long.MAX_VALUE) a bezpečný clamp reputace/spokojenosti.
8. **Zachování achievementů a nákupní historie:** Trofeje a přepínače (`hasBought810`, `hasBoughtElectricTrain`) zůstávají netknuté.
9. **Zachování aktivní náhodné události:** Zachování všech voleb a dopadů.
10. **Opakované uložení a načtení (idempotence):** Tři po sobě jdoucí cykly save/load nezpůsobí drift ani mutaci dat.
11. **Ochrana platné pozice a záložní obnova:** Obnova z `saved_state_backup` při poškození primárního souboru.
12. **Kompatibilita se starším formátem (v1 legacy save):** Převedení historického JSONu na validní `GameState`.

---

## 4. Výsledky testů a kompilace

- **Gradle Unit & Robolectric Tests:**
  `gradle :app:testDebugUnitTest` -> **BUILD SUCCESSFUL** (22 testů prošlo bez jediné chyby).
- **Kompilace APK:**
  `compile_applet` -> **Build succeeded - the applet is compiled**.

---

## 5. Zbývající rizika a doporučení

1. **Skutečný cloudový backup Google Drive:** Systémová pravidla jsou nakonfigurována správně (`data_extraction_rules.xml`), ale reálný cloud backup závisí na zapnutém zálohování v nastavení zařízení uživatele a dostupnosti sítě.
2. **Velikost SharedPreferences:** Při odehrání stovek kol v režimu Endless roste počet záznamů v historii. Je doporučeno periodicky limitovat počet archivovaných `RoundSummary` a položek historie na posledních 50–100 kol, aby nedocházelo k nadměrnému růstu JSON stringu.
3. **Plné napojení Google Play Games:** Jakmile bude k dispozici produkční Google Play Console s nakonfigurovanými ID achievementů, stačí v `PlayGamesManager.kt` povolit `_isSdkAvailable = true` a doplnit reálná achievement IDs. Offline režim a lokální trofeje fungují bezchybně již nyní.
