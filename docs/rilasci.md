# Rilasci di Lettere TV

## GitHub Pages

1. Aggiorna `versionName` e incrementa `versionCode` in [app/build.gradle](../app/build.gradle). Aggiungi le note della versione ai metadati Fastlane.
2. Integra e pubblica su `main` tutte le modifiche necessarie. Attendi che CI verifichi il commit.
3. Crea un tag annotato `v<versionName>` sul commit pubblicato e spingi il tag. Il workflow verifica la corrispondenza tra tag e APK e che il commit sia già su `origin/main`.
4. Controlla [la pagina](https://ale-rinaldi.github.io/lettere-tv/), [la versione web](https://ale-rinaldi.github.io/lettere-tv/web/) e [l’APK](https://ale-rinaldi.github.io/lettere-tv/downloads/lettere-tv.apk). `version.json` riporta il tag e il commit pubblicati.

L’APK per il sito è firmato con una chiave dedicata. L’ambiente GitHub `pages-signing` usa `PAGES_SIGNING_KEY` (keystore PKCS#12 in Base64, alias `pages`) e `PAGES_SIGNING_PASSWORD`. Il workflow confronta la firma con [l’impronta pubblica](pages-certificate.sha256). Conserva una copia privata della chiave e della password. La chiave deve rimanere la stessa per aggiornare le installazioni da Pages.

## Google Play

- Il pacchetto Android TV ha ID `it.alerinaldi.letteretv`. Per l’AAB usa `./gradlew :app:bundleRelease` e firma l’AAB con la chiave di caricamento scelta per Play Console. La CI verifica la generazione dell’AAB.
- Testi, note, icona, banner e screenshot TV sono in [fastlane/metadata/android](../fastlane/metadata/android). L’[informativa](https://ale-rinaldi.github.io/lettere-tv/privacy.html) ha un URL pubblico stabile.
- Configura la distribuzione Android TV e Play App Signing. Per mantenere la compatibilità con gli aggiornamenti dall’APK di Pages, importa la chiave di firma già usata per Pages come chiave di firma dell’app e usa una chiave di caricamento separata. [Guida a Play App Signing](https://developer.android.com/studio/publish/app-signing).
- Prima dell’invio completa destinatari e contenuti, sicurezza dei dati e classificazione. L’app è rivolta ai bambini. L’esercizio richiede una tastiera fisica, mentre la Home e le impostazioni si possono usare anche con il telecomando. Verifica i requisiti di revisione TV e le regole per le famiglie al momento dell’invio. [Requisiti Android TV](https://developer.android.com/develop/adaptive-apps/quality-guidelines/tv-app-quality) · [Norme per le famiglie](https://support.google.com/googleplay/android-developer/answer/9893335).

## F-Droid

- Usa la [bozza dei metadati F-Droid](fdroid/it.alerinaldi.letteretv.yml) per la futura richiesta su `fdroiddata`. Il modulo Android si compila con `./gradlew :app:assembleRelease`, senza credenziali, e usa il modulo Java locale. TeaVM serve alla build web.
- Prima della proposta, valida i metadati e prova la build con gli strumenti F-Droid. La firma standard del catalogo F-Droid differisce da quella di Pages. Se serve compatibilità tra canali, valuta con F-Droid una build riproducibile con firma dell’autore. [Guida alla proposta](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/) · [Build riproducibili](https://f-droid.org/docs/Reproducible_Builds/).
