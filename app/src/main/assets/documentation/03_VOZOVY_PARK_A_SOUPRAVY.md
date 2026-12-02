# 03. Vozový park a skládání souprav

Správa vozového parku je základem provozu ve hře **Dopravce**. Hráč nakupuje, udržuje, modernizuje a spojuje autentická česká i evropská kolejová vozidla.

---

## 1. Kategorie vozidel (`VehicleKind`)

Vozidla se dělí do tří kategorií:
1. **Jednotky a motorové vozy (`UNIT`)**: Samostatně jezdící vozidla s vlastní trakcí i oddílem pro cestující (motorové řady 810, 814-914, 842, 854, 840, 844, 847 a elektrické řady 451, 460, 440, 640.2, 471, 660, 680).
2. **Samostatné lokomotivy (`LOCOMOTIVE`)**: Hnací vozidla bez sedadel pro cestující (motorové řady 742, 749, 750, 754, 750.7 a elektrické řady 163, 362, 192, 383, 191, 193). K přepravě cestujících vyžadují připojení osobních vozů.
3. **Osobní a přípojné vozy (`PASSENGER_CAR`)**: Nemají vlastní pohon (`TractionType.NONE` – vozy Btax, Bdmtee, Bdmteeo294, ABmz346, Bmz232). Zvyšují přepravní kapacitu soupravy.

---

## 2. Kompletní katalog vozidel (`TrainCatalog`, 30 typů)

### A. Motorové jednotky a motorové vozy (Nafta – 7 typů)

| ID / Řada | Přezdívka | Sedadla | Hmotnost | Spolehl. | Nízkopodl. | Cena nového | Nafta / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|---|
| **810** (`spec_810`) | Orchestrion / Šukafon | 55 | 24 t | 70 % | Ne | 350 000 Kč | 36 l | 25 Kč |
| **814 - 914** (`spec_814_2`) | Regionova | 84 | 47 t | 78 % | **Ano** | 850 000 Kč | 50 l | 30 Kč |
| **842** (`spec_842`) | Kvatro | 66 | 41 t | 82 % | Ne | 1 050 000 Kč | 55 l | 23 Kč |
| **854** (`spec_854`) | Hydra | 56 | 50 t | 84 % | Ne | 1 250 000 Kč | 62 l | 25 Kč |
| **840** (`spec_840`) | RegioSpider | 70 | 40 t | 88 % | **Ano** | 1 800 000 Kč | 42 l | 24 Kč |
| **844** (`spec_844`) | RegioShark | 120 | 96 t | 90 % | **Ano** | 2 200 000 Kč | 68 l | 30 Kč |
| **847** (`spec_847`) | RegioFox | 115 | 83 t | 94 % | **Ano** | 3 900 000 Kč | 72 l | 34 Kč |

### B. Elektrické jednotky (Trakční proud – 7 typů)

| ID / Řada | Přezdívka | Napájení | Sedadla | Hmotnost | Spolehl. | Nízkopodl. | Cena nového | Energie / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|---|---|
| **451** (`spec_451`) | Žabotlam | 3 kV DC | 280 | 150 t | 65 % | Ne | 850 000 Kč | 340 kWh | 38 Kč |
| **460** (`spec_460`) | Pantograf | 3 kV DC | 280 | 160 t | 72 % | Ne | 1 350 000 Kč | 390 kWh | 32 Kč |
| **440** (`spec_440`) | RegioPanter | 3 kV DC | 241 | 120 t | 91 % | **Ano** | 4 700 000 Kč | 430 kWh | 34 Kč |
| **640.2 - pid** (`spec_640p`) | RegioPanter | 3 kV DC / 25 kV AC | 225 | 170 t | 93 % | **Ano** | 2 800 000 Kč | 380 kWh | 22 Kč |
| **471** (`spec_471`) | CityElefant | 3 kV DC | 310 | 180 t | 88 % | **Ano** | 4 200 000 Kč | 380 kWh | 36 Kč |
| **660** (`spec_660`) | InterPanter | 3 kV DC / 25 kV AC | 350 | 160 t | 93 % | **Ano** | 6 200 000 Kč | 520 kWh | 39 Kč |
| **680** (`spec_680`) | Pendolino | 3 kV DC / 25 kV AC | 331 | 385 t | 91 % | Ne | 9 500 000 Kč | 620 kWh | 55 Kč |

*(Pozn.: Pro zpětnou kompatibilitu starších uložených pozic mapuje `TrainCatalog.getById` klíče `spec_814` na `SPEC_814_2` a `spec_650` na `SPEC_640P`.)*

### C. Samostatné lokomotivy (11 typů)

| ID / Řada | Přezdívka | Trakce / Napájení | Hmotnost | Spolehl. | Cena nového | Spotřeba / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|
| **742** (`spec_742`) | Kocour | Motorová (Diesel) | 64 t | 80 % | 950 000 Kč | 72 l | 23 Kč |
| **749** (`spec_749`) | Bardotka | Motorová (Diesel) | 75 t | 76 % | 900 000 Kč | 95 l | 28 Kč |
| **750** (`spec_750`) | Brejlovec | Motorová (Diesel) | 75 t | 78 % | 1 150 000 Kč | 92 l | 28 Kč |
| **754** (`spec_754`) | Brejlovec | Motorová (Diesel) | 75 t | 84 % | 1 350 000 Kč | 85 l | 22 Kč |
| **750.7** (`spec_750_7`) | Brejlovec mod. | Motorová (Diesel) | 75 t | 88 % | 2 200 000 Kč | 88 l | 27 Kč |
| **163** (`spec_163`) | Peršing | 3 kV DC (Stejnosměrná) | 84 t | 91 % | 1 800 000 Kč | 240 kWh | 24 Kč |
| **362** (`spec_362`) | ESO | 3 kV DC / 25 kV AC | 87 t | 80 % | 2 500 000 Kč | 270 kWh | 30 Kč |
| **192** (`spec_192`) | Smartron | Elektrická (15/25/3 kV) | 90 t | 93 % | 3 500 000 Kč | 270 kWh | 29 Kč |
| **Lokomotiva 383** (`spec_383`) | Vectron | 3 kV DC / 25 kV AC | 87 t | 97 % | 3 800 000 Kč | 280 kWh | 30 Kč |
| **191** (`spec_191`) | Vectron DC | Stejnosměrná | 90 t | 94 % | 3 900 000 Kč | 280 kWh | 31 Kč |
| **193** (`spec_193`) | Vectron MS | Vícesystémová | 90 t | 97 % | 4 100 000 Kč | 300 kWh | 32 Kč |

### D. Osobní a přípojné vozy (5 typů)

| ID / Název | Popis | Sedadla | Hmotnost | Nízkopodl. | Cena nového | Přídavná spotřeba / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|
| **Přípojný vůz Btax** (`spec_btax`) | Přívěs k 810 | 56 | 20 t | Ne | 240 000 Kč | 0 *(dle trakce)* | 6 Kč |
| **Osobní vůz Bdmtee** (`spec_bdmtee`) | Velkoprostorový vůz | 82 | 40 t | Ne | 390 000 Kč | 0 *(dle trakce)* | 9 Kč |
| **Bdmteeo294** (`spec_bdmteeo294`) | Patrový vůz | 126 | 56 t | **Ano** | 450 000 Kč | 0 *(dle trakce)* | 8 Kč |
| **ABmz346** (`spec_abmz346`) | Oddílový vůz 1. a 2. třídy | 60 | 53 t | Ne | 400 000 Kč | 0 *(dle trakce)* | 10 Kč |
| **Bmz232** (`spec_bmz`) | Dálkový klimatizovaný vůz | 66 | 53 t | Ne | 650 000 Kč | 0 *(dle trakce)* | 12 Kč |

---

## 3. Skládání a správa souprav (`TrainCompositionHelper`)

V modulární obrazovce **Vozové depo** (`DepotScreen` a podmoduly v `ui/screens/depot/`) hráč tvoří vlakové soupravy:
1. **Připojování vozidel (`attachedCarIds`)**: K vedoucímu hnacímu vozidlu (jednotce či lokomotivě) lze připojit jak osobní/přípojné vozy, tak další motorové či elektrické jednotky (`TrainCompositionHelper.getAvailableVehiclesToAttach`).
2. **Rozpojení a rozpuštění soupravy**: Jednotlivé vozy lze kdykoliv odpojit (`detachCarFromTrain`) nebo celou soupravu rozpustit (`disassembleComposition`).
3. **Celková kapacita a hmotnost**:
   - Kapacita soupravy je součtem sedadel vedoucího stroje a všech připojených vozidel (`getCompositionSeats`).
   - Hmotnost vozidel (`weightTons`) plus $0{,}08\text{ t}$ na každé sedadlo vstupuje přímo do výpočtu poplatku za dopravní cestu SŽ.
4. **Nízkopodlažnost**: Pokud je alespoň jedno vozidlo v soupravě nízkopodlažní (`isLowFloor = true`), je celá souprava vyhodnocena jako bezbariérová (`isLowFloorComposition`).
5. **Přejmenování i prodej**: Hráč může libovolně měnit jméno vlaku (`renameTrain`) nebo nadbytečná vozidla prodat za $\text{minResaleValue} \times (\text{stav} / 100)$ (vždy však musí zůstat alespoň 1 vozidlo).

---

## 4. Modernizace a palubní systémy

### A. Zabezpečovač ETCS Level 2
- Koridorové linky (`requiresEtcs = true`) vyžadují palubní jednotku ETCS; bez ní hrozí na tendrových linkách smluvní pokuta 45 000 Kč za kolo (na komerčních koridorech s ETCS je přítomnost ETCS u soupravy i strojvedoucího vyžadována dispečinkem).
- **Z výroby (`hasEtcsDefault = true`)**: `847 RegioFox`, `640.2 - pid RegioPanter`, `660 InterPanter`, `680 Pendolino`, `192 Smartron`, `383 Vectron` a `193 Vectron MS`.
- **Dodatečná instalace (Retrofit)**: Za fixní cenu **350 000 Kč** u řad `840`, `844`, `440`, `471`, `754`, `750.7`, `163`, `362` a `191`.
- **Nelze instalovat (`canRetrofitEtcs = false`)**: Motorové vozy `810`, `814 - 914`, `842`, `854`, elektrické jednotky `451`, `460`, lokomotivy `742`, `749`, `750` a nemotorové osobní vozy.

### B. Palubní Wi-Fi připojení
- Dostupná instalace do vozidel za **60 000 Kč** (`retrofitTrainWifi`).
- Pokud má alespoň jedna souprava na lince Wi-Fi, přináší v každém kole bonus **+4 % k tržbám z jízdného** dané linky a odemyká trofej *Digitální komfort*.

---

## 5. Bazar ojetých vozidel (`UsedMarketView`)

Pro pořízení flotily s nižšími počátečními náklady generuje `TrainCatalog.generateUsedMarketListings()` každé kolo novou nabídku:
- **Rozsah nabídky**: Vždy **6 náhodně vybraných vozidel** napříč celým katalogem `TrainCatalog.allSpecs` (každé volání či ruční aktualizace bazaru generuje novou nedeterministickou nabídku).
- **Technický stav a cena**: Stav mezi **40 % a 90 %**, pořizovací cena v rozmezí **35 % až 85 %** ceny nového stroje (vždy nižší než cena nového), nájezd od 180 000 km podle stavu.
- **Předinstalovaná výbava**: Ojeté stroje kompatibilní s ETCS mají **30% šanci**, že už mají ETCS nainstalované; každá bazarová nabídka má **35% šanci** na předinstalovanou Wi-Fi.
- **Ochrana proti arbitráži**: Dynamický vzorec opravy (`calculateRepairCost`) odvozený z `purchaseCost / 250` za procento opotřebení zaručuje, že nákup vraku, okamžitá oprava a následný prodej nejsou ziskovou arbitráží.
