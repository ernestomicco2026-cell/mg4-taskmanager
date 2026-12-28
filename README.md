# MG4 Task Manager

<p align="center"><img src="docs/hero-1.5.4.png" alt="MG4 Task Manager per SWI68, SWI69, SWI132 e SWI133, tema notte e giorno (simulazione) · MG4 Task Manager for SWI68, SWI69, SWI132 and SWI133, night and day theme (mock-up)" width="100%"></p>

<p align="center">
<b>Task manager per l'infotainment MG4: vedi le app aperte e le chiudi davvero</b><br>
<i>Task manager for the MG4 infotainment: see the open apps and really close them</i>
</p>

<p align="center">
<a href="releases/MG4-TaskManager-system-1.5.4.apk"><img alt="Scarica / Download 1.5.4" src="https://img.shields.io/badge/Scarica%20%2F%20Download-1.5.4-2ea44f?style=for-the-badge&logo=android&logoColor=white"></a>
<a href="https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT"><img alt="Sostieni il progetto con PayPal · Support the project with PayPal" src="https://img.shields.io/badge/Sostieni%20%2F%20Support-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white"></a>
</p>

<p align="center">
🇮🇹 <a href="#italiano">Italiano</a> · 🇬🇧 <a href="#english">English</a> ·
<a href="#quale-versione-installare--which-version-should-i-install">Quale versione? / Which version?</a> ·
<a href="#versioni">Novità</a> / <a href="#changelog">What's new</a>
</p>

> **Compatibilità / Compatibility:** infotainment MG4 (Android Automotive 9) con software **SWI68**, **SWI69**,
> **SWI132** e **SWI133**, senza root · MG4 infotainment (Android Automotive 9) with **SWI68**, **SWI69**, **SWI132**
> and **SWI133** software, no root needed.

> [!CAUTION]
> **IT:** progetto amatoriale e non ufficiale, senza legami con MG o SAIC. Lo usi a tuo rischio.
>
> **EN:** hobby project, not official and not affiliated with MG or SAIC. Use it at your own risk.

## Schermate / Screenshots

<table>
<tr>
<td width="50%" valign="top"><img src="docs/principale-1.5.4-notte.png" alt="Le app aperte" width="100%"><br>
<sub><b>Le app aperte, con Chiudi e Chiudi tutto</b> · <i>Open apps, with Close and Close all</i></sub></td>
<td width="50%" valign="top"><img src="docs/impostazioni-sistema-officina-1.5.4-giorno.png" alt="Impostazioni, Sistema, officina attiva" width="100%"><br>
<sub><b>Modalità officina per tutte le app MG4</b> · <i>Workshop mode for all MG4 apps</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/officina-conferma-1.5.4-notte.png" alt="Conferma della modalità officina" width="100%"><br>
<sub><b>Conferma prima di attivare l'officina</b> · <i>Confirmation before turning on workshop mode</i></sub></td>
<td width="50%" valign="top"><img src="docs/impostazioni-tasto-officina-1.5.4-giorno.png" alt="Impostazioni, Tasto al volante in officina" width="100%"><br>
<sub><b>In officina il tasto al volante resta all'auto</b> · <i>In workshop mode the button stays with the car</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/impostazioni-aspetto-1.5.4-notte.png" alt="Impostazioni, Aspetto e lingua" width="100%"><br>
<sub><b>Il tema segue MG4 Launcher</b> · <i>The theme follows MG4 Launcher</i></sub></td>
<td width="50%" valign="top"><img src="docs/impostazioni-disinstalla-1.5.4-giorno.png" alt="Impostazioni, Disinstalla app" width="100%"><br>
<sub><b>Disinstalla le app installate da te</b> · <i>Uninstall the apps you installed</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/impostazioni-sistema-fondo-1.5.4-notte.png" alt="Impostazioni, Sistema" width="100%"><br>
<sub><b>Licenza e Disinstalla Task Manager</b> · <i>License and Uninstall Task Manager</i></sub></td>
<td width="50%" valign="top"><img src="docs/novita-1.5.4-giorno.png" alt="Finestra Novità" width="100%"><br>
<sub><b>Novità dopo un aggiornamento</b> · <i>What's new after an update</i></sub></td>
</tr>
</table>

<sub>Simulazioni della grafica, valori di esempio · Design mock-ups, example values.</sub>

Video: [MG4 Task Manager su YouTube · on YouTube](https://youtu.be/fYtzuTELNVg)

## Quale versione installare? / Which version should I install?

Ci sono **due edizioni: installane una sola** · There are **two editions: install only one**.

| Edizione · Edition | File | Per chi · For whom |
|---|---|---|
| **Di sistema (consigliata)** · **System (recommended)** | [`MG4-TaskManager-system-1.5.4.apk`](releases/MG4-TaskManager-system-1.5.4.apk) | chiusura istantanea e lista completa, nessun permesso da attivare · instant closing and full list, no permissions to enable |
| Normale · Normal | [`MG4-TaskManager-1.5.4.apk`](releases/MG4-TaskManager-1.5.4.apk) | app senza privilegi: chiusura istantanea solo con ADB attivo · no privileges: instant closing only with ADB on |

**SWI68 R67, R71, R73:** MG ha bloccato i menu di Android, quindi installa l'edizione di sistema, che si attiva da
sola · the Android menus are locked, so install the system edition, which sets itself up.

Per cambiare edizione disinstalla prima quella che hai · To switch edition, uninstall the one you have first.

---

## Italiano

Mostra le app aperte sull'infotainment della MG4, con la RAM che usano, e le chiude davvero, una alla volta o tutte
insieme. Si apre dall'icona nel launcher o con un tasto al volante.

**Indice:** [Cosa fa](#cosa-fa) · [Installazione](#installazione) · [Aggiornamenti](#aggiornamenti) · [Togliere il Task Manager](#togliere-il-task-manager) · [Segnalare un problema](#segnalare-un-problema) · [Sostieni il progetto](#sostieni-il-progetto) · [Versioni](#versioni)

### Cosa fa

- Elenca le app aperte, con l'app in primo piano evidenziata e la RAM usata.
- **Chiudi** la singola app o **Chiudi tutto**.
- **Disinstalla** le app che hai installato tu (mai quelle di sistema), dal 🗑 sulla scheda o da
  **Impostazioni → Disinstalla app**. Chiede sempre conferma.
- **App dell'auto sempre protette:** launcher, clima, radio, telefono, telecamere 360, CarPlay e Android Auto non si
  chiudono e non si disinstallano mai. Lo stesso vale per le app 360 che sostituiscono la telecamera e per le app MG4
  che lavorano in sottofondo.
- Esclude e nasconde le app di sistema (attivo di serie); altre app si escludono da «Chiudi tutto» dalle Impostazioni
  o tenendole premute.
- **Tasto al volante** a scelta, anche «solo con pressione lunga».
- Colori del launcher MG4; il tema giorno/notte segue MG4 Launcher nello stesso momento (senza launcher, quello
  dell'auto o la tua scelta); icone delle app MG4 chiare o scure secondo il tema.
- **Modalità officina comune** per tutte le app MG4, da Impostazioni → Sistema: in officina il tasto al volante torna
  all'auto e gli aggiornamenti si fermano fino alla fine.
- **8 lingue:** italiano, inglese, spagnolo, tedesco, francese, portoghese, polacco e turco. Segue la lingua
  dell'auto; si cambia in **Impostazioni → Aspetto e lingua**.

| Impostazioni | Cosa trovi |
|---|---|
| **App** | app di sistema, ordine della lista, cosa mostrare, app escluse da «Chiudi tutto» |
| **Tasto al volante** | imposta o togli il tasto, «solo pressione lunga» |
| **Disinstalla app** | tutte le app installate da te |
| **Aspetto e lingua** | tema automatico, giorno o notte (con MG4 Launcher: «Il tema segue MG4 Launcher»); lingua |
| **Sistema** | modalità officina (tutte le app MG4), modalità ed edizione, accessibilità, aggiornamenti, log, licenza, «Disinstalla Task Manager» |

L'app sceglie da sola come lavorare: **Sistema** (edizione di sistema), **Completa** (edizione normale con ADB) o
**Base** (edizione normale senza ADB: vede le app aperte da questa accensione e le chiude con «Forza interruzione»,
dopo aver attivato una volta i permessi). Con ADB, la prima volta l'auto può chiedere «Consentire il debug?»: spunta
«Consenti sempre».

### Installazione

#### Da MG4 Store

Il modo più semplice: apri **MG4 Store** (icona **Store** nel launcher MG4) e installa MG4 Task Manager. Lo Store lo
scarica e lo tiene aggiornato. Repository dello Store:
[ernestomicco2026-cell/store](https://github.com/ernestomicco2026-cell/store).

#### Da chiavetta USB

1. Scarica **una** delle due edizioni (vedi [Quale versione installare?](#quale-versione-installare--which-version-should-i-install)).
2. Copiala su una chiavetta USB formattata **FAT32** o **exFAT**.
3. Inserisci la chiavetta nell'auto, apri il file manager e tocca l'APK.
4. Se Android dice che non può installare app da questa fonte: tocca **Impostazioni**, attiva
   **Consenti da questa fonte** e torna indietro.
5. Tocca **Installa** e apri **Task Manager**. Con l'edizione di sistema è già tutto pronto; con quella normale
   segui, se serve, la scheda «Completa la configurazione».

#### Con adb da computer

```bash
adb install -r -f MG4-TaskManager-system-1.5.4.apk
```

L'edizione di sistema ha permessi ampi (chiude a forza le app, legge i processi): scaricala solo da questo
repository o da MG4 Store, mai da altri.

### Aggiornamenti

L'app si scarica e si aggiorna da **MG4 Store**. Controlla da sola anche lei, all'accensione e poi ogni 6 ore, pure
quando non è aperta:

- **in Wi-Fi** (anche l'hotspot del telefono) scarica l'aggiornamento da sola. Con ADB lo installa anche da sola;
  altrimenti una notifica apre la schermata di Android con «Installa»;
- **con la connessione dati dell'auto** non scarica niente da sola: ti dice quanto pesa l'aggiornamento e lo scarica
  solo se confermi. Se rifiuti, aspetta il primo Wi-Fi.

Prima di installare controlla che il file sia proprio quello pubblicato. Una versione saltata in MG4 Store non viene
proposta; durante la modalità officina gli aggiornamenti aspettano la fine. In **Impostazioni → Sistema** puoi spegnere
il controllo o premere «Controlla ora».

### Togliere il Task Manager

**Impostazioni → Sistema → Disinstalla Task Manager**, oppure come una normale app, dalle impostazioni di Android o da
MG4 Store. Le app chiuse si riaprono normalmente e niente dell'auto viene modificato.

### Segnalare un problema

Apri una segnalazione nelle [Issues](../../issues) con il software dell'auto (per esempio SWI68 R69), l'edizione e la
modalità che vedi in **Impostazioni → Sistema**. Da lì puoi anche toccare **Invia log**: i log hanno solo dati tecnici
(modello, software, modalità, esito delle chiusure), mai dati personali né la posizione. L'invio automatico si spegne
nella stessa pagina.

### Sostieni il progetto

MG4 Task Manager è gratuito e lo resterà. Se ti è utile puoi lasciare un'offerta per le ore passate a svilupparlo e a
provarlo in auto: è **volontaria** e **senza importo minimo**. Anche solo **2 €** aiutano. Valgono molto anche una
stella al repository o una segnalazione. Grazie!

[![Offrimi un caffè con PayPal](https://img.shields.io/badge/Offrimi%20un%20caff%C3%A8-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Versioni

#### 1.5.4

**Novità**
- **Modalità officina comune:** in Impostazioni → Sistema un solo comando la accende per 1, 3 o 7 giorni e la spegne
  per tutte le app MG4 (serve l'edizione di sistema; con l'edizione normale c'è «Apri MG4 Store»). In officina il
  Task Manager lascia il tasto al volante all'auto e non propone aggiornamenti; alla fine riprende da solo com'era.
- **Tema dal launcher:** se c'è MG4 Launcher, il Task Manager passa da giorno a notte nello stesso momento, senza
  riaprirsi. In Aspetto e lingua compare «Il tema segue MG4 Launcher»; la scelta che avevi fatto resta salvata.
- Finestra «Novità» al centro dopo un aggiornamento, una volta per versione.

**Correzioni**
- Invio dei log: dopo un errore di rete riprende da solo, anche dopo aver spento l'auto, e un orologio dell'auto
  sbagliato non lo blocca più. Se continua a non riuscire resta una sola riga al giorno.
- Una versione saltata in MG4 Store non viene più proposta né installata da sola; la successiva sì.
- «Disinstalla» in rosso, come in tutte le app MG4.

Versioni precedenti: [`CHANGELOG.md`](CHANGELOG.md).

---

## English

Shows the open apps on the MG4 infotainment, with their RAM usage, and really closes them, one at a time or all at
once. It opens from the launcher icon or with a steering-wheel button.

**Contents:** [Features](#features) · [Installation](#installation) · [Updates](#updates) · [Removing Task Manager](#removing-task-manager) · [Reporting a problem](#reporting-a-problem) · [Support the project](#support-the-project) · [Changelog](#changelog)

### Features

- Lists the open apps, with the foreground app highlighted and RAM usage.
- **Close** a single app or **Close all**.
- **Uninstall** the apps you installed (never system apps), from the 🗑 on the card or from
  **Settings → Uninstall apps**. It always asks for confirmation.
- **Car apps always protected:** launcher, climate, radio, phone, 360 cameras, CarPlay and Android Auto are never
  closed or uninstalled. The same goes for 360 apps that replace the camera and for MG4 apps that work in the
  background.
- Excludes and hides system apps (on by default); other apps can be excluded from "Close all" in Settings or by
  long-pressing them.
- **Steering-wheel button** of your choice, also "long-press only".
- Colours of the MG4 launcher; the day/night theme follows MG4 Launcher at the same moment (without the launcher, the
  car's theme or your choice); MG4 app icons light or dark according to the theme.
- **Shared workshop mode** for all MG4 apps, from Settings → System: in workshop mode the steering-wheel button goes
  back to the car and updates stop until it ends.
- **8 languages:** Italian, English, Spanish, German, French, Portuguese, Polish and Turkish. It follows the car's
  language; change it in **Settings → Look and language**.

| Settings | What you find |
|---|---|
| **Apps** | system apps, list order, what to show, apps excluded from "Close all" |
| **Steering-wheel button** | set or remove the button, "long-press only" |
| **Uninstall apps** | all the apps you installed |
| **Look and language** | automatic, day or night theme (with MG4 Launcher: "The theme follows MG4 Launcher"); language |
| **System** | workshop mode (all MG4 apps), mode and edition, accessibility, updates, logs, license, "Uninstall Task Manager" |

The app picks how to work by itself: **System** (system edition), **Full** (normal edition with ADB) or **Basic**
(normal edition without ADB: it sees the apps opened since power-on and closes them with "Force stop", after you
enable the permissions once). With ADB, the first time the car may ask "Allow debugging?": check "Always allow".

### Installation

#### From MG4 Store

The easiest way: open **MG4 Store** (**Store** icon in the MG4 launcher) and install MG4 Task Manager. The Store
downloads it and keeps it up to date. Store repository:
[ernestomicco2026-cell/store](https://github.com/ernestomicco2026-cell/store).

#### From a USB stick

1. Download **one** of the two editions (see [Which version should I install?](#quale-versione-installare--which-version-should-i-install)).
2. Copy it to a USB stick formatted **FAT32** or **exFAT**.
3. Plug the stick into the car, open the file manager and tap the APK.
4. If Android says it can't install apps from this source: tap **Settings**, enable **Allow from this source** and
   go back.
5. Tap **Install** and open **Task Manager**. With the system edition everything is ready; with the normal one follow
   the "Finish setup" card if needed.

#### With adb from a computer

```bash
adb install -r -f MG4-TaskManager-system-1.5.4.apk
```

The system edition has broad permissions (force-stops apps, reads processes): download it only from this repository
or from MG4 Store, never from anyone else.

### Updates

The app is downloaded and updated from **MG4 Store**. It also checks by itself, at power-on and then every 6 hours,
even when it isn't open:

- **on Wi-Fi** (phone hotspot included) it downloads the update by itself. With ADB it installs it by itself too;
  otherwise a notification opens Android's screen with "Install";
- **on the car's data connection** it downloads nothing by itself: it tells you how big the update is and downloads
  it only if you confirm. If you say no, it waits for the first Wi-Fi.

Before installing it checks that the file is exactly the published one. A version skipped in MG4 Store isn't offered;
during workshop mode updates wait until it ends. In **Settings → System** you can turn the
check off or tap "Check now".

### Removing Task Manager

**Settings → System → Uninstall Task Manager**, or like a normal app, from the Android settings or from MG4 Store.
Closed apps reopen normally and nothing in the car is changed.

### Reporting a problem

Open a report in the [Issues](../../issues) with the car's software (for example SWI68 R69), the edition and the mode
shown in **Settings → System**. From there you can also tap **Send logs**: logs only hold technical data (model,
software, mode, closing results), never personal data or your location. Automatic sending can be turned off on the
same page.

### Support the project

MG4 Task Manager is free and will stay free. If you find it useful you can leave a donation for the hours spent
developing it and testing it in the car: it's **voluntary** and has **no minimum amount**. Even just **€2** helps.
A star on the repository or a bug report are worth a lot too. Thank you!

[![Buy me a coffee with PayPal](https://img.shields.io/badge/Buy%20me%20a%20coffee-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Changelog

#### 1.5.4

**New**
- **Shared workshop mode:** in Settings → System one control turns it on for 1, 3 or 7 days and off for all MG4
  apps (needs the system edition; the normal edition shows "Open MG4 Store"). In workshop mode Task Manager leaves the
  steering-wheel button to the car and doesn't offer updates; when it ends it goes back as it was by itself.
- **Theme from the launcher:** with MG4 Launcher installed, Task Manager switches between day and night at the same
  moment, without reopening. Look and language shows "The theme follows MG4 Launcher"; your own choice stays saved.
- "What's new" window in the middle after an update, once per version.

**Fixes**
- Log sending: after a network error it resumes by itself, even after the car has been switched off, and a wrong car
  clock no longer blocks it. If it keeps failing there's only one line per day.
- A version skipped in MG4 Store is no longer offered or installed by itself; the next one is.
- "Uninstall" in red, as in every MG4 app.

Earlier versions: [`CHANGELOG.md`](CHANGELOG.md).

---

## Licenza / License

**IT:** MG4 Task Manager è software libero, pubblicato con licenza [GNU GPL-3.0 o successive](LICENSE): puoi usarlo,
studiarlo, modificarlo e ridistribuirlo mantenendo la stessa licenza, i crediti e il codice sorgente pubblico. È
fornito senza alcuna garanzia. © 2026 ernestomicco2026-cell e gli autori dei contributi.
Parti di terzi: la chiave di firma «platform» di prova di AOSP (Android Open Source Project, Apache License 2.0),
usata solo per firmare l'edizione di sistema. Marchi e loghi di MG e SAIC restano dei loro proprietari.

**EN:** MG4 Task Manager is free software, released under the [GNU GPL-3.0 or later](LICENSE) license: you may use,
study, modify and redistribute it, keeping the same license, the credits and the source code public. It comes with no
warranty. © 2026 ernestomicco2026-cell and the authors of the contributions.
Third-party parts: the AOSP (Android Open Source Project) test "platform" signing key, Apache License 2.0, used only
to sign the system edition. MG and SAIC trademarks and logos belong to their owners.
