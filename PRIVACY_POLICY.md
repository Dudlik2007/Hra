# Zásady ochrany soukromí (Privacy Policy)

**Aplikace:** Dopravce (Dopravce v osobní dopravě)  
**Identifikátor aplikace (Application ID):** `com.aistudio.dopravce.xkpzwa`  
**Datum účinnosti:** 24. října 2026  
**Verze:** 6.0  

---

Tyto Zásady ochrany soukromí popisují, jakým způsobem mobilní aplikace **Dopravce** (dále jen „Aplikace“) nakládá s vašimi údaji. Ochrana vašeho soukromí a osobních údajů je pro nás naprostou prioritou. 

Stručné shrnutí: **Aplikace neshromažďuje, neprodává ani nesdílí se třetími stranami žádné vaše osobní údaje.** Hra běží primárně lokálně na vašem zařízení s volitelnou možností synchronizace herních úspěchů prostřednictvím Google Play Games Services.

---

## 1. Správce a provozovatel aplikace
- **Název aplikace:** Dopravce (Dopravce v osobní dopravě)
- **Balíček (Package Name):** `com.aistudio.dopravce.xkpzwa`
- **Typ aplikace:** Strategická a manažerská železniční hra pro operační systém Android
- **Kontakt pro dotazy:** info@dopravce-app.cz (nebo kontaktní formulář na stránce aplikace v obchodě Google Play)

---

## 2. Jaké údaje aplikace shromažďuje
Aplikace je navržena podle principu minimalizace dat a ochrany soukromí již od návrhu (*Privacy by Design*):

1. **Žádné osobní identifikační údaje:**  
   Aplikace nevyžaduje registraci u provozovatele aplikace. Neshromažďujeme vaše jméno, příjmení, e-mailovou adresu, telefonní číslo, rodné číslo ani žádné jiné soukromé identifikační údaje.

2. **Žádné lokalizační údaje:**  
   Aplikace nepřistupuje ke geografické poloze vašeho zařízení (GPS, Wi-Fi lokalizace, mobilní sítě). Všechny železniční trasy a stanice uvedené ve hře (např. linky S, R, Ex v ČR) jsou výhradně fiktivní herní databází a nemají vazbu na vaši reálnou polohu.

3. **Žádný přístup k citlivým funkcím zařízení:**  
   Aplikace nepřistupuje k fotoaparátu, mikrofonu, kontaktům, kalendáři, SMS zprávám ani k fotografiím a multimédiím v úložišti.

4. **Žádné sledovací identifikátory:**  
   Aplikace neshromažďuje IMEI, Android ID, MAC adresu, reklamní ID (Advertising ID) ani jiné jedinečné identifikátory pro účely sledování chování uživatele či profilování.

---

## 3. Herní data a lokální ukládání (Local Storage)
Veškerá herní data – stav virtuální železniční společnosti, název dopravce, pořízené motorové vozy a soupravy, zaměstnaní strojvedoucí a vlakové čety, stav financí a odemčené úspěchy:

- jsou uložena **výhradně lokálně ve vašem zařízení** v zabezpečené interní databázi aplikace (Room / SQLite);
- **nejsou přenášena** na žádné servery vývojáře;
- jsou chráněna standardním sandboxovým zabezpečením operačního systému Android, které zabraňuje jiným aplikacím v přístupu k těmto datům.

---

## 4. Služby Google Play Games (volitelná integrace)
Aplikace integruje oficiální knihovnu **Google Play Games Services v2** (`com.google.android.gms:play-services-games-v2`), která hráčům umožňuje:
- Odemykat a synchronizovat herní úspěchy (trofeje a achievementy) napříč zařízeními spojenými s jejich herním profilem Google Play.
- Zobrazovat oficiální přehled achievementů v rozhraní Google Play Games.

**Podmínky zpracování u Google Play Games:**
- Přihlášení do Google Play Games je zcela **dobrovolné**. Pokud hráč není přihlášen, hra funguje 100% offline a achievementy se ukládají lokálně.
- Autentizace, správa herního profilu a ukládání trofejí probíhá na serverech společnosti Google LLC v souladu s [Zásadami ochrany soukromí společnosti Google](https://policies.google.com/privacy).
- Vývojář aplikace **nemá přístup** k vašemu heslu, e-mailu ani platebním údajům spojeným s Google účtem.

---

## 5. Oprávnění aplikace (Android Permissions)
Aplikace požaduje pouze základní technická oprávnění nezbytná pro běh aplikace na platformě Android. **Nevyžaduje žádná nebezpečná (tzv. Dangerous Runtime) oprávnění.** 

V manifestu aplikace nejsou deklarována ani vyžadována oprávnění pro:
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (Poloha)
- `CAMERA` (Fotoaparát)
- `RECORD_AUDIO` (Mikrofon)
- `READ_CONTACTS` (Kontakty)
- `READ_EXTERNAL_STORAGE` / `READ_MEDIA_*` (Přístup k médiím a souborům)

---

## 6. Reklamy a monetizace
1. **Žádné reklamy (Ad-Free):** Aplikace neobsahuje žádné reklamní systémy, bannery ani videoreklamy třetích stran (např. Google AdMob, Unity Ads, Facebook Audience Network).
2. **Žádné sledovací analytické nástroje:** Aplikace nepoužívá profilovací nástroje ani sledovací pixely pro sledování vašeho chování napříč aplikacemi.

---

## 7. Ochrana soukromí dětí (Children's Privacy / COPPA & GDPR)
Aplikace je vhodná a bezpečná pro uživatele všech věkových kategorií, včetně dětí. V souladu se zákonem o ochraně soukromí dětí na internetu (COPPA) a nařízením GDPR:
- Vědomě neshromažďujeme žádné osobní údaje od dětí mladších 13 (respektive 16) let.
- Pokud jste rodič nebo zákonný zástupce a máte jakékoliv dotazy ohledně aplikace, můžete nás kdykoliv kontaktovat.

---

## 8. Práva uživatelů podle GDPR a výmaz dat
Podle Obecného nařízení o ochraně osobních údajů (GDPR) mají uživatelé právo na přístup k údajům, jejich opravu, přenositelnost a výmaz.

Jelikož vývojář Aplikace neshromažďuje ani neuchovává žádné osobní údaje na svých serverech, plná kontrola nad herními daty spočívá výhradně ve vašich rukou:
- **Okamžitý výmaz všech herních dat:** Kdykoliv můžete smazat veškerá herní data přímo v aplikaci restartem hry, vymazáním dat aplikace v nastavení systému Android (*Nastavení → Aplikace → Dopravce → Úložiště → Vymazat data*) nebo prostým odinstalováním aplikace ze zařízení.
- **Správa Google Play Games:** Data spojená s vaším Google Play herním profilem můžete kdykoliv spravovat nebo smazat v aplikaci *Hry Google Play* na svém zařízení.

---

## 9. Zabezpečení dat
Lokální data hry jsou zabezpečena v souladu s osvědčenými postupy platformy Android. Aplikace nepoužívá nezabezpečenou síťovou komunikaci ani dynamické načítání externího spustitelného kódu.

---

## 10. Změny těchto zásad ochrany soukromí
Vyhrazujeme si právo tyto Zásady ochrany soukromí příležitostně aktualizovat (například při vydání nové verze aplikace nebo změně legislativy). Datum poslední aktualizace bude vždy uvedeno v záhlaví tohoto dokumentu.

---

## 11. Kontakt
Máte-li jakékoli dotazy, připomínky nebo žádosti týkající se těchto Zásad ochrany soukromí, kontaktujte nás prostřednictvím:
- **E-mail:** `privacy@dopravce-app.cz`
- **Google Play:** Sekce kontaktních informací vývojáře na stránce aplikace v obchodě Google Play

---
*Dokument byl vytvořen a zkontrolován v souladu s požadavky zásad pro vývojáře Google Play (Developer Program Policy).*
