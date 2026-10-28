# 05. Drážní úřad a personál

Železnice je vysoce regulované odvětví. Hra **Dopravce** klade důraz na legislativní procesy a bezpečný provoz v souladu se zákony České republiky.

---

## 1. Kolo 0: Návštěva Drážního úřadu

Každá nová hra začíná na **Drážním úřadě ČR** v Praze (Wilsonova ulice). Hráč nemá žádná přidělená vozidla ani linky a disponuje startovním kapitálem **1 500 000 Kč** a 5 pytli výběrové zrnkové kávy.

### A. Jednání s radou Ing. Jaroslavem Votrubou
V interaktivním dialogu hráč postupně plní zákonné náležitosti:
1. **Podání žádosti o JOB**: Vyplnění formuláře Jednotného osvědčení o bezpečnosti (JOB) podle evropské směrnice (EU) 2016/798.
2. **Správní lhůta**: Žádost vyžaduje schválení (možnost vyčkat úřední lhůtu nebo nabídnout kvalitní kávu pro urychlení spisu).
3. **Zkouška z předpisu SŽ D1**: Stěžejní prověrka znalostí železničních návěstí.
4. **Vydání Licence k provozování drážní dopravy**: Po složení zkoušky a doložení finanční způsobilosti je dopravci vystavena licence dle zákona o dráhách č. 266/1994 Sb.

### B. Otázky ze zkoušky předpisu D1 (`D1QuestionBank`)
Hráč musí prokázat znalost klíčových návěstí české železniční sítě:
- **Výstraha** (jedno žluté světlo): Očekávejte návěst Stůj na následujícím hlavním návěstidle.
- **Volno** (jedno zelené světlo): Jízda nejvyšší dovolenou rychlostí.
- **Očekávejte 40 km/h** (žluté kmitavé světlo): Na příštím návěstidle bude povolena rychlost max. 40 km/h.
- **Rychlost 40 km/h a volno** (žluté světlo dole, zelené nahoře): Jízda přes výhybky 40 km/h, na dalším návěstidle Volno.
- **Přivolávací návěst** (bílé kmitavé světlo pod červeným): Povolení k jízdě se sníženou rychlostí kolem návěstidla zakazujícího jízdu.

---

## 2. Správa personálu (`PersonnelScreen`)

Žádný vlak nesmí vyjet na trať bez kvalifikované posádky. Personál se dělí do tří klíčových rolí:

### A. Strojvedoucí (`TrainDriver`)
- **Požadavky**: Platná licence strojvedoucího (Drážní úřad), zdravotní a psychologická způsobilost, znalost tratě.
- **Mzda**: 38 000 Kč za jedno herní kolo.
- **Zkušenosti**: S každým odjetým kolem roste praxe, což snižuje spotřebu paliva a eliminuje riziko chyb při jízdě.
- **Pravidlo 1:1**: Každá aktivní hnací jednotka nebo lokomotiva musí mít přiřazena svého strojvedoucího. Bez strojvedoucího je vlak **odstaven z provozu** a spoj je zrušen s penalizací.

### B. Vlakvedoucí (`ConductorRole.VLAKVEDOUCI`)
- **Požadavky**: Zkouška dopravních předpisů, řízení vlakového doprovodu, odpovědnost za bezpečnost cestujících ve vlaku.
- **Mzda**: 32 000 Kč za jedno herní kolo.
- **Povinnost**: Každá souprava o 2 a více vozech musí mít vlakvedoucího.

### C. Průvodčí (`ConductorRole.PRUVODCI`)
- **Požadavky**: Odbavení cestujících, kontrola jízdních dokladů, řešení mimořádností v oddílech.
- **Mzda**: 26 000 Kč za jedno herní kolo.
- **Povinnost**: U velkých a patrových souprav (např. CityElefant nebo 4+ vozy Bdmtee) vyžadují bezpečnostní předpisy kromě vlakvedoucího také 1–2 průvodčí.

---

## 3. Vyhodnocení posádky (`CrewRules.evaluateCrew`)

Před odjezdem vlaku systém provede kontrolu:
- **Dostatečný personál**: Všechny spoje proběhnou včas a tržby jsou vybrány na 100 %.
- **Chybějící průvodčí na velké soupravě**: Černí pasažéři a stížnosti cestujících snižují tržby z jízdného o 15–30 %.
- **Chybějící strojvedoucí**: **Kritický stav**. Souprava zůstává stát v depu. Spoj není vypraven, Správa železnic a objednavatel udělují tvrdou finanční pokutu za zrušený spoj a reputace dopravce prudce klesá.
