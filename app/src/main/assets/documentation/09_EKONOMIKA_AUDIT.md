# 09. Audit a vyvážení herní ekonomiky

## 1. Manažerské shrnutí
Tento dokument popisuje matematický model, ekonomické vstupy, výsledky simulací a provedené optimalizace herní ekonomiky v manažerské hře **Dopravce**.

Simulace testovala chování ekonomického modelu v horizontech 10, 25, 50 a 100 kol pro různé hráčské strategie (opatrný začátečník s 810, rychlá expanze s úvěrem, úsporná souprava s vozem Btax, nákup z bazaru, vysoké zadlužení a nekonečný režim).

## 2. Základní ekonomické veličiny
- **Startovní kapitál:** 1 500 000 Kč (po Kolu 0 čistých 1 475 000 Kč).
- **Provozní blok kola:** 8 dní pravidelného provozu.
- **Kauce na výběrové řízení:** 50 000 Kč.
- **Mzdy:**
  - Strojvedoucí: 38 000 Kč / kolo
  - Vlakvedoucí: 35 000 Kč / kolo (vyžadován od 2 vozů v soupravě)
  - Průvodčí: 28 000 Kč / kolo (vyžadován od 6 vozů v soupravě)
- **Ceny energií a poplatky:**
  - Nafta: 34,50 Kč/l (+25 % spotová nouzová přirážka při vyčerpání)
  - Elektřina: 4 800 Kč/MWh (+25 % spotová nouzová přirážka)
  - Správa železnic (SŽ): od 14,50 Kč/vlkm do 236,19 Kč/vlkm na Ex koridorech.

## 3. Klíčové opravené exploity a balanční zásahy

### 3.1 Plochá cena oprav a bazarová arbitráž (P1 opraveno)
Původní vzorec počítal opravu fixně jako `(100 - stav) * 1 200 Kč`. U drahých vozidel (např. Vectron za 3,8 mil. Kč) stála oprava ze stavu 50 % pouhých 60 000 Kč, ale zvedla výkupní cenu o více než 1 000 000 Kč. Hráč tak mohl koupit ojeté vozidlo z bazaru, jedním klikem ho opravit a okamžitě prodat s milionovým ziskem bez vypravení jediného vlaku.

**Oprava:**
Náklad na opravu je nyní dynamicky odvozen od pořizovací ceny vozidla:
```kotlin
val perPercent = max(1000L, (spec.purchaseCost / 250.0).toLong())
val cost = max(5000L, (100 - conditionPercent) * perPercent)
```
Oprava motorového vozu 810 ze stavu 50 % stojí cca 70 000 Kč, zatímco oprava lokomotivy Vectron stojí 760 000 Kč. Okamžitý přeprodej z bazaru je nyní ztrátový a oprava odpovídá reálným servisním nákladům.

### 3.2 Neomezené čerpání bankovních úvěrů (P0 opraveno)
Byla zavedena striktní kontrola duplicitních úvěrů stejného typu, limit maximálně 3 aktivních úvěrů současně a zákaz čerpání při záporném saldu pod -50 000 Kč.

### 3.3 Trakční kompatibilita (P1 opraveno)
Elektrická vozidla již nelze nasadit na nezatrolejované dieselové tratě. Pokus o přiřazení je v rozhraní zablokován a v případě starších pozic je taková souprava na trati odstavena se smluvní pokutou od objednatele.

### 3.4 Předčasné ukončení smlouvy (P2 vyřešeno)
Hráč má v rozhraní tratí možnost předčasně vypovědět smlouvu (`cancelContract`). Za odstoupení je uhrazena jednorázová pokuta a sníží se reputace, avšak uvolní se personál a vozidla a předejde se softlocku kariéry.

### 3.5 Ochrana po bankrotu (P2 opraveno)
V metodě `executeRound()` je implementován guard proti dalšímu spouštění kol po dosažení Game Over.

## 4. Výsledky testů
Všech 35 unit a simulačních testů (`gradle :app:testDebugUnitTest`) i kompletní kompilace aplikace (`compile_applet`) probíhají s plným úspěchem.
