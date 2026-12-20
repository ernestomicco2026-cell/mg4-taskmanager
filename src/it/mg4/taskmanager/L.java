// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package it.mg4.taskmanager;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import java.util.Locale;

/**
 * Lingua di MG4 Task Manager (1.5, come le altre app MG4): 8 lingue, testi in risorse generate da tools/i18n.py.
 * "" (Automatica) segue la lingua di sistema dell'auto; se non è tra quelle tradotte si usa l'italiano.
 * La scelta fatta nella 1.4 (preferenza "lang": it, en, es, pt, fr, de) resta valida così com'è.
 * Uso: L.s(S.chiave), L.f(S.chiave, argomenti). Per i log L.it(S.chiave): sempre in italiano.
 */
public final class L {

    /** Lingue tradotte, nell'ordine di tools/i18n.py, con il loro nome nella lingua stessa. */
    public static final String[] CODES = {"it", "en", "es", "de", "pt", "fr", "tr", "pl"};
    public static final String[] NAMES = {"Italiano", "English", "Español", "Deutsch", "Português", "Français", "Türkçe", "Polski"};

    static final String PREF = "lang"; // "" = automatica (lingua di sistema)

    private static volatile Resources res, itRes;
    private static volatile String code = "it";
    private static String tag = "";

    private L() {
    }

    /** Lingua di sistema dell'auto (quella che "Automatica" segue). */
    public static String systemLanguage() {
        try {
            return Resources.getSystem().getConfiguration().getLocales().get(0).getLanguage();
        } catch (Throwable e) {
            return Locale.getDefault().getLanguage();
        }
    }

    /** Codice effettivo: per "" la lingua di sistema se tradotta, altrimenti l'italiano. */
    public static String resolve(String pref) {
        String want = pref == null || pref.isEmpty() ? systemLanguage() : pref;
        for (String c : CODES) if (c.equals(want)) return c;
        return "it";
    }

    /** Scelta salvata: "" = automatica. */
    public static String chosen(Context c) {
        return Adb.prefs(c).getString(PREF, "");
    }

    /** Prepara i testi nella lingua scelta. Da chiamare in ogni punto d'ingresso dell'app. */
    public static void init(Context c) {
        apply(c, chosen(c));
    }

    public static void save(Context c, String pref) {
        Adb.prefs(c).edit().putString(PREF, pref == null ? "" : pref).apply();
        apply(c, pref);
    }

    private static synchronized void apply(Context c, String pref) {
        String want = resolve(pref);
        String t = want + "|" + systemLanguage();
        if (res != null && t.equals(tag)) return;
        Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        res = forLocale(app, localeOf(want));
        if (itRes == null) itRes = forLocale(app, Locale.ITALY);
        code = want;
        tag = t;
    }

    private static Resources forLocale(Context app, Locale l) {
        Configuration cfg = new Configuration(app.getResources().getConfiguration());
        cfg.setLocale(l);
        return app.createConfigurationContext(cfg).getResources();
    }

    static Locale localeOf(String c) {
        switch (c) {
            case "it": return Locale.ITALY;
            case "en": return Locale.UK;
            case "es": return new Locale("es", "ES");
            case "de": return Locale.GERMANY;
            case "pt": return new Locale("pt", "PT");
            case "fr": return Locale.FRANCE;
            case "tr": return new Locale("tr", "TR");
            case "pl": return new Locale("pl", "PL");
            default: return new Locale(c);
        }
    }

    /** Codice della lingua in uso ("it", "en", ...). */
    public static String code() {
        return code;
    }

    public static Locale locale() {
        return localeOf(code);
    }

    public static String name(String c) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(c)) return NAMES[i];
        return c;
    }

    public static String s(int id) {
        Resources r = res;
        try {
            return r != null ? r.getString(id) : "";
        } catch (Throwable e) {
            return "";
        }
    }

    public static String f(int id, Object... args) {
        try {
            return String.format(locale(), s(id), args);
        } catch (Throwable e) {
            return s(id);
        }
    }

    /** Testo in italiano, per i log (che restano sempre in italiano). */
    public static String it(int id) {
        Resources r = itRes != null ? itRes : res;
        try {
            return r != null ? r.getString(id) : "";
        } catch (Throwable e) {
            return "";
        }
    }

    /** Testo di una lingua precisa (serve alla verifica delle 8 lingue). */
    static String in(Context c, String lang, int id) {
        try {
            return forLocale(c.getApplicationContext(), localeOf(lang)).getString(id);
        } catch (Throwable e) {
            return "";
        }
    }

    /**
     * Note di rilascio multilingua: le sezioni iniziano con un commento "<!-- lang:xx -->" (invisibile su GitHub).
     * Restituisce la sezione nella lingua in uso, poi l'inglese, poi l'italiano, altrimenti il testo intero.
     */
    public static String pickSection(String text) {
        if (text == null || text.indexOf("<!-- lang:") < 0) return text;
        String mine = section(text, code());
        if (mine == null) mine = section(text, "en");
        if (mine == null) mine = section(text, "it");
        return mine != null ? mine : text;
    }

    private static String section(String text, String c) {
        String t = "<!-- lang:" + c + " -->";
        int a = text.indexOf(t);
        if (a < 0) return null;
        a += t.length();
        int b = text.indexOf("<!-- lang:", a);
        String s = (b < 0 ? text.substring(a) : text.substring(a, b)).trim();
        if (s.endsWith("---")) s = s.substring(0, s.length() - 3).trim();
        return s;
    }
}
