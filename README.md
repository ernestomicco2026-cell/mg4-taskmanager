# MG4 Task Manager

<p align="center"><img src="docs/hero-1.5.3.png" alt="MG4 Task Manager per SWI68, SWI69, SWI132 e SWI133, tema notte e giorno (simulazione) · MG4 Task Manager for SWI68, SWI69, SWI132 and SWI133, night and day theme (mock-up)" width="100%"></p>

<p align="center">
<b>Task manager per l'infotainment MG4: vedi le app aperte e le chiudi davvero</b><br>
<i>Task manager for the MG4 infotainment: see the open apps and really close them</i>
</p>

<p align="center">
<a href="releases/MG4-TaskManager-system-1.5.3.apk"><img alt="Scarica / Download 1.5.3" src="https://img.shields.io/badge/Scarica%20%2F%20Download-1.5.3-2ea44f?style=for-the-badge&logo=android&logoColor=white"></a>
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
<td width="50%" valign="top"><img src="docs/principale-1.5.3-notte.png" alt="Le app aperte" width="100%"><br>
<sub><b>Le app aperte, con Chiudi e Chiudi tutto</b> · <i>Open apps, with Close and Close all</i></sub></td>
<td width="50%" valign="top"><img src="docs/impostazioni-app-1.5.3-giorno.png" alt="Impostazioni, App" width="100%"><br>
<sub><b>Quali app vedere e chiudere</b> · <i>Which apps to show and close</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/impostazioni-tasto-1.5.3-notte.png" alt="Impostazioni, Tasto al volante" width="100%"><br>
<sub><b>Tasto al volante</b> · <i>Steering-wheel button</i></sub></td>
<td width="50%" valign="top"><img src="docs/impostazioni-disinstalla-1.5.3-giorno.png" alt="Impostazioni, Disinstalla app" width="100%"><br>
<sub><b>Disinstalla le app installate da te</b> · <i>Uninstall the apps you installed</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/impostazioni-aspetto-1.5.3-notte.png" alt="Impostazioni, Aspetto e lingua" width="100%"><br>
<sub><b>Tema e 8 lingue</b> · <i>Theme and 8 languages</i></sub></td>
<td width="50%" valign="top"><img src="docs/impostazioni-sistema-fondo-1.5.3-giorno.png" alt="Impostazioni, Sistema" width="100%"><br>
<sub><b>Licenza e Disinstalla Task Manager</b> · <i>License and Uninstall Task Manager</i></sub></td>
</tr>
</table>

<sub>Simulazioni della grafica, valori di esempio · Design mock-ups, example values.</sub>

Video: [MG4 Task Manager su YouTube · on YouTube](https://youtu.be/fYtzuTELNVg)

## Quale versione installare? / Which version should I install?

Ci sono **due edizioni: installane una sola** · There are **two editions: install only one**.

| Edizione · Edition | File | Per chi · For whom |
|---|---|---|
| **Di sistema (consigliata)** · **System (recommended)** | [`MG4-TaskManager-system-1.5.3.apk`](releases/MG4-TaskManager-system-1.5.3.apk) | chiusura istantanea e lista completa, nessun permesso da attivare · instant closing and full list, no permissions to enable |
| Normale · Normal | [`MG4-TaskManager-1.5.3.apk`](releases/MG4-TaskManager-1.5.3.apk) | app senza privilegi: chiusura istantanea solo con ADB attivo · no privileges: instant closing only with ADB on |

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
- Colori e tema giorno/notte del launcher MG4; icone delle app MG4 chiare o scure secondo il tema.
- **8 lingue:** italiano, inglese, spagnolo, tedesco, francese, portoghese, polacco e turco. Segue la lingua
  dell'auto; si cambia in **Impostazioni → Aspetto e lingua**.

| Impostazioni | Cosa trovi |
|---|---|
| **App** | app di sistema, ordine della lista, cosa mostrare, app escluse da «Chiudi tutto» |
| **Tasto al volante** | imposta o togli il tasto, «solo pressione lunga» |
| **Disinstalla app** | tutte le app installate da te |
| **Aspetto e lingua** | tema automatico, giorno o notte; lingua |
| **Sistema** | modalità ed edizione, accessibilità, aggiornamenti, log, licenza, «Disinstalla Task Manager» |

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
adb install -r -f MG4-TaskManager-system-1.5.3.apk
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

Prima di installare controlla che il file sia proprio quello pubblicato. In **Impostazioni → Sistema** puoi spegnere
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

#### 1.5.3

La 1.5.1 e la 1.5.2 non sono mai uscite: la 1.5.3 le contiene tutte e due.

**Novità**
- Nuova icona nello stile delle altre app MG4, chiara col tema giorno e scura col tema notte.
- X e ingranaggio uguali in tutte le app MG4: tasti grandi in alto a destra, X tonda nelle impostazioni.
- Le icone delle app MG4 nella lista sono chiare o scure secondo il tema e cambiano subito col tema.
- Nuova voce **Licenza** in Impostazioni → Sistema, con il testo completo leggibile anche senza internet.

**Correzioni**
- Le app 360 (MG4 Vista e le altre che sostituiscono la telecamera) non si chiudono più, nemmeno con «Chiudi tutto»:
  in retromarcia la telecamera si apre sempre. Protette anche le app MG4 che lavorano in sottofondo (Clima, Radio,
  ADB, Voice, Store, Games).
- Aggiornamenti più sicuri: se il file scaricato non è quello pubblicato, l'app lo scarta.
- I log ora partono davvero; se l'invio non riesce, l'app riprova dopo 10 minuti.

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
- Colours and day/night theme of the MG4 launcher; MG4 app icons light or dark according to the theme.
- **8 languages:** Italian, English, Spanish, German, French, Portuguese, Polish and Turkish. It follows the car's
  language; change it in **Settings → Look and language**.

| Settings | What you find |
|---|---|
| **Apps** | system apps, list order, what to show, apps excluded from "Close all" |
| **Steering-wheel button** | set or remove the button, "long-press only" |
| **Uninstall apps** | all the apps you installed |
| **Look and language** | automatic, day or night theme; language |
| **System** | mode and edition, accessibility, updates, logs, license, "Uninstall Task Manager" |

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
adb install -r -f MG4-TaskManager-system-1.5.3.apk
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

Before installing it checks that the file is exactly the published one. In **Settings → System** you can turn the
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

#### 1.5.3

1.5.1 and 1.5.2 were never released: 1.5.3 contains both of them.

**New**
- New icon in the style of the other MG4 apps, light with the day theme and dark with the night theme.
- X and gear the same in every MG4 app: large buttons at the top right, round X in Settings.
- MG4 app icons in the list are light or dark according to the theme and change as soon as the theme does.
- New **License** item in Settings → System, with the full text readable even offline.

**Fixes**
- 360 apps (MG4 Vista and the others that replace the camera) are no longer closed, not even with "Close all": the
  camera always opens in reverse. MG4 apps that work in the background (Clima, Radio, ADB, Voice, Store, Games) are
  protected too.
- Safer updates: if the downloaded file isn't the published one, the app discards it.
- Logs are now actually sent; if sending fails, the app tries again after 10 minutes.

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
