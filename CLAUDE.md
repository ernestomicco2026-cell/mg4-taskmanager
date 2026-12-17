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
- Non toccare le Release vecchie né i loro APK.
- La Release la crea da sola `.github/workflows/release.yml` quando su `main` cambia il file `VERSION`:
  non crearla a mano. Pubblica i due APK e `SHA256SUMS.txt` (impronte che l'app controlla prima di aggiornarsi).
- `.github/workflows/build.yml` compila e verifica a ogni push (artefatti nella scheda Actions).

## Segreti (mai stampati, mai committati, mai scritti in file del repository o nei messaggi)
- `tm.keystore` (firma dell'edizione normale) e la sua password: fuori da git.
- `signing/` contiene la chiave **platform AOSP pubblica** dell'edizione di sistema (è pubblica, sta nel repository).
- Le chiavi di firma non si cambiano mai: un aggiornamento firmato diversamente non si installa sopra quello vecchio.
- Ponte dei log: `tools/log-token.txt` e `tools/log-relay.txt` (o le variabili `MG4_LOG_TOKEN` e `MG4_LOG_RELAY`),
  esclusi da git (`.gitignore`). `build.sh` genera `LogConfig.java` offuscato e lo cancella subito dopo javac.
- Secret del repository su GitHub: `KEYSTORE_B64`, `KEYSTORE_PASS`, `MG4_LOG_TOKEN`, `MG4_LOG_RELAY`.
  **Senza i due secret dei log la Release si ferma di proposito** (`REQUIRE_LOG_KEY=1`): la 1.5 era uscita senza
  chiave e nessuna auto mandava log.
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

## Testi e grafica
- Tutti i testi per l'utente solo in `tools/i18n.py`, in 8 lingue (it, en, es, de, pt, fr, tr, pl).
  `python3 tools/controlla-testi.py` deve dire «tutto a posto». Niente testi scritti nel codice.
- Palette MG4 (`Pal.java`) e tema giorno/notte del launcher; schermo 1920×720, niente sotto la barra di sistema.
- Impostazioni sul modello comune: App, Tasto al volante, Disinstalla app, Aspetto e lingua, Sistema; versione in
  fondo al menu; «Disinstalla Task Manager» rosso in fondo a Sistema.
- X e ingranaggio uguali al launcher SWI68 (`Pal.Glyph`: cerchio 64, icona 30, tracciati di ic_close e ic_gear).
- Icona sul modello di MG4 Energia (riquadro 96 dp, angoli 20, simbolo bianco, riga rossa `E5484D`), disegnata da
  `build_apk.py` in 5 densità.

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

## A ogni nuova versione
- Alzare `VERSION` (il versionCode si calcola dal numero).
- Changelog del README in italiano («Versioni») e in inglese («Changelog»): solo numeri di versione, niente date.
- `RELEASE_NOTES.md` con una sezione per lingua (`<!-- lang:xx -->`): la mostra l'app nella lingua dell'utente.
- Copione di MG4 Collaudo `copioni/it.mg4.taskmanager/<versione>.json` (in `Occorrente/collaudo/` se il repository
  MG4-Collaudo non è raggiungibile).
- Resoconto per la regia con le tabelle «Errori trovati → corretti», «Errori rimasti (e perché)»,
  «Controllo danni: area | controllato come | esito».
- Aggiornare la cartella Occorrente (`/Volumes/Main-Storage/ProgettiMG4/Task Manager/Occorrente`) e ricordare a
  Ernesto di aggiornare MG4 Store.

## README
- Il README resta corto: in "Versioni" e "Changelog" c'è solo l'ultima versione. A ogni nuova versione la sezione precedente
  si sposta in cima a `CHANGELOG.md` (italiano e inglese), poi si scrive quella nuova.

## Licenza
- Il codice è con licenza GNU GPL-3.0 (file `LICENSE`, paragrafo nel README): non toglierli. Il codice sorgente resta pubblico.
