# 03. Vozový park a skládání souprav

Správa vozového parku je srdcem hry **Dopravce**. Hráč má k dispozici pestrou paletu reálných českých a evropských kolejových vozidel.

---

## 1. Kategorie vozidel

Vozidla se dělí do tří základních kategorií (`VehicleKind`):
1. **Ucelené jednotky a motorové vozy (`UNIT`)**: Samostatně jezdící vozidla s vlastní trakcí i oddílem pro cestující (např. řady 810, 814, 844, 650, 471).
2. **Samostatné lokomotivy (`LOCOMOTIVE`)**: Hnací vozidla bez sedadel pro cestující (řady 749, 754, 163, 383). K nasazení na osobní linku vyžadují připojení alespoň jednoho osobního vozu.
3. **Osobní a přípojné vozy (`PASSENGER_CAR`)**: Nemají vlastní motor (Btax, Bdmtee, Bmz). Mohou být zapojeny za motorový vůz nebo lokomotivu a zvyšují přepravní kapacitu.

---

## 2. Katalog vozidel (`TrainCatalog`)

### A. Motorové jednotky a motorové vozy (Nezávislá trakce / Nafta)

| Typ / Řada | Přezdívka | Sedadla | Spolehlivost | Nízkopodl. | Cena nového | Palivo / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|
| **Řada 810** | Orchestrion / Šukafon | 48 | 70 % | Ne | 350 000 Kč | 36 l | 14 Kč |
| **Řada 814/914** | Regionova | 84 | 78 % | **Ano** | 850 000 Kč | 48 l | 20 Kč |
| **Řada 844** | RegioShark | 120 | 90 % | **Ano** | 2 200 000 Kč | 68 l | 26 Kč |

### B. Elektrické jednotky (Závislá trakce / Proud)

| Typ / Řada | Přezdívka | Sedadla | Spolehlivost | Nízkopodl. | Cena nového | Energie / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|
| **Řada 650** | RegioPanter | 140 | 93 % | **Ano** | 2 800 000 Kč | 210 kWh | 22 Kč |
| **Řada 471** | CityElefant | 310 | 88 % | **Ano** | 4 200 000 Kč | 380 kWh | 36 Kč |

### C. Samostatné lokomotivy

| Typ / Řada | Přezdívka | Trakce | Sedadla | Spolehlivost | Cena nového | Palivo / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|
| **Lokomotiva 749** | Bardotka | Motorová | 0 | 76 % | 900 000 Kč | 95 l | 24 Kč |
| **Lokomotiva 754** | Brejlovec | Motorová | 0 | 84 % | 1 350 000 Kč | 105 l | 28 Kč |
| **Lokomotiva 163** | Peršing | Elektrická | 0 | 91 % | 1 800 000 Kč | 240 kWh | 24 Kč |
| **Lokomotiva 383** | Vectron | Elektrická (vícesystém) | 0 | 97 % | 3 800 000 Kč | 280 kWh | 30 Kč |

### D. Osobní a přípojné vozy

| Typ / Řada | Určení | Sedadla | Kompatibilita | Cena nového | Přídavná spotřeba / 100 km | Údržba / km |
|---|---|---|---|---|---|---|
| **Btax** | Přívěs k 810 | 56 | Motorový vůz 810 | 240 000 Kč | +8 l nafty | 6 Kč |
| **Bdmtee** | Velkoprostorový vůz | 82 | Lokomotivy 749, 754, 163, 383 | 390 000 Kč | +14 l / +18 kWh | 9 Kč |
| **Bmz** | Dálkový klimatizovaný vůz | 66 | Lokomotivy 163, 383, 754 | 650 000 Kč | +18 l / +22 kWh | 12 Kč |

---

## 3. Skládání a správa souprav

V obrazovce **Vozové depo** může hráč intuitivně tvořit a upravovat vlakové soupravy:
1. **Připojení vozů (`attachedCarIds`)**: K vedoucímu vozidlu (motorový vůz nebo lokomotiva) lze připojit až 6 osobních vozů.
2. **Kalkulace celkové kapacity**:
   $$\text{Kapacita soupravy} = \text{Sedadla hnacího vozu} + \sum \text{Sedadla připojených vozů}$$
3. **Nízkopodlažnost soupravy**: Pokud má alespoň jedno vozidlo v soupravě nízkopodlažní nástup, je celá souprava pro účely krajských smluv hodnocena jako bezbariérově přístupná.
4. **Přejmenování vlaků**: Každé vozidlo má unikátní výrobní jméno, které může hráč kdykoliv zdarma přejmenovat podle svých preferencí (např. *„Šumavský expres“*, *„Rychlík Bezděz“*, *„Křivoklátka“*).

---

## 4. Modernizace a palubní systémy

### A. Jednotný evropský vlakový zabezpečovač (ETCS)
- Od 1. 1. 2025 je v ČR zaveden výhradní provoz pod **ETCS** na vybraných páteřních koridorech Správy železnic.
- Vlaky bez palubní jednotky ETCS nemohou být nasazeny na koridorové rychlíky a expresy vyžadující ETCS.
- Nová moderní vozidla (RegioShark, RegioPanter, Vectron) mají ETCS instalováno již z výroby (`hasEtcsDefault = true`).
- Starší vozidla (814, 471, 749, 754, 163) lze v depu **dodatečně vybavit (retrofit)** za poplatek 450 000 – 650 000 Kč.
- Legendární motorák 810 a přípojné vozy palubním ETCS dovybavit nelze.

### B. Palubní Wi-Fi připojení
- Zvýší spokojenost cestujících a přináší bonus k tržbám z jízdného (+8 %).
- Instalace je dostupná pro všechna ucelená vozidla za cenu 120 000 Kč.

---

## 5. Bazar ojetých vozidel (Used Market)

Pro začínajícího dopravce s omezeným kapitálem je nákup v železničním bazaru ideální volbou:
- **Každé kolo nová nabídka**: Bazar automaticky generuje 2–4 ojetá vozidla nabízená jinými dopravci či z rozprodeje majetku ČD Cargo / ZSSK.
- **Pořizovací sleva**: Vozidla jsou nabízena se slevou 35 až 60 % z ceny nového stroje.
- **Technický stav**: Pohybuje se v rozmezí 50–75 % s nájezdem 200 000 až 800 000 km.
- **Příběhové poznámky prodejců**: Každý inzerát obsahuje autentický popis původu (např. *„Po dílnách v České Třebové, nově přečalouněná sedadla“*, *„Stroj odstavený v depu po zrušení lokálky, motor poctivě točí“*).
