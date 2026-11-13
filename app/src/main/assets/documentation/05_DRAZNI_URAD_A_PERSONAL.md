# 05. Drážní úřad a personál

Železniční doprava je přísně regulované odvětví. Hra **Dopravce** simuluje legislativní procesy i předpisové obsazení vlaků posádkou podle reálných zásad v České republice.

---

## 1. Kolo 0: Návštěva Drážního úřadu (`DrazniUradStory.kt`)

Každá nová kariéra začíná v **Kole 0** na **Drážním úřadě ČR** v Praze (Wilsonova ulice). Dopravce startuje se základním kapitálem **1 500 000 Kč**, **5 baleními výběrové kávy**, 0 vozidly a 0 linkami.

### A. Jednání s radou Ing. Jaroslavem Votrubou
V rozvětveném dialogovém stromu (`DrazniUradScript`) hráč plní zákonné kroky v pevném pořadí (pokud se pokusí žádat rovnou o licenci, je vrácen k vyřízení JOB):
1. **Žádost o JOB (`safety_cert_form`)**: Vyplnění formuláře **Jednotného osvědčení o bezpečnosti (JOB)** dle evropské směrnice (EU) 2016/798, doložení finanční způsobilosti na 1 rok a úhrada správního poplatku **5 000 Kč**.
2. **Žádost o Licenci (`license_requirements`)**: Úhrada správního poplatku **20 000 Kč** a schválení spisu:
   - *S výběrovou kávou* (`consumesCoffee = true`): Okamžité vyřízení bez čekání a bonus **+5 k reputaci**.
   - *Bez kávy* (`isWait20Seconds = true`): Zákonné úřední čekání **20 sekund** v čekárně úřadu.
3. **Vstup do Kola 1**: Po vydání **Licence k provozování drážní dopravy** je dokončeno Kolo 0 (čistý zůstatek **1 475 000 Kč**) a otevře se hlavní Dispečink (`DASHBOARD`), Depo, Linky, Personál a Finance.

---

## 2. Kvalifikační zkouška strojvedoucích z předpisu SŽ D1 (`DriverLicenseDialog.kt` & `D1QuestionBank`)

Při náboru nového strojvedoucího (`hireDriver`) musí uchazeč projít licenčním řízením:
- Ověření zákonných předpokladů (věk nad 20 let, zdravotní a psychologická způsobilost, odborné vzdělání).
- **Správní poplatek zkoušky**: **15 000 Kč**.
- **Zkouška ze 3 náhodně vybraných otázek** ze souboru `D1QuestionBank` (**celkem 12 otázek** z předpisu SŽ D1):
  - *Výstraha* (jedno žluté světlo), *Volno* (jedno zelené světlo), *Očekávejte 40 km/h* (žluté kmitavé), *Rychlost 40 km/h a volno*, *Přivolávací návěst*, *Rychlostník*, *Pískejte* (červenobílý sloupek), *Stůj*, *Posun zakázán* (modré světlo), *Konec vlaku*, *Posun dovolen* (bílé světlo) a *Označovač* (stožár se svislým červenobílým pruhem).
- Po úspěšném složení získává strojvedoucí licenci ve formátu `CZ/DU-2026/04xxx`.

---

## 3. Správa personálu (`PersonnelScreen`)

Zaměstnanci se dělí do tří rolí s těmito měsíčními mzdami (za 1 kolo):

### A. Strojvedoucí (`TrainDriver`)
- **Mzda**: **38 000 Kč / kolo**.
- **Povinnost**: Každé vedoucí hnací vozidlo nasazené na lince vyžaduje jednoho strojvedoucího (`driversNeeded = leadingUnitsCount.coerceAtLeast(1)`).

### B. Vlakvedoucí (`ConductorRole.VLAKVEDOUCI`)
- **Mzda**: **35 000 Kč / kolo**.
- **Povinnost**: Povinný pro každou soupravu/smlouvu o **2 až 5 vozidlech** i delších (`carCount >= 2`).

### C. Průvodčí (`ConductorRole.PRUVODCI`)
- **Mzda**: **28 000 Kč / kolo**.
- **Povinnost**: Povinný pro dlouhé soupravy/smlouvy o **6 a více vozidlech** (`carCount >= 6`) společně s vlakvedoucím. Na kratších soupravách (2–5 vozů) je průvodčí volitelný.

---

## 4. Vyhodnocení posádky (`CrewRules.evaluateCrew` a `executeRound`)

Před vypravením spojů v každém kole systém kontroluje dostupný personál napříč aktivními smlouvami:

| Počet vozidel (`carCount`) | Strojvedoucí | Vlakvedoucí | Průvodčí |
|---|---|---|---|
| **1 vozidlo** (např. sólo motorák 810) | Ano (1) | Ne (0) | Ne (0) |
| **2–5 vozidel** (např. 810 + Btax nebo lokomotiva + vozy) | Ano (dle hnacích vozidel) | **Ano (1)** | Volitelný |
| **6 a více vozidel** | Ano (dle hnacích vozidel) | **Ano (1)** | **Ano (1)** |

### Důsledky nedostatku personálu:
- **Chybějící strojvedoucí**: **Zákaz výjezdu (uzemnění linky)** – spoje nevyjedou (`actualRuns = 0`), objednatel udělí pokutu $\max(60\,000\text{ Kč},\; \text{totalKm} \times 45\text{ Kč})$, spokojenost klesne o 8 % a reputace o 4 body za každou nevypravenou linku.
- **Chybějící vlakvedoucí nebo průvodčí**: Vlaky vyjedou, ale dopravce obdrží pokutu **20 000 Kč**, klesá dochvilnost linky o **8 procentních bodů** a nezíská prémii za dodržení standardů.
