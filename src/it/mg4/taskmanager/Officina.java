// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 1.5.4, regola «Officina comune» di tutte le app MG4. Una sola officina per tutte: Settings.Global
 * «mg4_officina_fino» (ms UTC come testo; vuota, «0», non numerica o passata = spenta) e «mg4_officina_da»
 * (pacchetto, solo per i log). Il Task Manager la legge all'avvio, la segue dal vivo (ContentObserver), all'accensione
 * e con un allarme alla scadenza; la può accendere e spegnere per tutte da Impostazioni → Sistema se ha
 * WRITE_SECURE_SETTINGS (edizione di sistema), altrimenti mostra solo lo stato e «Apri MG4 Store».
 * <p>
 * In officina il Task Manager lascia il tasto al volante: il servizio di accessibilità smette di filtrare i tasti
 * (nessun tasto trattenuto), l'ascolto getevent si ferma; niente aggiornamenti, niente finestra Novità, niente
 * notifiche. Non chiude né disattiva nessuna app. Alla fine tutto torna com'era, senza riavvio.
 * Settings.Global si legge anche prima dello sblocco; il Task Manager comunque non parte prima dello sblocco.
 */
final class Officina {
    static final String STORE = "com.mg4.store";
    private static final String STATO = "officina_stato";   // in Diag.sp: "on:<fine>" oppure "off"
    private static final int REQ_ALLARME = 41;

    /** Stato applicato adesso (per KeyService e KeyHub, senza leggere ogni volta il sistema). */
    static volatile boolean on;
    /** Ultima azione fatta per l'officina, per verifica.officina. */
    static volatile String azione = "nessuna (officina mai vista accesa)";
    private static volatile boolean osservatore;
    private static ContentObserver obs;

    private Officina() {
    }

    /** Valore grezzo della chiave ("" se assente o non leggibile). */
    static String chiave(Context c) {
        try {
            String v = Settings.Global.getString(c.getContentResolver(), Regole.OFFICINA_FINO);
            return v == null ? "" : v;
        } catch (Throwable e) {
            return "";
        }
    }

    static String da(Context c) {
        try {
            String v = Settings.Global.getString(c.getContentResolver(), Regole.OFFICINA_DA);
            if (v == null || v.trim().isEmpty()) return "app sconosciuta";
            // nei log mai nomi di app non di sistema: solo com.mg4.*, it.mg4.* e app di sistema
            return Protect.loggable(c, v.trim()) ? v.trim() : "un'altra app";
        } catch (Throwable e) {
            return "app sconosciuta";
        }
    }

    static boolean attiva(Context c) {
        return Regole.officinaAttiva(chiave(c), System.currentTimeMillis());
    }

    static long fine(Context c) {
        return Regole.officinaFine(chiave(c));
    }

    /** Può scrivere la chiave comune? (WRITE_SECURE_SETTINGS: edizione di sistema, firma platform) */
    static boolean puoScrivere(Context c) {
        return c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED;
    }

    /** Accende l'officina per tutte le app MG4 per 1, 3 o 7 giorni. false se non si può scrivere. */
    static boolean accendi(Context c, int giorni) {
        if (!puoScrivere(c)) {
            Diag.event(c, "officina.stato: non accesa (manca WRITE_SECURE_SETTINGS) · si accende da MG4 Store");
            return false;
        }
        long fine = Regole.officinaFineDopo(System.currentTimeMillis(), giorni);
        try {
            Settings.Global.putString(c.getContentResolver(), Regole.OFFICINA_DA, c.getPackageName());
            boolean ok = Settings.Global.putString(c.getContentResolver(), Regole.OFFICINA_FINO, String.valueOf(fine));
            applica(c, "comando");
            return ok;
        } catch (Throwable e) {
            Diag.event(c, "officina.stato: scrittura non riuscita (" + e.getClass().getSimpleName() + ")");
            return false;
        }
    }

    /** «Termina»: scrive «0» per tutte le app MG4. */
    static boolean termina(Context c) {
        if (!puoScrivere(c)) {
            Diag.event(c, "officina.stato: non terminata (manca WRITE_SECURE_SETTINGS) · si termina da MG4 Store");
            return false;
        }
        try {
            Settings.Global.putString(c.getContentResolver(), Regole.OFFICINA_DA, c.getPackageName());
            boolean ok = Settings.Global.putString(c.getContentResolver(), Regole.OFFICINA_FINO, "0");
            applica(c, "comando");
            return ok;
        } catch (Throwable e) {
            Diag.event(c, "officina.stato: scrittura non riuscita (" + e.getClass().getSimpleName() + ")");
            return false;
        }
    }

    /** Osservatore per tutta la vita del processo (da App.onCreate). */
    static synchronized void osserva(final Context c) {
        if (obs != null) return;
        final Context app = c.getApplicationContext();
        try {
            obs = new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    applica(app, "chiave cambiata");
                }
            };
            app.getContentResolver().registerContentObserver(Settings.Global.getUriFor(Regole.OFFICINA_FINO), false, obs);
            osservatore = true;
        } catch (Throwable e) {
            obs = null;
            osservatore = false;
        }
        passaggioVecchia(app);
        applica(app, "avvio");
    }

    /**
     * Passaggio dalla vecchia officina: il Task Manager non ha mai avuto un'officina propria, quindi non c'è niente da
     * passare né da cancellare. Una riga nel log, una sola volta.
     */
    private static void passaggioVecchia(Context c) {
        if (Diag.sp(c).getBoolean("officina_passaggio", false)) return;
        Diag.sp(c).edit().putBoolean("officina_passaggio", true).apply();
        Diag.eventQuiet(c, "officina.passaggio: nessuna officina propria da passare (il Task Manager non l'aveva)");
    }

    /**
     * Legge la chiave e, se lo stato è cambiato rispetto all'ultima volta, fa quello che serve. Idempotente: si può
     * chiamare da qualsiasi punto (avvio, osservatore, accensione, allarme, servizio di accessibilità).
     */
    static synchronized void applica(Context c, String perche) {
        Context app = c.getApplicationContext();
        long adesso = System.currentTimeMillis();
        String v = chiave(app);
        long fine = Regole.officinaFine(v);
        boolean attiva = fine > adesso;
        String prima = Diag.sp(app).getString(STATO, "off");
        String ora = attiva ? "on:" + fine : "off";
        on = attiva;
        if (attiva) {
            lasciaTasto(app);
            programmaFine(app, fine);
            if (!ora.equals(prima)) {
                // la riga «attiva» di oggi è già questa: la prossima domani (al massimo una riga al giorno)
                Diag.sp(app).edit().putString(STATO, ora).putString("day_officina_attiva",
                        new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date())).apply();
                Diag.event(app, "officina.stato = accesa da " + da(app) + " fino al " + data(fine) + " · " + azione);
            } else {
                Diag.daily(app, "officina_attiva", "officina.stato = attiva fino al " + data(fine) + " · " + azione);
            }
        } else {
            annullaFine(app);
            if (prima.startsWith("on")) {
                riprendiTasto(app);
                Diag.sp(app).edit().putString(STATO, "off").apply();
                String pk = Regole.officinaPercheSpenta(v, adesso);
                Diag.event(app, "officina.stato = spenta (" + ("Termina".equals(pk) ? "Termina da " + da(app) : pk)
                        + ") · " + azione + " · aggiornamenti ripresi");
                UpdateJobService.schedule(app);   // gli aggiornamenti rimandati ripartono con la regola normale
            }
        }
    }

    /** Il tasto al volante torna all'auto: niente filtro dei tasti, niente getevent, apprendimento annullato. */
    private static void lasciaTasto(Context c) {
        KeyHub.cancelLearning();
        boolean filtro = KeyService.setKeyFilter(false);
        boolean ge = false;
        if (KeyMonitorService.running) {
            try {
                KeyMonitorService.stop(c);
                ge = true;
            } catch (Throwable ignored) {
            }
        }
        try {   // niente notifiche degli aggiornamenti durante l'officina
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(UpdateJobService.NOTIF_ID);
        } catch (Throwable ignored) {
        }
        azione = "tasto al volante lasciato (" + (KeyService.running ? (filtro ? "filtro dei tasti spento" : "filtro dei tasti non cambiato")
                : "accessibilità spenta, nessun tasto trattenuto") + (ge ? ", ascolto getevent fermato" : "") + ")";
    }

    /** Fine dell'officina: il tasto torna com'era (filtro dei tasti, ascolto getevent se il tasto è di quel tipo). */
    private static void riprendiTasto(Context c) {
        boolean filtro = KeyService.setKeyFilter(true);
        boolean ge = false;
        if (KeyMonitorService.needed(c)) {
            try {
                KeyMonitorService.start(c);
                ge = true;
            } catch (Throwable ignored) {
            }
        }
        azione = "tasto al volante ripreso (" + (KeyService.running ? (filtro ? "filtro dei tasti riacceso" : "filtro dei tasti non cambiato")
                : "accessibilità spenta") + (ge ? ", ascolto getevent ripartito" : "") + ")";
    }

    private static PendingIntent allarme(Context c) {
        Intent i = new Intent(c, OfficinaReceiver.class).setAction(OfficinaReceiver.AZIONE);
        return PendingIntent.getBroadcast(c, REQ_ALLARME, i, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static void programmaFine(Context c, long fine) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.setExact(AlarmManager.RTC, fine + 1000, allarme(c));
        } catch (Throwable ignored) {
        }
    }

    private static void annullaFine(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(allarme(c));
        } catch (Throwable ignored) {
        }
    }

    /** Apre MG4 Store (per chi non può scrivere la chiave). false se lo Store non c'è. */
    static boolean apriStore(Context c) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(STORE);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    static String data(long ms) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(ms));
    }

    /** verifica.officina: chiave letta, permesso di scrivere, osservatore, stato attuale, cosa ha fatto l'app. */
    static String verifica(Context c) {
        String v = chiave(c);
        long adesso = System.currentTimeMillis();
        boolean att = Regole.officinaAttiva(v, adesso);
        String stato = att ? "attiva fino al " + data(Regole.officinaFine(v)) + " (da " + da(c) + ")"
                : "spenta (" + Regole.officinaPercheSpenta(v, adesso) + ")";
        boolean coerente = att == on && (!att || !KeyService.running || !KeyService.keyFilterOn());
        return (osservatore && coerente ? Verifiche.SI : Verifiche.NO) + " chiave «" + (v.isEmpty() ? "vuota" : v) + "» · "
                + "permesso di scrivere " + (puoScrivere(c) ? "sì" : "no (comando da MG4 Store)") + " · osservatore "
                + (osservatore ? "registrato" : "NON registrato") + " · stato " + stato + " · " + azione;
    }
}
