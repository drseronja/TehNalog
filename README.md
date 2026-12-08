# TehNalog – evidencija tehničkih naloga i terenskih intervencija

Android aplikacija (Kotlin, Jetpack Compose, Room, Material 3) za servisere:
klijenti, nalozi sa statusima, fotografije, materijal, izvještaji, backup – **100 % offline**.

- Radi na **Android 7.0 i novijim** (minSdk 24, targetSdk 35).
- **Ne traži nijednu dozvolu** (ni internet, ni kameru, ni memoriju) → čista instalacija za Play Protect.
- Release APK je potpisan vlastitim ključem (`keystore/`), optimizovan (R8) i mali.

---

## NAČIN 1 – Gotov APK preko GitHuba (bez instalacije ičega)

1. Napravi besplatan nalog na **github.com** i prijavi se.
2. Gore desno **+ → New repository** → ime npr. `TehNalog` → izaberi **Private** → **Create repository**.
3. Na stranici novog repozitorija klikni **"uploading an existing file"**.
4. Raspakuj ZIP na računaru i **prevuci SAV sadržaj foldera `TehNalog`** (sve fajlove i foldere, uključujući `.github`) u prozor → **Commit changes**.
   - Ako se folder `.github` ne prebaci (skriveni folder), u Windowsu uključi *View → Hidden items* pa ga prevuci posebno.
5. Otvori karticu **Actions** → workflow **Build APK** se sam pokreće (ili klikni *Run workflow*).
6. Za 5–10 min pojavi se zelena kvačica ✔ → klikni na taj run → dolje **Artifacts → TehNalog-APK** → preuzme se ZIP sa **TehNalog.apk**.
7. Prebaci `TehNalog.apk` na telefon i instaliraj (vidi "Instalacija na telefon").

> Repozitorij drži **Private** – u njemu je ključ za potpisivanje aplikacije.

## NAČIN 2 – Android Studio

1. Instaliraj **Android Studio** (najnoviji) sa developer.android.com/studio.
2. **File → Open** → izaberi raspakovani folder `TehNalog` → sačekaj *Gradle Sync* (prvi put par minuta, treba internet).
3. Probno pokretanje: uključi telefon u USB (Developer options → USB debugging) i klikni zeleno ▶ **Run**.
4. Pravi APK: **Build → Build App Bundle(s) / APK(s) → Build APK(s)** za debug,
   ili u terminalu Android Studija: `gradlew assembleRelease`
   → fajl: `app/build/outputs/apk/release/app-release.apk` (potpisan ključem iz `keystore/`).

## Instalacija na telefon

1. Kopiraj APK na telefon (kabl, Viber/WhatsApp sebi, Google Drive, mail…).
2. Otvori APK → telefon pita za **"Instaliraj nepoznate aplikacije"** → dozvoli za aplikaciju iz koje otvaraš fajl (npr. Fajlovi / Chrome).
3. Ako Play Protect ponudi **"Skeniraj aplikaciju"** – klikni skeniraj; aplikacija nema dozvola niti mrežnog pristupa i prolazi provjeru. Upozorenje "nepoznat programer" je standardno za svaku aplikaciju koja nije sa Play Storea – izaberi **Ipak instaliraj**.
4. Nove verzije instaliraj preko stare – podaci ostaju (isti ključ za potpis).

> **Važno:** ne briši `keystore/tehnalog-release.jks` i `keystore.properties`. Bez njih se nova verzija ne može instalirati preko stare (morao bi brisati aplikaciju i podatke).

---

## Funkcionalnosti

- **Nalozi**: klijent, naslov, opis problema, šta je urađeno, tip (Podrška / Terenski rad / Reklamacija-Garancija / Pregled), kategorija (Video nadzor, Kontrola pristupa, Vatrodojava, Rampe, IT/Mreže, Ostalo), prioritet (Hitno / Normalno / Nisko), datumi kreiranja i završetka.
- **Statusi** "Nije počelo", "U toku", "Završeno" – promjena jednim dodirom sa liste (značka) ili velikim dugmadima u nalogu. "Završeno" automatski upisuje datum završetka.
- **Filteri i pretraga**: Sve / po statusu (sa brojem), tip, prioritet, kategorija; pretraga po klijentu, adresi, telefonu, opisu, materijalu, broju naloga – radi i bez kvačica (c = č/ć, dj = đ).
- **Klijenti**: dodavanje, izmjena, pretraga, brisanje, napomena o objektu, poziv i otvaranje adrese u mapama, istorija svih naloga. Novi klijent se može dodati direktno iz naloga.
- **Fotografije**: kamera ili galerija (više odjednom), pregled preko cijelog ekrana sa zumom, dijeljenje, brisanje. Slike se automatski smanjuju (max 1920 px).
- **Materijal / delovi** i oznaka **U garanciji / Naplaćuje se**.
- **Naplaćeno: Da / Ne** – kod "Da" unosi se iznos i valuta (**BAM** ili **EUR**); prikazuje se u nalogu, na listi i u izvještaju, a u Podešavanjima je ukupan zbir naplaćenog po valuti.
- **Kopiraj / Podeli izveštaj** – tekstualni sažetak za Viber, WhatsApp, mail; opcija "Podeli sa fotografijama".
- **Backup JSON** (izvoz/uvoz, opciono sa slikama) – za sigurnost i prelazak na novi telefon.
- **Tamna tema** (prema sistemu / svijetla / tamna).

## Struktura projekta

```
TehNalog/
├─ .github/workflows/build-apk.yml   # automatska izgradnja APK-a na GitHubu
├─ keystore/tehnalog-release.jks     # ključ za potpis (čuvati!)
├─ keystore.properties               # lozinke za ključ
├─ gradle/libs.versions.toml         # verzije biblioteka
└─ app/src/main/
   ├─ AndroidManifest.xml            # bez ijedne dozvole
   ├─ res/                           # ikonice, tema, FileProvider putanje
   └─ java/com/tehnalog/app/
      ├─ TehNalogApp.kt, AppContainer.kt, MainActivity.kt
      ├─ data/
      │  ├─ model/Enums.kt           # statusi, tipovi, kategorije, prioriteti, obračun
      │  ├─ db/                      # Room: Entities, Daos, Converters, AppDatabase
      │  ├─ Repository.kt            # sva logika nad podacima
      │  ├─ PhotoStore.kt            # čuvanje/kompresija fotografija
      │  ├─ BackupManager.kt         # JSON izvoz/uvoz (streaming)
      │  └─ SettingsStore.kt         # tema, ime servisera
      ├─ util/                       # datumi, pretraga, izvještaj, dijeljenje
      └─ ui/
         ├─ theme/                   # boje, tamna tema, boje statusa
         ├─ components/              # značke, kartice, izbor klijenta, pregled slika
         ├─ navigation/AppNavHost.kt
         ├─ orders/                  # lista, detalji, unos/izmjena naloga
         ├─ clients/                 # lista, detalji+istorija, unos klijenta
         └─ settings/                # tema, backup, statistika
```
