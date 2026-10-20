# Plán implementace: Rozšíření D1 testů, Formuláře na Drážním úřadě, Úřední čekání, Samostatné lokomotivy a vozy a Revize ekonomiky

Tento plán přináší zásadní rozšíření hratelnosti, autenticity a vizuální kvality hry **Dopravce v osobní dopravě**.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> Přehled zapracovaných požadavků a rozhodnutí:

1. **Sada otázek z předpisu D1 pro licenci strojvedoucího:**
   - Místo jediné otázky bude k dispozici banka 10+ reálných otázek z předpisu SŽ D1 (významy návěstí hlavních návěstidel, seřaďovací návěstidla, rychlostníky, píšťalka, přivolávací návěst). Každý uchazeč o licenci projde testem s náhodným výběrem otázek.
2. **Interaktivní vyplňování dokumentů na Drážním úřadě v Kole 0:**
   - Pro získání **Jednotného osvědčení o bezpečnosti (JOB)** a **Licence k provozování drážní dopravy** hráč aktivně vyplní úřední formulář (název firmy, sídlo, IČO, registrace počátečních vozidel 810, rozsah provozu a podpis).
3. **Mechanika kávy a byrokratického čekání (20 sekund):**
   - Pokud hráč nabídne panu radovi Votrubovi výběrovou kávu: **okamžité schválení bez čekání**.
   - Pokud kávu nenabídne: **hráč musí vyčkat 20sekundový reálný odpočet**, během kterého se střídají humorné úřední zprávy („Pan rada odešel pro razítko do archivu...“, „Hledání šanonu v zaprášené kartotéce...“, „Čekání na ohřátí vody v rychlovarné konvici...“).
4. **Samostatné lokomotivy a vozy + skládání souprav až pro 3 soupravy na linku:**
   - Katalog depa rozdělí vozidla na **Motorové vozy a jednotky** (810, 814 Regionova, 844 RegioShark, 650 Panter, 471 Elefant), **Lokomotivy** (749 Bardotka, 754 Brejlovec, 163 Peršing, 383 Vectron) a **Samostatné vozy** (přípojný vůz Btax pro 810, velkoprostorový Bdmtee, dálkový Bmz).
   - Hráč může v depu volně spojovat lokomotivy s vozy nebo motoráky s přívěsy do ucelených souprav.
   - Na každou provozovanou linku lze nasadit až **3 soupravy současně** k pokrytí vysoké poptávky.
5. **Vyvážená přístupná ekonomika s postupným růstem:**
   - Vyvážení dotací za vlkm, cen jízdenek, spotřeby nafty/elektřiny a mezd tak, aby provoz přinášel stabilní a zřetelný zisk (cca 80 000 až 250 000 Kč za kolo) a hráč mohl po několika kolech reálně investovat do nových vozů a lokomotiv.
6. **Optimalizace rozvržení displeje (Text wrapping & UI layout):**
   - Odstranění veškerých textových ořezů, zmenšení a flexibilní zalomení dlouhých názvů stanic a cen, aby na displeji telefonu vše působilo čistě a přehledně.

---

## 1. Architektura a herní smyčka

```
┌────────────────────────────────────────────────────────────────────────┐
│                        KOLO 0: DRÁŽNÍ ÚŘAD                             │
│  1. Vyplnění formuláře JOB (Sídlo, IČO, vozový park 2x 810)           │
│  2. Žádost o Licenci:                                                  │
│     ├─ S kávou: Okamžité vyřízení a razítko DÚ                         │
│     └─ Bez kávy: 20sekundový byrokratický odpočet s hláškami           │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│                        DEPO & SESTAVOVÁNÍ SOUPRAV                      │
│  - Nákup samostatných lokomotiv (749, 754, 163, 383)                   │
│  - Nákup samostatných vozů (Btax pro 810, Bdmtee, Bmz)                 │
│  - Tvorba vlastních souprav (např. 810 + Btax nebo 754 + 3x Bdmtee)    │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│                        PERSONÁL & TESTY D1                             │
│  - Nábor strojvedoucího: Formulář licence + 3 náhodné otázky z D1      │
│  - Vlakové čety: Vlakvedoucí (od 2 vozů) + Průvodčí (od 6 vozů)        │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│                        LINKY (až 3 soupravy na linku)                  │
│  - Přiřazení až 3 libovolných souprav k jedné lince                    │
│  - Sčítání kapacity a uspokojení poptávky                              │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Návrh klíčových komponent

### A. Banka otázek z předpisu SŽ D1 (Návěsti a dopravní předpisy)
1. **Návěst Výstraha (jedno žluté světlo):** Očekávejte návěst Stůj na příštím návěstidle.
2. **Návěst Volno (jedno zelené světlo):** Jízda nejvyšší dovolenou traťovou rychlostí.
3. **Návěst Očekávejte 40 km/h (žluté kmitavé světlo):** Na příštím návěstidle bude dovolena rychlost 40 km/h.
4. **Návěst Rychlost 40 km/h a volno (žluté světlo dole, zelené nahoře):** Přes výhybky v obvodu stanice 40 km/h, poté traťovou rychlostí.
5. **Návěst Posun zakázán (modré světlo):** Zákaz pohybu posunujícího dílu.
6. **Návěst Přivolávací návěst (bílé kmitavé světlo):** Jízda kolem návěstidla s návěstí Stůj opatrnou jízdou max. 40 km/h podle rozhledu.
7. **Návěst Rychlostník:** Označuje traťovou rychlost pro daný úsek tratě v km/h.
8. **Návěst Pískejte (tabulka s písmenem P):** Povinnost strojvedoucího dát opakovanou zvukovou návěst před přejezdem.
9. **Návěst Stůj (červené světlo):** Povinnost zastavit čelo vlaku před návěstidlem.
10. **Návěst Konec vlaku:** Dvě červená světla nebo dvě červené obdélníkové tabulky na posledním voze.

### B. Formuláře Drážního úřadu (Kolo 0)
- Dialogové formuláře se záhlavím s orlicí / znakem ČR:
  - **Formulář JOB:** Vstupní pole: Název společnosti, IČO (generátor nebo vlastní), Odpovědný zástupce, Typ přepravy, Vozový park (2× motorový vůz 810).
  - **Formulář Licence:** Kontrola splnění podmínek a volba kávy s animovaným odpočtem 20 s při zamítnutí kávy.

### C. Samostatný nákup a sestavování souprav
- **Katalog vozidel:**
  - *Motorové vozy:* 810 (48 míst), 814 Regionova (84 míst), 844 RegioShark (120 míst), 650 RegioPanter (140 míst), 471 CityElefant (310 míst).
  - *Lokomotivy:* 749 Bardotka (motorová, 1 200 000 Kč), 754 Brejlovec (motorová, 1 600 000 Kč), 163 Peršing (elektrická, 2 200 000 Kč), 383 Vectron (elektrická, 4 500 000 Kč).
  - *Osobní vozy:* Btax přípojný vůz (56 míst, 280 000 Kč), Bdmtee velkoprostorový vůz (82 míst, 420 000 Kč), Bmz dálkový klimatizovaný vůz (66 míst, 750 000 Kč).
- **Sestavování souprav v Depu:**
  - Tlačítko „Sestavit novou soupravu“: výběr hnacího vozidla (lokomotiva nebo motorový vůz) a libovolné připojení osobních vozů.
  - Výpočet celkové kapacity, hmotnosti a spolehlivosti soupravy.

---

## 3. Plán realizace v krocích

1. **Aktualizace datových modelů:**
   - Rozšíření `TrainModel.kt` o samostatné lokomotivy a vozy, a model `TrainComposition` (Souprava).
   - Vytvoření banky otázek `D1QuestionBank`.
2. **Formulář licence strojvedoucího s náhodnými otázkami D1:**
   - Výběr 3 náhodných otázek s ověřením správnosti.
3. **Formuláře na Drážním úřadě v Kole 0 s odpočtem 20 sekund:**
   - Interaktivní formulář JOB a licence.
   - Implementace 20s coroutine odpočtu s hláškami při volbě bez kávy.
4. **Sestavování souprav v Depu a nasazení až 3 souprav na linku:**
   - Tvorba UI pro skládání souprav a přiřazení více souprav k trati.
5. **Vyvážení ekonomiky a úprava layoutu:**
   - Zpřehlednění textů, zamezení ořezání na malých displejích.
6. **Ověření a kompilace:**
   - Kontrola přes `compile_applet` a testy.
