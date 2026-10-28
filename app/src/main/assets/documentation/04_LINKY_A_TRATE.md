# 04. Linky, tratě a soutěže

Železniční síť ve hře **Dopravce** zahrnuje autentické české tratě a linky od lokálek v Posázaví či na Rakovnicku až po transevropské koridory.

---

## 1. Kategorie linek (`RouteCategory`)

Linky jsou rozděleny do tří základních kategorií odpovídajících reálnému systému objednávání veřejné dopravy v ČR:

### A. Příměstské a regionální linky (`SUBURBAN / S`)
- Krátké až střední vzdálenosti (20–70 km) s častými zastávkami.
- Objednavatel: Krajské úřady (integrované dopravní systémy PID, ODIS, IDS JMK, IDSOK atd.).
- Často vyžadují **nízkopodlažní vozidla** (`requiresLowFloor = true`) pro usnadnění nástupu kočárků a osob na vozíku.
- Příklady:
  - *S58 (Trať 162)*: Rakovník – Kralovice u Rakovníka (Startovní linka)
  - *S7 (PID)*: Praha hl.n. – Beroun přes Radotín a Řevnice
  - *S2 (IDS JMK)*: Křenovice hor.n. – Brno hl.n. – Březová nad Svitavou
  - *S1 (ODIS)*: Ostrava-Svinov – Opava východ

### B. Rychlíkové linky (`FAST / R`)
- Meziregionální spojení napříč kraji (100–250 km).
- Objednavatel: Ministerstvo dopravy ČR (MDČR).
- Vyšší kapacitní nároky, vyvážený poměr motorové a elektrické trakce.
- Příklady:
  - *R9*: Praha – Havlíčkův Brod – Brno
  - *R16*: Praha – Beroun – Zdice – Rokycany – Plzeň – Klatovy / Železná Ruda
  - *R11*: Plzeň – České Budějovice – Jihlava – Brno
  - *R27*: Olomouc – Krnov – Opava – Ostrava

### C. Expresní koridorové linky (`EXPRESS / Ex`)
- Páteřní dálkové trasy spojující největší aglomerace a mezinárodní tahy (150–450 km).
- Zásadní požadavek: **Výhradní provoz pod zabezpečovačem ETCS** (`requiresEtcs = true`).
- Vyžadují elektrickou trakci (proud 3 kV DC nebo 25 kV AC) a vysokou kapacitu.
- Příklady:
  - *Ex1*: Praha – Pardubice – Olomouc – Ostrava – Bohumín
  - *Ex3*: Praha – Pardubice – Brno – Břeclav (– Vídeň / Bratislava)
  - *Ex5*: Praha – Ústí nad Labem – Děčín (– Drážďany / Berlín)
  - *Ex7*: Praha – Tábor – České Budějovice (– Linz)

---

## 2. Podmínky výběrového řízení a provozu

Při přihlášení do soutěže o linku na obrazovce **Linky a soutěže** ověřuje systém následující podmínky:

1. **Licence dopravce**: Společnost musí mít vystavenu platnou Licenci k provozování drážní dopravy od Drážního úřadu.
2. **Odpovídající trakce**: Na nezatrolejovanou trať nelze poslat elektrickou soupravu (např. CityElefant na lokálku 162).
3. **Přepravní kapacita**: Celková kapacita přiřazených vozidel musí pokrýt minimální požadovanou kapacitu (`requiredCapacity`).
4. **Nízkopodlažnost**: Pokud kraj v zadání vyžaduje bezbariérovost, musí být nasazena nízkopodlažní jednotka (814, 844, 650, 471) nebo připojen odpovídající nízkopodlažní vůz.
5. **Palubní ETCS**: Na koridorové linky (Ex) lze nasadit výhradně soupravy s aktivní palubní jednotkou ETCS.
6. **Zajištění personálu**: Každá vypravená souprava musí mít přiřazeného strojvedoucího s platnou licencí a odpovídající vlakový doprovod (vlakvedoucí, průvodčí).

---

## 3. Výpočet provozních nákladů na trati

Při každém vyhodnoceném kole jsou generovány detailní položky hospodaření:

| Položka | Vzorec pro výpočet | Popis |
|---|---|---|
| **Vlakové km (vlkm)** | $\text{distanceKm} \times \text{dailyTrips} \times 8$ | Počet kilometrů ujetých za jedno kolo (8 dní) |
| **Dotace kraje/státu** | $\text{vlkm} \times \text{subsidyPerVlKm}$ | Pravidelný příjem za plnění závazku veřejné služby |
| **Poplatek SŽ za trať** | $\text{vlkm} \times \text{trackRentalCost}$ | Náklad hrazený Správě železnic za dopravní cestu |
| **Běžná údržba trati** | $\text{vlkm} \times \sum \text{maintenancePerKm}$ | Údržba vozidel odpovídající ujeté vzdálenosti |
| **Spotřeba paliva** | $(\text{vlkm} / 100) \times \sum \text{fuelPer100Km}$ | Fyzická spotřeba odečtená z firemního skladu |

---

## 4. Doba trvání smluv a penalizace

- Smlouvy na linky se uzavírají na pevně stanovenou dobu (standardně **5 až 10 kol**).
- Po uplynutí smlouvy probíhá přehodnocení nabídky. Pokud má dopravce vysokou reputaci a spokojenost cestujících, smlouva se automaticky prodlužuje.
- Pokud dopravce nevypraví vlaky z důvodu nedostatku paliva, chybějícího strojvedoucího nebo neopravené soupravy, kraj uplatní **smluvní sankce za zrušené spoje** a reputace dopravce poklesne.
