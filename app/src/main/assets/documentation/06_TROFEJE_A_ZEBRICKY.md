# 06. Trofeje, žebříčky a hodnocení

Dopravce nabízí systém herních úspěchů s přímým dopadem na spokojenost cestujících, žebříček proti 6 AI konkurentům a lokální Síň slávy.

---

## 1. Systém herních úspěchů (`AchievementCatalog` – 28 trofejí + Google Play Games v2)

Úspěchy jsou rozděleny do pěti kategorií (`AchievementCategory`) a čtyř úrovní trofejí (`AchievementTier`: Bronzová = 10 b., Stříbrná = 25 b., Zlatá = 50 b., Platinová = 100 b.):
- **Vozový park (`FLEET`)**
- **Cestující (`PASSENGERS`)**
- **Ekonomika (`FINANCE`)**
- **Provoz a tratě (`OPERATION`)**
- **Kariéra a řízení (`CAREER`)**

Odemčení většiny trofejí okamžitě přidá trvalý bonus ke spokojenosti cestujících (`rewardSatisfactionBonus`, omezeno stropem 100 %); prestižní trofeje udělují bodové hodnocení bez bonusu. Všechny úspěchy jsou připraveny ke cloudové synchronizaci přes `PlayGamesManager` (`play-services-games-v2`) po doplnění `game_services_project_id` a ID jednotlivých úspěchů (`achievement_*`) v `strings.xml`.

### Kompletní katalog trofejí (28):

| ID | Název trofeje | Úroveň | Podmínka získání | Kategorie | Bonus |
|---|---|---|---|---|---|
| `ach_buy_810` | **Legenda lokálek** | Bronzová | Aktivní nákup motorového vozu řady 810 | Vozový park | +3 % |
| `ach_fleet_5` | **Rozjíždíme provoz** | Bronzová | Vlastnit alespoň 5 drážních vozidel současně | Vozový park | +2 % |
| `ach_composed_train` | **Skládačka na kolejích** | Bronzová | Připojit alespoň 2 vozy/jednotky k vedoucímu stroji | Vozový park | +2 % |
| `ach_electric` | **Zelená modernizace** | Stříbrná | Nákup nebo vlastnictví elektrického vlaku | Vozový park | +4 % |
| `ach_low_floor_fleet` | **Bezbariérová železnice** | Stříbrná | Vlastnit alespoň 3 nízkopodlažní vozidla | Vozový park | +3 % |
| `ach_vectron_flagship` | **Evropský expres** | Zlatá | Vlastnit Vectron (383/193) nebo Pendolino (680) | Vozový park | +3 % |
| `ach_fleet_12` | **Železniční flotila** | Zlatá | Vlastnit alespoň 12 drážních vozidel | Vozový park | +4 % |
| `ach_pass_1k` | **Prvních 1 000 cestujících** | Bronzová | Přepravit celkem 1 000 cestujících | Cestující | +3 % |
| `ach_pass_10k` | **Regionální páteř** | Stříbrná | Přepravit celkem 10 000 cestujících | Cestující | +4 % |
| `ach_satisfaction_90` | **Miláček cestujících** | Stříbrná | Dosáhnout spokojenosti alespoň 90 % | Cestující | +2 % |
| `ach_pass_50k` | **Krajský expres** | Zlatá | Přepravit celkem 50 000 cestujících | Cestující | +3 % |
| `ach_pass_100k` | **Národní gigant** | Platinová | Přepravit celkem 100 000 cestujících | Cestující | Prestižní (0 %) |
| `ach_unreachable_profit` | **Nedosažitelný zisk** | Stříbrná | Čistý zisk alespoň 100 000 Kč za kolo | Ekonomika | +4 % |
| `ach_millionaires_club` | **Klub milionářů** | Stříbrná | Celkové jmění firmy alespoň 2 000 000 Kč | Ekonomika | +3 % |
| `ach_profit_300k` | **Zlatý jízdní řád** | Zlatá | Čistý zisk alespoň 300 000 Kč za kolo | Ekonomika | +3 % |
| `ach_debt_free_baron` | **Bez jediného dluhu** | Zlatá | Hotovost alespoň 3 000 000 Kč bez úvěrů | Ekonomika | +2 % |
| `ach_wealth_10m` | **Železniční magnát** | Platinová | Celkové jmění alespoň 10 000 000 Kč | Ekonomika | Prestižní (0 %) |
| `ach_wifi` | **Digitální komfort** | Bronzová | Palubní Wi-Fi v alespoň 1 vlaku | Provoz a tratě | +2 % |
| `ach_route_tender` | **Vítěz tendru** | Bronzová | Zisk alespoň 1 aktivní smlouvy na linku | Provoz a tratě | +3 % |
| `ach_etcs` | **Bezpečnost na 1. místě** | Stříbrná | Palubní ETCS v alespoň 1 vlaku | Provoz a tratě | +3 % |
| `ach_wifi_fleet_5` | **Připojená flotila** | Stříbrná | Palubní Wi-Fi v alespoň 5 vozidlech | Provoz a tratě | +3 % |
| `ach_routes_3` | **Síťový dopravce** | Stříbrná | Provozovat alespoň 3 smluvní linky současně | Provoz a tratě | +3 % |
| `ach_etcs_fleet_5` | **Koridorový standard** | Zlatá | Palubní ETCS v alespoň 5 vozidlech | Provoz a tratě | +3 % |
| `ach_routes_6` | **Páteřní síť republiky** | Platinová | Provozovat alespoň 6 smluvních linek současně | Provoz a tratě | Prestižní (0 %) |
| `ach_train_crew` | **Kompletní posádka** | Bronzová | Zaměstnat strojvedoucího i vlakvedoucího | Kariéra a řízení | +2 % |
| `ach_crew_10` | **Velký zaměstnavatel** | Stříbrná | Zaměstnat alespoň 10 členů personálu | Kariéra a řízení | +2 % |
| `ach_veteran` | **Železniční veterán** | Zlatá | Dokončit 36 kol (cca 3 roky) kampaně bez bankrotu | Kariéra a řízení | Prestižní (0 %) |
| `ach_endless_50` | **Nepřemožitelný ředitel** | Platinová | Dosáhnout 50. kola v nekonečném režimu | Kariéra a řízení | Prestižní (0 %) |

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
  - **Rychlá kampaň (12 kol · cca 1 rok)**
  - **Standardní kampaň (36 kol · cca 3 roky)**
  - **Nekonečný režim (Endless Mode)** – bez limitu kol (`maxRounds = 9999`), kdy může kdykoliv kampaň čestně ukončit tlačítkem (`finishEndlessModeManually()`).
- Po úspěšném dokončení kampaně (pokud je hotovost nezáporná) nebo po čestném ukončení nekonečného režimu se výsledek uloží do lokální **Síně slávy** (`hall_of_fame` v `GameRepository`). Po skončení standardní či rychlé kampaně může hráč plynule přejít do Nekonečného režimu (`continueInEndlessMode()`).
