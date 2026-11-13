# 06. Trofeje, žebříčky a hodnocení

Dopravce nabízí systém herních úspěchů s přímým dopadem na spokojenost cestujících, žebříček proti 6 AI konkurentům a lokální Síň slávy.

---

## 1. Systém herních úspěchů (`AchievementCatalog` – 12 trofejí)

Úspěchy jsou rozděleny do čtyř kategorií (`AchievementCategory`):
- **Vozový park (`FLEET`)**
- **Cestující (`PASSENGERS`)**
- **Ekonomika (`FINANCE`)**
- **Provoz a tratě (`OPERATION`)**

Odemčení trofeje okamžitě přidá trvalý bonus ke spokojenosti cestujících (`rewardSatisfactionBonus`, omezeno stropem 100 %).

### Kompletní katalog trofejí:

| ID | Název trofeje | Podmínka získání | Kategorie | Bonus ke spokojenosti |
|---|---|---|---|---|
| `ach_buy_810` | **Legenda lokálek** | Nákup motorového vozu řady 810 v Depu (nebo v bazaru) | Vozový park | +3 % |
| `ach_electric` | **Zelená modernizace** | Nákup první elektrické soupravy v Depu či vlastnictví el. vlaku | Vozový park | +4 % |
| `ach_pass_1k` | **Prvních 1 000 cestujících** | Přepravení celkem 1 000 cestujících na linkách | Cestující | +3 % |
| `ach_pass_10k` | **Regionální páteř** | Přepravení celkem 10 000 cestujících na linkách | Cestující | +4 % |
| `ach_pass_100k` | **Národní gigant** | Přepravení celkem 100 000 cestujících | Cestující | Prestižní odznak (0 %) |
| `ach_unreachable_profit` | **Nedosažitelný zisk** | Čistý zisk alespoň 100 000 Kč za jedno jediné kolo | Ekonomika | +4 % |
| `ach_millionaires_club` | **Klub milionářů** | Celkové jmění firmy (`totalCompanyWealth`) alespoň 2 000 000 Kč | Ekonomika | +3 % |
| `ach_veteran` | **Železniční veterán** | Dokončení 25 kol kampaně (`currentRound > 25`) bez bankrotu | Ekonomika | Zlatá trofej (0 %) |
| `ach_etcs` | **Bezpečnost na 1. místě** | Vybavení alespoň jednoho vlaku palubním zabezpečovačem ETCS | Provoz a tratě | +3 % |
| `ach_wifi` | **Digitální komfort** | Instalace palubní Wi-Fi sítě do alespoň jednoho vlaku | Provoz a tratě | +2 % |
| `ach_route_tender` | **Vítěz tendru** | Zisk alespoň jedné aktivní smlouvy na linku | Provoz a tratě | +3 % |
| `ach_train_crew` | **Kompletní posádka** | Zaměstnání alespoň jednoho strojvedoucího a vlakního doprovodu současně | Provoz a tratě | +2 % |

---

## 2. Žebříček železničních dopravců (`CarrierCatalog` & `LeaderboardScreen`)

Hráč porovnává výsledky své společnosti proti **6 fiktivním konkurenčním dopravcům**, kteří se zároveň účastní i výběrových řízení o tratě:

| Kód | Dopravce | Základní jmění | Flotila | Linky | Reputace | Růst / kolo |
|---|---|---|---|---|---|---|
| **ND** | **Národní dráhy a.s.** | 145 000 000 Kč | 42 | 18 | 72 | ×1,025 |
| **BJ** | **Bohemia Jet a.s.** | 98 000 000 Kč | 28 | 11 | 88 | ×1,040 |
| **LRI** | **Lynx Rail International s.r.o.** | 72 000 000 Kč | 19 | 7 | 85 | ×1,035 |
| **VMV** | **Vistula & Moravia Vlaky s.r.o.** | 56 000 000 Kč | 16 | 6 | 76 | ×1,028 |
| **HŠD** | **Horácko-Šumavská dráha a.s.** | 34 000 000 Kč | 11 | 4 | 81 | ×1,020 |
| **SLŽ** | **Slezsko-Lužická železnice a.s.** | 24 000 000 Kč | 8 | 3 | 79 | ×1,022 |

Konkurenti v čase dynamicky rostou podle `CarrierCatalog.calculateCompetitorEntry(carrier, currentRound)`.

---

## 3. Algoritmus výpočtu celkového skóre (`GameState.currentScore`)

Bodové ohodnocení hráče v `GameState` zohledňuje majetek, modernizaci flotily, smlouvy, prestiž i objem přepravy:

$$\text{Celkové skóre} = S_{\text{jmění}} + S_{\text{flotila}} + S_{\text{linky}} + S_{\text{prestiž}} + S_{\text{cestující}}$$

Kde:
- **Body za jmění**: $S_{\text{jmění}} = \max\bigl(0,\; \lfloor \text{totalCompanyWealth} / 10\,000 \rfloor\bigr)$, přičemž $\text{totalCompanyWealth} = \text{hotovost} + \text{hodnota vozidel dle stavu} - \text{zbývající jistina úvěrů}$.
- **Body za vozový park**: $S_{\text{flotila}} = (\text{počet vozidel} \times 150) + (\text{ETCS jednotky} \times 200) + (\text{Wi-Fi jednotky} \times 100)$.
- **Body za aktivní smlouvy**: $S_{\text{linky}} = \text{počet aktivních smluv} \times 350$.
- **Body za prestiž**: $S_{\text{prestiž}} = (\text{reputace} \times 25) + (\text{spokojenost} \times 25)$.
- **Body za cestující**: $S_{\text{cestující}} = \lfloor \text{totalPassengersAllTime} / 500 \rfloor$.

---

## 4. Režimy kampaně a Síň slávy (`HallOfFameRecord`)

- Při zakládání nové kariéry (v `MainMenuScreen` nebo v úvodním dialogu v `MainActivity`) volí hráč mezi:
  - **Rychlá kampaň (15 kol)**
  - **Standardní kampaň (25 kol)**
  - **Nekonečný režim (Endless Mode)** – bez limitu kol (`maxRounds = 9999`), kdy může kdykoliv kampaň čestně ukončit tlačítkem (`finishEndlessModeManually()`).
- Po úspěšném dokončení kampaně (pokud je hotovost nezáporná) nebo po čestném ukončení nekonečného režimu se výsledek uloží do lokální **Síně slávy** (`hall_of_fame` v `GameRepository`). Po skončení standardní či rychlé kampaně může hráč plynule přejít do Nekonečného režimu (`continueInEndlessMode()`).
