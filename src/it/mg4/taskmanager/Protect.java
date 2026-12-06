package it.mg4.taskmanager;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * App che servono all'auto (1.5): non si chiudono e non si disinstallano MAI, qualunque sia l'impostazione
 * «Escludi app di sistema» e qualunque sia la strada (schermata, «Chiudi tutto», ADB, accessibilità).
 * Pacchetti presi dai launcher MG4 SWI68/SWI133 (servizio veicolo SAIC, app hmi.*) e SWI69/SWI132 (CarService,
 * caradapter): launcher SAIC e MG4, clima, radio, telefono, 360, cluster, CarPlay e Android Auto (AllGo), servizi
 * SAIC, impostazioni, tasti fisici, oltre ai pezzi di Android. Ogni voce vale anche per i sottopacchetti
 * (base + "."), così copre le varianti dei quattro firmware.
 *
 * In più: chiudere a forza un'app spegne i suoi servizi di accessibilità (Android li toglie dall'elenco). Il Task
 * Manager li rimette subito dopo la chiusura (regola della 1.4: mai togliere i servizi di altre app), con la firma
 * di sistema o con ADB; in modalità base non può e lo scrive nel log.
 */
final class Protect {

    private static final String[] BASES = {
            // Android
            "android", "system", "com.android.systemui", "com.android.phone", "com.android.car", "com.android.server.telecom",
            "com.android.settings", "com.android.car.settings", "com.android.providers.settings", "com.android.bluetooth",
            "com.android.shell", "com.android.inputmethod.latin", "com.google.android.inputmethod.latin",
            "com.android.car.carlauncher", "com.android.se", "com.android.nfc", "com.android.packageinstaller",
            "com.google.android.packageinstaller", "com.android.settings.intelligence", "com.android.car.radio",
            // home: launcher SAIC (SWI68/SWI133 e SWI69/SWI132) e launcher MG4
            "com.saicmotor.hmi.launcher", "com.saicmotor.launcher", "com.mg4.launcher",
            // clima originale
            "com.saicmotor.hmi.hvac", "com.saicmotor.hvac",
            // radio
            "com.saicmotor.hmi.radio", "com.saicmotor.radio",
            // telefono
            "com.saicmotor.hmi.btcall", "com.saicmotor.btphone", "com.saicmotor.ecall",
            // telecamera 360 e retromarcia
            "com.saicmotor.hmi.aroundview", "com.saicmotor.avm", "com.saicmotor.evs", "com.saicmotor.360camera",
            // CarPlay e Android Auto (AllGo, tutti i firmware; gearhead se mai presente)
            "com.allgo", "com.google.android.projection.gearhead",
            // servizi SAIC, adattatore del CarService, quadro, impostazioni, tasti fisici
            "com.saicmotor.service", "com.saicmotor.caradapter", "com.saicmotor.hmi.clusterprojection",
            "com.saicmotor.hmi.systemsettings", "com.saicmotor.hmi.vehiclesettings", "com.saicmotor.vehiclesetting",
            "com.saicmotor.settings", "com.saic.keyevent",
    };

    private Protect() {
    }

    /** true se il pacchetto serve all'auto (o è il Task Manager stesso, o la home in uso). */
    static boolean isProtected(Context c, String pkg) {
        if (pkg == null || pkg.isEmpty()) return true;
        if (pkg.equals(c.getPackageName())) return true;
        for (String b : BASES) if (pkg.equals(b) || pkg.startsWith(b + ".")) return true;
        String home = Tasks.homePackage(c.getPackageManager());
        return pkg.equals(home);
    }

    /** Toglie dall'elenco i pacchetti protetti; quelli tolti finiscono in refused (può essere null). */
    static List<String> filter(Context c, List<String> pkgs, List<String> refused) {
        List<String> ok = new ArrayList<String>();
        for (String p : pkgs) {
            if (isProtected(c, p)) {
                if (refused != null) refused.add(p);
            } else {
                ok.add(p);
            }
        }
        return ok;
    }

    /** Nome da scrivere nel log: i pacchetti di sistema e MG4 per nome, gli altri no (niente dati personali). */
    static boolean loggable(Context c, String pkg) {
        if (pkg.startsWith("com.mg4.") || pkg.startsWith("it.mg4.") || isProtected(c, pkg)) return true;
        try {
            ApplicationInfo ai = c.getPackageManager().getApplicationInfo(pkg, 0);
            return (ai.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
        } catch (Throwable e) {
            return false;
        }
    }

    /** Elenco protetto installato su quest'auto (per la verifica nel log: sono tutte app di sistema). */
    static List<String> installed(Context c) {
        List<String> out = new ArrayList<String>();
        try {
            for (ApplicationInfo ai : c.getPackageManager().getInstalledApplications(0)) {
                for (String b : BASES) {
                    if (ai.packageName.equals(b) || ai.packageName.startsWith(b + ".")) {
                        out.add(ai.packageName);
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        Collections.sort(out);
        return out;
    }

    // -------------------------------------------------------------------------------- accessibilità di altre app

    /** Elenco dei servizi di accessibilità attivi, prima di una chiusura. */
    static String a11ySnapshot(Context c) {
        try {
            String v = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return v == null ? "" : v;
        } catch (Throwable e) {
            return "";
        }
    }

    /**
     * Dopo una chiusura: i servizi delle app chiuse che erano attivi e ora mancano vengono rimessi, senza togliere
     * niente. Da chiamare in background. Restituisce quanti ne ha rimessi (-1 = mancavano ma non si potevano rimettere).
     */
    static int a11yRestore(Context c, String before, List<String> closed, AdbClient.AuthListener l) {
        if (before == null || before.isEmpty() || closed.isEmpty()) return 0;
        List<String> watched = new ArrayList<String>();
        for (String s : parse(before)) {
            ComponentName cn = ComponentName.unflattenFromString(s);
            if (cn != null && closed.contains(cn.getPackageName())) watched.add(cn.flattenToString());
        }
        if (watched.isEmpty()) return 0;   // le app chiuse non avevano servizi di accessibilità attivi
        // Android toglie i servizi poco dopo la chiusura: controllo per 2 secondi
        String now = before;
        List<String> missing = new ArrayList<String>();
        for (int i = 0; i < 10 && missing.isEmpty(); i++) {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                break;
            }
            now = a11ySnapshot(c);
            Set<String> nowSet = parse(now);
            for (String w : watched) if (!nowSet.contains(w)) missing.add(w);
        }
        if (missing.isEmpty()) return 0;
        StringBuilder nv = new StringBuilder(now == null ? "" : now.trim());
        for (String m : missing) {
            if (nv.length() > 0) nv.append(':');
            nv.append(m);
        }
        boolean ok = false;
        if (SelfSetup.canWriteSecure(c)) {
            try {
                ok = Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, nv.toString());
            } catch (Throwable ignored) {
            }
        }
        if (!ok) {
            try {
                Adb.exec(c, "settings put secure enabled_accessibility_services " + Adb.q(nv.toString()), l);
                ok = true;
            } catch (Throwable ignored) {
            }
        }
        int n = 0;
        StringBuilder names = new StringBuilder();
        for (String m : missing) {
            ComponentName cn = ComponentName.unflattenFromString(m);
            String pkg = cn == null ? "?" : cn.getPackageName();
            if (loggable(c, pkg)) names.append(names.length() > 0 ? ", " : "").append(pkg);
            else n++;
        }
        String who = names.toString() + (n > 0 ? (names.length() > 0 ? " e " : "") + n + " app non di sistema" : "");
        Diag.event(c, "accessibilità altrui: " + (ok ? "rimesso il servizio di " + who
                : "spento da Android chiudendo " + who + " (non posso rimetterlo senza firma di sistema o ADB)"));
        return ok ? missing.size() : -1;
    }

    private static Set<String> parse(String list) {
        Set<String> out = new LinkedHashSet<String>();
        if (list == null) return out;
        for (String s : list.split(":")) {
            ComponentName cn = ComponentName.unflattenFromString(s.trim());
            if (cn != null) out.add(cn.flattenToString());
        }
        return out;
    }
}
