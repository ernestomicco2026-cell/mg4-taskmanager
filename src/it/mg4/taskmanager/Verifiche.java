// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.Context;
import android.util.DisplayMetrics;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.5: controlli automatici delle novità, con esito ✓ / ✗ / «non disponibile su questa auto» (che non conta come
 * errore). Stanno in cima alla diagnostica inviata e si scrivono nel log all'avvio. Testi in italiano: servono ai log.
 */
final class Verifiche {
    static final String SI = "✓", NO = "✗", ND = "non disponibile su questa auto";

    private Verifiche() {
    }

    /** Le 8 lingue: ogni lingua ha i suoi testi (titolo di Sistema e app) e la lingua in uso è quella giusta. */
    static String lingue(Context c) {
        StringBuilder missing = new StringBuilder();
        int ok = 0;
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (String lang : L.CODES) {
            String t = L.in(c, lang, S.sec_uninstall);
            if (t.isEmpty()) missing.append(missing.length() > 0 ? "," : "").append(lang);
            else {
                ok++;
                seen.add(t);
            }
        }
        String chosen = L.chosen(c);
        String expect = L.resolve(chosen);
        boolean right = expect.equals(L.code());
        String tail = " (in uso " + L.code() + ", scelta " + (chosen.isEmpty() ? "automatica, sistema " + L.systemLanguage() : chosen) + ")";
        if (missing.length() > 0) return NO + " mancano i testi di " + missing + tail;
        if (seen.size() < 7) return NO + " testi uguali in troppe lingue (" + seen.size() + " diversi su 8)" + tail;
        if (!right) return NO + " lingua in uso " + L.code() + " invece di " + expect + tail;
        return SI + " " + ok + "/8 lingue" + tail;
    }

    /** Modalità di chiusura: quella in uso e se ha quello che le serve. */
    static String modalita(Context c) {
        boolean system = Updater.isSystemEdition(c);
        String mode = Diag.sp(c).getString("mode", "?");
        if (SysPriv.available(c)) return SI + " sistema: permesso di chiusura concesso dalla firma" + (system ? "" : " (strano: edizione normale)");
        if (system) return NO + " edizione di sistema ma permesso di chiusura assente (firma non riconosciuta dall'auto)";
        if ("completa (ADB)".equals(mode)) return SI + " completa: ADB raggiungibile";
        if (KeyService.running) return SI + " base: accessibilità attiva, chiusura con «Forza interruzione»";
        return NO + " base senza accessibilità: si chiudono solo le app in background";
    }

    /** Tasto al volante: impostato e con il suo ascolto acceso. */
    static String tasto(Context c) {
        String src = Adb.prefs(c).getString("key_src", null);
        if (src == null) return ND + " (nessun tasto impostato)";
        if (KeyHub.SRC_A11Y.equals(src)) return KeyService.running ? SI + " tramite accessibilità, servizio attivo"
                : NO + " tramite accessibilità, ma il servizio è spento";
        return KeyMonitorService.running ? SI + " tramite getevent, ascolto attivo" : NO + " tramite getevent, ascolto spento";
    }

    /** Elenco protetto: le app dell'auto installate sono tutte protette (non si chiudono, non si disinstallano). */
    static String protette(Context c) {
        List<String> inst = Protect.installed(c);
        if (inst.isEmpty()) return ND + " (nessuna app dell'auto trovata: non è un'infotainment MG4?)";
        int bad = 0;
        for (String p : inst) if (!Protect.isProtected(c, p) || Uninstall.allowed(c, p)) bad++;
        String home = Tasks.homePackage(c.getPackageManager());
        boolean homeOk = home == null || Protect.isProtected(c, home);
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < inst.size() && i < 40; i++) {
            if (Protect.loggable(c, inst.get(i))) names.append(names.length() > 0 ? "," : "").append(inst.get(i));
        }
        if (home != null && !Protect.loggable(c, home)) home = "di terzi";   // 1.5.2: niente nomi di app non di sistema
        // 1.5.2: app 360 presenti e protette (MG4 Vista e simili non si chiudono mai)
        List<String> cam = Protect.cam360Installed(c);
        int camBad = 0;
        for (String p : cam) if (!Protect.isProtected(c, p)) camBad++;
        List<String> camNames = new ArrayList<String>();
        int camOthers = 0;
        for (String p : cam) {
            if (Protect.loggable(c, p)) camNames.add(p);
            else camOthers++;   // app di terzi: solo contate, mai il nome
        }
        if (camOthers > 0) camNames.add(camOthers + " app 360 non MG4");
        String cams = (camBad > 0 ? NO : SI) + " app 360 presenti e protette: " + (cam.isEmpty() ? "nessuna installata" : join(camNames));
        List<String> off = Protect.saicReceiversOff(c);
        String offs = " · ricevitori SAIC spenti: " + (off.isEmpty() ? "nessuno" : off.size() + " (" + join(off.size() > 6 ? off.subList(0, 6) : off) + (off.size() > 6 ? ", …" : "") + ")");
        if (bad > 0 || !homeOk) return NO + " " + bad + " app dell'auto non protette" + (homeOk ? "" : ", home " + home + " non protetta") + " · " + cams + offs;
        return (camBad > 0 ? NO : SI) + " " + inst.size() + " app dell'auto protette, home " + home + " · " + cams + offs + " · " + names;
    }

    private static String join(List<String> l) {
        StringBuilder sb = new StringBuilder();
        for (String s : l) sb.append(sb.length() > 0 ? ", " : "").append(s);
        return sb.toString();
    }

    /** Rete degli aggiornamenti: lavori programmati e connessione di adesso. */
    static String rete(Context c) {
        String jobs = UpdateJobService.jobsState(c);
        boolean ok = jobs.startsWith("controllo qualsiasi rete") && !jobs.contains("scaricamento automatico qualsiasi rete");
        if (!Updater.autoEnabled(c)) return ND + " (controllo automatico spento) · connessione " + Net.kind(c);
        return (ok ? SI : NO) + " " + jobs + " · connessione " + Net.kind(c);
    }

    /** Invio dei log: chiave del ponte presente nell'APK e ultimo esito. */
    static String log(Context c) {
        // 1.5.3: prima di tutto se nell'APK c'è la chiave del ponte (solo sì/no, mai la chiave) e l'ultimo invio riuscito
        String head = "chiave del ponte nell'APK: " + (LogSend.configured() ? "sì" : "no")
                + " · ultimo invio riuscito: " + LogSend.lastOk(c);
        if (!LogSend.configured()) return NO + " " + head;
        String last = LogSend.lastResult(c);
        if (last.contains("non accetta") || last.contains("rifiuta")) return NO + " " + head + " · " + last;
        long pausa = Diag.sp(c).getLong("pause_until", 0) - System.currentTimeMillis();
        int fails = Diag.sp(c).getInt("fail_count", 0);
        // 1.5.4: dopo un errore la ripresa è programmata (lavoro che aspetta la rete), niente blocchi
        boolean ripresa = UpdateJobService.logRetryPending(c);
        boolean ok = last.contains("riuscito") || "mai".equals(last) || (fails > 0 && ripresa);
        return (ok ? SI : NO) + " " + head + " · automatico "
                + (LogSend.autoEnabled(c) ? "acceso" : "spento") + " · ultimo tentativo " + last
                + " · tentativi non riusciti di fila " + fails + " · ripresa " + (ripresa ? "programmata" : "non serve")
                + (pausa > 0 ? " · in pausa ancora " + (pausa / 60000) + " min" : "");
    }

    /** 1.5.3: righe calcolate dalla schermata principale dopo il disegno (posizioni dei tasti, icone delle schede). */
    static volatile String tasti = "non disponibile (schermata principale non ancora disegnata)";
    static volatile String icone = "non disponibile (elenco non ancora mostrato)";

    /**
     * 1.5.3, verifica.licenza: il testo completo della GPL dentro l'APK (assets/LICENSE) si apre e la voce «Licenza»
     * c'è in Impostazioni → Sistema (il suo testo esiste nella lingua in uso).
     */
    static String licenza(Context c) {
        try {
            String txt = License.read(c);
            boolean gpl = txt.contains("GNU GENERAL PUBLIC LICENSE") && txt.contains("Version 3");
            String voce = L.s(S.s_license);
            if (!gpl) return NO + " assets/LICENSE non è la GPL-3.0 (" + txt.length() + " caratteri)";
            if (voce == null || voce.isEmpty()) return NO + " voce Licenza senza testo";
            return SI + " assets/LICENSE " + txt.length() + " caratteri (GPL-3.0), voce «" + voce + "» in Sistema";
        } catch (Throwable e) {
            return NO + " assets/LICENSE non si apre (" + e.getClass().getSimpleName() + ")";
        }
    }

    /** Schermo: misure e scala rispetto alla schermata di progetto 1920×720. */
    static String schermo(Context c) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int w = dm.widthPixels, h = dm.heightPixels;
        boolean ok = w >= 1200 && w >= h;
        return (ok ? SI : NO) + " " + w + "×" + h + " (scala " + String.format(java.util.Locale.US, "%.2f",
                Math.min(w / 1920f, h / 720f)) + ")";
    }

    /**
     * Tema: 1.5.4 «verifica.tema»: valore di «mg4_tema», uiMode del sistema, tema in uso, fonte, osservatore.
     */
    static String tema(Context c) {
        String[] src = new String[1];
        boolean day = Pal.isDay(c, src);
        String key = Pal.launcherKey(c);
        boolean ui = (c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        boolean launcher = Regole.temaDalLauncher(key);
        boolean coerente = !launcher || day == "giorno".equals(key.trim());
        return (coerente && Pal.observerOn() ? SI : NO) + " mg4_tema «" + (key.isEmpty() ? "vuota" : key) + "» · uiMode "
                + (ui ? "notte" : "giorno") + " · in uso " + (day ? "giorno" : "notte") + " · fonte "
                + Pal.sourceShort(c) + " (" + src[0] + ") · osservatore " + (Pal.observerOn() ? "registrato" : "NON registrato");
    }

    /** 1.5.4, verifica.officina. */
    static String officina(Context c) {
        return Officina.verifica(c);
    }

    /** 1.5.4, verifica.salta: versione saltata in MG4 Store e cosa ne fa il Task Manager. */
    static String salta(Context c) {
        String v = Updater.skipValue(c);
        if (v.isEmpty()) return SI + " nessuna versione saltata (mg4_salta_" + c.getPackageName() + " vuota)";
        String last = Updater.lastSkipped;
        return SI + " saltata la " + v + " in MG4 Store: quella e le più vecchie non si propongono"
                + (last.isEmpty() ? "" : " · ultima scartata " + last) + " · nessun aggiornamento obbligatorio nel Task Manager";
    }

    /** 1.5.4, verifica.novita: finestra Novità una volta per versione dopo un aggiornamento. */
    static String novita(Context c) {
        String v = Updater.currentName(c);
        String vista = Diag.sp(c).getString("novita_vista", "");
        String esito = Diag.sp(c).getString("novita_esito", "");
        int voci = MainActivity.newsFor(v).length;
        if (!v.equals(vista)) return SI + " non ancora aperta dopo l'aggiornamento a " + v + " · " + voci + " voci pronte"
                + (Officina.on ? " · rimandata (officina)" : "");
        return (voci >= 2 && voci <= 5 || esito.startsWith("prima") ? SI : NO) + " " + esito;
    }

    /** 1.5.1: icona sul modello di MG4 Energia (riquadro 96 dp): Android trova l'icona della densità dello schermo. */
    static String icona(Context c) {
        try {
            android.graphics.drawable.Drawable d = c.getPackageManager().getApplicationIcon(c.getPackageName());
            float dp = d.getIntrinsicWidth() / c.getResources().getDisplayMetrics().density;
            boolean ok = d.getIntrinsicWidth() > 0 && Math.abs(dp - 96f) <= 2f;
            return (ok ? SI : NO) + " " + d.getIntrinsicWidth() + "×" + d.getIntrinsicHeight() + " px = "
                    + Math.round(dp) + " dp (atteso 96 dp, densità " + c.getResources().getDisplayMetrics().densityDpi + ")";
        } catch (Throwable e) {
            return NO + " icona non leggibile (" + e.getClass().getSimpleName() + ")";
        }
    }

    /** Tutte le righe, per la diagnostica. */
    static String all(Context c) {
        return "verifica.lingue: " + lingue(c) + "\n"
                + "verifica.modalita: " + modalita(c) + "\n"
                + "verifica.tasto: " + tasto(c) + "\n"
                + "verifica.protette: " + protette(c) + "\n"
                + "verifica.rete_aggiornamenti: " + rete(c) + "\n"
                + "verifica.log: " + log(c) + "\n"
                + "verifica.schermo: " + schermo(c) + "\n"
                + "verifica.tema: " + tema(c) + "\n"
                + "verifica.icona: " + icona(c) + "\n"
                + "verifica.licenza: " + licenza(c) + "\n"
                + "verifica.tasti: " + tasti + "\n"
                + "verifica.icone: " + icone + "\n"
                + "verifica.officina: " + officina(c) + "\n"
                + "verifica.salta: " + salta(c) + "\n"
                + "verifica.novita: " + novita(c);
    }

    /** All'avvio della schermata: le righe nel log di Android (MG4 Collaudo le legge da lì). */
    static void toLog(Context c) {
        for (String line : all(c).split("\n")) android.util.Log.i(Diag.TAG, line);
    }
}
