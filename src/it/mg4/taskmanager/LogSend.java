// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Invio della diagnostica nel repository privato dei log, come le altre app MG4:
 *   TASKMANAGER-<modello>/<codice installazione>/<aaaa-mm-gg>/<hh-mm-ss>-<motivo>.txt
 * I log passano dal ponte Cloudflare (Worker "mg4-log-ponte"), che imita l'API "contents" di GitHub: nell'app non c'è
 * nessun token GitHub. Chiave e indirizzo del ponte non sono nel codice: build.sh genera LogConfig da
 * tools/log-token.txt e tools/log-relay.txt (o MG4_LOG_TOKEN / MG4_LOG_RELAY), fuori da git, e lo cancella subito.
 * Invio automatico al massimo ogni 10 minuti e solo se c'è qualcosa di nuovo; si spegne in Impostazioni → Sistema.
 * Se il ponte rifiuta il percorso, l'invio automatico si ferma fino al giorno dopo e nel log resta una riga al giorno
 * con la risposta del ponte. Un invio automatico non riuscito per la rete si riprova dopo 10 minuti (1.5.1).
 */
final class LogSend {
    private static final String REPO = "ernestomicco2026-cell/mg4-launcher-logs";
    static final long EVERY_MS = 10 * 60 * 1000L;
    static final String PREF_AUTO = "log_auto";

    private static final Handler main = new Handler(Looper.getMainLooper());
    private static boolean scheduled, busy;
    /** Prima parte della risposta del ponte quando rifiuta (es. "percorso non ammesso"), per il log. */
    private static String lastReply = "";

    /** Esito dell'invio: testo per il log e per lo schermo. */
    interface Done {
        void done(boolean ok, String why);
    }

    private LogSend() {
    }

    static boolean configured() {
        return LogConfig.token().length() > 10 && LogConfig.relay().startsWith("https://");
    }

    static boolean autoEnabled(Context c) {
        return Adb.prefs(c).getBoolean(PREF_AUTO, true);
    }

    static String lastResult(Context c) {
        return Diag.sp(c).getString("last_send", "mai");
    }

    /** 1.5.3: data e ora dell'ultimo invio riuscito ("mai" se nessuno). */
    static String lastOk(Context c) {
        return Diag.sp(c).getString("last_ok", "mai");
    }

    /** Invio automatico: solo se acceso, configurato, c'è del nuovo, sono passati 10 minuti e il ponte non è in pausa. */
    static synchronized void maybeAuto(Context c) {
        final Context app = c.getApplicationContext();
        if (!autoEnabled(app) || !configured() || busy || !Diag.unsent(app)) return;
        SharedPreferences p = Diag.sp(app);
        long now = System.currentTimeMillis();
        long pausa = p.getLong("pause_until", 0);
        if (Regole.inPausa(pausa, now)) return;
        if (pausa > now) {   // 1.5.4: pausa «oltre domani» = orologio dell'auto tornato indietro: non vale
            p.edit().remove("pause_until").apply();
            Diag.eventQuiet(app, "log.invio: pausa non valida tolta (orologio dell'auto cambiato)");
        }
        // 1.5.4: un ultimo invio «nel futuro» (orologio tornato indietro) non blocca più l'invio per giorni
        long wait = Regole.attesaInvio(p.getLong("last_auto", 0), now, EVERY_MS);
        if (wait <= 0) {
            p.edit().putLong("last_auto", now).apply();
            send(app, "auto", null);
        } else if (!scheduled) {
            scheduled = true;
            main.postDelayed(new Runnable() {
                @Override
                public void run() {
                    synchronized (LogSend.class) {
                        scheduled = false;
                    }
                    maybeAuto(app);
                }
            }, wait + 1000);
        }
    }

    /** Invia adesso (in un thread a parte). done riceve l'esito sul thread principale; può essere null. */
    static void send(Context c, final String why, final Done done) {
        final Context app = c.getApplicationContext();
        synchronized (LogSend.class) {
            if (busy) {
                if (done != null) done.done(false, "invio già in corso");
                return;
            }
            busy = true;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    body();
                } catch (Throwable e) {   // 1.5.4: qualunque errore non lascia l'invio bloccato su «già in corso»
                    synchronized (LogSend.class) {
                        busy = false;
                    }
                    Diag.daily(app, "log_fail", "log.invio: errore interno (" + e.getClass().getSimpleName() + ")");
                    if ("auto".equals(why)) UpdateJobService.scheduleLogRetry(app);
                    final String m = e.getClass().getSimpleName();
                    if (done != null) main.post(new Runnable() {
                        @Override
                        public void run() {
                            done.done(false, m);
                        }
                    });
                }
            }

            private void body() {
                boolean ok = false;
                String res;
                if (!configured()) {
                    res = "invio dei log non configurato in questa versione";
                } else {
                    long seq = Diag.seq(app);
                    String text = Diag.text(app);
                    Date d = new Date();
                    String path = "TASKMANAGER-" + Model.get(app) + "/" + Diag.installId(app) + "/"
                            + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d) + "/"
                            + new SimpleDateFormat("HH-mm-ss", Locale.US).format(d) + "-" + why + ".txt";
                    int code;
                    try {
                        code = put(path, text.getBytes("UTF-8"));
                    } catch (Throwable e) {
                        code = -1;
                        res = "non inviato (" + e.getClass().getSimpleName() + ")";
                    }
                    if (code == 200 || code == 201 || code == 422) {
                        ok = true;
                        Diag.markSent(app, seq);
                        res = "riuscito";
                    } else if (code == 401) {
                        res = "chiave del ponte rifiutata (401)";
                    } else if (code == 400 || code == 403 || code == 404) {
                        // il ponte rifiuta il percorso: niente tentativi automatici fino a domani
                        res = "il ponte rifiuta il percorso (HTTP " + code + (lastReply.isEmpty() ? "" : ": " + lastReply) + ")";
                        Diag.sp(app).edit().putLong("pause_until", System.currentTimeMillis() + 24 * 3600_000L).apply();
                    } else if (code == 413) {
                        res = "troppo grande per il ponte (413)";
                    } else {
                        res = code > 0 ? "non inviato (HTTP " + code + ")" : "non inviato (rete)";
                    }
                }
                String stamp = new SimpleDateFormat("dd/MM HH:mm", Locale.US).format(new Date());
                Diag.sp(app).edit().putString("last_send", stamp + " " + res).apply();
                if (ok) Diag.sp(app).edit().putString("last_ok", stamp).apply();   // 1.5.3: per verifica.log
                if (ok) {
                    Diag.eventQuiet(app, "log.invio: riuscito (" + why + ")"
                            + (Diag.sp(app).getInt("fail_count", 0) > 0 ? " dopo " + Diag.sp(app).getInt("fail_count", 0) + " tentativi non riusciti" : ""));
                    Diag.sp(app).edit().putInt("fail_count", 0).apply();
                } else {
                    // 1.5.4: una sola riga al giorno se continua a fallire, qualunque sia il motivo
                    int n = Diag.sp(app).getInt("fail_count", 0) + 1;
                    Diag.sp(app).edit().putInt("fail_count", n).apply();
                    Diag.daily(app, "log_fail", "log.invio: " + res + " (" + why + ") · si riprova da solo");
                }
                synchronized (LogSend.class) {
                    busy = false;
                }
                // 1.5.1: un invio automatico non riuscito (rete non ancora pronta all'accensione, ponte occupato) si
                // riprova da solo dopo 10 minuti; prima si aspettava il prossimo evento. maybeAuto rispetta la pausa
                // di un giorno se il ponte ha rifiutato il percorso.
                if (!ok && "auto".equals(why)) {
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            maybeAuto(app);
                        }
                    });
                    // 1.5.4: ripresa anche se il processo si chiude (auto spenta): lavoro che aspetta la rete
                    UpdateJobService.scheduleLogRetry(app);
                }
                final boolean fok = ok;
                final String fres = res;
                if (done != null) main.post(new Runnable() {
                    @Override
                    public void run() {
                        done.done(fok, fres);
                    }
                });
            }
        }, "tm-log").start();
    }

    private static int put(String path, byte[] data) throws Exception {
        JSONObject body = new JSONObject();
        body.put("message", "log " + path);
        body.put("content", Base64.encodeToString(data, Base64.NO_WRAP));
        HttpURLConnection c = (HttpURLConnection) new URL(LogConfig.relay() + "/repos/" + REPO + "/contents/" + path).openConnection();
        c.setRequestMethod("PUT");
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setDoOutput(true);
        c.setRequestProperty("Authorization", "Bearer " + LogConfig.token());
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("User-Agent", "MG4TaskManager");
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        OutputStream o = c.getOutputStream();
        try {
            o.write(body.toString().getBytes("UTF-8"));
        } finally {
            o.close();
        }
        int code = c.getResponseCode();
        lastReply = "";
        if (code >= 400) {
            try {
                java.io.InputStream in = c.getErrorStream();
                if (in != null) {
                    byte[] buf = new byte[160];
                    int n = in.read(buf);
                    in.close();
                    if (n > 0) {
                        String s = new String(buf, 0, n, "UTF-8");
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"esito\"\\s*:\\s*\"([^\"]{1,60})\"").matcher(s);
                        lastReply = m.find() ? m.group(1) : "";
                    }
                }
            } catch (Throwable ignored) {
                lastReply = "";
            }
        }
        c.disconnect();
        return code;
    }
}
