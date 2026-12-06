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
 * Se il ponte rifiuta la cartella (non accetta ancora "TASKMANAGER-"), l'invio automatico si ferma fino al giorno
 * dopo e nel log resta una riga al giorno.
 */
final class LogSend {
    private static final String REPO = "ernestomicco2026-cell/mg4-launcher-logs";
    static final long EVERY_MS = 10 * 60 * 1000L;
    static final String PREF_AUTO = "log_auto";

    private static final Handler main = new Handler(Looper.getMainLooper());
    private static boolean scheduled, busy;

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

    /** Invio automatico: solo se acceso, configurato, c'è del nuovo, sono passati 10 minuti e il ponte non è in pausa. */
    static synchronized void maybeAuto(Context c) {
        final Context app = c.getApplicationContext();
        if (!autoEnabled(app) || !configured() || busy || !Diag.unsent(app)) return;
        SharedPreferences p = Diag.sp(app);
        long now = System.currentTimeMillis();
        if (now < p.getLong("pause_until", 0)) return;
        long wait = p.getLong("last_auto", 0) + EVERY_MS - now;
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
                        // il ponte non accetta (ancora) la cartella TASKMANAGER-: niente tentativi fino a domani
                        res = "il ponte non accetta la cartella TASKMANAGER- (HTTP " + code + ")";
                        Diag.sp(app).edit().putLong("pause_until", System.currentTimeMillis() + 24 * 3600_000L).apply();
                    } else if (code == 413) {
                        res = "troppo grande per il ponte (413)";
                    } else {
                        res = code > 0 ? "non inviato (HTTP " + code + ")" : "non inviato (rete)";
                    }
                }
                String stamp = new SimpleDateFormat("dd/MM HH:mm", Locale.US).format(new Date());
                Diag.sp(app).edit().putString("last_send", stamp + " " + res).apply();
                if (ok) Diag.eventQuiet(app, "log.invio: riuscito (" + why + ")");
                else Diag.daily(app, "log_" + res.hashCode(), "log.invio: " + res + " (" + why + ")");
                synchronized (LogSend.class) {
                    busy = false;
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
        c.disconnect();
        return code;
    }
}
