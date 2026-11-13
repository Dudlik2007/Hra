# 03. Vozový park a skládání souprav

Správa vozového parku je základem provozu ve hře **Dopravce**. Hráč nakupuje, udržuje, modernizuje a spojuje autentická česká i evropská kolejová vozidla.

---

## 1. Kategorie vozidel (`VehicleKind`)

Vozidla se dělí do tří kategorií:
1. **Jednotky a motorové vozy (`UNIT`)**: Samostatně jezdící vozidla s vlastní trakcí i oddílem pro cestující (řady 810, 814-914, 844, 640.2, 471).
2. **Samostatné lokomotivy (`LOCOMOTIVE`)**: Hnací vozidla bez sedadel pro cestující (řady 749, 754, 163, 362, 383). K přepravě cestujících vyžadují připojení osobních vozů.
3. **Osobní a přípojné vozy (`PASSENGER_CAR`)**: Nemají vlastní pohon (`TractionType.NONE` – vozy Btax, Bdmtee, Bdmteeo294, Bmz232, ABmz346). Zvyšují přepravní kapacitu soupravy.

---

## 2. Kompletní katalog vozidel (`TrainCatalog`, 15 typů)

### A. Motorové jednotky a motorové vozy (Nafta)

| ID / Řada | Přezdívka | Sedadla | Hmotnost | Spolehl. | Nízkopodl. | Cena nového | Nafta / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|---|
| **810** (`spec_810`) | Orchestrion / Šukafon | 55 | 24 t | 70 % | Ne | 350 000 Kč | 36 l | 25 Kč |
| **814 - 914** (`spec_814_2`) | Regionova | 84 | 47 t | 78 % | **Ano** | 850 000 Kč | 50 l | 30 Kč |
| **844** (`spec_844`) | RegioShark | 120 | 96 t | 90 % | **Ano** | 2 200 000 Kč | 68 l | 30 Kč |

### B. Elektrické jednotky (Trakční proud)

| ID / Řada | Přezdívka | Napájení | Sedadla | Hmotnost | Spolehl. | Nízkopodl. | Cena nového | Energie / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|---|---|
| **640.2 - pid** (`spec_640p`) | RegioPanter | 3 kV DC / 25 kV AC | 225 | 170 t | 93 % | **Ano** | 2 800 000 Kč | 380 kWh | 22 Kč |
| **471** (`spec_471`) | CityElefant | 3 kV DC | 310 | 180 t | 88 % | **Ano** | 4 200 000 Kč | 380 kWh | 36 Kč |

*(Pozn.: Pro zpětnou kompatibilitu starších uložených pozic mapuje `TrainCatalog.getById` klíče `spec_814` na `SPEC_814_2` a `spec_650` na `SPEC_640P`.)*

### C. Samostatné lokomotivy

| ID / Řada | Přezdívka | Trakce / Napájení | Hmotnost | Spolehl. | Cena nového | Spotřeba / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|
| **749** (`spec_749`) | Bardotka | Motorová (Diesel) | 75 t | 76 % | 900 000 Kč | 95 l | 28 Kč |
| **754** (`spec_754`) | Brejlovec | Motorová (Diesel) | 75 t | 84 % | 1 350 000 Kč | 85 l | 22 Kč |
| **163** (`spec_163`) | Peršing | 3 kV DC (Stejnosměrná) | 84 t | 91 % | 1 800 000 Kč | 240 kWh | 24 Kč |
| **362** (`spec_362`) | ESO | 3 kV DC / 25 kV AC (Vícesystém.) | 87 t | 80 % | 2 500 000 Kč | 270 kWh | 30 Kč |
| **Lokomotiva 383** (`spec_383`) | Vectron | 3 kV DC / 25 kV AC (Vícesystém.) | 87 t | 97 % | 3 800 000 Kč | 280 kWh | 30 Kč |

### D. Osobní a přípojné vozy

| ID / Název | Popis | Sedadla | Hmotnost | Nízkopodl. | Cena nového | Přídavná spotřeba / 100 km | Údržba / km |
|---|---|---|---|---|---|---|---|
| **Přípojný vůz Btax** (`spec_btax`) | Přívěs k 810 | 56 | 20 t | Ne | 240 000 Kč | +8 l / +8 kWh | 6 Kč |
| **Osobní vůz Bdmtee** (`spec_bdmtee`) | Velkoprostorový vůz | 82 | 40 t | Ne | 390 000 Kč | +14 l / +14 kWh | 9 Kč |
| **Bdmteeo294** (`spec_Bdmteeo294`) | Patrový vůz | 126 | 56 t | **Ano** | 450 000 Kč | +10 l / +10 kWh | 8 Kč |
| **ABmz346** (`spec_abmz346`) | Oddílový vůz 1. a 2. třídy | 60 | 53 t | Ne | 400 000 Kč | +8 l / +8 kWh | 10 Kč |
| **Bmz232** (`spec_bmz`) | Dálkový klimatizovaný vůz | 66 | 53 t | Ne | 650 000 Kč | +18 l / +18 kWh | 12 Kč |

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
- Koridorové linky (`requiresEtcs = true`) vyžadují palubní jednotku ETCS; bez ní hrozí smluvní pokuta 45 000 Kč za kolo a ztráta standardního bonusu.
- **Z výroby (`hasEtcsDefault = true`)**: `640.2 - pid RegioPanter` a `Lokomotiva 383 Vectron`.
- **Dodatečná instalace (Retrofit)**: Za fixní cenu **350 000 Kč** u řad `844`, `471`, `754`, `163`, `362`.
- **Nelze instalovat (`canRetrofitEtcs = false`)**: Motorový vůz `810`, jednotka `814 - 914`, lokomotiva `749` a nemotorové osobní vozy.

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
