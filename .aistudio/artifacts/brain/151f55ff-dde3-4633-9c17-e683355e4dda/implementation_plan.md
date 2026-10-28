# Přejmenování vlaků a redesign vyhodnocení kola (SummaryScreen)

Tento plán detailně popisuje implementaci možnosti vlastního přejmenování všech vlakových jednotek a souprav v Depu a kompletní vizuální přepracování obrazovky vyhodnocení kola (`SummaryScreen`) přesně podle poskytnutého grafického návrhu.

## Uživatelská kontrola a klíčová rozhodnutí

> [!IMPORTANT]
> - **Přejmenování vlaků**: Každá vlastněná souprava či vůz v depu získá vedle názvu editační ikonu (pero). Po kliknutí se otevře dialog pro zadání libovolného vlastního označení (např. *„Šukafon 001“*, *„Expres Ostravan“*, *„RegioShark S60“*). Přejmenování se okamžitě projeví na dispečinku, v depu, přiřazení k linkám i ve všech přehledech.
> - **Redesign obrazovky vyhodnocení kola (`SummaryScreen`)**: Stávající strohé a překrývající se zobrazení nahradíme moderním přehledem podle dodaného mockupu:
>   1. **Hero karta s grafikou**: Tmavý gradientní podklad s motivem vlaku, titulkem *„VYHODNOCENÍ KOLA X“*, podtitulem *„Finanční a provozní uzávěrka“*, stavovou pilulkou *„Kolo úspěšně dokončeno“* a vertikálním odznakem *„V ZISK“* (nebo *„V ZTRÁTA“*).
>   2. **Zvýrazněný výsledek**: Karta s velkou šipkou (nahoru zelená / dolů červená), textem *„Kolo X skončilo se ziskem“* a dominantní částkou čistého zisku.
>   3. **3-sloupcový provozní přehled**: Ikony a hodnoty pro *Přepraveno cestujících*, *Dochvilnost* a *Tržby za jízdné / spotřebu*.
>   4. **Rozpočet kola (strukturované karty)**: Samostatný zelený box pro **Příjmy** (s rozpadem na tržby, dotace, bonusy s ikonami) a červený box pro **Výdaje** (poplatek SŽ, údržba, mzdy, pokuty, palivo s odpovídajícími ikonami).
>   5. **Pill výsledku hospodaření**: Zvýrazněná lišta s ikonou grafu a celkovým výsledkem kola, následovaná tlačítkem pro přechod do dalšího kola.

---

## 1. Přehled a herní koncept

### Přejmenování vlaků (Personalizace vozového parku)
- Hráč si buduje vlastní železniční společnost a možnost pojmenovat si jednotlivé vozy a motoráky podle reálných přezdívek, tratí nebo interních čísel podstatně zvyšuje zážitek ze hry.
- Vlastní název se ukládá do stavu hry (`OwnedTrainUnit.customName`) a zachovává se po celou dobu provozu i při opravách či sestavování souprav.

### Redesign vyhodnocení kola (Srozumitelná a přehledná uzávěrka)
- Konec kola je pro manažera klíčový moment – potřebuje okamžitě vidět, zda firma vydělala nebo prodělala, které linky nesly zisk a kde unikaly peníze (pokuty, palivo, servis).
- Nový layout eliminuje překrývání textů z původní verze, odděluje příjmy a výdaje do logických barevných celků a dává vyhodnocení reprezentativní vzhled hodný moderní mobilní hry.

---

## 2. Uživatelské rozhraní a vizuální design

```
┌────────────────────────────────────────────────────────────────────────┐
│ [VYHODNOCENÍ KOLA 1]                                   ┌─────────────┐ │
│ Finanční a provozní uzávěrka                           │      V      │ │
│ (✓ Kolo úspěšně dokončeno)                             │    ZISK     │ │
│                                                        │     📊      │ │
│ ┌────────────────────────────────────────────────────┐ └─────────────┘ │
│ │ ⬆  Kolo 1 skončilo se ziskem                       │                 │
│ │    +1 204 534 Kč                                   │                 │
│ │    Přepraveno 11 008 cestujících s dochvilností 85%│                 │
│ └────────────────────────────────────────────────────┘                 │
│                                                                        │
│   👥 Přepraveno cestujících │ ⏱ Dochvilnost │ 🎫 Tržby za jízdné       │
│         11 008              │     85 %      │   +5 122 000 Kč          │
└────────────────────────────────────────────────────────────────────────┘

┌────────────────────────────────────────────────────────────────────────┐
│ 💰 Rozpočet kola                                                       │
│ ┌────────────────────────────────────────────────────────────────────┐ │
│ │ ⬆ Příjmy                                              +968 704 Kč  │ │
│ │   🎟 Tržby z jízdenek od cestujících                  +712 704 Kč  │ │
│ │   🏛 Dotace z rozpočtu kraje za vlkm                    +8 000 Kč  │ │
│ │   ⭐ Bonusy za přesnost a standardy                   +248 000 Kč  │ │
│ └────────────────────────────────────────────────────────────────────┘ │
│ ┌────────────────────────────────────────────────────────────────────┐ │
│ │ ⬇ Výdaje                                              -443 700 Kč  │ │
│ │   🛤 Poplatek Správě železnic za dopravní cestu        -44 154 Kč  │ │
│ │   🔧 Běžná údržba a servis vozidel                    -222 720 Kč  │ │
│ │   👥 Mzdy personálu (strojvedoucí a vlakové čety)     -146 000 Kč  │ │
│ │   ⚠️ Smluvní pokuty za výluky a zpoždění               -72 000 Kč  │ │
│ └────────────────────────────────────────────────────────────────────┘ │
│ ┌────────────────────────────────────────────────────────────────────┐ │
│ │ 📈 Výsledek hospodaření kola                          +1 204 534 Kč │ │
│ └────────────────────────────────────────────────────────────────────┘ │
└────────────────────────────────────────────────────────────────────────┘
```

### Styl a barevná paleta
- **Podkladová hero karta**: Hluboká modro-šedá (`Color(0xFF0F172A)` až `Color(0xFF1E293B)`) s jemným gradientem a dekorativní železniční siluetou.
- **Příjmy**: `SignalGreen` (`#10B981`) na ztmaveném zeleném kontejneru (`Color(0xFF062A1F)`), zelené ikony položek a výrazné kladné částky.
- **Výdaje**: `SignalRed` (`#EF4444`) na ztmaveném karmínovém kontejneru (`Color(0xFF2D0E14)`), červené ikony položek a záporné částky.
- **Přejmenování v depu**: Nenápadná ikona tužky u názvu soupravy, dialog v souladu s M3 designem s validací neprázdného názvu a možností rychlého potvrzení klávesou Enter.

---

## 3. Klíčová technická rozhodnutí

1. **Struktura dat modelu vlaku**:
   - `OwnedTrainUnit` již obsahuje pole `customName: String`.
   - V `GameViewModel` přidáme metodu `renameTrain(unitId: String, newName: String)`, která zaktualizuje jednotku a uloží stav do perzistentního úložiště `GameRepository`.
2. **Přehledová obrazovka (SummaryScreen)**:
   - Zachováme všechny reálné kalkulace (včetně spotřeby nafty a elektřiny, případných grounded linek a poruch).
   - Částky budou seskupeny do součtů `totalIncome` a `totalExpense` pro hlavičky jednotlivých kontejnerů.
   - Provozní metriky v 3 sloupcích budou vybaveny vertikálními oddělovači a stabilními rozměry, aby nedocházelo k překryvům zjištěným na původním screenshotu.

---

## 4. Architektura a diagram komponent

```
┌──────────────────────────────────────────────────────────────┐
│                       GameViewModel                          │
│  - renameTrain(unitId: String, newName: String)              │
│  - executeRound() -> RoundSummary                            │
└──────────────┬───────────────────────────────┬───────────────┘
               │                               │
               ▼                               ▼
┌──────────────────────────────┐ ┌─────────────────────────────┐
│         DepotScreen          │ │        SummaryScreen        │
│  - TrainRenameDialog         │ │  - HeroRoundSummaryCard     │
│  - Edit Train Title Row      │ │  - MetricsThreeColumnRow    │
│  - Composition & Fleet Lists │ │  - IncomeExpenseBudgetCards │
│                              │ │  - NetProfitBannerPill      │
└──────────────────────────────┘ └─────────────────────────────┘
```

### Testovací plán
- Ověření přejmenování vlaku v jednotkovém Robolectric testu (`renameTrain updates customName and persists state`).
- Kontrola korektního zobrazení `SummaryScreen` jak pro kladný zisk, tak pro ztrátové kolo.
- Otestování neprázdného textového pole a zavření dialogu bez změny při zrušení.
