# Zásady ochrany soukromí (Privacy Policy)

**Aplikace:** Dopravce (Dopravce v osobní dopravě)  
**Identifikátor aplikace (Application ID):** `com.aistudio.dopravce.xkpzwa`  
**Datum poslední aktualizace:** 19. listopadu 2026  
**Verze:** 15.0  

---

Tyto Zásady ochrany soukromí srozumitelně popisují, jakým způsobem mobilní hra **Dopravce** (dále jen „Aplikace“) nakládá s daty. Ochrana vašeho soukromí je naší prioritou a aplikace je postavena na principu minimalizace dat (*Privacy by Design*).

Stručné shrnutí: **Vývojář neshromažďuje, neukládá na vlastní servery ani neprodává žádné vaše osobní údaje. Herní postup se ukládá lokálně v zařízení. Síťová komunikace přes systémové služby Google Play probíhá pouze při využití volitelných Služeb Her Google Play nebo kontroly aktualizací v Obchodě Google Play.**

---

## 1. Správce a kontakt
- **Název aplikace:** Dopravce (Dopravce v osobní dopravě)
- **Balíček (Package Name):** `com.aistudio.dopravce.xkpzwa`
- **Typ aplikace:** Železniční manažerská a strategická hra pro systém Android (herní režim funguje plně lokálně bez nutnosti připojení k internetu)
- **Kontakt pro dotazy k ochraně soukromí:** `minibrzda@googlegroups.com` (nebo kontaktní formulář na stránce aplikace v obchodě Google Play)

---

## 2. Jaké údaje aplikace zpracovává a kde je ukládá

1. **Žádná vlastní registrace ani sběr osobních údajů vývojářem:**  
   Aplikace nevyžaduje registraci u vývojáře ani zadávání e-mailu, telefonního čísla, hesla či reálného jména. Vývojář neprovozuje žádný vlastní backendový server ani vlastní databázi hráčů.

2. **Název dopravní společnosti (doporučení pro hráče):**  
   Při založení nového dopravce zadává hráč název společnosti jako volný text. Doporučujeme používat fiktivní, smyšlený herní název (např. *RegioBohemia s.r.o.*) a nezadávat do názvu své reálné jméno, příjmení ani jiné osobní či kontaktní údaje.

3. **Herní postup, historie verzí a lokální úložiště (`SharedPreferences`):**  
   Veškerý herní postup (název dopravce, stav pokladny a financí, soupravy a lokomotivy, zaměstnanci, licence, tratě, herní statistiky, odemčené úspěchy a Síň slávy v souboru `dopravce_game_prefs`) i lokální historie nainstalovaných verzí aplikace a odložení upozornění na aktualizaci (`dopravce_version_prefs`) se ukládají **výhradně lokálně ve vašem zařízení** prostřednictvím systémového úložiště `SharedPreferences`.

4. **Systémové zálohování operačním systémem Android:**  
   V závislosti na nastavení vašeho zařízení a vašeho účtu Google v systému Android může operační systém zahrnout data aplikace (soubory `SharedPreferences`) do své automatické systémové zálohy zařízení (Android Auto Backup) či systémového přenosu dat do nového telefonu. Toto zálohování zajišťuje a řídí přímo operační systém Android podle vašeho nastavení, nikoliv servery vývojáře.

5. **Žádné údaje o reálné poloze (GPS):**  
   Aplikace nepřistupuje ke geografické poloze vašeho zařízení (GPS, Wi-Fi ani BTS). Všechny železniční linky a stanice ve hře (ČR) jsou součástí fiktivního herního katalogu.

6. **Žádný přístup k citlivým senzorům a médiím:**  
   Aplikace nepřistupuje k fotoaparátu, mikrofonu, kontaktům, kalendáři, SMS zprávám ani fotografiím či multimédiím v úložišti.

7. **Žádné reklamní sledovací identifikátory:**  
   Aplikace nesbírá reklamní ID (Google Advertising ID / GAID), IMEI, MAC adresu ani jiné identifikátory pro reklamní profilování či sledování uživatelů napříč aplikacemi.

---

## 3. Služby Her Google Play (Google Play Games Services v2)

Aplikace integruje **Google Play Games Services v2** (projekt č. `893684509185`) pro volitelné propojení herních úspěchů:

- **Dobrovolné přihlášení:** Hru i všech 28 herních úspěchů můžete hrát plně lokálně bez přihlášení ke Google Play Hrám.
- **Zpracovávaná data při přihlášení:** Pokud se ke službě Google Play Hry přihlásíte (nebo jste v zařízení automaticky přihlášeni herním účtem Google), zpracovává sada SDK Google Play Her prostřednictvím Služeb Google Play (`com.google.android.gms`):
  - stav ověření účtu Google Play Her,
  - veřejnou herní přezdívku hráče (`displayName`), která se zobrazuje pouze v uživatelském rozhraní aplikace (nikam se vývojářem neukládá),
  - synchronizaci odemčených úspěchů a trofejí s vaším profilem Google Play Her.
- **Zásady třetí strany:** Zpracování údajů v rámci Služeb Her Google Play se řídí Zásadami ochrany soukromí společnosti Google (`https://policies.google.com/privacy`).

---

## 4. Kontrola aktualizací aplikace (Google Play In-App Updates)

Aplikace využívá oficiální knihovnu **Google Play In-App Updates**, která se prostřednictvím aplikace Obchod Google Play (`com.android.vending`) dotazuje na dostupnost novější verze hry a v případě souhlasu hráče umožňuje spuštění aktualizace. Vývojář při této kontrole nezískává žádné vaše osobní údaje; lokálně se v `SharedPreferences` (`dopravce_version_prefs`) uchovává pouze přehled verzí nainstalovaných na tomto zařízení a informace o případném odložení výzvy k aktualizaci.

---

## 5. Systémová oprávnění (Android Permissions)

Aplikace **nepožaduje žádná nebezpečná uživatelská oprávnění** (tzv. *Dangerous Runtime Permissions*) vyžadující potvrzení v systémovém dialogu Androidu (žádná poloha, fotoaparát, mikrofon, kontakty ani soubory/média) a v manifestu aplikace sama nedeklaruje ani přímé oprávnění `INTERNET`.

V manifestu jsou přítomny pouze:
- interní podpisové oprávnění `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` generované knihovnami AndroidX pro zabezpečení vnitřních komponent,
- deklarace dotazů na systémové balíčky `com.google.android.gms` (Služby Google Play) a `com.android.vending` (Obchod Google Play) nezbytné pro volitelné Služby Her Google Play a kontrolu aktualizací.

---

## 6. Reklamy a analytika

- **Zcela bez reklam:** Hra neobsahuje žádné reklamní systémy, bannery ani videoreklamy třetích stran.
- **Bez vlastní analytiky a sledování:** Hra neobsahuje žádné reklamní ani behaviorální analytické SDK sledující chování uživatelů napříč aplikacemi.
- **Bez vlastního crash reportingu:** Aplikace neodesílá hlášení o pádech na žádné externí servery vývojáře (případnou diagnostiku na úrovni systému Android či Obchodu Google Play řídí nastavení vašeho zařízení a účtu Google).

---

## 7. Ochrana soukromí dětí (COPPA a GDPR)

Hra je vhodná pro všechny věkové kategorie. Vývojář vědomě neshromažďuje ani nezpracovává osobní údaje dětí mladších 13 let (respektive 16 let dle příslušné legislativy). Propojení se službou Google Play Hry je zcela volitelné a u dětských či spravovaných účtů podléhá rodičovské kontrole a nastavení účtu Google (Family Link).

---

## 8. Správa dat: Zahájení nové hry vs. úplné odstranění dat

Jelikož se herní data nacházejí lokálně ve vašem zařízení, máte nad nimi plnou kontrolu:

1. **Zahájení nové hry v aplikaci:**  
   Volba „Nová hra“ v hlavním menu resetuje aktivní herní stav a uloženou pozici a zahájí novou kariéru od začátku. Pro zachování dlouhodobých výsledků ponechává historickou Síň slávy, historii nainstalovaných verzí a nastavení zobrazení hlavního menu.
2. **Úplné a trvalé odstranění veškerých lokálních dat aplikace:**  
   Chcete-li smazat úplně všechna lokální data aplikace (včetně Síně slávy, historie verzí a nastavení), můžete tak učinit kdykoliv v systémovém nastavení telefonu:  
   *Nastavení → Aplikace → Dopravce → Úložiště → Vymazat data (úložiště)*  
   nebo odinstalováním aplikace ze zařízení.
3. **Odstranění dat v profilu Google Play Her:**  
   Pokud jste se přihlásili ke službě Google Play Hry a chcete správu či smazání herního profilu a synchronizovaných úspěchů upravit, můžete tak učinit přímo v aplikaci **Hry Google Play** nebo v nastavení vašeho účtu Google.

---

## 9. Kontakt

Máte-li jakékoli dotazy nebo připomínky týkající se těchto Zásad ochrany soukromí, kontaktujte nás na adrese:
- **E-mail:** `minibrzda@googlegroups.com`
- **Google Play:** Stránka aplikace v obchodě Google Play (sekce Kontakt na vývojáře)
