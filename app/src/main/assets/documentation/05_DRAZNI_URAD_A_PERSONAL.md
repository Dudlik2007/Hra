# 05. Drážní úřad a personál

Železniční doprava je přísně regulované odvětví. Hra **Dopravce** simuluje legislativní procesy, trakční a ETCS oprávnění strojvedoucích i předpisové obsazení vlaků posádkou podle reálných zásad v České republice.

---

## 1. Kolo 0: Návštěva Drážního úřadu (`DrazniUradStory.kt`)

Každá nová kariéra začíná v **Kole 0** na **Drážním úřadě ČR** v Praze (Wilsonova ulice). Dopravce startuje se základním kapitálem **1 500 000 Kč**, **5 baleními výběrové kávy**, 0 vozidly a 0 linkami.

### A. Jednání s radou Ing. Jaroslavem Votrubou
V rozvětveném dialogovém stromu (`DrazniUradScript`) hráč plní zákonné kroky v pevném pořadí (pokud se pokusí žádat rovnou o licenci, je vrácen k vyřízení JOB):
1. **Žádost o JOB (`safety_cert_form`)**: Vyplnění formuláře **Jednotného osvědčení o bezpečnosti (JOB)** dle evropské směrnice (EU) 2016/798, doložení finanční způsobilosti na 1 rok a úhrada správního poplatku **5 000 Kč**.
2. **Žádost o Licenci (`license_requirements`)**: Úhrada správního poplatku **20 000 Kč** a schválení spisu:
   - *S výběrovou kávou* (`consumesCoffee = true`): Okamžité vyřízení bez čekání a bonus **+5 k reputaci**.
   - *Bez kávy* (`isWait20Seconds = true`): Zákonné úřední čekání **20 sekund** v čekárně úřadu.
3. **Vstup do Kola 1**: Po vydání **Licence k provozování drážní dopravy** je dokončeno Kolo 0 (čistý zůstatek **1 475 000 Kč**) a otevře se hlavní Dispečink (`DASHBOARD`), Depo, Linky (včetně komerčních linek), Personál a Finance.

---

## 2. Kvalifikační zkouška strojvedoucích z předpisu SŽ D1 (`DriverLicenseDialog.kt` & `D1QuestionBank`)

Při náboru nového strojvedoucího (`hireDriver`) prochází uchazeč licenčním řízením:
- Ověření zákonných předpokladů (věk nad 20 let, zdravotní a psychologická způsobilost, odborné vzdělání).
- **Trakční oprávnění a ETCS (`DriverLicenseApplication`)**: Uchazeči lze při náboru nastavit rozsah trakční způsobilosti (`qualifiedTractions`: motorová trakce `DIESEL` / elektrická trakce `ELECTRIC`) a kvalifikaci pro zabezpečovač **ETCS** (`hasEtcsQualification`), případně jej později rozšířit na obrazovce Personál (`PersonnelScreen`).
- **Správní poplatek zkoušky**: **15 000 Kč** za uchazeče.
- **Zkouška ze 3 náhodně vybraných otázek** ze souboru `D1QuestionBank` (**celkem 12 otázek** z předpisu SŽ D1):
  - *Výstraha* (jedno žluté světlo), *Volno* (jedno zelené světlo), *Očekávejte 40 km/h* (žluté kmitavé), *Rychlost 40 km/h a volno*, *Přivolávací návěst*, *Rychlostník*, *Pískejte* (červenobílý sloupek), *Stůj*, *Posun zakázán* (modré světlo), *Konec vlaku*, *Posun dovolen* (bílé světlo) a *Označovač* (stožár se svislým červenobílým pruhem).
- Po úspěšném složení získává strojvedoucí licenci ve formátu `CZ/DU-2026/04xxx`.

---

## 3. Správa personálu a plánování posádek (`PersonnelScreen`, `CrewManagement.kt`)

Zaměstnanci se dělí do tří rolí s těmito měsíčními mzdami (za 1 kolo):

### A. Strojvedoucí (`TrainDriver`)
- **Mzda**: **38 000 Kč / kolo**.
- **Povinnost**: Každé vedoucí hnací vozidlo nasazené na lince vyžaduje jednoho strojvedoucího (`driversNeeded = leadingUnitsCount.coerceAtLeast(1)`) s příslušným trakčním oprávněním (a na ETCS tratích s kvalifikací ETCS).

### B. Vlakvedoucí (`ConductorRole.VLAKVEDOUCI`)
- **Mzda**: **35 000 Kč / kolo**.
- **Povinnost**: Povinný pro každou soupravu o **2 až 5 vozidlech** i delších (`carCount >= 2`).

### C. Průvodčí (`ConductorRole.PRUVODCI`)
- **Mzda**: **28 000 Kč / kolo**.
- **Povinnost**: Povinný pro dlouhé soupravy o **6 a více vozidlech** (`carCount >= 6`) společně s vlakvedoucím. Na kratších soupravách (2–5 vozů) je průvodčí volitelný.

### D. Automatické a ruční přiřazení (`CrewDispatchEngine` & `CrewCoverageComponents`)
- Systém `CrewDispatchEngine.autoAssignCrews` automaticky hlídá pokrytí jednotlivých smluvních i komerčních linek dostupnými strojvedoucími a vlakovým doprovodem bez kolizí mezi linkami.
- Komponenty v `CrewCoverageComponents.kt` a `ConductorHireDialog.kt` umožňují přehledné přiřazování zaměstnanců a rychlé doplnění chybějících pozic.

---

## 4. Vyhodnocení posádky (`CrewRules.evaluateCrew` a `executeRound`)

Před vypravením spojů v každém kole systém kontroluje dostupný personál napříč aktivními linkami:

| Počet vozidel (`carCount`) | Strojvedoucí | Vlakvedoucí | Průvodčí |
|---|---|---|---|
| **1 vozidlo** (např. sólo motorák 810) | Ano (1) | Ne (0) | Ne (0) |
| **2–5 vozidel** (např. 810 + Btax nebo lokomotiva + vozy) | Ano (dle vedoucích vozidel) | **Ano (1)** | Volitelný |
| **6 a více vozidel** | Ano (dle vedoucích vozidel) | **Ano (1)** | **Ano (1)** |

### Důsledky nedostatku personálu:
- **Chybějící strojvedoucí**: **Zákaz výjezdu (uzemnění linky)** – spoje nevyjedou (`actualRuns = 0`). U smluvních linek udělí objednatel pokutu $\max(60\,000\text{ Kč},\; \text{totalKm} \times 45\text{ Kč})$, spokojenost klesne o 8 % a reputace o 4 body; u komerčních linek bez pokuty objednatele klesá spokojenost o 4 % a reputace o 2 body.
- **Chybějící vlakvedoucí nebo průvodčí**: Vlaky vyjedou, ale u smluvních linek dopravce obdrží pokutu **20 000 Kč**, klesá dochvilnost linky o **8 procentních bodů** a nezíská prémii za dodržení standardů.
