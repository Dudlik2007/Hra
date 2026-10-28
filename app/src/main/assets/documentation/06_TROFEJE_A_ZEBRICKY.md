# 06. Trofeje, žebříčky a hodnocení

Dopravce nabízí propracovaný systém motivace, srovnání s konkurencí a dlouhodobé herní mety.

---

## 1. Systém herních úspěchů (Achievements)

Úspěchy jsou rozděleny do čtyř kategorií (`AchievementCategory`):
- **Vozový park (`FLEET`)**
- **Cestující (`PASSENGERS`)**
- **Ekonomika (`FINANCE`)**
- **Provoz a tratě (`OPERATION`)**

Většina trofejí navíc přináší trvalý **bonus ke spokojenosti cestujících** (`rewardSatisfactionBonus`), což přímo zvyšuje poptávku na všech tratích dopravce.

### Kompletní katalog trofejí (`AchievementCatalog`)

| ID | Název trofeje | Podmínka získání | Kategorie | Bonus ke spokojenosti |
|---|---|---|---|---|
| `ach_buy_810` | **Legenda lokálek** | Nákup motorového vozu řady 810 v Depu | Vozový park | +3 % |
| `ach_pass_1k` | **Prvních 1 000 cestujících** | Přepravení celkem 1 000 cestujících na vašich linkách | Cestující | +3 % |
| `ach_pass_10k` | **Regionální páteř** | Přepravení celkem 10 000 cestujících na vašich linkách | Cestující | +4 % |
| `ach_pass_100k` | **Národní gigant** | Přepravení celkem 100 000 cestujících | Cestující | Prestižní odznak (0 %) |
| `ach_unreachable_profit` | **Nedosažitelný zisk** | Dosažení čistého zisku alespoň 100 000 Kč za jedno jediné kolo | Ekonomika | +4 % |
| `ach_millionaires_club` | **Klub milionářů** | Dosažení celkového jmění firmy (hotovost + depo) alespoň 2 000 000 Kč | Ekonomika | +3 % |
| `ach_electric` | **Zelená modernizace** | Nákup první elektrické soupravy (např. RegioPanter) v Depu | Vozový park | +4 % |
| `ach_etcs` | **Bezpečnost na 1. místě** | Vybavení alespoň jednoho vlaku palubním ETCS | Provoz a tratě | +3 % |
| `ach_wifi` | **Digitální komfort** | Instalace palubní Wi-Fi sítě do soupravy | Provoz a tratě | +2 % |
| `ach_route_tender` | **Vítěz tendru** | Vítězství ve výběrovém řízení kraje na provozování linky | Provoz a tratě | +3 % |
| `ach_train_crew` | **Kompletní posádka** | Zaměstnání strojvedoucího i vlakvedoucího současně | Provoz a tratě | +2 % |
| `ach_veteran` | **Železniční veterán** | Úspěšné dokončení 25 kol kampaně bez bankrotu | Ekonomika | Zlatá trofej (0 %) |

---

## 2. Žebříček železničních dopravců (`LeaderboardScreen`)

Hráčova společnost nesoutěží ve vakuu, nýbrž na dynamickém trhu s fiktivními i licencovanými konkurenty:
- **Národní dráhy a.s. (ND)**: Dominantní státní síťový dopravce s rozsáhlou flotilou a zázemím.
- **Žlutý expres (ŽE)**: Agresivní soukromý dopravce zaměřený na dálkové koridory a prémiový palubní servis.
- **Moravia Rail (MR)**: Specialista na integrované příměstské a regionální sítě na Moravě.
- **Bohemia Cargo & Passenger (BCP)**: Tradiční dopravce operující na vedlejších tratích.

Žebříček se přepočítává po každém kole a řadí firmy podle celkového bodového skóre.

---

## 3. Algoritmus výpočtu celkového skóre (`GameState.currentScore`)

Bodové ohodnocení hráče zohledňuje všechny aspekty železničního impéria:

$$\text{Celkové skóre} = S_{\text{bohatství}} + S_{\text{flotila}} + S_{\text{linky}} + S_{\text{reputace}} + S_{\text{cestující}}$$

Kde:
- **Body za jmění**: $S_{\text{bohatství}} = \lfloor \text{Celkové jmění (Kč)} / 10\,000 \rfloor$
- **Body za vozový park**: $S_{\text{flotila}} = (\text{Počet vlaků} \times 150) + (\text{Vlaky s ETCS} \times 200) + (\text{Vlaky s Wi-Fi} \times 100)$
- **Body za vysoutěžené linky**: $S_{\text{linky}} = \text{Aktivní smlouvy} \times 350$
- **Body za prestiž**: $S_{\text{reputace}} = (\text{Reputace} \times 25) + (\text{Spokojenost cestujících} \times 25)$
- **Body za objem přepravy**: $S_{\text{cestující}} = \lfloor \text{Přepravení cestující za celou historii} / 500 \rfloor$

---

## 4. Síň slávy (Hall of Fame)

Po dokončení kampaně (po 25 nebo 50 kolech) nebo při bankrotu se konečný výsledek zapíše do lokální **Síně slávy**.
- Zaznamenává název firmy, počet dokončených kol, režim (Standardní vs. Endless), finální jmění, velikost flotily, počet provozovaných linek a finální bodové skóre.
- Hráč může kdykoliv pokračovat v **Nekonečném režimu (Endless Mode)** a budovat železniční impérium neomezeně dále.
