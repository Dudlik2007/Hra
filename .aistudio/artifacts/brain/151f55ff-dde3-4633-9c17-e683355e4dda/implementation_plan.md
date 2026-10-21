# Systém železničních linek (S / R / Ex) a oprava vizuálních prvků

Tento plán řeší kompletní rozšíření katalogu linek z dodaných podkladů (CSV a PDF specifikací), zavedení nového systému organizace, filtrování a soutěžení linek dle kategorií (příměstské S, rychlíky R, dálkové expresy Ex) a opravu zobrazení štítku u zkoušky licence strojvedoucího.

---

### Uživatelské volby a potvrzená rozhodnutí

> [!IMPORTANT]
> Na základě vašich odpovědí v úvodním dotazníku jsou potvrzeny následující klíčové parametry:

- **Členění a filtrace linek:** Kategorie **S (příměstské a regionální)**, **R (vnitrostátní rychlíky)** a **Ex (dálkové a mezistátní expresy)** s přepínacími záložkami / filtry a vyhledáváním dle měst a čísel.
- **Dostupnost linek:** **Všechny linky jsou ihned k dispozici** v nabídce soutěží s transparentně vyznačenou náročností (požadavky na počet vlaků, trakci, ETCS, kapacitu a licence), takže hráč má plnou volnost volby strategie od prvního kola.
- **Oprava modrého štítku zkoušky D1 (screenshot 1):** Štítek „Návěsti a zabezpečení“ bude přesunut na **samostatný řádek přímo pod nadpis zkoušky** jako kompaktní, elegantní informační badge, aby se již nikdy nesmršťoval do úzkého svislého sloupce.

---

## 1. Přehled a koncept systému linek

Rozšíříme herní svět ze stávajících 6 základních tras na ucelenou síť českých železničních linek:
1. **Příměstské a regionální linky S (S1 až S99):** Linky systému PID a regionálních spojů (např. S1 Praha–Kolín, S2 Masarykovo n.–Kolín, S4 Kralupy–Hněvice, S8 Pacifik, S50/S57/S58 Rakovnicko, S60 Beroun–Blatná atd.). Typické kratšími vzdálenostmi, motorovou i elektrickou trakcí a důrazem na frekvenci a příměstskou obsluhu.
2. **Rychlíky R (R8 až R29):** Páteřní dálkové relace objednávané ministerstvem dopravy (např. R9 Praha–Brno přes Havlíčkův Brod, R16 Berounka, R17 Lužnice, R24 Praha–Rakovník).
3. **Expresy Ex (Ex1 až Ex7):** Špičkové dálkové koridorové linky (Ex1 Ostravan/Valašsko, Ex2 Valašský expres, Ex3 Vindobona/Metropolitan, Ex6 Západní expres, Ex7 Jižní expres). Vyžadují vysokou kapacitu, 1. třídu, jídelní vozy/minibar, elektrickou trakci a zabezpečovač ETCS.

---

## 2. Uživatelské rozhraní a vizuální design (UX / UI)

### A. Oprava licenčního formuláře Drážního úřadu (Screenshot 1)
- V `DriverLicenseDialog.kt` nahradíme stísněný horizontální `Row(SpaceBetween)` za přehledné svislé uspořádání:
  - Nadpis: `3. Zkouška z předpisu SŽ D1 (3 otázky)`
  - Podnadpisový řádek: jemný, zaoblený štítek `Návěsti a zabezpečovací technika` s ikonou certifikace a dostatkem prostoru pro jednořádkový text.
  - V testu i po odpovědích zůstane rozvržení čisté, stabilní a responzivní na libovolné šířce displeje.

### B. Obrazovka Nabídka linek a soutěží (RoutesScreen)
- **Segmentované záložky kategorií (TabRow / FilterChips):**
  - **Všechny linky** (kompletní přehled)
  - **Linky S** (Příměstské, modrý akcent)
  - **Linky R** (Rychlíky, zelený akcent)
  - **Linky Ex** (Expresy, zlatý/oranžový akcent)
- **Vyhledávací lišta (SearchBar / TextField):** Rychlé filtrování podle stanic (např. „Rakovník“, „Kolín“, „Ostrava“) nebo kódu linky („S1“, „Ex1“).
- **Informační karta linky dle parametrů ze zadávacího listu (PDF):**
  - Kód a celá trasa linky s mezilehlými stanicemi.
  - Značka trakce: ⚡ Elektrická trať / ⛽ Motorová trať / ⚡⛽ Obojí.
  - Vlkm na spoj a celková délka trasy.
  - Nároky na flotilu: Minimální počet jednotek (např. min. 1 u S, min. 4 u Ex).
  - Výbava a standardy: Klimatizace, ETCS, místa pro kola, 1. třída, catering (jídelní vůz / minibar).
  - Finanční parametry: Cena za dopravní cestu Správy železnic (Kč/tuna), dotace za vlkm, výdělečnost jízdného za cestujícího a bonus za 100% splnění požadavků (až 1 000 000 Kč).

---

## 3. Herní mechanika a systém smluv

1. **Podpis a vysoutěžení smlouvy:**
   - Hráč si může vybrat jakoukoli otevřenou linku z nabídky.
   - Před podpisem systém zkontroluje nebo upozorní na požadavky (např. pokud hráč nemá elektrickou soupravu na elektrifikovanou trať, bude čelit pokutě za nevyužití troleje dle podmínek PDF).
2. **Plnění požadavků v herním kole:**
   - **Správná trakce:** Při nasazení dieselu pod dráty se započítává pokuta za nevyužití elektrifikace.
   - **ETCS a komfort:** Vybavenost klimatizací a ETCS přináší vyšší spokojenost a bonusy.
   - **Kapacita a 1. třída:** U expresů se vyhodnocuje přítomnost 1. třídy a restauračního vozu / minibaru.
   - **Finanční vyúčtování:** Započítání poplatku za dopravní cestu SŽ (dle tunové sazby z CSV/PDF), tržeb a krajských dotací.

---

## 4. Technická architektura a datový model

```
┌────────────────────────────────────────────────────────┐
│                   RouteCatalog.kt                      │
│  - S-Lines (S1..S99) from CSV/PDF                      │
│  - R-Lines (R8..R29) from CSV                          │
│  - Ex-Lines (Ex1..Ex7) from CSV/PDF                    │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼
┌────────────────────────────────────────────────────────┐
│              RailwayRoute (rozšířený model)            │
│  - category: RouteCategory (S, R, EX)                  │
│  - minTrains / maxTrains                               │
│  - requiresEtcs: Boolean                               │
│  - requiresAirCondition: Boolean                       │
│  - minFirstClassSeats: Int                             │
│  - cateringRequired: CateringType (NONE, MINIBAR, REST)│
│  - szTrackCostPerTon: Double                           │
│  - completionBonus: Long                               │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼
┌────────────────────────────────────────────────────────┐
│                  UI & State Management                 │
│  - RoutesScreen: Filter by Category, Search, Details   │
│  - GameViewModel: Tender bidding, validation & scoring │
│  - DriverLicenseDialog: Repositioned badge             │
└──────────────────────────┬─────────────────────────────┘
```

---

## 5. Plán kroků realizace

1. **Krok 1: Úprava zobrazení štítku v `DriverLicenseDialog.kt`**
   - Přemístit modrý rámeček na samostatný řádek pod nadpis, nastavit responzivní šířku a polstrování.
2. **Krok 2: Rozšíření datových tříd `RailwayRoute.kt`**
   - Přidat `RouteCategory` enum (`S`, `R`, `EX`).
   - Přidat specifické parametry z PDF (minimální/maximální počet vlaků, ETCS, klimatizace, catering, sazba za tunu SŽ, bonus).
3. **Krok 3: Vygenerování a začlenění kompletního katalogu linek**
   - Přidat do `RouteCatalog` všechny linky ze souboru `linky_hra_7725ffc6.csv` a detailní parametry z `linky_hra_5ddefe26.pdf`.
4. **Krok 4: Přepracování `RoutesScreen.kt`**
   - Vytvořit kategorii přepínačů (S / R / Ex), vyhledávání a rozšířenou kartu smlouvy se zobrazením bonusů, požadavků a detailů trasy.
5. **Krok 5: Aktualizace vyhodnocení v `GameViewModel.kt`**
   - Výpočet poplatků a bonusů za splnění všech požadavků dle nového zadání.
6. **Krok 6: Ověření kompilace a funkčnosti aplikace**
   - Sestavení aplikace nástrojem `compile_applet` a kontrola bezchybného běhu.
