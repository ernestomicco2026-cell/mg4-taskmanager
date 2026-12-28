// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import java.io.File;

/**
 * Aggiornamenti in background (all'accensione e ogni 6 ore).
 * 1.5, regola di tutte le app MG4: il controllo della versione (pochi byte) si fa con qualunque rete; lo
 * scaricamento automatico solo in Wi-Fi. Con la connessione dati dell'auto arriva solo una notifica che chiede l'ok,
 * con il peso dell'APK, e un lavoro NETWORK_TYPE_UNMETERED lo scarica da solo appena c'è il Wi-Fi.
 * Scaricato l'APK: con ADB si installa da solo; senza ADB una notifica chiede un tocco.
 */
public class UpdateJobService extends JobService {

    private static final int JOB_PERIODIC = 1;
    private static final int JOB_SOON = 2;
    static final int JOB_WIFI = 3;
    /** 1.5.4: ripresa dell'invio dei log dopo un errore di rete (sopravvive alla chiusura del processo). */
    static final int JOB_LOG = 4;
    static final int NOTIF_ID = 2;
    static final String EXTRA_DATA_OFFER = "update_data_offer";

    /** Programma il controllo periodico (idempotente) e uno a breve, se è passato abbastanza tempo. */
    public static void schedule(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return;
        ComponentName cn = new ComponentName(c, UpdateJobService.class);
        if (js.getPendingJob(JOB_PERIODIC) == null) {
            js.schedule(new JobInfo.Builder(JOB_PERIODIC, cn)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)   // solo il controllo: pochi byte
                    .setPeriodic(6L * 60 * 60 * 1000)
                    .setPersisted(true)
                    .build());
        }
        if (Updater.dueForAutoCheck(c) && js.getPendingJob(JOB_SOON) == null) {
            js.schedule(new JobInfo.Builder(JOB_SOON, cn)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setMinimumLatency(90 * 1000) // lascia il tempo all'auto di finire l'avvio
                    .setOverrideDeadline(30L * 60 * 1000)
                    .build());
        }
    }

    /** Scaricamento appena c'è il Wi-Fi (NETWORK_TYPE_UNMETERED), dopo un controllo fatto con i dati dell'auto. */
    static void scheduleWifi(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null || js.getPendingJob(JOB_WIFI) != null) return;
        js.schedule(new JobInfo.Builder(JOB_WIFI, new ComponentName(c, UpdateJobService.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
                .setPersisted(true)
                .build());
    }

    /** 1.5.4: riprova l'invio dei log tra 10 minuti, appena c'è una rete qualsiasi. Idempotente. */
    static void scheduleLogRetry(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null || js.getPendingJob(JOB_LOG) != null) return;
            js.schedule(new JobInfo.Builder(JOB_LOG, new ComponentName(c, UpdateJobService.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setMinimumLatency(LogSend.EVERY_MS)
                    .setPersisted(true)
                    .build());
        } catch (Throwable ignored) {
        }
    }

    static boolean logRetryPending(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            return js != null && js.getPendingJob(JOB_LOG) != null;
        } catch (Throwable e) {
            return false;
        }
    }

    /** Per la verifica nel log: lavori programmati e loro rete. */
    static String jobsState(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return "JobScheduler assente";
        StringBuilder sb = new StringBuilder();
        JobInfo p = js.getPendingJob(JOB_PERIODIC), w = js.getPendingJob(JOB_WIFI);
        sb.append("controllo ").append(p == null ? "non programmato" : net(p.getNetworkType()));
        sb.append(" · scaricamento automatico ").append(w == null ? "nessuno in attesa" : net(w.getNetworkType()));
        return sb.toString();
    }

    private static String net(int t) {
        return t == JobInfo.NETWORK_TYPE_UNMETERED ? "solo Wi-Fi" : t == JobInfo.NETWORK_TYPE_ANY ? "qualsiasi rete" : "rete " + t;
    }

    @Override
    public boolean onStartJob(final JobParameters params) {
        if (params.getJobId() == JOB_LOG) {   // 1.5.4: ripresa dell'invio dei log
            LogSend.maybeAuto(getApplicationContext());
            return false;
        }
        LogSend.maybeAuto(getApplicationContext());   // 1.5.4: righe rimaste da inviare, anche senza nuovi eventi
        final boolean wifiJob = params.getJobId() == JOB_WIFI;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    runCheck(getApplicationContext(), wifiJob);
                } catch (Exception e) {
                    Diag.daily(getApplicationContext(), "upd_err", "aggiornamento: controllo non riuscito (" + e.getMessage() + ")");
                }
                jobFinished(params, false);
            }
        }, "update-check").start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }

    static void runCheck(Context c, boolean wifiJob) throws Exception {
        L.init(c);
        if (!Updater.autoEnabled(c)) return;
        if (Officina.attiva(c)) {   // 1.5.4: in officina niente controllo, scaricamento o installazione
            Diag.daily(c, "upd_officina", "aggiornamento: rimandato (officina comune attiva)");
            return;
        }
        Updater.Release r = Updater.pending(c);
        if (r == null) {
            r = Updater.checkNewer(c);   // pochi byte: si fa con qualunque rete
            if (r == null) return;
            String net = Net.kind(c);
            if (!Net.WIFI.equals(net)) {
                // dati dell'auto: niente scaricamento automatico, si chiede (anche per gli aggiornamenti obbligatori)
                if (!r.tag.equals(Adb.prefs(c).getString("data_asked", ""))) {
                    Adb.prefs(c).edit().putString("data_asked", r.tag).apply();
                    Diag.event(c, "aggiornamento.rete: " + net + " · " + r.tag + " (" + r.size + " byte) · chiesto");
                    notifyData(c, r);
                }
                scheduleWifi(c);
                return;
            }
            Updater.download(c, r, null);
            Updater.setPending(c, r);
            Diag.event(c, "aggiornamento.rete: wifi · " + r.tag + " scaricata da sola" + (wifiJob ? " (arrivato il Wi-Fi)" : ""));
        }
        File apk = Updater.downloadedFile(c);
        if (Updater.autoInstall(c)) {
            try {
                Adb.exec(c, "true", null);
                // Silenzioso; riapre l'app solo se era sullo schermo
                Updater.install(c, apk, null, MainActivity.visible);
                Diag.event(c, "aggiornamento: installazione di " + r.tag + " con ADB");
                return;
            } catch (java.io.IOException noAdb) {
                // senza ADB serve un tocco: notifica qui sotto
            }
        }
        notifyReady(c, r);
    }

    private static NotificationManager channel(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("updates", L.s(S.ch_updates), NotificationManager.IMPORTANCE_DEFAULT));
        return nm;
    }

    private static void notifyReady(Context c, Updater.Release r) {
        NotificationManager nm = channel(c);
        Intent open = new Intent(c, MainActivity.class).putExtra(MainActivity.EXTRA_INSTALL_UPDATE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, "updates")
                .setSmallIcon(KeyMonitorService.ICON)
                .setContentTitle(L.f(S.up_notify_ready_title, r.tag))
                .setContentText(L.s(S.up_notify_ready_text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        nm.notify(NOTIF_ID, n);
    }

    /** Con i dati dell'auto: notifica con il peso; il tocco apre la finestra che chiede l'ok. */
    private static void notifyData(Context c, Updater.Release r) {
        NotificationManager nm = channel(c);
        Intent open = new Intent(c, MainActivity.class).putExtra(EXTRA_DATA_OFFER, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 2, open, PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, "updates")
                .setSmallIcon(KeyMonitorService.ICON)
                .setContentTitle(L.f(S.up_notify_data_title, r.tag))
                .setContentText(L.f(S.up_notify_data_text, Net.size(r.size)))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        nm.notify(NOTIF_ID, n);
    }
}
