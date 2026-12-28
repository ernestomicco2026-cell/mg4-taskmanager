# MG4 Task Manager — regole del progetto

App `it.mg4.taskmanager` per l'infotainment MG4 (Android 9, API 28; firmware SWI68, SWI69, SWI132, SWI133).
Due edizioni dallo stesso codice: normale (`MG4-TaskManager.apk`) e di sistema (`MG4-TaskManager-system.apk`).

## Come rispondere
- Rispondere sempre in italiano, in modo semplice e leggibile.
- Se manca qualcosa (un file, una chiave, uno strumento, un APK da analizzare), fermarsi e chiedere a Ernesto.
  Non inventare, mai una versione di ripiego.

## Git e GitHub
- Niente va su GitHub (codice, README, `VERSION`, note) senza l'ok esplicito di Ernesto.
  Prima si consegnano gli APK da provare (con `-prova` nel nome), poi, solo dopo l'ok, commit e push.
- Messaggio di commit sempre generico: `Aggiornamento`.
  Autore: `ernestomicco2026-cell <ernesto.micco@gmail.com>`.
  I dettagli delle modifiche vanno solo nel changelog del README e in `RELEASE_NOTES.md`.
- Non toccare le Release vecchie né i loro APK (anche quelli in `releases/`).

## Come si pubblica (dalla 1.5.3, come le altre app MG4)
1. Si compila **nella chat** con le chiavi locali, mai su GitHub:
   `REQUIRE_LOG_KEY=1 ANDROID_JAR=… D8=… KEYSTORE=tm.keystore KEYSTORE_PASS=<password> ./build.sh`
   (con `REQUIRE_LOG_KEY=1`, senza chiave dei log la build si ferma). Edizione di sistema: chiave platform in `signing/`.
2. Si consegnano gli APK da provare (`-prova` nel nome). Solo dopo l'ok di Ernesto:
   `python3 tools/prepara-rilascio.py` copia gli APK in `releases/` con il numero di versione
   (`MG4-TaskManager-<v>.apk`, `MG4-TaskManager-system-<v>.apk`) e scrive `releases/latest.json`
   (version, apk, size, sha256, notes dell'edizione di sistema; campo `normale` con apk, size, sha256).
3. Un solo commit «Aggiornamento» con APK, `latest.json`, codice e testi, poi push.
4. `.github/workflows/release-automatica.yml` («Release automatica») parte quando cambia `releases/latest.json`:
   controlla dimensione e sha256, crea la Release `v<versione>` con descrizione `RELEASE_NOTES.md` e allega i due APK
   con i nomi che MG4 Store e l'aggiornamento dell'app cercano già: `MG4-TaskManager-system.apk` e
   `MG4-TaskManager.apk`. Se la Release c'è già non tocca niente. Non serve nessun secret.
   Prova senza creare niente: `python3 tools/release-automatica.py --cartella /tmp/prova`.
5. Controllare che la Release abbia i due APK, poi far partire «Aggiorna store» nel repository Store e controllare che
   lo Store veda la versione nuova.
- `.github/workflows/build.yml` compila e verifica a ogni push **senza secret** (chiave temporanea, niente chiave dei
  log): quegli APK servono solo come controllo e non si pubblicano.

## Segreti (mai stampati, mai committati, mai scritti in file del repository o nei messaggi)
- `tm.keystore` (firma dell'edizione normale) e la sua password: fuori da git.
- `signing/` contiene la chiave **platform AOSP pubblica** dell'edizione di sistema (è pubblica, sta nel repository).
- Le chiavi di firma non si cambiano mai: un aggiornamento firmato diversamente non si installa sopra quello vecchio.
- Ponte dei log: `tools/log-token.txt` e `tools/log-relay.txt` (o le variabili `MG4_LOG_TOKEN` e `MG4_LOG_RELAY`),
  esclusi da git (`.gitignore`). `build.sh` genera `LogConfig.java` offuscato e lo cancella subito dopo javac.
- Su GitHub non serve e non c'è nessun secret: chiavi e firma restano nella chat e nell'Occorrente. La 1.5 era uscita
  senza chiave dei log (nessuna auto li mandava) e la 1.5.1/1.5.2 non sono mai uscite per i secret mancanti: da qui
  la pubblicazione come le altre app.
- Se `tm.keystore` o la password non si trovano: fermarsi e chiederli. Mai generarne uno nuovo.
- `android.jar` e `d8.jar` non sono nel repository: si allegano in chat.

## Log
- Solo tramite il ponte Cloudflare, nel repository `mg4-launcher-logs`, cartella
  `TASKMANAGER-<SWI68|SWI69|SWI132|SWI133|UNK00>/<codice 8 esadecimali>/<aaaa-mm-gg>/<hh-mm-ss>-<motivo>.txt`.
- Etichetta Android `MG4TaskManager`; le righe `verifica.*` le legge MG4 Collaudo.
- Niente dati personali; **mai nomi di app non di sistema** (solo `com.mg4.*`, `it.mg4.*` e app di sistema: le
  altre si contano). Date in `Locale.US`.
- **Le prove del ponte non vanno nella cartella vera** (`TASKMANAGER-…`): usare `python3 tools/prova-ponte.py`,
  che scrive in `PROVA-TASKMANAGER/…`. Non cancellare niente nel repository dei log: lo decide Ernesto.

## Sicurezza di guida
- Nessun comando all'auto, nessuna chiamata nuova in marcia.
- `Protect.java`: le app dell'auto (launcher, clima, radio, telefono, 360 e retromarcia, CarPlay/Android Auto,
  servizi SAIC), le app 360 che sostituiscono la telecamera (MG4 Vista `com.mg4.cam360`, `com.drivehub.kamera`,
  `com.mg4mod.view360`) e le app MG4 con servizi di sfondo non si chiudono mai, da nessuna strada.
- Mai togliere dall'elenco dell'accessibilità i servizi di altre app (dopo una chiusura si rimettono).

## Regole comuni arrivate con la 1.5.4
- Officina comune (`Officina.java`, regole in `Regole.java`): Settings.Global «mg4_officina_fino» (ms UTC come testo;
  vuota, «0», non numerica o passata = spenta) e «mg4_officina_da»; meta-data «mg4.officina_comune» = 1. Letta
  all'avvio (App), seguita con ContentObserver, all'accensione (BootReceiver) e con un allarme alla scadenza
  (OfficinaReceiver). Comando in Impostazioni → Sistema (riquadro «Modalità officina (tutte le app MG4)», 1/3/7 giorni,
  conferma, «Termina»); senza WRITE_SECURE_SETTINGS solo stato e «Apri MG4 Store». In officina: filtro dei tasti
  dell'accessibilità spento (nessun tasto trattenuto), getevent fermo, niente aggiornamenti, Novità né notifiche.
  Il Task Manager non ha mai avuto un'officina propria. Verifica `verifica.officina`.
- Tema dal launcher: Settings.Global «mg4_tema» = giorno/notte (la scrive MG4 Launcher) vince su tutto; si segue dal
  vivo e si ridisegna sul posto (niente recreate, niente lampi); in Aspetto e lingua la scelta si nasconde e resta
  salvata («Il tema segue MG4 Launcher»). Log `tema.cambio`, verifica `verifica.tema`.
- Versione saltata in MG4 Store: Settings.Global «mg4_salta_it.mg4.taskmanager»; quella e le più vecchie non si
  propongono né si installano (verifica `verifica.salta`). Il Task Manager non ha aggiornamenti obbligatori.
- Finestra Novità dopo un aggiornamento (`MainActivity.newsFor`, `Dlg.news`, riquadro 1000): una volta per versione,
  solo quando l'utente apre l'app, mai in officina. Verifica `verifica.novita`.
- Invio dei log: dopo un errore riprende da solo con un lavoro JobScheduler che aspetta la rete (`JOB_LOG`), anche
  all'accensione e ogni 6 ore; un orologio dell'auto tornato indietro non blocca più l'attesa; una riga al giorno se
  continua a fallire.
- Avvio solo dopo lo sblocco: niente directBootAware né LOCKED_BOOT_COMPLETED (lo controlla `tools/prove-logica.py`).
- Prove senza Android: `python3 tools/prove-logica.py`.

## Testi e grafica
- Tutti i testi per l'utente solo in `tools/i18n.py`, in 8 lingue (it, en, es, de, pt, fr, tr, pl).
  `python3 tools/controlla-testi.py` deve dire «tutto a posto». Niente testi scritti nel codice.
- Palette MG4 (`Pal.java`) e tema giorno/notte del launcher; schermo 1920×720, niente sotto la barra di sistema.
- Impostazioni sul modello comune: App, Tasto al volante, Disinstalla app, Aspetto e lingua, Sistema; versione in
  fondo al menu; «Disinstalla Task Manager» rosso (E5484D) in fondo a Sistema; «Chiudi» delle schede resta arancio.
- X e ingranaggio (regola comune del 19/12, `Pal.Glyph`): nella schermata principale TASTO GRANDE, riquadro 72,
  angoli 22, fondo chip, X di MG4 Clima 54×40 e ingranaggio ic_gear del launcher 40×40 color «sub»; X a 40 dal bordo
  in alto e a destra, ingranaggio 16 a sinistra, «Aggiorna» e «Chiudi tutto» a sinistra dell'ingranaggio. Nelle
  impostazioni e nelle finestre sopra TASTO PICCOLO: cerchio 64, ic_close del launcher 30 color «text».
  Verifica `verifica.tasti`.
- Icone col tema (regola del 19/12): le icone delle app che dichiarano `mg4.icona_giorno` si mostrano chiare col tema
  giorno e scure (android:icon) col tema notte, e si aggiornano subito al cambio di tema; le altre restano come sono.
  Verifica `verifica.icone`.
- Icona sul modello di MG4 Energia (riquadro 96 dp, angoli 20, riga rossa `E5484D`), disegnata da `build_apk.py` in
  5 densità: scura (riquadro `15171B`, simbolo `F2F3F5`) come android:icon e chiara (riquadro `E3E8F0`, simbolo
  `111318`) nel meta-data `mg4.icona_giorno`.

## Come compilare
```sh
python3 tools/controlla-testi.py
ANDROID_JAR=/percorso/android.jar D8=/percorso/d8 \
KEYSTORE=tm.keystore KEYSTORE_PASS=<password> sh build.sh
```
- Serve JDK (17 o più recente), Python 3 con Pillow, `android.jar` (API 28) e `d8.jar`.
  `D8` è uno script che lancia `java -cp d8.jar com.android.tools.r8.D8 "$@"`.
- `build.sh`: `tools/i18n.py` (genera `res/strings.json` e `S.java`) → `LogConfig` → javac (bytecode 8) → D8 →
  `build_apk.py` (manifest, risorse e icona senza aapt) → firma con jarsigner.
- Escono `MG4-TaskManager.apk` e `MG4-TaskManager-system.apk` nella cartella del repository (esclusi da git).
- Se manca la chiave dei log compila lo stesso e avvisa; con `REQUIRE_LOG_KEY=1` (Release) si ferma.
- Controllo: `BUILD_TOOLS=<build-tools con aapt2 e apksigner> sh verify.sh v<versione>`.
- Prove: `python3 tools/controlla-testi.py`, `python3 tools/controlla-licenza.py` (righe SPDX), `python3 tools/prove-logica.py`, screenshot Robolectric
  giorno e notte con `prove/screenshot/esegui.sh` (escono in `prove/screenshot/out/`).

## A ogni nuova versione
- Alzare `VERSION` (il versionCode si calcola dal numero).
- Changelog del README in italiano («Versioni») e in inglese («Changelog»): solo numeri di versione, niente date.
- `RELEASE_NOTES.md` con una sezione per lingua (`<!-- lang:xx -->`): la mostra l'app nella lingua dell'utente.
- Resoconto per la regia con le tabelle «Errori trovati → corretti», «Errori rimasti (e perché)»,
  «Controllo danni: area | controllato come | esito».
- Aggiornare la cartella Occorrente (`/Volumes/Main-Storage/ProgettiMG4/Task Manager/Occorrente`) e ricordare a
  Ernesto di aggiornare MG4 Store.

## README
- Il README resta corto: in "Versioni" e "Changelog" c'è solo l'ultima versione. A ogni nuova versione la sezione precedente
  si sposta in cima a `CHANGELOG.md` (italiano e inglese), poi si scrive quella nuova.

## Licenza
- Licenza: GNU GPL-3.0 o successive (file `LICENSE`, paragrafo nel README, voce Licenza in Sistema, riga SPDX in cima
  ai file di codice): non toglierli. Il codice sorgente resta pubblico.
- Riga in cima a ogni file di codice del progetto (dopo `#!`): `SPDX-License-Identifier: GPL-3.0-or-later` e
  `Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi` (mai nome e cognome di Ernesto).
- Nome e cognome di Ernesto mai nell'app, nel codice, nel README o nel copyright: `tools/controlla-licenza.py` lo
  controlla (unica eccezione, decisa da lui: il link PayPal `paypal.me/ErnestoMicco`).
