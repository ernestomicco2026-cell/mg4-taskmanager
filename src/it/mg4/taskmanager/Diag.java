// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * Diagnostica di MG4 Task Manager (1.5, come le altre app MG4). Righe "chiave: valore", sempre in italiano,
 * scritte anche nel log di Android con l'etichetta MG4TaskManager (MG4 Collaudo le legge da lì).
 * Gli eventi restano in files/eventi.txt (ultime 400 righe), così sopravvivono a un riavvio o a un crash.
 * Niente dati personali: dei pacchetti chiusi si scrive il conteggio; per nome solo le app MG4 e di sistema.
 */
final class Diag {
    static final String TAG = "MG4TaskManager";
    private static final int MAX = 400;

    private static final ArrayDeque<String> EVENTS = new ArrayDeque<String>();
    private static boolean loaded;

    private Diag() {
    }

    static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("tm_diag", Context.MODE_PRIVATE);
    }

    /** Codice dell'installazione (8 cifre esadecimali), per la cartella dei log. Niente di personale. */
    static String installId(Context c) {
        String id = sp(c).getString("id", "");
        if (!id.matches("[0-9a-f]{8}")) {
            id = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            sp(c).edit().putString("id", id).apply();
        }
        return id;
    }

    /** Una riga di diagnostica. Fa partire l'invio automatico se è il momento (al massimo ogni 10 minuti). */
    static void event(Context c, String what) {
        eventQuiet(c, what);
        LogSend.maybeAuto(c);
    }

    /** Come event, ma senza invio automatico (per le righe scritte dall'invio stesso). */
    static synchronized void eventQuiet(Context c, String what) {
        Context app = c.getApplicationContext();
        load(app);
        String line = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(new Date()) + "  " + what;
        Log.i(TAG, what);
        EVENTS.addLast(line);
        while (EVENTS.size() > MAX) EVENTS.removeFirst();
        SharedPreferences p = sp(app);
        p.edit().putLong("seq", p.getLong("seq", 0) + 1).apply();
        save(app);
    }

    /** Una riga al giorno per chiave: per gli errori che si ripetono (es. ponte che non accetta la cartella). */
    static void daily(Context c, String key, String what) {
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        SharedPreferences p = sp(c);
        if (day.equals(p.getString("day_" + key, ""))) return;
        p.edit().putString("day_" + key, day).apply();
        eventQuiet(c, what);
    }

    static boolean unsent(Context c) {
        SharedPreferences p = sp(c);
        return p.getLong("seq", 0) != p.getLong("sent_seq", -1);
    }

    static void markSent(Context c, long seq) {
        sp(c).edit().putLong("sent_seq", seq).apply();
    }

    static long seq(Context c) {
        return sp(c).getLong("seq", 0);
    }

    /** Testo completo da inviare: stato dell'app, verifiche, eventi. */
    static synchronized String text(Context c) {
        Context app = c.getApplicationContext();
        load(app);
        StringBuilder sb = new StringBuilder();
        sb.append("MG4 Task Manager ").append(Updater.currentName(app)).append(" · ")
                .append(new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(new Date())).append('\n');
        sb.append("modello: ").append(Model.get(app)).append(" (").append(Model.how(app)).append(") · software ")
                .append(Model.software().isEmpty() ? "?" : Model.software()).append('\n');
        sb.append("edizione: ").append(Updater.isSystemEdition(app) ? "di sistema" : "normale")
                .append(" · modalità: ").append(sp(app).getString("mode", "?"))
                .append(" · accessibilità: ").append(KeyService.running ? "attiva" : "non attiva").append('\n');
        String chosen = L.chosen(app);
        sb.append("lingua: ").append(L.code()).append(" (scelta: ").append(chosen.isEmpty() ? "automatica" : chosen)
                .append(") · tema: ").append(Adb.prefs(app).getString(Pal.THEME_PREF, "auto")).append('\n');
        sb.append("aggiornamenti: controllo ").append(Updater.autoEnabled(app) ? "acceso" : "spento")
                .append(", installa da solo ").append(Updater.autoInstall(app) ? "sì" : "no").append('\n');
        sb.append("log: invio automatico ").append(LogSend.autoEnabled(app) ? "acceso" : "spento")
                .append(" · ultimo invio ").append(LogSend.lastResult(app)).append('\n');
        sb.append("\n== VERIFICHE ==\n").append(Verifiche.all(app)).append('\n');
        sb.append("\n== EVENTI ==\n");
        for (String e : EVENTS) sb.append(e).append('\n');
        return sb.toString();
    }

    private static File file(Context c) {
        return new File(c.getFilesDir(), "eventi.txt");
    }

    private static void load(Context c) {
        if (loaded) return;
        loaded = true;
        try {
            File f = file(c);
            if (!f.exists()) return;
            FileInputStream in = new FileInputStream(f);
            try {
                byte[] b = new byte[(int) Math.min(f.length(), 512 * 1024)];
                int n = 0, r;
                while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
                for (String l : new String(b, 0, n, "UTF-8").split("\n")) if (!l.isEmpty()) EVENTS.addLast(l);
            } finally {
                in.close();
            }
            while (EVENTS.size() > MAX) EVENTS.removeFirst();
        } catch (Throwable ignored) {
        }
    }

    private static void save(Context c) {
        try {
            StringBuilder sb = new StringBuilder();
            for (String e : EVENTS) sb.append(e).append('\n');
            FileOutputStream o = new FileOutputStream(file(c));
            try {
                o.write(sb.toString().getBytes("UTF-8"));
            } finally {
                o.close();
            }
        } catch (Throwable e) {
            Log.w(TAG, "diagnostica: " + e);
        }
    }
}
