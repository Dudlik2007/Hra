# Vyřešení upozornění Google Play Console: R8 ProGuard a nativní ladicí symboly

Tento plán detailně popisuje konfiguraci produkčního sestavení (release build) aplikace **Dopravce**, která plně vyřeší dvě informační upozornění v Google Play Console: chybějící deobfuskační soubor (R8/ProGuard) a chybějící ladicí symboly pro nativní knihovny.

---

## Uživatelská rozhodnutí a potvrzení

V 1. fázi byla potvrzena následující rozhodnutí:

- **Optimalizace R8 / ProGuard:** **Zapnout** – v release variantě bude aktivován R8 kompilátor (`isMinifyEnabled = true`), čímž se aplikace zmenší, zrychlí a automaticky vygeneruje deobfuskační soubor `mapping.txt`, který je součástí výsledného App Bundle (.aab).
- **Ladicí symboly pro nativní kód:** **Přidat** – do `buildTypes.release` bude přidána konfigurace `ndk { debugSymbolLevel = "SYMBOL_TABLE" }`, která do App Bundle automaticky zabalí tabulku symbolů pro přibalené C/C++ knihovny (např. SQLite z Android Room).

---

## 1. Přehled a hlavní koncept

### Co novinka přináší
1. **Splnění doporučení Google Play Console:**
   - Obě žlutá upozornění na Play Console pro App Bundle verze 2 zmizí u všech budoucích verzí.
   - Google Play bude moci v sekci *Statistiky selhání a chyb ANR* přehledně deobfuskovat případné pády až na konkrétní řádek zdrojového kódu.
2. **Optimalizace a ochrana kódu:**
   - Odstranění nepoužívaného kódu a zmenšení velikosti výsledného APK/AAB balíčku (Code Shrinking & Resource Optimization).
   - Základní ochrana obchodního a herního kódu před dekompilací.
3. **Stabilita za běhu (Zero-Crash Guarantee):**
   - Přidání přesných ProGuard pravidel pro Room Database entity, herní modely a Moshi serializátory, aby R8 neodstranil reflexní metody a databázové anotace.

---

## 2. Uživatelský zážitek a vizuální design (UX & UI)

Tato změna je čistě infrastrukturní a systémová v rámci Gradle a ProGuardu:
- **Žádné vizuální změny v aplikaci:** Všechny obrazovky (Dispečink, Depo, Linky, Čety, Finance, Úřad, Žebříček) zůstávají vizuálně i funkčně identické.
- **Rychlejší spouštění:** Zmenšení výsledného DEX souboru vede k rychlejšímu startu aplikace na zařízeních uživatelů.

---

## 3. Klíčová produktová rozhodnutí a architektura

### Rozhodnutí 1: Aktivace R8 s bezpečnými ProGuard pravidly
- **Zvolený přístup:** Nastavit `isMinifyEnabled = true` a `isShrinkResources = false` v `buildTypes.release`.
- **Důvod:** R8 je moderní optimalizátor integrovaný přímo v Android Gradle Pluginu. Aby však neporušil reflexi v Room databázi nebo Moshi JSON serializaci, do `proguard-rules.pro` přidáme pravidla `-keep` pro datové modely v `com.example.dopravce.model.**` a `com.example.dopravce.data.**`.

### Rozhodnutí 2: Nativní symboly úrovně `SYMBOL_TABLE`
- **Zvolený přístup:** Použít `ndk { debugSymbolLevel = "SYMBOL_TABLE" }`.
- **Důvod:** Úroveň `SYMBOL_TABLE` je Googlem doporučený standard pro aplikace bez vlastního NDK C++ kódu (obsahující pouze third-party nativní knihovny z Room/SQLite). Nepřidává desítky megabajtů zbytečných plných ladicích informací, ale plně uspokojí požadavek Google Play Console.

---

## 4. Technická architektura a datová strategie

### Schéma toku sestavení App Bundle

```
┌────────────────────────────────────────────────────────┐
│               Android Gradle Plugin (AGP)              │
├───────────────────────────┬────────────────────────────┤
│       Kotlin & KSP        │     Nativní knihovny       │
│  (Room, Moshi, Compose)   │   (libsqlite.so v AAR)     │
└─────────────┬─────────────┴──────────────┬─────────────┘
              │                            │
              ▼                            ▼
┌───────────────────────────┐┌───────────────────────────┐
│     R8 / ProGuard         ││   NDK Symbol Table Task   │
│  • isMinifyEnabled = true ││  • debugSymbolLevel =     │
│  • proguard-rules.pro     ││    "SYMBOL_TABLE"         │
└─────────────┬─────────────┘└─────────────┬─────────────┘
              │                            │
              ▼                            ▼
┌────────────────────────────────────────────────────────┐
│             Android App Bundle (.aab)                  │
│  ├── base/dex/classes.dex (optimalizovaný kód)        │
│  ├── BUNDLE-METADATA/com.android.tools.build.obfuscation│
│  │   └── mapping.txt (deobfuskační soubor)            │
│  └── BUNDLE-METADATA/com.android.tools.build.debugsymbols│
│      └── armeabi-v7a, arm64-v8a (nativní symboly)      │
└────────────────────────────────────────────────────────┘
```

### Konfigurace souborů

1. **`app/build.gradle.kts`**:
   - V `buildTypes.release`:
     ```kotlin
     release {
       isCrunchPngs = false
       isMinifyEnabled = true
       proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
       signingConfig = signingConfigs.getByName("release")
       ndk {
         debugSymbolLevel = "SYMBOL_TABLE"
       }
     }
     ```
2. **`app/proguard-rules.pro`**:
   - Zachování anotací a Room entit:
     ```proguard
     -keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
     -keep class com.example.dopravce.model.** { *; }
     -keep class com.example.dopravce.data.** { *; }
     -keep class com.example.dopravce.story.** { *; }
     -dontwarn javax.annotation.**
     ```

### Plán ověření
- Spuštění `compile_applet` pro ověření bezchybného sestavení.
- Spuštění testů `gradle :app:testDebugUnitTest` k ověření, že herní logika a databáze fungují na 100 %.
