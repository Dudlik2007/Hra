# Dopravce – fáze 1: stabilizace

## Provedené změny v této pracovní kopii

### Oprava serializace herního stavu
`app/src/main/java/com/example/dopravce/data/GameRepository.kt` nyní ukládá a obnovuje i tyto údaje, které dříve v JSON save chyběly:
- odemčené achievementy (`unlockedAchievementIds`),
- historii nákupu řady 810 a elektrického vozidla (`hasBought810`, `hasBoughtElectricTrain`),
- ceny nafty, elektřiny a poplatek za dopravní cestu (`fuelPrices`),
- právě aktivní náhodnou událost včetně voleb,
- text posledního výsledku události.

Starší uložené pozice zůstávají čitelné: chybějící pole se obnoví výchozími hodnotami. Tím se minimalizuje riziko, že aktualizace smaže starý save.

### Regresní test
V `app/src/test/java/com/example/ExampleRobolectricTest.kt` byl rozšířen test ukládání a načítání o nově serializované hodnoty.

## Další zjištění k opravě před vydáním

1. **Google Play Games je vypnuté** – `PlayGamesManager.initialize()` vždy nastavuje SDK jako nedostupné a přihlášení je no-op. Buď dokončit integraci, nebo jasně prezentovat pouze lokální achievementy.
2. **Rozpor v zásadách ochrany soukromí** – UI zásad tvrdí, že se stav ukládá do Room/SQLite, ale `GameRepository` aktuálně používá `SharedPreferences` a JSON.
3. **Chybí Gradle Wrapper** – v kořeni projektu není `gradlew` ani `gradlew.bat`; v tomto prostředí navíc není nainstalován systémový Gradle. Sestavení a testy proto nebylo možné spustit a změny nelze označit za ověřené kompilací.
4. **Zálohování je potřeba vědomě nastavit** – Android manifest odkazuje na backup rules, které jsou zatím pouze vzorové. Rozhodnout, zda se save má zálohovat do cloudu / přenášet na nové zařízení, a pravidla podle toho upravit.
5. **Testy by měly pokrývat poškozený save** – doplnit scénáře pro nevalidní JSON, neznámé enum hodnoty a chybějící pole, aby načítání bezpečně zvládlo i starší či částečně poškozené uložené pozice.

## Ověření
- Provedena statická kontrola dotčených Kotlin souborů.
- Testy ani Android build nebylo možné spustit, protože projekt neobsahuje Gradle Wrapper a prostředí nemá příkaz `gradle`.
- Před nasazením je nutné změny otevřít v Android Studiu a spustit `testDebugUnitTest` a `assembleDebug`.
