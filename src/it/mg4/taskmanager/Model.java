// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.util.Locale;

/**
 * Software dell'infotainment MG4 (stesso riconoscimento di MG4 Energia, MG4 Clima e del launcher):
 * SWI68 (MG4 MY22) e SWI133 (MG4 Luxury MY24) con il servizio veicolo SAIC; SWI69 (MY23) e SWI132 (MY24) con il
 * CarService (caradapter). Prima fonte ro.build.mt2712.version (es. "SWI68-…-R69"); se manca, le app di sistema e la
 * loro cartella (le MY24 hanno cartelle "..._my24_..."). Se non si riconosce: UNK00 (solo per i log; per il tema si
 * usa la strada della SWI68).
 */
final class Model {
    static final String SWI68 = "SWI68", SWI69 = "SWI69", SWI132 = "SWI132", SWI133 = "SWI133", UNKNOWN = "UNK00";

    private static final String[] HMI_APPS = {
            "com.saicmotor.hmi.launcher", "com.saicmotor.hmi.systemsettings", "com.saicmotor.hmi.radio",
            "com.saicmotor.hmi.hvac", "com.saicmotor.hmi.btcall", "com.saicmotor.hmi.vehiclesettings",
            "com.saicmotor.service.vehicle"};
    private static final String MG_HOME = "com.saicmotor.launcher";
    private static final String CARADAPTER = "com.saicmotor.caradapter";
    /** Software noti con un altro nome, della stessa famiglia (come MG4 Clima ed Energia). */
    private static final String[][] FAMILY = {
            {"SWI165", SWI68}, {"DBI68", SWI68}, {"SWI131", SWI69},
    };

    private static String detected, how, software;

    private Model() {
    }

    /** Modello per i log: SWI68 / SWI69 / SWI132 / SWI133, oppure UNK00. */
    static synchronized String get(Context c) {
        if (detected != null) return detected;
        String sw = software();
        String fromProp = fromSoftware(sw);
        if (fromProp != null) {
            detected = fromProp;
            how = "software " + sw;
            return detected;
        }
        PackageManager pm = c.getPackageManager();
        String hmiDir = null;
        for (int i = 0; hmiDir == null && i < HMI_APPS.length; i++) hmiDir = dir(pm, HMI_APPS[i]);
        String mgDir = dir(pm, MG_HOME);
        boolean caradapter = dir(pm, CARADAPTER) != null;
        if (caradapter || (mgDir != null && hmiDir == null)) {
            String d = mgDir != null ? mgDir : dir(pm, "com.saicmotor.hvac");
            detected = my24(d) ? SWI132 : SWI69;
            how = "app di sistema (caradapter)";
        } else if (hmiDir != null) {
            detected = my24(hmiDir) ? SWI133 : SWI68;
            how = "app di sistema (servizio veicolo SAIC)";
        } else {
            detected = UNKNOWN;
            how = "non riconosciuto";
        }
        return detected;
    }

    /** Servizio veicolo SAIC (SWI68, SWI133, e per prudenza i modelli non riconosciuti). */
    static boolean saic(Context c) {
        String m = get(c);
        return !SWI69.equals(m) && !SWI132.equals(m);
    }

    static synchronized String how(Context c) {
        get(c);
        return how;
    }

    /** Nome del software dell'auto (ro.build.mt2712.version), "" se non c'è. */
    static synchronized String software() {
        if (software == null) software = prop("ro.build.mt2712.version");
        return software;
    }

    private static String fromSoftware(String sw) {
        String u = sw == null ? "" : sw.trim().toUpperCase(Locale.ROOT);
        for (String k : new String[]{SWI132, SWI133, SWI68, SWI69}) {
            if (u.equals(k) || u.startsWith(k + "-") || u.startsWith(k + "_")) return k;
        }
        for (String[] f : FAMILY) {
            if (u.equals(f[0]) || u.startsWith(f[0] + "-") || u.startsWith(f[0] + "_")) return f[1];
        }
        return null;
    }

    private static boolean my24(String dir) {
        return dir != null && dir.toLowerCase(Locale.ROOT).contains("_my24");
    }

    private static String dir(PackageManager pm, String pkg) {
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
            String p = ai.sourceDir;
            if (p == null) return "";
            int slash = p.lastIndexOf('/');
            return slash > 0 ? p.substring(0, slash) : p;
        } catch (Throwable e) {
            return null;
        }
    }

    private static String prop(String key) {
        try {
            Object v = Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, key);
            return v == null ? "" : v.toString();
        } catch (Throwable e) {
            return "";
        }
    }
}
