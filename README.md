# Lettere TV

**I primi passi con una tastiera, sul televisore o nel browser.**

Lettere TV è pensata per i bambini che stanno prendendo confidenza con una tastiera fisica. Premi un tasto e il carattere compare in grande. Poi sale nella riga e si aggiunge alla parola, così si vede come le lettere si uniscono.

[**Prova nel browser**](https://ale-rinaldi.github.io/lettere-tv/web/) · [**Scarica l’APK per Android TV**](https://ale-rinaldi.github.io/lettere-tv/downloads/lettere-tv.apk) · [Pagina del progetto](https://ale-rinaldi.github.io/lettere-tv/)

![Lettere TV mostra la riga CIAO e il punto esclamativo appena digitato, ancora in grande](site/assets/esercizio.webp)

## Una cosa alla volta

La schermata di scrittura si ispira all’**isolamento della difficoltà**, un principio montessoriano che invita a esercitare un aspetto dell’attività alla volta. Qui l’attenzione va al legame tra il tasto premuto, il carattere che compare e il suo posto nella riga. L’animazione rende visibile proprio quel passaggio. I bambini scelgono cosa scrivere, vedono subito il risultato e possono correggersi al proprio ritmo. [Glossario dell’Association Montessori Internationale](https://montessori-ami.org/node/2170)

## Come si usa

Apri la versione web oppure installa l’APK e avvia **Lettere TV** dalla schermata delle app di Android TV. Per scrivere sulla TV serve una tastiera fisica. Puoi digitare lettere, numeri, spazi e punteggiatura. Puoi usare l’app senza account. Su Android TV funziona anche offline.

| Tasto predefinito | Azione |
| --- | --- |
| **Esc** | Torna alla Home. **Riprendi** conserva la riga corrente. |
| **F1** | Passa al carattere singolo a tutto schermo. Premi di nuovo per tornare alla riga vuota. |
| **Invio** | Svuota la riga. |
| **Backspace** | Cancella l’ultimo carattere. |
| **↑ / ↓** | Schiarisce o scurisce il testo. |

In **Impostazioni** puoi personalizzare ritardi, dimensioni, colori, luminosità, puntatore e scorciatoie. Il testo è maiuscolo per impostazione iniziale. Attiva **Permetti lettere minuscole** per rispettare come digiti i caratteri. Le preferenze si salvano sul dispositivo o nel `localStorage` del browser. [Privacy](https://ale-rinaldi.github.io/lettere-tv/privacy.html).

Nel browser, **Inizia** o il primo carattere digitato avviano l’esercizio a schermo intero, se il browser lo consente. **Esc** chiude lo schermo intero e torna alla Home.

Durante l’esercizio vengono filtrati i tasti e le scorciatoie che il browser o Android consegnano all’app. Le combinazioni riservate al sistema possono restare attive. Il filtro termina quando torni alla Home.

## Installazione su Android TV

[Scarica l’APK firmato](https://ale-rinaldi.github.io/lettere-tv/downloads/lettere-tv.apk). Aprilo con il gestore file del televisore, se supportato, oppure installalo dal computer dopo aver collegato la TV ad ADB:

```sh
adb install lettere-tv.apk
```

Dopo l’installazione, cerca il riquadro blu **Lettere TV** in **Home → App**. Se hai una vecchia build di debug con la stessa identificazione Android, la firma è diversa e Android richiede di rimuoverla prima di installare l’APK pubblico. La rimozione cancella le preferenze della build di debug.

## Compilazione

Servono Java 17 e il Gradle Wrapper incluso. Per Android occorre anche l’SDK con la piattaforma e i Build Tools 36.0.0.

```sh
./gradlew :web:buildSite
./gradlew :app:assembleDebug
```

La build statica è in `web/build/site/index.html`. Puoi aprire il file autonomo direttamente nel browser. Il modulo `core` condivide regole di scrittura, impostazioni, layout e animazioni tra Android e web. TeaVM compila il core Java in JavaScript per il browser.

La CI verifica APK, AAB e web. Ogni tag di versione su un commit pubblicato in `main` aggiorna sito, versione web e download firmato su GitHub Pages. I [metadati per gli store](fastlane/metadata/android) e la [guida ai rilasci](docs/rilasci.md) preparano una futura pubblicazione su Google Play o F-Droid.

## Licenza

[Apache License 2.0](LICENSE). La versione browser include componenti di [TeaVM](https://teavm.org/) con le relative [attribuzioni](site/teavm-notice.txt).
