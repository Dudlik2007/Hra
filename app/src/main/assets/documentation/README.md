# Dopravce – Komplexní dokumentace aplikace a železničního simulátoru

Vítejte v oficiální technické a herní dokumentaci mobilní hry **Dopravce** (Czech Railway Tycoon & Simulator).

Tato dokumentace slouží jako ucelený průvodce pro vývojáře, hráče, testery i správce obsahu. Popisuje architekturu zdrojového kódu, veškeré implementované herní mechaniky, matematické a ekonomické modely, pravidla železničního provozu v České republice a postupy pro další rozvoj aplikace.

---

## 🗂 Obsah dokumentace

Dokumentace je rozdělena do 7 detailních kapitol:

1. [**01. Architektura a technologie**](01_ARCHITEKTURA_A_TECHNOLOGIE.md)
   - Architektonický vzor MVVM (Model-View-ViewModel)
   - Uživatelské rozhraní v Jetpack Compose a Material Design 3
   - Správa reaktivního stavu pomocí Kotlin Coroutines a StateFlow
   - Perzistence herních dat a síně slávy (GameRepository & JSON)
   - Integrace Google Play Games a bezpečný offline režim

2. [**02. Herní mechaniky a ekonomika**](02_HERNI_MECHANIKY_A_EKONOMIKA.md)
   - Herní cyklus (Kolo jako provozní blok)
   - Finanční toky: tržby z jízdného, dotace krajů/MDČR, poplatky Správě železnic
   - Trakční energie: nákup nafty a elektřiny, výpočet spotřeby a validace před startem
   - Běžná údržba, revize a opotřebení souprav (technické poruchy)
   - Bankovní úvěry, doplňkové palubní služby a náhodné události

3. [**03. Vozový park a skládání souprav**](03_VOZOVY_PARK_A_SOUPRAVY.md)
   - Katalog hnacích vozidel (řady 810, 814, 844, 754 Brejlovec, 749 Bardotka, 163 Peršing, 383 Vectron)
   - Osobní a přípojné vozy (Btax, Bdmtee, Bmz)
   - Pravidla řazení vlaků: spojování lokomotiv a vozů v depu
   - Modernizace a zabezpečení: instalace palubního ETCS a Wi-Fi
   - Bazar ojetých vozidel a prodej nadbytečného parku

4. [**04. Linky, tratě a soutěže**](04_LINKY_A_TRATE.md)
   - Regionální a dálková síť: příměstské (S), rychlíky (R) a expresy (Ex)
   - Parametry linek: délka trati, denní obraty, traťová rychlost a trakce
   - Výběrová řízení krajů: požadavky na kapacitu, nízkopodlažnost a ETCS
   - Smluvní podmínky, penalizace za nevypravení spojů a odměny za přesnost

5. [**05. Drážní úřad a personál**](05_DRAZNI_URAD_A_PERSONAL.md)
   - Prolog hry (Kolo 0): návštěva Drážního úřadu v Praze
   - Dialogový strom s radou Ing. Jaroslavem Votrubou
   - Interaktivní zkouška ze železničního předpisu D1 (návěsti SŽ)
   - Získání JOB (Jednotné osvědčení o bezpečnosti) a Licence dopravce
   - Správa zaměstnanců: strojvedoucí, vlakvedoucí a průvodčí
   - Pravidla povinného obsazení spojů posádkou dle velikosti soupravy

6. [**06. Trofeje, žebříčky a hodnocení**](06_TROFEJE_A_ZEBRICKY.md)
   - Systém odemykání herních úspěchů (Achievements)
   - Kategorie úspěchů a jejich vliv na spokojenost cestujících
   - Síň slávy (Hall of Fame) a lokální ukládání rekordů
   - Výpočet celkového bodového skóre dopravce

7. [**07. Příručka vývojáře**](07_PRIRUCKA_VYVOJARE.md)
   - Struktura projektu v Android Studio / Gradle
   - Spouštění automatických testů (Robolectric a Unit testy)
   - Návod na přidání nového typu vlaku nebo nové linky
   - Práce s grafickými assety (trains BMP soubory) a lokalizací

---

## 🚀 Rychlý přehled projektu

- **Platforma**: Android 8.0+ (API 26+)
- **Jazyk**: Kotlin 2.0+
- **UI Framework**: Jetpack Compose (Material Design 3 Dark Railroad Theme)
- **Architektura**: Single-Activity, MVVM, Unidirectional Data Flow (UDF)
- **Stav**: Plně funkční offline simulátor s možností nekonečného režimu (Endless Mode)
