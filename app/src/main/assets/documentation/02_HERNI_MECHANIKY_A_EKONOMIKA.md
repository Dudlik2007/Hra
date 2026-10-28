# 02. Herní mechaniky a ekonomika

Ekonomický model ve hře **Dopravce** věrně simuluje finanční a provozní realitu železničního podnikání v České republice.

---

## 1. Herní cyklus (Kolo)

- **1 herní kolo** představuje provozní blok o délce **8 běžných dnů** pravidelného jízdního řádu.
- Každá linka má definovaný počet denních párů spojů (`dailyTrips`).
- Celkový počet ujetých vlakových kilometrů za kolo se počítá dle vzorce:
  $$\text{roundVlKm} = \text{distanceKm} \times \text{dailyTrips} \times 8$$

---

## 2. Příjmová složka (Tržby a dotace)

Příjmy dopravce tvoří tři hlavní pilíře:

### A. Tržby z jízdného od cestujících
Poptávka po přepravě na dané trati je modelována na základě průměrné poptávky (`avgPassengerDemand`), spokojenosti cestujících, reputace firmy a poskytovaných doplňkových služeb (Wi-Fi, minibar, klimatizace):
$$\text{Cestující celkem} = \min(\text{Kapacita nasazené soupravy}, \text{Poptávka na trati}) \times \text{totalRoundTrips}$$
$$\text{Tržby z jízdného} = \text{Cestující celkem} \times \text{ticketPrice} \times (1 + \text{revenueBonusPercent})$$

### B. Provozní dotace z rozpočtu kraje nebo MDČR
U závazkových linek (veřejná služba objednávaná krajskými úřady či Ministerstvem dopravy) dostává dopravce kompenzaci za každý ujetý vlakokilometr:
$$\text{Dotace celkem} = \text{roundVlKm} \times \text{contractedSubsidyPerVlKm}$$

### C. Bonusy za přesnost a kvalitu
Pokud dopravce dodržuje smluvní standardy, nasazuje nízkopodlažní vozidla a dosahuje vysoké dochvilnosti, získává finanční bonus až do výše 5–10 % hodnoty zakázky.

---

## 3. Výdajová složka (Provozní náklady)

### A. Spotřeba nafty a trakční elektřiny
Každý typ vozidla má normovanou spotřebu na 100 km:
- **Motorové jednotky a motoráky**: Spotřeba v litrech motorové nafty na 100 km (např. 36 l/100 km pro řadu 810, 85 l/100 km pro řadu 844, 210 l/100 km pro lokomotivu 754 s vozy).
- **Elektrické jednotky a lokomotivy**: Spotřeba elektrické energie v megawatthodinách (MWh) na 100 km (např. 1.8 MWh/100 km pro řadu 163, 2.2 MWh/100 km pro Vectron).

#### Validace dostatku paliva před výjezdem:
Před vyhodnocením kola provádí `GameViewModel` centrální propočet celkové spotřeby:
- Pokud zásoby ve skladech nepokrývají 100 % potřeby plánovaných spojů, zobrazí se dialog **Nedostatek pohonných hmot**.
- Hráč má možnost chybějící palivo okamžitě dokoupit na 1 kliknutí, nebo zahájit kolo s rizikem zrušení spojů a penalizací.
- V přehledu kola se palivo již neúčtuje jako peněžní náklad (palivo se nakupuje předem ve skladu), nýbrž se přesně reportuje, kolik litrů nafty a MWh elektřiny bylo ze skladu odčerpáno.

### B. Poplatek Správě železnic za použití železniční dopravní cesty (SŽDC/SŽ)
Za každý ujetý vlakový kilometr na státní infrastruktuře platí dopravce poplatek Správě železnic:
$$\text{Náklad SŽ} = \text{roundVlKm} \times \text{trackRentalCost}$$
Sazba se liší podle kategorie tratě (koridorové tratě mají vyšší poplatek, regionální lokálky nižší).

### C. Běžná údržba, revize a opotřebení
Každé vozidlo má definován náklad na údržbu na kilometr (`maintenancePerKm`).
- S rostoucím celkovým nájezdem v km a klesajícím stavem vozidla (`conditionPercent`) se náklady na údržbu zvyšují.
- Při poklesu technického stavu pod 70 % dramaticky roste pravděpodobnost poruchy na trati (viz dále).

### D. Osobní náklady (Mzdy personálu)
- Strojvedoucí: základní mzda 38 000 Kč / kolo.
- Vlakvedoucí: základní mzda 32 000 Kč / kolo.
- Průvodčí: základní mzda 26 000 Kč / kolo.

---

## 4. Opotřebení vozidel, poruchy a oprava

- **Běžné opotřebení**: Za každé kolo ujede vlak tisíce kilometrů, což snižuje jeho technický stav o 2 až 7 % v závislosti na kvalitě trati.
- **Riziko technické poruchy**:
  - Stav > 85 %: Minimální riziko (< 1 %).
  - Stav 70–84 %: Mírné riziko (5–10 %).
  - Stav < 70 %: Vysoké riziko (20–40 %) – může dojít k zablokování trati a výpadku spojů.
- **Servis a dílenské opravy v Depu**:
  - *Rychlá údržba*: Navrátí stav na 100 % za přiměřený servisní poplatek.
  - *Generální oprava (vyvazovací revize)*: Vyžadována po překročení 1 000 000 km nájezdu.

---

## 5. Bankovní úvěry a financování

Dopravce může v sekci Finance sjednat bankovní úvěry pro nákup nových souprav či investice do zabezpečovače ETCS:
- **Mikroúvěr pro lokálky**: 500 000 Kč na 5 kol s nízkým úrokem.
- **Investiční úvěr na vozový park**: 3 000 000 Kč na 10 kol.
- **Strategický koridorový úvěr**: 10 000 000 Kč na 15 kol pro pořízení elektrických lokomotiv a expresních vozů.
Splátky jistiny i úroků se automaticky odečítají z pokladny na konci každého kola.

---

## 6. Náhodné události a krizový management

Během provozu mohou nastat náhodné drážní události generované `EventCatalog`:
- **Přehřátí chladícího okruhu / porucha motoru**: Možnost nasadit náhradní autobusovou dopravu (NAD), poslat záložní lokomotivu, nebo riskovat opravu na trati.
- **Spadlé stromy na trati při větrné kalamitě**: Rozhodnutí o odklonových trasách či zrušení spojů.
- **Mimořádná kontrola Drážního úřadu / Drážní inspekce**: Prověřování stavu licencí, povinného personálu a tachografů.
Hráčovy volby přímo ovlivňují reputaci, spokojenost cestujících a firemní finance.
