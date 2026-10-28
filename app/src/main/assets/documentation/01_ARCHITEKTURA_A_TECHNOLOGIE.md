# 01. Architektura a technologie

Tento dokument detailně popisuje softwarovou architekturu, použité knihovny a datové toky v aplikaci **Dopravce**.

---

## 1. Architektonický přehled (MVVM & UDF)

Aplikace je postavena na moderním doporučeném vzoru pro Android: **Model-View-ViewModel (MVVM)** s jednosměrným tokem dat (**Unidirectional Data Flow – UDF**).

```
┌────────────────────────────────────────────────────────┐
│                   UI LAYER (Compose)                   │
│  MainActivity ───► Navigace / Obrazovky (Screens)       │
│  ↑                   │ (Uživatelské akce / Eventy)    │
│  │ (StateFlow)       ▼                                │
├────────────────────────────────────────────────────────┤
│                 VIEWMODEL LAYER                        │
│  GameViewModel                                         │
│  - StateFlow<GameState>                                │
│  - StateFlow<AppScreen>                                │
│  - Byznys logika, simulace kola, validace               │
├────────────────────────────────────────────────────────┤
│                   DATA & MODEL LAYER                   │
│  GameRepository (Ukládání/Načítání JSON SharedPreferences)│
│  Katalogy: TrainCatalog, RouteCatalog, EventCatalog... │
│  Doménové modely: GameState, OwnedTrainUnit, atd.      │
└────────────────────────────────────────────────────────┘
```

### Klíčové principy:
1. **Jediný zdroj pravdy (Single Source of Truth)**: Veškerý stav simulace je koncentrován v neměnné datové třídě `GameState`.
2. **Imutabilita**: Každá změna stavu vytváří novou instanci `GameState` pomocí metody `.copy(...)`. Tím je zaručena determinističnost a eliminovány souběhy.
3. **Reaktivita**: Změna stavu emituje novou hodnotu do `MutableStateFlow<GameState>`, na kterou reagují Compose composables odebírané pomocí `collectAsStateWithLifecycle()`.

---

## 2. Uživatelské rozhraní (Jetpack Compose)

Celé uživatelské rozhraní je vybudováno čistě v **Jetpack Compose** bez použití starých XML layoutů.

### Theming a vizuální styl
- **Material 3 (M3)**: Aplikace využívá dynamický tmavý motiv (`DarkColorScheme`) navržený speciálně pro prostředí drážního dispečinku:
  - *Pozadí*: Hluboká modro-šedá / antracitová (`#0B131E`, `#101E2E`)
  - *Primární akcenty*: Bezpečnostní železniční žlutá/oranžová a tyrkysová (`#00C9A7`, `#FFB300`)
  - *Karty a panely*: Mírně vyvýšené kontejnery se zaoblením 16–20 dp a jemnými rámečky
- **Edge-to-Edge**: Aplikace podporuje bezokrajové zobrazení pomocí `enableEdgeToEdge()` s korektním zpracováním systémových lišt (`WindowInsets.safeDrawing`).

### Struktura obrazovek (`ui/screens/`)
Aplikace nepoužívá těžkopádný fragmentový backstack, nýbrž odlehčenou typově bezpečnou navigaci řízenou `AppScreen`:

| Obrazovka (`AppScreen`) | Účel a funkce |
|---|---|
| `DASHBOARD` | Hlavní přehled dispečinku, rychlý stav paliva, stav depa, aktivní linky, tlačítko pro spuštění vyhodnocení kola |
| `STORY_OFFICE` | Úvodní interaktivní rozhovor na Drážním úřadě (Ing. Votruba), formulář JOB, zkouška D1, vydání licence |
| `DEPOT` | Správa vozového parku, nákup nových a ojetých vozů v bazaru, údržba a revize, řazení vozů do souprav, instalace ETCS a Wi-Fi, přejmenování vlaků |
| `ROUTES` | Přehled železniční sítě ČR, účast ve výběrových řízeních krajů a MDČR, přiřazování souprav a personálu na tratě |
| `PERSONNEL` | Nábor a správa strojvedoucích, vlakvedoucích a průvodčích, rozpis mezd, přiřazení k vlakům a linkám |
| `FINANCE` | Finanční bilance společnosti, nákup motorové nafty a elektřiny, sjednání bankovních úvěrů, doplňkové služby pro cestující |
| `LEADERBOARD` | Žebříček dopravců a Síň slávy zaznamenávající nejlepší dosažená skóre a finanční výsledky |
| `ACHIEVEMENTS` | Seznam herních úspěchů a trofejí rozdělených do kategorií |
| `SUMMARY` | Přehledné grafické vyhodnocení právě dokončeného kola (tržby, dotace, náklady SŽ, personál, spotřeba paliva) |
| `GAME_OVER` | Konec hry (bankrot nebo dosažení limitu kol 25/50) s možností pokračovat v neomezeném režimu (Endless Mode) |

---

## 3. Správa stavu (`GameViewModel`)

Třída `GameViewModel` rozšiřuje `AndroidViewModel` a spravuje životní cyklus herního stavu.

### Klíčové StateFlow toky:
- `val gameState: StateFlow<GameState>` – kompletní stav probíhající hry.
- `val currentScreen: StateFlow<AppScreen>` – aktuálně zobrazená obrazovka.
- `val hallOfFame: StateFlow<List<HallOfFameRecord>>` – uložené historické rekordy.
- `val userMessage: StateFlow<String?>` – jedno-shot notifikace pro zobrazení v toastu či snackbaru.

### Automatická perzistence:
Při každé významné hráčské akci (nákup vlaku, přejmenování, podepsání smlouvy, vyhodnocení kola) je volána privátní metoda `persist()`, která asynchronně nebo okamžitě provede serializaci do `GameRepository`.

---

## 4. Datová vrstva a perzistence (`GameRepository`)

Aplikace ukládá postup do privátních `SharedPreferences` s klíčem `"dopravce_game_prefs"` ve formátu strukturovaného **JSON**.

### Ukládané entity:
- Základní stav firmy: název, hotovost v pokladně, zásoby paliva a energie, pytle kávy, reputace a spokojenost
- Stav úředních povolení: `hasSafetyCertificate`, `hasTransportLicense`
- Kolekce vlastněných vozidel: specifikace, stav opotřebení, nájezd v km, instalované ETCS/Wi-Fi, připojené vozy, vlastní jméno
- Aktivní smlouvy na linky: ID trati, přiřazené soupravy a personál, zbývající kola smlouvy
- Zaměstnanci: strojvedoucí s licencí a zkušenostmi, vlakvedoucí a průvodčí
- Nabídka bazaru: generovaná dynamicky s každým kolem
- Bankovní úvěry: výše jistiny, zbývající splátky a úroky
- Odemčené trofeje: množina ID získaných ocenění
- Síň slávy: pole dokončených her s dosaženým skóre, tržbami a přepravenými cestujícími

---

## 5. Google Play Hry a bezpečný offline režim

Systém úspěchů a žebříčků je zapouzdřen ve třídě `PlayGamesManager`:
- **Safe Fallback**: V prostředí emulátoru nebo na zařízeních bez Google Play Services aplikace automaticky detekuje nedostupnost služeb a přepne se do bezpečného lokálního režimu (Local-Only Mode).
- **Prevence Binder selhání**: Inicializace neblokuje hlavní UI vlákno a nezpůsobuje pád na `FAILED BINDER TRANSACTION`.
- Hráč má plný přístup ke všem trofejím a síni slávy i bez připojení k internetu či přihlášení k účtu Google.
